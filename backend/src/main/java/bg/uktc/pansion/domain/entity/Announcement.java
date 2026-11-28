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
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;

/** A notice on the announcements board, for everyone ({@code dormitory = null}) or for one dorm. */
@Entity
@Table(name = "announcements")
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    /** Target dorm; null means everyone. */
    @Column(name = "dormitory")
    private Dormitory dormitory;

    @Column(name = "important", nullable = false)
    private boolean important;

    /** Last day the announcement is shown; null means until it is deleted. */
    @Column(name = "visible_until")
    private LocalDate visibleUntil;

    @Column(name = "emailed", nullable = false)
    private boolean emailed;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Announcement() {
        // for JPA
    }

    public Announcement(String title, String body, Dormitory dormitory, boolean important,
                        LocalDate visibleUntil, boolean emailed, User author) {
        this.title = title;
        this.body = body;
        this.dormitory = dormitory;
        this.important = important;
        this.visibleUntil = visibleUntil;
        this.emailed = emailed;
        this.author = author;
    }

    public void update(String title, String body, Dormitory dormitory, boolean important,
                       LocalDate visibleUntil, Instant when) {
        this.title = title;
        this.body = body;
        this.dormitory = dormitory;
        this.important = important;
        this.visibleUntil = visibleUntil;
        this.updatedAt = when;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public Dormitory getDormitory() {
        return dormitory;
    }

    public boolean isImportant() {
        return important;
    }

    public LocalDate getVisibleUntil() {
        return visibleUntil;
    }

    public boolean isEmailed() {
        return emailed;
    }

    public User getAuthor() {
        return author;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
