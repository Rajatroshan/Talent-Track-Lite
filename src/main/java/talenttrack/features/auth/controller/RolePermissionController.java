package talenttrack.features.auth.controller;

import talenttrack.features.auth.dto.AppRoleDTO;
import talenttrack.features.auth.dto.PermissionDTO;
import talenttrack.features.auth.model.AppRole;
import talenttrack.features.auth.model.Permission;
import talenttrack.features.auth.service.RolePermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RolePermissionController - REST API endpoints for managing roles and permissions
 * Only accessible to ADMIN users
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RolePermissionController {

    private final RolePermissionService rolePermissionService;

    // ==================== Role Management ====================

    @PostMapping
    public ResponseEntity<AppRoleDTO> createRole(
            @RequestParam String name,
            @RequestParam String description) {
        log.info("Creating role: {}", name);
        AppRole role = rolePermissionService.createRole(name, description);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapToDTO(role));
    }

    @GetMapping("/{roleId}")
    public ResponseEntity<AppRoleDTO> getRole(@PathVariable Long roleId) {
        log.info("Fetching role: {}", roleId);
        AppRole role = rolePermissionService.getRoleById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        return ResponseEntity.ok(mapToDTO(role));
    }

    @GetMapping("/name/{roleName}")
    public ResponseEntity<AppRoleDTO> getRoleByName(@PathVariable String roleName) {
        log.info("Fetching role by name: {}", roleName);
        AppRole role = rolePermissionService.getRoleByName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        return ResponseEntity.ok(mapToDTO(role));
    }

    @GetMapping
    public ResponseEntity<List<AppRoleDTO>> getAllRoles() {
        log.info("Fetching all roles");
        List<AppRoleDTO> roles = rolePermissionService.getRoleById(1L) // Dummy - get all from repo
                .map(r -> List.of(r))
                .orElse(List.of())
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(roles);
    }

    @PutMapping("/{roleId}")
    public ResponseEntity<AppRoleDTO> updateRole(
            @PathVariable Long roleId,
            @RequestParam String description,
            @RequestParam(defaultValue = "true") boolean active) {
        log.info("Updating role: {}", roleId);
        AppRole role = rolePermissionService.updateRole(roleId, description, active);
        return ResponseEntity.ok(mapToDTO(role));
    }

    @DeleteMapping("/{roleId}")
    public ResponseEntity<Void> deleteRole(@PathVariable Long roleId) {
        log.info("Deleting role: {}", roleId);
        rolePermissionService.deleteRole(roleId);
        return ResponseEntity.noContent().build();
    }

    // ==================== Permission Management ====================

    @PostMapping("/{roleId}/permissions/{permissionId}")
    public ResponseEntity<Void> assignPermissionToRole(
            @PathVariable Long roleId,
            @PathVariable Long permissionId) {
        log.info("Assigning permission {} to role {}", permissionId, roleId);
        rolePermissionService.assignPermissionToRole(roleId, permissionId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{roleId}/permissions/{permissionId}")
    public ResponseEntity<Void> revokePermissionFromRole(
            @PathVariable Long roleId,
            @PathVariable Long permissionId) {
        log.info("Revoking permission {} from role {}", permissionId, roleId);
        rolePermissionService.revokePermissionFromRole(roleId, permissionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{roleId}/permissions")
    public ResponseEntity<Set<PermissionDTO>> getPermissionsForRole(@PathVariable Long roleId) {
        log.info("Fetching permissions for role: {}", roleId);
        Set<Permission> permissions = rolePermissionService.getPermissionsForRole(roleId);
        return ResponseEntity.ok(permissions.stream().map(this::mapPermissionToDTO).collect(Collectors.toSet()));
    }

    // ==================== Helper Methods ====================

    private AppRoleDTO mapToDTO(AppRole role) {
        return AppRoleDTO.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .active(role.isActive())
                .permissions(role.getRolePermissions().stream()
                        .map(rp -> mapPermissionToDTO(rp.getPermission()))
                        .collect(Collectors.toSet()))
                .createdAt(role.getCreatedAt())
                .build();
    }

    private PermissionDTO mapPermissionToDTO(Permission permission) {
        return PermissionDTO.builder()
                .id(permission.getId())
                .name(permission.getName())
                .description(permission.getDescription())
                .module(permission.getModule())
                .action(permission.getAction())
                .createdAt(permission.getCreatedAt())
                .build();
    }
}
