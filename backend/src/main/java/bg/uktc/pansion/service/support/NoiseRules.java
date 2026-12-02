package bg.uktc.pansion.service.support;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * When a student may report noise. Reports are signed (staff see who sent them), so these limits
 * stop one student from flooding the counselors with reports about another room:
 * only during quiet hours (22:00-01:00), at most two per night, the second 15 minutes after the first.
 */
public final class NoiseRules {

    public static final LocalTime OPENS = LocalTime.of(22, 0);
    public static final LocalTime CLOSES = LocalTime.of(1, 0);
    public static final int MAX_PER_NIGHT = 2;
    public static final Duration COOLDOWN = Duration.ofMinutes(15);

    private NoiseRules() {
    }

    /** Whether reports are accepted at this local time (22:00 up to, but not including, 01:00). */
    public static boolean isOpen(LocalTime time) {
        return !time.isBefore(OPENS) || time.isBefore(CLOSES);
    }

    /** Start of the quiet-hours night that {@code now} belongs to (22:00 of the evening it started). */
    public static LocalDateTime nightStart(LocalDateTime now) {
        LocalDateTime tonight = now.toLocalDate().atTime(OPENS);
        return now.isBefore(tonight) ? tonight.minusDays(1) : tonight;
    }

    /**
     * Why a new report is refused, or empty when it is allowed.
     *
     * @param now     the current local date-time
     * @param tonight the student's earlier reports in the same night, as local date-times
     */
    public static Optional<String> refusal(LocalDateTime now, List<LocalDateTime> tonight) {
        if (!isOpen(now.toLocalTime())) {
            return Optional.of("Сигнали за шум се подават само между 22:00 и 01:00.");
        }
        if (tonight.size() >= MAX_PER_NIGHT) {
            return Optional.of("Тази нощ вече подадохте " + MAX_PER_NIGHT + " сигнала. Това е максимумът.");
        }
        Optional<LocalDateTime> last = tonight.stream().max(Comparator.naturalOrder());
        if (last.isPresent()) {
            LocalDateTime allowedAt = last.get().plus(COOLDOWN);
            if (now.isBefore(allowedAt)) {
                return Optional.of(String.format(
                        "Вторият сигнал може да се подаде 15 минути след първия — след %02d:%02d.",
                        allowedAt.getHour(), allowedAt.getMinute()));
            }
        }
        return Optional.empty();
    }
}
