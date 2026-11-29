package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Dormitory;

import java.time.LocalDate;
import java.util.List;

/**
 * One apartment as the inspection screens show it: who lives there, today's inspection (or
 * {@code null} if not inspected yet) and the last 7 days.
 */
public record ApartmentView(
        Dormitory dormitory,
        String unit,
        List<User> residents,
        RoomInspection today,
        List<RoomInspection> week,
        long failedDays,
        boolean repeatOffender,
        LocalDate date
) {
}
