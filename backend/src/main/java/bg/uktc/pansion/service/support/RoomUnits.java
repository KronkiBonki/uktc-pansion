package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.InspectionPart;

import java.util.Locale;

/**
 * Rooms are written like "217М" (малка) or "217Г" (голяма): both belong to apartment "217".
 * Latin M/G are accepted too, since they look the same on a keyboard.
 */
public final class RoomUnits {

    private RoomUnits() {
    }

    /** "217М" -> "217", "217-Г" -> "217", "217" -> "217"; {@code null} for an empty room. */
    public static String unitOf(String room) {
        if (room == null || room.isBlank()) {
            return null;
        }
        String value = room.trim().toUpperCase(Locale.ROOT);
        int end = value.length();
        while (end > 0 && (Character.isLetter(value.charAt(end - 1)) || value.charAt(end - 1) == '-')) {
            end--;
        }
        String unit = value.substring(0, end);
        return unit.isEmpty() ? value : unit;
    }

    /** Which bedroom a room is: М/M = малка, Г/G = голяма, anything else = unknown ({@code null}). */
    public static InspectionPart bedroomOf(String room) {
        if (room == null || room.isBlank()) {
            return null;
        }
        char last = room.trim().toUpperCase(Locale.ROOT).charAt(room.trim().length() - 1);
        return switch (last) {
            case 'М', 'M' -> InspectionPart.SMALL;
            case 'Г', 'G' -> InspectionPart.BIG;
            default -> null;
        };
    }
}
