package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.InspectionRating;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class InspectionRatingConverter implements AttributeConverter<InspectionRating, String> {

    @Override
    public String convertToDatabaseColumn(InspectionRating attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public InspectionRating convertToEntityAttribute(String dbData) {
        return dbData == null ? null : InspectionRating.fromValue(dbData);
    }
}
