# System Architecture & API Reference

## Architecture Overview
- **Frontend**: HTML5, CSS3 (strictly light pastel theme), Bootstrap 5.3, Bootstrap Icons, Chart.js 4.4, and Vanilla ES6+ JavaScript (`frontend/`).
- **Backend**: Java 17+ Spring Boot 3.1.5 REST API (`backend/`), stateless HMAC-SHA256 JWT authentication, BCrypt password hashing, role-based access control (`STUDENT`, `TEACHER`, `ADMIN`), Jakarta Bean Validation, and global exception handling.
- **Database**: MySQL 8.0 (`database/schema.sql`, `database/seed.sql`) with 7 relational tables: `departments`, `users`, `students`, `teachers`, `subjects`, `teacher_subject_assignments`, and `feedback`.

## REST API Endpoints

### Public
- `GET /api/health` — Service health probe
- `POST /api/auth/login` — Authenticates `userId`, `password`, and optional expected `role`; returns signed JWT and user summary

### Student (`ROLE_STUDENT`)
- `GET /api/student/dashboard` — Student profile, assigned subjects/teachers for current cycle, submission status, and history
- `POST /api/student/feedback` — Submits ratings (1–5) and written comments; enforces one submission per teacher-subject-cycle

### Teacher (`ROLE_TEACHER`) — Read-Only
- `GET /api/teacher/dashboard` — Overall rating, criteria breakdown, star distribution, subject-wise analytics, monthly reports, and anonymous comments (student identity strictly omitted)

### Admin (`ROLE_ADMIN`)
- `GET /api/admin/dashboard` — Institution KPIs, department reports, and full CRUD lists
- `POST /api/admin/teachers`, `PUT /api/admin/teachers/{id}`, `DELETE /api/admin/teachers/{id}`
- `POST /api/admin/students`, `PUT /api/admin/students/{id}`, `DELETE /api/admin/students/{id}`
- `POST /api/admin/subjects`, `PUT /api/admin/subjects/{id}`, `DELETE /api/admin/subjects/{id}`
- `POST /api/admin/assignments`, `DELETE /api/admin/assignments/{id}`
- `DELETE /api/admin/feedback/{id}`
