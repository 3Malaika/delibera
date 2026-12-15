package cm.sji.delibera.rules.repo;

import cm.sji.delibera.rules.domain.RuleStatus;
import cm.sji.delibera.rules.domain.RuleVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RuleVersionRepository extends JpaRepository<RuleVersion, UUID> {

    List<RuleVersion> findByRuleIdOrderByVersionNumberDesc(UUID ruleId);

    Optional<RuleVersion> findFirstByRuleIdOrderByVersionNumberDesc(UUID ruleId);

    List<RuleVersion> findByRuleIdAndStatus(UUID ruleId, RuleStatus status);

    List<RuleVersion> findByRuleIdAndStatusIn(UUID ruleId, List<RuleStatus> statuses);
}
