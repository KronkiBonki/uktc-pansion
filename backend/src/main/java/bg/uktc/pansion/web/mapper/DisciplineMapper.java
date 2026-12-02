package bg.uktc.pansion.web.mapper;

import bg.uktc.pansion.domain.entity.CleanupSession;
import bg.uktc.pansion.domain.entity.DisciplinePenalty;
import bg.uktc.pansion.domain.entity.DormRules;
import bg.uktc.pansion.domain.entity.NoiseReport;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.CleanupStatus;
import bg.uktc.pansion.domain.enums.PenaltyReason;
import bg.uktc.pansion.domain.enums.PersistableEnum;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.service.RulesView;
import bg.uktc.pansion.service.StudentDiscipline;
import bg.uktc.pansion.web.dto.response.DisciplineResponses;

import java.util.List;

/** JSON <-> service objects for the discipline features. */
public final class DisciplineMapper {

    private DisciplineMapper() {
    }

    public static DisciplineResponses.Student toStudent(StudentDiscipline d, boolean withHistory) {
        User student = d.student();
        DisciplinePenalty last = d.penalties().stream()
                .filter(DisciplinePenalty::isActive)
                .filter(p -> p.getReason() != PenaltyReason.MISSED)
                .findFirst()
                .orElse(null);
        return new DisciplineResponses.Student(
                student.getId(),
                student.getFullName(),
                student.getRoom(),
                value(student.getDormitory()),
                d.given(),
                d.done(),
                d.missed(),
                d.remaining(),
                toSession(d.today()),
                last == null ? null : value(last.getReason()),
                last == null ? null : last.getCreatedAt(),
                withHistory ? d.penalties().stream().map(DisciplineMapper::toPenalty).toList() : null,
                withHistory ? d.sessions().stream().map(DisciplineMapper::toSession).toList() : null);
    }

    private static DisciplineResponses.Penalty toPenalty(DisciplinePenalty p) {
        return new DisciplineResponses.Penalty(
                p.getId(),
                p.getAmount(),
                value(p.getReason()),
                p.getNote(),
                name(p.getGivenBy()),
                p.getCreatedAt(),
                p.isActive(),
                name(p.getCancelledBy()),
                p.getCancelledAt(),
                p.getCancelNote());
    }

    private static DisciplineResponses.Session toSession(CleanupSession s) {
        if (s == null) {
            return null;
        }
        return new DisciplineResponses.Session(s.getId(), s.getSessionDate(), value(s.getStatus()), name(s.getMarkedBy()));
    }

    public static DisciplineResponses.Noise toNoise(NoiseReport n) {
        return new DisciplineResponses.Noise(
                n.getId(),
                n.getRoom(),
                value(n.getDormitory()),
                n.getNote(),
                name(n.getReporter()),
                n.getReporter() == null ? null : n.getReporter().getRoom(),
                value(n.getStatus()),
                name(n.getHandledBy()),
                n.getHandledAt(),
                n.getHandledNote(),
                n.getCreatedAt());
    }

    public static DisciplineResponses.Rules toRules(RulesView view) {
        DormRules rules = view.rules();
        List<DisciplineResponses.Person> missing = view.notConfirmed() == null ? null : view.notConfirmed().stream()
                .map(u -> new DisciplineResponses.Person(u.getId(), u.getFullName(), u.getRoom(), value(u.getDormitory())))
                .toList();
        return new DisciplineResponses.Rules(
                rules == null ? null : rules.getId(),
                rules == null ? null : rules.getBody(),
                rules == null ? null : name(rules.getUpdatedBy()),
                rules == null ? null : rules.getCreatedAt(),
                view.acknowledged(),
                view.confirmedCount(),
                view.studentCount(),
                missing);
    }

    public static PenaltyReason reason(String value) {
        try {
            return PenaltyReason.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Изберете причина.");
        }
    }

    public static CleanupStatus cleanupStatus(String value) {
        try {
            return CleanupStatus.fromValue(value);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Изберете изпълнена или пропусната.");
        }
    }

    private static String name(User user) {
        return user == null ? null : user.getFullName();
    }

    private static String value(PersistableEnum persistable) {
        return persistable == null ? null : persistable.getValue();
    }
}
