package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.SosStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SosPolicyTest {

    private final SosPolicy policy = new SosPolicy();

    @Test
    void counselorOnDutyInTheStudentsDormHandlesIt() {
        assertThat(policy.canHandle(Role.COUNSELOR, Dormitory.ONE, Dormitory.ONE)).isTrue();
        assertThat(policy.canHandle(Role.COUNSELOR, Dormitory.TWO, Dormitory.ONE)).isFalse();
        assertThat(policy.canHandle(Role.COUNSELOR, null, Dormitory.TWO)).isTrue();
    }

    @Test
    void adminsHandleEverythingOthersNothing() {
        assertThat(policy.canHandle(Role.ADMIN, null, Dormitory.TWO)).isTrue();
        assertThat(policy.canHandle(Role.MAINTENANCE, null, Dormitory.ONE)).isFalse();
        assertThat(policy.canHandle(Role.STUDENT, Dormitory.ONE, Dormitory.ONE)).isFalse();
    }

    @Test
    void scopeFollowsTheDutySwitch() {
        assertThat(policy.scope(Role.COUNSELOR, Dormitory.TWO)).isEqualTo(Dormitory.TWO);
        assertThat(policy.scope(Role.COUNSELOR, null)).isNull();
        assertThat(policy.scope(Role.ADMIN, Dormitory.ONE)).isNull();
    }

    @Test
    void alertsOnlyMoveForward() {
        assertThat(policy.canAcknowledge(SosStatus.OPEN)).isTrue();
        assertThat(policy.canAcknowledge(SosStatus.ACKNOWLEDGED)).isFalse();
        assertThat(policy.canResolve(SosStatus.OPEN)).isTrue();
        assertThat(policy.canResolve(SosStatus.ACKNOWLEDGED)).isTrue();
        assertThat(policy.canResolve(SosStatus.RESOLVED)).isFalse();
    }
}
