package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.VisitStatus;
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
import java.time.LocalDate;

/** A guest a student wants to bring to the dorm. */
@Entity
@Table(name = "visits")
public class Visit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "guest_name", nullable = false, length = 100)
    private String guestName;

    @Column(name = "relation", length = 60)
    private String relation;

    @Column(name = "visit_date", nullable = false)
    private LocalDate visitDate;

    @Column(name = "visit_time", length = 5)
    private String visitTime;

    @Column(name = "note", length = 200)
    private String note;

    @Column(name = "status", nullable = false)
    private VisitStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "arrived_at")
    private Instant arrivedAt;

    @Column(name = "left_at")
    private Instant leftAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected Visit() {
        // for JPA
    }

    public Visit(User student, String guestName, String relation, LocalDate visitDate, String visitTime, String note) {
        this.student = student;
        this.guestName = guestName;
        this.relation = relation;
        this.visitDate = visitDate;
        this.visitTime = visitTime;
        this.note = note;
        this.status = VisitStatus.PENDING;
    }

    /** Moves the visit on; the caller has checked {@link VisitStatus#canMoveTo}. */
    public void moveTo(VisitStatus next, User staff, Instant when) {
        switch (next) {
            case APPROVED, REJECTED -> {
                this.reviewedBy = staff;
                this.reviewedAt = when;
            }
            case INSIDE -> this.arrivedAt = when;
            case LEFT -> this.leftAt = when;
            default -> {
            }
        }
        this.status = next;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public String getGuestName() {
        return guestName;
    }

    public String getRelation() {
        return relation;
    }

    public LocalDate getVisitDate() {
        return visitDate;
    }

    public String getVisitTime() {
        return visitTime;
    }

    public String getNote() {
        return note;
    }

    public VisitStatus getStatus() {
        return status;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getArrivedAt() {
        return arrivedAt;
    }

    public Instant getLeftAt() {
        return leftAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
