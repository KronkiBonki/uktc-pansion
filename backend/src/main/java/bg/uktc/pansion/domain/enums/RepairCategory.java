package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** What kind of thing is broken. */
public enum RepairCategory implements PersistableEnum {
    DOOR("door"),
    WINDOW("window"),
    HEATING("heating"),
    PLUMBING("plumbing"),
    ELECTRICITY("electricity"),
    FURNITURE("furniture"),
    INTERNET("internet"),
    OTHER("other");

    private final String value;

    RepairCategory(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    /**
     * Heating, water and electricity problems are always urgent: they can flood a room or leave
     * students without heat or light. Students no longer mark urgency themselves.
     */
    public boolean isUrgent() {
        return this == HEATING || this == PLUMBING || this == ELECTRICITY;
    }

    public static RepairCategory fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown repair category: null");
        }
        return Arrays.stream(values())
                .filter(category -> category.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown repair category: " + value));
    }
}
