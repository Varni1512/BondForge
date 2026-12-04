# BondForge

**Deterministic, High-Precision Fixed-Income Bond Pricing, Yield, and Risk Analytics Platform**

[![Java](https://img.shields.io/badge/Java-21-007396?style=flat-square)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?style=flat-square)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-61DAFB?style=flat-square)](https://react.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791?style=flat-square)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square)](https://docs.docker.com/compose/)
[![Maven](https://img.shields.io/badge/Maven-3.9+-C71A36?style=flat-square)](https://maven.apache.org/)

**Repository:** [https://github.com/Varni1512/BondForge](https://github.com/Varni1512/BondForge)

---

## Overview

BondForge is a full-stack fixed-income analytics application for valuing fixed-rate bonds, solving Yield to Maturity (YTM), computing interest-rate risk metrics, and persisting auditable calculation records.

Conventional financial calculators that rely on IEEE-754 `double` or `float` arithmetic accumulate rounding drift across multi-period discounting, irregular stub periods, and iterative root-finding. BondForge eliminates floating-point drift by executing all core valuation math in Java `BigDecimal` (`DECIMAL128`, 34 significant digits) backed by 55-digit internal guard precision (`GUARD_MC`), serializing numeric outputs as plain decimal strings, and storing persisted values in unconstrained PostgreSQL `NUMERIC` columns.

**Intended Users & Use Cases:**
- Fixed-income analysts and quantitative developers pricing coupon-bearing and zero-coupon bonds across standard day-count and compounding conventions.
- Portfolio and risk workflows requiring reproducible Macaulay duration, modified duration, convexity, and DV01 calculations with optional audit history.

---

## Key Features

- **High-Precision Bond Pricing:** Computes clean price, dirty price, accrued interest, per-100 normalized quotes, and cash-flow-level present values using pure `BigDecimal` arithmetic.
- **Yield to Maturity Solver:** Solves annualized YTM from either clean or dirty target prices using adaptive bracketing and safeguarded Newton-Raphson with bisection fallback, including negative-yield support.
- **Risk Analytics:** Computes Macaulay duration, modified duration, convexity, and DV01 (centered ±1 bp perturbation with one-sided lower-boundary fallback).
- **Day-Count & Schedule Engine:** Supports `ACT_ACT_ICMA` (including reference-period stubs), `ACT_ACT_ISDA`, `ACT_360`, `ACT_365_FIXED`, `THIRTY_360_US`, and `THIRTY_E_360`, `BACKWARD`/`FORWARD` schedule generation, short/long stubs, end-of-month rules, business-day conventions, and custom holiday calendars.
- **Bond Registry & Audit History:** Register fixed-rate term sheets (`POST /api/v1/bonds`), prefill calculators from registered instruments, optionally persist calculations (`persist=false` by default), and browse paginated, sortable pricing, yield, and risk history.
- **Web Interface & Containerized Stack:** React + Tailwind CSS dashboard served via unprivileged Nginx Alpine with same-origin `/api/` proxying to Spring Boot and PostgreSQL 16.

---

## UI Preview

Planned views available in the live UI:
- **Bond Pricing Calculator (`/pricing`):** Term sheet and market yield form, clean/dirty/accrued KPIs, and cash-flow present-value schedule table.
- **Yield Analytics (`/yield`):** Target `CLEAN` or `DIRTY` price solver with annualized YTM percentage and exact decimal output.
- **Risk Analytics (`/risk`):** Macaulay duration, modified duration, convexity, DV01, DV01 per 100, and price summary.
- **Bond Registry (`/bonds` & `/bonds/:isin`):** Paginated bond table, ISIN lookup, registration form, and one-click calculator prefill.
- **Calculation History (`/history`):** Tabbed Pricing, Yield, and Risk audit tables with ISIN filtering, sorting, and pagination.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot `4.2.0` (`webmvc`, `validation`, `actuator`, `data-jpa`), SpringDoc OpenAPI `3.2.1` |
| **Frontend** | React `19`, JavaScript (ES Modules), Vite, React Router `7`, Tailwind CSS `3.4` |
| **Database** | PostgreSQL `16` (`postgres:16-alpine`), Flyway migrations, Hibernate `ddl-auto: validate` |
| **DevOps & Deployment** | Multi-stage Dockerfiles (`maven:3.9.9-eclipse-temurin-21-alpine`, `eclipse-temurin:21-jre-alpine`, `node:22-alpine`, `nginxinc/nginx-unprivileged:1.30.6-alpine`), Docker Compose, Vercel, Render |
| **Testing & Benchmarking** | JUnit 5, Spring MockMvc, Testcontainers (`postgres:16-alpine`), Vitest `3`, React Testing Library `16`, JMH `1.37` (`-prof gc`) |

---

## Architecture

```mermaid
flowchart LR
    Browser["Browser Client"] -->|"HTTP :3000 (Prod) / :5173 (Dev)"| Nginx["Frontend Container (Nginx 1.30.6-alpine)"]
    Nginx -->|"Static SPA /index.html"| Browser
    Nginx -->|"/api/* Reverse Proxy"| Controller["Spring Boot REST Controllers"]
    Controller --> Service["BondAnalyticsService / BondPersistenceService"]
    Service --> Core["Pure Java Core Engine (BondPricer, YieldCalculator, RiskAnalyticsCalculator)"]
    Service --> Repo["Spring Data JPA Repositories"]
    Repo --> DB[("PostgreSQL 16 + Flyway")]
```

- **Production (`docker-compose.yml`):** Nginx serves the built React SPA and reverse-proxies `/api/` to `backend:8080` over the internal `bondforge-net` bridge network, keeping `backend` (`8080`) and `postgres` (`5432`) unexposed to the host.
- **Separated Deployments (Vercel + Render):** Frontend reads `VITE_API_BASE_URL` and calls the Render backend directly using environment-driven CORS (`CorsConfig`).

---

## Core Financial Engine

Located under `backend/src/main/java/com/yubi/bondforge/core/`:

- **Domain & Validation (`domain/`, `validation/`):** Immutable `Bond`, `MarketDataSnapshot`, `CashFlow`, `BondPricingResult`, and `BondRiskMetrics` records validated by `TermSheetValidator` (ISO 6166 ISIN + Luhn mod-10 checksum, ISO 4217 currency, date ordering, `ZERO_COUPON` rate `0`, positive discount factors).
- **Day-Count Engine (`daycount/`):** `DayCountCalculators` dispatches `ACT_ACT_ICMA` (using `ReferencePeriod` lists for stubs), `ACT_ACT_ISDA`, `ACT_360`, `ACT_365_FIXED`, `THIRTY_360_US`, and `THIRTY_E_360`.
- **Schedule Generator (`schedule/`):** `CashFlowScheduleGenerator` builds `BACKWARD` or `FORWARD` coupon schedules with stub detection, end-of-month preservation, `BusinessDayAdjuster`, and `HolidayCalendar`.
- **Precision & Pricing (`pricing/BigDecimalMath`, `BondPricer`):** Outputs round to `MathContext.DECIMAL128` (34 digits) while `lnGuard`/`expGuard` operate at 55-digit `GUARD_MC`. `BondPricer.PreparedPricing` precomputes the schedule, accrued interest, and cumulative time fractions once, applying 55-digit guarded discount-factor recurrence when consecutive period `yearFraction` values are identical and falling back to direct `expGuard` for stubs and irregular periods.
- **Yield & Risk (`YieldCalculator`, `RiskAnalyticsCalculator`):** `YieldCalculator` shares `PreparedPricing` across adaptive bracketing and safeguarded Newton-Raphson + bisection iterations; `RiskAnalyticsCalculator` reuses `PreparedPricing` across base pricing and ±1 bp DV01 perturbations.

---

## Project Structure

```text
BondForge/
├── backend/
│   ├── Dockerfile
│   ├── docker-compose.yml          # Backend-only local dev Compose (exposes 8080 & 5432)
│   ├── .env.example
│   ├── BENCHMARKS.md               # Stage 1 baseline & Stage 2 JMH results
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/yubi/bondforge/
│       │   │   ├── api/            # Controllers, DTOs, CorsConfig, JacksonConfig, GlobalExceptionHandler
│       │   │   ├── core/           # Pure Java domain, daycount, schedule, pricing, validation
│       │   │   └── persistence/    # JPA entities, repositories, BondPersistenceMapper
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/V1__init_schema.sql
│       └── test/                   # Unit, integration, Testcontainers, parity, and JMH benchmarks
├── frontend/
│   ├── Dockerfile                  # Node 22 Alpine build -> nginxinc/nginx-unprivileged:1.30.6-alpine
│   ├── nginx.conf                  # SPA fallback + /api/ reverse proxy + security headers
│   ├── vercel.json                 # Vercel SPA rewrite
│   ├── package.json
│   ├── vite.config.js              # Dev proxy /api -> http://localhost:8080
│   ├── src/
│   │   ├── api/                    # client.js, pricingApi.js, bondsApi.js, historyApi.js
│   │   ├── components/             # layout/, common/, bond/, calculators/
│   │   ├── constants/              # bondEnums.js
│   │   ├── pages/                  # Pricing, Yield, Risk, Bonds, BondDetail, History
│   │   └── utils/                  # String-based formatters.js & validators.js
│   └── tests/                      # Vitest + React Testing Library suite
├── docker-compose.yml              # Full-stack production Compose (postgres + backend + frontend)
├── .env.example                    # Root production Compose environment template
├── SUBMISSION.md                   # Challenge submission summary
└── README.md
```

---

## Getting Started

### Option 1: One-Command Full-Stack Startup (Docker Compose)

**Prerequisites:** Docker Engine / Docker Desktop with Docker Compose v2.

```bash
git clone https://github.com/Varni1512/BondForge.git
cd BondForge
cp .env.example .env
# Edit .env and set a strong POSTGRES_PASSWORD
docker compose up -d --build --wait
```

Access the application at **http://localhost:3000** (or `http://localhost:<FRONTEND_PORT>`).

Verify service health and stop without losing database data:
```bash
docker compose ps
docker compose stop       # Stop containers, keep state
docker compose down       # Remove containers, preserve bondforge_pgdata volume (do NOT use -v)
```

### Option 2: Local Development (Backend + Frontend Separately)

**Prerequisites:** Java 21, Maven 3.9+, Node.js 20+, Docker (for PostgreSQL).

1. **Start PostgreSQL (via backend dev Compose):**
   ```bash
   cd backend
   cp .env.example .env
   # Edit backend/.env and set POSTGRES_PASSWORD
   docker compose up -d postgres
   ```
2. **Run Spring Boot Backend:**
   ```bash
   cd backend
   SPRING_DATASOURCE_PASSWORD=<your_password> mvn spring-boot:run
   ```
3. **Run React Frontend:**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

**Local URLs:**
- Frontend (Vite dev server): `http://localhost:5173` (proxies `/api` to `http://localhost:8080`)
- Backend API: `http://localhost:8080`
- Backend Health: `http://localhost:8080/actuator/health`
- Swagger UI (local dev only): `http://localhost:8080/swagger-ui.html`

---

## Configuration & Environment Variables

| Variable | Scope | Default | Description |
|---|---|---|---|
| `FRONTEND_PORT` | Root Compose | `3000` | Host port mapped to Nginx container port `8080` |
| `POSTGRES_DB` | Compose | `bondforge` | PostgreSQL database name |
| `POSTGRES_USER` | Compose | `bondforge` | PostgreSQL username |
| `POSTGRES_PASSWORD` | Compose | *(required)* | PostgreSQL password (replace placeholder in `.env`) |
| `SPRING_DATASOURCE_URL` | Backend | `jdbc:postgresql://localhost:5432/bondforge` | JDBC PostgreSQL connection URL |
| `SPRING_DATASOURCE_USERNAME` | Backend | `bondforge` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | Backend | *(empty)* | Database password |
| `PORT` / `SERVER_PORT` | Backend | `8080` | HTTP port (`${PORT:${SERVER_PORT:8080}}`) |
| `CORS_ALLOWED_ORIGINS` | Backend | *(empty)* | Comma-separated exact allowed origins for `/api/**` |
| `SPRINGDOC_API_DOCS_ENABLED` | Backend | `true` (`false` in prod Compose) | Enable/disable `/v3/api-docs` |
| `SPRINGDOC_SWAGGER_UI_ENABLED` | Backend | `true` (`false` in prod Compose) | Enable/disable `/swagger-ui.html` |
| `VITE_API_BASE_URL` | Frontend | *(empty -> `/api`)* | Backend base origin for Vercel/cross-origin builds |

Never commit `.env` files (excluded by `.gitignore`).

---

## REST API Documentation

All monetary and analytics decimals are serialized as plain decimal strings (`JacksonConfig`). Errors follow RFC-7807 `ProblemDetail` (`400`, `404`, `409`, `422`, `503`).

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/v1/pricing/price` | Price bond (clean/dirty/accrued, per-100 quotes, cash-flow PVs); `persist` defaults `false` |
| `POST` | `/api/v1/pricing/yield` | Solve annualized YTM from `CLEAN` or `DIRTY` `targetPrice`; `persist` defaults `false` |
| `POST` | `/api/v1/pricing/risk` | Compute Macaulay/modified duration, convexity, DV01, DV01 per 100; `persist` defaults `false` |
| `POST` | `/api/v1/bonds` | Register a validated bond term sheet (`201 Created`) |
| `GET` | `/api/v1/bonds` | Paginated bond list (`page`, `size`, `sortBy`, `sortDir`) |
| `GET` | `/api/v1/bonds/{isin}` | Retrieve registered bond term sheet by ISIN |
| `GET` | `/api/v1/history/pricing` | Paginated pricing history (optional `isin` filter) |
| `GET` | `/api/v1/history/yields` | Paginated yield history (optional `isin` filter) |
| `GET` | `/api/v1/history/risk` | Paginated risk history (optional `isin` filter) |

**Example Pricing Request (`POST /api/v1/pricing/price`):**
```json
{
  "bond": {
    "isin": "US912828ZT04",
    "faceValue": "1000",
    "couponRate": "0.06",
    "issueDate": "2025-01-15",
    "maturityDate": "2030-01-15",
    "couponFrequency": "SEMI_ANNUAL",
    "dayCountConvention": "ACT_ACT_ICMA",
    "businessDayConvention": "UNADJUSTED",
    "endOfMonth": false,
    "currency": "USD"
  },
  "settlementDate": "2025-04-15",
  "marketYield": "0.05",
  "compoundingConvention": "PERIODIC",
  "scheduleOptions": { "direction": "BACKWARD", "holidays": [] },
  "persist": false
}
```
Returns `BondPriceResponse` with `dirtyPrice`, `accruedInterest`, `cleanPrice`, `*Per100`, and `cashFlowPresentValues[]`. Swagger UI (`/swagger-ui.html`) and OpenAPI (`/v3/api-docs`) are enabled in local dev and disabled in the root production Docker Compose configuration.

---

## Testing

```bash
# Backend unit, parity, MockMvc, and Testcontainers PostgreSQL integration tests
cd backend
mvn clean test

# Frontend unit and React Testing Library component tests
cd frontend
npm test
npm run build
```

**Verified Test Counts:**
- **Backend:** `77` tests passing (`0` failures, `0` errors, `0` skipped), covering day-count conventions, schedule generation, `BigDecimalMath`, `BondPricer`, `YieldCalculator`, `RiskAnalyticsCalculator`, `OptimizationParityTest` (`< 1E-28` relative pricing parity), `CorsConfigTest`, MockMvc controllers, and PostgreSQL 16 Testcontainers integration tests.
- **Frontend:** `31` tests passing across `11` Vitest + React Testing Library test files (API client, string formatters, validators, routing, calculators, bond registry, bond detail, and history pagination).

---

## Performance & Benchmarks

Measured with JMH `1.37` (`-prof gc`, `Mode.AverageTime`, `3 × 1s` warmup, `5 × 1s` measurement, `2` forks, `-Xms512m -Xmx512m -XX:+UseG1GC`) on Apple M5 (10 cores, 16 GiB RAM, macOS `27.2.1`, OpenJDK `21.0.11`). Full results are in [backend/BENCHMARKS.md](backend/BENCHMARKS.md).

| Benchmark | Baseline (`us/op`) | Optimized (`us/op`) | Speedup | Baseline Alloc (`B/op`) | Optimized Alloc (`B/op`) | Alloc Change |
|---|---:|---:|---:|---:|---:|---:|
| `BondPricerBenchmark.continuous5YearMidPeriod` | 107.850 | 35.849 | 3.01× | 550,477 | 233,200 | -57.6% |
| `BondPricerBenchmark.periodic5YearMidPeriod` | 185.067 | 43.555 | 4.25× | 834,769 | 251,908 | -69.8% |
| `BondPricerBenchmark.periodic30YearMonthly` | 6,763.543 | 262.116 | 25.80× | 26,470,823 | 1,192,414 | -95.5% |
| `RiskAnalyticsBenchmark.risk5YearPeriodic` | 554.294 | 124.595 | 4.45× | 2,543,236 | 611,653 | -76.0% |
| `RiskAnalyticsBenchmark.risk30YearMonthly` | 22,345.892 | 814.313 | 27.44× | 82,380,588 | 3,635,313 | -95.6% |
| `YieldCalculatorBenchmark.ytm5YearCleanPrice` | 1,613.910 | 309.568 | 5.21× | 7,014,171 | 1,454,002 | -79.3% |
| `YieldCalculatorBenchmark.ytmNearLowerBoundary` | 5,945.201 | 1,115.502 | 5.33× | 22,810,017 | 4,514,495 | -80.2% |
| `YieldCalculatorBenchmark.ytm30YearMonthly` | 60,982.536 | 1,829.081 | 33.34× | 217,604,650 | 7,423,365 | -96.6% |

> *Note: These are single-threaded in-memory microbenchmarks, not production HTTP throughput measurements.*

Run benchmarks from `backend/`:
```bash
cd backend
mvn -B test-compile exec:exec -Pbenchmark
```

---

## Deployment (Vercel + Render)

In addition to single-host Docker Compose, BondForge is configured for split cloud deployment:

- **Frontend (Vercel):**
  - Root Directory: `frontend` | Framework: `Vite` | Build: `npm run build` | Output: `dist`
  - [frontend/vercel.json](frontend/vercel.json) handles SPA rewrites to `/index.html`.
  - Set `VITE_API_BASE_URL` to your Render backend URL.
- **Backend & Database (Render):**
  - Managed PostgreSQL 16 + Docker Web Service (`Root Directory: backend`, `Dockerfile Path: Dockerfile`, `Health Check Path: /actuator/health`).
  - Set `SPRING_DATASOURCE_URL` in JDBC format (`jdbc:postgresql://<internal-host>:5432/<db>`), `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `CORS_ALLOWED_ORIGINS` (your exact Vercel origin), `SPRINGDOC_API_DOCS_ENABLED=false`, and `SPRINGDOC_SWAGGER_UI_ENABLED=false`. Spring Boot automatically binds Render's injected `PORT`.

---

## Engineering Decisions & Design Considerations

- **Pure `BigDecimal` vs `double`:** Eliminates floating-point drift at the cost of higher CPU/allocation per operation, mitigated via `PreparedPricing` schedule reuse and 55-digit `GUARD_MC` recurrence.
- **Unconstrained PostgreSQL `NUMERIC`:** Avoids `NUMERIC(38,18)` truncation of 34-digit `DECIMAL128` results.
- **Transaction Boundaries:** Financial calculations execute outside `@Transactional` blocks so slow compute never holds database connections open.
- **Validation & Error Contracts:** Structural Bean Validation (`400`), domain financial invariants (`422`), conflicts (`409`), missing ISIN (`404`), and persistence outages (`503`) all map to safe RFC-7807 `ProblemDetail` payloads without stack-trace leakage.

