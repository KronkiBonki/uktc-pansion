package bg.uktc.pansion.service.support;

import bg.uktc.pansion.config.properties.AppProperties;
import bg.uktc.pansion.domain.enums.Role;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Central authority for role assignment rules (replaces the legacy {@code SystemRoles} helpers).
 *
 * <p>The configured system-admin email is always promoted to {@link Role#ADMIN}; any other email
 * may only be a {@link Role#STUDENT} or {@link Role#COUNSELOR}. Keeping this in one place satisfies
 * the Single Responsibility Principle and avoids the rule drifting across the codebase.</p>
 */
@Component
public class RolePolicy {

    private final AppProperties appProperties;

    public RolePolicy(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    public boolean isSystemAdminEmail(String email) {
        return normalizeEmail(email).equals(appProperties.systemAdminEmail());
    }

    public String systemAdminEmail() {
        return appProperties.systemAdminEmail();
    }

    /** Role for a brand-new self-registration: admin only for the system email, otherwise student. */
    public Role roleForSelfRegistration(String email) {
        return isSystemAdminEmail(email) ? Role.ADMIN : Role.STUDENT;
    }

    /**
     * Whether this email may create its own account. The system admin always may; everyone else
     * needs one of the configured school domains (counselors get their accounts from the admin).
     */
    public boolean maySelfRegister(String email) {
        if (isSystemAdminEmail(email)) {
            return true;
        }
        List<String> domains = appProperties.signupDomainList();
        if (domains.isEmpty()) {
            return true;
        }
        String normalized = normalizeEmail(email);
        int at = normalized.lastIndexOf('@');
        return at >= 0 && domains.contains(normalized.substring(at + 1));
    }

    public List<String> signupDomains() {
        return appProperties.signupDomainList();
    }

    /** Role for an admin-managed create/update, clamped to what the email is allowed to be. */
    public Role normalizeManagedRole(Role requested, String email) {
        if (isSystemAdminEmail(email)) {
            return Role.ADMIN;
        }
        if (requested == Role.COUNSELOR || requested == Role.MAINTENANCE) {
            return requested;
        }
        return Role.STUDENT;
    }

    /** The role the account should currently have, used to self-heal drifted roles. */
    public Role expectedRole(String email, Role currentRole) {
        if (isSystemAdminEmail(email)) {
            return Role.ADMIN;
        }
        return normalizeManagedRole(currentRole, email);
    }
}
