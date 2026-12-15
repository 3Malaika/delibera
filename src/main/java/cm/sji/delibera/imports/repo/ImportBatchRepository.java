package cm.sji.delibera.imports.repo;

import cm.sji.delibera.imports.domain.ImportBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ImportBatchRepository extends JpaRepository<ImportBatch, UUID> {

    Optional<ImportBatch> findFirstBySha256OrderByCreatedAtDesc(String sha256);

    List<ImportBatch> findAllByOrderByCreatedAtDesc();

    List<ImportBatch> findByEstablishmentCodeOrderByCreatedAtDesc(String establishmentCode);
}
