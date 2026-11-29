package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface KitchenRequestRepository extends JpaRepository<KitchenRequest, Long> {

    /** Requests in the given statuses created after {@code since}, oldest first, with people and devices loaded. */
    @Query("""
            select distinct r from KitchenRequest r
            join fetch r.student
            left join fetch r.reviewedBy
            left join fetch r.devices
            where r.status in :statuses and r.createdAt >= :since
            order by r.createdAt asc
            """)
    List<KitchenRequest> findByStatusSince(@Param("statuses") Collection<KitchenRequestStatus> statuses,
                                           @Param("since") Instant since);

    /** A student's requests created after {@code since}, newest first. */
    @Query("""
            select distinct r from KitchenRequest r
            join fetch r.student
            left join fetch r.reviewedBy
            left join fetch r.devices
            where r.student.id = :studentId and r.createdAt >= :since
            order by r.createdAt desc
            """)
    List<KitchenRequest> findByStudentSince(@Param("studentId") Long studentId, @Param("since") Instant since);

    @Query("""
            select r from KitchenRequest r
            join fetch r.student
            left join fetch r.reviewedBy
            left join fetch r.devices
            where r.id = :id
            """)
    Optional<KitchenRequest> findByIdWithPeople(@Param("id") Long id);
}
