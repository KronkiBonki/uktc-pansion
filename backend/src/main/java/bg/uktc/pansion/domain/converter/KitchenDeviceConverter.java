package bg.uktc.pansion.domain.converter;

import bg.uktc.pansion.domain.enums.KitchenDevice;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class KitchenDeviceConverter implements AttributeConverter<KitchenDevice, String> {

    @Override
    public String convertToDatabaseColumn(KitchenDevice attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public KitchenDevice convertToEntityAttribute(String dbData) {
        return dbData == null ? null : KitchenDevice.fromValue(dbData);
    }
}
