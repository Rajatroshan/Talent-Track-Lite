package talenttrack.features.auth.service;

import talenttrack.features.auth.model.AppRole;
import talenttrack.features.auth.model.Permission;
import talenttrack.features.auth.repository.AppRoleRepository;
import talenttrack.features.auth.repository.PermissionRepository;
import talenttrack.features.auth.repository.RolePermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * RolePermissionInitializer - Initializes the database with default roles and permissions
 * Runs on application startup to populate the app_roles, permissions, and role_permissions tables
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class RolePermissionInitializer implements CommandLineRunner {

    private final AppRoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RolePermissionService rolePermissionService;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (roleRepository.count() > 0) {
            log.info("Roles already initialized, skipping initialization");
            return;
        }

        log.info("Initializing roles and permissions...");

        // Create Permissions
        Permission[] permissions = createPermissions();

        // Create Roles
        AppRole admin = createRole("ADMIN", "System Administrator with full access");
        AppRole recruiter = createRole("RECRUITER", "Recruiter managing jobs and applications");
        AppRole interviewer = createRole("INTERVIEWER", "Interviewer conducting and providing feedback");

        // Assign Permissions to Roles
        assignPermissionsToRoles(permissions, admin, recruiter, interviewer);

        log.info("Roles and permissions initialized successfully");
    }

    private Permission[] createPermissions() {
        log.info("Creating permissions...");

        // User Management Permissions
        Permission userCreate = createPermission("USER_CREATE", "Create new users", "USER_MANAGEMENT", "CREATE");
        Permission userRead = createPermission("USER_READ", "View users", "USER_MANAGEMENT", "READ");
        Permission userUpdate = createPermission("USER_UPDATE", "Update users", "USER_MANAGEMENT", "UPDATE");
        Permission userDelete = createPermission("USER_DELETE", "Delete users", "USER_MANAGEMENT", "DELETE");

        // Job Management Permissions
        Permission jobCreate = createPermission("JOB_CREATE", "Create job postings", "JOB_MANAGEMENT", "CREATE");
        Permission jobRead = createPermission("JOB_READ", "View job postings", "JOB_MANAGEMENT", "READ");
        Permission jobUpdate = createPermission("JOB_UPDATE", "Update job postings", "JOB_MANAGEMENT", "UPDATE");
        Permission jobStatusUpdate = createPermission("JOB_STATUS_UPDATE", "Update job status", "JOB_MANAGEMENT", "UPDATE");

        // Candidate Management Permissions
        Permission candidateCreate = createPermission("CANDIDATE_CREATE", "Create candidates", "CANDIDATE_MANAGEMENT", "CREATE");
        Permission candidateRead = createPermission("CANDIDATE_READ", "View candidates", "CANDIDATE_MANAGEMENT", "READ");
        Permission candidateUpdate = createPermission("CANDIDATE_UPDATE", "Update candidates", "CANDIDATE_MANAGEMENT", "UPDATE");
        Permission candidateDelete = createPermission("CANDIDATE_DELETE", "Delete candidates", "CANDIDATE_MANAGEMENT", "DELETE");

        // Application Management Permissions
        Permission applicationCreate = createPermission("APPLICATION_CREATE", "Create applications", "APPLICATION_MANAGEMENT", "CREATE");
        Permission applicationRead = createPermission("APPLICATION_READ", "View applications", "APPLICATION_MANAGEMENT", "READ");
        Permission applicationStatusUpdate = createPermission("APPLICATION_STATUS_UPDATE", "Update application status", "APPLICATION_MANAGEMENT", "UPDATE");

        // Interview Management Permissions
        Permission interviewCreate = createPermission("INTERVIEW_CREATE", "Schedule interviews", "INTERVIEW_MANAGEMENT", "CREATE");
        Permission interviewRead = createPermission("INTERVIEW_READ", "View interviews", "INTERVIEW_MANAGEMENT", "READ");
        Permission interviewStatusUpdate = createPermission("INTERVIEW_STATUS_UPDATE", "Update interview status", "INTERVIEW_MANAGEMENT", "UPDATE");

        // Feedback Permissions
        Permission feedbackCreate = createPermission("FEEDBACK_CREATE", "Submit feedback", "FEEDBACK_MANAGEMENT", "CREATE");
        Permission feedbackRead = createPermission("FEEDBACK_READ", "View feedback", "FEEDBACK_MANAGEMENT", "READ");

        // Report Permissions
        Permission reportRead = createPermission("REPORT_READ", "View reports", "REPORTS", "READ");

        return new Permission[]{
                userCreate, userRead, userUpdate, userDelete,
                jobCreate, jobRead, jobUpdate, jobStatusUpdate,
                candidateCreate, candidateRead, candidateUpdate, candidateDelete,
                applicationCreate, applicationRead, applicationStatusUpdate,
                interviewCreate, interviewRead, interviewStatusUpdate,
                feedbackCreate, feedbackRead,
                reportRead
        };
    }

    private AppRole createRole(String name, String description) {
        AppRole role = AppRole.builder()
                .name(name)
                .description(description)
                .active(true)
                .build();
        return roleRepository.save(role);
    }

    private Permission createPermission(String name, String description, String module, String action) {
        if (permissionRepository.findByName(name).isPresent()) {
            return permissionRepository.findByName(name).get();
        }

        Permission permission = Permission.builder()
                .name(name)
                .description(description)
                .module(module)
                .action(action)
                .build();
        return permissionRepository.save(permission);
    }

    private void assignPermissionsToRoles(Permission[] permissions, AppRole admin, AppRole recruiter, AppRole interviewer) {
        log.info("Assigning permissions to roles...");

        // Index permissions for easy access
        int idx = 0;
        Permission[] userPerms = {permissions[idx++], permissions[idx++], permissions[idx++], permissions[idx++]};
        Permission[] jobPerms = {permissions[idx++], permissions[idx++], permissions[idx++], permissions[idx++]};
        Permission[] candidatePerms = {permissions[idx++], permissions[idx++], permissions[idx++], permissions[idx++]};
        Permission[] appPerms = {permissions[idx++], permissions[idx++], permissions[idx++]};
        Permission[] interviewPerms = {permissions[idx++], permissions[idx++], permissions[idx++]};
        Permission[] feedbackPerms = {permissions[idx++], permissions[idx++]};
        Permission reportPerm = permissions[idx];

        // ADMIN: Full access to all permissions
        assignAll(admin, permissions);

        // RECRUITER: Can manage jobs, candidates, applications, schedule interviews, view reports
        rolePermissionService.assignPermissionToRole(recruiter.getId(), jobPerms[0].getId()); // JOB_CREATE
        rolePermissionService.assignPermissionToRole(recruiter.getId(), jobPerms[1].getId()); // JOB_READ
        rolePermissionService.assignPermissionToRole(recruiter.getId(), jobPerms[3].getId()); // JOB_STATUS_UPDATE

        rolePermissionService.assignPermissionToRole(recruiter.getId(), candidatePerms[0].getId()); // CANDIDATE_CREATE
        rolePermissionService.assignPermissionToRole(recruiter.getId(), candidatePerms[1].getId()); // CANDIDATE_READ
        rolePermissionService.assignPermissionToRole(recruiter.getId(), candidatePerms[2].getId()); // CANDIDATE_UPDATE

        rolePermissionService.assignPermissionToRole(recruiter.getId(), appPerms[0].getId()); // APPLICATION_CREATE
        rolePermissionService.assignPermissionToRole(recruiter.getId(), appPerms[1].getId()); // APPLICATION_READ
        rolePermissionService.assignPermissionToRole(recruiter.getId(), appPerms[2].getId()); // APPLICATION_STATUS_UPDATE

        rolePermissionService.assignPermissionToRole(recruiter.getId(), interviewPerms[0].getId()); // INTERVIEW_CREATE
        rolePermissionService.assignPermissionToRole(recruiter.getId(), interviewPerms[1].getId()); // INTERVIEW_READ

        rolePermissionService.assignPermissionToRole(recruiter.getId(), reportPerm.getId()); // REPORT_READ

        // INTERVIEWER: Can view jobs, candidates, interviews, update interview status, and submit feedback
        rolePermissionService.assignPermissionToRole(interviewer.getId(), jobPerms[1].getId()); // JOB_READ
        rolePermissionService.assignPermissionToRole(interviewer.getId(), candidatePerms[1].getId()); // CANDIDATE_READ
        rolePermissionService.assignPermissionToRole(interviewer.getId(), interviewPerms[1].getId()); // INTERVIEW_READ
        rolePermissionService.assignPermissionToRole(interviewer.getId(), interviewPerms[2].getId()); // INTERVIEW_STATUS_UPDATE
        rolePermissionService.assignPermissionToRole(interviewer.getId(), feedbackPerms[0].getId()); // FEEDBACK_CREATE

        log.info("Successfully assigned permissions to all roles");
    }

    private void assignAll(AppRole role, Permission[] permissions) {
        for (Permission permission : permissions) {
            rolePermissionService.assignPermissionToRole(role.getId(), permission.getId());
        }
    }
}
