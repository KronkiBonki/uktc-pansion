package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    /** A student's own requests, newest first. */
    @Query("""
            select r from RepairRequest r
            join fetch r.student
            left join fetch r.handledBy
            where r.student.id = :studentId
            order by r.createdAt desc
            """)
    List<RepairRequest> findByStudent(@Param("studentId") Long studentId);

    /** Requests for staff: open ones first, urgent ones on top. {@code dormitory = null} means all dorms. */
    @Query("""
            select r from RepairRequest r
            join fetch r.student s
            left join fetch r.handledBy
            where (:dormitory is null or s.dormitory = :dormitory)
            order by case when r.status in (bg.uktc.pansion.domain.enums.RepairStatus.FIXED,
                                            bg.uktc.pansion.domain.enums.RepairStatus.REJECTED) then 1 else 0 end,
                     r.urgent desc,
                     r.createdAt desc
            """)
    List<RepairRequest> findForStaff(@Param("dormitory") Dormitory dormitory);

    @Query("""
            select r from RepairRequest r
            join fetch r.student
            left join fetch r.handledBy
            where r.id = :id
            """)
    Optional<RepairRequest> findByIdWithPeople(@Param("id") Long id);
}
