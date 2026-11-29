package bg.uktc.pansion.web.mapper;

import bg.uktc.pansion.domain.entity.Evacuation;
import bg.uktc.pansion.domain.entity.EvacuationMark;
import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.domain.enums.PersistableEnum;
import bg.uktc.pansion.service.DormMapView;
import bg.uktc.pansion.service.EvacuationView;
import bg.uktc.pansion.service.support.RoomUnits;
import bg.uktc.pansion.web.dto.response.DormMapResponses;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class DormMapMapper {

    private DormMapMapper() {
    }

    public static DormMapResponses.Map toMap(DormMapView view) {
        return new DormMapResponses.Map(
                view.dormitory().getValue(),
                view.apartments().stream().map(DormMapMapper::toApartment).toList(),
                view.unassigned().stream().map(DormMapMapper::toResident).toList());
    }

    private static DormMapResponses.Apartment toApartment(DormMapView.Apartment a) {
        RoomInspection inspection = a.inspection();
        String result = inspection == null ? null : inspection.isPassed() ? "passed" : inspection.isRecheck() ? "recheck" : "failed";
        List<DormMapResponses.Part> parts = inspection == null ? List.of() : Arrays.stream(InspectionPart.values())
                .map(part -> new DormMapResponses.Part(part.getValue(), value(inspection.rating(part)), inspection.note(part)))
                .toList();
        return new DormMapResponses.Apartment(
                a.unit(),
                a.residents().stream().map(DormMapMapper::toResident).toList(),
                result,
                parts,
                a.repairs().stream().map(r -> new DormMapResponses.Repair(r.getId(), value(r.getCategory()), r.getLocation(),
                        r.getDescription(), r.isUrgent(), value(r.getStatus()), r.getCreatedAt())).toList(),
                a.noise().stream().map(n -> new DormMapResponses.Noise(n.getId(), n.getRoom(), value(n.getStatus()),
                        n.getNote(), n.getCreatedAt())).toList(),
                a.sos().stream().map(s -> new DormMapResponses.Sos(s.getId(), s.getStudent().getFullName(),
                        value(s.getCategory()), value(s.getStatus()), s.getCreatedAt())).toList(),
                a.guests().stream().map(g -> new DormMapResponses.Guest(g.getId(), g.getGuestName(),
                        g.getStudent().getFullName(), g.getArrivedAt())).toList());
    }

    private static DormMapResponses.Resident toResident(DormMapView.Resident r) {
        User student = r.student();
        InspectionPart bedroom = RoomUnits.bedroomOf(student.getRoom());
        return new DormMapResponses.Resident(student.getId(), student.getFullName(), student.getRoom(),
                bedroom == null ? null : bedroom.getValue(), r.presence(), r.cleanupsLeft(), r.sick());
    }

    public static DormMapResponses.Evacuation toEvacuation(EvacuationView view) {
        Evacuation e = view.evacuation();
        List<DormMapResponses.Mark> students = view.marks().stream().map(DormMapMapper::toMark).toList();
        return new DormMapResponses.Evacuation(
                e.getId(),
                e.getDormitory().getValue(),
                e.isDrill(),
                e.isActive(),
                name(e.getStartedBy()),
                e.getStartedAt(),
                name(e.getEndedBy()),
                e.getEndedAt(),
                students.size(),
                (int) view.outCount(),
                students);
    }

    private static DormMapResponses.Mark toMark(EvacuationMark m) {
        User student = m.getStudent();
        User by = m.getMarkedBy();
        return new DormMapResponses.Mark(student.getId(), student.getFullName(), student.getRoom(), m.isOut(),
                m.getOutAt(), name(by), by != null && Objects.equals(by.getId(), student.getId()));
    }

    private static String name(User user) {
        return user == null ? null : user.getFullName();
    }

    private static String value(PersistableEnum persistable) {
        return persistable == null ? null : persistable.getValue();
    }
}
