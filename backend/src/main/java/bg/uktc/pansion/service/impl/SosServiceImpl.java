package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.SosCategory;
import bg.uktc.pansion.domain.enums.SosStatus;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.notification.event.SosRaisedEvent;
import bg.uktc.pansion.repository.SosAlertRepository;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.service.SosService;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DateTimeService;
import bg.uktc.pansion.service.support.SosPolicy;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class SosServiceImpl implements SosService {

    static final Duration WINDOW = Duration.ofHours(24);
    static final int MAX_TEXT_LENGTH = 300;

    private final SosAlertRepository repository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final SosPolicy policy;
    private final DateTimeService dateTime;
    private final ApplicationEventPublisher events;

    public SosServiceImpl(SosAlertRepository repository,
                          UserRepository userRepository,
                          UserService userService,
                          SosPolicy policy,
                          DateTimeService dateTime,
                          ApplicationEventPublisher events) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.policy = policy;
        this.dateTime = dateTime;
        this.events = events;
    }

    @Override
    @Transactional
    public SosAlert raise(Long studentId, SosCategory category, String message) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("SOS се изпраща само от ученици.");
        }
        if (category == null) {
            throw new BadRequestException("Изберете какво се е случило.");
        }
        String text = clean(message);
        if (text != null && text.length() > MAX_TEXT_LENGTH) {
            throw new BadRequestException("Съобщението е твърде дълго (до " + MAX_TEXT_LENGTH + " символа).");
        }
        boolean hasActive = repository.findByStudentSince(student.getId(), dateTime.now().minus(WINDOW)).stream()
                .anyMatch(alert -> alert.getStatus().isActive());
        if (hasActive) {
            throw new BadRequestException("Вече имате активен SOS сигнал. Възпитателят е уведомен.");
        }

        SosAlert alert = repository.save(new SosAlert(student, category, text));
        events.publishEvent(new SosRaisedEvent(
                student.getFullName(), student.getRoom(), student.getDormitory(), category, text,
                userRepository.findStaffEmailsForDormitory(student.getDormitory())));
        return alert;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SosAlert> listMine(Long studentId) {
        User student = userService.getCurrentUser(studentId);
        return repository.findByStudentSince(student.getId(), dateTime.now().minus(WINDOW));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SosAlert> listActive(Long staffId) {
        User staff = requireStaff(staffId);
        return repository.findForStaff(List.of(SosStatus.OPEN, SosStatus.ACKNOWLEDGED),
                dateTime.now().minus(WINDOW), policy.scope(staff.getRole(), staff.getDormitory()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SosAlert> listRecent(Long staffId) {
        User staff = requireStaff(staffId);
        return repository.findForStaff(List.of(SosStatus.values()),
                dateTime.now().minus(WINDOW), policy.scope(staff.getRole(), staff.getDormitory()));
    }

    @Override
    @Transactional
    public SosAlert acknowledge(Long staffId, Long alertId) {
        User staff = requireStaff(staffId);
        SosAlert alert = requireHandleable(staff, alertId);
        if (!policy.canAcknowledge(alert.getStatus())) {
            throw new BadRequestException(alert.getStatus() == SosStatus.RESOLVED
                    ? "Сигналът вече е решен."
                    : "Някой вече е поел този сигнал.");
        }
        alert.acknowledge(staff, dateTime.now());
        return repository.save(alert);
    }

    @Override
    @Transactional
    public SosAlert resolve(Long staffId, Long alertId, String note) {
        User staff = requireStaff(staffId);
        SosAlert alert = requireHandleable(staff, alertId);
        if (!policy.canResolve(alert.getStatus())) {
            throw new BadRequestException("Сигналът вече е решен.");
        }
        String text = clean(note);
        if (text != null && text.length() > MAX_TEXT_LENGTH) {
            throw new BadRequestException("Бележката е твърде дълга (до " + MAX_TEXT_LENGTH + " символа).");
        }
        alert.resolve(staff, text, dateTime.now());
        return repository.save(alert);
    }

    private SosAlert requireHandleable(User staff, Long alertId) {
        SosAlert alert = repository.findByIdWithPeople(alertId)
                .orElseThrow(() -> new NotFoundException("Сигналът не е намерен."));
        if (!policy.canHandle(staff.getRole(), staff.getDormitory(), alert.getStudent().getDormitory())) {
            throw new ForbiddenException("Този сигнал е за възпитателя на другото общежитие.");
        }
        return alert;
    }

    private User requireStaff(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.COUNSELOR) {
            throw new ForbiddenException("Само администратор или възпитател има достъп до SOS сигналите.");
        }
        return user;
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
