# BondForge JMH Benchmarks (Baseline — Milestone 8 Stage 1)

This document describes the JMH microbenchmark suite for BondForge's core fixed-income analytics engine and records the Stage 1 baseline measurements prior to any performance optimization.

## 1. JMH Architecture & Isolation

- **Dependencies (`pom.xml`):**
  - `org.openjdk.jmh:jmh-core:1.37` (`<scope>test</scope>`)
  - `org.openjdk.jmh:jmh-generator-annprocess:1.37` (`<scope>test</scope>`)
- **Production artifact isolation:** Both JMH artifacts are scoped to `test`, so `mvn package` / `target/bondforge-1.0.0.jar` contains zero JMH classes or dependencies.
- **Test execution isolation:** Benchmark classes live under `src/test/java/com/yubi/bondforge/benchmark/` and do not use JUnit `@Test` annotations, so `mvn test` does not execute JMH benchmarks.
- **Maven `benchmark` profile (`pom.xml`):** Uses `org.codehaus.mojo:exec-maven-plugin:3.5.0` (`exec:exec`) with `<classpathScope>test</classpathScope>`, invoking `${java.home}/bin/java -classpath <test-classpath> org.openjdk.jmh.Main -prof gc -rf json -rff target/jmh-results.json`.

## 2. Benchmark Configuration & Environment

### JMH Parameters
- **JMH Version:** `1.37`
- **Modes:** `Mode.Throughput` (`ops/us`) and `Mode.AverageTime` (`us/op`)
- **Output Time Unit:** `TimeUnit.MICROSECONDS`
- **Warmup:** 3 iterations × 1 s
- **Measurement:** 5 iterations × 1 s
- **Forks:** 2 (`-Xms512m -Xmx512m -XX:+UseG1GC`)
- **Threads:** 1
- **Profilers:** `gc` (`-prof gc`, reporting `gc.alloc.rate.norm` in `B/op`)
- **Result file:** `target/jmh-results.json`

### Host Environment
- **CPU:** Apple M5 (10 cores)
- **Memory:** 16 GiB (`17,179,869,184` bytes)
- **OS:** macOS 27.2.1 (Build `26B131`)
- **JDK:** OpenJDK 21.0.11 (`OpenJDK 64-Bit Server VM Homebrew, build 21.0.11, mixed mode, sharing`)

## 3. Execution Commands

Run unit and integration tests (does not run JMH):
```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home mvn clean test
```

Verify JMH is absent from the packaged Spring Boot JAR:
```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home mvn clean package -DskipTests
jar tf target/bondforge-1.0.0.jar | grep -i jmh || echo "NO_JMH_IN_JAR"
```

Run the full JMH baseline suite with GC allocation profiling:
```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home mvn -B test-compile exec:exec -Pbenchmark
```

Run a subset of benchmarks (passing a JMH regex filter via `-Dexec.args` or directly):
```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -B test-compile exec:exec -Pbenchmark -Dexec.args="-classpath %classpath org.openjdk.jmh.Main DayCountBenchmark -prof gc"
```

## 4. Benchmark Scenarios

