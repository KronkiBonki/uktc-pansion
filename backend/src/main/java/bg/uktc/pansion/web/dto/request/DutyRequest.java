package bg.uktc.pansion.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/** {@code dormitory}: "1", "2" or "both". */
public record DutyRequest(@NotBlank(message = "Изберете общежитие.") String dormitory) {
}
