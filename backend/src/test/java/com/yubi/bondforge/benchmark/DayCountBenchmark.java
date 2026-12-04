package com.yubi.bondforge.benchmark;

import com.yubi.bondforge.core.daycount.DayCountCalculator;
import com.yubi.bondforge.core.daycount.DayCountCalculators;
import com.yubi.bondforge.core.daycount.DayCountContext;
import com.yubi.bondforge.core.daycount.ReferencePeriod;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@BenchmarkMode({Mode.Throughput, Mode.AverageTime})
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(value = 2, jvmArgsAppend = {"-Xms512m", "-Xmx512m", "-XX:+UseG1GC"})
public class DayCountBenchmark {

    private DayCountCalculator icma;
    private DayCountCalculator isda;
    private DayCountCalculator thirty360;

    private LocalDate regStart;
    private LocalDate regEnd;
    private DayCountContext regCtx;

    private LocalDate stubStart;
    private LocalDate stubEnd;
    private DayCountContext longStubCtx;

    private LocalDate isdaStart;
    private LocalDate isdaEnd;

    @Setup(Level.Trial)
    public void setup() {
        icma = DayCountCalculators.forConvention(DayCountConvention.ACT_ACT_ICMA);
        isda = DayCountCalculators.forConvention(DayCountConvention.ACT_ACT_ISDA);
        thirty360 = DayCountCalculators.forConvention(DayCountConvention.THIRTY_360_US);

        regStart = LocalDate.of(2025, 1, 15);
        regEnd = LocalDate.of(2025, 4, 15);
        regCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                new ReferencePeriod(LocalDate.of(2025, 1, 15), LocalDate.of(2025, 7, 15)));

        stubStart = LocalDate.of(2024, 11, 1);
        stubEnd = LocalDate.of(2025, 6, 15);
        longStubCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                List.of(
                        new ReferencePeriod(LocalDate.of(2024, 6, 15), LocalDate.of(2024, 12, 15)),
                        new ReferencePeriod(LocalDate.of(2024, 12, 15), LocalDate.of(2025, 6, 15))
                ));

        isdaStart = LocalDate.of(2024, 7, 1);
        isdaEnd = LocalDate.of(2025, 4, 1);
    }

    @Benchmark
    public BigDecimal actActIcmaRegular() {
        return icma.yearFraction(regStart, regEnd, regCtx);
    }

    @Benchmark
    public BigDecimal actActIcmaLongStub() {
        return icma.yearFraction(stubStart, stubEnd, longStubCtx);
    }

    @Benchmark
    public BigDecimal actActIsdaCrossYear() {
        return isda.yearFraction(isdaStart, isdaEnd);
    }

    @Benchmark
    public BigDecimal thirty360Us() {
        return thirty360.yearFraction(isdaStart, isdaEnd);
    }
}
