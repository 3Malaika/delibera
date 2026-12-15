package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Establishment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EstablishmentRepository extends JpaRepository<Establishment, UUID> {

    Optional<Establishment> findByCode(String code);

    List<Establishment> findAllByOrderByCodeAsc();
}
