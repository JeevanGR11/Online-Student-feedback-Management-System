# Viva Questions & Answers — Online Student Feedback Management System

Over 55 concise, easy-to-explain questions and answers tailored for CSE DevOps mini-project evaluation.

---

## A. Project Introduction & Problem Statement

**1. What is your project title and objective?**  
Our project is the **Online Student Feedback Management System**, a full-stack web platform and DevOps pipeline where students submit structured 1–5 star ratings and comments for assigned teachers/subjects, teachers view read-only analytics and anonymous feedback, and administrators manage users, courses, assignments, and reports.

**2. What problems in the existing manual system does this project solve?**  
Paper forms and scattered Google Forms cause slow manual aggregation, duplicate submissions, lack of role-based access control, fear of student identity exposure, and "works on my machine" deployment problems.

**3. Why did you choose a strictly light color palette for the UI?**  
Academic portals prioritize high legibility and a clean institutional look. Using white backgrounds with sky blue, pastel teal, and lavender accents keeps dashboards scannable during classroom and evaluation use.

**4. Who are the three user roles in the system?**  
**Student** (`STU001`), **Teacher** (`TCH001`), and **Admin** (`ADM001`), each isolated with dedicated login pages, dashboards, and backend `@PreAuthorize` / `SecurityConfig` routes.

**5. Why do login pages display only one Quick Demo Login card instead of a real auto-login bypass?**  
Clicking the single demo card only autofills the User ID and Password fields for evaluator convenience—it never skips the `POST /api/auth/login` Spring Security + BCrypt authentication check.

---

## B. Student, Teacher & Admin Modules

**6. What can a Student do on the Student Dashboard?**  
Students view KPI counts (`Total Subjects`, `Pending Feedback`, `Submitted Feedback`, `Average Submitted Rating`), inspect assigned courses and teachers, submit 1–5 ratings across 5 criteria plus written comments (with an anonymous option), view feedback history, and view their profile.

**7. What five rating categories are evaluated in the feedback form?**  
1. Teaching Quality, 2. Communication Skills, 3. Subject Knowledge, 4. Classroom Interaction, and 5. Overall Satisfaction—each validated between `1` and `5`.

**8. How do you prevent a student from submitting feedback twice for the same course?**  
Both `FeedbackService` in Java and a SQL composite unique constraint `uq_student_teacher_subject_cycle (student_id, teacher_id, subject_id, evaluation_cycle)` in MySQL block duplicate submissions and return HTTP `409 Conflict`.

**9. Can a student rate a subject or teacher from another department?**  
No. `FeedbackService` checks that the subject belongs to the student's department and has an active `SubjectAssignment` for that teacher and cycle; otherwise it throws `BadRequestException` (`400 Bad Request`).

**10. What privileges does a Teacher have on the Teacher Dashboard?**  
Teachers have **read-only** access to their assigned subjects, average ratings, satisfaction percentage, Bar & Radar criteria charts, monthly trends, CSV report export, and masked anonymous comments. Teachers cannot edit or delete feedback, nor view other teachers' feedback.

**11. What management operations can an Admin perform?**  
Admin has full CRUD for Students, Teachers, Departments, and Subjects, creates/removes Teacher-Subject Assignments (preventing duplicates), filters/exports/deletes All Feedback, views 6 Chart.js institution analytics charts, updates admin password, and checks system info.

**12. How do all three dashboards stay synchronized?**  
All three dashboards call Spring Boot REST APIs backed by the same `student_feedback_db` MySQL tables, so any new submission immediately updates Student history/counts, Teacher ratings/charts, and Admin KPIs.

---

## C. Java, Spring Boot & REST API

**13. Why did you choose Java 17 and Spring Boot 3.1.5 for the backend?**  
Java 17 is an LTS release required by Spring Boot 3. Spring Boot provides embedded Tomcat, auto-configuration, Spring Data JPA, Jakarta Validation, and Spring Security with minimal boilerplate.

