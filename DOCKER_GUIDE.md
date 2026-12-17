# Docker & Docker Compose Guide — Online Student Feedback Management System

Run the full 3-tier application (**Nginx Frontend**, **Spring Boot 3 Backend**, and **MySQL 8.0 Database**) using Docker containers and Docker Compose.

---

## 1. Container Architecture

```text
Browser (http://localhost)
        │  HTTP (Port 80)
        ▼
┌────────────────────────────────────────┐
│ frontend (nginx:1.27-alpine)           │
│ - Serves HTML5 / CSS3 / JS / Pages     │
│ - Proxies /api/* ──────────────────────┼──► http://backend:8080/api/*
└────────────────────────────────────────┘
                                               │ (Internal Docker Network: sfms-network)
                                               ▼
┌────────────────────────────────────────┐
│ backend (eclipse-temurin:17-jre-alpine)│
│ - Spring Boot 3.1.5 + Non-root user    │
│ - Internal Port 8080 (not public)      │
└──────────────────┬─────────────────────┘
                   │ JDBC (mysql:3306/student_feedback_db)
                   ▼
┌────────────────────────────────────────┐
│ mysql (mysql:8.0)                      │
│ - Internal Port 3306 (not public)      │
│ - Volume: sfms_mysql_data              │
└────────────────────────────────────────┘
```

Only port **80** (`frontend`) is exposed publicly. Both `backend` (`8080`) and `mysql` (`3306`) communicate strictly over the private `sfms-network` bridge network.

---

## 2. Prerequisites & Environment Setup

1. Install **Docker Desktop** (Windows/macOS) or **Docker Engine + Docker Compose v2** (Linux).
2. Verify installation:
   ```powershell
   docker --version
   docker compose version
   ```
3. Create your local `.env` file in the project root from [`.env.example`](.env.example) (`.env` is gitignored — **never commit real database passwords or JWT secrets**):
   ```powershell
   Copy-Item .env.example .env
   ```
4. Open `.env` and replace `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, and `JWT_SECRET` (at least 32 characters) with strong values.

---

## 3. Essential Docker Compose Commands

Run all commands from the project root directory containing [`docker-compose.yml`](docker-compose.yml):

### Build images
```bash
docker compose build
```
Builds the multi-stage Spring Boot backend image (`student-feedback-system-backend:1.0.0`) and the Nginx frontend image (`student-feedback-system-frontend:1.0.0`).

### Start all services
```bash
docker compose up -d
```
Starts `mysql`, waits until MySQL passes its health check, starts `backend` (running `DataInitializer` idempotently), waits until `/api/health` is healthy, and starts `frontend` in detached mode.

### View running containers
```bash
docker compose ps
```
Displays container names (`sfms-mysql`, `sfms-backend`, `sfms-frontend`), health status (`healthy`), and published ports.

### View logs
```bash
docker compose logs -f
```
Streams live logs from all containers (press `Ctrl+C` to exit). View a single service with:
```bash
docker compose logs -f backend
docker compose logs -f frontend
docker compose logs -f mysql
```

### Stop containers
```bash
docker compose down
```
Stops and removes the containers and bridge network while **preserving** the `sfms_mysql_data` database volume so student feedback, users, and subjects remain intact across restarts.

### Stop and remove database volume (destructive)
```bash
docker compose down -v
```
> **WARNING**: Adding `-v` deletes the `sfms_mysql_data` Docker volume and **permanently deletes all stored MySQL data**, including submitted student feedback, custom students/teachers/subjects, and schema state. Use `-v` only when you intentionally want to reset the database to a clean initial state.

---

## 4. Accessing the Application

- **Frontend Portal (via Nginx)**: `http://localhost` (or `http://localhost/index.html`)
- **Backend Health Check (proxied via Nginx)**: `http://localhost/api/health`

Demo credentials (autofilled via the single Quick Demo card on each login page):
- **Student**: `STU001` / `Student@123`
- **Teacher**: `TCH001` / `Teacher@123`
- **Admin**: `ADM001` / `Admin@123`

---

## 5. End-to-End Verification Checklist

1. Validate Compose syntax: `docker compose config -q`
2. Build and start: `docker compose build` then `docker compose up -d`
3. Wait for all 3 services to report `healthy`: `docker compose ps`
4. Verify API routing through Nginx (`http://localhost/api/health` returns `{"status":"UP",...}`).
5. Test login (`POST http://localhost/api/auth/login` with `STU001` / `Student@123` / `STUDENT`).
6. Submit feedback in the Student Dashboard (`http://localhost`), then verify it appears on Teacher and Admin dashboards.
7. Test persistence across restarts:
   ```bash
   docker compose restart
   ```
   Re-login and confirm submitted feedback is still present in MySQL.

---

## 6. Troubleshooting

| Issue | Likely Cause | Fix |
|---|---|---|
| `Set DB_PASSWORD in .env` error | Missing `.env` file at project root | Run `Copy-Item .env.example .env` and fill in passwords and `JWT_SECRET`. |
| Port `80` already in use | IIS, Apache, or another local service holds port 80 | Set `FRONTEND_PORT=8088` in `.env` and open `http://localhost:8088`. |
| `503 Backend service is temporarily unavailable` | Backend still booting or failed DB connection | Check `docker compose logs -f backend` and `docker compose ps` for `mysql` health. |
| Backend fails auth against existing volume | `.env` `DB_PASSWORD` changed after volume creation | Restore the original password or reset with `docker compose down -v` (erases data). |
