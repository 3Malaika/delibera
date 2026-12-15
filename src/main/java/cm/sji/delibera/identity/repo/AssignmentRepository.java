package cm.sji.delibera.identity.repo;

import cm.sji.delibera.identity.domain.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

    List<Assignment> findByUserIdAndActiveTrue(UUID userId);

    List<Assignment> findByUserIdOrderByCreatedAtDesc(UUID userId);

    @Query("select a from Assignment a where a.active = true and (:code is null or a.establishment.code = :code) order by a.createdAt desc")
    List<Assignment> findActive(@Param("code") String establishmentCode);

    @Query("select a from Assignment a where a.establishment.code = :code order by a.createdAt desc")
    List<Assignment> findByEstablishmentCode(@Param("code") String code);

    @Query("select a from Assignment a where a.user.id = :userId and a.establishment.code = :code and a.active = true")
    List<Assignment> findActiveForUserAndEstablishment(@Param("userId") UUID userId, @Param("code") String code);
}
