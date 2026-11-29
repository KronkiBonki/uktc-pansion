package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.CleanupSession;
import bg.uktc.pansion.domain.entity.DisciplinePenalty;
import bg.uktc.pansion.domain.entity.Evacuation;
import bg.uktc.pansion.domain.entity.EvacuationMark;
import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.entity.StudentStatus;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.ApprovalStatus;
import bg.uktc.pansion.domain.enums.CleanupStatus;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.EnrollmentStatus;
import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import bg.uktc.pansion.domain.enums.RepairStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.SosStatus;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.repository.CleanupSessionRepository;
import bg.uktc.pansion.repository.DisciplinePenaltyRepository;
import bg.uktc.pansion.repository.EvacuationMarkRepository;
import bg.uktc.pansion.repository.EvacuationRepository;
import bg.uktc.pansion.repository.KitchenRequestRepository;
import bg.uktc.pansion.repository.RepairRequestRepository;
import bg.uktc.pansion.repository.RoomInspectionRepository;
import bg.uktc.pansion.repository.SosAlertRepository;
import bg.uktc.pansion.repository.StudentStatusRepository;
import bg.uktc.pansion.repository.VisitRepository;
import bg.uktc.pansion.service.StatsService;
import bg.uktc.pansion.service.StatsView;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DisciplineRules;
import bg.uktc.pansion.service.support.StatsPeriods;
import bg.uktc.pansion.service.support.StatsPeriods.Granularity;
import bg.uktc.pansion.service.support.StatsPeriods.Period;
import bg.uktc.pansion.service.support.StatsPeriods.Range;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StatsServiceImpl implements StatsService {

    /** Daily presence is measured at this time (the evening check), or now if it is earlier today. */
    static final LocalTime DAILY_SAMPLE = LocalTime.of(21, 0);

    private final UserService userService;
    private final StudentStatusRepository statuses;
    private final RoomInspectionRepository inspections;
    private final DisciplinePenaltyRepository penalties;
    private final CleanupSessionRepository sessions;
    private final RepairRequestRepository repairs;
    private final SosAlertRepository sosAlerts;
    private final VisitRepository visits;
    private final KitchenRequestRepository kitchen;
    private final EvacuationRepository evacuations;
    private final EvacuationMarkRepository evacuationMarks;
    private final DisciplineRules rules;
    private final Clock clock;
    private final ZoneId zone;

    public StatsServiceImpl(UserService userService,
                            StudentStatusRepository statuses,
                            RoomInspectionRepository inspections,
                            DisciplinePenaltyRepository penalties,
                            CleanupSessionRepository sessions,
                            RepairRequestRepository repairs,
                            SosAlertRepository sosAlerts,
                            VisitRepository visits,
                            KitchenRequestRepository kitchen,
                            EvacuationRepository evacuations,
                            EvacuationMarkRepository evacuationMarks,
                            DisciplineRules rules,
                            Clock clock,
                            ZoneId applicationZone) {
        this.userService = userService;
        this.statuses = statuses;
        this.inspections = inspections;
        this.penalties = penalties;
        this.sessions = sessions;
        this.repairs = repairs;
        this.sosAlerts = sosAlerts;
        this.visits = visits;
        this.kitchen = kitchen;
        this.evacuations = evacuations;
        this.evacuationMarks = evacuationMarks;
        this.rules = rules;
        this.clock = clock;
        this.zone = applicationZone;
    }

    @Override
    @Transactional(readOnly = true)
    public StatsView stats(Long staffId, Period period, Dormitory requested) {
        User staff = userService.getCurrentUser(staffId);
        if (staff.getRole() != Role.ADMIN && staff.getRole() != Role.COUNSELOR) {
            throw new ForbiddenException("Статистиката е за администратор и възпитатели.");
        }
        Dormitory dorm = staff.getRole() == Role.COUNSELOR && staff.getDormitory() != null ? staff.getDormitory() : requested;

        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, zone);
        Granularity granularity = StatsPeriods.granularity(period);
        Range current = StatsPeriods.current(period, today);
        Range previous = StatsPeriods.previous(period, today);
        Instant since = startOf(previous.from());
        Instant until = startOf(current.to().plusDays(1));

        // --- load everything once, for both periods -------------------------------------
        Presence presence = new Presence(statuses.findAllUpTo(until, dorm));
        List<RoomInspection> inspectionRows = inspections.findSince(previous.from(), dorm);
        List<DisciplinePenalty> penaltyRows = penalties.findForDormitory(dorm).stream().filter(DisciplinePenalty::isActive).toList();
        List<CleanupSession> doneRows = sessions.findForDormitory(dorm).stream().filter(s -> s.getStatus() == CleanupStatus.DONE).toList();
        List<RepairRequest> repairRows = repairs.findForStaff(dorm);
        List<SosAlert> sosRows = sosAlerts.findForStaff(List.of(SosStatus.values()), since, dorm);
        List<Visit> visitRows = visits.findForStaff(previous.from(), dorm);
        List<KitchenRequest> kitchenRows = kitchen.findByStatusSince(List.of(KitchenRequestStatus.APPROVED, KitchenRequestStatus.FINISHED), since)
                .stream()
                .filter(r -> dorm == null || r.getStudent().getDormitory() == dorm)
                .toList();

        StatsView.Totals totals = totals(current, granularity, now, presence, inspectionRows, penaltyRows, doneRows, repairRows, sosRows, visitRows, kitchenRows);
        StatsView.Totals previousTotals = totals(previous, granularity, now, presence, inspectionRows, penaltyRows, doneRows, repairRows, sosRows, visitRows, kitchenRows);

        // --- series for the current period ------------------------------------------------
        List<String> buckets = new ArrayList<>();
        Map<String, Integer> index = new HashMap<>();
        if (granularity == Granularity.HOUR) {
            for (int hour = 0; hour < 24; hour++) {
                String key = String.format("%02d", hour);
                index.put(key, buckets.size());
                buckets.add(key);
            }
        } else {
            for (LocalDate key : StatsPeriods.buckets(current, granularity)) {
                index.put(key.toString(), buckets.size());
                buckets.add(key.toString());
            }
        }
        int size = buckets.size();
        List<Double> presenceSeries = presenceSeries(current, granularity, now, presence, buckets);
        int[] passed = new int[size];
        int[] failed = new int[size];
        for (RoomInspection row : inspectionRows) {
            if (!current.contains(row.getInspectionDate())) {
                continue;
            }
            Integer i = index.get(granularity == Granularity.HOUR ? hourKey(row.getUpdatedAt()) : dayKey(row.getInspectionDate(), granularity));
            if (i != null) {
                if (row.isPassed()) {
                    passed[i]++;
                } else {
                    failed[i]++;
                }
            }
        }
        int[] given = new int[size];
        for (DisciplinePenalty row : penaltyRows) {
            if (current.contains(dateOf(row.getCreatedAt()))) {
                Integer i = index.get(keyOf(row.getCreatedAt(), granularity));
                if (i != null) {
                    given[i] += row.getAmount();
                }
            }
        }
        int[] done = new int[size];
        for (CleanupSession row : doneRows) {
            if (current.contains(row.getSessionDate())) {
                Integer i = index.get(granularity == Granularity.HOUR ? hourKey(row.getCreatedAt()) : dayKey(row.getSessionDate(), granularity));
                if (i != null) {
                    done[i]++;
                }
            }
        }
        int[] byHour = new int[24];
        for (KitchenRequest row : kitchenRows) {
            if (current.contains(dateOf(row.getCreatedAt()))) {
                byHour[row.getCreatedAt().atZone(zone).getHour()]++;
            }
        }
        Map<String, Integer> categories = new LinkedHashMap<>();
        for (RepairRequest row : repairRows) {
            if (current.contains(dateOf(row.getCreatedAt()))) {
                categories.merge(row.getCategory().getValue(), 1, Integer::sum);
            }
        }
        List<StatsView.Count> repairsByCategory = categories.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(e -> new StatsView.Count(e.getKey(), e.getValue()))
                .toList();

        // --- rankings of apartments by inspections -------------------------------------
        Map<String, int[]> apartments = new LinkedHashMap<>();
        for (RoomInspection row : inspectionRows) {
            if (current.contains(row.getInspectionDate())) {
                int[] counts = apartments.computeIfAbsent(row.getDormitory().getValue() + "|" + row.getUnit(), k -> new int[2]);
                counts[row.isPassed() ? 0 : 1]++;
            }
        }
        List<StatsView.Apartment> ranked = apartments.entrySet().stream()
                .map(e -> {
                    String[] parts = e.getKey().split("\\|", 2);
                    return new StatsView.Apartment(parts[0], parts[1], e.getValue()[0], e.getValue()[1]);
                })
                .toList();
        List<StatsView.Apartment> cleanest = ranked.stream()
                .filter(a -> a.passed() > 0)
                .sorted(Comparator.comparingInt(StatsView.Apartment::failed).thenComparing(Comparator.comparingInt(StatsView.Apartment::passed).reversed()))
                .limit(5)
                .toList();
        List<StatsView.Apartment> mostFailed = ranked.stream()
                .filter(a -> a.failed() > 0)
                .sorted(Comparator.comparingInt(StatsView.Apartment::failed).reversed())
                .limit(5)
                .toList();

        // --- recent evacuations -----------------------------------------------------------
        List<Evacuation> ended = evacuations.findEnded(dorm, Limit.of(5));
        Map<Long, List<EvacuationMark>> marks = ended.isEmpty() ? Map.of()
                : evacuationMarks.findForEvacuations(ended.stream().map(Evacuation::getId).toList()).stream()
                        .collect(Collectors.groupingBy(m -> m.getEvacuation().getId()));
        List<StatsView.EvacuationRun> runs = ended.stream()
                .map(e -> {
                    List<EvacuationMark> list = marks.getOrDefault(e.getId(), List.of());
                    return new StatsView.EvacuationRun(e.getStartedAt(), e.isDrill(),
                            Duration.between(e.getStartedAt(), e.getEndedAt()).getSeconds(),
                            (int) list.stream().filter(EvacuationMark::isOut).count(), list.size());
                })
                .toList();

        return new StatsView(period, granularity, dorm, current, previous, totals, previousTotals, buckets, presenceSeries,
                toList(passed), toList(failed), toList(given), toList(done), toList(byHour), repairsByCategory,
                cleanest, mostFailed, runs);
    }

    private StatsView.Totals totals(Range range, Granularity granularity, Instant now, Presence presence,
                                    List<RoomInspection> inspectionRows, List<DisciplinePenalty> penaltyRows,
                                    List<CleanupSession> doneRows, List<RepairRequest> repairRows, List<SosAlert> sosRows,
                                    List<Visit> visitRows, List<KitchenRequest> kitchenRows) {
        List<Double> samples = new ArrayList<>();
        if (granularity == Granularity.HOUR) {
            for (int hour = 0; hour < 24; hour++) {
                Instant at = range.to().atTime(hour, 59).atZone(zone).toInstant();
                if (!at.isAfter(now)) {
                    addIfKnown(samples, presence.share(at));
                }
            }
        } else {
            for (LocalDate day = range.from(); !day.isAfter(range.to()); day = day.plusDays(1)) {
                addIfKnown(samples, presence.share(dailySample(day, now)));
            }
        }
        int passed = 0;
        int failed = 0;
        for (RoomInspection row : inspectionRows) {
            if (range.contains(row.getInspectionDate())) {
                if (row.isPassed()) {
                    passed++;
                } else {
                    failed++;
                }
            }
        }
        int given = penaltyRows.stream().filter(p -> range.contains(dateOf(p.getCreatedAt()))).mapToInt(DisciplinePenalty::getAmount).sum();
        int done = (int) doneRows.stream().filter(s -> range.contains(s.getSessionDate())).count();
        int created = (int) repairRows.stream().filter(r -> range.contains(dateOf(r.getCreatedAt()))).count();
        List<RepairRequest> fixed = repairRows.stream()
                .filter(r -> r.getStatus() == RepairStatus.FIXED && r.getUpdatedAt() != null && range.contains(dateOf(r.getUpdatedAt())))
                .toList();
        Double fixHours = fixed.isEmpty() ? null
                : fixed.stream().mapToLong(r -> Duration.between(r.getCreatedAt(), r.getUpdatedAt()).toMinutes()).average().orElse(0) / 60.0;
        List<SosAlert> sos = sosRows.stream().filter(a -> range.contains(dateOf(a.getCreatedAt()))).toList();
        Double response = sos.stream().filter(a -> a.getAcknowledgedAt() != null)
                .mapToLong(a -> Duration.between(a.getCreatedAt(), a.getAcknowledgedAt()).getSeconds())
                .average().stream().boxed().findFirst().orElse(null);
        int guests = (int) visitRows.stream().filter(v -> v.getArrivedAt() != null && range.contains(dateOf(v.getArrivedAt()))).count();
        int kitchenCount = (int) kitchenRows.stream().filter(r -> range.contains(dateOf(r.getCreatedAt()))).count();
        Double presenceAvg = samples.isEmpty() ? null : samples.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        return new StatsView.Totals(presenceAvg, passed, failed, given, done, created, fixed.size(), fixHours, sos.size(), response, guests, kitchenCount);
    }

    private List<Double> presenceSeries(Range range, Granularity granularity, Instant now, Presence presence, List<String> buckets) {
        Map<String, List<Double>> byBucket = new HashMap<>();
        if (granularity == Granularity.HOUR) {
            for (int hour = 0; hour < 24; hour++) {
                Instant at = range.to().atTime(hour, 59).atZone(zone).toInstant();
                Double share = at.isAfter(now) ? null : presence.share(at);
                if (share != null) {
                    byBucket.computeIfAbsent(String.format("%02d", hour), k -> new ArrayList<>()).add(share);
                }
            }
        } else {
            for (LocalDate day = range.from(); !day.isAfter(range.to()); day = day.plusDays(1)) {
                Double share = presence.share(dailySample(day, now));
                if (share != null) {
                    byBucket.computeIfAbsent(dayKey(day, granularity), k -> new ArrayList<>()).add(share);
                }
            }
        }
        List<Double> series = new ArrayList<>();
        for (String key : buckets) {
            List<Double> values = byBucket.get(key);
            series.add(values == null ? null : values.stream().mapToDouble(Double::doubleValue).average().orElse(0));
        }
        return series;
    }

    private Instant dailySample(LocalDate day, Instant now) {
        Instant evening = day.atTime(DAILY_SAMPLE).atZone(zone).toInstant();
        return evening.isAfter(now) ? now : evening;
    }

    private static void addIfKnown(List<Double> samples, Double value) {
        if (value != null) {
            samples.add(value);
        }
    }

    private Instant startOf(LocalDate date) {
        return date.atStartOfDay(zone).toInstant();
    }

    private LocalDate dateOf(Instant instant) {
        return instant == null ? null : instant.atZone(zone).toLocalDate();
    }

    private String hourKey(Instant instant) {
        return instant == null ? null : String.format("%02d", instant.atZone(zone).getHour());
    }

    private static String dayKey(LocalDate date, Granularity granularity) {
        return StatsPeriods.bucketOf(date, granularity).toString();
    }

    private String keyOf(Instant instant, Granularity granularity) {
        if (instant == null) {
            return null;
        }
        return granularity == Granularity.HOUR ? hourKey(instant) : dayKey(dateOf(instant), granularity);
    }

    private static List<Integer> toList(int[] values) {
        List<Integer> list = new ArrayList<>(values.length);
        for (int value : values) {
            list.add(value);
        }
        return list;
    }

    /**
     * Who was in the dorm at a given moment, from the status history: signing in puts a student in,
     * an approved sign-out takes them out (at the moment it was approved). Students with no status
     * yet are not counted.
     */
    private static final class Presence {
        private final Map<Long, List<Instant>> times = new HashMap<>();
        private final Map<Long, List<Boolean>> inside = new HashMap<>();

        Presence(List<StudentStatus> rows) {
            record Event(Long student, Instant at, boolean in) {
            }
            List<Event> events = new ArrayList<>();
            for (StudentStatus row : rows) {
                if (row.getStatus() == EnrollmentStatus.ENROLLED) {
                    events.add(new Event(row.getStudent().getId(), row.getTimestamp(), true));
                } else if (row.getApprovalStatus() == ApprovalStatus.APPROVED) {
                    Instant at = row.getApprovedAt() != null ? row.getApprovedAt() : row.getTimestamp();
                    events.add(new Event(row.getStudent().getId(), at, false));
                }
            }
            events.stream()
                    .filter(e -> e.at() != null)
                    .sorted(Comparator.comparing(Event::at))
                    .forEach(e -> {
                        times.computeIfAbsent(e.student(), k -> new ArrayList<>()).add(e.at());
                        inside.computeIfAbsent(e.student(), k -> new ArrayList<>()).add(e.in());
                    });
        }

        /** Share (0..1) of students known at {@code at} who were in the dorm, or null if none is known. */
        Double share(Instant at) {
            int known = 0;
            int in = 0;
            for (Map.Entry<Long, List<Instant>> entry : times.entrySet()) {
                List<Instant> list = entry.getValue();
                int last = -1;
                int lo = 0;
                int hi = list.size() - 1;
                while (lo <= hi) {
                    int mid = (lo + hi) >>> 1;
                    if (!list.get(mid).isAfter(at)) {
                        last = mid;
                        lo = mid + 1;
                    } else {
                        hi = mid - 1;
                    }
                }
                if (last >= 0) {
                    known++;
                    if (inside.get(entry.getKey()).get(last)) {
                        in++;
                    }
                }
            }
            return known == 0 ? null : (double) in / known;
        }
    }
}
