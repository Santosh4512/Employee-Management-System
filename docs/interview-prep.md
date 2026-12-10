# Interview Preparation Guide — Employee Management System

This guide summarizes the architecture, design choices, and common interview questions grounded in the actual implementation of this repository.

## 1. Architecture Overview

```mermaid
flowchart LR
  Browser[React frontend] -->|HTTP + JWT| API[Spring Boot controllers]
  API --> Service[Services]
  Service --> Repo[JPA repositories]
  Repo --> DB[(MySQL)]
  API --> Security[Spring Security]
```

- **Frontend (`frontend/`)**: React 19, Vite, React Router (`BrowserRouter`), Axios (`src/api/client.js`), Bootstrap, Lucide icons, and Recharts.
- **Backend (`backend/`)**: Java 21, Spring Boot 4.2.0, Spring Web MVC, Spring Data JPA, Spring Security + OAuth2 Resource Server (symmetric HS256 JWT), Bean Validation.
- **Database (`database/schema.sql`)**: MySQL 8 with four core tables: `departments`, `employees`, `users`, and `attendance`.
- **Deployment**: Multi-stage Dockerfiles for backend (`eclipse-temurin:21-jre-alpine`) and frontend (`nginx:1.27-alpine` serving the Vite bundle and proxying `/api/`), orchestrated via `docker-compose.yml`.

## 2. Key Design Decisions & Why

### Stateless JWT with Immediate Logout Revocation (`tokenVersion`)
- **Implementation**: `JwtService` issues 15-minute HS256 JWTs containing `sub` (email), `userId`, `role`, and `tokenVersion`. `JwtConfig.jwtDecoder` attaches a custom `OAuth2TokenValidator<Jwt>` that queries `UserRepository` and verifies `tokenVersion` matches the database value.
- **Why**: Pure stateless JWTs cannot be revoked before expiry. Storing a lightweight `token_version` integer on `users` lets `POST /api/auth/logout` (and admin role promotion) immediately invalidate all prior tokens without maintaining a Redis token blocklist.
- **Tradeoff**: Each authenticated request performs a fast primary/indexed lookup by email on `users`. At high scale, that lookup can be cached in Redis with cache invalidation on logout/role change.

### Public Registration vs. Admin Provisioning
- **Implementation**: `POST /api/auth/register` hardcodes `UserRole.EMPLOYEE` and ignores any client-supplied role. When an account registers, `AuthService.register` looks up `EmployeeRepository.findByEmailIgnoreCase(email)` and links `UserAccount.employee` if an HR profile already exists.
- **Why**: Prevents privilege escalation during signup while allowing HR/Admin to onboard an employee record first and let the employee self-register later.
- **Admin bootstrap**: Promoted explicitly in MySQL (`UPDATE users SET role = 'ADMIN', token_version = token_version + 1 ...`), forcing re-login so the new JWT carries `ADMIN`.

### BCrypt 72-Byte Limit Check
- **Implementation**: `AuthService` validates `password.getBytes(StandardCharsets.UTF_8).length <= 72` before calling `BCryptPasswordEncoder`.
- **Why**: BCrypt silently truncates inputs beyond 72 bytes. Rejecting longer inputs explicitly avoids unexpected password equivalence.

### Soft Deactivation vs. Hard Delete Protection
- **Implementation**: `EmployeeService.deleteEmployee` throws `409 Conflict` (`ConflictException`) if `attendanceRepository.existsByEmployee_Id(id)` or `userRepository.existsByEmployee_Id(id)` is true. `DepartmentService` similarly blocks deleting a department that still contains employees.
- **Why**: Preserves audit/attendance history and referential integrity; inactive staff are toggled via `PATCH /api/employees/{id}/active`.

### UTC Instants vs. Configurable Business Date (`ATTENDANCE_ZONE`)
- **Implementation**: `Attendance.checkInAt` and `Attendance.checkOutAt` are stored as `Instant` (UTC timestamps), while `Attendance.attendanceDate` is a `LocalDate` derived from `Clock.withZone(attendanceZone)` (configured by `ATTENDANCE_ZONE`, default `UTC`). A unique constraint `uk_attendance_employee_date (employee_id, attendance_date)` prevents duplicate check-ins on the same business day.
- **Why**: Decouples exact event timestamps from the company's local calendar day so midnight boundaries and reporting stay consistent across server timezones.

### Centralized Exception Mapping
- **Implementation**: `GlobalExceptionHandler` (`@RestControllerAdvice`) maps domain exceptions (`ResourceNotFoundException` -> 404, `ConflictException` / `DataIntegrityViolationException` -> 409, `BadRequestException` -> 400, `AuthenticationException` -> 401, `MethodArgumentNotValidException` -> 400 with `validationErrors` map) into a consistent `ApiErrorResponse` JSON contract.

## 3. Common Interview Questions & Talking Points

1. **How is authorization enforced across endpoints?**
   `SecurityConfig` configures stateless sessions (`SessionCreationPolicy.STATELESS`) and routes:
   - `/api/health`, `/api/auth/register`, `/api/auth/login` -> `permitAll()`
   - `/api/auth/logout`, `/api/attendance/check-in`, `/api/attendance/check-out`, `/api/attendance/me/**` -> `authenticated()`
   - All remaining `/api/**` routes (`/api/employees/**`, `/api/departments/**`, `/api/dashboard`, `/api/attendance/daily`, `/api/attendance/reports/**`) -> `hasRole("ADMIN")` via `JwtGrantedAuthoritiesConverter` reading the `role` claim with `ROLE_` prefix.
   - `AttendanceService` additionally verifies the authenticated user is linked to an `Employee` profile and throws `AccessDeniedException` (403) otherwise.

2. **How do you prevent N+1 / slow queries on employee search and reports?**
   - `EmployeeRepository.searchEmployees` uses a single JPQL `Page<Employee>` query with `search` and `departmentId` filters and Spring Data `Pageable` (capped at `max-page-size=100` in `application.properties`).
   - `DepartmentRepository.countEmployeesByDepartment` and `AttendanceRepository.summarizeByDepartment` use database-side `GROUP BY` projection queries (`DepartmentEmployeeCount`, `DepartmentAttendanceStats`) instead of loading all attendance or employee rows into Java memory.
   - `spring.jpa.open-in-view=false` disables Open Session in View so lazy-loading mistakes surface during development rather than causing hidden queries during JSON serialization.

3. **How are schema changes handled between dev and production?**
   - Local development uses `spring.jpa.hibernate.ddl-auto=update` with `database/create-database.sql`.
   - Production (`application-prod.properties` + `docker-compose.yml`) applies `database/schema.sql` and sets `DDL_AUTO=validate` so Hibernate verifies the database schema on startup without mutating tables automatically.

4. **How does the frontend handle routing and API calls in production?**
   - React routes are lazy-loaded (`React.lazy` + `Suspense`) and guarded by `AuthenticatedRoute` and `AdminRoute` in `frontend/src/App.jsx`.
   - In Docker/Nginx (`frontend/nginx.conf`), `try_files $uri $uri/ /index.html;` supports client-side routes on page refresh, and `/api/` is reverse-proxied to the `backend:8080` service so the SPA works on a single origin without CORS issues.

5. **What would you improve next in a larger production rollout?**
   - Add Flyway or Liquibase for versioned incremental database migrations.
   - Add refresh tokens in `HttpOnly; Secure; SameSite=Strict` cookies instead of storing access tokens in `sessionStorage`.
   - Add rate limiting on `/api/auth/login` and `/api/auth/register`, plus structured logging and Micrometer/Actuator metrics.
