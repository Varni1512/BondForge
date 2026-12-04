# BondForge

High-precision fixed-income bond pricing, yield-to-maturity, risk analytics, and calculation persistence platform.

## Repository Structure

```text
BondForge/
├── backend/       # Spring Boot 4 / Java 21 / PostgreSQL / Flyway API & core pricing engine
├── frontend/      # React + JavaScript + Vite + Tailwind CSS UI (Milestone 9)
├── README.md
└── .gitignore
```

## Backend (`backend/`)

### Prerequisites
- Java 21
- Maven 3.9+
- Docker (for Testcontainers or PostgreSQL via Docker Compose)

### Run Tests
```bash
cd backend
mvn clean test
```

### Package & Run Locally
```bash
cd backend
mvn clean package -DskipTests
java -jar target/bondforge-1.0.0.jar
```

### Run with Docker Compose (PostgreSQL + Backend)
```bash
cd backend
cp .env.example .env
# Edit .env and set POSTGRES_PASSWORD
docker compose up --build
```

### Run JMH Benchmarks
```bash
cd backend
mvn -B test-compile exec:exec -Pbenchmark
```
See [backend/BENCHMARKS.md](backend/BENCHMARKS.md) for benchmark scenarios and results.

## Frontend (`frontend/`)

### Prerequisites
- Node.js 20+ and npm

### Development & Build
```bash
cd frontend
npm install
npm run dev      # Starts Vite dev server (proxies /api to http://localhost:8080)
npm run build    # Production bundle output in frontend/dist/
npm test         # Run frontend unit/component tests
```
