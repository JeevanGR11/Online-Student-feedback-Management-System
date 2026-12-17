-- ============================================================================
-- Seed Reference Data (Departments & Subjects)
-- Note: Demo users (STU001, TCH001, ADM001) and initial sample feedback are
-- seeded automatically by Spring Boot DataInitializer with BCrypt password hashes.
-- ============================================================================

USE student_feedback_db;

INSERT IGNORE INTO departments (code, name) VALUES
  ('CS', 'Computer Science & Engineering'),
  ('IT', 'Information Technology'),
  ('ECE', 'Electronics & Communication');
