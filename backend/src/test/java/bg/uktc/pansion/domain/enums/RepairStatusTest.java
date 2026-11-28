package bg.uktc.pansion.domain.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepairStatusTest {

    @Test
    void newRequestCanStartBeFixedOrRejected() {
        assertThat(RepairStatus.NEW.canMoveTo(RepairStatus.IN_PROGRESS)).isTrue();
        assertThat(RepairStatus.NEW.canMoveTo(RepairStatus.FIXED)).isTrue();
        assertThat(RepairStatus.NEW.canMoveTo(RepairStatus.REJECTED)).isTrue();
    }

    @Test
    void inProgressCanFinishButNotGoBack() {
        assertThat(RepairStatus.IN_PROGRESS.canMoveTo(RepairStatus.FIXED)).isTrue();
        assertThat(RepairStatus.IN_PROGRESS.canMoveTo(RepairStatus.REJECTED)).isTrue();
        assertThat(RepairStatus.IN_PROGRESS.canMoveTo(RepairStatus.NEW)).isFalse();
    }

    @Test
    void closedRequestsNeverChange() {
        for (RepairStatus target : RepairStatus.values()) {
            assertThat(RepairStatus.FIXED.canMoveTo(target)).isFalse();
            assertThat(RepairStatus.REJECTED.canMoveTo(target)).isFalse();
        }
        assertThat(RepairStatus.FIXED.isClosed()).isTrue();
        assertThat(RepairStatus.REJECTED.isClosed()).isTrue();
        assertThat(RepairStatus.IN_PROGRESS.isClosed()).isFalse();
    }

    @Test
    void sameStatusOrNullIsNotAMove() {
        assertThat(RepairStatus.NEW.canMoveTo(RepairStatus.NEW)).isFalse();
        assertThat(RepairStatus.NEW.canMoveTo(null)).isFalse();
    }

    @Test
    void parsesDatabaseValues() {
        assertThat(RepairStatus.fromValue("in_progress")).isEqualTo(RepairStatus.IN_PROGRESS);
        assertThat(RepairCategory.fromValue(" Heating ")).isEqualTo(RepairCategory.HEATING);
        assertThatThrownBy(() -> RepairStatus.fromValue("broken")).isInstanceOf(IllegalArgumentException.class);
    }
}
