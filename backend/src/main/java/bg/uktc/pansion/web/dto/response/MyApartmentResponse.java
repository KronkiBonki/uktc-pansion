package bg.uktc.pansion.web.dto.response;

/** A student's apartment; {@code apartment} is null when the admin has not set their room yet. */
public record MyApartmentResponse(String my_bedroom, ApartmentResponse apartment) {
}
