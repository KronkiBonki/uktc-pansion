package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.DisciplineService;
import bg.uktc.pansion.service.StudentDiscipline;
import bg.uktc.pansion.web.dto.request.DisciplineRequests;
import bg.uktc.pansion.web.dto.response.DisciplineResponses;
import bg.uktc.pansion.web.mapper.DisciplineMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Оборки and anonymous noise reports. */
@RestController
@RequestMapping("/api/v1/discipline")
public class DisciplineController {

    private final DisciplineService disciplineService;

    public DisciplineController(DisciplineService disciplineService) {
        this.disciplineService = disciplineService;
    }

    // --- оборки ------------------------------------------------------------------

    @GetMapping("/board")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<DisciplineResponses.Student> board(@AuthenticationPrincipal AppUserPrincipal principal) {
        return disciplineService.board(principal.getId()).stream()
                .map(d -> DisciplineMapper.toStudent(d, false))
                .toList();
    }

    @GetMapping("/students/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DisciplineResponses.Student student(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        return DisciplineMapper.toStudent(disciplineService.student(principal.getId(), id), true);
    }

    @PostMapping("/penalties")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DisciplineResponses.Saved give(@AuthenticationPrincipal AppUserPrincipal principal,
                                          @RequestBody DisciplineRequests.GivePenalty request) {
        if (request.student_id() == null || request.amount() == null) {
            throw new BadRequestException("Изберете ученик и брой оборки.");
        }
        StudentDiscipline result = disciplineService.give(principal.getId(), request.student_id(), request.amount(),
                DisciplineMapper.reason(request.reason()), request.note());
        return saved(request.amount() + " " + (request.amount() == 1 ? "оборка" : "оборки") + " за "
                + result.student().getFullName() + ".", result);
    }

    @PostMapping("/penalties/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public DisciplineResponses.Saved cancel(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id,
                                            @RequestBody(required = false) DisciplineRequests.CancelPenalty request) {
        return saved("Оборките са отменени.",
                disciplineService.cancel(principal.getId(), id, request == null ? null : request.note()));
    }

    @PostMapping("/sessions")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DisciplineResponses.Saved mark(@AuthenticationPrincipal AppUserPrincipal principal,
                                          @RequestBody DisciplineRequests.MarkCleanup request) {
        if (request.student_id() == null) {
            throw new BadRequestException("Изберете ученик.");
        }
        var status = DisciplineMapper.cleanupStatus(request.status());
        StudentDiscipline result = disciplineService.mark(principal.getId(), request.student_id(), status);
        String message = switch (status) {
            case DONE -> "Оборката е отбелязана като изпълнена.";
            case MISSED -> "Отбелязано „не се яви“ — добавена е 1 оборка.";
        };
        return saved(message, result);
    }

    @DeleteMapping("/sessions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DisciplineResponses.Saved undo(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        return saved("Отметката е отменена.", disciplineService.undoMark(principal.getId(), id));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public DisciplineResponses.Student mine(@AuthenticationPrincipal AppUserPrincipal principal) {
        return DisciplineMapper.toStudent(disciplineService.mine(principal.getId()), true);
    }

    // --- noise -------------------------------------------------------------------

    @PostMapping("/noise")
    @PreAuthorize("hasRole('STUDENT')")
    public DisciplineResponses.NoiseSaved reportNoise(@AuthenticationPrincipal AppUserPrincipal principal,
                                                      @RequestBody DisciplineRequests.ReportNoise request) {
        var report = disciplineService.reportNoise(principal.getId(), request.room(), request.note());
        return new DisciplineResponses.NoiseSaved("Сигналът е изпратен анонимно до възпитателя.",
                DisciplineMapper.toNoise(report));
    }

    @GetMapping("/noise/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public List<DisciplineResponses.Noise> myNoise(@AuthenticationPrincipal AppUserPrincipal principal) {
        return disciplineService.myNoiseReports(principal.getId()).stream().map(DisciplineMapper::toNoise).toList();
    }

    @GetMapping("/noise")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<DisciplineResponses.Noise> noise(@AuthenticationPrincipal AppUserPrincipal principal) {
        return disciplineService.noiseReports(principal.getId()).stream().map(DisciplineMapper::toNoise).toList();
    }

    @PostMapping("/noise/{id}/handle")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DisciplineResponses.NoiseSaved handleNoise(@AuthenticationPrincipal AppUserPrincipal principal,
                                                      @PathVariable Long id,
                                                      @RequestBody(required = false) DisciplineRequests.HandleNoise request) {
        var report = disciplineService.handleNoise(principal.getId(), id, request == null ? null : request.note());
        return new DisciplineResponses.NoiseSaved("Сигналът е отбелязан като проверен.", DisciplineMapper.toNoise(report));
    }

    private static DisciplineResponses.Saved saved(String message, StudentDiscipline result) {
        return new DisciplineResponses.Saved(message, DisciplineMapper.toStudent(result, true));
    }
}
