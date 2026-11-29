package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.KitchenDevice;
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

/** One device inside a kitchen request; {@code releasedAt} is set when it is freed by hand. */
@Entity
@Table(name = "kitchen_request_devices")
public class KitchenRequestDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private KitchenRequest request;

    @Column(name = "device", nullable = false)
    private KitchenDevice device;

    @Column(name = "released_at")
    private Instant releasedAt;

    protected KitchenRequestDevice() {
        // for JPA
    }

    KitchenRequestDevice(KitchenRequest request, KitchenDevice device) {
        this.request = request;
        this.device = device;
    }

    void release(Instant when) {
        if (releasedAt == null) {
            releasedAt = when;
        }
    }

    public Long getId() {
        return id;
    }

    public KitchenDevice getDevice() {
        return device;
    }

    public Instant getReleasedAt() {
        return releasedAt;
    }
}
