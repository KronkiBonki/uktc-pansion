package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.SosStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SosStatusConverter implements AttributeConverter<SosStatus, String> {

    @Override
    public String convertToDatabaseColumn(SosStatus attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public SosStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : SosStatus.fromValue(dbData);
    }
}
