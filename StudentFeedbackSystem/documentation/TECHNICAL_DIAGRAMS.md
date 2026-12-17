# Technical Diagrams — Online Student Feedback Management System

All nine architecture, UML, database, DevOps, and containerization diagrams accurately reflect the implemented codebase (`com.studentfeedback`, `frontend/`, `database/`, `Jenkinsfile`, and `docker-compose.yml`).

---

## 1. System Architecture Diagram

```mermaid
flowchart TB
    User["Student / Teacher / Admin Browser\n(HTML5, Bootstrap 5.3, Chart.js 4.4, ES6+ JS)"]

    subgraph Edge["Web & Reverse Proxy Layer"]
        Nginx["Nginx Container (nginx:1.27-alpine)\nPort 80 · Serves Static UI · Proxies /api/*"]
        CloudStatic["Static Cloud Hosting (Vercel / Netlify)\nServes dist/ · HTTPS Rewrites /api/*"]
    end

    subgraph App["Application Tier (Spring Boot 3.1.5 · Java 17 · Port 8080)"]
        Sec["SecurityConfig + JwtAuthFilter\nHMAC-SHA256 JWT + BCrypt + RBAC"]
        Ctrl["REST Controllers\nAuth, Student, Teacher, Admin, Department,\nSubject, Assignment, Feedback, Health"]
        Svc["Service Layer\nAuthService, StudentService, TeacherService,\nFeedbackService, AdminService"]
        Repo["Spring Data JPA / Hibernate Repositories\n(9 JPA Entities & Repositories)"]
    end

    subgraph Data["Persistence Layer"]
        MySQL["MySQL 8.0 (student_feedback_db)\nPort 3306 · Volume: sfms_mysql_data"]
        H2["H2 In-Memory DB (test profile)\nMODE=MySQL for JUnit 5 CI"]
    end

    User -->|HTTPS / HTTP| Nginx
    User -.->|Cloud Alt| CloudStatic
    Nginx -->|/api/*| Sec
    CloudStatic -.->|HTTPS /api/*| Sec
    Sec --> Ctrl --> Svc --> Repo
    Repo -->|JDBC / MySQL Connector/J| MySQL
    Repo -.->|test profile| H2
```

---

## 2. Use Case Diagram

```mermaid
flowchart LR
    Student(["Student (STU001)"])
    Teacher(["Teacher (TCH001)"])
    Admin(["Administrator (ADM001)"])

    subgraph SFMS["Online Student Feedback Management System"]
        UC1["Select Role & Login / Register"]
        UC2["View Enrolled Subjects & Assigned Faculty"]
        UC3["Submit 1–5 Star Feedback & Comments\n(Anonymous or Named)"]
        UC4["View Personal Feedback History"]
        UC5["View Read-Only Subject Analytics & Charts"]
        UC6["View Anonymous Student Reviews\n& Export Performance CSV"]
        UC7["Manage Students, Teachers,\nDepartments & Subjects (CRUD)"]
        UC8["Assign Teachers to Subjects\n(Prevent Duplicates)"]
        UC9["View Institution Analytics, Filter All Feedback,\nDelete Feedback & Export CSV"]
        UC10["Change Password & View System Settings"]
    end

    Student --> UC1
    Student --> UC2
    Student --> UC3
    Student --> UC4

    Teacher --> UC1
    Teacher --> UC5
    Teacher --> UC6

    Admin --> UC1
    Admin --> UC7
    Admin --> UC8
    Admin --> UC9
    Admin --> UC10
```

---

## 3. Data Flow Diagram (DFD Level 0 & Level 1)

### DFD Level 0 (Context Diagram)
```mermaid
flowchart LR
    Student["Student"] -->|"Login Credentials, 1–5 Ratings, Comments, Anonymity Flag"| SFMS(("0.0\nOnline Student Feedback\nManagement System"))
    SFMS -->|"Assigned Subjects, Faculty Info, Feedback History"| Student

    Teacher["Teacher"] -->|"Login Credentials, Filter Criteria"| SFMS
    SFMS -->|"Subject Analytics, Rating Charts, Masked Reviews, CSV Report"| Teacher

    Admin["Administrator"] -->|"Login Credentials, CRUD Records, Subject Assignments"| SFMS
    SFMS -->|"KPI Metrics, Department Charts, Filtered Reports, CSV Export"| Admin
```

### DFD Level 1 (Detailed Process Flow)
```mermaid
flowchart TB
    S["Student"] -->|Credentials| P1["1.0 Authenticate & Issue JWT\n(AuthService + JwtService)"]
    T["Teacher"] -->|Credentials| P1
    A["Admin"] -->|Credentials| P1
    P1 -->|Read User| D1[("D1: users")]

    A -->|"CRUD Departments, Users, Subjects, Assignments"| P2["2.0 Academic & Assignment Management\n(AdminService)"]
    P2 <--> D2[("D2: departments, subjects,\nsubject_assignments")]

    S -->|"Ratings (1–5), Comments, Anonymous Flag"| P3["3.0 Validate & Store Feedback\n(FeedbackService)"]
    P3 -->|Verify Assignment| D2
    P3 -->|"Enforce Unique Constraint & Save"| D3[("D3: feedback")]

    P3 -->|Read Feedback + Mask Student if Anonymous| P4["4.0 Analytics & Report Generation\n(TeacherService / FeedbackService)"]
    D3 --> P4
    P4 -->|"Criteria Charts & Masked Reviews"| T
    P4 -->|"Institution KPIs & CSV Reports"| A
```

