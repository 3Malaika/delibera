package cm.sji.delibera.sync.repo;

import cm.sji.delibera.sync.domain.SyncCommand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SyncCommandRepository extends JpaRepository<SyncCommand, UUID> {

    Optional<SyncCommand> findByClientCommandId(String clientCommandId);

    List<SyncCommand> findAllByOrderByServerTimestampDesc();
}
