package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.Evacuation;
import bg.uktc.pansion.domain.entity.EvacuationMark;
import bg.uktc.pansion.domain.entity.StudentStatus;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.notification.event.EvacuationStartedEvent;
import bg.uktc.pansion.repository.EvacuationMarkRepository;
import bg.uktc.pansion.repository.EvacuationRepository;
import bg.uktc.pansion.repository.StudentStatusRepository;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.service.EvacuationService;
import bg.uktc.pansion.service.EvacuationView;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DisciplineRules;
import bg.uktc.pansion.service.support.Presence;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EvacuationServiceImpl implements EvacuationService {

    private final EvacuationRepository evacuations;
    private final EvacuationMarkRepository marks;
    private final StudentStatusRepository statuses;
    private final UserRepository userRepository;
    private final UserService userService;
    private final DisciplineRules rules;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public EvacuationServiceImpl(EvacuationRepository evacuations,
                                 EvacuationMarkRepository marks,
                                 StudentStatusRepository statuses,
                                 UserRepository userRepository,
                                 UserService userService,
                                 DisciplineRules rules,
                                 ApplicationEventPublisher events,
                                 Clock clock) {
        this.evacuations = evacuations;
        this.marks = marks;
        this.statuses = statuses;
        this.userRepository = userRepository;
        this.userService = userService;
        this.rules = rules;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvacuationView> active(Long userId) {
        User user = userService.getCurrentUser(userId);
        Dormitory scope;
        if (user.getRole() == Role.STUDENT) {
            if (user.getDormitory() == null) {
                return List.of();
            }
            scope = user.getDormitory();
        } else if (user.getRole() == Role.ADMIN || user.getRole() == Role.COUNSELOR) {
            scope = rules.scope(user.getRole(), user.getDormitory());
        } else {
            return List.of();
        }
        List<Evacuation> active = evacuations.findActive(scope);
        if (user.getRole() == Role.STUDENT) {
            // Students only need to know that it is happening and whether they are marked out.
            return active.stream()
                    .map(e -> new EvacuationView(e, marks.findOne(e.getId(), user.getId()).map(List::of).orElse(List.of())))
                    .toList();
        }
        return withMarks(active);
    }

    @Override
    @Transactional
    public EvacuationView start(Long staffId, Dormitory dormitory, boolean drill) {
        User staff = requireStaff(staffId);
        if (dormitory == null) {
            throw new BadRequestException("Изберете общежитие.");
        }
        if (!rules.canManage(staff.getRole(), staff.getDormitory(), dormitory)) {
            throw new ForbiddenException("Днес дежурите в другото общежитие.");
        }
        if (!evacuations.findActive(dormitory).isEmpty()) {
            throw new BadRequestException("В това общежитие вече има започната евакуация.");
        }
        Evacuation evacuation = evacuations.save(new Evacuation(dormitory, drill, staff, clock.instant()));

        Map<Long, StudentStatus> latest = statuses.findLatestPerStudent(dormitory.getValue()).stream()
                .collect(Collectors.toMap(s -> s.getStudent().getId(), Function.identity(), (a, b) -> a));
        List<EvacuationMark> rows = new ArrayList<>();
        for (User student : userRepository.findStudentsByDormitory(dormitory)) {
            if (Presence.mayBeInside(Presence.of(latest.get(student.getId())))) {
                rows.add(new EvacuationMark(evacuation, student));
            }
        }
        marks.saveAll(rows);

        events.publishEvent(new EvacuationStartedEvent(dormitory, drill, staff.getFullName(),
                userRepository.findEmailsForAudience(dormitory)));
        return new EvacuationView(evacuation, marks.findForEvacuations(List.of(evacuation.getId())));
    }

    @Override
    @Transactional
    public EvacuationView setOut(Long staffId, Long evacuationId, Long studentId, boolean out) {
        User staff = requireStaff(staffId);
        Evacuation evacuation = requireActive(staff, evacuationId);
        EvacuationMark mark = marks.findOne(evacuationId, studentId)
                .orElseThrow(() -> new NotFoundException("Ученикът не е в списъка на тази евакуация."));
        if (out) {
            mark.markOut(staff, clock.instant());
        } else {
            mark.unmark();
        }
        marks.save(mark);
        return new EvacuationView(evacuation, marks.findForEvacuations(List.of(evacuationId)));
    }

    @Override
    @Transactional
    public EvacuationView markMyselfOut(Long studentId) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT || student.getDormitory() == null) {
            throw new ForbiddenException("Само за ученици.");
        }
        Evacuation evacuation = evacuations.findActive(student.getDormitory()).stream().findFirst()
                .orElseThrow(() -> new BadRequestException("В момента няма евакуация."));
        EvacuationMark mark = marks.findOne(evacuation.getId(), student.getId())
                .orElseGet(() -> marks.save(new EvacuationMark(evacuation, student)));
        if (!mark.isOut()) {
            mark.markOut(student, clock.instant());
            marks.save(mark);
        }
        return new EvacuationView(evacuation, List.of(mark));
    }

    @Override
    @Transactional
    public EvacuationView end(Long staffId, Long evacuationId) {
        User staff = requireStaff(staffId);
        Evacuation evacuation = requireActive(staff, evacuationId);
        evacuation.end(staff, clock.instant());
        evacuations.save(evacuation);
        return new EvacuationView(evacuation, marks.findForEvacuations(List.of(evacuationId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvacuationView> recent(Long staffId) {
        User staff = requireStaff(staffId);
        return withMarks(evacuations.findEnded(rules.scope(staff.getRole(), staff.getDormitory()), Limit.of(5)));
    }

    private List<EvacuationView> withMarks(List<Evacuation> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, List<EvacuationMark>> byEvacuation = marks.findForEvacuations(list.stream().map(Evacuation::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(m -> m.getEvacuation().getId()));
        return list.stream()
                .map(e -> new EvacuationView(e, byEvacuation.getOrDefault(e.getId(), List.of())))
                .toList();
    }

    private Evacuation requireActive(User staff, Long evacuationId) {
        Evacuation evacuation = evacuations.findByIdWithPeople(evacuationId)
                .orElseThrow(() -> new NotFoundException("Евакуацията не е намерена."));
        if (!rules.canManage(staff.getRole(), staff.getDormitory(), evacuation.getDormitory())) {
            throw new ForbiddenException("Евакуацията е в другото общежитие.");
        }
        if (!evacuation.isActive()) {
            throw new BadRequestException("Евакуацията вече е приключила.");
        }
        return evacuation;
    }

    private User requireStaff(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.COUNSELOR) {
            throw new ForbiddenException("Само администратор или възпитател управлява евакуацията.");
        }
        return user;
    }
}
