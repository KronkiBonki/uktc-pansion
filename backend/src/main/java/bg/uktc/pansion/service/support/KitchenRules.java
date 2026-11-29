package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.KitchenDevice;
import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Set;

/**
 * Rules for the shared kitchen and laundry room.
 *
 * <ul>
 *   <li>A request asks for one or more devices (stoves, oven, microwave, washers, dryer).</li>
 *   <li>The kitchen is in dorm 1's building, so only admins and counselors on duty in dorm 1
 *       (or in both dorms) approve requests.</li>
 *   <li>An approved device counts as "in use" until it is freed by hand, or automatically after
 *       its own time limit ({@link KitchenDevice#maxUse()}).</li>
 * </ul>
 */
@Component
public class KitchenRules {

    public void validateDevices(Set<KitchenDevice> devices) {
        if (devices == null || devices.isEmpty()) {
            throw new BadRequestException("Изберете поне един уред или машина.");
        }
    }

    /** Admins, and counselors on duty in dorm 1 or in both dorms (dormitory null). */
    public boolean canReview(Role role, Dormitory dutyDormitory) {
        if (role == Role.ADMIN) {
            return true;
        }
        return role == Role.COUNSELOR && (dutyDormitory == null || dutyDormitory == Dormitory.ONE);
    }

    /** When an approved device frees itself if nobody releases it. */
    public Instant autoReleaseAt(KitchenDevice device, Instant approvedAt) {
        return approvedAt.plus(device.maxUse());
    }

    /** True while the device is approved, not released by hand and not past its time limit. */
    public boolean deviceInUse(KitchenRequestStatus status, KitchenDevice device, Instant approvedAt,
                               Instant releasedAt, Instant now) {
        if (status != KitchenRequestStatus.APPROVED || approvedAt == null || releasedAt != null) {
            return false;
        }
        return now.isBefore(autoReleaseAt(device, approvedAt));
    }
}
