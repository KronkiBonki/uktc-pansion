package bg.uktc.pansion.service.support;

import bg.uktc.pansion.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InputValidatorRoomTest {

    private final InputValidator validator = new InputValidator();

    @Test
    void blankRoomMeansNoRoom() {
        assertThat(validator.normalizeRoom(null)).isNull();
        assertThat(validator.normalizeRoom("   ")).isNull();
    }

    @Test
    void roomIsTrimmedAndUppercased() {
        assertThat(validator.normalizeRoom(" 214 ")).isEqualTo("214");
        assertThat(validator.normalizeRoom("214a")).isEqualTo("214A");
        assertThat(validator.normalizeRoom("2-15")).isEqualTo("2-15");
        assertThat(validator.normalizeRoom("стая1")).isEqualTo("СТАЯ1");
    }

    @Test
    void rejectsInvalidRooms() {
        assertThatThrownBy(() -> validator.normalizeRoom("12345678901")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.normalizeRoom("21 4")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.normalizeRoom("<b>")).isInstanceOf(BadRequestException.class);
    }
}
