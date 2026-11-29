package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.service.support.StatsPeriods;

import java.time.Instant;
import java.util.List;

/** Everything the statistics page shows for one period and dorm scope ({@code dormitory} null = both). */
public record StatsView(
        StatsPeriods.Period period,
        StatsPeriods.Granularity granularity,
        Dormitory dormitory,
        StatsPeriods.Range current,
        StatsPeriods.Range previous,
        Totals totals,
        Totals previousTotals,
        List<String> buckets,
        List<Double> presence,
        List<Integer> inspectionsPassed,
        List<Integer> inspectionsFailed,
        List<Integer> cleanupsGiven,
        List<Integer> cleanupsDone,
        List<Integer> kitchenByHour,
        List<Count> repairsByCategory,
        List<Apartment> cleanest,
        List<Apartment> mostFailed,
        List<EvacuationRun> evacuations
) {
    /** {@code presence} and averages are null when there is no data for the period. */
    public record Totals(
            Double presence,
            int inspectionsPassed,
            int inspectionsFailed,
            int cleanupsGiven,
            int cleanupsDone,
            int repairsCreated,
            int repairsFixed,
            Double repairFixHours,
            int sosAlerts,
            Double sosResponseSeconds,
            int guests,
            int kitchenRequests
    ) {
    }

    public record Count(String key, int count) {
    }

    public record Apartment(String dormitory, String unit, int passed, int failed) {
    }

    public record EvacuationRun(Instant startedAt, boolean drill, long seconds, int out, int total) {
    }
}
