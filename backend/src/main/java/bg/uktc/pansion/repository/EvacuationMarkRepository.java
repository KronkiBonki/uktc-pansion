package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.EvacuationMark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EvacuationMarkRepository extends JpaRepository<EvacuationMark, Long> {

    @Query("""
            select m from EvacuationMark m
            join fetch m.student
            left join fetch m.markedBy
            where m.evacuation.id in :evacuationIds
            order by m.student.room asc, m.student.fullName asc
            """)
    List<EvacuationMark> findForEvacuations(@Param("evacuationIds") Collection<Long> evacuationIds);

    @Query("""
            select m from EvacuationMark m
            join fetch m.student
            left join fetch m.markedBy
            where m.evacuation.id = :evacuationId and m.student.id = :studentId
            """)
    Optional<EvacuationMark> findOne(@Param("evacuationId") Long evacuationId, @Param("studentId") Long studentId);
}
