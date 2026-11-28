package bg.uktc.pansion.service.command;

import bg.uktc.pansion.domain.enums.RepairCategory;

public record RepairRequestCommand(String location, RepairCategory category, String description, boolean urgent) {
}
