package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.RulesService;
import bg.uktc.pansion.web.dto.request.DisciplineRequests;
import bg.uktc.pansion.web.dto.response.DisciplineResponses;
import bg.uktc.pansion.web.mapper.DisciplineMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The dorm rules: everyone reads them, the admin edits them, students confirm them. */
@RestController
@RequestMapping("/api/v1/rules")
public class RulesController {

    private final RulesService rulesService;

    public RulesController(RulesService rulesService) {
        this.rulesService = rulesService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public DisciplineResponses.Rules current(@AuthenticationPrincipal AppUserPrincipal principal) {
        return DisciplineMapper.toRules(rulesService.current(principal.getId()));
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public DisciplineResponses.Rules update(@AuthenticationPrincipal AppUserPrincipal principal,
                                            @RequestBody DisciplineRequests.UpdateRules request) {
        return DisciplineMapper.toRules(rulesService.update(principal.getId(), request.body()));
    }

    @PostMapping("/acknowledge")
    @PreAuthorize("hasRole('STUDENT')")
    public DisciplineResponses.Rules acknowledge(@AuthenticationPrincipal AppUserPrincipal principal) {
        return DisciplineMapper.toRules(rulesService.acknowledge(principal.getId()));
    }
}
