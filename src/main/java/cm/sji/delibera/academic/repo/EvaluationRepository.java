package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EvaluationRepository extends JpaRepository<Evaluation, UUID> {

    List<Evaluation> findByUeIdOrderByCodeAsc(UUID ueId);
}
