package bg.uktc.pansion.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

/**
 * Core application settings that are not security or transport specific.
 *
 * @param systemAdminEmail the email that is always promoted to the admin role
 * @param frontendBaseUrl  public URL of the SPA, used when building links in emails
 * @param timezone         the IANA timezone the business logic operates in
 * @param signupEmailDomains comma-separated email domains allowed to sign up on their own
 *                           (e.g. {@code uktc-bg.com}); empty means any domain
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String systemAdminEmail,
        String frontendBaseUrl,
        String timezone,
        String signupEmailDomains
) {
    public AppProperties {
        if (systemAdminEmail == null || systemAdminEmail.isBlank()) {
            systemAdminEmail = "konstantinnikolaev2022@gmail.com";
        }
        systemAdminEmail = systemAdminEmail.trim().toLowerCase();
        if (frontendBaseUrl == null || frontendBaseUrl.isBlank()) {
            frontendBaseUrl = "http://localhost:8080";
        }
        frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
        if (timezone == null || timezone.isBlank()) {
            timezone = "Europe/Sofia";
        }
        signupEmailDomains = signupEmailDomains == null ? "" : signupEmailDomains.trim().toLowerCase();
    }

    /** The allowed sign-up domains without a leading {@code @}; empty when anyone may sign up. */
    public List<String> signupDomainList() {
        return Arrays.stream(signupEmailDomains.split(","))
                .map(String::trim)
                .map(domain -> domain.startsWith("@") ? domain.substring(1) : domain)
                .filter(domain -> !domain.isEmpty())
                .toList();
    }
}
