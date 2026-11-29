package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.RulesAcknowledgement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RulesAcknowledgementRepository extends JpaRepository<RulesAcknowledgement, Long> {

    boolean existsByRulesIdAndUserId(Long rulesId, Long userId);

    @Query("select a.user.id from RulesAcknowledgement a where a.rules.id = :rulesId")
    List<Long> findUserIdsForRules(@Param("rulesId") Long rulesId);
}