---

## 4. Entity Relationship (ER) Diagram

```mermaid
erDiagram
    departments {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
    }
    evaluation_cycles {
        BIGINT id PK
        VARCHAR cycle_code UK
        VARCHAR name
        BOOLEAN active
    }
    users {
        BIGINT id PK
        VARCHAR user_id UK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR role
    }
    admins {
        BIGINT id PK
        BIGINT user_fk UK,FK
        VARCHAR admin_code UK
    }
    students {
        BIGINT id PK
        BIGINT user_fk UK,FK
        BIGINT department_id FK
        INT semester
        VARCHAR roll_number UK
    }
    teachers {
        BIGINT id PK
        BIGINT user_fk UK,FK
        BIGINT department_id FK
        VARCHAR designation
    }
    subjects {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
        BIGINT department_id FK
        INT semester
        INT credits
    }
    subject_assignments {
        BIGINT id PK
        BIGINT teacher_id FK
        BIGINT subject_id FK
        BIGINT evaluation_cycle_id FK
        VARCHAR evaluation_cycle
    }
    feedback {
        BIGINT id PK
        BIGINT student_id FK
        BIGINT teacher_id FK
        BIGINT subject_id FK
        BIGINT evaluation_cycle_id FK
        INT teaching_quality_rating
        INT communication_rating
        INT subject_knowledge_rating
        INT interaction_rating
        INT overall_rating
        VARCHAR comments
        BOOLEAN anonymous
        TIMESTAMP created_at
    }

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
    subjects ||--o{ feedback : evaluated_in
    evaluation_cycles ||--o{ feedback : belongs_to
```

---

## 5. Class Diagram (Core Domain, Services & Controllers)

```mermaid
classDiagram
    class User {
        -Long id
        -String userId
        -String fullName
        -String email
        -String passwordHash
        -Role role
        -boolean active
    }
    class Student {
        -Long id
        -User user
        -Department department
        -int semester
        -String rollNumber
        -String phoneNumber
    }
    class Teacher {
        -Long id
        -User user
        -Department department
        -String designation
        -String specialization
    }
    class Department {
        -Long id
        -String code
        -String name
    }
    class Subject {
        -Long id
        -String code
        -String name
        -Department department
        -int semester
        -int credits
    }
    class SubjectAssignment {
        -Long id
        -Teacher teacher
        -Subject subject
        -EvaluationCycle cycle
        -String evaluationCycle
    }
    class Feedback {
        -Long id
        -Student student
        -Teacher teacher
        -Subject subject
        -int teachingQualityRating
        -int communicationRating
        -int subjectKnowledgeRating
        -int interactionRating
        -int overallRating
        -String comments
        -boolean anonymous
    }
    class FeedbackService {
        +submitFeedback(userId, request) FeedbackResponse
        +getFeedbackForTeacher(teacherUserId) List
        +getAllFeedback() List
        +getAnalyticsSummary() FeedbackAnalyticsResponse
    }
    class FeedbackController {
        +submit(request) ResponseEntity
        +listAll() List
        +byTeacher(teacherId) List
        +analytics() FeedbackAnalyticsResponse
    }

    User "1" -- "0..1" Student
    User "1" -- "0..1" Teacher
    Department "1" -- "*" Student
    Department "1" -- "*" Teacher
    Department "1" -- "*" Subject
    Teacher "1" -- "*" SubjectAssignment
    Subject "1" -- "*" SubjectAssignment
    Student "1" -- "*" Feedback
    Teacher "1" -- "*" Feedback
    Subject "1" -- "*" Feedback
    FeedbackController --> FeedbackService
    FeedbackService --> Feedback
```

---

## 6. Sequence Diagram — Student Feedback Submission

