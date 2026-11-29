package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.domain.enums.InspectionRating;

import java.util.List;
import java.util.Map;

public interface InspectionService {

    /** Staff: every apartment in the dorm(s) they are on duty in, with today's results. */
    List<ApartmentView> board(Long staffId);

    /** Staff: save (or, on a recheck, overwrite) today's inspection of an apartment. */
    ApartmentView save(Long staffId, Dormitory dormitory, String unit,
                       Map<InspectionPart, InspectionRating> ratings,
                       Map<InspectionPart, String> notes,
                       boolean recheck);

    /** Student: their own apartment, or {@code null} if the admin has not set their room yet. */
    ApartmentView mine(Long studentId);
}
