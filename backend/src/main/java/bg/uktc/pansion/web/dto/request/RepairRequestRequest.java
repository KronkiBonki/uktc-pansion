package bg.uktc.pansion.web.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RepairRequestRequest(
        @NotBlank(message = "Моля, посочете стая или място.") String location,
        @NotBlank(message = "Моля, изберете вид на проблема.") String category,
        @NotBlank(message = "Моля, опишете проблема.") String description,
        Boolean urgent
) {
}
