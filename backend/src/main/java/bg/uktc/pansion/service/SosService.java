package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.enums.SosCategory;

import java.util.List;

/** SOS / "I need help" alerts. */
public interface SosService {

    SosAlert raise(Long studentId, SosCategory category, String message);

    /** Students: their alerts from the last 24 hours. */
    List<SosAlert> listMine(Long studentId);

    /** Staff: active alerts they can handle (their duty dorm; admins all). */
    List<SosAlert> listActive(Long staffId);

    /** Staff: alerts from the last 24 hours they can see, resolved ones included. */
    List<SosAlert> listRecent(Long staffId);

    SosAlert acknowledge(Long staffId, Long alertId);

    SosAlert resolve(Long staffId, Long alertId, String note);
}
