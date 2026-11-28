package bg.uktc.pansion.domain.enums;

import java.util.Arrays;

/** System roles. The system admin email is always resolved to {@link #ADMIN}. */
public enum Role implements PersistableEnum {
    ADMIN("admin"),
    COUNSELOR("counselor"),
    STUDENT("student"),
    /** Maintenance worker ("майстор"): sees and handles repair requests from every dorm, nothing else. */
    MAINTENANCE("maintenance");

    private final String value;

    Role(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    public boolean isStaff() {
        return this == ADMIN || this == COUNSELOR;
    }

    /** Who may view and update repair requests. */
    public boolean canManageRepairs() {
        return this == ADMIN || this == COUNSELOR || this == MAINTENANCE;
    }

    /** Who may post announcements: admins, counselors (own dorm) and maintenance workers. */
    public boolean canPostAnnouncements() {
        return this == ADMIN || this == COUNSELOR || this == MAINTENANCE;
    }

    /** Students must belong to a dorm; counselors may be on duty in one dorm or both (none set). */
    public boolean requiresDormitory() {
        return this == STUDENT;
    }

    /** Students and counselors belong to one dorm; admins and maintenance workers cover both. */
    public boolean hasDormitory() {
        return this == STUDENT || this == COUNSELOR;
    }

    public static Role fromValue(String value) {
        return Arrays.stream(values())
                .filter(role -> role.value.equalsIgnoreCase(value))
                .findFirst()
                .orElse(STUDENT);
    }
}
