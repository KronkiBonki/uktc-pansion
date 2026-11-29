package bg.uktc.pansion.web.mapper;

import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.domain.enums.InspectionRating;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.service.ApartmentView;
import bg.uktc.pansion.service.support.RoomUnits;
import bg.uktc.pansion.web.dto.request.InspectionSaveRequest;
import bg.uktc.pansion.web.dto.response.ApartmentResponse;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** JSON <-> service objects for room inspections. */
public final class InspectionMapper {

    private InspectionMapper() {
    }

    public static ApartmentResponse toApartment(ApartmentView view) {
        if (view == null) {
            return null;
        }
        List<ApartmentResponse.Resident> residents = view.residents().stream()
                .map(InspectionMapper::toResident)
                .toList();
        List<ApartmentResponse.Day> week = view.week().stream()
                .sorted(Comparator.comparing(RoomInspection::getInspectionDate))
                .map(i -> new ApartmentResponse.Day(i.getInspectionDate(), i.isPassed()))
                .toList();
        return new ApartmentResponse(
                view.dormitory().getValue(),
                view.unit(),
                residents,
                toInspection(view.today()),
                week,
                view.failedDays(),
                view.repeatOffender(),
                view.date());
    }

    private static ApartmentResponse.Resident toResident(User student) {
        InspectionPart bedroom = RoomUnits.bedroomOf(student.getRoom());
        return new ApartmentResponse.Resident(student.getId(), student.getFullName(), student.getRoom(),
                bedroom == null ? null : bedroom.getValue());
    }

    private static ApartmentResponse.Inspection toInspection(RoomInspection inspection) {
        if (inspection == null) {
            return null;
        }
        List<ApartmentResponse.Part> parts = Arrays.stream(InspectionPart.values())
                .map(part -> new ApartmentResponse.Part(part.getValue(),
                        inspection.rating(part) == null ? null : inspection.rating(part).getValue(),
                        inspection.note(part)))
                .toList();
        User inspector = inspection.getInspector();
        return new ApartmentResponse.Inspection(
                inspection.getId(),
                inspection.getInspectionDate(),
                inspection.isPassed(),
                inspection.isRecheck(),
                inspection.getAttempts(),
                inspector == null ? null : inspector.getFullName(),
                inspection.getUpdatedAt(),
                parts);
    }

    public static Dormitory dormitory(String value) {
        Dormitory dormitory = Dormitory.fromValue(value);
        if (dormitory == null) {
            throw new BadRequestException("Изберете общежитие.");
        }
        return dormitory;
    }

    public static Map<InspectionPart, InspectionRating> ratings(List<InspectionSaveRequest.Part> parts) {
        Map<InspectionPart, InspectionRating> ratings = new EnumMap<>(InspectionPart.class);
        if (parts == null) {
            return ratings;
        }
        for (InspectionSaveRequest.Part item : parts) {
            if (item == null || item.rating() == null) {
                continue;
            }
            try {
                ratings.put(InspectionPart.fromValue(item.part()), InspectionRating.fromValue(item.rating()));
            } catch (IllegalArgumentException exception) {
                throw new BadRequestException("Невалидна оценка.");
            }
        }
        return ratings;
    }

    public static Map<InspectionPart, String> notes(List<InspectionSaveRequest.Part> parts) {
        Map<InspectionPart, String> notes = new EnumMap<>(InspectionPart.class);
        if (parts == null) {
            return notes;
        }
        for (InspectionSaveRequest.Part item : parts) {
            if (item == null || item.note() == null) {
                continue;
            }
            try {
                notes.put(InspectionPart.fromValue(item.part()), item.note());
            } catch (IllegalArgumentException exception) {
                throw new BadRequestException("Невалидна част на апартамента.");
            }
        }
        return notes;
    }
}
