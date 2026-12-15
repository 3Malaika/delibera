package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Programme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProgrammeRepository extends JpaRepository<Programme, UUID> {

    List<Programme> findByCycleEstablishmentCodeOrderByCodeAsc(String establishmentCode);

    Optional<Programme> findByCycleEstablishmentCodeAndCode(String establishmentCode, String code);
}