| Class | Method | Scenario |
|---|---|---|
| `DayCountBenchmark` | `actActIcmaRegular` | `ACT_ACT_ICMA` year fraction on a regular semi-annual period |
| `DayCountBenchmark` | `actActIcmaLongStub` | `ACT_ACT_ICMA` year fraction on a long first stub period |
| `DayCountBenchmark` | `actActIsdaCrossYear` | `ACT_ACT_ISDA` year fraction across a leap/non-leap year boundary |
| `DayCountBenchmark` | `thirty360Us` | `THIRTY_360_US` year fraction across multi-year dates |
| `ScheduleBenchmark` | `semiAnnual5Year` | 5-year semi-annual schedule generation |
| `ScheduleBenchmark` | `monthly30Year` | 30-year monthly schedule generation (360 periods) |
| `ScheduleBenchmark` | `simultaneousLongStubs` | Schedule generation with both long first and long last stubs |
| `BondPricerBenchmark` | `periodic5YearMidPeriod` | 5-year semi-annual bond pricing settled mid-period (periodic compounding) |
| `BondPricerBenchmark` | `continuous5YearMidPeriod` | 5-year semi-annual bond pricing settled mid-period (continuous compounding) |
| `BondPricerBenchmark` | `periodic30YearMonthly` | 30-year monthly bond pricing (360 cash flows, periodic compounding) |
| `YieldCalculatorBenchmark` | `ytm5YearCleanPrice` | YTM root-finding from clean price on a 5-year semi-annual bond |
| `YieldCalculatorBenchmark` | `ytm30YearMonthly` | YTM root-finding from clean price on a 30-year monthly bond |
| `YieldCalculatorBenchmark` | `ytmNearLowerBoundary` | YTM root-finding near the lower yield boundary |
| `RiskAnalyticsBenchmark` | `risk5YearPeriodic` | Full risk analytics (Macaulay/Modified duration, convexity, DV01) on a 5-year bond |
| `RiskAnalyticsBenchmark` | `risk30YearMonthly` | Full risk analytics on a 30-year monthly bond (360 cash flows) |

## 5. Baseline Results (`target/jmh-results.json`)

| Benchmark | Avg Time (`us/op` ± 99.9% CI) | Throughput (`ops/us` ± 99.9% CI) | Alloc Rate Norm (`B/op` in `avgt`) |
|---|---:|---:|---:|
| `DayCountBenchmark.actActIcmaRegular` | 0.067 ± 0.002 | 15.492 ± 0.602 | 408.000 ± 0.000 |
| `DayCountBenchmark.actActIsdaCrossYear` | 0.084 ± 0.008 | 12.381 ± 0.388 | 704.001 ± 0.000 |
| `DayCountBenchmark.thirty360Us` | 0.568 ± 0.049 | 1.764 ± 0.327 | 4,640.004 ± 0.000 |
| `DayCountBenchmark.actActIcmaLongStub` | 0.817 ± 0.063 | 1.293 ± 0.146 | 6,240.006 ± 25.499 |
| `ScheduleBenchmark.simultaneousLongStubs` | 2.834 ± 0.137 | 0.378 ± 0.005 | 20,592.020 ± 0.001 |
| `ScheduleBenchmark.semiAnnual5Year` | 8.062 ± 0.113 | 0.134 ± 0.005 | 60,296.056 ± 0.001 |
| `ScheduleBenchmark.monthly30Year` | 45.368 ± 12.547 | 0.026 ± 0.001 | 277,656.315 ± 0.086 |
| `BondPricerBenchmark.continuous5YearMidPeriod` | 107.850 ± 5.470 | 0.009 ± 0.001 | 550,476.745 ± 19.106 |
| `BondPricerBenchmark.periodic5YearMidPeriod` | 185.067 ± 24.335 | 0.006 ± 0.000 | 834,769.280 ± 25.577 |
| `BondPricerBenchmark.periodic30YearMonthly` | 6,763.543 ± 658.889 | 0.000 ± 0.000 | 26,470,822.662 ± 4.640 |
| `RiskAnalyticsBenchmark.risk5YearPeriodic` | 554.294 ± 8.254 | 0.002 ± 0.000 | 2,543,235.846 ± 0.082 |
| `RiskAnalyticsBenchmark.risk30YearMonthly` | 22,345.892 ± 274.748 | 0.000 ± 0.000 | 82,380,588.041 ± 52.225 |
| `YieldCalculatorBenchmark.ytm5YearCleanPrice` | 1,613.910 ± 42.714 | 0.001 ± 0.000 | 7,014,171.146 ± 0.294 |
| `YieldCalculatorBenchmark.ytmNearLowerBoundary` | 5,945.201 ± 107.009 | 0.000 ± 0.000 | 22,810,016.974 ± 0.798 |
| `YieldCalculatorBenchmark.ytm30YearMonthly` | 60,982.536 ± 3,057.222 | 0.000 ± 0.000 | 217,604,649.565 ± 70.850 |

