package bg.uktc.pansion.web.mapper;

import bg.uktc.pansion.domain.entity.SickDay;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.VisitStatus;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.web.dto.response.DormLifeResponses;

public final class DormLifeMapper {

    private DormLifeMapper() {
    }

    public static DormLifeResponses.Sick toSick(SickDay day) {
        if (day == null) {
            return null;
        }
        User s = day.getStudent();
        return new DormLifeResponses.Sick(day.getId(), s.getId(), s.getFullName(), s.getRoom(),
                s.getDormitory() == null ? null : s.getDormitory().getValue(), day.getSickDate(), day.getNote(), day.getCreatedAt());
    }

    public static DormLifeResponses.Visit toVisit(Visit v) {
        User s = v.getStudent();
        User reviewer = v.getReviewedBy();
        return new DormLifeResponses.Visit(
                v.getId(),
                s.getId(),
                s.getFullName(),
                s.getRoom(),
                s.getDormitory() == null ? null : s.getDormitory().getValue(),
                v.getGuestName(),
                v.getRelation(),
                v.getVisitDate(),
                v.getVisitTime(),
                v.getNote(),
                v.getStatus().getValue(),
                reviewer == null ? null : reviewer.getFullName(),
                v.getReviewedAt(),
                v.getArrivedAt(),
                v.getLeftAt(),
                v.getCreatedAt());
    }

    public static VisitStatus visitStatus(String value) {
        try {
            return VisitStatus.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Невалидно действие.");
        }
    }
}
