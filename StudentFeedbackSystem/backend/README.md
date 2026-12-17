# Backend — Online Student Feedback Management System

Java 17+ / Spring Boot 3 REST API powering authentication, role-based access control (`STUDENT`, `TEACHER`, `ADMIN`), feedback collection, anonymous teacher analytics, and institution administration.

## Requirements
- **Java**: JDK 17 or newer (tested on JDK 26 targeting `--release 17`)
- **Build Tool**: Apache Maven 3.9+
- **Database**: MySQL 8.0 (production/local) & H2 in-memory MySQL-mode (`test` profile for automated JUnit 5 runs)

## Project Structure
```text
backend/
├── src/main/java/com/studentfeedback/
│   ├── StudentFeedbackApplication.java
│   ├── config/          # SecurityConfig, JwtService, JwtAuthFilter, DataInitializer
│   ├── controller/      # Auth, Student, Teacher, Department, Subject, Assignment, Feedback, Admin, Health
│   ├── dto/             # Validated request/response records
│   ├── entity/          # Admin, Student, Teacher, Department, Subject, SubjectAssignment, Feedback, User
│   ├── exception/       # GlobalExceptionHandler & custom HTTP exceptions
│   ├── repository/      # Spring Data JPA repositories
│   └── service/         # AuthService, StudentService, TeacherService, AdminService, FeedbackService
├── src/main/resources/
│   └── application.properties
└── pom.xml
```

## Database Configuration (`src/main/resources/application.properties`)
Default configuration connects to MySQL 8.0 via environment variables (with safe local defaults):
- `DB_HOST` (default `localhost`)
- `DB_PORT` (default `3306`)
- `DB_NAME` (default `student_feedback_db`)
- `DB_USERNAME` (default `root`)
- `DB_PASSWORD` (default empty — **set your MySQL password before running against MySQL**)
- `JWT_SECRET` (set a 32+ character secret in production)

## Building & Running in VS Code Terminal
```powershell
cd StudentFeedbackSystem\backend
mvn test
mvn spring-boot:run
```
Or build an executable JAR:
```powershell
mvn clean package
java -jar target\student-feedback-system-1.0.0.jar
```

## Key REST API Endpoints
- **Health**: `GET /api/health`
- **Auth**: `POST /api/auth/login`, `POST /api/auth/register`
- **Students**: `GET /api/students`, `GET /api/students/{id}`, `POST /api/students`, `PUT /api/students/{id}`, `DELETE /api/students/{id}`, `GET /api/student/dashboard`
- **Teachers**: `GET /api/teachers`, `GET /api/teachers/{id}`, `POST /api/teachers`, `PUT /api/teachers/{id}`, `DELETE /api/teachers/{id}`, `GET /api/teacher/dashboard`
- **Departments**: `GET /api/departments`, `POST /api/departments`, `PUT /api/departments/{id}`, `DELETE /api/departments/{id}`
- **Subjects**: `GET /api/subjects`, `POST /api/subjects`, `PUT /api/subjects/{id}`, `DELETE /api/subjects/{id}`
- **Assignments**: `GET /api/assignments`, `POST /api/assignments`, `DELETE /api/assignments/{id}`
- **Feedback**: `POST /api/feedback`, `GET /api/feedback`, `GET /api/feedback/{id}`, `GET /api/feedback/student/{studentId}`, `GET /api/feedback/teacher/{teacherId}`, `GET /api/feedback/subject/{subjectId}`, `GET /api/feedback/analytics`
- **Admin**: `GET /api/admin/dashboard`, `POST /api/admin/change-password`

## Testing with Postman
1. `GET http://localhost:8080/api/health` -> verify `{"status": "UP"}`
2. `POST http://localhost:8080/api/auth/login` with JSON `{"userId":"STU001","password":"Student@123","role":"STUDENT"}` -> copy the returned `token`
3. Set `Authorization: Bearer <token>` and call `GET http://localhost:8080/api/student/dashboard`
4. `POST http://localhost:8080/api/feedback` with a pending `subjectId` and `teacherId` and ratings 1–5
5. Sign in as `TCH001` (`Teacher@123`) and `ADM001` (`Admin@123`) to inspect `GET /api/feedback/analytics` and `GET /api/feedback`
