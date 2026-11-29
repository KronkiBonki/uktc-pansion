package bg.uktc.pansion.service.support;

import bg.uktc.pansion.service.support.StatsPeriods.Granularity;
import bg.uktc.pansion.service.support.StatsPeriods.Period;
import bg.uktc.pansion.service.support.StatsPeriods.Range;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class StatsPeriodsTest {

    private final LocalDate sunday = LocalDate.of(2026, 11, 29);

    @Test
    void weekRunsFromMondayAndIsComparedWithTheSameDaysOfLastWeek() {
        assertThat(StatsPeriods.current(Period.WEEK, sunday)).isEqualTo(new Range(LocalDate.of(2026, 11, 23), sunday));
        assertThat(StatsPeriods.previous(Period.WEEK, sunday)).isEqualTo(new Range(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 22)));
    }

    @Test
    void dayIsComparedWithYesterday() {
        assertThat(StatsPeriods.previous(Period.DAY, sunday)).isEqualTo(new Range(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 11, 28)));
        assertThat(StatsPeriods.granularity(Period.DAY)).isEqualTo(Granularity.HOUR);
    }

    @Test
    void termsStartOnTheFifteenthOfSeptemberAndTheFirstOfFebruary() {
        assertThat(StatsPeriods.termStart(sunday)).isEqualTo(LocalDate.of(2026, 9, 15));
        assertThat(StatsPeriods.termStart(LocalDate.of(2027, 1, 20))).isEqualTo(LocalDate.of(2026, 9, 15));
        assertThat(StatsPeriods.termStart(LocalDate.of(2027, 3, 1))).isEqualTo(LocalDate.of(2027, 2, 1));
        Range previous = StatsPeriods.previous(Period.TERM, LocalDate.of(2027, 3, 1));
        assertThat(previous.from()).isEqualTo(LocalDate.of(2026, 9, 15));
    }

    @Test
    void schoolYearStartsInSeptember() {
        assertThat(StatsPeriods.current(Period.YEAR, sunday).from()).isEqualTo(LocalDate.of(2026, 9, 15));
        assertThat(StatsPeriods.current(Period.YEAR, LocalDate.of(2027, 5, 1)).from()).isEqualTo(LocalDate.of(2026, 9, 15));
    }

    @Test
    void previousPeriodNeverOverlapsTheCurrentOne() {
        Range current = StatsPeriods.current(Period.MONTH, LocalDate.of(2026, 3, 31));
        Range previous = StatsPeriods.previous(Period.MONTH, LocalDate.of(2026, 3, 31));
        assertThat(previous.to()).isBefore(current.from());
    }

    @Test
    void bucketsCoverTheRange() {
        Range term = StatsPeriods.current(Period.TERM, sunday);
        assertThat(StatsPeriods.buckets(term, Granularity.WEEK).get(0)).isEqualTo(LocalDate.of(2026, 9, 14));
        assertThat(StatsPeriods.buckets(StatsPeriods.current(Period.YEAR, sunday), Granularity.MONTH)).hasSize(3);
    }
}
