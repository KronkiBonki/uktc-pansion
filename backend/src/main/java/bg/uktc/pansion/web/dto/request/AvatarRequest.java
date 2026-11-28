package bg.uktc.pansion.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/** A square profile picture as a data URL, e.g. {@code data:image/jpeg;base64,...}. */
public record AvatarRequest(@NotBlank(message = "Изберете снимка.") String image) {
}
