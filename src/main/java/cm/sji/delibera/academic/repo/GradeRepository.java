package cm.sji.delibera.academic.repo;

import cm.sji.delibera.academic.domain.Grade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GradeRepository extends JpaRepository<Grade, UUID> {
}
