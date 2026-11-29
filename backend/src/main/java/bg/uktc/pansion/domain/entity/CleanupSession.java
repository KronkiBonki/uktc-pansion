package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.CleanupStatus;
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

/** One morning of оборка for one student: done, or missed. */
@Entity
@Table(name = "cleanup_sessions")
public class CleanupSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "status", nullable = false)
    private CleanupStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marked_by")
    private User markedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected CleanupSession() {
        // for JPA
    }

    public CleanupSession(User student, LocalDate sessionDate, CleanupStatus status, User markedBy) {
        this.student = student;
        this.sessionDate = sessionDate;
        this.status = status;
        this.markedBy = markedBy;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public LocalDate getSessionDate() {
        return sessionDate;
    }

    public CleanupStatus getStatus() {
        return status;
    }

    public User getMarkedBy() {
        return markedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
