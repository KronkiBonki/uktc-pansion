package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.NoiseReportStatus;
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

/** "There is noise from room X." The reporter is stored only to limit spam and is never shown. */
@Entity
@Table(name = "noise_reports")
public class NoiseReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id")
    private User reporter;

    @Column(name = "dormitory", nullable = false)
    private Dormitory dormitory;

    @Column(name = "room", nullable = false, length = 10)
    private String room;

    @Column(name = "note", length = 200)
    private String note;

    @Column(name = "status", nullable = false)
    private NoiseReportStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handled_by")
    private User handledBy;

    @Column(name = "handled_at")
    private Instant handledAt;

    @Column(name = "handled_note", length = 200)
    private String handledNote;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected NoiseReport() {
        // for JPA
    }

    public NoiseReport(User reporter, Dormitory dormitory, String room, String note) {
        this.reporter = reporter;
        this.dormitory = dormitory;
        this.room = room;
        this.note = note;
        this.status = NoiseReportStatus.OPEN;
    }

    public void handle(User staff, String note, Instant when) {
        this.status = NoiseReportStatus.HANDLED;
        this.handledBy = staff;
        this.handledNote = note;
        this.handledAt = when;
    }

    public Long getId() {
        return id;
    }

    public User getReporter() {
        return reporter;
    }

    public Dormitory getDormitory() {
        return dormitory;
    }

    public String getRoom() {
        return room;
    }

    public String getNote() {
        return note;
    }

    public NoiseReportStatus getStatus() {
        return status;
    }

    public User getHandledBy() {
        return handledBy;
    }

    public Instant getHandledAt() {
        return handledAt;
    }

    public String getHandledNote() {
        return handledNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
