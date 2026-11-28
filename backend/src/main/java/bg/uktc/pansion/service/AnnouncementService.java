package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.Announcement;
import bg.uktc.pansion.service.command.AnnouncementCommand;

import java.util.List;

/** Announcements board. */
public interface AnnouncementService {

    /** What the user should see now (their dorm + everyone, not expired). */
    List<Announcement> listVisible(Long userId);

    /** What the user can edit: admins see all (expired too), other posters their own. */
    List<Announcement> listManaged(Long userId);

    Announcement create(Long userId, AnnouncementCommand command);

    Announcement update(Long userId, Long announcementId, AnnouncementCommand command);

    void delete(Long userId, Long announcementId);
}
