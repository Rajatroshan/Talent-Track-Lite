# TalentTrack REST API Architecture Guide

This document explains how the REST API layer is organized, how requests flow end-to-end, how database tables are affected, and which files to update when implementing changes.

## 1) High-level architecture

TalentTrack REST is a layered Spring Boot design:

1. Controller layer
- Exposes HTTP endpoints under `/api/**`
- Validates input DTOs (`@Valid`)
- Converts service results into HTTP responses and status codes

2. Service layer
- Contains business rules, cross-entity logic, and state transitions
- Uses repositories to read/write entities
- Throws domain exceptions (not found, duplicate, invalid state)

3. Repository layer
- Spring Data JPA interfaces
- Derived query methods + Specifications for filtering

4. Persistence/domain layer
- JPA entities with relationships and audit fields (`createdAt`, `updatedAt`)
- MySQL storage (`application.yml`)

5. Cross-cutting
- JWT authentication and role-based authorization
- Global exception mapping into uniform JSON error payloads
- OpenAPI/Swagger configuration

## 2) Project locations (REST-focused)

- Base app: `src/main/java/talenttrack/TalenttrackerApplication.java`
- REST controllers: `src/main/java/talenttrack/features/**/controller/*Controller.java`
- Services: `src/main/java/talenttrack/features/**/service/*Service.java`
- Repositories: `src/main/java/talenttrack/features/**/repository/*Repository.java`
- Models/entities: `src/main/java/talenttrack/features/**/model/*.java`
- Shared DTOs: `src/main/java/talenttrack/shared/dto/*.java`
- Security config: `src/main/java/talenttrack/shared/config/SecurityConfig.java`
- JWT filter/services:
  - `src/main/java/talenttrack/shared/config/JwtAuthenticationFilter.java`
  - `src/main/java/talenttrack/shared/config/JwtService.java`
  - `src/main/java/talenttrack/features/auth/service/CustomUserDetailsService.java`
- REST exception handling: `src/main/java/talenttrack/shared/exception/GlobalExceptionHandler.java`
- OpenAPI config: `src/main/java/talenttrack/shared/config/OpenApiConfig.java`

## 3) End-to-end REST request flow

Typical flow for a protected endpoint:

1. Client sends request with `Authorization: Bearer <token>`
2. `JwtAuthenticationFilter` extracts token, resolves username(email), loads user, sets SecurityContext
3. `SecurityConfig` validates route-level role/authority rules
4. Controller receives request body/query/path values
5. DTO validation occurs (`@NotBlank`, `@NotNull`, etc.)
6. Service executes business logic
7. Repository persists/fetches entities
8. Response DTO returned by controller
9. If an exception occurs, `GlobalExceptionHandler` returns JSON `ApiError`

## 4) Security and authorization model

From `SecurityConfig`:

- API chain (`/api/**`) is stateless JWT
- Public endpoints:
  - `POST /api/auth/register`
  - `POST /api/auth/login`
- Role protection (high-level):
  - Users API: ADMIN
  - Jobs: create/update ADMIN or RECRUITER, read authenticated
  - Candidates: create/update ADMIN or RECRUITER, delete ADMIN, read authenticated
  - Applications/Interviews: create/update roles vary, reads authenticated
  - Feedback create: ADMIN or INTERVIEWER, reads authenticated

Error handling for auth:
- 401 handler: `JwtAuthenticationEntryPoint`
- 403 handler: `CustomAccessDeniedHandler`

## 5) REST modules and endpoints

### 5.1 Auth (`/api/auth`)
Files:
- Controller: `features/auth/controller/AuthController.java`
- Service: `features/auth/service/AuthService.java`
- User creation logic: `features/user/service/UserService.java`

Endpoints:
- `POST /api/auth/register`
- `POST /api/auth/login`

Behavior:
- Register checks duplicate email + role existence
- Login authenticates credentials and returns JWT (`LoginResponse`)

### 5.2 Users (`/api/users`)
Files:
- Controller: `features/user/controller/UserController.java`
- Service: `features/user/service/UserService.java`
- Repo: `features/user/repository/UserRepository.java`

Endpoints:
- `POST /api/users`
- `GET /api/users`
- `GET /api/users/{id}`
- `GET /api/users/role/{role}`
- `PUT /api/users/{id}`
- `DELETE /api/users/{id}`

Business rules:
- Email uniqueness
- Prevent deleting/deactivating last ADMIN
- Delete is soft deactivate (`active=false`) in service

### 5.3 Jobs (`/api/jobs`)
Files:
- Controller: `features/job/controller/JobController.java`
- Service: `features/job/service/JobService.java`
- Repo/spec: `features/job/repository/JobRepository.java`, `JobSpecification.java`

Endpoints:
- `POST /api/jobs?recruiterId=...`
- `GET /api/jobs` (paged + filters)
- `GET /api/jobs/{id}`
- `PUT /api/jobs/{id}`
- `PATCH /api/jobs/{id}/status`
- `DELETE /api/jobs/{id}`

Business rules:
- Recruiter user must exist
- Status-driven filtering and updates

### 5.4 Candidates (`/api/candidates`)
Files:
- Controller: `features/candidate/controller/CandidateController.java`
- Service: `features/candidate/service/CandidateService.java`
- Repo/spec: `features/candidate/repository/CandidateRepository.java`, `CandidateSpecification.java`

Endpoints:
- `POST /api/candidates`
- `GET /api/candidates` (paged + filters)
- `GET /api/candidates/{id}`
- `PUT /api/candidates/{id}`
- `DELETE /api/candidates/{id}`

