# TalentTrack Feature-Wise Working and Impact Map

This is a feature-by-feature walkthrough designed for fast interview revision. For each feature you get:

- Purpose
- Main files
- Data flow
- Database tables touched
- Cross-feature impact
- What to modify when requirements change

## 1) Authentication and Authorization

Purpose:
- User registration/login
- JWT for REST, session login for MVC
- Role and permission bootstrap

Main files:
- `features/auth/controller/AuthController.java`
- `features/auth/controller/AuthWebController.java`
- `features/auth/service/AuthService.java`
- `features/auth/service/CustomUserDetailsService.java`
- `shared/config/SecurityConfig.java`
- `shared/config/JwtAuthenticationFilter.java`
- `shared/config/JwtService.java`
- `features/auth/service/RolePermissionInitializer.java`
- `shared/config/DataSeeder.java`

Tables:
- `users`, `app_roles`, `permissions`, `role_permissions`

Flow:
1. Register -> `UserService.register` -> user stored with encoded password
2. Login API -> `AuthService.login` -> authentication manager validates -> JWT issued
3. API requests -> JWT filter validates token -> security context set
4. MVC routes -> form login/session-based security chain

Cross-impact:
- Every feature depends on auth for access control.
- Role changes impact REST and MVC route behavior.

When changing requirements:
- Add role/permission seeds in `RolePermissionInitializer`
- Update route rules in `SecurityConfig`
- Ensure `CustomUserDetailsService` grants proper authorities

## 2) User Management

Purpose:
- Manage admin/recruiter/interviewer accounts

Main files:
- `features/user/controller/UserController.java` (REST)
- `features/user/controller/UserWebController.java` (MVC)
- `features/user/service/UserService.java`
- `features/user/repository/UserRepository.java`
- `features/user/repository/UserSpecification.java`
- `features/user/model/User.java`

Tables:
- `users` (FK -> `app_roles`)

Important business rules:
- Email uniqueness
- Last admin cannot be deactivated/deleted
- Delete operation is soft deactivate (`active=false`)

Cross-impact:
- Jobs posted by users, interviews assigned to users, feedback given by users
- Deactivating users affects downstream assignment scenarios

Change impact checklist:
1. Add field in `User` entity
2. Add DTO changes (`UserRequest`, `UserResponse`, `RegisterRequest` if needed)
3. Update service create/update logic
4. Update both REST and MVC controller form handling
5. Update users templates (`users*.html`)

## 3) Job Management

Purpose:
- Create and maintain job postings

Main files:
- `features/job/controller/JobController.java`
- `features/job/controller/JobWebController.java`
- `features/job/service/JobService.java`
- `features/job/repository/JobRepository.java`
- `features/job/repository/JobSpecification.java`
- `features/job/model/Job.java`

Tables:
- `jobs` (FK `posted_by` -> `users`)

Important business behavior:
- Job creator must exist
- Filtering via specification (title/status/department/location/recruiter)
- Job status can be patched

Cross-impact:
- Applications reference jobs
- Hiring flow can auto-close job from application status update

Change impact checklist:
1. Job entity + DTO changes
2. Service create/update/status methods
3. REST endpoint contracts and web forms
4. List page filters and query specs

## 4) Candidate Management

Purpose:
- Maintain candidate profiles

Main files:
- `features/candidate/controller/CandidateController.java`
- `features/candidate/controller/CandidateWebController.java`
- `features/candidate/service/CandidateService.java`
- `features/candidate/repository/CandidateRepository.java`
- `features/candidate/repository/CandidateSpecification.java`
- `features/candidate/model/Candidate.java`

Tables:
- `candidates`

Important business behavior:
- Unique candidate email
- Paginated + filtered listing (name/email/skill)

Cross-impact:
- Applications cannot exist without candidate
- Candidate details appear in application/interview/feedback response DTOs

Change impact checklist:
1. Update candidate entity/DTO
2. Update validation in `CandidateRequest`
3. Update service and both controllers
4. Update `candidates*.html` views

## 5) Application Management

Purpose:
- Link candidate to job and track recruitment pipeline stage

Main files:
- `features/application/controller/ApplicationController.java`
- `features/application/controller/ApplicationWebController.java`
- `features/application/service/ApplicationService.java`
- `features/application/repository/ApplicationRepository.java`
- `features/application/model/Application.java`

Tables:
- `applications` (FK `job_id`, `candidate_id`, unique pair)

Important business behavior:
- Allowed only for OPEN jobs
- Prevent duplicate apply for same job+candidate
- Status lifecycle managed centrally
- If status set to HIRED -> job auto CLOSED

Cross-impact:
- Interviews attach to applications
- Dashboard/reports heavily depend on application status counters

