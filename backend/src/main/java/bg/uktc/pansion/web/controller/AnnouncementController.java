package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.AnnouncementService;
import bg.uktc.pansion.service.command.AnnouncementCommand;
import bg.uktc.pansion.web.dto.request.AnnouncementRequest;
import bg.uktc.pansion.web.dto.response.AnnouncementResponse;
import bg.uktc.pansion.web.dto.response.AnnouncementSaveResponse;
import bg.uktc.pansion.web.dto.response.MessageResponse;
import bg.uktc.pansion.web.mapper.ApiMapper;
import bg.uktc.pansion.web.mapper.RequestParser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    /** Everyone: current announcements for their dorm and for all. */
    @GetMapping
    public List<AnnouncementResponse> visible(@AuthenticationPrincipal AppUserPrincipal principal) {
        return announcementService.listVisible(principal.getId()).stream().map(ApiMapper::toAnnouncement).toList();
    }

    /** Posters: the announcements they can edit (admins: all, expired included). */
    @GetMapping("/manage")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'MAINTENANCE')")
    public List<AnnouncementResponse> managed(@AuthenticationPrincipal AppUserPrincipal principal) {
        return announcementService.listManaged(principal.getId()).stream().map(ApiMapper::toAnnouncement).toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'MAINTENANCE')")
    public AnnouncementSaveResponse create(@AuthenticationPrincipal AppUserPrincipal principal,
                                           @Valid @RequestBody AnnouncementRequest request) {
        var created = announcementService.create(principal.getId(), toCommand(request));
        return new AnnouncementSaveResponse(
                created.isEmailed() ? "Съобщението е публикувано и изпратено по имейл." : "Съобщението е публикувано.",
                ApiMapper.toAnnouncement(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'MAINTENANCE')")
    public AnnouncementSaveResponse update(@AuthenticationPrincipal AppUserPrincipal principal,
                                           @PathVariable Long id,
                                           @Valid @RequestBody AnnouncementRequest request) {
        var updated = announcementService.update(principal.getId(), id, toCommand(request));
        return new AnnouncementSaveResponse("Съобщението е обновено.", ApiMapper.toAnnouncement(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR', 'MAINTENANCE')")
    public MessageResponse delete(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
        announcementService.delete(principal.getId(), id);
        return new MessageResponse("Съобщението е изтрито.");
    }

    private AnnouncementCommand toCommand(AnnouncementRequest request) {
        return new AnnouncementCommand(
                request.title(),
                request.body(),
                RequestParser.audience(request.audience()),
                Boolean.TRUE.equals(request.important()),
                RequestParser.optionalDate(request.visibleUntil()),
                Boolean.TRUE.equals(request.sendEmail()));
    }
}
