package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, UUID> {

    Optional<AcademicYear> findByLabel(String label);

    List<AcademicYear> findAllByOrderByStartsOnDesc();
}
