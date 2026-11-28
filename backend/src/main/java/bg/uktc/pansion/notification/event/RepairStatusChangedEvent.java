package bg.uktc.pansion.notification.event;

import bg.uktc.pansion.domain.enums.RepairStatus;

/** Published when staff move a repair request to a new status. */
public record RepairStatusChangedEvent(
        String studentEmail,
        String studentName,
        String location,
        String description,
        RepairStatus status,
        String comment,
        String staffName
) {
}
