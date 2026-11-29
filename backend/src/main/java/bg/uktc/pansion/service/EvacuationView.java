package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.Evacuation;
import bg.uktc.pansion.domain.entity.EvacuationMark;

import java.util.List;

/** An evacuation with every student who had to get out, and whether they did. */
public record EvacuationView(Evacuation evacuation, List<EvacuationMark> marks) {

    public long outCount() {
        return marks.stream().filter(EvacuationMark::isOut).count();
    }
}
