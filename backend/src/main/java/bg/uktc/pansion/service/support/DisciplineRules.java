package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Rules for оборки: counselors give and mark them for the dorm they are on duty in, only admins
 * cancel, a missed morning adds one more, and the admin is emailed every time a student reaches
 * another {@link #NOTICE_STEP} оборки in total.
 */
@Component
public class DisciplineRules {

    public static final int MAX_PER_DECISION = 60;
    public static final int NOTICE_STEP = 10;

    public boolean canManage(Role role, Dormitory dutyDormitory, Dormitory studentDormitory) {
        if (role == Role.ADMIN) {
            return true;
        }
        return role == Role.COUNSELOR && (dutyDormitory == null || dutyDormitory == studentDormitory);
    }

    /** The dorm whose students a staff member sees; {@code null} means both. */
    public Dormitory scope(Role role, Dormitory dutyDormitory) {
        return role == Role.COUNSELOR ? dutyDormitory : null;
    }

    public boolean canCancel(Role role) {
        return role == Role.ADMIN;
    }

    public int remaining(int given, int done) {
        return Math.max(0, given - done);
    }

    /** A student can only be marked for a morning while they still owe оборки. */
    public boolean canMark(int remaining) {
        return remaining > 0;
    }

    /** Counselors can undo today's mark (a mistake); admins can undo any. */
    public boolean canUndo(Role role, LocalDate sessionDate, LocalDate today) {
        return role == Role.ADMIN || (role == Role.COUNSELOR && sessionDate.equals(today));
    }

    /** True when the total went past 10, 20, 30... with this decision. */
    public boolean crossesNotice(int totalBefore, int totalAfter) {
        return totalAfter >= NOTICE_STEP && totalAfter / NOTICE_STEP > totalBefore / NOTICE_STEP;
    }
}
