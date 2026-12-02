package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.RepairStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.notification.event.RepairRequestedEvent;
import bg.uktc.pansion.notification.event.RepairStatusChangedEvent;
import bg.uktc.pansion.repository.RepairRequestRepository;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.service.RepairService;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.command.RepairRequestCommand;
import bg.uktc.pansion.service.support.DateTimeService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RepairServiceImpl implements RepairService {

    static final int MAX_LOCATION_LENGTH = 100;
    static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final RepairRequestRepository repairRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final DateTimeService dateTime;
    private final ApplicationEventPublisher events;

    public RepairServiceImpl(RepairRequestRepository repairRepository,
                             UserRepository userRepository,
                             UserService userService,
                             DateTimeService dateTime,
                             ApplicationEventPublisher events) {
        this.repairRepository = repairRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.dateTime = dateTime;
        this.events = events;
    }

    @Override
    @Transactional
    public RepairRequest create(Long studentId, RepairRequestCommand command) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Само ученици могат да подават заявки за ремонт.");
        }
        String location = clean(command.location());
        String description = clean(command.description());
        if (location.isEmpty()) {
            throw new BadRequestException("Моля, посочете стая или място.");
        }
        if (location.length() > MAX_LOCATION_LENGTH) {
            throw new BadRequestException("Мястото е твърде дълго (до " + MAX_LOCATION_LENGTH + " символа).");
        }
        if (description.isEmpty()) {
            throw new BadRequestException("Моля, опишете проблема.");
        }
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new BadRequestException("Описанието е твърде дълго (до " + MAX_DESCRIPTION_LENGTH + " символа).");
        }
        if (command.category() == null) {
            throw new BadRequestException("Моля, изберете вид на проблема.");
        }

        // Urgency comes from the category, not from the student.
        boolean urgent = command.category().isUrgent();
        RepairRequest request = repairRepository.save(
                new RepairRequest(student, location, command.category(), description, urgent));

        List<String> recipients = new ArrayList<>(userRepository.findStaffEmailsForDormitory(student.getDormitory()));
        recipients.addAll(userRepository.findMaintenanceEmails());
        events.publishEvent(new RepairRequestedEvent(
                student.getEmail(), student.getFullName(), student.getDormitory(), location,
                command.category(), description, urgent, recipients));
        return request;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RepairRequest> listMine(Long studentId) {
        User student = userService.getCurrentUser(studentId);
        return repairRepository.findByStudent(student.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RepairRequest> listForStaff(Long staffId) {
        User staff = requireStaff(staffId);
        return repairRepository.findForStaff(dormitoryScope(staff));
    }

    @Override
    @Transactional
    public RepairRequest changeStatus(Long staffId, Long requestId, RepairStatus newStatus, String comment) {
        User staff = requireStaff(staffId);
        RepairRequest request = repairRepository.findByIdWithPeople(requestId)
                .orElseThrow(() -> new NotFoundException("Заявката не е намерена."));

        Dormitory scope = dormitoryScope(staff);
        if (scope != null && scope != request.getStudent().getDormitory()) {
            throw new ForbiddenException("Нямате достъп до заявки от друго общежитие.");
        }
        if (!request.getStatus().canMoveTo(newStatus)) {
            throw new BadRequestException(request.getStatus().isClosed()
                    ? "Заявката вече е приключена."
                    : "Невалидна промяна на статуса.");
        }
        String cleanComment = clean(comment);
        if (newStatus == RepairStatus.REJECTED && cleanComment.isEmpty()) {
            throw new BadRequestException("При отказ напишете причина.");
        }

        request.changeStatus(newStatus, cleanComment, staff, dateTime.now());
        RepairRequest saved = repairRepository.save(request);

        User student = request.getStudent();
        events.publishEvent(new RepairStatusChangedEvent(
                student.getEmail(), student.getFullName(), request.getLocation(), request.getDescription(),
                newStatus, cleanComment.isEmpty() ? null : cleanComment, staff.getFullName()));
        return saved;
    }

    /** Counselors see only their own dorm; admins and maintenance workers see all. */
    private Dormitory dormitoryScope(User staff) {
        return staff.getRole() == Role.COUNSELOR ? staff.getDormitory() : null;
    }

    private User requireStaff(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() == null || !user.getRole().canManageRepairs()) {
            throw new ForbiddenException("Само администратор, възпитател или майстор има достъп до това действие.");
        }
        return user;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