**14. Explain the layered architecture of your Spring Boot backend.**  
Requests flow through **Security Filter (`JwtAuthFilter`) -> Controller (`*Controller`) -> Service (`*Service`) -> Repository (`*Repository`) -> Database (MySQL/H2)**, using **DTOs** (`dto/`) for request/response payloads and **GlobalExceptionHandler** (`exception/`) for uniform JSON errors.

**15. What is a REST API, and which HTTP methods do you use?**  
REST (Representational State Transfer) exposes resources over stateless HTTP JSON endpoints: `GET` to read (`GET /api/teacher/dashboard`), `POST` to create/login (`POST /api/feedback`), `PUT` to update (`PUT /api/students/{id}`), and `DELETE` to remove (`DELETE /api/assignments/{id}`).

**16. How does `GlobalExceptionHandler` improve error handling?**  
Annotated with `@RestControllerAdvice`, it catches `MethodArgumentNotValidException` (`400`), `BadCredentialsException` (`401`), `AccessDeniedException` (`403`), `ResourceNotFoundException` (`404`), `ConflictException` (`409`), and unexpected exceptions (`500` with sanitized message so stack traces never leak).

**17. What is Jakarta Bean Validation (`@Valid`)?**  
Using annotations like `@NotBlank`, `@Email`, `@Min(1)`, `@Max(5)` on request DTOs triggers automatic validation in controllers before business logic runs.

**18. Why do you use DTOs instead of returning JPA Entities directly from controllers?**  
DTOs prevent exposing sensitive fields like `passwordHash`, avoid infinite JSON recursion in bidirectional JPA relationships, and let us mask student details cleanly for anonymous feedback.

**19. What is the purpose of `/api/health`?**  
`HealthController` provides a lightweight public `GET /api/health` probe returning `{"status":"UP",...}` used by Docker `HEALTHCHECK` and cloud load balancers like Render.

**20. How is Cross-Origin Resource Sharing (CORS) handled?**  
`SecurityConfig.corsConfigurationSource()` configures allowed origins from `app.cors.allowed-origins` (`CORS_ALLOWED_ORIGINS`), while Nginx reverse proxy and Vercel/Netlify `/api/*` rewrites also provide same-origin routing in Docker/cloud.

---

## D. MySQL, JPA & Hibernate

**21. What is JPA and how does Hibernate relate to it?**  
**JPA** (Jakarta Persistence API) is the Java specification for Object-Relational Mapping (`@Entity`, `@ManyToOne`, `@JoinColumn`), and **Hibernate** is the default ORM implementation in Spring Boot that translates entity operations into SQL for MySQL.

**22. What is Spring Data JPA?**  
It eliminates repetitive DAO boilerplate by letting repository interfaces extend `JpaRepository<Entity, Long>` and generating SQL queries automatically from method names like `findByCycleCodeIgnoreCase`.

**23. How many tables exist in `student_feedback_db`?**  
Nine tables: `evaluation_cycles`, `departments`, `users`, `admins`, `students`, `teachers`, `subjects`, `subject_assignments`, and `feedback`.

**24. How do `schema.sql` and `DataInitializer.java` avoid duplicate demo records across restarts?**  
`schema.sql` uses `CREATE TABLE IF NOT EXISTS`, `seed.sql` uses `INSERT IGNORE`, and `DataInitializer` checks repositories (`findByUserIdIgnoreCase`, `feedbackRepository.count() == 0`) before inserting demo data—and is disabled in production via `@Profile("!prod")`.

**25. Why do we use `ddl-auto=validate` in `application-prod.properties` instead of `update` or `create-drop`?**  
In production, `validate` ensures Hibernate verifies tables match entities without accidentally altering or dropping live student data.

**26. Why is `application-test.properties` configured with H2 in `MODE=MySQL`?**  
So automated JUnit 5 tests in Jenkins/Maven run cleanly in memory with MySQL SQL compatibility without needing a live MySQL server during CI builds.

---

## E. Git, GitHub & Version Control

**27. What is Version Control, and why use Git and GitHub?**  
Version control tracks every code change, enables branching/rollback, and supports team collaboration. Git is the distributed VCS locally, and GitHub hosts the remote repository integrated with Jenkins webhooks.

