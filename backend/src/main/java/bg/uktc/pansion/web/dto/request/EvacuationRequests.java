package bg.uktc.pansion.web.dto.request;

public final class EvacuationRequests {

    private EvacuationRequests() {
    }

    /** {@code dormitory}: "1" or "2"; {@code drill}: true for a practice evacuation. */
    public record Start(String dormitory, Boolean drill) {
    }

    public record SetOut(Boolean out) {
    }
}
