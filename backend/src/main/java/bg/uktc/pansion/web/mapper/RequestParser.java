package bg.uktc.pansion.web.mapper;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.EnrollmentStatus;
import bg.uktc.pansion.domain.enums.KitchenDevice;
import bg.uktc.pansion.domain.enums.RepairCategory;
import bg.uktc.pansion.domain.enums.RepairStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.SosCategory;
import bg.uktc.pansion.exception.BadRequestException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Parses raw request strings into domain types, raising friendly errors on malformed input. */
public final class RequestParser {

    private RequestParser() {
    }

    public static Dormitory dormitory(String value) {
        return Dormitory.fromValue(value);
    }

    public static Role role(String value) {
        return Role.fromValue(value);
    }

    public static EnrollmentStatus enrollmentStatus(String value) {
        if (value == null) {
            throw new BadRequestException("Невалиден статус.");
        }
        try {
            return EnrollmentStatus.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Невалиден статус.");
        }
    }

    public static RepairCategory repairCategory(String value) {
        try {
            return RepairCategory.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Невалиден вид на проблема.");
        }
    }

    public static RepairStatus repairStatus(String value) {
        try {
            return RepairStatus.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Невалиден статус.");
        }
    }

    /** "all" (or empty) means everyone; "1"/"2" a dorm. */
    public static Dormitory audience(String value) {
        if (value == null || value.isBlank() || "all".equalsIgnoreCase(value.trim())) {
            return null;
        }
        Dormitory dormitory = Dormitory.fromValue(value);
        if (dormitory == null) {
            throw new BadRequestException("Невалидна аудитория.");
        }
        return dormitory;
    }

    public static java.util.Set<KitchenDevice> kitchenDevices(java.util.List<String> values) {
        java.util.Set<KitchenDevice> result = java.util.EnumSet.noneOf(KitchenDevice.class);
        if (values == null) {
            return result;
        }
        try {
            values.forEach(value -> result.add(KitchenDevice.fromValue(value)));
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Невалиден уред.");
        }
        return result;
    }

    public static KitchenDevice kitchenDevice(String value) {
        try {
            return KitchenDevice.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Невалиден уред.");
        }
    }

    public static SosCategory sosCategory(String value) {
        try {
            return SosCategory.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Изберете какво се е случило.");
        }
    }

    public static LocalDate requiredDate(String value) {
        LocalDate parsed = optionalDate(value);
        if (parsed == null) {
            throw new BadRequestException("Невалиден формат на дата.");
        }
        return parsed;
    }

    public static LocalDate optionalDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException exception) {
            throw new BadRequestException("Невалиден формат на дата.");
        }
    }
}
