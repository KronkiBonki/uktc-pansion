package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.RepairStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RepairStatusConverter implements AttributeConverter<RepairStatus, String> {

    @Override
    public String convertToDatabaseColumn(RepairStatus attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public RepairStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : RepairStatus.fromValue(dbData);
    }
}
