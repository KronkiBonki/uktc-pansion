package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.CleanupSession;
import bg.uktc.pansion.domain.entity.DisciplinePenalty;
import bg.uktc.pansion.domain.entity.User;

import java.util.List;

/**
 * One student's оборки: how many were given (not cancelled), done, missed and still owed,
 * today's mark (or {@code null}) and the full history, newest first.
 */
public record StudentDiscipline(
        User student,
        int given,
        int done,
        int missed,
        int remaining,
        CleanupSession today,
        List<DisciplinePenalty> penalties,
        List<CleanupSession> sessions
) {
}
