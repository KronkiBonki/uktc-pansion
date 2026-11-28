package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** Lifecycle of a repair request: new -> in progress -> fixed, or rejected with a reason. */
public enum RepairStatus implements PersistableEnum {
    NEW("new"),
    IN_PROGRESS("in_progress"),
    FIXED("fixed"),
    REJECTED("rejected");

    private final String value;

    RepairStatus(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    /** Fixed and rejected requests are closed; they can no longer change. */
    public boolean isClosed() {
        return this == FIXED || this == REJECTED;
    }

    /**
     * Allowed moves: an open request can go forward (new -> in progress -> fixed) or be rejected;
     * it never goes back to "new", and a closed request never changes again.
     */
    public boolean canMoveTo(RepairStatus target) {
        if (target == null || target == this || isClosed()) {
            return false;
        }
        return target != NEW;
    }

    public static RepairStatus fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown repair status: null");
        }
        return Arrays.stream(values())
                .filter(status -> status.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown repair status: " + value));
    }
}
