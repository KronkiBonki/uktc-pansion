package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.time.LocalDate;

public final class DormLifeResponses {

    private DormLifeResponses() {
    }

    public record Sick(Long id, Long student_id, String student_name, String student_room, String student_dormitory,
                       LocalDate date, String note, Instant created_at) {
    }

    public record MySick(boolean sick, Sick report) {
    }

    public record Visit(
            Long id,
            Long student_id,
            String student_name,
            String student_room,
            String student_dormitory,
            String guest_name,
            String relation,
            LocalDate visit_date,
            String visit_time,
            String note,
            String status,
            String reviewed_by_name,
            Instant reviewed_at,
            Instant arrived_at,
            Instant left_at,
            Instant created_at
    ) {
    }

    public record VisitSaved(String message, Visit visit) {
    }
}
