package bg.uktc.pansion.service.support;

import bg.uktc.pansion.config.properties.AppProperties;
import bg.uktc.pansion.domain.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RolePolicyTest {

    private RolePolicy rolePolicy;

    @BeforeEach
    void setUp() {
        rolePolicy = new RolePolicy(new AppProperties("admin@uktc.bg", "http://localhost:8080", "Europe/Sofia"));
    }

    @Test
    void systemAdminEmailIsAlwaysAdmin() {
        assertThat(rolePolicy.roleForSelfRegistration("ADMIN@uktc.bg")).isEqualTo(Role.ADMIN);
        assertThat(rolePolicy.normalizeManagedRole(Role.STUDENT, "admin@uktc.bg")).isEqualTo(Role.ADMIN);
        assertThat(rolePolicy.isSystemAdminEmail("  Admin@UKTC.bg ")).isTrue();
    }

    @Test
    void othersDefaultToStudentUnlessCounselor() {
        assertThat(rolePolicy.roleForSelfRegistration("kid@uktc.bg")).isEqualTo(Role.STUDENT);
        assertThat(rolePolicy.normalizeManagedRole(Role.ADMIN, "kid@uktc.bg")).isEqualTo(Role.STUDENT);
        assertThat(rolePolicy.normalizeManagedRole(Role.COUNSELOR, "kid@uktc.bg")).isEqualTo(Role.COUNSELOR);
    }

    @Test
    void expectedRoleHealsSystemAdmin() {
        assertThat(rolePolicy.expectedRole("admin@uktc.bg", Role.STUDENT)).isEqualTo(Role.ADMIN);
        assertThat(rolePolicy.expectedRole("kid@uktc.bg", Role.COUNSELOR)).isEqualTo(Role.COUNSELOR);
    }

    @Test
    void adminCanCreateMaintenanceWorkers() {
        assertThat(rolePolicy.normalizeManagedRole(Role.MAINTENANCE, "maistor@uktc.bg")).isEqualTo(Role.MAINTENANCE);
        assertThat(rolePolicy.expectedRole("maistor@uktc.bg", Role.MAINTENANCE)).isEqualTo(Role.MAINTENANCE);
        assertThat(rolePolicy.roleForSelfRegistration("maistor@uktc.bg")).isEqualTo(Role.STUDENT);
    }

    @Test
    void onlyStudentsAndCounselorsBelongToADorm() {
        assertThat(Role.STUDENT.hasDormitory()).isTrue();
        assertThat(Role.COUNSELOR.hasDormitory()).isTrue();
        assertThat(Role.ADMIN.hasDormitory()).isFalse();
        assertThat(Role.MAINTENANCE.hasDormitory()).isFalse();
    }

    @Test
    void maintenanceManagesRepairsButIsNotStaff() {
        assertThat(Role.MAINTENANCE.canManageRepairs()).isTrue();
        assertThat(Role.MAINTENANCE.isStaff()).isFalse();
        assertThat(Role.STUDENT.canManageRepairs()).isFalse();
    }

    @Test
    void onlyStudentsMustHaveADorm() {
        assertThat(Role.STUDENT.requiresDormitory()).isTrue();
        assertThat(Role.COUNSELOR.requiresDormitory()).isFalse();
        assertThat(Role.ADMIN.requiresDormitory()).isFalse();
        assertThat(Role.MAINTENANCE.requiresDormitory()).isFalse();
    }
}
