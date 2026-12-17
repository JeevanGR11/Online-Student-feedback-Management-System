# Project Demonstration Script — Online Student Feedback Management System

Step-by-step live evaluation walkthrough for presenting the working application and DevOps pipeline in 10–15 minutes.

---

## Pre-Demo Preparation (2 Minutes Before Evaluation)
Open two VS Code PowerShell terminals in `c:\Users\Admin\OneDrive\Documents\Desktop\DEVOPS`:
- **Terminal 1 (Backend)**: Ensure MySQL 8.0 is running (`Start-Service MySQL80`), set `$env:DB_PASSWORD` / `$env:JWT_SECRET`, and run Spring Boot (`mvn spring-boot:run` inside `StudentFeedbackSystem\backend`) **or** run with H2 test profile if MySQL is not started locally.
- **Browser Tab**: Open `http://localhost:8080/index.html`.
- **Editor Tab**: Have `Jenkinsfile`, `docker-compose.yml`, `docker-compose.prod.yml`, `StudentFeedbackSystem/backend/Dockerfile`, and `StudentFeedbackSystem/frontend/Dockerfile` ready in VS Code.

---

## Step-by-Step Demonstration Flow

### 1. Introduce the Project
*Say:* "Our DevOps mini project is the **Online Student Feedback Management System**, a full-stack university portal built with HTML5/Bootstrap 5/Chart.js on the frontend, Java 17 and Spring Boot 3 on the backend, MySQL 8.0 for persistence, and Maven, JUnit 5, Git/GitHub, Jenkins, and Docker for DevOps automation."

### 2. Explain the Problem
*Say:* "Manual paper evaluations delay reports, fail to stop duplicate entries cleanly, and risk exposing student identities. Furthermore, without automated testing, CI pipelines, and Docker containers, deployment is inconsistent across machines."

### 3. Show the Role Selection Page
- Show `http://localhost:8080/index.html` (`01_role_selection.png`).
- Point out the clean light pastel design and **exactly three role cards**: **Student**, **Teacher**, and **Admin**.

### 4. Login as Student
- Click **Continue as Student** (`pages/student-login.html`).
- Point out the User ID field, Password show/hide toggle, Back button, and single **Student (demo)** Quick Demo Login card.
- Click the demo card to **autofill** (`STU001` / `Student@123` — note it does not auto-login), then click **Login**.

### 5. Submit Feedback (and Verify Duplicate Blocking)
- On `student-dashboard.html`, show the 4 live KPIs (`Total Subjects`, `Pending Feedback`, `Submitted Feedback`, `Average Submitted Rating`) and subject table.
- Click **Give Feedback** for a pending subject (e.g., `CS301 — Software Engineering`), select 1–5 star ratings across all 5 criteria, enter a comment, keep **Anonymous Feedback** checked, and click **Submit Feedback**.
- Confirm KPIs update immediately and the record moves to **Feedback History**.
- Re-attempt submitting feedback for the same teacher/subject/cycle to demonstrate `409 Conflict` duplicate prevention, then click **Logout**.

### 6. Login as Teacher
- Navigate to **Teacher Login** (`pages/teacher-login.html`), click **Teacher (demo)** (`TCH001` / `Teacher@123`), and click **Login**.

### 7. Show Received Feedback & Anonymity
- On `teacher-dashboard.html`, show updated `Total Feedback Received`, `Average Rating`, `Student Satisfaction %`, and the Chart.js **Quick Criteria Summary** / **Feedback Analysis** charts.
- Open **Student Reviews** and highlight that the newly submitted feedback appears immediately—**without displaying `STU001` or Ananya Sharma's identity**—and has no edit or delete buttons (read-only). Show CSV export in **Performance Reports**, then click **Logout**.

### 8. Login as Admin
- Navigate to **Admin Login** (`pages/admin-login.html`), click **Admin (demo)** (`ADM001` / `Admin@123`), and click **Login**.

### 9. Show Analytics and Management
- Show updated `Total Feedback Submissions` KPI and recent activity.
- Briefly open **Manage Students** / **Assign Subjects** (showing search, add/edit/delete modals, and duplicate assignment prevention), **All Feedback** (4-way filters & CSV export), and **Analytics** (6 Chart.js graphs).

### 10. Demonstrate MySQL Data Storage & Automated Tests
- In VS Code Terminal, show MySQL persistence (or run the 8-test suite):
  ```sql
  USE student_feedback_db;
  SHOW TABLES;
  SELECT id, subject_id, teacher_id, overall_rating, anonymous, evaluation_cycle FROM feedback;
  ```
- Run `mvn test` in `StudentFeedbackSystem\backend` to show all **8 JUnit 5 integration tests** passing.

### 11. Show Git & GitHub Repository
- Run `git log --oneline -n 5` and `git status` in Terminal 2 to show structured commits and show `.gitignore` excluding `.env`, `.env.prod`, `application-local.properties`, and `target/`.

### 12. Show Jenkins CI/CD Pipeline
- Open [`Jenkinsfile`](../../Jenkinsfile) and explain all 10 stages (`Checkout -> Environment Check -> Build -> Test -> Package -> Archive -> Docker Image Build -> Deployment Config Validation -> Deploy (gated) -> Report`), noting H2 isolated testing and `DEPLOY_TO_PROD` manual approval. *(Note honestly if Jenkins is not installed locally that the pipeline is verified statically and ready for a Jenkins controller.)*

### 13. Show Docker & Nginx Architecture
- Open [`StudentFeedbackSystem/backend/Dockerfile`](../backend/Dockerfile), [`StudentFeedbackSystem/frontend/Dockerfile`](../frontend/Dockerfile), [`nginx.conf`](../frontend/nginx.conf), [`docker-compose.yml`](../../docker-compose.yml), and [`docker-compose.prod.yml`](../../docker-compose.prod.yml).
- Explain multi-stage backend image (`appuser`), Nginx serving static files and proxying `/api/*` to `http://backend:8080`, internal service DNS (`mysql:3306`), healthchecks, and `sfms_mysql_data` volume persistence (`down` vs `down -v`). *(Run `docker compose ps` / `docker compose up -d` if presenting on a machine with Docker installed; otherwise explain cleanly via `DOCKER_GUIDE.md`.)*

### 14. Explain System Architecture & Cloud Readiness
- Open [`TECHNICAL_DIAGRAMS.md`](TECHNICAL_DIAGRAMS.md) (System Architecture, ER Diagram, Feedback Sequence) and [`DEPLOYMENT_GUIDE.md`](../../DEPLOYMENT_GUIDE.md) (Vercel/Netlify + Render Docker + Managed MySQL + `@Profile("!prod")`).

### 15. Conclude the Demonstration
*Say:* "This completes our demonstration of the Online Student Feedback Management System—combining a responsive, role-secured Spring Boot & MySQL application with automated testing, Jenkins CI/CD, Docker containerization, and production deployment readiness. Thank you, I am ready for questions."
