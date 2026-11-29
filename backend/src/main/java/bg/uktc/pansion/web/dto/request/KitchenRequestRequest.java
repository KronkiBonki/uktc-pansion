package bg.uktc.pansion.web.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** {@code devices}: e.g. ["oven", "stove2", "washer1", "dryer"]. */
public record KitchenRequestRequest(
        @NotEmpty(message = "Изберете поне един уред или машина.") List<String> devices,
        String note
) {
}
