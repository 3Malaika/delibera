package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Level;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LevelRepository extends JpaRepository<Level, UUID> {

    List<Level> findByProgrammeCycleEstablishmentCodeOrderByOrderIndexAsc(String establishmentCode);
}
