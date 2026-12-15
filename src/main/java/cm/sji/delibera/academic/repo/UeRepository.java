package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Ue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UeRepository extends JpaRepository<Ue, UUID> {

    List<Ue> findByEstablishmentCodeOrderByCodeAsc(String establishmentCode);

    List<Ue> findByEstablishmentCodeAndProgrammeCodeOrderByCodeAsc(String establishmentCode, String programmeCode);

    Optional<Ue> findByEstablishmentCodeAndCode(String establishmentCode, String code);

    boolean existsByEstablishmentCodeAndCode(String establishmentCode, String code);
}
