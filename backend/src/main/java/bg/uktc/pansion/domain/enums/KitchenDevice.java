package bg.uktc.pansion.domain.enums;

import java.time.Duration;
import java.util.Arrays;

/**
 * Every device in the shared kitchen and laundry room. Each one is booked on its own and frees
 * itself automatically after {@link #maxUse()} in case the student forgets to release it.
 */
public enum KitchenDevice implements PersistableEnum {
    STOVE_1("stove1", Group.COOKING, Duration.ofHours(2)),
    STOVE_2("stove2", Group.COOKING, Duration.ofHours(2)),
    STOVE_3("stove3", Group.COOKING, Duration.ofHours(2)),
    STOVE_4("stove4", Group.COOKING, Duration.ofHours(2)),
    OVEN("oven", Group.COOKING, Duration.ofHours(4)),
    MICROWAVE("microwave", Group.COOKING, Duration.ofMinutes(10)),
    WASHER_1("washer1", Group.LAUNDRY, Duration.ofHours(3)),
    WASHER_2("washer2", Group.LAUNDRY, Duration.ofHours(3)),
    WASHER_3("washer3", Group.LAUNDRY, Duration.ofHours(3)),
    DRYER("dryer", Group.LAUNDRY, Duration.ofHours(3));

    public enum Group { COOKING, LAUNDRY }

    private final String value;
    private final Group group;
    private final Duration maxUse;

    KitchenDevice(String value, Group group, Duration maxUse) {
        this.value = value;
        this.group = group;
        this.maxUse = maxUse;
    }

    @Override
    public String getValue() {
        return value;
    }

    public Group group() {
        return group;
    }

    public Duration maxUse() {
        return maxUse;
    }

    public static KitchenDevice fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown device: null");
        }
        return Arrays.stream(values())
                .filter(device -> device.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown device: " + value));
    }
}
