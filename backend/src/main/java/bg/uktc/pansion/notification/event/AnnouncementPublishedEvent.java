package bg.uktc.pansion.notification.event;

import java.util.List;

/** Published when someone posts an announcement and asks for it to be emailed. */
public record AnnouncementPublishedEvent(
        String title,
        String body,
        boolean important,
        String authorName,
        List<String> recipientEmails
) {
}
