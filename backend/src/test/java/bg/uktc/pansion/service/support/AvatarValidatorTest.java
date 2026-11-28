package bg.uktc.pansion.service.support;

import bg.uktc.pansion.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AvatarValidatorTest {

    private final AvatarValidator validator = new AvatarValidator();

    private static String dataUrl(String type, byte[] bytes) {
        return "data:image/" + type + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }

    private static byte[] jpegBytes(int size) {
        byte[] bytes = new byte[size];
        bytes[0] = (byte) 0xFF;
        bytes[1] = (byte) 0xD8;
        bytes[2] = (byte) 0xFF;
        return bytes;
    }

    @Test
    void acceptsASmallJpeg() {
        String url = dataUrl("jpeg", jpegBytes(1000));
        assertThat(validator.validate(url)).isEqualTo(url);
    }

    @Test
    void acceptsAPng() {
        byte[] png = new byte[100];
        png[0] = (byte) 0x89;
        png[1] = 'P';
        png[2] = 'N';
        png[3] = 'G';
        assertThat(validator.validate(dataUrl("png", png))).startsWith("data:image/png;base64,");
    }

    @Test
    void rejectsOtherFileTypes() {
        assertThatThrownBy(() -> validator.validate(dataUrl("gif", jpegBytes(100))))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validate("data:text/html;base64,PGh0bWw+"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsBytesThatAreNotReallyTheClaimedImage() {
        assertThatThrownBy(() -> validator.validate(dataUrl("jpeg", "not an image".getBytes())))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsTooLargeImages() {
        assertThatThrownBy(() -> validator.validate(dataUrl("jpeg", jpegBytes(AvatarValidator.MAX_BYTES + 1))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsEmptyInput() {
        assertThatThrownBy(() -> validator.validate("")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validate(null)).isInstanceOf(BadRequestException.class);
    }
}
