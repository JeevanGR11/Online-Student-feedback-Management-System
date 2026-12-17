# ONLINE STUDENT FEEDBACK MANAGEMENT SYSTEM
## Project Report (DevOps & Full-Stack Engineering Mini Project)

---

## 1. Title Page

**ONLINE STUDENT FEEDBACK MANAGEMENT SYSTEM**

*A DevOps Mini Project Report submitted in partial fulfillment of the requirements for the award of the degree of*  
**BACHELOR OF ENGINEERING / BACHELOR OF TECHNOLOGY**  
*in*  
**COMPUTER SCIENCE AND ENGINEERING**

Submitted by:  
- **Name**: `[Student Name]`  
- **USN / Roll No.**: `[University Seat Number]`  
- **Semester / Section**: `[Semester & Section]`  

Under the Guidance of:  
- **Guide Name**: `[Faculty Guide Name, Designation]`  

**Department of Computer Science and Engineering**  
`[Institution / College Name]`  
`[Academic Year: 2026–2027]`

---

## 2. Certificate

> **DEPARTMENT OF COMPUTER SCIENCE AND ENGINEERING**  
> `[Institution / College Name]`
>
> **CERTIFICATE**
>
> This is to certify that the DevOps Mini Project work entitled **"Online Student Feedback Management System"** has been carried out by **`[Student Name]`** (`[USN]`), a bonafide student of `[Semester]` Computer Science and Engineering, in partial fulfillment of the academic requirements during the year `[2026–2027]`.
>
> **Signature of Guide** ______________________ &nbsp;&nbsp;&nbsp;&nbsp; **Signature of HOD** ______________________  
> `[Guide Name]` &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; `[HOD Name]`
>
> **External Examiners:**  
> 1. ______________________ &nbsp;&nbsp;&nbsp;&nbsp; 2. ______________________

---

## 3. Declaration

I hereby declare that the project work entitled **"Online Student Feedback Management System"** submitted to `[Institution Name]` is a record of original work carried out by me under the guidance of `[Guide Name]`, Department of Computer Science and Engineering. All software modules, database schemas, REST APIs, container configurations, and documentation have been developed and verified for this project, and any external frameworks or open-source libraries used have been appropriately referenced.

**Place:** `[City]`  
**Date:** `[DD-MM-YYYY]`  
**Signature of Student:** ______________________

---

## 4. Acknowledgement

I express my sincere gratitude to `[Principal / Director Name]`, `[HOD Name]` (Head of the Department of CSE), and my project guide `[Guide Name]` for their valuable guidance, technical suggestions, and continuous encouragement throughout the design, implementation, testing, and DevOps containerization of the **Online Student Feedback Management System**. I also thank the department faculty and peers for their feedback during usability verification.

---

## 5. Abstract

Academic institutions rely heavily on student course evaluations to continuously improve teaching quality, curriculum delivery, and classroom engagement. Manual paper forms and ad-hoc spreadsheet surveys suffer from delayed aggregation, duplicate entries, weak privacy guarantees, and lack of role-based governance. The **Online Student Feedback Management System** addresses these limitations through a modern, light-themed full-stack web platform backed by DevOps automation.

The frontend is built using HTML5, CSS3 (light pastel university theme), Bootstrap 5.3, Chart.js 4.4, and Vanilla ES6+ JavaScript, providing dedicated role portals for **Students**, **Teachers**, and **Administrators**. The backend is implemented in **Java 17 and Spring Boot 3.1.5** using a clean layered architecture (`controller`, `service`, `repository`, `entity`, `dto`, `config`, `exception`), secured with **Spring Security**, **BCrypt password hashing**, and **stateless HMAC-SHA256 JWT tokens**. Permanent storage uses **MySQL 8.0** across 9 normalized relational tables (`evaluation_cycles`, `departments`, `users`, `admins`, `students`, `teachers`, `subjects`, `subject_assignments`, `feedback`) with database-level unique constraints preventing duplicate submissions per cycle and server-side identity masking for anonymous reviews.

To support reliable delivery, the codebase integrates **Git/GitHub**, **Maven** build automation, an **8-test JUnit 5 + MockMvc + TestRestTemplate** suite (executed against an isolated H2 MySQL-mode test database), a 10-stage Declarative **Jenkinsfile**, multi-stage **Docker** containers (`backend`, `nginx` `frontend`, `mysql`), **Docker Compose** stacks for development (`docker-compose.yml`) and production (`docker-compose.prod.yml`), and cloud deployment templates for Vercel/Netlify, Render, and Managed MySQL.

