package bg.uktc.pansion.service.support;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NoiseRulesTest {

    private static LocalDateTime at(int day, int hour, int minute) {
        return LocalDateTime.of(2026, 12, day, hour, minute);
    }

    @Test
    void openOnlyBetweenTenAndOne() {
        assertThat(NoiseRules.isOpen(LocalTime.of(21, 59))).isFalse();
        assertThat(NoiseRules.isOpen(LocalTime.of(22, 0))).isTrue();
        assertThat(NoiseRules.isOpen(LocalTime.of(23, 59))).isTrue();
        assertThat(NoiseRules.isOpen(LocalTime.of(0, 30))).isTrue();
        assertThat(NoiseRules.isOpen(LocalTime.of(1, 0))).isFalse();
        assertThat(NoiseRules.isOpen(LocalTime.of(12, 0))).isFalse();
    }

    @Test
    void nightStartsAtTenTheEveningBefore() {
        assertThat(NoiseRules.nightStart(at(3, 23, 10))).isEqualTo(at(3, 22, 0));
        assertThat(NoiseRules.nightStart(at(4, 0, 40))).isEqualTo(at(3, 22, 0));
        assertThat(NoiseRules.nightStart(at(3, 22, 0))).isEqualTo(at(3, 22, 0));
    }

    @Test
    void refusesOutsideQuietHours() {
        assertThat(NoiseRules.refusal(at(3, 20, 0), List.of())).isPresent();
        assertThat(NoiseRules.refusal(at(4, 1, 5), List.of())).isPresent();
    }

    @Test
    void secondReportOnlyAfterCooldown() {
        List<LocalDateTime> first = List.of(at(3, 23, 50));
        assertThat(NoiseRules.refusal(at(3, 23, 55), first)).hasValueSatisfying(m -> assertThat(m).contains("00:05"));
        assertThat(NoiseRules.refusal(at(4, 0, 5), first)).isEmpty();
    }

    @Test
    void atMostTwoPerNight() {
        assertThat(NoiseRules.refusal(at(3, 22, 10), List.of())).isEmpty();
        assertThat(NoiseRules.refusal(at(4, 0, 50), List.of(at(3, 22, 10), at(3, 22, 40)))).isPresent();
    }
}
