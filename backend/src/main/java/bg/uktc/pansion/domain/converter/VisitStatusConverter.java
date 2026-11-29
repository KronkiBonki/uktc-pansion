package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.VisitStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VisitStatusConverter implements AttributeConverter<VisitStatus, String> {

    @Override
    public String convertToDatabaseColumn(VisitStatus attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public VisitStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : VisitStatus.fromValue(dbData);
    }
}