---

## 6. Table of Contents

1. Title Page · 2. Certificate · 3. Declaration · 4. Acknowledgement · 5. Abstract · 6. Table of Contents · 7. Introduction · 8. Problem Statement · 9. Objectives · 10. Existing System · 11. Proposed System · 12. Scope of the Project · 13. Hardware and Software Requirements · 14. Technologies Used · 15. System Architecture · 16. Functional Requirements · 17. Non-functional Requirements · 18. Use Case Description · 19. UML Diagrams · 20. Database Design · 21. ER Diagram · 22. Module Description · 23. Frontend Implementation · 24. Backend Implementation · 25. MySQL Integration · 26. Git and GitHub Integration · 27. Jenkins CI/CD Pipeline · 28. Docker Implementation · 29. Testing and Test Cases · 30. Results and Screenshots · 31. Advantages · 32. Limitations · 33. Future Enhancements · 34. Conclusion · 35. References

---

## 7. Introduction

Student feedback is a cornerstone of outcome-based higher education. Collecting structured evaluations across multiple evaluation criteria—teaching quality, communication skills, subject knowledge, classroom interaction, and overall satisfaction—provides actionable insights for faculty growth and academic administration. Modernizing this workflow requires both clean, intuitive web engineering and reproducible DevOps practices so the software builds, tests, packages, and runs consistently across developer laptops, CI servers, and cloud containers.

---

## 8. Problem Statement

Traditional course evaluation processes in colleges face four recurring challenges:
1. **Manual Effort & Aggregation Delays**: Paper forms or disconnected Google Forms require hours of spreadsheet compilation before teachers or HODs can review ratings.
2. **Duplicate or Unauthorized Submissions**: Without database-enforced enrollment/assignment checks and per-cycle uniqueness constraints, students can submit multiple entries or evaluate unassigned courses.
3. **Privacy Concerns**: Students hesitate to provide honest constructive comments when they fear their identity will be exposed in teacher-facing reports.
4. **Inconsistent Environments**: Academic projects often lack automated testing, CI pipelines, and containerization, leading to "works on my machine" failures during evaluation or deployment.

---

## 9. Objectives

- Build an intuitive, responsive, **strictly light-themed** web portal with separate workflows for **Students**, **Teachers**, and **Administrators**.
- Enforce **server-side authentication, BCrypt password hashing, and JWT role-based access control** via Spring Security.
- Support **5-criterion star ratings (1–5)**, written comments, **duplicate prevention** per student-teacher-subject-cycle, and **strict anonymous identity protection** in teacher-facing APIs.
- Compute real-time analytics (KPIs, Chart.js bar/radar/doughnut/trend charts, and CSV exports) directly from persistent MySQL data.
- Automate build, JUnit 5 verification, Docker container packaging, and deployment validation using **Maven**, **Git/GitHub**, **Jenkins**, and **Docker Compose**.

---

## 10. Existing System

| Aspect | Existing Manual / Spreadsheet Approach |
|---|---|
| Collection | Paper feedback sheets or generic online surveys |
| Validation | Manual verification of student eligibility and duplicate responses |
| Anonymity | Difficult to balance duplicate blocking with student identity protection |
| Analytics | Manual Excel formulas; delayed semester-end reporting |
| Deployment | Ad-hoc scripts without automated testing, CI/CD, or container isolation |

---

## 11. Proposed System

The proposed **Online Student Feedback Management System** delivers:
- **Unified Portal Architecture**: Role selection landing page (`index.html`), independent role login pages with single demo-autofill cards, and dedicated role dashboards.
- **Database Integrity & Anonymity**: Stores `student_id` internally for `UNIQUE (student_id, teacher_id, subject_id, evaluation_cycle)` enforcement while stripping/omitting student identity in teacher responses and anonymous admin views.
- **End-to-End DevOps Automation**: Declarative `Jenkinsfile` compiling and testing via Maven against an H2 test DB, packaging `student-feedback-system-1.0.0.jar`, building Docker images, and validating Compose deployment configurations.

---

## 12. Scope of the Project

