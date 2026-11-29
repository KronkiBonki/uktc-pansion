package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.enums.Dormitory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RoomInspectionRepository extends JpaRepository<RoomInspection, Long> {

    /** Inspections from {@code from} on, in {@code dormitory} ({@code null} = both). Newest first. */
    @Query("""
            select i from RoomInspection i
            left join fetch i.inspector
            where i.inspectionDate >= :from
              and (:dormitory is null or i.dormitory = :dormitory)
            order by i.inspectionDate desc
            """)
    List<RoomInspection> findSince(@Param("from") LocalDate from, @Param("dormitory") Dormitory dormitory);

    @Query("""
            select i from RoomInspection i
            left join fetch i.inspector
            where i.dormitory = :dormitory and i.unit = :unit and i.inspectionDate >= :from
            order by i.inspectionDate desc
            """)
    List<RoomInspection> findForUnitSince(@Param("dormitory") Dormitory dormitory,
                                          @Param("unit") String unit,
                                          @Param("from") LocalDate from);

    @Query("""
            select i from RoomInspection i
            left join fetch i.inspector
            where i.dormitory = :dormitory and i.unit = :unit and i.inspectionDate = :date
            """)
    Optional<RoomInspection> findOne(@Param("dormitory") Dormitory dormitory,
                                     @Param("unit") String unit,
                                     @Param("date") LocalDate date);
}
