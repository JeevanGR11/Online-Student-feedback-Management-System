# Database Design — Online Student Feedback Management System

## Overview
- **Database Engine**: MySQL 8.0 (`student_feedback_db`, `utf8mb4_unicode_ci`)
- **ORM / Migration**: Spring Data JPA + Hibernate (`MySQLDialect`, `ddl-auto=update`)
- **Seed Initialization**: [`DataInitializer.java`](../backend/src/main/java/com/studentfeedback/config/DataInitializer.java) performs idempotent seeding on startup (with BCrypt-hashed passwords) so restarts never create duplicate records.

## Entity Relationship Diagram
```mermaid
erDiagram
    departments ||--o{ students : contains
    departments ||--o{ teachers : contains
    departments ||--o{ subjects : offers
    users ||--o| admins : authenticates
    users ||--o| students : authenticates
    users ||--o| teachers : authenticates
    teachers ||--o{ subject_assignments : teaches
    subjects ||--o{ subject_assignments : assigned_in
    evaluation_cycles ||--o{ subject_assignments : scopes
    students ||--o{ feedback : submits
    teachers ||--o{ feedback : receives
    subjects ||--o{ feedback : evaluates
    evaluation_cycles ||--o{ feedback : belongs_to
```

## Tables & Relationships
1. **`evaluation_cycles`**: Stores academic feedback windows (`id`, `cycle_code` UNIQUE, `name`, `start_date`, `end_date`, `active`, `created_at`, `updated_at`).
2. **`departments`**: Academic departments (`id`, `code` UNIQUE, `name`, `created_at`, `updated_at`). One department has many `students`, `teachers`, and `subjects`.
3. **`users`**: Unified authentication credentials (`id`, `user_id` UNIQUE, `full_name`, `email` UNIQUE, `password_hash` BCrypt, `role`, `active`, `created_at`).
4. **`admins`**: Administrator profiles (`id`, `user_fk` UNIQUE FK -> `users.id`, `admin_code` UNIQUE, `created_at`, `updated_at`).
5. **`students`**: Student profiles (`id`, `user_fk` UNIQUE FK -> `users.id`, `department_id` FK -> `departments.id`, `semester`, `roll_number` UNIQUE, `phone_number`, `created_at`, `updated_at`).
6. **`teachers`**: Faculty profiles (`id`, `user_fk` UNIQUE FK -> `users.id`, `department_id` FK -> `departments.id`, `designation`, `specialization`, `phone_number`, `created_at`, `updated_at`).
7. **`subjects`**: Course catalog (`id`, `code` UNIQUE, `name`, `department_id` FK -> `departments.id`, `semester`, `credits`, `created_at`, `updated_at`).
8. **`subject_assignments`**: Many-to-many assignment bridge between `teachers` and `subjects` scoped by `evaluation_cycle_id` / `evaluation_cycle`, with `UNIQUE (teacher_id, subject_id, evaluation_cycle)`.
9. **`feedback`**: Student evaluations (`id`, `student_id` FK, `teacher_id` FK, `subject_id` FK, `evaluation_cycle_id` FK, `evaluation_cycle`, `teaching_quality_rating` 1–5, `communication_rating` 1–5, `subject_knowledge_rating` 1–5, `interaction_rating` 1–5, `overall_rating` 1–5, `comments`, `anonymous`, `created_at`, `updated_at`).
   - Enforces `UNIQUE (student_id, teacher_id, subject_id, evaluation_cycle)` so students can submit once per teacher-subject cycle.
   - Always preserves `student_id` in MySQL for integrity/duplicate prevention while teacher-facing APIs (and normal admin views when `anonymous = true`) mask/omit student identity.
