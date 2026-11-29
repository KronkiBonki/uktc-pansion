package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.SosCategory;
import bg.uktc.pansion.domain.enums.SosStatus;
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

/** A student's call for help, handled by a counselor on duty in their dorm (or an admin). */
@Entity
@Table(name = "sos_alerts")
public class SosAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "category", nullable = false)
    private SosCategory category;

    @Column(name = "message", length = 300)
    private String message;

    @Column(name = "status", nullable = false)
    private SosStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "acknowledged_by")
    private User acknowledgedBy;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolution_note", length = 300)
    private String resolutionNote;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected SosAlert() {
        // for JPA
    }

    public SosAlert(User student, SosCategory category, String message) {
        this.student = student;
        this.category = category;
        this.message = message;
        this.status = SosStatus.OPEN;
    }

    public void acknowledge(User staff, Instant when) {
        this.status = SosStatus.ACKNOWLEDGED;
        this.acknowledgedBy = staff;
        this.acknowledgedAt = when;
    }

    public void resolve(User staff, String note, Instant when) {
        if (acknowledgedBy == null) {
            this.acknowledgedBy = staff;
            this.acknowledgedAt = when;
        }
        this.status = SosStatus.RESOLVED;
        this.resolvedBy = staff;
        this.resolvedAt = when;
        this.resolutionNote = note;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public SosCategory getCategory() {
        return category;
    }

    public String getMessage() {
        return message;
    }

    public SosStatus getStatus() {
        return status;
    }

    public User getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public User getResolvedBy() {
        return resolvedBy;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