**28. Explain `git init`, `git add`, `git commit`, and `git push`.**  
`git init` initializes a local `.git` repository, `git add` stages modified files, `git commit` records a snapshot with a message, and `git push` uploads local commits to the GitHub remote (`origin main`).

**29. What is the difference between `git fetch` and `git pull`?**  
`git fetch` downloads remote changes without merging them into your working branch; `git pull` fetches and immediately merges (or rebases) them into your current branch.

**30. Why is `.gitignore` critical for security?**  
`.gitignore` prevents build outputs (`target/`, `dist/`) and sensitive files (`.env`, `.env.prod`, `application-local.properties`) from ever being committed or pushed to GitHub.

**31. What does `.env.example` / `.env.prod.example` do?**  
It documents required variable names (`DB_PASSWORD`, `JWT_SECRET`, etc.) in Git using safe placeholders so developers know what to populate locally without exposing real secrets.

---

## F. CI/CD, Jenkins, Maven & JUnit

**32. What is CI/CD?**  
**Continuous Integration (CI)** automatically compiles code and runs tests on every commit (`Checkout -> Build -> Test`). **Continuous Delivery (CD)** packages artifacts/Docker images (`Package -> Docker Build -> Validation`) and deploys safely through gated approvals.

**33. Explain Jenkins architecture (Controller and Agent).**  
The **Jenkins Controller** hosts the web UI (`http://localhost:8080`), schedules jobs, stores credentials, and reads the `Jenkinsfile`. **Agents** (or the controller workspace in `agent any`) execute build steps like Maven and Docker commands.

**34. What is a Declarative `Jenkinsfile`?**  
A `Jenkinsfile` stores the pipeline definition as code in Git using structured blocks (`pipeline`, `agent`, `tools`, `environment`, `stages`, `post`), making CI reproducible and versioned alongside source code.

**35. Walk through the stages in your project's `Jenkinsfile`.**  
`Checkout` -> `Environment Check` -> `Build` (`mvn clean test-compile`) -> `Test` (`mvn test` + JUnit XML) -> `Package` (Spring Boot JAR) -> `Archive` -> `Docker Image Build` -> `Deployment Config Validation` -> `Deploy` (gated by `DEPLOY_TO_PROD=true` + approval) -> `Report`.

**36. How do GitHub and Jenkins trigger builds automatically?**  
Via a **GitHub Webhook** calling `http://<JENKINS_HOST>/github-webhook/` on push events, or locally via Jenkins **Poll SCM** (`H/5 * * * *`).

**37. What happens if one JUnit test fails inside Jenkins?**  
Maven `test` exits non-zero, `post { always { junit ... } }` still publishes the XML failure report for debugging, and Jenkins marks the build **FAILURE**, skipping `Package` and `Deploy`.

**38. What is Maven and what does `pom.xml` contain?**  
Apache Maven is a Java build and dependency management tool. `pom.xml` defines coordinates (`com.studentfeedback:student-feedback-system:1.0.0`), parent (`spring-boot-starter-parent:3.1.5`), Java 17 target, dependencies, and plugins (`spring-boot-maven-plugin`, `maven-surefire-plugin`).

**39. Explain the difference between `mvn clean test` and `mvn clean package`.**  
`mvn clean test` deletes `target/`, compiles main and test sources, and runs JUnit tests. `mvn clean package` additionally packages the executable fat JAR (`student-feedback-system-1.0.0.jar`).

**40. What is JUnit 5 and what does your test suite verify?**  
JUnit 5 is the unit/integration testing framework. Our 8 integration tests (`LiveWebServerIntegrationTest` and `StudentFeedbackIntegrationTest`) verify static pages, logins, RBAC (`403`), duplicate rejection (`409`), unassigned course rejection (`400`), rating validation (`1..5`), admin CRUD/analytics, and anonymous privacy masking.

**41. How does your Jenkins `Deploy` stage avoid accidental public deployments?**  
It uses a `when` guard requiring `branch 'main'` and explicit parameter `DEPLOY_TO_PROD == true`, followed by an interactive `input` approval prompt and a Jenkins-stored Secret credential (`deploy-hook-url`).

---

## G. Docker, Dockerfile, Compose & Containerization

