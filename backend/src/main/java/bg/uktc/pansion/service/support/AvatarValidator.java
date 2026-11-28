package bg.uktc.pansion.service.support;

import bg.uktc.pansion.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks an uploaded profile picture. The SPA sends a small square image as a data URL
 * ({@code data:image/jpeg;base64,...}); we only accept JPEG, PNG or WebP, verify that the bytes
 * really are that kind of image, and cap the size so the users table stays small.
 */
@Component
public class AvatarValidator {

    public static final int MAX_BYTES = 200 * 1024;

    private static final Pattern DATA_URL = Pattern.compile("^data:image/(jpeg|png|webp);base64,([A-Za-z0-9+/]+={0,2})$");

    /** Returns the data URL unchanged when valid; throws a friendly 400 otherwise. */
    public String validate(String dataUrl) {
        if (dataUrl == null || dataUrl.isBlank()) {
            throw new BadRequestException("Изберете снимка.");
        }
        Matcher matcher = DATA_URL.matcher(dataUrl.trim());
        if (!matcher.matches()) {
            throw new BadRequestException("Снимката трябва да е JPG, PNG или WebP.");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(matcher.group(2));
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Невалидна снимка.");
        }
        if (bytes.length > MAX_BYTES) {
            throw new BadRequestException("Снимката е твърде голяма (до 200 KB).");
        }
        if (!hasMagicBytes(matcher.group(1), bytes)) {
            throw new BadRequestException("Файлът не е валидна снимка.");
        }
        return dataUrl.trim();
    }

    private static boolean hasMagicBytes(String type, byte[] b) {
        return switch (type) {
            case "jpeg" -> b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "png" -> b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            case "webp" -> b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default -> false;
        };
    }
}
