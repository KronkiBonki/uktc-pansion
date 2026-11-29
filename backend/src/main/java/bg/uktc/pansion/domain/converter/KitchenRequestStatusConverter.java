package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class KitchenRequestStatusConverter implements AttributeConverter<KitchenRequestStatus, String> {

    @Override
    public String convertToDatabaseColumn(KitchenRequestStatus attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public KitchenRequestStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : KitchenRequestStatus.fromValue(dbData);
    }
}
