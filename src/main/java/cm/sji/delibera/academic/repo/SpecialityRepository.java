package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Speciality;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpecialityRepository extends JpaRepository<Speciality, UUID> {

    List<Speciality> findByProgrammeCycleEstablishmentCodeOrderByCodeAsc(String establishmentCode);
}
