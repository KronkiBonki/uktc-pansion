package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** A morning оборка: done, or the student did not show up. */
public enum CleanupStatus implements PersistableEnum {
    DONE("done"),
    MISSED("missed");

    private final String value;

    CleanupStatus(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public static CleanupStatus fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown CleanupStatus: null");
        }
        return Arrays.stream(values())
                .filter(item -> item.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown CleanupStatus: " + value));
    }
}
