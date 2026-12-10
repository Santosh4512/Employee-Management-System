# Employee Management System

A full-stack employee management application with a Spring Boot REST API, MySQL persistence, JWT authentication, and a React (Vite) frontend.

## Architecture

```mermaid
flowchart LR
  Browser[React frontend] -->|HTTP + JWT| API[Spring Boot controllers]
  API --> Service[Services]
  Service --> Repo[JPA repositories]
  Repo --> DB[(MySQL)]
  API --> Security[Spring Security]
```

## Technology

- Java 21 and Spring Boot 4.2.0
- Spring Web MVC, Spring Data JPA, Spring Security, OAuth2 Resource Server JWT, and Validation
- Maven Wrapper
- MySQL 8
- React 19, Vite, JavaScript, Axios, Bootstrap, and Recharts
- Docker, Docker Compose, and Nginx (production container setup)
- JUnit 5 and Mockito (service and API integration tests)

## Project Layout

```text
backend/       Spring Boot application, Dockerfile, and Maven Wrapper
frontend/      React (Vite) application, Nginx config, and Dockerfile
database/      MySQL database creation and schema scripts
docs/          Screenshots and interview preparation notes
postman/       Postman collection for manual API testing
```

The backend follows a layered structure: controllers handle HTTP, services contain business rules, repositories access data, entities represent database records, and DTOs define API input/output. A `@RestController` maps HTTP requests, `@Service` marks business logic, and `@Entity` maps a Java class to a database table. Constructor injection supplies dependencies without field-level `@Autowired`.

Public registration always creates an `EMPLOYEE` account. Employee and department management APIs require an `ADMIN` JWT. Logout increments the account's token version, invalidating its existing access tokens. Employee self-service attendance endpoints are protected for authenticated users linked to an employee profile.

## Prerequisites

- JDK 21 (the project targets Java 21)
- MySQL Server 8 or later (or Docker & Docker Compose)
- OpenSSL (to generate a local JWT signing secret)
- Node.js LTS and npm
- Postman (optional, for manual API testing)

You do not need to install Maven separately; use the included Maven Wrapper.

## Local Backend Setup

1. Create the local database (or initialize the full schema with `database/schema.sql`):

   ```sh
   mysql -u root -p < database/create-database.sql
   # Or apply the full schema directly:
   mysql -u root -p < database/schema.sql
   ```

2. Set database credentials in your terminal. Do not put real credentials in source files:

   ```sh
   export DB_USERNAME=root
   export DB_PASSWORD='your-local-mysql-password'
   export JWT_SECRET="$(openssl rand -hex 32)"
   export ATTENDANCE_ZONE='UTC'
   ```

   Keep these values in the terminal environment, not source control. `DB_URL` is optional and defaults to `jdbc:mysql://localhost:3306/employee_management_db`.

3. Start the backend:

   ```sh
   cd backend
   ./mvnw spring-boot:run
   ```

4. Run the current service and API tests (they use Mockito and an in-memory H2 database, so MySQL does not need to be running):

   ```sh
   ./mvnw test
   ```

Hibernate schema auto-update is enabled for local development; production schema changes will use managed migrations rather than relying on this setting.

## Authentication APIs

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Register a new EMPLOYEE account |
| `POST` | `/api/auth/login` | Verify credentials and return a 15-minute JWT |
| `POST` | `/api/auth/logout` | Revoke the current account's access tokens |

The register request accepts `email` and `password`; it does not accept a role. Passwords are stored as BCrypt hashes. For a local admin account, register normally, then promote that account explicitly in MySQL:

```sql
UPDATE users
SET role = 'ADMIN', token_version = token_version + 1
WHERE email = 'your-admin-email@example.com';
```

Log in again after promotion. Incrementing `token_version` invalidates any tokens created before the role change.

## Employee and Department APIs

