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

/**
 * RolePermissionService - Manages roles, permissions, and their relationships
 * Provides methods to create, update, delete roles and permissions
 * Assigns/revokes permissions to/from roles
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RolePermissionService {

    private final AppRoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;

    // ==================== Role Management ====================

    /**
     * Create a new role
     */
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

    /**
     * Get role by name
     */
    public Optional<AppRole> getRoleByName(String name) {
        return roleRepository.findByName(name);
    }

    /**
     * Get role by id
     */
    public Optional<AppRole> getRoleById(Long id) {
        return roleRepository.findById(id);
    }

    /**
     * Update role
     */
    public AppRole updateRole(Long roleId, String description, boolean active) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        role.setDescription(description);
        role.setActive(active);
        
        log.info("Updated role: {}", role.getName());
        return roleRepository.save(role);
    }

    /**
     * Delete role
     */
    public void deleteRole(Long roleId) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        // Remove all role-permission mappings
        role.getRolePermissions().clear();
        roleRepository.delete(role);
        
        log.info("Deleted role: {}", role.getName());
    }

    // ==================== Permission Management ====================

    /**
     * Create a new permission
     */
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

    /**
     * Get permission by name
     */
    public Optional<Permission> getPermissionByName(String name) {
        return permissionRepository.findByName(name);
    }

    /**
     * Get permission by id
     */
    public Optional<Permission> getPermissionById(Long id) {
        return permissionRepository.findById(id);
    }

    /**
     * Update permission
     */
    public Permission updatePermission(Long permissionId, String description) {
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        
        permission.setDescription(description);
        
        log.info("Updated permission: {}", permission.getName());
        return permissionRepository.save(permission);
    }

    /**
     * Delete permission
     */
    public void deletePermission(Long permissionId) {
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        
        // Remove all role-permission mappings
        permission.getRolePermissions().forEach(rp -> {
            rp.getRole().getRolePermissions().remove(rp);
            rolePermissionRepository.delete(rp);
        });
        
        permissionRepository.delete(permission);
        log.info("Deleted permission: {}", permission.getName());
    }

    // ==================== Role-Permission Mapping ====================

    /**
     * Assign permission to role
     */
    public void assignPermissionToRole(Long roleId, Long permissionId) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        
        // Check if already assigned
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

    /**
     * Revoke permission from role
     */
    public void revokePermissionFromRole(Long roleId, Long permissionId) {
        AppRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        
        // Find and delete the mapping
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

    /**
     * Get all permissions for a role
     */
    public Set<Permission> getPermissionsForRole(String roleName) {
        return rolePermissionRepository.findPermissionsByRoleName(roleName);
    }

    /**
     * Get all permissions for a role by ID
     */
    public Set<Permission> getPermissionsForRole(Long roleId) {
        return rolePermissionRepository.findPermissionsByRoleId(roleId);
    }

    /**
     * Assign multiple permissions to role
     */
    public void assignMultiplePermissionsToRole(Long roleId, Set<Long> permissionIds) {
        permissionIds.forEach(permissionId -> assignPermissionToRole(roleId, permissionId));
    }
}
