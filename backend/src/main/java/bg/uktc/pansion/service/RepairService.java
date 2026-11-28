package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.enums.RepairStatus;
import bg.uktc.pansion.service.command.RepairRequestCommand;

import java.util.List;

/** Repair requests: students report problems, staff (counselors for their dorm, admins for all) track the fix. */
public interface RepairService {

    RepairRequest create(Long studentId, RepairRequestCommand command);

    List<RepairRequest> listMine(Long studentId);

    List<RepairRequest> listForStaff(Long staffId);

    RepairRequest changeStatus(Long staffId, Long requestId, RepairStatus newStatus, String comment);
}
