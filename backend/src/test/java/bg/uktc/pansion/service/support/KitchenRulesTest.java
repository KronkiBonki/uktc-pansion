package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.KitchenDevice;
import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KitchenRulesTest {

    private final KitchenRules rules = new KitchenRules();
    private static final Instant APPROVED_AT = Instant.parse("2026-12-01T16:00:00Z");

    @Test
    void aRequestNeedsAtLeastOneDeviceAndMayHaveMany() {
        assertThatThrownBy(() -> rules.validateDevices(Set.of())).isInstanceOf(BadRequestException.class);
        assertThatCode(() -> rules.validateDevices(EnumSet.of(
                KitchenDevice.OVEN, KitchenDevice.STOVE_2, KitchenDevice.WASHER_1, KitchenDevice.DRYER)))
                .doesNotThrowAnyException();
    }

    @Test
    void onlyDormOneCounselorsAndAdminsApprove() {
        assertThat(rules.canReview(Role.ADMIN, null)).isTrue();
        assertThat(rules.canReview(Role.COUNSELOR, Dormitory.ONE)).isTrue();
        assertThat(rules.canReview(Role.COUNSELOR, null)).isTrue();
        assertThat(rules.canReview(Role.COUNSELOR, Dormitory.TWO)).isFalse();
        assertThat(rules.canReview(Role.STUDENT, Dormitory.ONE)).isFalse();
        assertThat(rules.canReview(Role.MAINTENANCE, null)).isFalse();
    }

    @Test
    void eachDeviceHasItsOwnTimeLimit() {
        assertThat(rules.autoReleaseAt(KitchenDevice.MICROWAVE, APPROVED_AT)).isEqualTo(APPROVED_AT.plus(Duration.ofMinutes(10)));
        assertThat(rules.autoReleaseAt(KitchenDevice.STOVE_3, APPROVED_AT)).isEqualTo(APPROVED_AT.plus(Duration.ofHours(2)));
        assertThat(rules.autoReleaseAt(KitchenDevice.OVEN, APPROVED_AT)).isEqualTo(APPROVED_AT.plus(Duration.ofHours(4)));
        assertThat(rules.autoReleaseAt(KitchenDevice.WASHER_2, APPROVED_AT)).isEqualTo(APPROVED_AT.plus(Duration.ofHours(3)));
        assertThat(rules.autoReleaseAt(KitchenDevice.DRYER, APPROVED_AT)).isEqualTo(APPROVED_AT.plus(Duration.ofHours(3)));
    }

    @Test
    void deviceIsInUseUntilReleasedOrTimedOut() {
        Instant fiveMinutesLater = APPROVED_AT.plus(Duration.ofMinutes(5));
        Instant elevenMinutesLater = APPROVED_AT.plus(Duration.ofMinutes(11));
        assertThat(rules.deviceInUse(KitchenRequestStatus.APPROVED, KitchenDevice.MICROWAVE, APPROVED_AT, null, fiveMinutesLater)).isTrue();
        assertThat(rules.deviceInUse(KitchenRequestStatus.APPROVED, KitchenDevice.MICROWAVE, APPROVED_AT, null, elevenMinutesLater)).isFalse();
        assertThat(rules.deviceInUse(KitchenRequestStatus.APPROVED, KitchenDevice.OVEN, APPROVED_AT, fiveMinutesLater, elevenMinutesLater)).isFalse();
        assertThat(rules.deviceInUse(KitchenRequestStatus.PENDING, KitchenDevice.OVEN, null, null, fiveMinutesLater)).isFalse();
        assertThat(rules.deviceInUse(KitchenRequestStatus.FINISHED, KitchenDevice.OVEN, APPROVED_AT, null, fiveMinutesLater)).isFalse();
    }
}
