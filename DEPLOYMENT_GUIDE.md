# Cloud Deployment & Production Setup Guide — Online Student Feedback Management System

Complete guide for deploying the Online Student Feedback Management System securely to the cloud or a production VPS.

---

## 1. Recommended Cloud Hosting Architecture

```text
User Browser (HTTPS)
        │
        ▼
┌───────────────────────────────────────────────────────────┐
│ Frontend: Vercel or Netlify (Static CDN + Automatic HTTPS)│
│ - Serves HTML5 / CSS3 / Bootstrap 5 / JS (no localhost)   │
│ - Proxies /api/* OR injects SFMS_API_BASE_URL             │
└──────────────────────────┬────────────────────────────────┘
                           │ HTTPS + Bearer JWT + CORS
                           ▼
┌───────────────────────────────────────────────────────────┐
│ Backend: Render Web Service (Docker Runtime)              │
│ - Builds StudentFeedbackSystem/backend/Dockerfile         │
│ - Runs SPRING_PROFILES_ACTIVE=prod (demo seeding OFF)     │
│ - Health Check: GET /api/health                           │
└──────────────────────────┬────────────────────────────────┘
                           │ JDBC over TLS (sslMode=REQUIRED)
                           ▼
┌───────────────────────────────────────────────────────────┐
│ Database: Managed MySQL 8.0 (Aiven / DO Managed / AWS RDS)│
│ - Least-privilege user: sfms_app (DML only)               │
│ - Automated daily backups & SSL enforcement               │
└───────────────────────────────────────────────────────────┘
```

### Provider Evaluation, Pricing & Usage Limits (Important)
All providers below require account registration:

| Layer | Recommended Option | Free Tier Support & Real Limitations | Paid Recommendation |
|---|---|---|---|
| **Frontend** | **Vercel** or **Netlify** | Free Hobby/Starter tier supports static HTML/CSS/JS, custom domains, HTTPS, and `/api/*` rewrites. Limited to personal/non-commercial use with monthly bandwidth caps. | **Pro** (~$19–$20/mo) for institutional or team usage. |
| **Backend (Docker)** | **Render** (Web Service — Docker) | Supports `Dockerfile` builds and automatic HTTPS. **Free tier limitation**: spins down after 15 minutes of inactivity (~30–60s cold starts) and lacks SLA/persistent disk. | **Starter** (~$7/mo+) or Railway/DO App Platform for always-on latency. |
| **MySQL 8.0 DB** | **Aiven for MySQL**, **DigitalOcean Managed MySQL**, or **AWS RDS MySQL** | Render only offers managed PostgreSQL natively, **not** MySQL. Aiven offers a small Free MySQL tier with strict storage and connection limits; DigitalOcean/RDS require paid plans (~$15/mo+). | Paid Managed MySQL (automated daily snapshots, higher connections, SSL). |
| **Alternative All-in-One VPS** | **Cloud VM (Ubuntu)** + `docker-compose.prod.yml` | No free persistent cloud VM long-term beyond trial credits. Full control over Docker Compose (`frontend`, `backend`, `mysql`) with Nginx/Certbot HTTPS. | $6–$12/mo VPS (e.g., DigitalOcean Droplet / AWS Lightsail). |

---

## 2. Production Database Setup (Managed MySQL 8.0)

1. Provision a MySQL 8.0 instance on your managed provider (enable **SSL/TLS required** and restrict firewall/trusted sources to your Render/VPS outbound IPs).
2. Connect using `mysql` CLI or MySQL Workbench as your admin user and apply the schema + least-privilege setup:
   ```bash
   mysql -h <MYSQL_HOST> -P <MYSQL_PORT> -u <ADMIN_USER> -p --ssl-mode=REQUIRED < StudentFeedbackSystem/database/schema.sql
   ```
3. Edit a temporary local copy of [`StudentFeedbackSystem/database/prod-setup.sql`](StudentFeedbackSystem/database/prod-setup.sql):
   - Replace `REPLACE_WITH_STRONG_APP_PASSWORD` for user `'sfms_app'@'%'` (grants strictly `SELECT, INSERT, UPDATE, DELETE` on `student_feedback_db.*` — **no `DROP`, `SUPER`, or `GRANT OPTION`**).
   - Generate a BCrypt hash (cost 12) for your initial Production Admin account and uncomment the initial admin `INSERT` statements (**never insert demo accounts `STU001`/`TCH001`/`ADM001` into production**).
   - Run the SQL setup, then delete your local copy if you wrote passwords into it.
