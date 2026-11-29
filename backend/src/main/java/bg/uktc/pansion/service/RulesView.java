package bg.uktc.pansion.service;

import bg.uktc.pansion.domain.entity.DormRules;
import bg.uktc.pansion.domain.entity.User;

import java.util.List;

/**
 * The current dorm rules ({@code null} if none were published yet), whether this user confirmed
 * them, and, for staff only, who still has not confirmed ({@code null} for students).
 */
public record RulesView(
        DormRules rules,
        boolean acknowledged,
        Integer confirmedCount,
        Integer studentCount,
        List<User> notConfirmed
) {
}
