package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.util.List;

/** {@code in_use}: at least one device is in use now. */
public record KitchenRequestResponse(
        Long id,
        Long student_id,
        String student_name,
        String student_room,
        String student_dormitory,
        List<Device> devices,
        String note,
        String status,
        boolean in_use,
        String reviewed_by_name,
        Instant reviewed_at,
        Instant finished_at,
        Instant created_at
) {
    /** {@code release_at}: when the device frees itself (null until approved). */
    public record Device(String device, String group, boolean released, boolean in_use, Instant release_at) {
    }
}
