# Milan

A trust-first matrimonial platform. Marriage bureaus (hosts) onboard and verify their own members, so every profile you see has a visible trust level.

## Live demo
| What | Link |
|------|------|
| Web app | https://trust-first-matrimonial-platform.vercel.app |
| API docs (Swagger) | https://milan-backend-mz8t.onrender.com/swagger-ui/index.html |
| Health check | https://milan-backend-mz8t.onrender.com/actuator/health |

> The backend runs on a free plan and sleeps after 15 minutes of inactivity. Open the health link first and wait for `{"status":"UP"}` (the first start can take up to 3 minutes), then use the web app.

## Roles
| Role | What they do |
|------|--------------|
| **Super Admin** | Approves bureaus, manages subscription plans, sees platform reports and audit logs, runs scheduled jobs |
| **Host (marriage bureau)** | Adds members, reviews selfie / government ID verifications, handles reports, manages billing and bureau sharing |
| **End user (candidate)** | Builds a profile, verifies it, searches, sends interests, chats with accepted matches |

## Key features
- 3 trust levels: Level 1 email + phone OTP, Level 2 selfie, Level 3 government ID (Pro plan and above)
- Plan gating: Basic (50 members), Pro (500), Enterprise (unlimited); cross-bureau search needs Pro+
- Bureau subscriptions & payments: bureaus buy or upgrade plans with Razorpay (test mode); the backend creates orders and verifies payment signatures before activating a subscription
- Multi-tenant: every user belongs to a bureau, and cross-bureau access returns 404
- Interests with a note (max 200 chars) that expire after 14 days; chat only after an interest is accepted, with scam-flagged messages
- Notifications, block / report / shortlist, "still looking?" inactivity check
- Search with pagination, HTML stripped from profile text, audit logs for sensitive actions
- Security: stateless JWT, role-based access, rate limiting, account lockout, OTP limits

## Tech stack
- **Backend:** Java 21 (Docker image; source level 17), Spring Boot 4.1.1, Spring Security (JWT), JPA/Hibernate, Flyway, Springdoc OpenAPI
- **Frontend:** React 19, Vite, React Router 7, Axios, Tailwind CSS v4
- **Database:** MySQL locally, TiDB Cloud (MySQL-compatible) in production
- **Storage:** Cloudinary (production) or local folder (development)
- **Payments:** Razorpay (test mode)
- **DevOps:** Docker, GitHub Actions CI, Render (backend), Vercel (frontend)

## Architecture
```
Browser -> Vercel (React) -> Render (Spring Boot, Docker) -> TiDB Cloud (MySQL)
                                                          -> Cloudinary (images/documents)
                                                          -> Razorpay (test payments)
```

## Project structure
```
backend/    Spring Boot API (Flyway migrations in src/main/resources/db/migration)
frontend/   React app
.github/    CI workflow
```

## Run it locally

### 1. Database
```sql
CREATE DATABASE tfmsp_db;
CREATE USER 'tfmsp_user'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL ON tfmsp_db.* TO 'tfmsp_user'@'localhost';
```
Flyway creates all tables automatically on first start.

### 2. Backend (http://localhost:8080)
Set environment variables, then start:
```bash
DB_PASSWORD=your_password
JWT_SECRET=a_long_random_string_at_least_32_chars
ADMIN_PASSWORD=a_strong_password        # creates the super admin on first start
OTP_LOG_CODE=true                       # prints OTP codes in the console (dev only)
```
```
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```
Swagger UI: http://localhost:8080/swagger-ui/index.html

### 3. Frontend (http://localhost:5173)
```
cd frontend
cp .env.example .env          # Windows: copy .env.example .env
npm install
npm run dev
```

### 4. Tests
```
cd backend
./mvnw test        # needs DB_PASSWORD and JWT_SECRET set
```

### Docker (optional)
`docker-compose.yml` starts MySQL and the backend together. Copy `.env.example` to `.env` and fill in the values first.

## Environment variables (backend)
Never commit real values.

| Variable | Purpose |
|----------|---------|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Database connection (`DB_PASSWORD` has no default) |
| `JWT_SECRET` | Token signing key, at least 32 characters (no default) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Super admin created on first start (password needs 8+ chars) |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origin, e.g. the Vercel URL |
| `STORAGE_MODE` | `local` or `cloudinary` |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Cloudinary credentials |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | Razorpay test keys |
| `MAIL_USERNAME` | Sender address for OTP emails (must be a verified sender in Brevo) |
| `BREVO_API_KEY` | Brevo API key; OTP emails are sent over HTTPS (works on Render free). Without it the app falls back to Gmail SMTP |
| `MAIL_PASSWORD` | Gmail app password, only used locally when `BREVO_API_KEY` is not set |
| `OTP_LOG_CODE` | `true` prints OTP codes in the logs (demo only) |
| `PORT` | Set by the host, defaults to 8080 |

Frontend: `VITE_API_URL` = backend base URL (no trailing slash).

## Deployment
- **Database:** TiDB Cloud Starter. The JDBC URL needs `sslMode=VERIFY_IDENTITY`. Flyway migrations are written to work on both MySQL and TiDB.
- **Backend:** Render web service from `backend/Dockerfile` (root directory `backend`), health check path `/actuator/health`.
- **Frontend:** Vercel project with root directory `frontend`. `vercel.json` rewrites all routes to `index.html`.
- After changing `VITE_API_URL`, redeploy the frontend (Vite reads it at build time).

## Known limitations
- **Free-tier sleep:** the Render backend sleeps when idle; the first request can take up to 3 minutes.
- **Email:** OTP emails are sent through Brevo's free plan (about 300 per day); messages from a free Gmail sender may land in spam. Render's free plan blocks SMTP, which is why the HTTPS API is used.
- **Payments:** Razorpay runs in test mode only (no real money).
- **Rate limiting** is in memory, so it resets on restart and is per instance.
- Design vs backend differences are listed in `frontend/BACKEND_GAPS.md`.

## Test accounts (local development data only)
| Role | Email | Password |
|------|-------|----------|
| Super Admin | admin@milan.com | set via `ADMIN_PASSWORD` |
| Host | host@test.com | Host@5678 |
| Candidate | priya@test.com | Priya@1234 |
| Candidate | rahul@test.com | Rahul@1234 |

The live site starts empty: register a bureau, get it approved by the admin, then register users with the bureau code.