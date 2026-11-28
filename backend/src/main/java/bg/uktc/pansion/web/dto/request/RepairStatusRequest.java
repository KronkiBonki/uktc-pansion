package bg.uktc.pansion.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/** {@code comment} is required when rejecting. */
public record RepairStatusRequest(
        @NotBlank(message = "Изберете статус.") String status,
        String comment
) {
}
