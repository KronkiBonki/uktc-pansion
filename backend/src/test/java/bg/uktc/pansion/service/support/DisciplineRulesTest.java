package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class DisciplineRulesTest {

    private final DisciplineRules rules = new DisciplineRules();

    @Test
    void counselorsManageTheDormTheyAreOnDutyIn() {
        assertThat(rules.canManage(Role.COUNSELOR, Dormitory.ONE, Dormitory.ONE)).isTrue();
        assertThat(rules.canManage(Role.COUNSELOR, Dormitory.TWO, Dormitory.ONE)).isFalse();
        assertThat(rules.canManage(Role.COUNSELOR, null, Dormitory.TWO)).isTrue();
        assertThat(rules.canManage(Role.ADMIN, null, Dormitory.ONE)).isTrue();
        assertThat(rules.canManage(Role.STUDENT, Dormitory.ONE, Dormitory.ONE)).isFalse();
    }

    @Test
    void onlyAdminsCancel() {
        assertThat(rules.canCancel(Role.ADMIN)).isTrue();
        assertThat(rules.canCancel(Role.COUNSELOR)).isFalse();
    }

    @Test
    void remainingNeverGoesNegative() {
        assertThat(rules.remaining(15, 4)).isEqualTo(11);
        assertThat(rules.remaining(3, 5)).isZero();
        assertThat(rules.canMark(0)).isFalse();
        assertThat(rules.canMark(1)).isTrue();
    }

    @Test
    void counselorsUndoOnlyToday() {
        LocalDate today = LocalDate.of(2026, 12, 1);
        assertThat(rules.canUndo(Role.COUNSELOR, today, today)).isTrue();
        assertThat(rules.canUndo(Role.COUNSELOR, today.minusDays(1), today)).isFalse();
        assertThat(rules.canUndo(Role.ADMIN, today.minusDays(5), today)).isTrue();
    }

    @Test
    void adminIsNotifiedAtEveryTen() {
        assertThat(rules.crossesNotice(8, 9)).isFalse();
        assertThat(rules.crossesNotice(9, 10)).isTrue();
        assertThat(rules.crossesNotice(4, 15)).isTrue();
        assertThat(rules.crossesNotice(10, 14)).isFalse();
        assertThat(rules.crossesNotice(18, 21)).isTrue();
    }
}
