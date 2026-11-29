package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface VisitRepository extends JpaRepository<Visit, Long> {

    /** Visits for staff from {@code from} on (plus any guest still inside), in {@code dormitory} or all. */
    @Query("""
            select v from Visit v
            join fetch v.student s
            left join fetch v.reviewedBy
            where (v.visitDate >= :from or v.status = bg.uktc.pansion.domain.enums.VisitStatus.INSIDE)
              and (:dormitory is null or s.dormitory = :dormitory)
            order by v.visitDate asc, v.visitTime asc, v.createdAt asc
            """)
    List<Visit> findForStaff(@Param("from") LocalDate from, @Param("dormitory") Dormitory dormitory);

    @Query("""
            select v from Visit v
            join fetch v.student
            left join fetch v.reviewedBy
            where v.student.id = :studentId and (v.visitDate >= :from or v.status = bg.uktc.pansion.domain.enums.VisitStatus.INSIDE)
            order by v.visitDate desc, v.createdAt desc
            """)
    List<Visit> findForStudent(@Param("studentId") Long studentId, @Param("from") LocalDate from);

    @Query("""
            select v from Visit v
            join fetch v.student
            left join fetch v.reviewedBy
            where v.id = :id
            """)
    Optional<Visit> findByIdWithPeople(@Param("id") Long id);
}
