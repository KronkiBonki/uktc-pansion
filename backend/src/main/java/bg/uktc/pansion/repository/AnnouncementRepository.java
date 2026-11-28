package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.Announcement;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    /**
     * Announcements a viewer should see today: not expired, and for everyone or for the viewer's dorm.
     * {@code dormitory = null} (admins, maintenance) sees every dorm. Important ones first, newest first.
     */
    @Query("""
            select a from Announcement a
            left join fetch a.author
            where (a.visibleUntil is null or a.visibleUntil >= :today)
              and (:dormitory is null or a.dormitory is null or a.dormitory = :dormitory)
            order by a.important desc, a.createdAt desc
            """)
    List<Announcement> findVisible(@Param("dormitory") Dormitory dormitory, @Param("today") LocalDate today);

    /** Everything, expired included, newest first (admin management view). */
    @Query("select a from Announcement a left join fetch a.author order by a.createdAt desc")
    List<Announcement> findAllWithAuthor();

    /** One author's announcements, expired included, newest first. */
    @Query("""
            select a from Announcement a
            left join fetch a.author
            where a.author.id = :authorId
            order by a.createdAt desc
            """)
    List<Announcement> findByAuthor(@Param("authorId") Long authorId);

    @Query("select a from Announcement a left join fetch a.author where a.id = :id")
    Optional<Announcement> findByIdWithAuthor(@Param("id") Long id);
}