- **Included**: Multi-role web UI (`frontend/`), Spring Boot 3 REST APIs (`backend/`), MySQL 8.0 relational schema + seed/prod scripts (`database/`), JUnit 5 integration tests, Git/GitHub configuration, Jenkins 10-stage CI/CD pipeline (`Jenkinsfile`), multi-container Docker setup (`docker-compose.yml` & `docker-compose.prod.yml`), Nginx reverse proxy (`nginx.conf`), and cloud deployment templates (`DEPLOYMENT_GUIDE.md`).
- **Excluded from Current Runtime Scope**: Institutional LDAP/SSO OAuth2 federation, automated SMTP email reminders, and native mobile apps (documented under Future Enhancements).

---

## 13. Hardware and Software Requirements

### Hardware Requirements (Minimum Recommended)
- **Processor**: Dual-core 2.0 GHz+ x86_64 CPU (Quad-core recommended for running Docker containers + IDE)
- **RAM**: 8 GB minimum (16 GB recommended for Docker Desktop + MySQL + Spring Boot + Chrome)
- **Storage**: 10 GB free disk space (for JDK, Maven local repository, Docker images, and MySQL volume)

### Software Requirements
- **Operating System**: Windows 10/11, Ubuntu Linux 22.04+, or macOS
- **JDK**: Java Development Kit 17 or newer (compiled with `--release 17`)
- **Build Tool**: Apache Maven 3.9+
- **Database**: MySQL Server 8.0 + MySQL CLI / MySQL Workbench
- **Version Control & CI/CD**: Git 2.40+, Jenkins LTS
- **Containerization**: Docker Engine / Docker Desktop with Docker Compose v2

---

## 14. Technologies Used

| Layer | Technologies |
|---|---|
| **Frontend** | HTML5, CSS3, Bootstrap 5.3.3, Bootstrap Icons 1.11.3, Chart.js 4.4.4, Vanilla ES6+ JavaScript |
| **Backend** | Java 17+, Spring Boot 3.1.5 (`spring-boot-starter-web`, `data-jpa`, `security`, `validation`, `devtools`), HMAC-SHA256 JWT (`JwtService`) |
| **Database** | MySQL 8.0 (`mysql-connector-j:8.3.0`), H2 Database `2.2.224` (MySQL-mode test database) |
| **Build & Testing** | Apache Maven 3.9+, JUnit 5 (JUnit Platform), Spring MockMvc, `TestRestTemplate` |
| **DevOps & Hosting** | Git, GitHub, Jenkins Declarative Pipeline, Nginx `1.27-alpine`, Docker multi-stage builds (`eclipse-temurin:17-jre-alpine`), Docker Compose, Vercel/Netlify/Render templates |

---

## 15. System Architecture

The application follows a decoupled **3-tier client-server architecture**:
1. **Presentation Tier (`frontend/` & Nginx)**: Responsive light-pastel UI communicating over JSON/HTTPS via `SFMSApi` (`api.js`) and `config.js`. In Docker, Nginx serves static assets on port `80` and reverse-proxies `/api/*` to `http://backend:8080`.
2. **Application Tier (`backend/`)**: Stateless REST API guarded by `SecurityConfig` and `JwtAuthFilter`. Business logic resides in service classes (`AuthService`, `StudentService`, `TeacherService`, `FeedbackService`, `AdminService`) communicating with Spring Data JPA repositories.
3. **Data Tier (`database/`)**: MySQL 8.0 (`student_feedback_db`) stores normalized academic records and evaluations on a persistent Docker volume (`sfms_mysql_data` / `sfms_mysql_prod_data`).

*(Detailed Mermaid diagrams are provided in [`TECHNICAL_DIAGRAMS.md`](TECHNICAL_DIAGRAMS.md).)*

---

## 16. Functional Requirements

1. **FR-1 Role Selection & Auth**: Independent login flows for Student, Teacher, Admin with password visibility toggle, input validation, JWT issuance, and single demo autofill card.
2. **FR-2 Student Feedback Workflow**: Display assigned subjects/teachers for active evaluation cycle (`FALL-2026`), capture 1–5 ratings across 5 criteria + comments + anonymous flag, block duplicates per cycle, and update feedback history/KPIs immediately.
3. **FR-3 Teacher Analytics (Read-Only)**: Display total subjects, feedback count, average rating, satisfaction percentage, Bar/Radar charts, subject/cycle filters, masked student reviews, and CSV report export without edit/delete access.
4. **FR-4 Admin Management & Reporting**: Global search, full CRUD for Students, Teachers, Departments, and Subjects, duplicate-safe teacher-subject assignments, feedback viewer/deletion, 6 analytics charts, date-filtered CSV export, and admin password update.

