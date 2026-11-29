package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.util.List;

/** {@code can_review}: the viewer may approve/reject (admins and dorm 1 counselors). */
public record KitchenSnapshotResponse(
        boolean staff_view,
        boolean can_review,
        List<DeviceState> devices,
        List<KitchenRequestResponse> pending,
        List<KitchenRequestResponse> active,
        List<KitchenRequestResponse> mine
) {
    /** {@code used_by} is null when the device is free; {@code until}: when it frees itself. */
    public record DeviceState(String device, String group, UsedBy used_by, Instant until) {
    }

    public record UsedBy(Long request_id, String student_name, String student_room, String student_dormitory) {
    }
}
