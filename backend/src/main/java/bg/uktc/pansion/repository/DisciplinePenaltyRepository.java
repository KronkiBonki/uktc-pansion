package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.DisciplinePenalty;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DisciplinePenaltyRepository extends JpaRepository<DisciplinePenalty, Long> {

    /** Every penalty (cancelled ones too) of students in {@code dormitory} ({@code null} = both). */
    @Query("""
            select p from DisciplinePenalty p
            join fetch p.student s
            left join fetch p.givenBy
            left join fetch p.cancelledBy
            where (:dormitory is null or s.dormitory = :dormitory)
            order by p.createdAt desc
            """)
    List<DisciplinePenalty> findForDormitory(@Param("dormitory") Dormitory dormitory);

    @Query("""
            select p from DisciplinePenalty p
            join fetch p.student
            left join fetch p.givenBy
            left join fetch p.cancelledBy
            where p.student.id = :studentId
            order by p.createdAt desc
            """)
    List<DisciplinePenalty> findForStudent(@Param("studentId") Long studentId);

    @Query("""
            select p from DisciplinePenalty p
            join fetch p.student
            left join fetch p.givenBy
            left join fetch p.cancelledBy
            where p.id = :id
            """)
    Optional<DisciplinePenalty> findByIdWithPeople(@Param("id") Long id);

    Optional<DisciplinePenalty> findFirstBySessionIdAndCancelledAtIsNull(Long sessionId);
}
