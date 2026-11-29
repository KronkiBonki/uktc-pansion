package bg.uktc.pansion.notification.event;

import bg.uktc.pansion.domain.enums.Dormitory;

import java.util.List;

/** A student reached another 10 оборки in total; the admins are emailed. */
public record PenaltyNoticeEvent(
        String studentName,
        String studentRoom,
        Dormitory dormitory,
        int totalGiven,
        int remaining,
        List<String> adminEmails
) {
}