The API base URL is `http://localhost:8080`. JSON request bodies use camelCase. Invalid request fields return HTTP 400, missing records return HTTP 404, and duplicate values or unsafe department deletion return HTTP 409.

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/departments` | List departments |
| `GET` | `/api/departments/{id}` | Get a department |
| `POST` | `/api/departments` | Create a department |
| `PUT` | `/api/departments/{id}` | Replace department details |
| `DELETE` | `/api/departments/{id}` | Delete an empty department |
| `GET` | `/api/departments/{id}/employees` | List employees in a department |
| `GET` | `/api/employees` | Search/filter employees with pagination and sorting |
| `GET` | `/api/employees/{id}` | Get an employee |
| `POST` | `/api/employees` | Create an employee |
| `PUT` | `/api/employees/{id}` | Replace employee details and department assignment |
| `PATCH` | `/api/employees/{id}/active` | Change active status |
| `DELETE` | `/api/employees/{id}` | Delete an employee without a linked account or attendance history |

Employee list query parameters include `search`, `departmentId`, `page`, `size`, and `sort`. For example: `/api/employees?search=jane&departmentId=1&page=0&size=10&sort=lastName,asc`. The maximum page size is 100. An employee request includes `firstName`, `lastName`, `email`, `phone`, `jobTitle`, `hireDate` (`YYYY-MM-DD`), and `departmentId`. Employees with a linked account or attendance history are protected from hard deletion; deactivate the employee instead so the historical relationship remains intact.

## Attendance APIs

Employee-owned routes use the authenticated account linked to an employee record; they do not accept an employee ID from the caller. Create the employee record first, then register an account with the same email to link the two. A check-in is allowed once per employee per business date, and checkout is allowed once after check-in. Timestamps are stored as UTC instants; the business date uses `ATTENDANCE_ZONE` (default `UTC`).

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| `POST` | `/api/attendance/check-in` | EMPLOYEE | Check in for today |
| `PATCH` | `/api/attendance/check-out` | EMPLOYEE | Check out from today's open record |
| `GET` | `/api/attendance/me` | EMPLOYEE | View own paginated history |
| `GET` | `/api/attendance/me/monthly?year=2026&month=12` | EMPLOYEE | View own monthly summary |
| `GET` | `/api/attendance/daily?date=2026-12-10` | ADMIN | View attendance for a business date |
| `GET` | `/api/attendance/employees/{id}` | ADMIN | View one employee's history |
| `GET` | `/api/attendance/reports/monthly?year=2026&month=12` | ADMIN | View monthly totals by department |

## Dashboard API

`GET /api/dashboard` is ADMIN-only. It returns total and active employees, today's check-ins/checkouts/open shifts, attendance rate among active employees, employee counts by department, and the five most recently created employee records. The attendance date follows `ATTENDANCE_ZONE`; new employee records store a UTC `createdAt` instant.

## React Frontend

![PeopleDesk dashboard](docs/screenshots/dashboard.png)

*Preview uses sample browser responses; live figures are loaded from the backend API.*

Start the backend and MySQL first, then in a second terminal run:

```sh
cd frontend
npm install
npm run dev
```

Vite normally serves the UI at `http://localhost:5173`; if that port is occupied it may use `5174`. The backend allows both local ports on `localhost` and `127.0.0.1`. Set `FRONTEND_ORIGINS` to a comma-separated list when deploying the UI on another origin. Frontend API settings are documented in [frontend/README.md](frontend/README.md).

Import [postman/employee-management-system.postman_collection.json](postman/employee-management-system.postman_collection.json) into Postman and send requests individually in this order: register/login the bootstrap account; promote it using the SQL above; log in as ADMIN; create a department and employee profile; register a second account using that employee's exact email; log in as EMPLOYEE; run employee attendance actions and then admin reports. Requests save tokens and created IDs automatically. Employee records with attendance history are deliberately not deleted. For disposable local test data only, clear dependent rows in this order:

