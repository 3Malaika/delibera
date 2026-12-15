package cm.sji.delibera.imports.repo;

import cm.sji.delibera.imports.domain.ImportRow;
import cm.sji.delibera.imports.domain.ImportRowStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ImportRowRepository extends JpaRepository<ImportRow, UUID> {

    List<ImportRow> findByBatchIdOrderByLineNumberAsc(UUID batchId);

    long countByBatchIdAndStatus(UUID batchId, ImportRowStatus status);

    void deleteByBatchId(UUID batchId);
}
