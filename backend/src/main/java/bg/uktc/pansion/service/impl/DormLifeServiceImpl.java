package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.SickDay;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.VisitStatus;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.repository.SickDayRepository;
import bg.uktc.pansion.repository.VisitRepository;
import bg.uktc.pansion.service.DormLifeService;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DisciplineRules;
import bg.uktc.pansion.service.support.VisitRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class DormLifeServiceImpl implements DormLifeService {

    private final SickDayRepository sickDays;
    private final VisitRepository visits;
    private final UserService userService;
    private final DisciplineRules scopeRules;
    private final VisitRules visitRules;
    private final Clock clock;

    public DormLifeServiceImpl(SickDayRepository sickDays,
                               VisitRepository visits,
                               UserService userService,
                               DisciplineRules scopeRules,
                               VisitRules visitRules,
                               Clock clock) {
        this.sickDays = sickDays;
        this.visits = visits;
        this.userService = userService;
        this.scopeRules = scopeRules;
        this.visitRules = visitRules;
        this.clock = clock;
    }

    // --- sick today ---------------------------------------------------------------

    @Override
    @Transactional
    public SickDay reportSick(Long studentId, String note) {
        User student = requireStudent(studentId);
        LocalDate today = LocalDate.now(clock);
        if (sickDays.findByStudentIdAndSickDate(student.getId(), today).isPresent()) {
            throw new BadRequestException("Вече си отбелязан/а като болен/а днес.");
        }
        return sickDays.save(new SickDay(student, today, clean(note, 200)));
    }

    @Override
    @Transactional
    public void cancelSick(Long studentId) {
        User student = requireStudent(studentId);
        sickDays.findByStudentIdAndSickDate(student.getId(), LocalDate.now(clock)).ifPresent(sickDays::delete);
    }

    @Override
    @Transactional(readOnly = true)
    public SickDay mySickToday(Long studentId) {
        User student = requireStudent(studentId);
        return sickDays.findByStudentIdAndSickDate(student.getId(), LocalDate.now(clock)).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SickDay> sickToday(Long staffId) {
        User staff = requireStaff(staffId);
        return sickDays.findForDay(LocalDate.now(clock), scopeRules.scope(staff.getRole(), staff.getDormitory()));
    }

    // --- visitors -----------------------------------------------------------------

    @Override
    @Transactional
    public Visit requestVisit(Long studentId, String guestName, String relation, LocalDate date, String time, String note) {
        User student = requireStudent(studentId);
        LocalDate today = LocalDate.now(clock);
        String name = clean(guestName, 100);
        if (name == null) {
            throw new BadRequestException("Въведете името на външното лице.");
        }
        if (!visitRules.dateAllowed(date, today)) {
            throw new BadRequestException("Външно лице може да се заяви от днес до " + VisitRules.MAX_DAYS_AHEAD + " дни напред.");
        }
        if (!visitRules.timeValid(time)) {
            throw new BadRequestException("Часът трябва да е във вида ЧЧ:ММ, напр. 17:30.");
        }
        long open = visits.findForStudent(student.getId(), today).stream().filter(v -> v.getStatus().isOpen()).count();
        if (open >= VisitRules.MAX_OPEN_PER_STUDENT) {
            throw new BadRequestException("Можете да имате до " + VisitRules.MAX_OPEN_PER_STUDENT + " предстоящи посещения.");
        }
        String cleanTime = time == null || time.isBlank() ? null : time.trim();
        return visits.save(new Visit(student, name, clean(relation, 60), date, cleanTime, clean(note, 200)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Visit> myVisits(Long studentId) {
        User student = requireStudent(studentId);
        return visits.findForStudent(student.getId(), LocalDate.now(clock).minusDays(7));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Visit> visits(Long staffId) {
        User staff = requireStaff(staffId);
        return visits.findForStaff(LocalDate.now(clock).minusDays(1), scopeRules.scope(staff.getRole(), staff.getDormitory()));
    }

    @Override
    @Transactional
    public Visit moveVisit(Long userId, Long visitId, VisitStatus next) {
        User user = userService.getCurrentUser(userId);
        Visit visit = visits.findByIdWithPeople(visitId)
                .orElseThrow(() -> new NotFoundException("Посещението не е намерено."));
        if (next == null) {
            throw new BadRequestException("Невалидно действие.");
        }
        if (user.getRole() == Role.STUDENT) {
            if (!visit.getStudent().getId().equals(user.getId()) || next != VisitStatus.CANCELLED) {
                throw new ForbiddenException("Можете само да откажете свое посещение.");
            }
        } else if (user.getRole() == Role.ADMIN || user.getRole() == Role.COUNSELOR) {
            if (!scopeRules.canManage(user.getRole(), user.getDormitory(), visit.getStudent().getDormitory())) {
                throw new ForbiddenException("Посещението е в другото общежитие.");
            }
            if (next == VisitStatus.CANCELLED) {
                throw new BadRequestException("Използвайте „Откажи“.");
            }
        } else {
            throw new ForbiddenException("Нямате достъп до посещенията.");
        }
        if (!visit.getStatus().canMoveTo(next)) {
            throw new BadRequestException("Посещението вече е в друго състояние. Обновете страницата.");
        }
        visit.moveTo(next, user, clock.instant());
        return visits.save(visit);
    }

    // --- helpers ------------------------------------------------------------------

    private User requireStudent(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Само за ученици.");
        }
        return user;
    }

    private User requireStaff(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.COUNSELOR) {
            throw new ForbiddenException("Само за администратор и възпитатели.");
        }
        return user;
    }

    private static String clean(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > max) {
            throw new BadRequestException("Текстът е твърде дълъг (до " + max + " символа).");
        }
        return trimmed;
    }
}
