package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.RepairCategory;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RepairCategoryConverter implements AttributeConverter<RepairCategory, String> {

    @Override
    public String convertToDatabaseColumn(RepairCategory attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public RepairCategory convertToEntityAttribute(String dbData) {
        return dbData == null ? null : RepairCategory.fromValue(dbData);
    }
}
