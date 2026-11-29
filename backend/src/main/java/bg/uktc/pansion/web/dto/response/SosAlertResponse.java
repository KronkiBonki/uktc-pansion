package bg.uktc.pansion.web.dto.response;

import java.time.Instant;

public record SosAlertResponse(
        Long id,
        Long student_id,
        String student_name,
        String student_room,
        String student_dormitory,
        String student_avatar,
        String category,
        String message,
        String status,
        String acknowledged_by_name,
        Instant acknowledged_at,
        String resolved_by_name,
        Instant resolved_at,
        String resolution_note,
        Instant created_at
) {
}
