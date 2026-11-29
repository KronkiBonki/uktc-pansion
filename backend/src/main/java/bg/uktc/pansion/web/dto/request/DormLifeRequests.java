package bg.uktc.pansion.web.dto.request;

import java.time.LocalDate;

public final class DormLifeRequests {

    private DormLifeRequests() {
    }

    public record ReportSick(String note) {
    }

    /** {@code visit_time}: optional "HH:mm". */
    public record RequestVisit(String guest_name, String relation, LocalDate visit_date, String visit_time, String note) {
    }

    /** {@code status}: "approved", "rejected", "inside", "left" (staff) or "cancelled" (the student). */
    public record MoveVisit(String status) {
    }
}
