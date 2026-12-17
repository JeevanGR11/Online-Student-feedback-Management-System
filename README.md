# Online Student Feedback Management System

A full-stack, light-themed university portal enabling students to submit structured, anonymous course and faculty evaluations, teachers to review subject-wise analytics and trends, and administrators to manage academic operations—integrated with **Git/GitHub**, **Maven**, **JUnit 5**, **Jenkins CI/CD**, **Docker**, **Docker Compose**, and **Cloud Deployment** configurations.

---

## Project Overview & Objectives
Traditional paper evaluations and ad-hoc surveys suffer from manual aggregation delays, duplicate entries, weak role governance, and student privacy concerns. This platform solves these issues by providing:
- Clean, responsive, strictly light-themed UIs for **Students**, **Teachers**, and **Administrators**.
- **Spring Security + BCrypt + HMAC-SHA256 JWT** server-side authentication and role-based access control.
- **Once-per-cycle feedback submission** enforced in both Java services and MySQL unique constraints, with **server-side anonymity masking** for teacher-facing views.
- Real-time KPIs, interactive Chart.js analytics, and CSV report exports calculated directly from stored data.
- Reproducible build, test, CI/CD, containerization, and cloud deployment pipelines.

---

## Main Features
- **Role Selection & Independent Logins**: Dedicated login flows for Student, Teacher, and Admin with show/hide password toggles and single Quick Demo Login autofill cards (never auto-submitting).
- **Student Dashboard**: KPIs (`Total Subjects`, `Pending Feedback`, `Submitted Feedback`, `Average Submitted Rating`), notification bell, My Subjects cards, interactive 5-star evaluation form (Teaching Quality, Communication Skills, Subject Knowledge, Classroom Interaction, Overall Satisfaction + Comments + Anonymous toggle), Feedback History, and Student Profile.
- **Teacher Dashboard (Read-Only)**: KPIs (`Total Assigned Subjects`, `Total Feedback Received`, `Average Rating`, `Student Satisfaction %`), My Subjects summary, Chart.js Bar & Radar analytics, masked Student Reviews with subject/cycle filters, and CSV/print Performance Reports.
- **Admin Dashboard**: Global search, notifications, full CRUD for Students, Teachers, Departments, and Subjects, duplicate-safe Teacher-Subject Assignments, All Feedback with 4-way filters & anonymous protection, 6 Chart.js analytics charts, date-filtered CSV reports, and Settings.

---

## Technologies Used
- **Frontend**: HTML5, CSS3 (white, sky blue, pastel teal/aqua, lavender), Bootstrap 5.3.3, Bootstrap Icons, Chart.js 4.4.4, Vanilla ES6+ JavaScript
- **Backend**: Java 17+, Spring Boot 3.1.5 (Web, Data JPA, Security, Validation, DevTools), HMAC-SHA256 JWT, BCrypt
- **Database**: MySQL 8.0 (`student_feedback_db`, 9 normalized tables) & H2 2.2.224 (MySQL-mode for automated tests)
- **DevOps & Cloud**: Apache Maven 3.9+, JUnit 5 + MockMvc + `TestRestTemplate`, Git & GitHub, Jenkins 10-stage Declarative Pipeline, Nginx `1.27-alpine`, Docker, Docker Compose (`docker-compose.yml` & `docker-compose.prod.yml`), Vercel/Netlify/Render templates

---

## System Architecture
```text
Browser (Bootstrap 5 + Chart.js + js/api.js)
        │  HTTPS / REST JSON + Bearer JWT
        ▼
Nginx Container (nginx:1.27-alpine :80)  [or Static Cloud: Vercel/Netlify -> /api/*]
        │  Proxies /api/*
        ▼
Spring Boot 3 REST API (com.studentfeedback :8080)
  ├── SecurityConfig + JwtAuthFilter (BCrypt + Stateless JWT + RBAC)
  ├── Controllers (Auth, Student, Teacher, Admin, Department, Subject, Assignment, Feedback, Health)
  ├── Services (Cycle uniqueness, assignment checks, anonymity masking, analytics)
  └── Spring Data JPA / Hibernate (9 entities & repositories)
        │  JDBC (MySQL Connector/J)
        ▼
MySQL 8.0 (student_feedback_db :3306 · Persistent Volume: sfms_mysql_data)
```

