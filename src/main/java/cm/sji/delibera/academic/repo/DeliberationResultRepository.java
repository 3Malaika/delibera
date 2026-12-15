package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.DeliberationResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeliberationResultRepository extends JpaRepository<DeliberationResult, UUID> {

    List<DeliberationResult> findBySessionId(UUID sessionId);

    long countBySessionId(UUID sessionId);
}
