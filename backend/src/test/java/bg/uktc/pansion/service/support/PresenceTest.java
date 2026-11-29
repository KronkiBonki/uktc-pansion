package bg.uktc.pansion.service.support;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PresenceTest {

    @Test
    void onlyStudentsWhoWereLetGoAreSkippedInAnEvacuation() {
        assertThat(Presence.mayBeInside(Presence.IN)).isTrue();
        assertThat(Presence.mayBeInside(Presence.PENDING)).isTrue();
        assertThat(Presence.mayBeInside(Presence.UNKNOWN)).isTrue();
        assertThat(Presence.mayBeInside(Presence.AWAY)).isFalse();
        assertThat(Presence.of(null)).isEqualTo(Presence.UNKNOWN);
    }
}
