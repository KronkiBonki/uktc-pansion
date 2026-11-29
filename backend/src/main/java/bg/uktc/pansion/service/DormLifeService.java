package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.SickDay;
import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.VisitStatus;

import java.time.LocalDate;
import java.util.List;

/** "Болен/а съм днес" and the visitor log. */
public interface DormLifeService {

    SickDay reportSick(Long studentId, String note);

    void cancelSick(Long studentId);

    /** Today's sick report of this student, or {@code null}. */
    SickDay mySickToday(Long studentId);

    /** Staff: students who are sick today in the dorm(s) they are on duty in. */
    List<SickDay> sickToday(Long staffId);

    Visit requestVisit(Long studentId, String guestName, String relation, LocalDate date, String time, String note);

    List<Visit> myVisits(Long studentId);

    /** Staff: visits from yesterday on, plus guests still inside. */
    List<Visit> visits(Long staffId);

    /** Staff approve / reject / mark arrived / mark left; a student can only cancel their own. */
    Visit moveVisit(Long userId, Long visitId, VisitStatus next);
}
