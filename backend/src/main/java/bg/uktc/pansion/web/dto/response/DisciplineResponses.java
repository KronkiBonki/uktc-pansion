package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Response bodies for оборки, noise reports and the dorm rules. */
public final class DisciplineResponses {

    private DisciplineResponses() {
    }

    /** {@code penalties} and {@code sessions} are only filled on detail views. */
    public record Student(
            Long student_id,
            String student_name,
            String student_room,
            String student_dormitory,
            int given,
            int done,
            int missed,
            int remaining,
            Session today,
            String last_reason,
            Instant last_given_at,
            List<Penalty> penalties,
            List<Session> sessions
    ) {
    }

    public record Penalty(
            Long id,
            int amount,
            String reason,
            String note,
            String given_by_name,
            Instant created_at,
            boolean active,
            String cancelled_by_name,
            Instant cancelled_at,
            String cancel_note
    ) {
    }

    public record Session(Long id, LocalDate date, String status, String marked_by_name) {
    }

    public record Saved(String message, Student student) {
    }

    /** The reporter is deliberately never included. */
    public record Noise(
            Long id,
            String room,
            String dormitory,
            String note,
            String reporter_name,
            String reporter_room,
            String status,
            String handled_by_name,
            Instant handled_at,
            String handled_note,
            Instant created_at
    ) {
    }

    public record NoiseSaved(String message, Noise report) {
    }

    public record Rules(
            Long id,
            String body,
            String updated_by_name,
            Instant updated_at,
            boolean acknowledged,
            Integer confirmed_count,
            Integer student_count,
            List<Person> not_confirmed
    ) {
    }

    public record Person(Long id, String name, String room, String dormitory) {
    }
}
