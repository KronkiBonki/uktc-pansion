package bg.uktc.pansion.web.dto.request;

/** Request bodies for оборки, noise reports and the dorm rules. */
public final class DisciplineRequests {

    private DisciplineRequests() {
    }

    /** {@code reason}: "noise", "curfew", "dirty_room", "behavior" or "other". */
    public record GivePenalty(Long student_id, Integer amount, String reason, String note) {
    }

    public record CancelPenalty(String note) {
    }

    /** {@code status}: "done" or "missed". */
    public record MarkCleanup(Long student_id, String status) {
    }

    public record ReportNoise(String room, String note) {
    }

    public record HandleNoise(String note) {
    }

    public record UpdateRules(String body) {
    }
}
