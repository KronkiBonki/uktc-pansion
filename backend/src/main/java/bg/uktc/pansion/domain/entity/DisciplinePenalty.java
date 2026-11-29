package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.PenaltyReason;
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

/** A number of оборки given to a student for one reason. Only an admin can cancel it. */
@Entity
@Table(name = "discipline_penalties")
public class DisciplinePenalty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "amount", nullable = false)
    private int amount;

    @Column(name = "reason", nullable = false)
    private PenaltyReason reason;

    @Column(name = "note", length = 300)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "given_by")
    private User givenBy;

    /** For an automatic +1 after a missed morning: the session that caused it. */
    @Column(name = "session_id")
    private Long sessionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by")
    private User cancelledBy;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancel_note", length = 300)
    private String cancelNote;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected DisciplinePenalty() {
        // for JPA
    }

    public DisciplinePenalty(User student, int amount, PenaltyReason reason, String note, User givenBy, Long sessionId) {
        this.student = student;
        this.amount = amount;
        this.reason = reason;
        this.note = note;
        this.givenBy = givenBy;
        this.sessionId = sessionId;
    }

    public void cancel(User admin, String note, Instant when) {
        this.cancelledBy = admin;
        this.cancelNote = note;
        this.cancelledAt = when;
    }

    public boolean isActive() {
        return cancelledAt == null;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public int getAmount() {
        return amount;
    }

    public PenaltyReason getReason() {
        return reason;
    }

    public String getNote() {
        return note;
    }

    public User getGivenBy() {
        return givenBy;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public User getCancelledBy() {
        return cancelledBy;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public String getCancelNote() {
        return cancelNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
