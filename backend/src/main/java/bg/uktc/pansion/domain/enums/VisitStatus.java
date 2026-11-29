package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/**
 * pending -> approved -> inside -> left. A pending visit can also be rejected, and the student
 * can cancel a visit until the guest has arrived.
 */
public enum VisitStatus implements PersistableEnum {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected"),
    INSIDE("inside"),
    LEFT("left"),
    CANCELLED("cancelled");

    private final String value;

    VisitStatus(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public boolean canMoveTo(VisitStatus next) {
        return switch (this) {
            case PENDING -> next == APPROVED || next == REJECTED || next == CANCELLED;
            case APPROVED -> next == INSIDE || next == CANCELLED;
            case INSIDE -> next == LEFT;
            default -> false;
        };
    }

    /** Still waiting for something to happen (counts as an upcoming or current visit). */
    public boolean isOpen() {
        return this == PENDING || this == APPROVED || this == INSIDE;
    }

    public static VisitStatus fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown visit status: null");
        }
        return Arrays.stream(values())
                .filter(status -> status.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown visit status: " + value));
    }
}
