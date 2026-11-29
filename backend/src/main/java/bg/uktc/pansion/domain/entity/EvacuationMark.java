package bg.uktc.pansion.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** One student who was in the dorm when the evacuation started; {@code outAt} is set once they are out. */
@Entity
@Table(name = "evacuation_marks")
public class EvacuationMark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evacuation_id", nullable = false)
    private Evacuation evacuation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "out_at")
    private Instant outAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marked_by")
    private User markedBy;

    protected EvacuationMark() {
        // for JPA
    }

    public EvacuationMark(Evacuation evacuation, User student) {
        this.evacuation = evacuation;
        this.student = student;
    }

    public void markOut(User by, Instant when) {
        this.outAt = when;
        this.markedBy = by;
    }

    public void unmark() {
        this.outAt = null;
        this.markedBy = null;
    }

    public boolean isOut() {
        return outAt != null;
    }

    public Long getId() {
        return id;
    }

    public Evacuation getEvacuation() {
        return evacuation;
    }

    public User getStudent() {
        return student;
    }

    public Instant getOutAt() {
        return outAt;
    }

    public User getMarkedBy() {
        return markedBy;
    }
}
