package talenttrack.features.auth.repository;

import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import talenttrack.features.auth.model.AppRole;

@Repository
public interface AppRoleRepository extends JpaRepository<AppRole, Long> {
    Optional<AppRole> findByName(String name);
    
    @Query("SELECT r FROM AppRole r WHERE r.active = true ORDER BY r.name")
    Set<AppRole> findAllActive();
}
