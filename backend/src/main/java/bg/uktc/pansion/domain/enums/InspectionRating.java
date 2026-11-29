package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** How clean one part of an apartment is. A single DIRTY part fails the whole apartment. */
public enum InspectionRating implements PersistableEnum {
    CLEAN("clean"),
    OK("ok"),
    DIRTY("dirty");

    private final String value;

    InspectionRating(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public static InspectionRating fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown rating: null");
        }
        return Arrays.stream(values())
                .filter(rating -> rating.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown rating: " + value));
    }
}
