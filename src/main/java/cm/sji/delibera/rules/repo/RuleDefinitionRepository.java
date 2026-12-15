package cm.sji.delibera.rules.repo;

import cm.sji.delibera.rules.domain.RuleDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RuleDefinitionRepository extends JpaRepository<RuleDefinition, UUID> {

    Optional<RuleDefinition> findByKey(String key);

    List<RuleDefinition> findAllByOrderByCreatedAtDesc();

    List<RuleDefinition> findByEstablishmentCodeOrderByCreatedAtDesc(String establishmentCode);
}
