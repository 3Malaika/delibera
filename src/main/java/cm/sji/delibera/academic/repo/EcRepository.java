package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Ec;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EcRepository extends JpaRepository<Ec, UUID> {

    List<Ec> findByUeIdOrderByCodeAsc(UUID ueId);

    Optional<Ec> findByUeIdAndCode(UUID ueId, String code);
}