```mermaid
sequenceDiagram
    actor Student
    participant UI as Student Dashboard UI (student-dashboard.js)
    participant API as SFMSApi / config.js
    participant Sec as JwtAuthFilter & SecurityConfig
    participant Ctrl as StudentController / FeedbackController
    participant Svc as FeedbackService
    participant DB as MySQL 8.0 (feedback)

    Student->>UI: Select Subject, Teacher, 5 Ratings, Comment, Anonymous Checkbox
    UI->>UI: Validate 1..5 ratings & comment length
    UI->>API: submitFeedback(payload) + Bearer JWT
    API->>Sec: POST /api/feedback (Authorization: Bearer <token>)
    Sec->>Sec: Verify HMAC-SHA256 JWT & ROLE_STUDENT
    Sec->>Ctrl: Forward authenticated principal (userId)
    Ctrl->>Svc: submitFeedback(userId, request)
    Svc->>DB: Check subject belongs to student dept & teacher assignment exists
    Svc->>DB: Check unique (student_id, teacher_id, subject_id, evaluation_cycle)
    alt Duplicate exists
        DB-->>Svc: Existing record found
        Svc-->>Ctrl: Throw ConflictException (HTTP 409)
        Ctrl-->>UI: JSON error message shown in alert
    else Valid & first submission in cycle
        Svc->>DB: INSERT INTO feedback (...) VALUES (...)
        DB-->>Svc: Saved Feedback entity
        Svc-->>Ctrl: Return FeedbackResponse
        Ctrl-->>UI: HTTP 201 Created
        UI->>API: Refresh GET /api/student/dashboard KPIs & History
    end
```

---

## 7. Activity Diagram — End-to-End Evaluation Workflow

```mermaid
flowchart TD
    Start((Start)) --> RoleSelect["Open Role Selection Page (index.html)"]
    RoleSelect --> RoleChoice{Select Role}

    RoleChoice -->|Student| SLogin["Student Login (STU001)"]
    RoleChoice -->|Teacher| TLogin["Teacher Login (TCH001)"]
    RoleChoice -->|Admin| ALogin["Admin Login (ADM001)"]

    SLogin --> Auth{JWT Valid?}
    TLogin --> Auth
    ALogin --> Auth
    Auth -->|No| ErrMsg["Display 401 Alert"] --> RoleSelect

    Auth -->|Student Role| SDash["Load Student Dashboard & Assigned Subjects"]
    SDash --> SelectSub["Open Give Feedback Form & Rate 1–5"]
    SelectSub --> DupCheck{Already Submitted\nThis Cycle?}
    DupCheck -->|Yes| Block["Show Duplicate Error (409)"] --> SDash
    DupCheck -->|No| SaveFB["Save Feedback in MySQL + Update History"] --> Done((End))

    Auth -->|Teacher Role| TDash["Load Teacher Analytics & Masked Comments"]
    TDash --> ExportT["Filter by Subject/Cycle & Export CSV"] --> Done

    Auth -->|Admin Role| ADash["Load Institution KPIs & 6 Analytics Charts"]
    ADash --> Manage["Manage Users/Depts/Subjects/Assignments & Export Reports"] --> Done
```

---

## 8. Jenkins CI/CD Pipeline Diagram

```mermaid
flowchart LR
    GH["GitHub (main)"] -->|Webhook / Poll SCM / Manual| S1["1. Checkout\n(checkout scm)"]
    S1 --> S2["2. Environment Check\n(java, mvn, docker --version)"]
    S2 --> S3["3. Build\n(mvn -B clean test-compile)"]
    S3 --> S4["4. Test\n(mvn -B test on H2 test profile\n+ JUnit XML Publish)"]
    S4 -->|Tests Pass| S5["5. Package\n(mvn -B package -DskipTests)"]
    S4 -->|Tests Fail| Fail["Mark Pipeline FAILURE"]
    S5 --> S6["6. Archive\n(student-feedback-system-1.0.0.jar)"]
    S6 --> S7["7. Docker Image Build\n(backend & frontend images)"]
    S7 --> S8["8. Deployment Config Validation\n(compose configs, prod profile, prod-setup.sql)"]
    S8 --> S9{"9. Deploy\nDEPLOY_TO_PROD=true\n& Manual Approval?"}
    S9 -->|Yes| Hook["Invoke Jenkins Secret Deploy Hook"] --> S10["10. Report\n(Pipeline Summary)"]
    S9 -->|No / Skipped| S10
```

---

## 9. Docker Architecture Diagram

```mermaid
flowchart TB
    Host["Host Machine / Browser\nhttp://localhost (Port 80)"]

    subgraph DockerNet["Docker Bridge Network: sfms-network / sfms-prod-network"]
        FE["frontend Container (sfms-frontend)\nImage: nginx:1.27-alpine\nPort 80 Published · Serves HTML/CSS/JS\nProxies /api/* -> backend:8080"]
        BE["backend Container (sfms-backend)\nImage: eclipse-temurin:17-jre-alpine (non-root appuser)\nInternal Port 8080 (not published)\nHealthcheck: /api/health"]
        DB["mysql Container (sfms-mysql)\nImage: mysql:8.0\nInternal Port 3306 (not published)\nHealthcheck: mysqladmin ping"]
    end

    Vol[("Named Docker Volume\nsfms_mysql_data / sfms_mysql_prod_data\n/var/lib/mysql")]

    Host -->|"HTTP :80"| FE
    FE -->|"HTTP http://backend:8080/api/*"| BE
    BE -->|"JDBC mysql:3306/student_feedback_db"| DB
    DB --- Vol
```
