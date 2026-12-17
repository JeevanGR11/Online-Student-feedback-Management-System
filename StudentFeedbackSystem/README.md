# Online Student Feedback Management System

A full-stack university feedback platform where students evaluate enrolled subjects and faculty, teachers review anonymous rating analytics, and administrators manage departments, users, subjects, assignments, and reports.

## Architecture Overview
```text
StudentFeedbackSystem/
├── frontend/                  # Light-themed HTML5, CSS3, Bootstrap 5, Chart.js, ES6+ JS
│   ├── index.html             # Role selection page (Student, Teacher, Admin)
│   ├── css/styles.css         # Shared light-only pastel theme
│   ├── js/
│   │   ├── config.js          # Session & base URL configuration
│   │   ├── api.js             # Central Spring Boot REST API service (SFMSApi)
│   │   ├── ui.js              # Reusable UI helpers (star ratings, toasts, escaping)
│   │   ├── login.js           # Role login & Quick Demo autofill controller
│   │   ├── student-dashboard.js
│   │   ├── teacher-dashboard.js
│   │   └── admin-dashboard.js
│   └── pages/                 # Login pages & role dashboards
├── backend/                   # Java 17 / Spring Boot 3 REST API + JUnit 5 suite
│   ├── src/main/java/com/studentfeedback/
│   ├── src/main/resources/application.properties
│   ├── pom.xml
│   └── README.md
├── database/
│   ├── schema.sql             # MySQL 8.0 DDL for all tables
│   ├── seed.sql               # Reference SQL seed
│   └── DATABASE_DESIGN.md     # ER diagram & table relationships
├── devops/                    # Dockerfile, docker-compose.yml, Jenkinsfile, .env.example
└── documentation/             # Architecture & REST API reference
```

## Demo Login Credentials
| Role | User ID | Password |
|---|---|---|
| Student | `STU001` | `Student@123` |
| Teacher | `TCH001` | `Teacher@123` |
| Admin | `ADM001` | `Admin@123` |

---

## MySQL 8.0 Setup & Integration

### 1. Prerequisites
- **Java**: JDK 17 or newer
- **Build Tool**: Apache Maven 3.9+
- **Database**: MySQL Server 8.0 + MySQL CLI / MySQL Workbench 8.0

### 2. Start MySQL Service
On Windows (elevated PowerShell or Services):
```powershell
Start-Service MySQL80
```

### 3. Create the Database & Configure Credentials
Open MySQL CLI or MySQL Workbench and run [`database/schema.sql`](database/schema.sql) (or create the database so Hibernate `ddl-auto=update` creates the tables automatically):
```sql
CREATE DATABASE IF NOT EXISTS student_feedback_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```
Never commit real database passwords to Git. Set them as environment variables in your VS Code terminal before running Spring Boot:
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-26.0.2"
$env:DB_HOST = "localhost"
$env:DB_PORT = "3306"
$env:DB_NAME = "student_feedback_db"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<YOUR_MYSQL_ROOT_PASSWORD>"
$env:JWT_SECRET = "change-this-to-a-strong-32-plus-char-jwt-secret"
```
(Optional SQL debugging: `$env:JPA_SHOW_SQL = "true"`.)

### 4. Run the Spring Boot Backend & Initialize Sample Data
On startup, [`DataInitializer.java`](backend/src/main/java/com/studentfeedback/config/DataInitializer.java) idempotently initializes `evaluation_cycles` (`FALL-2026`), 3 departments (`CS`, `IT`, `ECE`), 1 admin (`ADM001`), 4 teachers (`TCH001`–`TCH004`), 5 students (`STU001`–`STU005`), 6 subjects, subject assignments, and initial feedback using BCrypt password hashing—without creating duplicates on restarts.
```powershell
cd StudentFeedbackSystem\backend
mvn test
mvn spring-boot:run
```
*(If `mvn` is not in PATH, use the cached wrapper Maven binary as documented in [`backend/README.md`](backend/README.md).)*

Open `http://localhost:8080/index.html` in your browser.

### 5. Verify Database Records (MySQL CLI or MySQL Workbench)
```sql
USE student_feedback_db;
SHOW TABLES;
SELECT id, cycle_code, name, active FROM evaluation_cycles;
SELECT id, code, name FROM departments;
SELECT s.id, u.user_id, u.full_name, d.code AS dept, s.semester FROM students s JOIN users u ON s.user_fk = u.id JOIN departments d ON s.department_id = d.id;
SELECT f.id, sub.code AS subject, t_u.full_name AS teacher, f.overall_rating, f.anonymous, f.evaluation_cycle, f.created_at
FROM feedback f
JOIN subjects sub ON f.subject_id = sub.id
JOIN teachers t ON f.teacher_id = t.id
JOIN users t_u ON t.user_fk = t_u.id;
```

## Running with Docker Compose
From the repository root (`DEVOPS/`):
```powershell
Copy-Item .env.example .env
# Edit .env with strong database passwords and JWT_SECRET
docker compose build
docker compose up -d
```
Open `http://localhost` (Nginx frontend reverse proxy) or see [`../DOCKER_GUIDE.md`](../DOCKER_GUIDE.md).
