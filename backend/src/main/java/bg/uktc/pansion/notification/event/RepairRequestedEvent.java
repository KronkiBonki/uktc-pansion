package bg.uktc.pansion.notification.event;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.RepairCategory;

import java.util.List;

/** Published when a student reports a problem that needs fixing. */
public record RepairRequestedEvent(
        String studentEmail,
        String studentName,
        Dormitory dormitory,
        String location,
        RepairCategory category,
        String description,
        boolean urgent,
        List<String> staffEmails
) {
}