Business rules:
- Candidate email must be unique

### 5.5 Applications (`/api/applications`)
Files:
- Controller: `features/application/controller/ApplicationController.java`
- Service: `features/application/service/ApplicationService.java`
- Repo: `features/application/repository/ApplicationRepository.java`

Endpoints:
- `POST /api/applications`
- `GET /api/applications/{id}`
- `GET /api/applications/candidate/{candidateId}`
- `GET /api/applications/job/{jobId}`
- `PATCH /api/applications/{id}/status`
- `PUT /api/applications/{id}`
- `DELETE /api/applications/{id}`

Business rules:
- Can apply only if job status is OPEN
- Same candidate cannot apply same job twice
- If application status becomes HIRED, related job auto-closes

### 5.6 Interviews (`/api/interviews`)
Files:
- Controller: `features/interview/controller/InterviewController.java`
- Service: `features/interview/service/InterviewService.java`
- Repo: `features/interview/repository/InterviewRepository.java`

Endpoints:
- `POST /api/interviews`
- `GET /api/interviews/{id}`
- `PUT /api/interviews/{id}`
- `GET /api/interviews/application/{applicationId}`
- `GET /api/interviews/interviewer/{interviewerId}`
- `PATCH /api/interviews/{id}/status`
- `DELETE /api/interviews/{id}`

Business rules:
- Scheduling interview sets application status to INTERVIEWING

### 5.7 Feedback (`/api/feedback`)
Files:
- Controller: `features/feedback/controller/FeedbackController.java`
- Service: `features/feedback/service/FeedbackService.java`
- Repo: `features/feedback/repository/FeedbackRepository.java`

Endpoints:
- `POST /api/feedback?userId=...`
- `GET /api/feedback/{id}`
- `GET /api/feedback/interview/{interviewId}`
- `GET /api/feedback/user/{userId}`
- `PUT /api/feedback/{id}`
- `DELETE /api/feedback/{id}`

Business rules:
- Feedback accepted for `SCHEDULED` or `COMPLETED` interview (current implementation)
- Verdict updates interview/application state:
  - YES/STRONG_YES -> application OFFERED, interview COMPLETED
  - NO/STRONG_NO -> application REJECTED, interview COMPLETED
  - MAYBE/NEUTRAL path keeps app interviewing-oriented

## 6) Database schema (inferred from entities)

Configured in `application.yml`:
- MySQL datasource
- `spring.jpa.hibernate.ddl-auto=update`

### Core tables and relationships

1. `app_roles`
- One-to-many -> `users` (`users.role_id`)
- One-to-many -> `role_permissions`

2. `permissions`
- One-to-many -> `role_permissions`

3. `role_permissions`
- Unique `(role_id, permission_id)`
- Many-to-one `app_roles`
- Many-to-one `permissions`

4. `users`
- Many-to-one `app_roles`
- One-to-many `jobs` via `posted_by`
- One-to-many `interviews` via `interviewer_id`
- One-to-many `feedbacks` via `given_by`

5. `jobs`
- Many-to-one `users.posted_by`
- One-to-many `applications`

6. `candidates`
- One-to-many `applications`

7. `applications`
- Unique `(job_id, candidate_id)`
- Many-to-one `jobs`
- Many-to-one `candidates`
- One-to-many `interviews`

8. `interviews`
- Many-to-one `applications`
- Many-to-one `users` (interviewer)
- One-to-many `feedbacks`

9. `feedbacks`
- Many-to-one `interviews`
- Many-to-one `users` (given_by)

## 7) Validation and DTO contracts

Request DTOs with validation are in `shared/dto`:
- `CandidateRequest`, `JobRequest`, `ApplicationRequest`, `InterviewRequest`, `FeedbackRequest`, `UserRequest`, `RegisterRequest`, `LoginRequest`

Common validation:
- Required IDs: `@NotNull`
- Required text: `@NotBlank`
- Email format: `@Email`
- Feedback rating bounds: `@Min(1)`, `@Max(5)`

Paging contract:
- `PagedResponse<T>` returns `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`

## 8) Error model for REST consumers

Uniform response object: `ApiError`
- `status`, `error`, `message`, `path`, `fieldErrors`, `timestamp`

Mapped exceptions in `GlobalExceptionHandler`:
- 400: validation, missing params, type mismatch, illegal state
- 401: bad credentials
- 404: resource not found / unknown endpoint
- 409: duplicate resource
- 500: fallback unexpected errors

## 9) File impact map (change checklist)

When implementing a new REST feature:

1. Add/extend entity
- `features/<feature>/model/*.java`

2. Add repository query method
- `features/<feature>/repository/*Repository.java`
- Optional dynamic filters in `*Specification.java`

3. Add request/response DTO
- `shared/dto/*Request.java`, `*Response.java`

4. Add business logic
- `features/<feature>/service/*Service.java`

5. Add HTTP endpoint
- `features/<feature>/controller/*Controller.java`

6. Secure endpoint
- Update route rules in `shared/config/SecurityConfig.java`

7. Handle error scenario
- Throw domain exceptions; rely on `GlobalExceptionHandler`

8. Optionally document via OpenAPI annotations
- Controller method annotations

## 10) Interview-ready talking points

- Why separate REST and MVC controllers in same app: API clients and server-rendered UI can evolve independently.
- Why use DTOs: avoids exposing entity internals and enables stable API contracts.
- Why centralized exception handling: predictable API error shape for frontend/clients.
- Why status transitions in service layer: keeps business workflows consistent regardless of caller.
- Why Hibernate `update`: rapid development, but migrations are safer for production-scale control.
