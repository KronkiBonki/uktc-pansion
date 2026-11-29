package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.service.support.StatsPeriods;

public interface StatsService {

    /** {@code dormitory} null = both dorms (admins and counselors on duty in both). */
    StatsView stats(Long staffId, StatsPeriods.Period period, Dormitory dormitory);
}
