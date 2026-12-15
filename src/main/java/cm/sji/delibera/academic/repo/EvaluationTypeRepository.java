package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.EvaluationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EvaluationTypeRepository extends JpaRepository<EvaluationType, UUID> {

    Optional<EvaluationType> findByCode(String code);

    List<EvaluationType> findAllByOrderByCodeAsc();
}
