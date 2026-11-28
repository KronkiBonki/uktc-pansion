package bg.uktc.pansion.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * {@code audience}: "all", "1" or "2". {@code visibleUntil}: YYYY-MM-DD or empty for no end date.
 * {@code sendEmail} only matters when creating.
 */
public record AnnouncementRequest(
        @NotBlank(message = "Заглавието е задължително.") String title,
        @NotBlank(message = "Текстът е задължителен.") String body,
        String audience,
        Boolean important,
        String visibleUntil,
        Boolean sendEmail
) {
}
