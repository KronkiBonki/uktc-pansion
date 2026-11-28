package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.time.LocalDate;

/** {@code audience}: "all", "1" or "2". */
public record AnnouncementResponse(
        Long id,
        String title,
        String body,
        String audience,
        boolean important,
        LocalDate visible_until,
        boolean emailed,
        Long author_id,
        String author_name,
        String author_role,
        String author_avatar,
        Instant created_at,
        Instant updated_at
) {
}
