package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.DeliberationSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeliberationSessionRepository extends JpaRepository<DeliberationSession, UUID> {

    List<DeliberationSession> findAllByOrderByCreatedAtDesc();

    List<DeliberationSession> findByEstablishmentCodeOrderByCreatedAtDesc(String establishmentCode);
}
