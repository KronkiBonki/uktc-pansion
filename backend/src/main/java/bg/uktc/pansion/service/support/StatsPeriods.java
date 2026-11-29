package bg.uktc.pansion.service.support;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Date ranges for the statistics page. Every period runs from its start up to today, and is
 * compared with the same length of the period before it (so "this week so far" is compared with
 * the same days of last week). School terms: 15 Sep – 31 Jan and 1 Feb – 14 Sep (summer included);
 * the school year starts on 15 Sep.
 */
public final class StatsPeriods {

    public enum Period { DAY, WEEK, MONTH, TERM, YEAR }

    /** How the charts are split: by hour of the day, by day, by week (starting Monday) or by month. */
    public enum Granularity { HOUR, DAY, WEEK, MONTH }

    /** {@code from} and {@code to} are both included. */
    public record Range(LocalDate from, LocalDate to) {
        public boolean contains(LocalDate date) {
            return date != null && !date.isBefore(from) && !date.isAfter(to);
        }

        public long days() {
            return to.toEpochDay() - from.toEpochDay() + 1;
        }
    }

    static final MonthDay YEAR_START = MonthDay.of(9, 15);
    static final MonthDay SECOND_TERM_START = MonthDay.of(2, 1);

    private StatsPeriods() {
    }

    public static Period parse(String value) {
        if (value == null) {
            return Period.WEEK;
        }
        return switch (value.trim().toLowerCase()) {
            case "day" -> Period.DAY;
            case "month" -> Period.MONTH;
            case "term" -> Period.TERM;
            case "year" -> Period.YEAR;
            default -> Period.WEEK;
        };
    }

    public static Granularity granularity(Period period) {
        return switch (period) {
            case DAY -> Granularity.HOUR;
            case WEEK, MONTH -> Granularity.DAY;
            case TERM -> Granularity.WEEK;
            case YEAR -> Granularity.MONTH;
        };
    }

    public static Range current(Period period, LocalDate today) {
        return new Range(start(period, today), today);
    }

    public static Range previous(Period period, LocalDate today) {
        LocalDate start = start(period, today);
        LocalDate prevStart = switch (period) {
            case DAY -> today.minusDays(1);
            case WEEK -> start.minusWeeks(1);
            case MONTH -> start.minusMonths(1);
            case TERM -> start(Period.TERM, start.minusDays(1));
            case YEAR -> start.minusYears(1);
        };
        long elapsed = today.toEpochDay() - start.toEpochDay();
        LocalDate prevTo = prevStart.plusDays(elapsed);
        if (!prevTo.isBefore(start)) {
            prevTo = start.minusDays(1);
        }
        return new Range(prevStart, prevTo);
    }

    static LocalDate start(Period period, LocalDate today) {
        return switch (period) {
            case DAY -> today;
            case WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> today.withDayOfMonth(1);
            case TERM -> termStart(today);
            case YEAR -> schoolYearStart(today);
        };
    }

    static LocalDate schoolYearStart(LocalDate date) {
        LocalDate thisYear = YEAR_START.atYear(date.getYear());
        return date.isBefore(thisYear) ? YEAR_START.atYear(date.getYear() - 1) : thisYear;
    }

    static LocalDate termStart(LocalDate date) {
        LocalDate first = YEAR_START.atYear(date.getYear());
        LocalDate second = SECOND_TERM_START.atYear(date.getYear());
        if (!date.isBefore(first)) {
            return first;
        }
        if (!date.isBefore(second)) {
            return second;
        }
        return YEAR_START.atYear(date.getYear() - 1);
    }

    /** The bucket a day falls into: the day itself, the Monday of its week, or the 1st of its month. */
    public static LocalDate bucketOf(LocalDate date, Granularity granularity) {
        return switch (granularity) {
            case WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> date.withDayOfMonth(1);
            default -> date;
        };
    }

    /** All day/week/month buckets of a range, in order (not used for HOUR). */
    public static List<LocalDate> buckets(Range range, Granularity granularity) {
        List<LocalDate> keys = new ArrayList<>();
        LocalDate key = bucketOf(range.from(), granularity);
        while (!key.isAfter(range.to())) {
            keys.add(key);
            key = switch (granularity) {
                case WEEK -> key.plusWeeks(1);
                case MONTH -> key.plusMonths(1);
                default -> key.plusDays(1);
            };
        }
        return keys;
    }
}
