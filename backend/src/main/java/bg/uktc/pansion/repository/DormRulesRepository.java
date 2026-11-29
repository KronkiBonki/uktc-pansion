package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.DormRules;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DormRulesRepository extends JpaRepository<DormRules, Long> {

    /** Newest version first; the first element is the current rules. */
    @Query("""
            select r from DormRules r
            left join fetch r.updatedBy
            order by r.id desc
            """)
    List<DormRules> findAllNewestFirst();
}
