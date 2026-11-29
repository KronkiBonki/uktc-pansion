package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.VisitStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class VisitRulesTest {

    private final VisitRules rules = new VisitRules();
    private final LocalDate today = LocalDate.of(2026, 12, 1);

    @Test
    void visitsCanBeAskedForUpToTwoWeeksAhead() {
        assertThat(rules.dateAllowed(today, today)).isTrue();
        assertThat(rules.dateAllowed(today.plusDays(14), today)).isTrue();
        assertThat(rules.dateAllowed(today.plusDays(15), today)).isFalse();
        assertThat(rules.dateAllowed(today.minusDays(1), today)).isFalse();
    }

    @Test
    void timeIsOptionalButMustLookLikeHoursAndMinutes() {
        assertThat(rules.timeValid(null)).isTrue();
        assertThat(rules.timeValid("17:30")).isTrue();
        assertThat(rules.timeValid("24:00")).isFalse();
        assertThat(rules.timeValid("5pm")).isFalse();
    }

    @Test
    void visitsMoveForwardOnly() {
        assertThat(VisitStatus.PENDING.canMoveTo(VisitStatus.APPROVED)).isTrue();
        assertThat(VisitStatus.APPROVED.canMoveTo(VisitStatus.INSIDE)).isTrue();
        assertThat(VisitStatus.INSIDE.canMoveTo(VisitStatus.LEFT)).isTrue();
        assertThat(VisitStatus.INSIDE.canMoveTo(VisitStatus.CANCELLED)).isFalse();
        assertThat(VisitStatus.REJECTED.canMoveTo(VisitStatus.APPROVED)).isFalse();
        assertThat(VisitStatus.PENDING.canMoveTo(VisitStatus.INSIDE)).isFalse();
    }
}
