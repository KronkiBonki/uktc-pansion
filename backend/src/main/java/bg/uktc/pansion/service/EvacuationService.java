package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.enums.Dormitory;

import java.util.List;

public interface EvacuationService {

    /** Active evacuations this user should know about: staff see their dorm(s), students their own dorm. */
    List<EvacuationView> active(Long userId);

    EvacuationView start(Long staffId, Dormitory dormitory, boolean drill);

    EvacuationView setOut(Long staffId, Long evacuationId, Long studentId, boolean out);

    /** A student reports that they are out of the building. */
    EvacuationView markMyselfOut(Long studentId);

    EvacuationView end(Long staffId, Long evacuationId);

    List<EvacuationView> recent(Long staffId);
}
