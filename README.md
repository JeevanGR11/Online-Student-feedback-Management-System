# Online Student Feedback Management System

A full-stack, light-themed university portal enabling students to submit structured, anonymous course and faculty evaluations, teachers to review subject-wise analytics and trends, and administrators to manage academic operations across departments.

---

## Problem Statement
Traditional paper-based or disconnected form-based student course evaluations suffer from low participation, manual aggregation delays, lack of role-based access control, and concerns over student anonymity. Academic institutions need a unified, responsive, and secure platform that collects evaluations once per evaluation cycle, protects student identities in teacher-facing reports, and surfaces real-time analytics for faculty and administrators.

## Objectives
- Provide a clean, responsive, light-only university portal for **Students**, **Teachers**, and **Administrators**.
- Enforce role-based authentication and authorization on the backend using Spring Security, BCrypt password hashing, and signed JWTs.
- Allow students to evaluate assigned subjects and teachers (1–5 stars across criteria + written comments) once per evaluation cycle, with anonymous submission support.
- Give faculty read-only analytics, rating breakdowns, monthly trends, and CSV report downloads without exposing student identity.
- Empower administrators with full CRUD management, teacher-subject assignments, institution-wide Chart.js analytics, date-filtered reports, and CSV exports.
- Prepare the codebase for Git/GitHub version control, Jenkins CI/CD, and Docker containerization.

## Main Features
- **Role Selection & Independent Logins**: Dedicated login flows for Student, Teacher, and Admin with show/hide password toggles and single Quick Demo Login autofill cards (no auto-login).
- **Student Dashboard**: Overview KPIs (`Total Subjects`, `Pending Feedback`, `Submitted Feedback`, `Average Submitted Rating`), notification bell alerts, My Subjects cards, interactive 5-star evaluation form with live review summary, Feedback History, and Student Profile.
- **Teacher Dashboard**: Read-only KPIs (`Total Assigned Subjects`, `Total Feedback Received`, `Average Rating`, `Student Satisfaction %`), My Subjects table, Feedback Analysis (Bar & Radar charts), Student Reviews with subject/cycle filters, Performance Reports with CSV download & print, and Faculty Profile.
- **Admin Dashboard**: Global search, notifications, full CRUD for Students, Teachers, Departments, and Subjects, Teacher-Subject Assignments with duplicate prevention, All Feedback with 4-way filters & anonymous identity protection, 6 Chart.js analytics charts, date-filtered CSV reports, and Settings (password update & system info).

## Technologies Used
- **Frontend**: HTML5, CSS3 (strictly light color palette), Bootstrap 5.3, Bootstrap Icons, Chart.js 4.4, Vanilla JavaScript (ES6+)
- **Backend**: Java 17+, Spring Boot 3.1.5 (Web, Data JPA, Security, Validation, DevTools), JUnit 5 + MockMvc
- **Database**: MySQL 8.0 (production/local) & H2 in MySQL-compatibility mode (automated tests)
- **Build & DevOps**: Apache Maven 3.9+, Git & GitHub, Docker, Docker Compose, Jenkins (`Jenkinsfile`)

## System Architecture
```text
Browser (Bootstrap 5 + Chart.js + js/api.js)
        │  HTTPS / REST JSON + Bearer JWT
        ▼
Spring Boot 3 REST API (com.studentfeedback)
  ├── SecurityConfig + JwtAuthFilter (BCrypt + Role-Based Access Control)
  ├── Controllers (Auth, Student, Teacher, Department, Subject, Assignment, Feedback, Admin)
  ├── Services (Business rules, duplicate prevention, anonymity masking, analytics)
  └── Repositories (Spring Data JPA / Hibernate)
        │  JDBC (MySQL Connector/J)
        ▼
MySQL 8.0 (student_feedback_db)
  └── departments, evaluation_cycles, users, admins, students, teachers,
      subjects, subject_assignments, feedback
```
See [`StudentFeedbackSystem/documentation/ARCHITECTURE.md`](StudentFeedbackSystem/documentation/ARCHITECTURE.md) and [`StudentFeedbackSystem/database/DATABASE_DESIGN.md`](StudentFeedbackSystem/database/DATABASE_DESIGN.md) for detailed API and ER diagrams.

## Project Folder Structure
```text
.
├── .env.example
├── .env.prod.example
├── .gitignore
├── DEPLOYMENT_GUIDE.md
├── DOCKER_GUIDE.md
├── GIT_GUIDE.md
├── JENKINS_CICD_GUIDE.md
├── Jenkinsfile
├── README.md
├── docker-compose.prod.yml
├── docker-compose.yml
└── StudentFeedbackSystem/
    ├── .gitignore
    ├── Jenkinsfile
    ├── README.md
    ├── frontend/
    │   ├── Dockerfile
    │   ├── build-prod.sh
    │   ├── netlify.toml
    │   ├── nginx.conf
    │   ├── vercel.json
    │   ├── index.html
    │   ├── css/styles.css
    │   ├── js/                # env-config.js, config.js, api.js, ui.js, login.js, dashboards
    │   └── pages/             # Role login pages & role dashboards
    ├── backend/
    │   ├── Dockerfile
    │   ├── pom.xml
    │   ├── README.md
    │   └── src/
    │       ├── main/java/com/studentfeedback/
    │       ├── main/resources/application.properties
    │       ├── main/resources/application-docker.properties
    │       ├── main/resources/application-prod.properties
    │       └── test/java/com/studentfeedback/
    ├── database/
    │   ├── schema.sql
    │   ├── seed.sql
    │   ├── prod-setup.sql
    │   └── DATABASE_DESIGN.md
    ├── devops/
    │   ├── Dockerfile
    │   ├── docker-compose.yml
    │   ├── Jenkinsfile
    │   └── .env.example
    └── documentation/
        └── ARCHITECTURE.md
```

