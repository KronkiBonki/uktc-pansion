package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.RepairService;
import bg.uktc.pansion.service.command.RepairRequestCommand;
import bg.uktc.pansion.web.dto.request.RepairRequestRequest;
import bg.uktc.pansion.web.dto.request.RepairStatusRequest;
import bg.uktc.pansion.web.dto.response.RepairRequestResponse;
import bg.uktc.pansion.web.dto.response.RepairSaveResponse;
import bg.uktc.pansion.web.mapper.ApiMapper;
import bg.uktc.pansion.web.mapper.RequestParser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/repairs")
public class RepairController {

    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    /** Students: report a problem. */
    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public RepairSaveResponse create(@AuthenticationPrincipal AppUserPrincipal principal,
                                     @Valid @RequestBody RepairRequestRequest request) {
        var created = repairService.create(principal.getId(), new RepairRequestCommand(
                request.location(),
                RequestParser.repairCategory(request.category()),
                request.description(),
                Boolean.TRUE.equals(request.urgent())));
        return new RepairSaveResponse("Заявката за ремонт е изпратена.", ApiMapper.toRepairRequest(created));
    }

    /** Students: their own requests. */
    @GetMapping("/mine")
    public List<RepairRequestResponse> mine(@AuthenticationPrincipal AppUserPrincipal principal) {
        return repairService.listMine(principal.getId()).stream().map(ApiMapper::toRepairRequest).toList();
    }

    /** Staff: requests for their dorm (admins and maintenance: all), open and urgent first. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'MAINTENANCE')")
    public List<RepairRequestResponse> all(@AuthenticationPrincipal AppUserPrincipal principal) {
        return repairService.listForStaff(principal.getId()).stream().map(ApiMapper::toRepairRequest).toList();
    }

    /** Staff: move a request to in_progress, fixed or rejected (rejected needs a comment). */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'MAINTENANCE')")
    public RepairSaveResponse changeStatus(@AuthenticationPrincipal AppUserPrincipal principal,
                                           @PathVariable Long id,
                                           @Valid @RequestBody RepairStatusRequest request) {
        var updated = repairService.changeStatus(
                principal.getId(), id, RequestParser.repairStatus(request.status()), request.comment());
        return new RepairSaveResponse("Статусът е обновен.", ApiMapper.toRepairRequest(updated));
    }
}