---

## Screenshots (Live Application Captures)

### Role Selection & Student Login
![Role Selection Page](StudentFeedbackSystem/documentation/screenshots/01_role_selection.png)
![Student Login Page](StudentFeedbackSystem/documentation/screenshots/02_student_login.png)

### Student, Teacher & Admin Dashboards
![Student Dashboard](StudentFeedbackSystem/documentation/screenshots/03_student_dashboard.png)
![Teacher Dashboard](StudentFeedbackSystem/documentation/screenshots/04_teacher_dashboard.png)
![Admin Dashboard](StudentFeedbackSystem/documentation/screenshots/05_admin_dashboard.png)

---

## Folder Structure
```text
.
├── .env.example                                   # Dev Docker Compose env template
├── .env.prod.example                              # Production Docker Compose env template
├── .gitignore                                     # Excludes target/, dist/, .env*, local configs
├── DEPLOYMENT_GUIDE.md                            # Phase 11 Cloud & Prod deployment guide
├── DOCKER_GUIDE.md                                # Phase 10 Docker & Compose operations guide
├── GIT_GUIDE.md                                   # Phase 8 Git & GitHub workflow guide
├── JENKINS_CICD_GUIDE.md                          # Phase 9 Jenkins installation & pipeline guide
├── Jenkinsfile                                    # 10-stage CI/CD + gated deploy pipeline
├── README.md                                      # Main project documentation
├── docker-compose.yml                             # 3-container dev/demo stack (frontend, backend, mysql)
├── docker-compose.prod.yml                        # 3-container production stack (SPRING_PROFILES_ACTIVE=prod)
└── StudentFeedbackSystem/
    ├── frontend/
    │   ├── Dockerfile                             # Nginx Alpine image (strips DEV_ONLY localhost)
    │   ├── build-prod.sh                          # Static cloud prod build -> dist/
    │   ├── netlify.toml / vercel.json             # Netlify & Vercel deployment configs
    │   ├── nginx.conf                             # Static serving + /api/* reverse proxy
    │   ├── index.html                             # Role selection page
    │   ├── css/styles.css                         # Light-only portal stylesheet
    │   ├── js/                                    # env-config.js, config.js, api.js, ui.js, controllers
    │   └── pages/                                 # Login & Dashboard HTML pages
    ├── backend/
    │   ├── Dockerfile                             # Multi-stage Maven + non-root Java 17 JRE image
    │   ├── pom.xml                                # Spring Boot 3.1.5, Java 17, JUnit 5, MySQL, H2
    │   ├── README.md                              # Backend API & Postman guide
    │   └── src/
    │       ├── main/java/com/studentfeedback/     # Controllers, Services, Repositories, Entities, Config, DTOs
    │       ├── main/resources/                    # application.properties, -docker, -prod
    │       └── test/java/com/studentfeedback/     # LiveWebServerIntegrationTest & StudentFeedbackIntegrationTest
    ├── database/
    │   ├── schema.sql                             # MySQL 8.0 DDL (9 tables + constraints)
    │   ├── seed.sql                               # Reference department SQL seed
    │   ├── prod-setup.sql                         # Least-privilege MySQL user & prod admin template
    │   └── DATABASE_DESIGN.md                     # ER diagram & schema documentation
    ├── devops/                                    # Mirror devops configs (.env.example, Jenkinsfile, compose)
    └── documentation/
        ├── ARCHITECTURE.md                        # System architecture & REST API catalog
        ├── TECHNICAL_DIAGRAMS.md                  # 9 UML, DFD, ER, Sequence, Activity, Jenkins & Docker diagrams
        ├── PROJECT_REPORT.md                      # 35-section academic project report
        ├── Student_Feedback_System_Presentation.pptx  # 15-slide light-themed PPTX presentation
        ├── PRESENTATION_SLIDES.md                 # Slide-by-slide outline
        ├── VIVA_QUESTIONS.md                      # 55 oral evaluation questions & answers
        ├── DEMONSTRATION_GUIDE.md                 # 15-step live demonstration script
        ├── FINAL_PROJECT_CHECKLIST.md             # Honest build, test, and readiness status
        └── screenshots/                           # 5 captured PNGs from live application
```