## Installation Requirements
- **Java**: JDK 17 or newer
- **Maven**: Apache Maven 3.9+
- **Database**: MySQL Server 8.0 (with MySQL CLI or MySQL Workbench)
- **Git**: Git 2.40+
- **Optional**: Docker & Docker Compose (for containerized deployment)

## MySQL Configuration
1. Start the MySQL 8.0 service (`Start-Service MySQL80` on Windows).
2. Create the database (or execute [`StudentFeedbackSystem/database/schema.sql`](StudentFeedbackSystem/database/schema.sql)):
   ```sql
   CREATE DATABASE IF NOT EXISTS student_feedback_db
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```
3. Configure credentials using environment variables (never commit real passwords):
   ```powershell
   $env:DB_HOST = "localhost"
   $env:DB_PORT = "3306"
   $env:DB_NAME = "student_feedback_db"
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "<YOUR_MYSQL_PASSWORD>"
   $env:JWT_SECRET = "<CHANGE_TO_STRONG_32_PLUS_CHAR_SECRET>"
   ```
   A template file is also available at [`StudentFeedbackSystem/backend/src/main/resources/application-local.properties.example`](StudentFeedbackSystem/backend/src/main/resources/application-local.properties.example).

## How to Run Backend
```powershell
cd StudentFeedbackSystem\backend
mvn test
mvn spring-boot:run
```
On startup, `DataInitializer` safely seeds demo records once without duplicating rows across restarts.

## How to Run Frontend
- **Docker Compose + Nginx (Recommended for containers)**: Run `docker compose up -d` from the project root and open `http://localhost` (Nginx serves static assets on port `80` and reverse-proxies `/api/*` to `backend:8080`). See [`DOCKER_GUIDE.md`](DOCKER_GUIDE.md).
- **Integrated with Spring Boot**: Once the backend is running locally, open `http://localhost:8080/index.html`.
- **Standalone Static Server**: Serve `StudentFeedbackSystem/frontend` with VS Code Live Server or `python -m http.server 8000` (with backend running on port `8080` for API calls).

## How to Run with Docker Compose
```powershell
Copy-Item .env.example .env
# Edit .env and set DB_PASSWORD, MYSQL_ROOT_PASSWORD, and JWT_SECRET
docker compose build
docker compose up -d
docker compose ps
```
See [`DOCKER_GUIDE.md`](DOCKER_GUIDE.md) for logs, persistence details, and teardown commands.

## Demo Login Instructions
1. Open the Role Selection page (`index.html`).
2. Select **Student**, **Teacher**, or **Admin**.
3. Click the single **Quick Demo Login** card on the login page to autofill credentials, then click **Login**:

| Role | User ID | Password |
|---|---|---|
| Student | `STU001` | `Student@123` |
| Teacher | `TCH001` | `Teacher@123` |
| Admin | `ADM001` | `Admin@123` |

## Screenshots
- *Role Selection Page*: `[Screenshot Placeholder — Light University Portal Welcome Page]`
- *Student Dashboard*: `[Screenshot Placeholder — Subject Cards, Interactive 5-Star Form & History]`
- *Teacher Dashboard*: `[Screenshot Placeholder — Faculty Analytics Charts & Anonymous Reviews]`
- *Admin Dashboard*: `[Screenshot Placeholder — Institution KPIs, CRUD Tables & Department Reports]`

## Cloud & Production Deployment
For cloud hosting (Vercel/Netlify static frontend + Render Docker backend + Managed MySQL 8.0) or self-hosted production Docker Compose (`docker-compose.prod.yml`), see [`DEPLOYMENT_GUIDE.md`](DEPLOYMENT_GUIDE.md):
```bash
# 1. Apply schema & least-privilege MySQL user on your production database
#    (StudentFeedbackSystem/database/schema.sql + StudentFeedbackSystem/database/prod-setup.sql)

# 2. Run production Docker stack on a VPS (with SPRING_PROFILES_ACTIVE=prod, demo seeding disabled)
cp .env.prod.example .env.prod
docker compose --env-file .env.prod -f docker-compose.prod.yml up -d --build
```

## Future Enhancements
- Automated email reminders to students for pending evaluations before cycle deadlines.
- Multi-cycle comparison charts and PDF export on the backend.
- Flyway/Liquibase automated database migrations for zero-downtime schema evolution.
