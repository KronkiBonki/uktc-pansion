package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** A noise report is open until a counselor checks it. */
public enum NoiseReportStatus implements PersistableEnum {
    OPEN("open"),
    HANDLED("handled");

    private final String value;

    NoiseReportStatus(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public static NoiseReportStatus fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown NoiseReportStatus: null");
        }
        return Arrays.stream(values())
                .filter(item -> item.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown NoiseReportStatus: " + value));
    }
}
