package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** An apartment on the inspection board; {@code today} is null until it has been inspected. */
public record ApartmentResponse(
        String dormitory,
        String unit,
        List<Resident> residents,
        Inspection today,
        List<Day> week,
        long failed_days,
        boolean repeat_offender,
        LocalDate date
) {
    public record Resident(Long id, String name, String room, String bedroom) {
    }

    public record Inspection(
            Long id,
            LocalDate date,
            boolean passed,
            boolean recheck,
            int attempts,
            String inspector_name,
            Instant updated_at,
            List<Part> parts
    ) {
    }

    public record Part(String part, String rating, String note) {
    }

    public record Day(LocalDate date, boolean passed) {
    }
}
