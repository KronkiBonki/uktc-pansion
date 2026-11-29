package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.NoiseReport;
import bg.uktc.pansion.domain.enums.CleanupStatus;
import bg.uktc.pansion.domain.enums.PenaltyReason;

import java.util.List;

public interface DisciplineService {

    /** Staff: every student in the dorm(s) they are on duty in, with their оборки. */
    List<StudentDiscipline> board(Long staffId);

    StudentDiscipline student(Long staffId, Long studentId);

    StudentDiscipline give(Long staffId, Long studentId, int amount, PenaltyReason reason, String note);

    /** Admin only. */
    StudentDiscipline cancel(Long adminId, Long penaltyId, String note);

    /** Mark today's оборка as done, or missed (which adds one more). */
    StudentDiscipline mark(Long staffId, Long studentId, CleanupStatus status);

    StudentDiscipline undoMark(Long staffId, Long sessionId);

    StudentDiscipline mine(Long studentId);

    NoiseReport reportNoise(Long studentId, String room, String note);

    List<NoiseReport> myNoiseReports(Long studentId);

    List<NoiseReport> noiseReports(Long staffId);

    NoiseReport handleNoise(Long staffId, Long reportId, String note);
}
