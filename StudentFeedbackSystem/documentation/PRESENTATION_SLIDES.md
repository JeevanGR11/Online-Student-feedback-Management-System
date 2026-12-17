# Project Presentation Outline (15 Slides)

Companion guide to [`Student_Feedback_System_Presentation.pptx`](Student_Feedback_System_Presentation.pptx) (styled with clean white slide backgrounds, sky-blue, and pastel teal accents).

1. **Title**: Online Student Feedback Management System — Full-Stack & DevOps Stack + Academic Details
2. **Introduction**: Digitalizing university evaluations with privacy, RBAC, and DevOps reliability
3. **Problem Statement**: Paper delays, duplicate submissions, anonymity concerns, environment drift
4. **Objectives**: Light UI, Spring Security + JWT/BCrypt, per-cycle uniqueness, real-time analytics, CI/CD & Docker
5. **Existing vs Proposed System**: Comparison across collection, RBAC, analytics, anonymity, and DevOps automation
6. **Technologies Used**: Frontend (HTML5/CSS3/Bootstrap 5/Chart.js), Backend (Java 17/Spring Boot 3), DB (MySQL 8/H2), DevOps (Maven/Git/Jenkins/Docker)
7. **System Architecture**: 3-tier request/JWT/JDBC flow with live Role Selection portal screenshot
8. **Modules**: Student Portal, Teacher Read-Only Analytics Portal, Admin Control Center
9. **Database Design**: 9 normalized MySQL tables, unique feedback cycle constraint, server-side anonymity masking, `@Profile("!prod")`
10. **DevOps Workflow**: Git/GitHub -> Maven/JUnit -> Jenkins -> Docker Compose -> Cloud Deployment
11. **Jenkins CI/CD**: 10-stage `Jenkinsfile` with H2 tests, JAR archive, Docker image builds, Compose validation, and gated deploy
12. **Docker Integration**: `frontend` (`nginx:1.27-alpine`), `backend` (`eclipse-temurin:17-jre-alpine` non-root), `mysql:8.0` persistent volume
13. **Results & Screenshots**: Live captures of Student Dashboard (`STU001`) and Teacher Dashboard (`TCH001`)
14. **Admin Analytics & Future Enhancements**: Live Admin Control Center (`ADM001`) screenshot + Flyway, SMTP reminders, OAuth2 SSO, multi-cycle PDF export
15. **Conclusion**: 8/8 JUnit tests passing, full-stack & DevOps deliverables summary, Q&A prompt
