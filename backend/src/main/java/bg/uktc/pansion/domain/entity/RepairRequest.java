package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.RepairCategory;
import bg.uktc.pansion.domain.enums.RepairStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/** A problem a student reported (e.g. "room 214 - door hinge broken") and its repair status. */
@Entity
@Table(name = "repair_requests")
public class RepairRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "location", nullable = false)
    private String location;

    @Column(name = "category", nullable = false)
    private RepairCategory category;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "urgent", nullable = false)
    private boolean urgent;

    @Column(name = "status", nullable = false)
    private RepairStatus status;

    @Column(name = "staff_comment", columnDefinition = "TEXT")
    private String staffComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handled_by")
    private User handledBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected RepairRequest() {
        // for JPA
    }

    public RepairRequest(User student, String location, RepairCategory category, String description, boolean urgent) {
        this.student = student;
        this.location = location;
        this.category = category;
        this.description = description;
        this.urgent = urgent;
        this.status = RepairStatus.NEW;
    }

    /** Moves the request to a new status; the caller validates the move with {@link RepairStatus#canMoveTo}. */
    public void changeStatus(RepairStatus newStatus, String comment, User staff, Instant when) {
        this.status = newStatus;
        if (comment != null && !comment.isBlank()) {
            this.staffComment = comment;
        }
        this.handledBy = staff;
        this.updatedAt = when;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public String getLocation() {
        return location;
    }

    public RepairCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public boolean isUrgent() {
        return urgent;
    }

    public RepairStatus getStatus() {
        return status;
    }

    public String getStaffComment() {
        return staffComment;
    }

    public User getHandledBy() {
        return handledBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