---

## 17. Non-functional Requirements

- **Security**: BCrypt password hashing (`BCryptPasswordEncoder`), stateless JWT verification, role authorization (`/api/student/**`, `/api/teacher/**`, `/api/admin/**`), CORS allowlist, no password hashes in DTO responses, and production stack-trace suppression.
- **Privacy**: Anonymous feedback never exposes student name, ID, roll number, or email to teachers or normal admin views/exports.
- **Usability & Accessibility**: Strictly light color palette (white `#ffffff`, sky blue, pastel teal, soft lavender), responsive Bootstrap 5 grid for mobile/tablet/desktop.
- **Reliability & Portability**: Containerized healthchecks (`/api/health`, `mysqladmin ping`), `depends_on: condition: service_healthy`, and volume persistence across restarts.

---

## 18. Use Case Description

| Use Case ID | Name | Primary Actor | Summary |
|---|---|---|---|
| **UC-01** | Authenticate User | Student, Teacher, Admin | Validates `userId`, `password`, and `role` via `POST /api/auth/login` and issues a signed JWT. |
| **UC-02** | Submit Course Feedback | Student | Validates subject assignment and uniqueness, persists 5 ratings + comment + anonymous flag (`POST /api/feedback`). |
| **UC-03** | View Teaching Analytics | Teacher | Aggregates averages, star distributions, and monthly trends for assigned subjects (`GET /api/teacher/dashboard`). |
| **UC-04** | Manage Academic Entities | Admin | Creates/updates/deletes departments, students, teachers, subjects, and assignments (`AdminController`). |
| **UC-05** | Export Feedback Reports | Teacher, Admin | Filters stored feedback by date/department/teacher/subject/cycle and exports sanitized CSV files. |

---

## 19. UML Diagrams

The following UML and architectural diagrams are implemented using Mermaid in [`TECHNICAL_DIAGRAMS.md`](TECHNICAL_DIAGRAMS.md) matching exact project symbols:
- **System Architecture Diagram** (Section 1)
- **Use Case Diagram** (Section 2)
- **DFD Level 0 & Level 1** (Section 3)
- **Entity Relationship Diagram** (Section 4)
- **Class Diagram** (Section 5)
- **Sequence Diagram — Feedback Submission** (Section 6)
- **Activity Diagram** (Section 7)
- **Jenkins CI/CD Pipeline Diagram** (Section 8)
- **Docker Container Architecture Diagram** (Section 9)

---

## 20. Database Design

Defined in [`StudentFeedbackSystem/database/schema.sql`](../database/schema.sql) and [`DATABASE_DESIGN.md`](../database/DATABASE_DESIGN.md) across **9 tables**:

| Table | Purpose | Key Constraints |
|---|---|---|
| `evaluation_cycles` | Active/historical feedback cycles | `cycle_code` UNIQUE |
| `departments` | Academic departments (`CS`, `IT`, `ECE`) | `code` UNIQUE |
| `users` | Auth credentials & role (`STUDENT`, `TEACHER`, `ADMIN`) | `user_id` UNIQUE, `email` UNIQUE, `chk_user_role` |
| `admins` | Administrator profile records | `user_fk` UNIQUE FK -> `users.id`, `admin_code` UNIQUE |
| `students` | Student enrollment metadata | `user_fk` UNIQUE FK, `department_id` FK, `roll_number` UNIQUE |
| `teachers` | Faculty designation & specialization | `user_fk` UNIQUE FK, `department_id` FK |
| `subjects` | Course catalog by department & semester | `code` UNIQUE, `department_id` FK |
| `subject_assignments` | Teacher-subject-cycle mapping | `UNIQUE (teacher_id, subject_id, evaluation_cycle)` |
| `feedback` | Submitted ratings, comments & anonymity flag | `UNIQUE (student_id, teacher_id, subject_id, evaluation_cycle)`, `CHECK (1..5)` |

---

## 21. ER Diagram

