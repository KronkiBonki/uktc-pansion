package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.InspectionRating;
import bg.uktc.pansion.domain.enums.Role;
import org.springframework.stereotype.Component;

import java.util.Collection;

/** Who inspects which dorm, and when an apartment fails. */
@Component
public class InspectionRules {

    /** Failed inspections within {@link #REPEAT_WINDOW_DAYS} days that make an apartment a repeat offender. */
    public static final int REPEAT_THRESHOLD = 3;
    public static final int REPEAT_WINDOW_DAYS = 7;

    /** One dirty part fails the whole apartment. */
    public boolean passed(Collection<InspectionRating> ratings) {
        return ratings.stream().noneMatch(rating -> rating == InspectionRating.DIRTY);
    }

    public boolean isRepeatOffender(long failedDays) {
        return failedDays >= REPEAT_THRESHOLD;
    }

    public boolean canInspect(Role role, Dormitory dutyDormitory, Dormitory apartmentDormitory) {
        if (role == Role.ADMIN) {
            return true;
        }
        return role == Role.COUNSELOR && (dutyDormitory == null || dutyDormitory == apartmentDormitory);
    }

    /** The dorm whose apartments a staff member sees; {@code null} means both. */
    public Dormitory scope(Role role, Dormitory dutyDormitory) {
        return role == Role.COUNSELOR ? dutyDormitory : null;
    }
}