4. **Backup & Safe Schema Migration Policy**:
   - Enable automated daily managed backups (7–30 day retention) and schedule periodic logical dumps:
     ```bash
     mysqldump --single-transaction --routines --triggers -h <MYSQL_HOST> -u <BACKUP_USER> -p student_feedback_db > backup_$(date +%F).sql
     ```
   - `application-prod.properties` defaults `JPA_DDL_AUTO=validate` so Hibernate verifies schema compatibility on startup without mutating live production tables automatically. Apply reviewed SQL changes first before rolling out backend updates.

---

## 3. Backend Deployment (Render Docker Web Service)

1. Push your repository to GitHub (verify `.env`, `.env.prod`, and `application-local.properties` are NOT tracked).
2. In **Render Dashboard -> New + -> Web Service**:
   - Connect your GitHub repository (`main` branch).
   - **Language / Runtime**: `Docker`
   - **Root Directory**: `StudentFeedbackSystem/backend`
   - **Dockerfile Path**: `Dockerfile`
   - **Health Check Path**: `/api/health`
3. Add **Environment Variables** in Render (never commit these to Git):

| Variable | Value / Example |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | `jdbc:mysql://<MYSQL_HOST>:<MYSQL_PORT>/student_feedback_db?sslMode=REQUIRED&serverTimezone=UTC` |
| `DB_USERNAME` | `sfms_app` |
| `DB_PASSWORD` | `<STRONG_MYSQL_PASSWORD>` |
| `JWT_SECRET` | `<RANDOM_64_CHAR_HEX_SECRET>` (`openssl rand -hex 32`) |
| `CORS_ALLOWED_ORIGINS` | `https://your-frontend.vercel.app` (comma-separated if custom domain added) |
| `EVALUATION_CYCLE` | `FALL-2026` |
| `JPA_DDL_AUTO` | `validate` |
| `APP_LOG_LEVEL` | `INFO` |
| `ROOT_LOG_LEVEL` | `WARN` |

4. Deploy and verify `https://<YOUR-RENDER-APP>.onrender.com/api/health` returns `{"status":"UP",...}`.

---

## 4. Frontend Deployment (Vercel or Netlify)

Both [`StudentFeedbackSystem/frontend/vercel.json`](StudentFeedbackSystem/frontend/vercel.json) and [`StudentFeedbackSystem/frontend/netlify.toml`](StudentFeedbackSystem/frontend/netlify.toml) run [`build-prod.sh`](StudentFeedbackSystem/frontend/build-prod.sh), which outputs `dist/` and **strips all `localhost` development URLs** from `dist/js/config.js`.

### Option A: Vercel
1. In [`StudentFeedbackSystem/frontend/vercel.json`](StudentFeedbackSystem/frontend/vercel.json), replace `https://REPLACE_WITH_YOUR_RENDER_BACKEND_URL.onrender.com/api/$1` with your live Render backend URL (so browser calls use same-origin `/api` cleanly over HTTPS), **OR** set environment variable `SFMS_API_BASE_URL=https://<YOUR-RENDER-APP>.onrender.com/api` in Vercel Project Settings.
2. In **Vercel Dashboard -> Add New Project**:
   - **Root Directory**: `StudentFeedbackSystem/frontend`
   - **Build Command**: `bash build-prod.sh`
   - **Output Directory**: `dist`
3. Deploy — Vercel provisions automatic **HTTPS** (`https://<project>.vercel.app`).

### Option B: Netlify
1. Replace the placeholder backend URL in [`StudentFeedbackSystem/frontend/netlify.toml`](StudentFeedbackSystem/frontend/netlify.toml) (or set `SFMS_API_BASE_URL` in Site Environment Variables).
2. In **Netlify -> Add new site -> Import an existing project**:
   - **Base directory**: `StudentFeedbackSystem/frontend`
   - **Build command**: `bash build-prod.sh`
   - **Publish directory**: `StudentFeedbackSystem/frontend/dist`
3. Deploy — Netlify provisions automatic **HTTPS** (`https://<site>.netlify.app`).

---

## 5. Production Docker Compose Deployment (VPS / Self-Hosted)

