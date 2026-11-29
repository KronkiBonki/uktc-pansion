package bg.uktc.pansion.notification.event;

import bg.uktc.pansion.domain.enums.Dormitory;

import java.util.List;

/** An evacuation started; everyone in that dorm and all staff are emailed. */
public record EvacuationStartedEvent(Dormitory dormitory, boolean drill, String startedBy, List<String> emails) {
}