```mermaid
erDiagram
    departments ||--o{ students : contains
    departments ||--o{ teachers : employs
    departments ||--o{ subjects : offers
    users ||--o| admins : authenticates
    users ||--o| students : authenticates
    users ||--o| teachers : authenticates
    teachers ||--o{ subject_assignments : assigned
    subjects ||--o{ subject_assignments : mapped_to
    evaluation_cycles ||--o{ subject_assignments : scopes
    students ||--o{ feedback : submits
    teachers ||--o{ feedback : receives
    subjects ||--o{ feedback : evaluates
    evaluation_cycles ||--o{ feedback : belongs_to
```

---

## 22. Module Description

1. **Module 1 — Role Selection & Authentication**: `index.html`, `pages/*-login.html`, `js/login.js`, `AuthController`. Displays 3 role cards, independent login pages, show/hide password toggle, and single autofill demo cards (never auto-submitting).
2. **Module 2 — Student Dashboard**: `pages/student-dashboard.html`, `js/student-dashboard.js`, `StudentController`. Displays enrolled subjects, pending/submitted KPIs, interactive 5-star form, feedback history, and profile.
3. **Module 3 — Teacher Dashboard**: `pages/teacher-dashboard.html`, `js/teacher-dashboard.js`, `TeacherController`. Displays read-only KPIs, Chart.js Bar/Radar analytics, filtered anonymous student reviews, and CSV/print reports.
4. **Module 4 — Admin Dashboard**: `pages/admin-dashboard.html`, `js/admin-dashboard.js`, `AdminController`. Full CRUD tables with search/confirmation modals, assignment mapping, all-feedback filters, 6 analytics charts, CSV exports, and settings.
5. **Module 5 — Feedback Management Engine**: `FeedbackService`, `FeedbackController`. Validates assignments, 1–5 star bounds, per-cycle uniqueness, and server-side anonymity masking.

---

## 23. Frontend Implementation

- **Styling (`frontend/css/styles.css`)**: Consistent light-mode design palette with white card surfaces, sky-blue (`#38bdf8`), pastel teal (`#14b8a6`), and soft lavender (`#7c3aed`) role accents, subtle shadows, and responsive breakpoints.
- **API & Session Layer (`frontend/js/env-config.js`, `config.js`, `api.js`)**: Stores signed JWT session in `sessionStorage`, guards dashboard routes by role (`SFMS.requireRole`), sends `Authorization: Bearer <token>`, and routes `/api` through same-origin Nginx/Spring Boot or cloud `SFMS_API_BASE_URL` (with `DEV_ONLY` localhost fallback stripped cleanly by `build-prod.sh` and `frontend/Dockerfile`).

---

## 24. Backend Implementation

Structured under `StudentFeedbackSystem/backend/src/main/java/com/studentfeedback/`:
- **Controllers (9)**: `AuthController`, `StudentController`, `TeacherController`, `AdminController`, `DepartmentController`, `SubjectController`, `AssignmentController`, `FeedbackController`, `HealthController`.
- **Services (5)**: `AuthService`, `StudentService`, `TeacherService`, `FeedbackService`, `AdminService`.
- **Security (`config/`)**: `SecurityConfig` (stateless JWT filter chain, CORS, `@EnableMethodSecurity`), `JwtService` (HMAC-SHA256 signing & verification with non-blank secret enforcement), `JwtAuthFilter`, `DataInitializer` (`@Profile("!prod")`).
- **Exception Handling (`exception/`)**: `GlobalExceptionHandler` converts Jakarta validation (`400`), `BadCredentialsException` (`401`), `AccessDeniedException` (`403`), `ResourceNotFoundException` (`404`), `ConflictException` (`409`), and unhandled errors (`500`, sanitized message) to structured `ApiError` JSON.

---

## 25. MySQL Integration

