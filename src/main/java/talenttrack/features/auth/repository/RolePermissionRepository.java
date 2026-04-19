package talenttrack.features.auth.repository;

import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import talenttrack.features.auth.model.AppRole;
import talenttrack.features.auth.model.Permission;
import talenttrack.features.auth.model.RolePermission;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {
    Set<RolePermission> findByRole(AppRole role);
    
    @Query("SELECT rp.permission FROM RolePermission rp WHERE rp.role.id = ?1")
    Set<Permission> findPermissionsByRoleId(Long roleId);
    
    @Query("SELECT rp.permission FROM RolePermission rp WHERE rp.role.name = ?1")
    Set<Permission> findPermissionsByRoleName(String roleName);
    
    boolean existsByRoleAndPermission(AppRole role, Permission permission);
}
