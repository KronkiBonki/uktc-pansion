package bg.uktc.pansion.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/** {@code category}: "sick", "injury", "room", "safety" or "other". */
public record SosRequest(
        @NotBlank(message = "Изберете какво се е случило.") String category,
        String message
) {
}