## 6. Key Observations & Limitations

- **Primary bottleneck:** Multi-millisecond latencies and multi-megabyte per-operation allocations are concentrated in 30-year monthly pricing (`6.76 ms`, `26.47 MB/op`), risk analytics (`22.35 ms`, `82.38 MB/op`), and YTM root-finding (`60.98 ms`, `217.60 MB/op`), driven by repeated `DECIMAL128` `BigDecimal` transcendental operations (`exp`, `ln`, `pow`) and per-iteration schedule/day-count work.
- **Throughput unit formatting:** Because `@OutputTimeUnit(TimeUnit.MICROSECONDS)` is used for both modes, operations taking > 2 ms report `0.000 ops/us` when rounded to 3 decimal places in JMH's summary table; `AverageTime` (`us/op`) provides the exact sub-microsecond-to-millisecond resolution for all 15 scenarios.
- **Scope:** These are single-threaded, CPU-bound in-memory microbenchmarks; HTTP serialization, Spring MVC dispatch, and PostgreSQL persistence are excluded.

---

## 7. Stage 2 Optimization Results & Before/After Comparison

### Optimizations Implemented
1. **`BigDecimalMath` & `BondPricer.PreparedPricing`:**
   - Added package-private 55-digit guard helpers (`lnGuard`, `expGuard`, `GUARD_MC`) in `BigDecimalMath`.
   - Precomputed `ln(base)` once per pricing pass rather than once per cash flow.
   - Added guarded discount-factor recurrence (`dfGuard = dfGuard * stepFactorGuard` at 55-digit `GUARD_MC`, rounded to `DECIMAL128`) strictly when consecutive periods have identical `yearFraction`, falling back to direct `expGuard` evaluation for stubs and irregular day-count periods (`ACT_ACT_ISDA`, `ACT_365_FIXED`).
2. **`YieldCalculator`:**
   - Precomputes the schedule, `accruedInterest`, `cumulativeTaus`, `stepTaus`, and `totalAmounts` once via `BondPricer.prepare(...)` instead of regenerating the schedule on every bracketing and Newton iteration.
   - Uses lightweight `dirtyPrice(...)` during bracketing and single-pass `dirtyPriceAndWeightedSum(...)` during Newton-Raphson iterations without allocating `List<CashFlowPresentValue>`.
3. **`RiskAnalyticsCalculator`:**
   - Shares a single `BondPricer.PreparedPricing` across base pricing and the ±1 bp DV01 perturbations, evaluating `dirtyPrice(...)` directly for `yieldUp` and `yieldDown`.

### Before / After Comparison (`Mode.AverageTime` & `gc.alloc.rate.norm`)

