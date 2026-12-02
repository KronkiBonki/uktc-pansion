package bg.uktc.pansion.notification.event;

import bg.uktc.pansion.domain.enums.Dormitory;

import java.util.List;

/** A student reported noise from a room. */
public record NoiseReportedEvent(
        String room,
        Dormitory dormitory,
        String note,
        String reporterName,
        String reporterRoom,
        List<String> staffEmails
) {
}