**42. What is containerization, and how does Docker differ from a Virtual Machine?**  
A VM virtualizes hardware and boots a full guest OS; a Docker container packages an application and its libraries sharing the host OS kernel, making startup faster and images much smaller.

**43. What is a `Dockerfile`?**  
A text recipe specifying base images and commands (`FROM`, `WORKDIR`, `COPY`, `RUN`, `EXPOSE`, `ENTRYPOINT`) to build a repeatable Docker image.

**44. Why does your backend `Dockerfile` use a multi-stage build?**  
Stage 1 (`maven:3.9.9-eclipse-temurin-17`) compiles and packages the JAR; Stage 2 (`eclipse-temurin:17-jre-alpine`) copies only `app.jar` without Maven or JDK compilers, keeping the runtime image small and running as non-root `appuser`.

**45. Why does your frontend use Nginx in Docker instead of Node.js?**  
Because the frontend is static HTML5, CSS3, Bootstrap, and Vanilla JavaScript—not a Node server. `nginx:1.27-alpine` serves static files quickly on port `80` and proxies `/api/*` to `http://backend:8080`.

**46. What is Docker Compose, and what services are in your `docker-compose.yml`?**  
Docker Compose orchestrates multi-container stacks from one YAML file. Ours defines `mysql`, `backend`, and `frontend` connected on internal bridge network `sfms-network`.

**47. Why does the backend JDBC URL use `mysql:3306` instead of `localhost:3306` inside Docker?**  
Inside a container, `localhost` refers to the backend container itself, not the MySQL container. Docker Compose provides internal DNS resolving service name `mysql` to the MySQL container's IP.

**48. What is the difference between `docker compose down` and `docker compose down -v`?**  
`docker compose down` stops and removes containers/networks while keeping the `sfms_mysql_data` volume intact. Adding `-v` removes named volumes too, **permanently deleting all stored MySQL data**.

---

## H. Security, Anonymity, Cloud Deployment & Testing

**49. How are passwords secured in the database?**  
Passwords are never stored in plain text or returned in API JSON; `BCryptPasswordEncoder` hashes every password with a salt before storing it in `users.password_hash`.

**50. How does stateless JWT authentication work in your app?**  
On login, `JwtService` signs a JSON Web Token containing `sub` (`userId`), `role`, `iat`, and `exp` using HMAC-SHA256. Each subsequent request sends `Authorization: Bearer <token>`, which `JwtAuthFilter` validates on every call.

**51. How do you guarantee anonymous feedback privacy while blocking duplicates?**  
The `feedback` table stores `student_id` to enforce `UNIQUE (student_id, teacher_id, subject_id, evaluation_cycle)`, while `FeedbackService` omits/masks student name and ID (`"Anonymous Student"`) in teacher-facing and normal feedback DTOs.

**52. Why do you separate `docker-compose.yml` and `docker-compose.prod.yml`?**  
Development compose mounts `seed.sql` and enables demo data (`DataInitializer`), whereas `docker-compose.prod.yml` uses `SPRING_PROFILES_ACTIVE=prod`, omits `seed.sql`, sets `JPA_DDL_AUTO=validate`, adds log rotation, and enforces HTTPS CORS origins.

**53. What cloud hosting stack do you recommend and what are its free-tier limits?**  
Static frontend on **Vercel/Netlify** (free Hobby tier for personal use, automatic HTTPS), backend Docker container on **Render** (free tier sleeps after 15 min inactivity), and **Managed MySQL 8.0** (e.g., Aiven free limited tier or DigitalOcean/AWS RDS paid plans, since Render has PostgreSQL rather than MySQL).

**54. How are localhost URLs removed from production frontend builds?**  
`build-prod.sh` (and `frontend/Dockerfile` via `sed`) removes the `// DEV_ONLY_START .. // DEV_ONLY_END` block from `config.js` and injects the production URL into `env-config.js`.

**55. How does `depends_on` with `condition: service_healthy` prevent startup crashes?**  
It forces Docker Compose to wait until MySQL passes `mysqladmin ping` before starting Spring Boot, and wait until Spring Boot passes `/api/health` before starting Nginx.
