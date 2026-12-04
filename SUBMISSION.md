# BondForge

- **Submission Header:** Problem 1 — High-Precision Bond Pricing Engine
- **Candidate Name:** Patel Varnikumar Rajendrakumar
- **Institution & Roll Identifier:** Vellore Institute of Technology | 23BAI10974
- **GitHub Repository Link:** https://github.com/Varni1512/BondForge
- **Target Commit Hash:** 11e8266efb703896666cd7f807d25bff06942b15

## 1. Problem Definition

Fixed-income bond valuation suffers from silent IEEE-754 floating-point drift across multi-period discounting, stub accrual, and root-finding. BondForge computes deterministic high-precision prices, Yield to Maturity (YTM), and risk analytics (Macaulay duration, modified duration, convexity, DV01) for fixed-rate bonds while preserving exact `BigDecimal` precision across REST APIs, PostgreSQL persistence, and the web UI.

## 2. Solution Approach with usecase

BondForge separates a pure-Java `BigDecimal` core engine (`com.yubi.bondforge.core`) from Spring Boot REST controllers, PostgreSQL/Flyway persistence, and a React frontend.

**Use case:** An analyst registers a bond term sheet (`POST /api/v1/bonds`), prefills it into the Pricing, Yield, or Risk calculator, computes clean/dirty prices, accrued interest, cash-flow PVs, YTM, or DV01 with optional persistence (`persist=false` default; `persist=true` links `bond_id` when registered), and audits records in `/history`.

## 3. User Interface Design wherever applicable

The React + Vite + Tailwind CSS UI (`frontend/`) uses a restrained institutional palette (`#F7F8FA` background, `#FFFFFF` cards, `#252B36` text, `#3B6EA8` accent) across `/pricing`, `/yield`, `/risk`, `/bonds`, `/bonds/:isin`, and `/history`. Decimal inputs and `BigDecimal` plain-string responses use string-based formatting (`formatters.js`) without `Number`/`parseFloat` rounding, exposing raw values on hover with responsive layouts, scrollable tables, and RFC-7807 `AlertBanner` errors.

## 4. System Architecture & Technical Approach

Production (`docker-compose.yml`) runs three containers on `bondforge-net`:
1. **`frontend` (`nginxinc/nginx-unprivileged:1.30.6-alpine`, UID 101):** Serves Vite static assets on port `3000` with SPA `try_files` fallback and same-origin `/api/` proxy to `backend:8080`.
2. **`backend` (`eclipse-temurin:21-jre-alpine`):** Spring Boot `4.2.0` (Java 21) exposing `/api/v1/pricing/*`, `/api/v1/bonds/*`, and `/api/v1/history/*`, Swagger disabled, plain-string `BigDecimal` serialization (`JacksonConfig`), and Flyway `V1__init_schema.sql` using unconstrained PostgreSQL `NUMERIC`.
3. **`postgres` (`postgres:16-alpine`):** Internal network only with volume `bondforge_pgdata`.

Core math outputs `DECIMAL128` (34 digits) using 55-digit `GUARD_MC` (`lnGuard`/`expGuard`). `BondPricer.PreparedPricing` precomputes schedules and `cumulativeTaus` once, applying 55-digit guarded recurrence only when consecutive `stepTau` values match and falling back to `expGuard` for stubs and irregular day counts (`ACT_ACT_ISDA`, `ACT_365_FIXED`).

## 5. Invariants, Concurrency & Edge Conditions

- **Invariants:** `TermSheetValidator` enforces ISO 6166 ISIN + Luhn checksum, ISO 4217 currency, `faceValue > 0`, `ZERO_COUPON` `couponRate == 0`, date order, and positive discount factors. Supported day counts: `ACT_ACT_ICMA` (stub reference periods), `ACT_ACT_ISDA`, `ACT_360`, `ACT_365_FIXED`, `THIRTY_360_US`, `THIRTY_E_360`, with `BACKWARD`/`FORWARD` schedules, EOM, and `HolidayCalendar`.
- **Edge cases:** `YieldCalculator` uses adaptive bracketing + safeguarded Newton-Raphson/bisection (supporting negative yields); `RiskAnalyticsCalculator` falls back to one-sided forward differences when `y - 1bp` crosses the lower domain bound.
- **Concurrency & Persistence:** `PreparedPricing` is immutable; calculations run outside `@Transactional`; `BondPersistenceService` enforces whitelisted `sortBy` fields and `size <= 100`.
- **Tests:** `74` backend tests pass (`mvn clean test`, including `OptimizationParityTest` `< 1E-28` relative pricing parity and PostgreSQL 16 Testcontainers) and `29` frontend tests pass (`npm test`, 11 Vitest/RTL files).

## 6. Empirical Benchmarks & Performance Metrics

Single-threaded JMH `1.37` microbenchmarks (`-prof gc`, `3 × 1s` warmup, `5 × 1s` measurement, `2` forks, `-Xms512m -Xmx512m -XX:+UseG1GC`) on Apple M5 (10 cores, 16 GiB RAM, macOS `27.2.1`, OpenJDK `21.0.11`) measured (`backend/BENCHMARKS.md`):
- **30Y Monthly Pricing:** `6,763.543` → `262.116 us/op` (**25.80× speedup**), `26.47` → `1.19 MB/op`
- **30Y Monthly Risk:** `22,345.892` → `814.313 us/op` (**27.44× speedup**), `82.38` → `3.64 MB/op`
- **30Y Monthly YTM:** `60,982.536` → `1,829.081 us/op` (**33.34× speedup**), `217.60` → `7.42 MB/op` (**96.6% allocation reduction**)

These are single-threaded in-memory microbenchmarks, not production HTTP throughput measurements.

## 7. Trade-Off Analysis & Scalability Limits

Pure `BigDecimal` (`DECIMAL128` + 55-digit guard) and unconstrained PostgreSQL `NUMERIC` prioritize exactness over raw throughput; same-origin Nginx proxying avoids CORS while coupling to Compose service `backend`. At 10× scale, CPU-bound multi-period `YieldCalculator` solves (`~1.83 ms`, `7.42 MB/op`) and offset-based `/api/v1/history/*` pagination become bottlenecks. **Proposed (not implemented) remediations:** `PreparedPricing` caching by term-sheet hash, bounded worker-pool isolation for batch analytics, keyset pagination, and time-partitioned history tables.

## 8. AI Assistance Audit Log (Mandatory)

Antigravity/Gemini assisted with implementation, JMH setup, frontend UI, Dockerization, and read-only audits; Varnikumar Patel owned architecture decisions, stage approvals, live verification, and all Git commits/pushes. Three verified AI flaws diagnosed and fixed:
1. **JMH `exec:java` classpath bug:** Forked JMH JVMs failed with `ClassNotFoundException: ForkedMain` (`plexus-classworlds` classpath); fixed using `exec:exec` with `-classpath <test-classpath>`.
2. **Absolute vs relative `DECIMAL128` tolerance:** `OptimizationParityTest` failed at `y = -1.85` (`price ~5.05e13`, `diff = 8E-20` = 1.6 ULPs) under `1E-28` absolute tolerance; corrected to relative tolerance (`1.58E-33` relative diff).
3. **Router context breakage in tests:** Adding `useLocation()` in `CalculatorWorkspace` broke standalone calculator tests; caught by `vitest run` and fixed with `<MemoryRouter>`.
