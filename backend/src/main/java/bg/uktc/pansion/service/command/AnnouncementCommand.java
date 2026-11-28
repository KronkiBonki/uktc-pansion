package bg.uktc.pansion.service.command;

import bg.uktc.pansion.domain.enums.Dormitory;

import java.time.LocalDate;

/** {@code dormitory = null} means everyone; {@code visibleUntil = null} means no end date. */
public record AnnouncementCommand(
        String title,
        String body,
        Dormitory dormitory,
        boolean important,
        LocalDate visibleUntil,
        boolean sendEmail
) {
}
