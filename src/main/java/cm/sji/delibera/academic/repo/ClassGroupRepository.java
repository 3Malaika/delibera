package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.ClassGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClassGroupRepository extends JpaRepository<ClassGroup, UUID> {

    List<ClassGroup> findByLevelProgrammeCycleEstablishmentCodeOrderByCodeAsc(String establishmentCode);
}
