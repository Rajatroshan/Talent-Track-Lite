package talenttrack.features.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppRoleDTO {
    private Long id;
    private String name;
    private String description;
    private boolean active;
    private Set<PermissionDTO> permissions;
    private LocalDateTime createdAt;
}
