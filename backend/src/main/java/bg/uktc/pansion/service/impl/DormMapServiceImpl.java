package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.DisciplinePenalty;
import bg.uktc.pansion.domain.entity.NoiseReport;
import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.entity.StudentStatus;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.CleanupStatus;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.RepairStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.SosStatus;
import bg.uktc.pansion.domain.enums.VisitStatus;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.repository.CleanupSessionRepository;
import bg.uktc.pansion.repository.DisciplinePenaltyRepository;
import bg.uktc.pansion.repository.NoiseReportRepository;
import bg.uktc.pansion.repository.RepairRequestRepository;
import bg.uktc.pansion.repository.RoomInspectionRepository;
import bg.uktc.pansion.repository.SickDayRepository;
import bg.uktc.pansion.repository.SosAlertRepository;
import bg.uktc.pansion.repository.StudentStatusRepository;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.repository.VisitRepository;
import bg.uktc.pansion.service.DormMapService;
import bg.uktc.pansion.service.DormMapView;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DisciplineRules;
import bg.uktc.pansion.service.support.Presence;
import bg.uktc.pansion.service.support.RoomUnits;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DormMapServiceImpl implements DormMapService {

    static final Duration NOISE_WINDOW = Duration.ofHours(48);
    static final Duration SOS_WINDOW = Duration.ofHours(24);

    private final UserRepository userRepository;
    private final UserService userService;
    private final StudentStatusRepository statuses;
    private final RoomInspectionRepository inspections;
    private final RepairRequestRepository repairs;
    private final NoiseReportRepository noiseReports;
    private final SosAlertRepository sosAlerts;
    private final DisciplinePenaltyRepository penalties;
    private final CleanupSessionRepository sessions;
    private final SickDayRepository sickDays;
    private final VisitRepository visits;
    private final DisciplineRules rules;
    private final Clock clock;

    public DormMapServiceImpl(UserRepository userRepository,
                              UserService userService,
                              StudentStatusRepository statuses,
                              RoomInspectionRepository inspections,
                              RepairRequestRepository repairs,
                              NoiseReportRepository noiseReports,
                              SosAlertRepository sosAlerts,
                              DisciplinePenaltyRepository penalties,
                              CleanupSessionRepository sessions,
                              SickDayRepository sickDays,
                              VisitRepository visits,
                              DisciplineRules rules,
                              Clock clock) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.statuses = statuses;
        this.inspections = inspections;
        this.repairs = repairs;
        this.noiseReports = noiseReports;
        this.sosAlerts = sosAlerts;
        this.penalties = penalties;
        this.sessions = sessions;
        this.sickDays = sickDays;
        this.visits = visits;
        this.rules = rules;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public DormMapView map(Long staffId, Dormitory requested) {
        User staff = userService.getCurrentUser(staffId);
        if (staff.getRole() != Role.ADMIN && staff.getRole() != Role.COUNSELOR) {
            throw new ForbiddenException("Картата е само за администратор и възпитатели.");
        }
        Dormitory dormitory = requested != null ? requested
                : staff.getRole() == Role.COUNSELOR && staff.getDormitory() != null ? staff.getDormitory() : Dormitory.ONE;
        if (!rules.canManage(staff.getRole(), staff.getDormitory(), dormitory)) {
            throw new ForbiddenException("Днес дежурите в другото общежитие.");
        }

        Map<Long, StudentStatus> latest = statuses.findLatestPerStudent(dormitory.getValue()).stream()
                .collect(Collectors.toMap(s -> s.getStudent().getId(), Function.identity(), (a, b) -> a));
        Map<Long, Integer> given = penalties.findForDormitory(dormitory).stream()
                .filter(DisciplinePenalty::isActive)
                .collect(Collectors.groupingBy(p -> p.getStudent().getId(), Collectors.summingInt(DisciplinePenalty::getAmount)));
        Map<Long, Long> done = sessions.findForDormitory(dormitory).stream()
                .filter(s -> s.getStatus() == CleanupStatus.DONE)
                .collect(Collectors.groupingBy(s -> s.getStudent().getId(), Collectors.counting()));

        LocalDate today = LocalDate.now(clock);
        Set<Long> sick = sickDays.findForDay(today, dormitory).stream()
                .map(d -> d.getStudent().getId())
                .collect(Collectors.toSet());

        Map<String, Builder> units = new LinkedHashMap<>();
        List<DormMapView.Resident> unassigned = new ArrayList<>();
        for (User student : userRepository.findStudentsByDormitory(dormitory)) {
            DormMapView.Resident resident = new DormMapView.Resident(student,
                    Presence.of(latest.get(student.getId())),
                    rules.remaining(given.getOrDefault(student.getId(), 0), done.getOrDefault(student.getId(), 0L).intValue()),
                    sick.contains(student.getId()));
            String unit = RoomUnits.unitOf(student.getRoom());
            if (unit == null) {
                unassigned.add(resident);
            } else {
                units.computeIfAbsent(unit, Builder::new).residents.add(resident);
            }
        }

        for (RoomInspection inspection : inspections.findSince(today, dormitory)) {
            if (inspection.getInspectionDate().equals(today)) {
                units.computeIfAbsent(inspection.getUnit(), Builder::new).inspection = inspection;
            }
        }
        for (RepairRequest repair : repairs.findForStaff(dormitory)) {
            if (repair.getStatus() == RepairStatus.FIXED || repair.getStatus() == RepairStatus.REJECTED) {
                continue;
            }
            String unit = repairUnit(repair);
            if (unit != null) {
                units.computeIfAbsent(unit, Builder::new).repairs.add(repair);
            }
        }
        for (NoiseReport report : noiseReports.findSince(clock.instant().minus(NOISE_WINDOW), dormitory)) {
            String unit = RoomUnits.unitOf(report.getRoom());
            if (unit != null) {
                units.computeIfAbsent(unit, Builder::new).noise.add(report);
            }
        }
        for (SosAlert alert : sosAlerts.findForStaff(List.of(SosStatus.OPEN, SosStatus.ACKNOWLEDGED),
                clock.instant().minus(SOS_WINDOW), dormitory)) {
            String unit = RoomUnits.unitOf(alert.getStudent().getRoom());
            if (unit != null) {
                units.computeIfAbsent(unit, Builder::new).sos.add(alert);
            }
        }

        for (Visit visit : visits.findForStaff(today, dormitory)) {
            if (visit.getStatus() != VisitStatus.INSIDE) {
                continue;
            }
            String unit = RoomUnits.unitOf(visit.getStudent().getRoom());
            if (unit != null) {
                units.computeIfAbsent(unit, Builder::new).guests.add(visit);
            }
        }

        List<DormMapView.Apartment> apartments = units.values().stream()
                .map(b -> new DormMapView.Apartment(b.unit, b.residents, b.inspection, b.repairs, b.noise, b.sos, b.guests))
                .toList();
        return new DormMapView(dormitory, apartments, unassigned);
    }

    /** The apartment a repair is for: the place written on it if it starts with a room number, else the student's room. */
    private static String repairUnit(RepairRequest repair) {
        String location = repair.getLocation();
        if (location != null && !location.isBlank() && Character.isDigit(location.trim().charAt(0))) {
            String token = location.trim().split("[\\s,;]+")[0];
            return RoomUnits.unitOf(token);
        }
        return RoomUnits.unitOf(repair.getStudent().getRoom());
    }

    private static final class Builder {
        final String unit;
        final List<DormMapView.Resident> residents = new ArrayList<>();
        RoomInspection inspection;
        final List<RepairRequest> repairs = new ArrayList<>();
        final List<NoiseReport> noise = new ArrayList<>();
        final List<SosAlert> sos = new ArrayList<>();
        final List<Visit> guests = new ArrayList<>();

        Builder(String unit) {
            this.unit = unit;
        }
    }
}
