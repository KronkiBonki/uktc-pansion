package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.entity.StudentStatus;
import bg.uktc.pansion.domain.enums.ApprovalStatus;
import bg.uktc.pansion.domain.enums.EnrollmentStatus;

/**
 * Where a student is right now, from their latest status row:
 * "in" (in the dorm), "pending" (asked to leave, not approved yet: still in the dorm),
 * "away" (signed out and approved) or "unknown" (no status yet).
 */
public final class Presence {

    public static final String IN = "in";
    public static final String PENDING = "pending";
    public static final String AWAY = "away";
    public static final String UNKNOWN = "unknown";

    private Presence() {
    }

    public static String of(StudentStatus status) {
        if (status == null || status.getStatus() == null) {
            return UNKNOWN;
        }
        if (status.getStatus() == EnrollmentStatus.ENROLLED) {
            return IN;
        }
        if (status.getApprovalStatus() == ApprovalStatus.PENDING) {
            return PENDING;
        }
        return status.getApprovalStatus() == ApprovalStatus.REJECTED ? IN : AWAY;
    }

    /** Everyone who may be inside the building: only students signed out and approved are skipped. */
    public static boolean mayBeInside(String presence) {
        return !AWAY.equals(presence);
    }
}
