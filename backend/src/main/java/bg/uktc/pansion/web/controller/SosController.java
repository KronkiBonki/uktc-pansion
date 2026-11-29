package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.SosService;
import bg.uktc.pansion.web.dto.request.SosRequest;
import bg.uktc.pansion.web.dto.request.SosResolveRequest;
import bg.uktc.pansion.web.dto.response.SosAlertResponse;
import bg.uktc.pansion.web.dto.response.SosSaveResponse;
import bg.uktc.pansion.web.mapper.ApiMapper;
import bg.uktc.pansion.web.mapper.RequestParser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** SOS / "I need help". */
@RestController
@RequestMapping("/api/v1/sos")
public class SosController {

    private final SosService sosService;

    public SosController(SosService sosService) {
        this.sosService = sosService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public SosSaveResponse raise(@AuthenticationPrincipal AppUserPrincipal principal,
                                 @Valid @RequestBody SosRequest request) {
        var alert = sosService.raise(principal.getId(), RequestParser.sosCategory(request.category()), request.message());
        return new SosSaveResponse("Сигналът е изпратен. Възпитателят на дежурство е уведомен.", ApiMapper.toSosAlert(alert));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public List<SosAlertResponse> mine(@AuthenticationPrincipal AppUserPrincipal principal) {
        return sosService.listMine(principal.getId()).stream().map(ApiMapper::toSosAlert).toList();
    }

    /** Staff: alerts still needing attention (polled by the red banner). */
    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<SosAlertResponse> active(@AuthenticationPrincipal AppUserPrincipal principal) {
        return sosService.listActive(principal.getId()).stream().map(ApiMapper::toSosAlert).toList();
    }

    @GetMapping("/recent")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<SosAlertResponse> recent(@AuthenticationPrincipal AppUserPrincipal principal) {
        return sosService.listRecent(principal.getId()).stream().map(ApiMapper::toSosAlert).toList();
    }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public SosSaveResponse acknowledge(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        return new SosSaveResponse("Ученикът вижда, че идвате.",
                ApiMapper.toSosAlert(sosService.acknowledge(principal.getId(), id)));
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public SosSaveResponse resolve(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id,
                                   @RequestBody(required = false) SosResolveRequest request) {
        return new SosSaveResponse("Сигналът е отбелязан като решен.",
                ApiMapper.toSosAlert(sosService.resolve(principal.getId(), id, request == null ? null : request.note())));
    }
}
