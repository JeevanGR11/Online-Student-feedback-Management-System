# System Architecture & API Reference

## Architecture Overview
- **Frontend (`StudentFeedbackSystem/frontend/`)**: HTML5, CSS3 (strictly light pastel theme: white, sky blue, pastel teal/aqua, and lavender), Bootstrap 5.3.3, Bootstrap Icons, Chart.js 4.4.4, and Vanilla ES6+ JavaScript (`env-config.js`, `config.js`, `api.js`, `ui.js`, `login.js`, `student-dashboard.js`, `teacher-dashboard.js`, `admin-dashboard.js`).
- **Backend (`StudentFeedbackSystem/backend/`)**: Java 17+, Spring Boot 3.1.5 REST API (`com.studentfeedback`), stateless HMAC-SHA256 JWT authentication (`JwtService`, `JwtAuthFilter`), BCrypt password hashing, role-based access control (`STUDENT`, `TEACHER`, `ADMIN`), Jakarta Bean Validation, and global exception sanitization (`GlobalExceptionHandler`).
- **Database (`StudentFeedbackSystem/database/`)**: MySQL 8.0 (`student_feedback_db`, `utf8mb4`) with 9 relational tables (`evaluation_cycles`, `departments`, `users`, `admins`, `students`, `teachers`, `subjects`, `subject_assignments`, `feedback`) plus H2 in-memory MySQL-compatibility mode for automated JUnit 5 integration tests.
- **DevOps & Cloud**: Maven 3.9+, Git/GitHub, Jenkins 10-stage Declarative pipeline (`Jenkinsfile`), multi-stage Spring Boot `Dockerfile`, Nginx reverse-proxy frontend `Dockerfile`, development and production Docker Compose stacks (`docker-compose.yml`, `docker-compose.prod.yml`), and cloud hosting configs (`vercel.json`, `netlify.toml`, `build-prod.sh`).

## Complete REST API Endpoints

### Public
- `GET /api/health` — Service health probe returning `{"status":"UP","timestamp":...}`
- `POST /api/auth/login` — Authenticates `userId`, `password`, and optional expected `role`; returns signed JWT and user profile
- `POST /api/auth/register` — Registers a new Student account and links it to a Department
- `GET /api/departments` — Lists academic departments (public read for registration forms)

### Student (`ROLE_STUDENT`)
- `GET /api/student/dashboard` — Logged-in student profile, assigned subjects/teachers for active cycle, pending/submitted status, and feedback history
- `POST /api/student/feedback` & `POST /api/feedback` — Submits ratings (1–5 across 5 criteria) and written comments; enforces one submission per student-teacher-subject-cycle

### Teacher (`ROLE_TEACHER`) — Read-Only
- `GET /api/teacher/dashboard` — Assigned subjects, overall rating, criteria breakdown, star distribution, monthly trends, and anonymous student comments (student identity masked/omitted)
- `GET /api/feedback/teacher/{teacherId}` — Teacher-scoped feedback records (non-identifying when anonymous)

### Admin (`ROLE_ADMIN`) & Management Endpoints
- `GET /api/admin/dashboard` — Institution KPIs, department summary, Chart.js datasets, and recent activity
- `POST /api/admin/change-password` — Changes authenticated admin password (BCrypt-verified)
- **Students**: `GET /api/students`, `GET /api/students/{id}`, `POST /api/students`, `PUT /api/students/{id}`, `DELETE /api/students/{id}` (plus `/api/admin/students/**`)
- **Teachers**: `GET /api/teachers`, `GET /api/teachers/{id}`, `POST /api/teachers`, `PUT /api/teachers/{id}`, `DELETE /api/teachers/{id}` (plus `/api/admin/teachers/**`)
- **Departments**: `GET /api/departments`, `POST /api/departments`, `PUT /api/departments/{id}`, `DELETE /api/departments/{id}` (plus `/api/admin/departments/**`)
- **Subjects**: `GET /api/subjects`, `POST /api/subjects`, `PUT /api/subjects/{id}`, `DELETE /api/subjects/{id}` (plus `/api/admin/subjects/**`)
- **Assignments**: `GET /api/assignments`, `POST /api/assignments`, `DELETE /api/assignments/{id}` (plus `/api/admin/assignments/**`)
- **Feedback & Analytics**: `GET /api/feedback`, `GET /api/feedback/{id}`, `GET /api/feedback/student/{studentId}`, `GET /api/feedback/subject/{subjectId}`, `GET /api/feedback/analytics`, `DELETE /api/admin/feedback/{id}`
