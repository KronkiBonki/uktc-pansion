package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.NoiseReport;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NoiseReportRepository extends JpaRepository<NoiseReport, Long> {

    @Query("""
            select n from NoiseReport n
            left join fetch n.handledBy
            left join fetch n.reporter
            where n.createdAt >= :since and (:dormitory is null or n.dormitory = :dormitory)
            order by n.createdAt desc
            """)
    List<NoiseReport> findSince(@Param("since") Instant since, @Param("dormitory") Dormitory dormitory);

    @Query("""
            select n from NoiseReport n
            left join fetch n.handledBy
            left join fetch n.reporter
            where n.reporter.id = :reporterId and n.createdAt >= :since
            order by n.createdAt desc
            """)
    List<NoiseReport> findByReporterSince(@Param("reporterId") Long reporterId, @Param("since") Instant since);

    @Query("""
            select n from NoiseReport n
            left join fetch n.handledBy
            left join fetch n.reporter
            where n.id = :id
            """)
    Optional<NoiseReport> findByIdWithPeople(@Param("id") Long id);
}
