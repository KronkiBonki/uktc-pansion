package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.ForbiddenException;
import org.springframework.stereotype.Component;

/**
 * Who may post announcements, to whom, and who may change them.
 *
 * <ul>
 *   <li>Admins and maintenance workers post to everyone or to either dorm.</li>
 *   <li>Counselors post only to their own dorm.</li>
 *   <li>Authors edit/delete their own announcements; admins edit/delete any.</li>
 * </ul>
 */
@Component
public class AnnouncementPolicy {

    /** The dorm the announcement goes to ({@code null} = everyone); throws when the poster may not use it. */
    public Dormitory resolveTarget(Role posterRole, Dormitory posterDormitory, Dormitory requested) {
        if (posterRole == null || !posterRole.canPostAnnouncements()) {
            throw new ForbiddenException("Нямате право да публикувате съобщения.");
        }
        if (posterRole == Role.COUNSELOR && posterDormitory != null && requested != posterDormitory) {
            throw new ForbiddenException("Възпитателите публикуват само за своето общежитие.");
        }
        return requested;
    }

    public boolean canModify(Role actorRole, Long actorId, Long authorId) {
        if (actorRole == Role.ADMIN) {
            return true;
        }
        return actorRole != null && actorRole.canPostAnnouncements() && authorId != null && authorId.equals(actorId);
    }
}
