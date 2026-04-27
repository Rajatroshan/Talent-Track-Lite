# TalentTrack MVC (Web UI) Architecture Guide

This guide explains how the server-rendered web layer works in TalentTrack: routes, model preparation, view rendering, role-based behavior, and file impact when modifying UI features.

## 1) MVC design in this project

TalentTrack uses Spring MVC + Thymeleaf layout composition.

Request flow:

1. Browser calls a web route (for example `/jobs`)
2. Security checks session-based login and route authorization
3. Controller fetches data via service layer
4. Controller puts attributes into `Model`
5. Controller returns the layout view (`layouts/main`)
6. Layout includes a content fragment (for example `pages/jobs :: content`)

This means almost all pages use one shared shell with different content fragments.

## 2) MVC file structure

Controllers:
- `src/main/java/talenttrack/features/**/controller/*WebController.java`

Templates:
- Layout shell: `src/main/resources/templates/layouts/main.html`
- Shared fragments: `src/main/resources/templates/fragments/navbar.html`, `fragments/sidebar.html`
- Pages: `src/main/resources/templates/pages/*.html`

Exception-to-view mapping:
- `src/main/java/talenttrack/shared/exception/MvcExceptionHandler.java`
- Error fragment: `src/main/resources/templates/pages/error.html`

## 3) Security behavior for MVC routes

Configured in `shared/config/SecurityConfig.java` (web filter chain):

- Public pages:
  - `/login`, `/register`
  - static resources and Swagger endpoints
- Authenticated by default for all other pages
- Role restrictions:
  - `/reports` -> ADMIN or RECRUITER
  - `/users/**` -> ADMIN or RECRUITER (controller itself is ADMIN-only)
  - create/delete endpoints for many entities restricted by role
- Login form:
  - page `/login`
  - success redirect `/dashboard`
  - failure `/login?error`

## 4) Shared layout pattern

Most web controllers call a local helper like `setupLayout(...)` that sets:
- `pageTitle`
- `contentFragment`
- `userRole`
- `userInitial`
- `userFullName`

Then each action adds feature-specific model attributes.

Returned view is typically always:
- `layouts/main`

This pattern keeps navigation and header consistent.

## 5) MVC controllers and page routes

## 5.1 Auth pages
File: `features/auth/controller/AuthWebController.java`

Routes:
- `GET /login` -> login page
- `GET /register` -> registration page with role list
- `POST /register` -> create user then redirect to login

Template impact:
- `pages/login.html`
- `pages/register.html` (if present in your templates set)

## 5.2 Dashboard and reports
File: `features/dashboard/controller/DashboardWebController.java`

Routes:
- `GET /` and `GET /dashboard`
- `GET /reports` (ADMIN only)

Notable behavior:
- Aggregates stats from job/candidate/application/interview/feedback services
- For interviewer role, narrows dashboard interview visibility
- Adds status counters used by dashboard/reports UI

Templates:
- `pages/dashboard.html`
- `pages/reports.html`

## 5.3 Users
File: `features/user/controller/UserWebController.java`

Routes:
- `GET /users` list with filters + pagination
- `GET /users/new`, `POST /users/new`
- `GET /users/{id}` details
- `GET /users/{id}/edit`, `POST /users/{id}/edit`
- `POST /users/{id}/toggle`
- `POST /users/{id}/delete`

Templates:
- `pages/users.html`
- `pages/users-new.html`
- `pages/users-edit.html`
- `pages/users-details.html`

## 5.4 Candidates
File: `features/candidate/controller/CandidateWebController.java`

Routes:
- `GET /candidates`
- `GET /candidates/new`, `POST /candidates/new`
- `GET /candidates/{id}`
- `GET /candidates/{id}/edit`, `POST /candidates/{id}/edit`
- `POST /candidates/{id}/delete`

Templates:
- `pages/candidates.html`
- `pages/candidates-new.html`
- `pages/candidates-edit.html`
- `pages/candidate-details.html`

## 5.5 Jobs
File: `features/job/controller/JobWebController.java`

Routes:
- `GET /jobs`
- `GET /jobs/new`, `POST /jobs/new`
- `GET /jobs/{id}`
- `GET /jobs/{id}/edit`, `POST /jobs/{id}/edit`
- `POST /jobs/{id}/delete`

