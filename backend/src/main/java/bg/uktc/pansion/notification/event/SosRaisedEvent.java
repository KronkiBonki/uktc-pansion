package bg.uktc.pansion.notification.event;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.SosCategory;

import java.util.List;

/** Published when a student presses SOS; staff on duty in their dorm are emailed immediately. */
public record SosRaisedEvent(
        String studentName,
        String studentRoom,
        Dormitory dormitory,
        SosCategory category,
        String message,
        List<String> staffEmails
) {
}
