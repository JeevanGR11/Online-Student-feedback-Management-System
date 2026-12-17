-- ============================================================================
-- Online Student Feedback Management System - MySQL 8.0 Schema
-- Tables: evaluation_cycles, departments, users, admins, students, teachers,
--         subjects, subject_assignments, feedback
-- ============================================================================

CREATE DATABASE IF NOT EXISTS student_feedback_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE student_feedback_db;

CREATE TABLE IF NOT EXISTS evaluation_cycles (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  cycle_code VARCHAR(40) NOT NULL UNIQUE,
  name VARCHAR(120) NOT NULL,
  start_date DATE,
  end_date DATE,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS departments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(120) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id VARCHAR(40) NOT NULL UNIQUE,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  status VARCHAR(20) NOT NULL DEFAULT 'APPROVED',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_user_role CHECK (role IN ('STUDENT', 'TEACHER', 'ADMIN')),
  CONSTRAINT chk_user_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'DEACTIVATED', 'DELETED'))
);

CREATE TABLE IF NOT EXISTS admins (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_fk BIGINT NOT NULL UNIQUE,
  admin_code VARCHAR(40) NOT NULL UNIQUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_admin_user FOREIGN KEY (user_fk) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS students (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_fk BIGINT NOT NULL UNIQUE,
  department_id BIGINT NOT NULL,
  semester INT NOT NULL,
  roll_number VARCHAR(40) NOT NULL UNIQUE,
  phone_number VARCHAR(25),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_student_user FOREIGN KEY (user_fk) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_student_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE IF NOT EXISTS teachers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_fk BIGINT NOT NULL UNIQUE,
  department_id BIGINT NOT NULL,
  designation VARCHAR(100) NOT NULL,
  specialization VARCHAR(150),
  phone_number VARCHAR(25),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_teacher_user FOREIGN KEY (user_fk) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_teacher_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE IF NOT EXISTS subjects (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  department_id BIGINT NOT NULL,
  semester INT NOT NULL,
  credits INT NOT NULL DEFAULT 3,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_subject_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE IF NOT EXISTS subject_assignments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  teacher_id BIGINT NOT NULL,
  subject_id BIGINT NOT NULL,
  evaluation_cycle_id BIGINT,
  evaluation_cycle VARCHAR(40) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_assign_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(id) ON DELETE CASCADE,
  CONSTRAINT fk_assign_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
  CONSTRAINT fk_assign_cycle FOREIGN KEY (evaluation_cycle_id) REFERENCES evaluation_cycles(id),
  CONSTRAINT uq_teacher_subject_cycle UNIQUE (teacher_id, subject_id, evaluation_cycle)
);

CREATE TABLE IF NOT EXISTS feedback (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id BIGINT NOT NULL,
  teacher_id BIGINT NOT NULL,
  subject_id BIGINT NOT NULL,
  evaluation_cycle_id BIGINT,
  evaluation_cycle VARCHAR(40) NOT NULL,
  teaching_quality_rating INT NOT NULL,
  communication_rating INT NOT NULL,
  subject_knowledge_rating INT NOT NULL,
  interaction_rating INT NOT NULL,
  overall_rating INT NOT NULL,
  comments VARCHAR(1000) NOT NULL,
  anonymous BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_feedback_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
  CONSTRAINT fk_feedback_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(id) ON DELETE CASCADE,
  CONSTRAINT fk_feedback_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
  CONSTRAINT fk_feedback_cycle FOREIGN KEY (evaluation_cycle_id) REFERENCES evaluation_cycles(id),
  CONSTRAINT uq_student_teacher_subject_cycle UNIQUE (student_id, teacher_id, subject_id, evaluation_cycle),
  CONSTRAINT chk_tq_rating CHECK (teaching_quality_rating BETWEEN 1 AND 5),
  CONSTRAINT chk_cm_rating CHECK (communication_rating BETWEEN 1 AND 5),
  CONSTRAINT chk_sk_rating CHECK (subject_knowledge_rating BETWEEN 1 AND 5),
  CONSTRAINT chk_in_rating CHECK (interaction_rating BETWEEN 1 AND 5),
  CONSTRAINT chk_ov_rating CHECK (overall_rating BETWEEN 1 AND 5)
);
