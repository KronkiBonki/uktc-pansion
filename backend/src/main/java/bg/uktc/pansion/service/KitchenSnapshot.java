package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.enums.KitchenDevice;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Kitchen/laundry state for one viewer. Everyone sees which devices are taken; staff also get the
 * pending and active requests; students get their own recent requests.
 *
 * @param inUse        per request id: which of its devices are in use now and until when
 */
public record KitchenSnapshot(
        boolean staffView,
        boolean canReview,
        List<DeviceState> devices,
        List<KitchenRequest> pending,
        List<KitchenRequest> active,
        List<KitchenRequest> mine,
        Map<Long, Map<KitchenDevice, Instant>> inUse
) {
    /** {@code usedBy} is null when the device is free; {@code until} is its automatic release time. */
    public record DeviceState(KitchenDevice device, KitchenRequest usedBy, Instant until) {
    }
}