Templates:
- `pages/jobs.html`
- `pages/jobs-new.html`
- `pages/jobs-edit.html`
- `pages/job-details.html`

## 5.6 Applications
File: `features/application/controller/ApplicationWebController.java`

Routes:
- `GET /applications`
- `GET /applications/new`, `POST /applications/new`
- `GET /applications/{id}`
- `GET /applications/{id}/edit`, `POST /applications/{id}/edit`
- `POST /applications/{id}/status`
- `POST /applications/{id}/delete`

Templates:
- `pages/applications.html`
- `pages/applications-new.html`
- `pages/applications-edit.html`
- `pages/application-details.html`

## 5.7 Interviews
File: `features/interview/controller/InterviewWebController.java`

Routes:
- `GET /interviews`
- `GET /interviews/new`, `POST /interviews/new`
- `GET /interviews/{id}`
- `GET /interviews/{id}/edit`, `POST /interviews/{id}/edit`
- `POST /interviews/{id}/delete`

Templates:
- `pages/interviews.html`
- `pages/interviews-new.html`
- `pages/interviews-edit.html`
- `pages/interview-details.html`

## 5.8 Feedback
File: `features/feedback/controller/FeedbackWebController.java`

Routes:
- `GET /feedback`
- `GET /feedback/new`, `POST /feedback/new`
- `GET /feedback/{id}`
- `GET /feedback/{id}/edit`, `POST /feedback/{id}/edit`
- `POST /feedback/{id}/delete`

Notable behavior:
- If logged-in role is INTERVIEWER, feedback form interview list is filtered to assigned interviews.

Templates:
- `pages/feedback.html`
- `pages/feedback-new.html`
- `pages/feedback-edit.html`
- `pages/feedback-details.html`

## 6) Error handling in MVC

`MvcExceptionHandler` applies to all web controllers listed in its `@ControllerAdvice(assignableTypes=...)`.

Error mapping:
- `ResourceNotFoundException` -> 404 friendly page
- `DuplicateResourceException`, `IllegalStateException`, `IllegalArgumentException` -> 400 friendly page
- Any other exception -> 500 friendly page

Rendering strategy:
- Uses `layouts/main` with `pages/error :: content`
- Adds `errorMessage` model attribute

This gives consistent UI error experience instead of raw stack traces.

## 7) Flash message pattern

Most POST handlers:

1. Try service operation
2. On success: `ra.addFlashAttribute("success", "...")`
3. On failure: `ra.addFlashAttribute("error", "...")`
4. Redirect to list/detail/form page

Why important:
- Prevents duplicate form submit on refresh (Post-Redirect-Get)
- Keeps user feedback consistent

## 8) Pagination and filtering in web pages

Common pattern in list actions:
- Accept query params (`page`, `size`, optional filters)
- Build `Pageable` with sorting
- Call `getAllPaged(...)` on service
- Populate model with `content`, `currentPage`, `totalPages`, `totalElements`

This is used across users, candidates, jobs, applications, interviews, and feedback.

## 9) MVC file impact map (what to change for a UI feature)

For a new page or UI workflow:

1. Route/handler
- Add/modify `*WebController.java`

2. Business data
- Update service method or add one in `*Service.java`

3. Data contract
- Add/update DTO in `shared/dto` if form fields changed

4. Template
- Add/update `templates/pages/*.html`
- If navigation changed, also update `fragments/sidebar.html` or `fragments/navbar.html`

5. Access control
- Update route permissions in `SecurityConfig.java`
- Optionally add method-level `@PreAuthorize`

6. Exception path
- Ensure service throws domain exceptions with useful messages
- MVC advice will convert into friendly error page

## 10) Common interview questions and answers

Q: Why use `layouts/main` for almost all pages?
- It centralizes navigation, branding, and authenticated user context.

Q: Why call services from MVC controllers instead of repositories directly?
- Keeps business rules in one place so REST and MVC paths remain consistent.

Q: Why use redirect after POST?
- Implements Post-Redirect-Get and avoids duplicate submissions.

Q: How are role-based page behaviors implemented?
- Via Spring Security route rules + runtime checks in controller (for example interviewer-specific filtering).
