# TalentTrack Testing Guide (Current State + Interview Explanation)

This document explains what tests exist, what they prove, current gaps, and how to extend the test suite feature by feature.

## 1) Test stack used

From current test sources:

- JUnit 5 (`@Test`)
- Mockito (`@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks`)
- Spring test utilities:
  - `MockMvcBuilders.standaloneSetup(...)` for web controller behavior
  - `@SpringBootTest` for context startup

Current tests are mostly controller-level behavior tests for MVC redirection and error-flash handling.

## 2) Test file inventory

1. `src/test/java/talenttrack/TalenttrackerApplicationTests.java`
- `@SpringBootTest`
- Validates that Spring context loads

2. `src/test/java/talenttrack/shared/exception/MvcExceptionHandlerTest.java`
- Tests MVC exception advice behavior
- Validates 500 view for runtime error in `/feedback`
- Validates direct handler methods for 404 and 400 error page construction

3. `src/test/java/talenttrack/features/application/controller/ApplicationWebControllerTest.java`
- Duplicate application scenario on `/applications/new`
- Expects redirect back to form + flash error

4. `src/test/java/talenttrack/features/candidate/controller/CandidateWebControllerTest.java`
- Candidate create failure scenario
- Expects redirect back to `/candidates/new` + flash error

5. `src/test/java/talenttrack/features/feedback/controller/FeedbackWebControllerTest.java`
- No-auth feedback submit redirects to `/login`
- Service failure on feedback submit redirects to `/feedback/new` + flash error

6. `src/test/java/talenttrack/features/job/controller/JobWebControllerTest.java`
- No-auth job create redirects to `/login`
- Service failure on job create redirects to `/jobs/new` + flash error

7. `src/test/java/talenttrack/features/user/controller/UserWebControllerTest.java`
- User create failure redirects to `/users/new` + flash error

## 3) What is currently covered well

- Basic app startup sanity via `contextLoads`
- User-facing failure behavior for multiple MVC create flows
- Friendly error-page rendering strategy in MVC exception handling
- Flash message + redirect patterns are tested in key controllers

## 4) Current testing gaps (important for interview discussion)

1. REST APIs are not directly tested
- No tests validating JSON contracts/status codes for `/api/**`

2. Service business rules are mostly untested
- Critical workflow transitions are in services but lack direct unit tests:
  - Application create rules and duplicate prevention
  - Interview scheduling status update on application
  - Feedback verdict -> application/interview state transitions
  - User last-admin protection logic

3. Repository query methods are untested
- No `@DataJpaTest` coverage for derived queries/specifications

4. Security integration is untested
- No tests for JWT filter behavior, 401/403 responses, or role-based endpoint access

5. Template rendering is lightly tested
- Only selected MVC paths are covered

## 5) How to explain current strategy in interview

Suggested wording:

"This codebase currently prioritizes lightweight controller behavior tests for user-facing web flows and exception rendering. The next maturity step is adding service tests for business workflow transitions, followed by REST contract/security integration tests and repository slice tests."

That shows practical awareness and roadmap thinking.

## 6) Recommended test architecture going forward

Use 4 layers:

1. Unit tests (fastest)
- Service classes with mocked repositories
- Validate state transitions and exception branches

2. MVC slice tests
- `@WebMvcTest` on selected controllers
- Verify model attributes/view names for key GET/POST paths

3. REST integration/slice tests
- `@WebMvcTest` for REST controllers + security mocks
- Validate request/response JSON and status codes

4. Repository slice tests
- `@DataJpaTest` for query method correctness

Optional:
- Full integration tests with Testcontainers MySQL for high-confidence pipelines

## 7) High-priority test cases by feature

## 7.1 Auth
- Register success
- Register duplicate email -> 409
- Login success returns token
- Login wrong credentials -> 401

## 7.2 Users
- Create user with missing role -> 404/400
- Toggle last active admin -> IllegalStateException path
- Delete last admin blocked
- Soft delete sets `active=false`

## 7.3 Jobs
- Create job with invalid recruiterId -> not found
- Status patch updates persisted status
- Filters return correct subsets (status/department/keyword)

## 7.4 Candidates
- Duplicate candidate email blocked
- Filter by name/skill works

## 7.5 Applications
- Reject apply when job is CLOSED
- Reject duplicate job+candidate application
- `HIRED` status auto-closes job

## 7.6 Interviews
- Scheduling sets application to INTERVIEWING
- Update status path works
- Date range query correctness

## 7.7 Feedback
- Feedback allowed only for expected interview statuses
- Verdict YES/STRONG_YES -> OFFERED + interview COMPLETED
- Verdict NO/STRONG_NO -> REJECTED + interview COMPLETED

## 8) Suggested package structure for future tests

- `src/test/java/talenttrack/features/<feature>/service/*ServiceTest.java`
- `src/test/java/talenttrack/features/<feature>/controller/*ControllerRestTest.java`
- `src/test/java/talenttrack/features/<feature>/repository/*RepositoryTest.java`
- Keep current `*WebControllerTest.java` for MVC behavior

## 9) Practical testing commands

If using Maven wrapper:

- Run all tests: `./mvnw test` (Windows: `mvnw.cmd test`)
- Run a single test class: `mvnw.cmd -Dtest=FeedbackWebControllerTest test`
- Generate coverage with JaCoCo if enabled in pom

## 10) Interview talking points about quality

- Strength:
  - Clear separation of layers makes unit testing straightforward.
- Risk:
  - Business workflows are mostly untested today.
- Improvement plan:
  - Add service tests first for critical transitions, then REST/security tests.
- Why this order:
  - Service tests protect business invariants with fastest feedback.
