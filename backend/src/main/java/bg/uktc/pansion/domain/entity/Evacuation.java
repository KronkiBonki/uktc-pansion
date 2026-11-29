package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.Dormitory;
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

/** An evacuation of one dorm (a drill or real). It is active until someone ends it. */
@Entity
@Table(name = "evacuations")
public class Evacuation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dormitory", nullable = false)
    private Dormitory dormitory;

    @Column(name = "drill", nullable = false)
    private boolean drill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "started_by")
    private User startedBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ended_by")
    private User endedBy;

    @Column(name = "ended_at")
    private Instant endedAt;

    protected Evacuation() {
        // for JPA
    }

    public Evacuation(Dormitory dormitory, boolean drill, User startedBy, Instant startedAt) {
        this.dormitory = dormitory;
        this.drill = drill;
        this.startedBy = startedBy;
        this.startedAt = startedAt;
    }

    public void end(User staff, Instant when) {
        this.endedBy = staff;
        this.endedAt = when;
    }

    public boolean isActive() {
        return endedAt == null;
    }

    public Long getId() {
        return id;
    }

    public Dormitory getDormitory() {
        return dormitory;
    }

    public boolean isDrill() {
        return drill;
    }

    public User getStartedBy() {
        return startedBy;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public User getEndedBy() {
        return endedBy;
    }

    public Instant getEndedAt() {
        return endedAt;
    }
}
