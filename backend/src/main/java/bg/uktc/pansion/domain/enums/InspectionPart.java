package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** The parts of an apartment: two bedrooms (малка/голяма) and the shared corridor, toilet and bathroom. */
public enum InspectionPart implements PersistableEnum {
    SMALL("small"),
    BIG("big"),
    CORRIDOR("corridor"),
    TOILET("toilet"),
    BATHROOM("bathroom");

    private final String value;

    InspectionPart(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public static InspectionPart fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown part: null");
        }
        return Arrays.stream(values())
                .filter(part -> part.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown part: " + value));
    }
}
