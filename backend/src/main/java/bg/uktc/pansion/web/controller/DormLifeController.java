package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.domain.entity.SickDay;
import bg.uktc.pansion.domain.enums.VisitStatus;
import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.DormLifeService;
import bg.uktc.pansion.web.dto.request.DormLifeRequests;
import bg.uktc.pansion.web.dto.response.DormLifeResponses;
import bg.uktc.pansion.web.mapper.DormLifeMapper;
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

/** "Болен/а съм днес" and the visitor log. */
@RestController
@RequestMapping("/api/v1")
public class DormLifeController {

    private final DormLifeService service;

    public DormLifeController(DormLifeService service) {
        this.service = service;
    }

    @PostMapping("/sick")
    @PreAuthorize("hasRole('STUDENT')")
    public DormLifeResponses.MySick reportSick(@AuthenticationPrincipal AppUserPrincipal principal,
                                               @RequestBody(required = false) DormLifeRequests.ReportSick request) {
        SickDay day = service.reportSick(principal.getId(), request == null ? null : request.note());
        return new DormLifeResponses.MySick(true, DormLifeMapper.toSick(day));
    }

    @DeleteMapping("/sick/today")
    @PreAuthorize("hasRole('STUDENT')")
    public DormLifeResponses.MySick cancelSick(@AuthenticationPrincipal AppUserPrincipal principal) {
        service.cancelSick(principal.getId());
        return new DormLifeResponses.MySick(false, null);
    }

    @GetMapping("/sick/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public DormLifeResponses.MySick mySick(@AuthenticationPrincipal AppUserPrincipal principal) {
        SickDay day = service.mySickToday(principal.getId());
        return new DormLifeResponses.MySick(day != null, DormLifeMapper.toSick(day));
    }

    @GetMapping("/sick/today")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<DormLifeResponses.Sick> sickToday(@AuthenticationPrincipal AppUserPrincipal principal) {
        return service.sickToday(principal.getId()).stream().map(DormLifeMapper::toSick).toList();
    }

    @PostMapping("/visits")
    @PreAuthorize("hasRole('STUDENT')")
    public DormLifeResponses.VisitSaved requestVisit(@AuthenticationPrincipal AppUserPrincipal principal,
                                                     @RequestBody DormLifeRequests.RequestVisit request) {
        var visit = service.requestVisit(principal.getId(), request.guest_name(), request.relation(),
                request.visit_date(), request.visit_time(), request.note());
        return new DormLifeResponses.VisitSaved("Заявката е изпратена до възпитателя.", DormLifeMapper.toVisit(visit));
    }

    @GetMapping("/visits/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public List<DormLifeResponses.Visit> myVisits(@AuthenticationPrincipal AppUserPrincipal principal) {
        return service.myVisits(principal.getId()).stream().map(DormLifeMapper::toVisit).toList();
    }

    @GetMapping("/visits")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<DormLifeResponses.Visit> visits(@AuthenticationPrincipal AppUserPrincipal principal) {
        return service.visits(principal.getId()).stream().map(DormLifeMapper::toVisit).toList();
    }

    @PostMapping("/visits/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public DormLifeResponses.VisitSaved moveVisit(@AuthenticationPrincipal AppUserPrincipal principal,
                                                  @PathVariable Long id,
                                                  @RequestBody DormLifeRequests.MoveVisit request) {
        VisitStatus next = DormLifeMapper.visitStatus(request.status());
        var visit = service.moveVisit(principal.getId(), id, next);
        String message = switch (next) {
            case APPROVED -> "Посещението е одобрено.";
            case REJECTED -> "Посещението е отказано.";
            case INSIDE -> "Външното лице е отбелязано като пристигнало.";
            case LEFT -> "Външното лице е отбелязано като тръгнало.";
            case CANCELLED -> "Посещението е отменено.";
            case PENDING -> "Записано.";
        };
        return new DormLifeResponses.VisitSaved(message, DormLifeMapper.toVisit(visit));
    }
}