Change impact checklist:
1. If status lifecycle changes, start in `ApplicationStatus` enum and service logic
2. Update API/web status update handlers
3. Update dashboard/report computations that aggregate statuses
4. Adjust templates showing status chips/counters

## 6) Interview Management

Purpose:
- Schedule interview rounds and track interview state

Main files:
- `features/interview/controller/InterviewController.java`
- `features/interview/controller/InterviewWebController.java`
- `features/interview/service/InterviewService.java`
- `features/interview/repository/InterviewRepository.java`
- `features/interview/model/Interview.java`

Tables:
- `interviews` (FK `application_id`, `interviewer_id`)

Important business behavior:
- Scheduling interview updates application status to INTERVIEWING
- Supports date-range and interviewer-based retrieval

Cross-impact:
- Feedback is linked to interviews
- Dashboard "today interviews" uses interview date filtering

Change impact checklist:
1. Interview entity/DTO if scheduling details expand
2. Service scheduling and status logic
3. Dashboard logic if date/time behavior changes
4. Interview pages and forms

## 7) Feedback Management

Purpose:
- Collect interviewer feedback and verdict after interview

Main files:
- `features/feedback/controller/FeedbackController.java`
- `features/feedback/controller/FeedbackWebController.java`
- `features/feedback/service/FeedbackService.java`
- `features/feedback/repository/FeedbackRepository.java`
- `features/feedback/model/Feedback.java`

Tables:
- `feedbacks` (FK `interview_id`, `given_by`)

Important business behavior:
- Validates interview and giver user
- Verdict updates downstream state:
  - YES/STRONG_YES -> application OFFERED
  - NO/STRONG_NO -> application REJECTED
  - Interview marked COMPLETED in verdict paths
- Rating constrained 1..5

Cross-impact:
- Directly changes application progression and decision outcomes
- Reports/analytics can consume verdict distributions

Change impact checklist:
1. `FeedbackVerdict` enum + DTO validation
2. Service verdict transition logic
3. Feedback filters and template labels
4. Any business KPI calculations in dashboard/reports

## 8) Dashboard and Reports

Purpose:
- Operational visibility of pipeline

Main files:
- `features/dashboard/controller/DashboardWebController.java`
- Uses multiple services: job/candidate/application/interview/feedback
- Templates: `pages/dashboard.html`, `pages/reports.html`

Data dependencies:
- Totals from each feature
- Application status counts
- Today interview list
- Recent applications

Cross-impact:
- Any change in status enums, counting logic, or service contracts impacts dashboard/reports first

Change impact checklist:
1. Update count/query method in owning service
2. Update controller model attributes
3. Update corresponding charts/cards in template

## 9) Shared error handling and API error contract

Files:
- REST: `shared/exception/GlobalExceptionHandler.java`
- MVC: `shared/exception/MvcExceptionHandler.java`
- DTO: `shared/dto/ApiError.java`

Why this matters:
- Feature teams throw domain exceptions and rely on centralized conversion
- Keeps API clients and UI behavior predictable

## 10) Shared DTO and pagination contract

Files:
- `shared/dto/*Request.java`
- `shared/dto/*Response.java`
- `shared/dto/PagedResponse.java`

Why this matters:
- Every feature list page and list API relies on the same pagination shape
- Contract changes have broad impact on REST clients and templates

## 11) Database lifecycle and seed behavior

Files:
- DB config: `src/main/resources/application.yml`
- Seeds: `features/auth/service/RolePermissionInitializer.java`, `shared/config/DataSeeder.java`

Behavior:
- Roles/permissions initialized first (`@Order(1)`)
- Dummy data seeded next (`@Order(2)`)
- Seeding skipped when users already exist

Interview note:
- Great for demos/local onboarding; for production, migration-based seed strategies are generally safer.

## 12) Fast "if I change X, what breaks?" map

If you change role names:
- Security rules, role initializer, seeded users, authorization checks, dropdown logic

If you change any enum value:
- Controllers parsing query params, service transitions, template filters, dashboard counts

If you change entity relationship cardinality:
- Repositories, response DTO mappers, service logic, potentially template fields

If you change validation constraints:
- Request DTOs, API error expectations, form UX/flash message patterns

If you add a new feature module:
- Add model -> repository -> service -> REST controller -> Web controller -> templates -> security rules -> tests

## 13) Known implementation observations (good to discuss in interview)

1. Role-permission tables are database-driven, but route authorization is still mostly role-based in `SecurityConfig`.
2. `RolePermissionController.getAllRoles()` currently appears to return a narrow/dummy subset logic path; this is a likely refinement area.
3. Service layer correctly owns most cross-feature state transitions (good architecture decision).

Use these points to show critical thinking about maintainability and evolution path.
