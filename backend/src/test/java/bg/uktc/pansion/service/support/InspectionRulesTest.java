package bg.uktc.pansion.service.support;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.domain.enums.InspectionRating;
import bg.uktc.pansion.domain.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InspectionRulesTest {

    private final InspectionRules rules = new InspectionRules();

    @Test
    void oneDirtyPartFailsTheApartment() {
        assertThat(rules.passed(List.of(InspectionRating.CLEAN, InspectionRating.OK, InspectionRating.CLEAN))).isTrue();
        assertThat(rules.passed(List.of(InspectionRating.CLEAN, InspectionRating.DIRTY, InspectionRating.CLEAN))).isFalse();
    }

    @Test
    void threeFailuresInAWeekMakeARepeatOffender() {
        assertThat(rules.isRepeatOffender(2)).isFalse();
        assertThat(rules.isRepeatOffender(3)).isTrue();
    }

    @Test
    void counselorsInspectTheDormTheyAreOnDutyIn() {
        assertThat(rules.canInspect(Role.COUNSELOR, Dormitory.ONE, Dormitory.ONE)).isTrue();
        assertThat(rules.canInspect(Role.COUNSELOR, Dormitory.ONE, Dormitory.TWO)).isFalse();
        assertThat(rules.canInspect(Role.COUNSELOR, null, Dormitory.TWO)).isTrue();
        assertThat(rules.canInspect(Role.ADMIN, null, Dormitory.TWO)).isTrue();
        assertThat(rules.canInspect(Role.STUDENT, Dormitory.ONE, Dormitory.ONE)).isFalse();
    }

    @Test
    void roomsBelongToTheirApartment() {
        assertThat(RoomUnits.unitOf("217М")).isEqualTo("217");
        assertThat(RoomUnits.unitOf("217г")).isEqualTo("217");
        assertThat(RoomUnits.unitOf("217-G")).isEqualTo("217");
        assertThat(RoomUnits.unitOf("217")).isEqualTo("217");
        assertThat(RoomUnits.unitOf(" ")).isNull();
        assertThat(RoomUnits.bedroomOf("217М")).isEqualTo(InspectionPart.SMALL);
        assertThat(RoomUnits.bedroomOf("217m")).isEqualTo(InspectionPart.SMALL);
        assertThat(RoomUnits.bedroomOf("217Г")).isEqualTo(InspectionPart.BIG);
        assertThat(RoomUnits.bedroomOf("217")).isNull();
    }
}
