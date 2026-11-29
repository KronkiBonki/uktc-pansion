package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.SickDay;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SickDayRepository extends JpaRepository<SickDay, Long> {

    @Query("""
            select d from SickDay d
            join fetch d.student s
            where d.sickDate = :day and (:dormitory is null or s.dormitory = :dormitory)
            order by s.room asc, s.fullName asc
            """)
    List<SickDay> findForDay(@Param("day") LocalDate day, @Param("dormitory") Dormitory dormitory);

    Optional<SickDay> findByStudentIdAndSickDate(Long studentId, LocalDate sickDate);
}
