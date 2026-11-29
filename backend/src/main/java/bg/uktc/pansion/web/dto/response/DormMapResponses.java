package bg.uktc.pansion.web.dto.response;

import java.time.Instant;
import java.util.List;

/** JSON for the dorm map and evacuations. */
public final class DormMapResponses {

    private DormMapResponses() {
    }

    public record Map(String dormitory, List<Apartment> apartments, List<Resident> unassigned) {
    }

    /** {@code inspection}: "passed", "failed", "recheck" or null (not inspected today). */
    public record Apartment(
            String unit,
            List<Resident> residents,
            String inspection,
            List<Part> inspection_parts,
            List<Repair> repairs,
            List<Noise> noise,
            List<Sos> sos,
            List<Guest> guests
    ) {
    }

    public record Resident(Long id, String name, String room, String bedroom, String presence, int cleanups_left, boolean sick) {
    }

    public record Part(String part, String rating, String note) {
    }

    public record Repair(Long id, String category, String location, String description, boolean urgent, String status,
                         Instant created_at) {
    }

    public record Noise(Long id, String room, String status, String note, Instant created_at) {
    }

    public record Sos(Long id, String student_name, String category, String status, Instant created_at) {
    }

    public record Guest(Long id, String guest_name, String host_name, java.time.Instant arrived_at) {
    }

    public record Evacuation(
            Long id,
            String dormitory,
            boolean drill,
            boolean active,
            String started_by_name,
            Instant started_at,
            String ended_by_name,
            Instant ended_at,
            int total,
            int out,
            List<Mark> students
    ) {
    }

    public record Mark(Long student_id, String name, String room, boolean out, Instant out_at, String marked_by_name,
                       boolean self_marked) {
    }
}