```sql
SET @employee_email = 'employee@example.com';
SET @department_name = 'Engineering';
SET @employee_id = (SELECT id FROM employees WHERE email = @employee_email);
DELETE FROM attendance WHERE employee_id = @employee_id;
DELETE FROM users WHERE employee_id = @employee_id;
DELETE FROM employees WHERE id = @employee_id;
DELETE FROM departments WHERE name = @department_name;
```

Start MySQL and the backend before sending the Postman requests.

## Deployment (Free-Tier Cloud: Vercel + Render + TiDB Cloud Starter)

- **Frontend**: Vercel (Hobby plan — non-commercial free tier, 100 GB bandwidth/month, hard caps with no auto-billing)
- **Backend**: Render Free Web Service (Docker, 512 MB RAM, 0.1 CPU, 750 instance hrs/month, sleeps after 15 min idle with ~30–60s cold start)
- **Database**: TiDB Cloud Starter (MySQL-compatible, up to 5 GiB row storage and 50M RUs/month per instance on the free allowance, TLS required on port `4000`)

### 1. Database (TiDB Cloud Starter)
1. Create a free **Starter** cluster in TiDB Cloud (no credit card required).
2. Create a database named `employee_management_db` (or use `test`) and generate a database password in the cluster **Connect** dialog.
3. Note the **Host** (`gateway01.<region>.prod.aws.tidbcloud.com`), **Port** (`4000`), and **User** (`<prefix>.root` or dedicated app user).

### 2. Backend (Render Free Web Service)
1. In Render, create a **New Blueprint** (uses [render.yaml](render.yaml) locked to `plan: free`) or **New Web Service → Docker** with **Root Directory** set to `backend`.
2. Configure environment variables in Render (never commit credentials):
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DDL_AUTO=validate`
   - `FLYWAY_ENABLED=true`
   - `DB_HOST=<your-tidb-host>`
   - `DB_PORT=4000`
   - `DB_NAME=employee_management_db`
   - `DB_SSL_MODE=VERIFY_IDENTITY`
   - `DB_ALLOW_PUBLIC_KEY_RETRIEVAL=false`
   - `DB_USERNAME=<your-tidb-user>`
   - `DB_PASSWORD=<your-tidb-password>`
   - `JWT_SECRET=<64-char hex secret from openssl rand -hex 32>`
   - `ATTENDANCE_ZONE=UTC`
   - `FRONTEND_ORIGINS=https://<your-vercel-app>.vercel.app,https://*.vercel.app`
3. Verify `https://<your-render-service>.onrender.com/api/health` returns `{"status":"UP"}`.

### 3. Frontend (Vercel Hobby)
1. Import `Santosh4512/Employee-Management-System` in Vercel with **Root Directory** set to `frontend` and framework **Vite**.
2. Add environment variables in Vercel:
   - `VITE_API_URL=https://<your-render-service>.onrender.com/api`
   - `VITE_ATTENDANCE_ZONE=UTC`
3. Deploy, then update `FRONTEND_ORIGINS` in Render with your exact Vercel URL.

## Local Docker Compose

1. Copy `.env.example` to `.env` and fill in strong passwords and a 32+ character `JWT_SECRET` (e.g., `openssl rand -hex 32`):

   ```sh
   cp .env.example .env
   ```

2. Build and start MySQL, the Spring Boot API (`prod` profile with `DDL_AUTO=validate` against `database/schema.sql`), and the Nginx-served React frontend:

   ```sh
   docker compose up --build -d
   ```

3. Open `http://localhost:5173`. Nginx serves the SPA and proxies `/api/*` requests to `backend:8080`. The backend exposes `GET /api/health` (`{"status":"UP"}`) for container health checks.

## Interview Preparation

Architecture notes, security tradeoffs, schema rationale, and common Q&A are documented in [docs/interview-prep.md](docs/interview-prep.md).

## Development Progress

- [x] Project foundation and backend scaffold
- [x] Employee and department APIs
- [x] Authentication and authorization
- [x] Attendance APIs
- [x] Dashboard API
- [x] API tests and Postman collection
- [x] React frontend and integration
- [x] Deployment and interview preparation