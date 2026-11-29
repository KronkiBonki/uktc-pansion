package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * The statistics page. {@code granularity}: "hour" (buckets "00".."23"), "day" (dates), "week"
 * (the Monday of each week) or "month" (the 1st of each month). {@code presence} values are 0..1
 * or null where nothing is known.
 */
public record StatsResponse(
        String period,
        String granularity,
        String dormitory,
        LocalDate from,
        LocalDate to,
        LocalDate previous_from,
        LocalDate previous_to,
        Totals totals,
        Totals previous,
        List<String> buckets,
        List<Double> presence,
        List<Integer> inspections_passed,
        List<Integer> inspections_failed,
        List<Integer> cleanups_given,
        List<Integer> cleanups_done,
        List<Integer> kitchen_by_hour,
        List<Count> repairs_by_category,
        List<Apartment> cleanest,
        List<Apartment> most_failed,
        List<Evacuation> evacuations
) {
    public record Totals(
            Double presence,
            int inspections_passed,
            int inspections_failed,
            int cleanups_given,
            int cleanups_done,
            int repairs_created,
            int repairs_fixed,
            Double repair_fix_hours,
            int sos_alerts,
            Double sos_response_seconds,
            int guests,
            int kitchen_requests
    ) {
    }

    public record Count(String key, int count) {
    }

    public record Apartment(String dormitory, String unit, int passed, int failed) {
    }

    public record Evacuation(Instant started_at, boolean drill, long seconds, int out, int total) {
    }
}
