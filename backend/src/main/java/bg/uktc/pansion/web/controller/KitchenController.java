package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.KitchenService;
import bg.uktc.pansion.web.dto.request.KitchenRequestRequest;
import bg.uktc.pansion.web.dto.response.KitchenSnapshotResponse;
import bg.uktc.pansion.web.dto.response.MessageResponse;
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

/** Shared kitchen + laundry room (in dorm 1's building). */
@RestController
@RequestMapping("/api/v1/kitchen")
public class KitchenController {

    private final KitchenService kitchenService;

    public KitchenController(KitchenService kitchenService) {
        this.kitchenService = kitchenService;
    }

    /** Device status for everyone; staff also get pending and active requests. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'STUDENT')")
    public KitchenSnapshotResponse snapshot(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ApiMapper.toKitchenSnapshot(kitchenService.snapshot(principal.getId()));
    }

    @PostMapping("/requests")
    @PreAuthorize("hasRole('STUDENT')")
    public MessageResponse create(@AuthenticationPrincipal AppUserPrincipal principal,
                                  @Valid @RequestBody KitchenRequestRequest request) {
        kitchenService.create(principal.getId(), RequestParser.kitchenDevices(request.devices()), request.note());
        return new MessageResponse("Заявката е изпратена. Изчакайте одобрение от възпитател в Общежитие 1.");
    }

    @PostMapping("/requests/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public MessageResponse approve(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        kitchenService.review(principal.getId(), id, true);
        return new MessageResponse("Заявката е одобрена.");
    }

    @PostMapping("/requests/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public MessageResponse reject(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        kitchenService.review(principal.getId(), id, false);
        return new MessageResponse("Заявката е отказана.");
    }

    /** Frees every device of the request ("Приключих всичко"). */
    @PostMapping("/requests/{id}/finish")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'STUDENT')")
    public MessageResponse finish(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        kitchenService.finish(principal.getId(), id);
        return new MessageResponse("Готово - всички уреди са освободени.");
    }

    /** Frees one device of the request. */
    @PostMapping("/requests/{id}/devices/{device}/release")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'STUDENT')")
    public MessageResponse release(@AuthenticationPrincipal AppUserPrincipal principal,
                                   @PathVariable Long id, @PathVariable String device) {
        kitchenService.releaseDevice(principal.getId(), id, RequestParser.kitchenDevice(device));
        return new MessageResponse("Уредът е освободен.");
    }

    @PostMapping("/requests/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public MessageResponse cancel(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        kitchenService.cancel(principal.getId(), id);
        return new MessageResponse("Заявката е отменена.");
    }
}
