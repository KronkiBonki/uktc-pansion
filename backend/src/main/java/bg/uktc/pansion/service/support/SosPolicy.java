package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.SosStatus;
import org.springframework.stereotype.Component;

/**
 * Who handles an SOS alert: admins, and counselors on duty in the student's dorm (or in both dorms).
 * Alerts move open -> acknowledged -> resolved (or open -> resolved), never back.
 */
@Component
public class SosPolicy {

    public boolean canHandle(Role role, Dormitory dutyDormitory, Dormitory studentDormitory) {
        if (role == Role.ADMIN) {
            return true;
        }
        return role == Role.COUNSELOR && (dutyDormitory == null || dutyDormitory == studentDormitory);
    }

    /** The dorm whose alerts a staff member sees; {@code null} means every dorm. */
    public Dormitory scope(Role role, Dormitory dutyDormitory) {
        return role == Role.COUNSELOR ? dutyDormitory : null;
    }

    public boolean canAcknowledge(SosStatus status) {
        return status == SosStatus.OPEN;
    }

    public boolean canResolve(SosStatus status) {
        return status == SosStatus.OPEN || status == SosStatus.ACKNOWLEDGED;
    }
}