- **Development / Local (`application.properties`)**: Connects to `jdbc:mysql://localhost:3306/student_feedback_db` via env vars (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`), with idempotent `DataInitializer` seeding 1 admin, 4 teachers, 5 students, 3 departments, 6 subjects, and 8 feedback records once on startup.
- **Docker (`application-docker.properties`)**: Targets internal service DNS `jdbc:mysql://mysql:3306/student_feedback_db`.
- **Production (`application-prod.properties` & `prod-setup.sql`)**: Sets `app.seed-demo-data=false`, uses `@Profile("!prod")`, validates schema (`JPA_DDL_AUTO=validate`), and pairs with least-privilege `sfms_app` MySQL permissions (`SELECT, INSERT, UPDATE, DELETE`).

---

## 26. Git and GitHub Integration

- Repository initialized on branch `main` with clean layered commits across Phases 1–12.
- Root and module `.gitignore` exclude `target/`, `dist/`, `.env`, `.env.prod`, `application-local.properties`, `mysql-data/`, `*.log`, and `*.jar`.
- Templates (`.env.example`, `.env.prod.example`, `application-local.properties.example`) document required environment variables without committing real credentials. Detailed commands are documented in [`../../GIT_GUIDE.md`](../../GIT_GUIDE.md).

---

## 27. Jenkins CI/CD Pipeline

The root [`../../Jenkinsfile`](../../Jenkinsfile) defines a 10-stage Declarative Pipeline (`agent any`, tools `JDK-17` & `Maven-3.9`):
1. `Checkout` · 2. `Environment Check` (`java`, `mvn`, `docker`) · 3. `Build` (`mvn -B clean test-compile`) · 4. `Test` (`mvn -B test` on H2 `test` profile + JUnit XML report publishing) · 5. `Package` (`mvn -B package -DskipTests`) · 6. `Archive` (`student-feedback-system-1.0.0.jar`) · 7. `Docker Image Build` (backend & frontend images) · 8. `Deployment Config Validation` (Compose configs + prod files) · 9. `Deploy` (parameter-gated `DEPLOY_TO_PROD=true` + manual approval + Jenkins credential `deploy-hook-url`) · 10. `Report`.

*Note: Jenkins is not installed on the local development machine; the pipeline stages and guides are prepared for execution on a Jenkins controller.*

---

## 28. Docker Implementation

- **Backend (`StudentFeedbackSystem/backend/Dockerfile`)**: 2-stage build (`maven:3.9.9-eclipse-temurin-17` -> `eclipse-temurin:17-jre-alpine`), runs as non-root `appuser`, healthcheck on `http://127.0.0.1:8080/api/health`.
- **Frontend (`StudentFeedbackSystem/frontend/Dockerfile` + `nginx.conf`)**: `nginx:1.27-alpine` serving static UI on port `80`, stripping `DEV_ONLY` localhost URLs, and proxying `/api/*` to `http://backend:8080`.
- **Compose Stacks**: [`../../docker-compose.yml`](../../docker-compose.yml) (demo/dev) and [`../../docker-compose.prod.yml`](../../docker-compose.prod.yml) (production: no `seed.sql`, `SPRING_PROFILES_ACTIVE=prod`, log rotation, persistent named MySQL volumes, internal-only DB/API ports).

---

## 29. Testing and Test Cases

### Automated Integration Test Suite (Executed & Passing)
Command executed after latest edits: `mvn -o -B clean package` (`test` profile H2 MySQL-mode): **8 tests run, 0 failures, 0 errors, 0 skipped**.

| Test Class | Test Case | Verified Behaviour | Status |
|---|---|---|---|
| `LiveWebServerIntegrationTest` | `staticFrontendPagesShouldBeServedOverHttp` | All HTML pages (`index.html`, logins, dashboards) & JS/CSS assets return HTTP `200` over live Tomcat | **Passed** |
| `LiveWebServerIntegrationTest` | `fullHttpAuthAndRoleDashboardFlowShouldWork` | Live `POST /api/auth/login` (`ADM001`) + JWT `GET /api/admin/dashboard` returns KPI counts (`>=5` students, `>=4` teachers, `>=6` subjects) | **Passed** |
| `StudentFeedbackIntegrationTest` | `roleLoginsAndRoleRestrictionsWork` | Demo logins issue valid JWTs; student access to `/api/admin/dashboard` is rejected with `403 Forbidden` | **Passed** |
| `StudentFeedbackIntegrationTest` | `studentFeedbackPreventsDuplicatesAndProtectsAnonymity` | Rejects `409 Conflict` duplicate submission in same cycle; teacher response masks student identity (`studentName` null, label `"Anonymous Student"`) | **Passed** |
| `StudentFeedbackIntegrationTest` | `studentCannotSubmitFeedbackForUnassignedSubject` | Rejects `400 Bad Request` when student evaluates a non-enrolled department course | **Passed** |
| `StudentFeedbackIntegrationTest` | `feedbackRatingsMustBeBetweenOneAndFive` | Rejects invalid rating `6` with `400 Bad Request` validation error | **Passed** |
| `StudentFeedbackIntegrationTest` | `adminCrudAssignmentAndAnalyticsFlowWorks` | Admin creates department, teacher, student, subject, assignment; student submits feedback; analytics reflect counts | **Passed** |
| `StudentFeedbackIntegrationTest` | `teachersAndStudentsCannotDeleteOrModifyFeedback` | Teacher and Student `DELETE /api/admin/feedback/*` rejected with `403 Forbidden` | **Passed** |

*(Environment Note: Live Jenkins server execution, `docker compose up` runtime checks, and cloud hosting deployment require Docker/Jenkins/cloud accounts not present on this workstation and are marked accordingly in `FINAL_PROJECT_CHECKLIST.md`.)*

---

## 30. Results and Screenshots

Screenshots below were captured directly from the live running Spring Boot (`test` profile) application in headless Google Chrome (`1440x900`).

### Role Selection Portal (`index.html`)
![Role Selection Page](screenshots/01_role_selection.png)

### Student Login & Quick Demo Autofill (`pages/student-login.html`)
![Student Login Page](screenshots/02_student_login.png)

### Student Dashboard (`pages/student-dashboard.html` — `STU001`)
![Student Dashboard](screenshots/03_student_dashboard.png)

### Teacher Analytics Dashboard (`pages/teacher-dashboard.html` — `TCH001`)
![Teacher Dashboard](screenshots/04_teacher_dashboard.png)

### Admin Control Center (`pages/admin-dashboard.html` — `ADM001`)
![Admin Dashboard](screenshots/05_admin_dashboard.png)

---

## 31. Advantages

- Eliminates paper-based survey processing and manual spreadsheet errors.
- Protects honest student expression with database-backed anonymity masking on teacher views.
- Enforces single-submission-per-cycle data integrity at both service and SQL unique-key layers.
- Provides immediate visual analytics (Chart.js) and downloadable CSV reports.
- Ensures reproducible builds, automated JUnit testing, and environment parity via Maven, Jenkins, and Docker.

---

## 32. Limitations

- Email notifications and password-reset-via-email workflows are not yet integrated with an external SMTP provider.
- Schema changes in production default to manual SQL review (`JPA_DDL_AUTO=validate`) rather than Flyway/Liquibase automated migration versioning.
- Jenkins and Docker runtime executions could not be tested locally on this machine because Jenkins and Docker Engine are not installed on the host.

---

## 33. Future Enhancements

1. Integrate Flyway or Liquibase for versioned zero-downtime MySQL schema migrations.
2. Add SMTP / scheduled email reminders before evaluation cycle closing dates.
3. Support institutional OAuth2 / Google Workspace SSO alongside role credentials.
4. Implement multi-cycle longitudinal trend comparison charts and server-side PDF report generation.

---

## 34. Conclusion

The **Online Student Feedback Management System** successfully delivers a responsive, light-themed, role-secured university evaluation platform built with Java 17, Spring Boot 3, Bootstrap 5, Chart.js, and MySQL 8.0, backed by a complete DevOps toolkit covering Git/GitHub, Maven, JUnit 5, Jenkins CI/CD, Docker, Docker Compose, and cloud deployment configurations. The full-stack Java/Maven application, REST APIs, security controls, and frontend workflows have been verified end-to-end through the automated 8-test JUnit 5 suite and live browser UI captures.

---

## 35. References

1. Spring Boot 3.1 Reference Documentation — `https://docs.spring.io/spring-boot/docs/3.1.5/reference/html/`
2. Spring Security 6 Reference — `https://docs.spring.io/spring-security/reference/`
3. MySQL 8.0 Reference Manual — `https://dev.mysql.com/doc/refman/8.0/en/`
4. Bootstrap 5.3 Documentation — `https://getbootstrap.com/docs/5.3/`
5. Chart.js 4.4 Documentation — `https://www.chartjs.org/docs/4.4.4/`
6. Jenkins Declarative Pipeline Documentation — `https://www.jenkins.io/doc/book/pipeline/syntax/`
7. Docker & Docker Compose Documentation — `https://docs.docker.com/compose/`
