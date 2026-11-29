package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.Evacuation;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EvacuationRepository extends JpaRepository<Evacuation, Long> {

    @Query("""
            select e from Evacuation e
            left join fetch e.startedBy
            where e.endedAt is null and (:dormitory is null or e.dormitory = :dormitory)
            order by e.startedAt desc
            """)
    List<Evacuation> findActive(@Param("dormitory") Dormitory dormitory);

    @Query("""
            select e from Evacuation e
            left join fetch e.startedBy
            left join fetch e.endedBy
            where e.endedAt is not null and (:dormitory is null or e.dormitory = :dormitory)
            order by e.startedAt desc
            """)
    List<Evacuation> findEnded(@Param("dormitory") Dormitory dormitory, Limit limit);

    @Query("""
            select e from Evacuation e
            left join fetch e.startedBy
            left join fetch e.endedBy
            where e.id = :id
            """)
    Optional<Evacuation> findByIdWithPeople(@Param("id") Long id);
}
