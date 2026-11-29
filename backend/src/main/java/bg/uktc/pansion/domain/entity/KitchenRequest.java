package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.KitchenDevice;
import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** A student's request to use one or more devices in the shared kitchen / laundry room. */
@Entity
@Table(name = "kitchen_requests")
public class KitchenRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id asc")
    private List<KitchenRequestDevice> devices = new ArrayList<>();

    @Column(name = "note", length = 200)
    private String note;

    @Column(name = "status", nullable = false)
    private KitchenRequestStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected KitchenRequest() {
        // for JPA
    }

    public KitchenRequest(User student, Collection<KitchenDevice> devices, String note) {
        this.student = student;
        this.note = note;
        this.status = KitchenRequestStatus.PENDING;
        devices.stream().sorted().forEach(device -> this.devices.add(new KitchenRequestDevice(this, device)));
    }

    public void review(boolean approve, User staff, Instant when) {
        this.status = approve ? KitchenRequestStatus.APPROVED : KitchenRequestStatus.REJECTED;
        this.reviewedBy = staff;
        this.reviewedAt = when;
    }

    /** Frees one device; when every device is freed the whole request is finished. */
    public void releaseDevice(KitchenDevice device, Instant when) {
        devices.stream().filter(item -> item.getDevice() == device).forEach(item -> item.release(when));
        if (devices.stream().allMatch(item -> item.getReleasedAt() != null)) {
            finish(when);
        }
    }

    /** Frees every device ("Приключих всичко"). */
    public void finish(Instant when) {
        devices.forEach(item -> item.release(when));
        this.status = KitchenRequestStatus.FINISHED;
        this.finishedAt = when;
    }

    public void cancel(Instant when) {
        this.status = KitchenRequestStatus.CANCELLED;
        this.finishedAt = when;
    }

    public boolean hasDevice(KitchenDevice device) {
        return devices.stream().anyMatch(item -> item.getDevice() == device);
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public List<KitchenRequestDevice> getDevices() {
        return devices;
    }

    public String getNote() {
        return note;
    }

    public KitchenRequestStatus getStatus() {
        return status;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
