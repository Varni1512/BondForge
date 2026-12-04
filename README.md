# BondForge

High-precision fixed-income bond pricing, yield-to-maturity, risk analytics, and calculation persistence platform.

## Repository Structure

```text
BondForge/
├── backend/              # Spring Boot 4 / Java 21 / PostgreSQL / Flyway API & core pricing engine
│   ├── Dockerfile
│   ├── docker-compose.yml # Backend-only development stack (exposes 8080 & 5432)
│   └── ...
├── frontend/             # React + JavaScript + Vite + Tailwind CSS UI
│   ├── Dockerfile        # Multi-stage Node 22 Alpine -> unprivileged Nginx Alpine
│   ├── nginx.conf        # Static SPA + /api/ reverse proxy
│   └── ...
├── docker-compose.yml    # Full-stack production Compose (postgres + backend + frontend)
├── .env.example          # Environment variable template for production Compose
├── README.md
└── .gitignore
```

---

## Production Deployment (Root Docker Compose)

### 1. Architecture
The root [docker-compose.yml](docker-compose.yml) runs three containers on an isolated bridge network (`bondforge-net`):
- **`frontend` (`nginxinc/nginx-unprivileged:1.30.6-alpine`):** Serves the production Vite build on `${FRONTEND_PORT:-3000}` (container port `8080`), handles React Router SPA routes, and reverse-proxies `/api/` to `http://backend:8080/api/` on the same origin.
- **`backend` (`eclipse-temurin:21-jre-alpine`):** Runs the Spring Boot API on internal port `8080` (not published to the host), executes Flyway migrations on startup, and disables Swagger/OpenAPI (`SPRINGDOC_API_DOCS_ENABLED=false`, `SPRINGDOC_SWAGGER_UI_ENABLED=false`).
- **`postgres` (`postgres:16-alpine`):** Runs PostgreSQL on internal port `5432` (not published to the host) with persistent named volume `bondforge_pgdata`.

### 2. Prerequisites
- Docker Engine / Docker Desktop with Docker Compose v2 (`docker compose`)

### 3. Environment Configuration
Create a local `.env` file at the repository root from [.env.example](.env.example):

```bash
cp .env.example .env
```

Variables in `.env`:
- `FRONTEND_PORT`: Host port mapped to Nginx (default `3000`).
- `POSTGRES_DB`: PostgreSQL database name (default `bondforge`).
- `POSTGRES_USER`: PostgreSQL username (default `bondforge`).
- `POSTGRES_PASSWORD`: PostgreSQL password (**required**).

> **Security Note:** `.env.example` contains placeholder values for local reference only. Always replace `POSTGRES_PASSWORD` with a strong, unique password before starting or deploying the stack, and never commit `.env` to Git.

### 4. Start the Production Stack
```bash
docker compose up -d --build --wait
```

Once healthy, open the application at:
- **http://localhost:3000** (or `http://localhost:<FRONTEND_PORT>` if customized)

### 5. Service Health Verification
Check container health status:
```bash
docker compose ps
```
Verify individual service health:
```bash
curl -f http://localhost:3000/healthz
curl -f http://localhost:3000/api/v1/bonds?page=0\&size=5
docker compose exec backend wget -qO- http://localhost:8080/actuator/health
docker compose exec postgres pg_isready -U "${POSTGRES_USER:-bondforge}" -d "${POSTGRES_DB:-bondforge}"
```

### 6. Stopping & Database Persistence
- **Stop containers while preserving database data:**
  ```bash
  docker compose stop
  # or remove containers while keeping the named volume:
  docker compose down
  ```
- **Restart containers:**
  ```bash
  docker compose restart
  ```
- PostgreSQL data is stored in the named volume `bondforge_pgdata` and survives `stop`, `restart`, and `down`. **Avoid `docker compose down -v`** unless you intentionally want to erase all database data.

### 7. Troubleshooting
- **View logs:**
  ```bash
  docker compose logs -f
  docker compose logs -f backend
  docker compose logs -f frontend
  ```
- **Port conflict on `3000`:** Set `FRONTEND_PORT=8088` (or another free port) in `.env` and run `docker compose up -d`.
- **Conflict with `backend/docker-compose.yml`:** If the backend-only development stack is running, stop it first (`cd backend && docker compose stop`) before starting the root production stack.

---

## Local Development (`backend/` & `frontend/`)

### Backend (`backend/`)
Use `backend/docker-compose.yml` only for **backend-only development** (it publishes PostgreSQL `5432` and Spring Boot `8080` directly to the host):
```bash
cd backend
cp .env.example .env   # Set POSTGRES_PASSWORD
docker compose up --build
```

Run backend tests, packaging, or JMH benchmarks:
```bash
cd backend
mvn clean test
mvn clean package -DskipTests
mvn -B test-compile exec:exec -Pbenchmark
```
See [backend/BENCHMARKS.md](backend/BENCHMARKS.md) for benchmark scenarios and results.

### Frontend (`frontend/`)
Prerequisites: Node.js 20+ and npm.
```bash
cd frontend
npm install
npm run dev      # Starts Vite dev server on :5173 (proxies /api to http://localhost:8080)
npm run build    # Production bundle output in frontend/dist/
npm test         # Run Vitest + React Testing Library suite
```
