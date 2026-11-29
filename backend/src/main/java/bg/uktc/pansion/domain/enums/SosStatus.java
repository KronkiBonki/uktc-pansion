package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** open -> acknowledged ("Идвам") -> resolved; an open alert can also be resolved directly. */
public enum SosStatus implements PersistableEnum {
    OPEN("open"),
    ACKNOWLEDGED("acknowledged"),
    RESOLVED("resolved");

    private final String value;

    SosStatus(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public boolean isActive() {
        return this != RESOLVED;
    }

    public static SosStatus fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown SOS status: null");
        }
        return Arrays.stream(values())
                .filter(status -> status.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown SOS status: " + value));
    }
}