---

## Installation & Run Instructions

### Prerequisites
- **Java**: JDK 17 or newer · **Maven**: 3.9+ · **Database**: MySQL 8.0 · **Git**: 2.40+
- **Optional (CI/CD & Containers)**: Jenkins LTS, Docker Desktop / Engine + Compose v2

### 1. Local Backend + MySQL Run
1. Start MySQL 8.0 (`Start-Service MySQL80` on Windows) and create the database (`CREATE DATABASE IF NOT EXISTS student_feedback_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`).
2. Set environment variables in VS Code PowerShell and run tests + Spring Boot:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-26.0.2"
   $env:DB_HOST = "localhost"
   $env:DB_PORT = "3306"
   $env:DB_NAME = "student_feedback_db"
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "<YOUR_MYSQL_PASSWORD>"
   $env:JWT_SECRET = "<CHANGE_TO_RANDOM_32_PLUS_CHAR_SECRET>"

   cd StudentFeedbackSystem\backend
   mvn clean test
   mvn spring-boot:run
   ```
3. Open `http://localhost:8080/index.html` (or serve `StudentFeedbackSystem/frontend` separately via VS Code Live Server / `python -m http.server 8000` while the backend runs on `8080`).

### Demo Credentials (Non-Production Profiles)
| Role | User ID | Password |
|---|---|---|
| Student | `STU001` | `Student@123` |
| Teacher | `TCH001` | `Teacher@123` |
| Admin | `ADM001` | `Admin@123` |

---

## DevOps & Cloud Guides
- **Git & GitHub Setup**: [`GIT_GUIDE.md`](GIT_GUIDE.md) (`git init`, staging, `.gitignore`, safe push commands to `main`).
- **Jenkins CI/CD Pipeline**: [`JENKINS_CICD_GUIDE.md`](JENKINS_CICD_GUIDE.md) (Windows setup at `http://localhost:8080`, `JDK-17`/`Maven-3.9` tools, GitHub credentials/webhooks, 10-stage [`Jenkinsfile`](Jenkinsfile)).
- **Docker & Docker Compose**: [`DOCKER_GUIDE.md`](DOCKER_GUIDE.md) (`docker compose build`, `up -d`, `ps`, `logs -f`, `down`, and destructive `down -v`).
- **Cloud & Production Deployment**: [`DEPLOYMENT_GUIDE.md`](DEPLOYMENT_GUIDE.md) (Vercel/Netlify + Render Docker + Managed MySQL 8.0 + [`docker-compose.prod.yml`](docker-compose.prod.yml)).

---

## Academic Documentation
- **Full 35-Section Project Report**: [`StudentFeedbackSystem/documentation/PROJECT_REPORT.md`](StudentFeedbackSystem/documentation/PROJECT_REPORT.md)
- **9 Technical Diagrams**: [`StudentFeedbackSystem/documentation/TECHNICAL_DIAGRAMS.md`](StudentFeedbackSystem/documentation/TECHNICAL_DIAGRAMS.md)
- **PowerPoint Presentation (15 Slides)**: [`StudentFeedbackSystem/documentation/Student_Feedback_System_Presentation.pptx`](StudentFeedbackSystem/documentation/Student_Feedback_System_Presentation.pptx)
- **Viva Questions (55 Q&As)**: [`StudentFeedbackSystem/documentation/VIVA_QUESTIONS.md`](StudentFeedbackSystem/documentation/VIVA_QUESTIONS.md)
- **Live Demo Script**: [`StudentFeedbackSystem/documentation/DEMONSTRATION_GUIDE.md`](StudentFeedbackSystem/documentation/DEMONSTRATION_GUIDE.md)
- **Quality Audit Checklist**: [`StudentFeedbackSystem/documentation/FINAL_PROJECT_CHECKLIST.md`](StudentFeedbackSystem/documentation/FINAL_PROJECT_CHECKLIST.md)
