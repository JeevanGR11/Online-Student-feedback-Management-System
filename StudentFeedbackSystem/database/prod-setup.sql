-- ============================================================================
-- Production MySQL 8.0 Setup & Least-Privilege User Configuration
-- Run AFTER schema.sql using an administrative MySQL account.
-- IMPORTANT: Replace placeholder passwords before executing. Never commit real credentials.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS student_feedback_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Create a dedicated least-privilege application account (no SUPER/DROP/GRANT privileges)
CREATE USER IF NOT EXISTS 'sfms_app'@'%'
  IDENTIFIED BY 'REPLACE_WITH_STRONG_APP_PASSWORD';

-- Runtime-only DML privileges when schema is pre-applied via database/schema.sql
-- (Matches Spring Boot JPA_DDL_AUTO=validate in production)
GRANT SELECT, INSERT, UPDATE, DELETE
  ON student_feedback_db.*
  TO 'sfms_app'@'%';

FLUSH PRIVILEGES;

-- ============================================================================
-- Initial Production Evaluation Cycle & Bootstrap Admin Account
-- 1. Generate a BCrypt hash (cost 10+) for a strong initial admin password,
--    e.g. using Spring Security CLI / Python bcrypt:
--      python -c "import bcrypt; print(bcrypt.hashpw(b'YourStrongPass!', bcrypt.gensalt(12)).decode())"
-- 2. Replace <BCRYPT_HASH> and admin contact details below, then run once.
-- 3. Do NOT insert demo accounts (STU001/TCH001/ADM001) or sample feedback in production.
-- ============================================================================
USE student_feedback_db;

INSERT INTO evaluation_cycles (cycle_code, name, start_date, end_date, active)
SELECT 'FALL-2026', 'Fall Semester 2026', '2026-08-15', '2026-12-31', TRUE
WHERE NOT EXISTS (SELECT 1 FROM evaluation_cycles WHERE cycle_code = 'FALL-2026');

-- Uncomment and fill <BCRYPT_HASH> before creating your initial production administrator:
-- INSERT INTO users (user_id, full_name, email, password_hash, role, active)
-- VALUES ('ADM_PROD_01', 'System Administrator', 'admin@youruniversity.edu', '<BCRYPT_HASH>', 'ADMIN', TRUE);
-- INSERT INTO admins (user_fk, admin_code)
-- SELECT id, 'ADM_PROD_01' FROM users WHERE user_id = 'ADM_PROD_01';