| Benchmark | Baseline `avgt` (`us/op`) | Stage 2 `avgt` (`us/op`) | Latency Change | Baseline Alloc (`B/op`) | Stage 2 Alloc (`B/op`) | Alloc Change |
|---|---:|---:|---:|---:|---:|---:|
| `DayCountBenchmark.actActIcmaRegular` | 0.067 ± 0.002 | 0.066 ± 0.001 | within noise | 408.000 | 408.000 | 0.0% |
| `DayCountBenchmark.actActIsdaCrossYear` | 0.084 ± 0.008 | 0.082 ± 0.003 | within noise | 704.001 | 704.001 | 0.0% |
| `DayCountBenchmark.thirty360Us` | 0.568 ± 0.049 | 0.595 ± 0.105 | within noise | 4,640.004 | 5,024.004 | within noise |
| `DayCountBenchmark.actActIcmaLongStub` | 0.817 ± 0.063 | 0.675 ± 0.010 | within noise | 6,240.006 | 5,544.005 | within noise |
| `ScheduleBenchmark.simultaneousLongStubs` | 2.834 ± 0.137 | 2.508 ± 0.266 | within noise | 20,592.020 | 19,404.017 | within noise |
| `ScheduleBenchmark.semiAnnual5Year` | 8.062 ± 0.113 | 7.767 ± 0.419 | within noise | 60,296.056 | 60,296.054 | 0.0% |
| `ScheduleBenchmark.monthly30Year` | 45.368 ± 12.547 | 38.631 ± 0.298 | within noise | 277,656.315 | 277,656.268 | 0.0% |
| `BondPricerBenchmark.continuous5YearMidPeriod` | 107.850 ± 5.470 | 35.849 ± 2.146 | **-66.8%** (3.01×) | 550,476.745 | 233,200.248 | **-57.6%** |
| `BondPricerBenchmark.periodic5YearMidPeriod` | 185.067 ± 24.335 | 43.555 ± 0.576 | **-76.5%** (4.25×) | 834,769.280 | 251,908.302 | **-69.8%** |
| `BondPricerBenchmark.periodic30YearMonthly` | 6,763.543 ± 658.889 | 262.116 ± 14.138 | **-96.1%** (25.80×) | 26,470,822.662 | 1,192,413.812 | **-95.5%** |
| `RiskAnalyticsBenchmark.risk5YearPeriodic` | 554.294 ± 8.254 | 124.595 ± 3.093 | **-77.5%** (4.45×) | 2,543,235.846 | 611,652.862 | **-76.0%** |
| `RiskAnalyticsBenchmark.risk30YearMonthly` | 22,345.892 ± 274.748 | 814.313 ± 12.095 | **-96.4%** (27.44×) | 82,380,588.041 | 3,635,313.460 | **-95.6%** |
| `YieldCalculatorBenchmark.ytm5YearCleanPrice` | 1,613.910 ± 42.714 | 309.568 ± 4.805 | **-80.8%** (5.21×) | 7,014,171.146 | 1,454,002.139 | **-79.3%** |
| `YieldCalculatorBenchmark.ytmNearLowerBoundary` | 5,945.201 ± 107.009 | 1,115.502 ± 10.357 | **-81.2%** (5.33×) | 22,810,016.974 | 4,514,494.538 | **-80.2%** |
| `YieldCalculatorBenchmark.ytm30YearMonthly` | 60,982.536 ± 3,057.222 | 1,829.081 ± 40.219 | **-97.0%** (33.34×) | 217,604,649.565 | 7,423,365.434 | **-96.6%** |

### Stage 2 Throughput (`Mode.Throughput`, `ops/us`)
- `BondPricerBenchmark.continuous5YearMidPeriod`: `0.029 ± 0.002` (was `0.009 ± 0.001`)
- `BondPricerBenchmark.periodic5YearMidPeriod`: `0.024 ± 0.000` (was `0.006 ± 0.000`)
- `BondPricerBenchmark.periodic30YearMonthly`: `0.004 ± 0.000` (was `0.000 ± 0.000`)
- `RiskAnalyticsBenchmark.risk5YearPeriodic`: `0.008 ± 0.000` (was `0.002 ± 0.000`)
- `RiskAnalyticsBenchmark.risk30YearMonthly`: `0.001 ± 0.000` (was `0.000 ± 0.000`)
- `YieldCalculatorBenchmark.ytm5YearCleanPrice`: `0.003 ± 0.000` (was `0.001 ± 0.000`)
- `YieldCalculatorBenchmark.ytmNearLowerBoundary`: `0.001 ± 0.000` (was `0.000 ± 0.000`)
- `YieldCalculatorBenchmark.ytm30YearMonthly`: `0.001 ± 0.000` (was `0.000 ± 0.000`)
