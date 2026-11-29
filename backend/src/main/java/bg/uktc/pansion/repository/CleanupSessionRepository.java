package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.CleanupSession;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CleanupSessionRepository extends JpaRepository<CleanupSession, Long> {

    @Query("""
            select c from CleanupSession c
            join fetch c.student s
            left join fetch c.markedBy
            where (:dormitory is null or s.dormitory = :dormitory)
            order by c.sessionDate desc
            """)
    List<CleanupSession> findForDormitory(@Param("dormitory") Dormitory dormitory);

    @Query("""
            select c from CleanupSession c
            join fetch c.student
            left join fetch c.markedBy
            where c.student.id = :studentId
            order by c.sessionDate desc
            """)
    List<CleanupSession> findForStudent(@Param("studentId") Long studentId);

    @Query("""
            select c from CleanupSession c
            join fetch c.student
            left join fetch c.markedBy
            where c.id = :id
            """)
    Optional<CleanupSession> findByIdWithPeople(@Param("id") Long id);

    Optional<CleanupSession> findByStudentIdAndSessionDate(Long studentId, LocalDate sessionDate);
}
