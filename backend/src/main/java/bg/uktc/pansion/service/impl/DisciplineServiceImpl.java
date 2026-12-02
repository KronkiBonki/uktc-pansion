package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.CleanupSession;
import bg.uktc.pansion.domain.entity.DisciplinePenalty;
import bg.uktc.pansion.domain.entity.NoiseReport;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.CleanupStatus;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.NoiseReportStatus;
import bg.uktc.pansion.domain.enums.PenaltyReason;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.exception.TooManyRequestsException;
import bg.uktc.pansion.notification.event.NoiseReportedEvent;
import bg.uktc.pansion.notification.event.PenaltyNoticeEvent;
import bg.uktc.pansion.repository.CleanupSessionRepository;
import bg.uktc.pansion.repository.DisciplinePenaltyRepository;
import bg.uktc.pansion.repository.NoiseReportRepository;
import bg.uktc.pansion.service.support.NoiseRules;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.service.DisciplineService;
import bg.uktc.pansion.service.StudentDiscipline;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DisciplineRules;
import bg.uktc.pansion.service.support.InputValidator;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DisciplineServiceImpl implements DisciplineService {

    static final int MAX_NOTE_LENGTH = 300;
    static final int MAX_NOISE_NOTE_LENGTH = 200;
    static final Duration NOISE_WINDOW = Duration.ofHours(48);

    private final DisciplinePenaltyRepository penalties;
    private final CleanupSessionRepository sessions;
    private final NoiseReportRepository noiseReports;
    private final UserRepository userRepository;
    private final UserService userService;
    private final DisciplineRules rules;
    private final InputValidator inputValidator;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public DisciplineServiceImpl(DisciplinePenaltyRepository penalties,
                                 CleanupSessionRepository sessions,
                                 NoiseReportRepository noiseReports,
                                 UserRepository userRepository,
                                 UserService userService,
                                 DisciplineRules rules,
                                 InputValidator inputValidator,
                                 ApplicationEventPublisher events,
                                 Clock clock) {
        this.penalties = penalties;
        this.sessions = sessions;
        this.noiseReports = noiseReports;
        this.userRepository = userRepository;
        this.userService = userService;
        this.rules = rules;
        this.inputValidator = inputValidator;
        this.events = events;
        this.clock = clock;
    }

    // --- оборки ------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<StudentDiscipline> board(Long staffId) {
        User staff = requireStaff(staffId);
        Dormitory scope = rules.scope(staff.getRole(), staff.getDormitory());
        Map<Long, List<DisciplinePenalty>> penaltiesByStudent = penalties.findForDormitory(scope).stream()
                .collect(Collectors.groupingBy(p -> p.getStudent().getId()));
        Map<Long, List<CleanupSession>> sessionsByStudent = sessions.findForDormitory(scope).stream()
                .collect(Collectors.groupingBy(s -> s.getStudent().getId()));
        LocalDate today = LocalDate.now(clock);
        return userRepository.findStudentsByDormitory(scope).stream()
                .map(student -> summarize(student,
                        penaltiesByStudent.getOrDefault(student.getId(), List.of()),
                        sessionsByStudent.getOrDefault(student.getId(), List.of()),
                        today))
                .sorted(Comparator.comparingInt(StudentDiscipline::remaining).reversed()
                        .thenComparing(d -> d.student().getFullName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDiscipline student(Long staffId, Long studentId) {
        User staff = requireStaff(staffId);
        return load(requireManagedStudent(staff, studentId));
    }

    @Override
    @Transactional
    public StudentDiscipline give(Long staffId, Long studentId, int amount, PenaltyReason reason, String note) {
        User staff = requireStaff(staffId);
        User student = requireManagedStudent(staff, studentId);
        if (amount < 1 || amount > DisciplineRules.MAX_PER_DECISION) {
            throw new BadRequestException("Броят оборки трябва да е между 1 и " + DisciplineRules.MAX_PER_DECISION + ".");
        }
        if (reason == null || reason == PenaltyReason.MISSED) {
            throw new BadRequestException("Изберете причина.");
        }
        String text = clean(note, MAX_NOTE_LENGTH);
        if (reason == PenaltyReason.OTHER && text == null) {
            throw new BadRequestException("Опишете причината.");
        }
        int before = load(student).given();
        penalties.save(new DisciplinePenalty(student, amount, reason, text, staff, null));
        StudentDiscipline after = load(student);
        notifyIfNeeded(student, before, after);
        return after;
    }

    @Override
    @Transactional
    public StudentDiscipline cancel(Long adminId, Long penaltyId, String note) {
        User admin = userService.getCurrentUser(adminId);
        if (!rules.canCancel(admin.getRole())) {
            throw new ForbiddenException("Само администраторът може да отменя оборки.");
        }
        DisciplinePenalty penalty = penalties.findByIdWithPeople(penaltyId)
                .orElseThrow(() -> new NotFoundException("Записът не е намерен."));
        if (!penalty.isActive()) {
            throw new BadRequestException("Тези оборки вече са отменени.");
        }
        penalty.cancel(admin, clean(note, MAX_NOTE_LENGTH), clock.instant());
        penalties.save(penalty);
        return load(penalty.getStudent());
    }

    @Override
    @Transactional
    public StudentDiscipline mark(Long staffId, Long studentId, CleanupStatus status) {
        User staff = requireStaff(staffId);
        User student = requireManagedStudent(staff, studentId);
        if (status == null) {
            throw new BadRequestException("Изберете изпълнена или пропусната.");
        }
        LocalDate today = LocalDate.now(clock);
        if (sessions.findByStudentIdAndSessionDate(student.getId(), today).isPresent()) {
            throw new BadRequestException("Днешната оборка на този ученик вече е отбелязана.");
        }
        StudentDiscipline before = load(student);
        if (!rules.canMark(before.remaining())) {
            throw new BadRequestException("Ученикът няма оставащи оборки.");
        }
        CleanupSession session = sessions.save(new CleanupSession(student, today, status, staff));
        if (status == CleanupStatus.MISSED) {
            penalties.save(new DisciplinePenalty(student, 1, PenaltyReason.MISSED,
                    "Не се яви на оборка", staff, session.getId()));
            StudentDiscipline after = load(student);
            notifyIfNeeded(student, before.given(), after);
            return after;
        }
        return load(student);
    }

    @Override
    @Transactional
    public StudentDiscipline undoMark(Long staffId, Long sessionId) {
        User staff = requireStaff(staffId);
        CleanupSession session = sessions.findByIdWithPeople(sessionId)
                .orElseThrow(() -> new NotFoundException("Записът не е намерен."));
        User student = requireManagedStudent(staff, session.getStudent().getId());
        if (!rules.canUndo(staff.getRole(), session.getSessionDate(), LocalDate.now(clock))) {
            throw new ForbiddenException("Възпитателите могат да отменят само днешните отметки.");
        }
        penalties.findFirstBySessionIdAndCancelledAtIsNull(session.getId())
                .ifPresent(penalty -> {
                    penalty.cancel(staff, "Отметката „не се яви“ е отменена", clock.instant());
                    penalties.save(penalty);
                });
        sessions.delete(session);
        sessions.flush();
        return load(student);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDiscipline mine(Long studentId) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Само за ученици.");
        }
        return load(student);
    }

    private void notifyIfNeeded(User student, int givenBefore, StudentDiscipline after) {
        if (rules.crossesNotice(givenBefore, after.given())) {
            events.publishEvent(new PenaltyNoticeEvent(student.getFullName(), student.getRoom(),
                    student.getDormitory(), after.given(), after.remaining(), userRepository.findAdminEmails()));
        }
    }

    private StudentDiscipline load(User student) {
        return summarize(student, penalties.findForStudent(student.getId()), sessions.findForStudent(student.getId()),
                LocalDate.now(clock));
    }

    private StudentDiscipline summarize(User student, List<DisciplinePenalty> studentPenalties,
                                        List<CleanupSession> studentSessions, LocalDate today) {
        int given = studentPenalties.stream().filter(DisciplinePenalty::isActive).mapToInt(DisciplinePenalty::getAmount).sum();
        int done = (int) studentSessions.stream().filter(s -> s.getStatus() == CleanupStatus.DONE).count();
        int missed = (int) studentSessions.stream().filter(s -> s.getStatus() == CleanupStatus.MISSED).count();
        CleanupSession todays = studentSessions.stream()
                .filter(s -> s.getSessionDate().equals(today))
                .findFirst()
                .orElse(null);
        return new StudentDiscipline(student, given, done, missed, rules.remaining(given, done), todays,
                studentPenalties, studentSessions);
    }

    // --- noise reports -----------------------------------------------------------

    @Override
    @Transactional
    public NoiseReport reportNoise(Long studentId, String room, String note) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT || student.getDormitory() == null) {
            throw new ForbiddenException("Сигнали за шум се подават от ученици.");
        }
        String cleanRoom = inputValidator.normalizeRoom(room);
        if (cleanRoom == null) {
            throw new BadRequestException("Въведете стаята, от която идва шумът.");
        }
        String text = clean(note, MAX_NOISE_NOTE_LENGTH);

        // Quiet hours only, at most two per night, the second 15 minutes after the first.
        java.time.ZoneId zone = clock.getZone();
        java.time.LocalDateTime now = java.time.LocalDateTime.now(clock);
        java.time.Instant nightStart = NoiseRules.nightStart(now).atZone(zone).toInstant();
        List<java.time.LocalDateTime> tonight = noiseReports.findByReporterSince(student.getId(), nightStart).stream()
                .map(report -> java.time.LocalDateTime.ofInstant(report.getCreatedAt(), zone))
                .toList();
        NoiseRules.refusal(now, tonight).ifPresent(reason -> {
            throw new TooManyRequestsException(reason);
        });

        NoiseReport report = noiseReports.save(new NoiseReport(student, student.getDormitory(), cleanRoom, text));
        events.publishEvent(new NoiseReportedEvent(cleanRoom, student.getDormitory(), text,
                student.getFullName(), student.getRoom(),
                userRepository.findStaffEmailsForDormitory(student.getDormitory())));
        return report;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoiseReport> myNoiseReports(Long studentId) {
        User student = userService.getCurrentUser(studentId);
        return noiseReports.findByReporterSince(student.getId(), clock.instant().minus(NOISE_WINDOW));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoiseReport> noiseReports(Long staffId) {
        User staff = requireStaff(staffId);
        return noiseReports.findSince(clock.instant().minus(NOISE_WINDOW), rules.scope(staff.getRole(), staff.getDormitory()));
    }

    @Override
    @Transactional
    public NoiseReport handleNoise(Long staffId, Long reportId, String note) {
        User staff = requireStaff(staffId);
        NoiseReport report = noiseReports.findByIdWithPeople(reportId)
                .orElseThrow(() -> new NotFoundException("Сигналът не е намерен."));
        if (!rules.canManage(staff.getRole(), staff.getDormitory(), report.getDormitory())) {
            throw new ForbiddenException("Сигналът е за другото общежитие.");
        }
        if (report.getStatus() == NoiseReportStatus.HANDLED) {
            throw new BadRequestException("Сигналът вече е проверен.");
        }
        report.handle(staff, clean(note, MAX_NOISE_NOTE_LENGTH), clock.instant());
        return noiseReports.save(report);
    }

    // --- helpers -----------------------------------------------------------------

    private User requireManagedStudent(User staff, Long studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Ученикът не е намерен."));
        if (student.getRole() != Role.STUDENT) {
            throw new BadRequestException("Оборки се дават само на ученици.");
        }
        if (!rules.canManage(staff.getRole(), staff.getDormitory(), student.getDormitory())) {
            throw new ForbiddenException("Ученикът е от другото общежитие.");
        }
        return student;
    }

    private User requireStaff(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.COUNSELOR) {
            throw new ForbiddenException("Само администратор или възпитател има достъп до дисциплината.");
        }
        return user;
    }

    private static String clean(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > max) {
            throw new BadRequestException("Текстът е твърде дълъг (до " + max + " символа).");
        }
        return trimmed;
    }
}
