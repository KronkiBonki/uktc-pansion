package bg.uktc.pansion.domain.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RepairCategoryTest {

    @Test
    void heatingWaterAndElectricityAreUrgent() {
        assertThat(RepairCategory.HEATING.isUrgent()).isTrue();
        assertThat(RepairCategory.PLUMBING.isUrgent()).isTrue();
        assertThat(RepairCategory.ELECTRICITY.isUrgent()).isTrue();
    }

    @Test
    void everythingElseIsNotUrgent() {
        assertThat(RepairCategory.DOOR.isUrgent()).isFalse();
        assertThat(RepairCategory.WINDOW.isUrgent()).isFalse();
        assertThat(RepairCategory.FURNITURE.isUrgent()).isFalse();
        assertThat(RepairCategory.INTERNET.isUrgent()).isFalse();
        assertThat(RepairCategory.OTHER.isUrgent()).isFalse();
    }
}
