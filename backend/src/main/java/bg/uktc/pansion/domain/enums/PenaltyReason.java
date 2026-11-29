package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** Why a student got оборки. MISSED is added automatically when they skip a morning. */
public enum PenaltyReason implements PersistableEnum {
    NOISE("noise"),
    CURFEW("curfew"),
    DIRTY_ROOM("dirty_room"),
    BEHAVIOR("behavior"),
    OTHER("other"),
    MISSED("missed");

    private final String value;

    PenaltyReason(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public static PenaltyReason fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Unknown PenaltyReason: null");
        }
        return Arrays.stream(values())
                .filter(item -> item.value.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown PenaltyReason: " + value));
    }
}
