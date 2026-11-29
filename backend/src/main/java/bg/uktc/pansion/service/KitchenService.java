package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.enums.KitchenDevice;

import java.util.Set;

/** Shared kitchen and laundry room: requests for devices, approvals and device status. */
public interface KitchenService {

    KitchenSnapshot snapshot(Long userId);

    KitchenRequest create(Long studentId, Set<KitchenDevice> devices, String note);

    /** Admins and counselors on duty in dorm 1 (the kitchen is in dorm 1's building). */
    KitchenRequest review(Long staffId, Long requestId, boolean approve);

    /** Frees every device of the request (the student, or staff). */
    KitchenRequest finish(Long userId, Long requestId);

    /** Frees one device of the request (the student, or staff). */
    KitchenRequest releaseDevice(Long userId, Long requestId, KitchenDevice device);

    /** The student withdraws a request that has not been approved yet. */
    KitchenRequest cancel(Long studentId, Long requestId);
}
