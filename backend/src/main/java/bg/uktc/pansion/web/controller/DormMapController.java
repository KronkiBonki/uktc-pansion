package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.DormMapService;
import bg.uktc.pansion.service.EvacuationService;
import bg.uktc.pansion.web.dto.request.EvacuationRequests;
import bg.uktc.pansion.web.dto.response.DormMapResponses;
import bg.uktc.pansion.web.mapper.DormMapMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The dorm map and evacuations. */
@RestController
@RequestMapping("/api/v1")
public class DormMapController {

    private final DormMapService mapService;
    private final EvacuationService evacuationService;

    public DormMapController(DormMapService mapService, EvacuationService evacuationService) {
        this.mapService = mapService;
        this.evacuationService = evacuationService;
    }

    @GetMapping("/map")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DormMapResponses.Map map(@AuthenticationPrincipal AppUserPrincipal principal,
                                    @RequestParam(name = "dormitory", required = false) String dormitory) {
        return DormMapMapper.toMap(mapService.map(principal.getId(), parseOptional(dormitory)));
    }

    /** Any signed-in user: is there an evacuation going on that concerns me? */
    @GetMapping("/evacuations/active")
    @PreAuthorize("isAuthenticated()")
    public List<DormMapResponses.Evacuation> active(@AuthenticationPrincipal AppUserPrincipal principal) {
        return evacuationService.active(principal.getId()).stream().map(DormMapMapper::toEvacuation).toList();
    }

    @GetMapping("/evacuations/recent")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<DormMapResponses.Evacuation> recent(@AuthenticationPrincipal AppUserPrincipal principal) {
        return evacuationService.recent(principal.getId()).stream().map(DormMapMapper::toEvacuation).toList();
    }

    @PostMapping("/evacuations")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DormMapResponses.Evacuation start(@AuthenticationPrincipal AppUserPrincipal principal,
                                             @RequestBody EvacuationRequests.Start request) {
        Dormitory dormitory = parseOptional(request.dormitory());
        if (dormitory == null) {
            throw new BadRequestException("Изберете общежитие.");
        }
        return DormMapMapper.toEvacuation(
                evacuationService.start(principal.getId(), dormitory, !Boolean.FALSE.equals(request.drill())));
    }

    @PutMapping("/evacuations/{id}/students/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DormMapResponses.Evacuation setOut(@AuthenticationPrincipal AppUserPrincipal principal,
                                              @PathVariable Long id, @PathVariable Long studentId,
                                              @RequestBody EvacuationRequests.SetOut request) {
        return DormMapMapper.toEvacuation(evacuationService.setOut(principal.getId(), id, studentId,
                !Boolean.FALSE.equals(request.out())));
    }

    @PostMapping("/evacuations/active/me")
    @PreAuthorize("hasRole('STUDENT')")
    public DormMapResponses.Evacuation markMyselfOut(@AuthenticationPrincipal AppUserPrincipal principal) {
        return DormMapMapper.toEvacuation(evacuationService.markMyselfOut(principal.getId()));
    }

    @PostMapping("/evacuations/{id}/end")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public DormMapResponses.Evacuation end(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        return DormMapMapper.toEvacuation(evacuationService.end(principal.getId(), id));
    }

    private static Dormitory parseOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        Dormitory dormitory = Dormitory.fromValue(value);
        if (dormitory == null) {
            throw new BadRequestException("Невалидно общежитие.");
        }
        return dormitory;
    }
}
