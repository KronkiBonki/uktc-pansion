package bg.uktc.pansion.notification.event;

import bg.uktc.pansion.domain.enums.Dormitory;

import java.util.List;

/** Someone reported noise from a room. The reporter is never included. */
public record NoiseReportedEvent(
        String room,
        Dormitory dormitory,
        String note,
        List<String> staffEmails
) {
}