If hosting all three containers on your own Linux VM (behind HTTPS Nginx + Let's Encrypt Certbot or Cloudflare):

```bash
# 1. Create production env file (gitignored) from template and fill strong secrets
cp .env.prod.example .env.prod

# 2. Validate, build, and start with production profile (no demo data seeded)
docker compose --env-file .env.prod -f docker-compose.prod.yml config -q
docker compose --env-file .env.prod -f docker-compose.prod.yml build
docker compose --env-file .env.prod -f docker-compose.prod.yml up -d

# 3. Monitor health and logs
docker compose -f docker-compose.prod.yml ps
docker compose -f docker-compose.prod.yml logs -f backend
```

**HTTPS Reverse Proxy on Host VM (Certbot + Nginx)**:
Terminate TLS on host port `443` and proxy traffic to `http://127.0.0.1:80` (or bind `FRONTEND_PORT=8088` in `.env.prod` and proxy `https://feedback.youruniversity.edu` -> `http://127.0.0.1:8088`):
```bash
sudo apt install nginx certbot python3-certbot-nginx -y
sudo certbot --nginx -d feedback.youruniversity.edu
```

---

## 6. Jenkins Automated Deployment Integration

[`Jenkinsfile`](Jenkinsfile) includes:
- `Build` -> `Test` (H2 JUnit 5 suite) -> `Package` -> `Archive`
- `Docker Image Build` (backend & frontend images)
- `Deployment Config Validation` (`docker-compose.yml`, `docker-compose.prod.yml`, `application-prod.properties`, `prod-setup.sql`)
- **`Deploy` (Gated)**: Only runs on `main` when parameterized **Build with Parameters -> `DEPLOY_TO_PROD = true`**, pauses for manual `input` confirmation, and invokes Secret Text credential `deploy-hook-url` (e.g., Render Deploy Hook URL stored securely in **Manage Jenkins -> Credentials**). It **never** deploys automatically without explicit authorization.

---

## 7. Security Verification Summary
- [x] Spring `prod` profile suppresses SQL logs, stack traces, and internal exception details (`application-prod.properties`).
- [x] `DataInitializer` uses `@Profile("!prod")` so demo users (`STU001`, `TCH001`, `ADM001`) are never inserted into production databases.
- [x] Passwords hashed with BCrypt; roles (`STUDENT`, `TEACHER`, `ADMIN`) enforced server-side via JWT + `SecurityConfig`.
- [x] Anonymous feedback identity masked in teacher views/exports.
- [x] Sensitive `.env`, `.env.prod`, and `application-local.properties` excluded from Git.
- [ ] HTTPS active on live public frontend and backend URLs (verify after cloud deployment).

---

## 8. Final Deployment Verification Checklist

Complete and check off each item **only after deploying to your live cloud environment and testing it**:

- [ ] **Frontend Public URL**: `https://<YOUR_FRONTEND_DOMAIN>` loads Role Selection page with light theme & responsive mobile/desktop layout.
- [ ] **Backend API Reachable**: `https://<YOUR_BACKEND_DOMAIN>/api/health` (and `<FRONTEND>/api/health`) returns HTTP 200 `{"status":"UP"}`.
- [ ] **Production DB Connection**: Backend logs confirm successful MySQL connection with `prod` profile (`ddl-auto=validate`) and zero demo users seeded.
- [ ] **Admin Login Works**: Log in with the production Admin created via `prod-setup.sql`, create a department, teacher, student, subject, and assignment.
- [ ] **Student Login & Feedback Submission Works**: Log in as the created Student, submit 1–5 star ratings + comments (both named and anonymous), and confirm duplicate submission is blocked.
- [ ] **Teacher Feedback View & Anonymity Work**: Log in as the assigned Teacher, confirm ratings/charts load and anonymous submissions do **not** display student identity.
- [ ] **Admin Analytics & Reports Work**: Confirm dashboard KPIs, Chart.js analytics, and CSV export reflect submitted production feedback.

---

## 9. Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| CORS error on Vercel/Netlify login | `CORS_ALLOWED_ORIGINS` missing exact `https://` origin | Set `CORS_ALLOWED_ORIGINS=https://your-site.vercel.app` (no trailing slash) in Render, or use `/api/*` rewrite. |
| First login takes 30–60s on Render Free | Free instance spun down due to inactivity | Wait for wake-up retry or upgrade Render to Starter plan for always-on hosting. |
| `JWT_SECRET` / `DB_PASSWORD` startup crash | Missing required env var under `prod` profile | Verify every required variable is defined in Render / `.env.prod`. |
| `Schema-validation: missing table` on startup | `schema.sql` wasn't applied before starting with `JPA_DDL_AUTO=validate` | Run `database/schema.sql` on your MySQL instance first, then restart backend. |
