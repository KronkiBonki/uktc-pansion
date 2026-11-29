package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** pending -> approved -> finished; or rejected (by staff) / cancelled (by the student while pending). */
public enum KitchenRequestStatus implements PersistableEnum {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected"),
    FINISHED("finished"),
    CANCELLED("cancelled");

    private final String value;

    KitchenRequestStatus(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public static KitchenRequestStatus fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown status: null");
        }
        return Arrays.stream(values())
                .filter(status -> status.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown status: " + value));
    }
}
