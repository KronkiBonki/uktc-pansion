package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.impl.DemoDataService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Demo mode: load or clear realistic sample data (admin only; hidden with DEMO_MODE_ALLOWED=false). */
@RestController
@RequestMapping("/api/v1/demo")
public class DemoController {

    private final DemoDataService demo;

    public DemoController(DemoDataService demo) {
        this.demo = demo;
    }

    public record Account(String role, String name, String email, String dormitory, String room) {
    }

    public record Status(boolean allowed, boolean active, String password, List<Account> accounts) {
    }

    public record Banner(boolean active) {
    }

    /** For every signed-in user: show the "ДЕМО" label while demo data is loaded. */
    @GetMapping("/banner")
    @PreAuthorize("isAuthenticated()")
    public Banner banner() {
        return new Banner(demo.isAllowed() && demo.isActive());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Status status() {
        return status(demo.isAllowed() && demo.isActive());
    }

    @PostMapping("/load")
    @PreAuthorize("hasRole('ADMIN')")
    public Status load(@AuthenticationPrincipal AppUserPrincipal principal) {
        demo.load(principal.getId());
        return status(true);
    }

    @PostMapping("/clear")
    @PreAuthorize("hasRole('ADMIN')")
    public Status clear(@AuthenticationPrincipal AppUserPrincipal principal) {
        demo.clear(principal.getId());
        return status(false);
    }

    private Status status(boolean active) {
        if (!demo.isAllowed()) {
            return new Status(false, false, null, List.of());
        }
        List<Account> accounts = active ? demo.showcaseAccounts().stream().map(DemoController::account).toList() : List.of();
        return new Status(true, active, active ? DemoDataService.PASSWORD : null, accounts);
    }

    private static Account account(User u) {
        return new Account(u.getRole().getValue(), u.getFullName(), u.getEmail(),
                u.getDormitory() == null ? null : u.getDormitory().getValue(), u.getRoom());
    }
}
