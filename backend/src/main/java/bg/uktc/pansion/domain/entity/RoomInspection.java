package bg.uktc.pansion.domain.entity;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.domain.enums.InspectionRating;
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
import java.util.Map;

/**
 * Today's inspection of one apartment (e.g. 217 = 217М + 217Г + corridor + toilet + bathroom).
 * Saving again the same day (a recheck) overwrites the ratings and counts another attempt.
 */
@Entity
@Table(name = "room_inspections")
public class RoomInspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dormitory", nullable = false)
    private Dormitory dormitory;

    @Column(name = "unit", nullable = false, length = 10)
    private String unit;

    @Column(name = "inspection_date", nullable = false)
    private LocalDate inspectionDate;

    @Column(name = "small_rating", nullable = false)
    private InspectionRating smallRating;

    @Column(name = "small_note", length = 200)
    private String smallNote;

    @Column(name = "big_rating", nullable = false)
    private InspectionRating bigRating;

    @Column(name = "big_note", length = 200)
    private String bigNote;

    @Column(name = "corridor_rating", nullable = false)
    private InspectionRating corridorRating;

    @Column(name = "corridor_note", length = 200)
    private String corridorNote;

    @Column(name = "toilet_rating", nullable = false)
    private InspectionRating toiletRating;

    @Column(name = "toilet_note", length = 200)
    private String toiletNote;

    @Column(name = "bathroom_rating", nullable = false)
    private InspectionRating bathroomRating;

    @Column(name = "bathroom_note", length = 200)
    private String bathroomNote;

    @Column(name = "passed", nullable = false)
    private boolean passed;

    @Column(name = "recheck", nullable = false)
    private boolean recheck;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inspector_id")
    private User inspector;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected RoomInspection() {
        // for JPA
    }

    public RoomInspection(Dormitory dormitory, String unit, LocalDate inspectionDate) {
        this.dormitory = dormitory;
        this.unit = unit;
        this.inspectionDate = inspectionDate;
        this.attempts = 0;
    }

    /** Records (or re-records, on a recheck) the ratings for every part. */
    public void record(Map<InspectionPart, InspectionRating> ratings, Map<InspectionPart, String> notes,
                       boolean passed, boolean recheck, User inspector, Instant when) {
        this.smallRating = ratings.get(InspectionPart.SMALL);
        this.smallNote = notes.get(InspectionPart.SMALL);
        this.bigRating = ratings.get(InspectionPart.BIG);
        this.bigNote = notes.get(InspectionPart.BIG);
        this.corridorRating = ratings.get(InspectionPart.CORRIDOR);
        this.corridorNote = notes.get(InspectionPart.CORRIDOR);
        this.toiletRating = ratings.get(InspectionPart.TOILET);
        this.toiletNote = notes.get(InspectionPart.TOILET);
        this.bathroomRating = ratings.get(InspectionPart.BATHROOM);
        this.bathroomNote = notes.get(InspectionPart.BATHROOM);
        this.passed = passed;
        this.recheck = recheck && !passed;
        this.inspector = inspector;
        this.attempts++;
        this.updatedAt = when;
    }

    public InspectionRating rating(InspectionPart part) {
        return switch (part) {
            case SMALL -> smallRating;
            case BIG -> bigRating;
            case CORRIDOR -> corridorRating;
            case TOILET -> toiletRating;
            case BATHROOM -> bathroomRating;
        };
    }

    public String note(InspectionPart part) {
        return switch (part) {
            case SMALL -> smallNote;
            case BIG -> bigNote;
            case CORRIDOR -> corridorNote;
            case TOILET -> toiletNote;
            case BATHROOM -> bathroomNote;
        };
    }

    public Long getId() {
        return id;
    }

    public Dormitory getDormitory() {
        return dormitory;
    }

    public String getUnit() {
        return unit;
    }

    public LocalDate getInspectionDate() {
        return inspectionDate;
    }

    public boolean isPassed() {
        return passed;
    }

    public boolean isRecheck() {
        return recheck;
    }

    public int getAttempts() {
        return attempts;
    }

    public User getInspector() {
        return inspector;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
