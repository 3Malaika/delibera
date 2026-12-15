package cm.sji.delibera.audit.repo;

import cm.sji.delibera.audit.domain.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent> {

    Optional<AuditEvent> findTopByOrderByCreatedAtDescIdDesc();
}
