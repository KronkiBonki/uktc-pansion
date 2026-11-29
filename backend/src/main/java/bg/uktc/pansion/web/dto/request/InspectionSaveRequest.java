package bg.uktc.pansion.web.dto.request;

import java.util.List;

/**
 * {@code dormitory}: "1" or "2"; {@code unit}: the apartment, e.g. "217";
 * {@code parts}: one entry per part ("small", "big", "corridor", "toilet", "bathroom") with
 * {@code rating} "clean", "ok" or "dirty"; {@code recheck}: come back later today if it failed.
 */
public record InspectionSaveRequest(
        String dormitory,
        String unit,
        List<Part> parts,
        Boolean recheck
) {
    public record Part(String part, String rating, String note) {
    }
}
