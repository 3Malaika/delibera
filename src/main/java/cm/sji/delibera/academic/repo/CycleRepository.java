package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Cycle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CycleRepository extends JpaRepository<Cycle, UUID> {

    List<Cycle> findByEstablishmentCodeOrderByCodeAsc(String establishmentCode);

    Optional<Cycle> findByEstablishmentCodeAndCode(String establishmentCode, String code);
}
