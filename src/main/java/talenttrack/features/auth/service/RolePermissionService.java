package talenttrack.features.auth.service;

import talenttrack.features.auth.model.AppRole;
import talenttrack.features.auth.model.Permission;
import talenttrack.features.auth.model.RolePermission;
import talenttrack.features.auth.repository.AppRoleRepository;
import talenttrack.features.auth.repository.PermissionRepository;
import talenttrack.features.auth.repository.RolePermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;


 // RolePermissionService - Manages roles, permissions, and their relationships

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RolePermissionService {

    private final AppRoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    public AppRole createRole(String name, String description) {
        if (roleRepository.findByName(name).isPresent()) {
            throw new IllegalArgumentException("Role already exists: " + name);
        }
        
        AppRole role = AppRole.builder()
                .name(name)
                .description(description)
                .active(true)
                .build();
        
        log.info("Creating new role: {}", name);
        return roleRepository.save(role);
    }

    public Optional<AppRole> getRoleByName(String name) {
        return roleRepository.findByName(name);
    }

    public Optional<AppRole> getRoleById(Long id) {
        return roleRepository.findById(id);
    }

    public AppRole updateRole(Long roleId, String description, boolean active) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        role.setDescription(description);
        role.setActive(active);
        
        log.info("Updated role: {}", role.getName());
        return roleRepository.save(role);
    }

    public void deleteRole(Long roleId) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        role.getRolePermissions().clear();
        roleRepository.delete(role);
        
        log.info("Deleted role: {}", role.getName());
    }


     
    public Permission createPermission(String name, String description, String module, String action) {
        if (permissionRepository.findByName(name).isPresent()) {
            throw new IllegalArgumentException("Permission already exists: " + name);
        }
        
        Permission permission = Permission.builder()
                .name(name)
                .description(description)
                .module(module)
                .action(action)
                .build();
        
        log.info("Creating new permission: {}", name);
        return permissionRepository.save(permission);
    }

     
    public Optional<Permission> getPermissionByName(String name) {
        return permissionRepository.findByName(name);
    }

     

    public Optional<Permission> getPermissionById(Long id) {
        return permissionRepository.findById(id);
    }

    public Permission updatePermission(Long permissionId, String description) {
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        
        permission.setDescription(description);
        
        log.info("Updated permission: {}", permission.getName());
        return permissionRepository.save(permission);
    }

     
    public void deletePermission(Long permissionId) {
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        
     
        permission.getRolePermissions().forEach(rp -> {
            rp.getRole().getRolePermissions().remove(rp);
            rolePermissionRepository.delete(rp);
        });
        
        permissionRepository.delete(permission);
        log.info("Deleted permission: {}", permission.getName());
    }

     
    public void assignPermissionToRole(Long roleId, Long permissionId) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
       
        if (rolePermissionRepository.existsByRoleAndPermission(role, permission)) {
            log.warn("Permission {} already assigned to role {}", permission.getName(), role.getName());
            return;
        }
        
        RolePermission rolePermission = RolePermission.builder()
                .role(role)
                .permission(permission)
                .build();
        
        rolePermissionRepository.save(rolePermission);
        log.info("Assigned permission {} to role {}", permission.getName(), role.getName());
    }

  
     
    public void revokePermissionFromRole(Long roleId, Long permissionId) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        
        role.getRolePermissions().stream()
                .filter(rp -> rp.getPermission().getId().equals(permissionId))
                .findFirst()
                .ifPresentOrElse(
                        rp -> {
                            rolePermissionRepository.delete(rp);
                            role.getRolePermissions().remove(rp);
                            log.info("Revoked permission {} from role {}", permission.getName(), role.getName());
                        },
                        () -> log.warn("Permission {} not assigned to role {}", permission.getName(), role.getName())
                );
    }

    public Set<Permission> getPermissionsForRole(String roleName) {
        return rolePermissionRepository.findPermissionsByRoleName(roleName);
    }

     
    public Set<Permission> getPermissionsForRole(Long roleId) {
        return rolePermissionRepository.findPermissionsByRoleId(roleId);
    }

     
    public void assignMultiplePermissionsToRole(Long roleId, Set<Long> permissionIds) {
        permissionIds.forEach(permissionId -> assignPermissionToRole(roleId, permissionId));
    }
}
