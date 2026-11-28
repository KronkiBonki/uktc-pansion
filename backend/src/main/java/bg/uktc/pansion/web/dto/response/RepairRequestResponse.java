package bg.uktc.pansion.web.dto.response;

import java.time.Instant;

public record RepairRequestResponse(
        Long id,
        Long student_id,
        String student_name,
        String dormitory,
        String student_room,
        String location,
        String category,
        String description,
        boolean urgent,
        String status,
        String staff_comment,
        String handled_by_name,
        Instant created_at,
        Instant updated_at
) {
}
