package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.PenaltyReason;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class PenaltyReasonConverter implements AttributeConverter<PenaltyReason, String> {

    @Override
    public String convertToDatabaseColumn(PenaltyReason attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public PenaltyReason convertToEntityAttribute(String dbData) {
        return dbData == null ? null : PenaltyReason.fromValue(dbData);
    }
}
