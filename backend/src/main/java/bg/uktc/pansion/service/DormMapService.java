package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.enums.Dormitory;

public interface DormMapService {

    /** {@code dormitory} null: the dorm the staff member is on duty in (dorm 1 for admins and "both"). */
    DormMapView map(Long staffId, Dormitory dormitory);
}
