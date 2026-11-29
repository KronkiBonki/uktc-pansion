package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.ApartmentView;
import bg.uktc.pansion.service.InspectionService;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.RoomUnits;
import bg.uktc.pansion.web.dto.request.InspectionSaveRequest;
import bg.uktc.pansion.web.dto.response.ApartmentResponse;
import bg.uktc.pansion.web.dto.response.InspectionSaveResponse;
import bg.uktc.pansion.web.dto.response.MyApartmentResponse;
import bg.uktc.pansion.web.mapper.InspectionMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Daily room inspections by the counselors. */
@RestController
@RequestMapping("/api/v1/inspections")
public class InspectionController {

    private final InspectionService inspectionService;
    private final UserService userService;

    public InspectionController(InspectionService inspectionService, UserService userService) {
        this.inspectionService = inspectionService;
        this.userService = userService;
    }

    @GetMapping("/today")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public List<ApartmentResponse> today(@AuthenticationPrincipal AppUserPrincipal principal) {
        return inspectionService.board(principal.getId()).stream().map(InspectionMapper::toApartment).toList();
    }

    @PutMapping("/today")
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public InspectionSaveResponse save(@AuthenticationPrincipal AppUserPrincipal principal,
                                       @RequestBody InspectionSaveRequest request) {
        ApartmentView view = inspectionService.save(
                principal.getId(),
                InspectionMapper.dormitory(request.dormitory()),
                request.unit(),
                InspectionMapper.ratings(request.parts()),
                InspectionMapper.notes(request.parts()),
                Boolean.TRUE.equals(request.recheck()));
        String message;
        if (view.today().isPassed()) {
            message = "Апартамент " + view.unit() + " е изряден.";
        } else if (view.today().isRecheck()) {
            message = "Апартамент " + view.unit() + " не е изряден — ще бъде проверен отново.";
        } else {
            message = "Апартамент " + view.unit() + " не е изряден.";
        }
        return new InspectionSaveResponse(message, InspectionMapper.toApartment(view));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public MyApartmentResponse mine(@AuthenticationPrincipal AppUserPrincipal principal) {
        User student = userService.getCurrentUser(principal.getId());
        InspectionPart bedroom = RoomUnits.bedroomOf(student.getRoom());
        return new MyApartmentResponse(bedroom == null ? null : bedroom.getValue(),
                InspectionMapper.toApartment(inspectionService.mine(principal.getId())));
    }
}
