package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {

    long countByEstablishmentCode(String establishmentCode);

    List<Student> findByEstablishmentCodeAndActiveTrueOrderByLastNameAsc(String establishmentCode);

    Optional<Student> findByEstablishmentCodeAndMatricule(String establishmentCode, String matricule);
}
