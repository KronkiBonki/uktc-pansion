package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.ForbiddenException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnnouncementPolicyTest {

    private final AnnouncementPolicy policy = new AnnouncementPolicy();

    @Test
    void adminAndMaintenancePostToAnyone() {
        assertThat(policy.resolveTarget(Role.ADMIN, null, null)).isNull();
        assertThat(policy.resolveTarget(Role.ADMIN, null, Dormitory.TWO)).isEqualTo(Dormitory.TWO);
        assertThat(policy.resolveTarget(Role.MAINTENANCE, null, null)).isNull();
        assertThat(policy.resolveTarget(Role.MAINTENANCE, null, Dormitory.ONE)).isEqualTo(Dormitory.ONE);
    }

    @Test
    void counselorPostsOnlyToOwnDorm() {
        assertThat(policy.resolveTarget(Role.COUNSELOR, Dormitory.ONE, Dormitory.ONE)).isEqualTo(Dormitory.ONE);
        assertThatThrownBy(() -> policy.resolveTarget(Role.COUNSELOR, Dormitory.ONE, Dormitory.TWO))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> policy.resolveTarget(Role.COUNSELOR, Dormitory.ONE, null))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void studentsCannotPost() {
        assertThatThrownBy(() -> policy.resolveTarget(Role.STUDENT, Dormitory.ONE, Dormitory.ONE))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void authorsChangeOwnAnnouncementsAndAdminsChangeAll() {
        assertThat(policy.canModify(Role.COUNSELOR, 5L, 5L)).isTrue();
        assertThat(policy.canModify(Role.COUNSELOR, 5L, 6L)).isFalse();
        assertThat(policy.canModify(Role.MAINTENANCE, 7L, 7L)).isTrue();
        assertThat(policy.canModify(Role.ADMIN, 1L, 6L)).isTrue();
        assertThat(policy.canModify(Role.ADMIN, 1L, null)).isTrue();
        assertThat(policy.canModify(Role.STUDENT, 5L, 5L)).isFalse();
    }
}
