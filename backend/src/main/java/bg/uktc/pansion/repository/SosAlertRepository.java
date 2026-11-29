package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.SosStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SosAlertRepository extends JpaRepository<SosAlert, Long> {

    /**
     * Alerts for staff: in the given statuses, created after {@code since}, from students of
     * {@code dormitory} ({@code null} = every dorm). Newest first.
     */
    @Query("""
            select a from SosAlert a
            join fetch a.student s
            left join fetch a.acknowledgedBy
            left join fetch a.resolvedBy
            where a.status in :statuses and a.createdAt >= :since
              and (:dormitory is null or s.dormitory = :dormitory)
            order by a.createdAt desc
            """)
    List<SosAlert> findForStaff(@Param("statuses") Collection<SosStatus> statuses,
                                @Param("since") Instant since,
                                @Param("dormitory") Dormitory dormitory);

    @Query("""
            select a from SosAlert a
            join fetch a.student
            left join fetch a.acknowledgedBy
            left join fetch a.resolvedBy
            where a.student.id = :studentId and a.createdAt >= :since
            order by a.createdAt desc
            """)
    List<SosAlert> findByStudentSince(@Param("studentId") Long studentId, @Param("since") Instant since);

    @Query("""
            select a from SosAlert a
            join fetch a.student
            left join fetch a.acknowledgedBy
            left join fetch a.resolvedBy
            where a.id = :id
            """)
    Optional<SosAlert> findByIdWithPeople(@Param("id") Long id);
}
