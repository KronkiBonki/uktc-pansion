package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.NoiseReport;
import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.Dormitory;

import java.util.List;

/**
 * Everything the dorm map shows, grouped by apartment ("217" = 217М + 217Г). Students without a
 * room are in {@code unassigned}.
 */
public record DormMapView(Dormitory dormitory, List<Apartment> apartments, List<Resident> unassigned) {

    public record Apartment(
            String unit,
            List<Resident> residents,
            RoomInspection inspection,
            List<RepairRequest> repairs,
            List<NoiseReport> noise,
            List<SosAlert> sos,
            List<Visit> guests
    ) {
    }

    /** {@code presence}: see {@link bg.uktc.pansion.service.support.Presence}; {@code cleanupsLeft}: оборки still owed;
     * {@code sick}: reported "болен/а съм днес". */
    public record Resident(User student, String presence, int cleanupsLeft, boolean sick) {
    }
}
