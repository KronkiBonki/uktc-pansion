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
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;

/** A student reported being sick on this day and stays in the dorm. */
@Entity
@Table(name = "sick_days")
public class SickDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "sick_date", nullable = false)
    private LocalDate sickDate;

    @Column(name = "note", length = 200)
    private String note;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected SickDay() {
        // for JPA
    }

    public SickDay(User student, LocalDate sickDate, String note) {
        this.student = student;
        this.sickDate = sickDate;
        this.note = note;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public LocalDate getSickDate() {
        return sickDate;
    }

    public String getNote() {
        return note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
