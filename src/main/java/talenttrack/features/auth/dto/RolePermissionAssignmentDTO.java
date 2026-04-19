package talenttrack.features.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RolePermissionAssignmentDTO {
    private Long roleId;
    private Set<Long> permissionIds;
    private String action; // "ASSIGN" or "REVOKE"
}
