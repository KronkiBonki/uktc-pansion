package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.NoiseReportStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class NoiseReportStatusConverter implements AttributeConverter<NoiseReportStatus, String> {

    @Override
    public String convertToDatabaseColumn(NoiseReportStatus attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public NoiseReportStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : NoiseReportStatus.fromValue(dbData);
    }
}
