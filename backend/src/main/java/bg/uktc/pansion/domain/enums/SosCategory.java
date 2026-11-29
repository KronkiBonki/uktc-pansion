package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** What kind of help the student needs. */
public enum SosCategory implements PersistableEnum {
    SICK("sick"),
    INJURY("injury"),
    ROOM("room"),
    SAFETY("safety"),
    OTHER("other");

    private final String value;

    SosCategory(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public static SosCategory fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown SOS category: null");
        }
        return Arrays.stream(values())
                .filter(category -> category.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown SOS category: " + value));
    }
}
