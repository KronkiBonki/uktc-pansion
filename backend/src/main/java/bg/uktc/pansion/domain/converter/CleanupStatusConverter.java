package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.CleanupStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class CleanupStatusConverter implements AttributeConverter<CleanupStatus, String> {

    @Override
    public String convertToDatabaseColumn(CleanupStatus attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public CleanupStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : CleanupStatus.fromValue(dbData);
    }
}
