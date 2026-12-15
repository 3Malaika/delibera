package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Semester;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SemesterRepository extends JpaRepository<Semester, UUID> {

    List<Semester> findAllByOrderByOrderIndexAsc();
}
