package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.SosCategory;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SosCategoryConverter implements AttributeConverter<SosCategory, String> {

    @Override
    public String convertToDatabaseColumn(SosCategory attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public SosCategory convertToEntityAttribute(String dbData) {
        return dbData == null ? null : SosCategory.fromValue(dbData);
    }
}
