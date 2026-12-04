package com.yubi.bondforge.benchmark;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.CashFlow;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.schedule.CashFlowScheduleGenerator;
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
public class ScheduleBenchmark {

    private Bond bond5YearSemiAnnual;
    private Bond bond30YearMonthly;
    private Bond bondSimultaneousLongStubs;

    @Setup(Level.Trial)
    public void setup() {
        bond5YearSemiAnnual = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        bond30YearMonthly = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.055"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2055, 1, 15))
                .couponFrequency(CouponFrequency.MONTHLY)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        bondSimultaneousLongStubs = Bond.builder()
                .isin("GB0002634946")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2024, 11, 1))
                .firstCouponDate(LocalDate.of(2025, 6, 15))
                .penultimateCouponDate(LocalDate.of(2025, 12, 15))
                .maturityDate(LocalDate.of(2026, 9, 1))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();
    }

    @Benchmark
    public List<CashFlow> semiAnnual5Year() {
        return CashFlowScheduleGenerator.generate(bond5YearSemiAnnual);
    }

    @Benchmark
    public List<CashFlow> monthly30Year() {
        return CashFlowScheduleGenerator.generate(bond30YearMonthly);
    }

    @Benchmark
    public List<CashFlow> simultaneousLongStubs() {
        return CashFlowScheduleGenerator.generate(bondSimultaneousLongStubs);
    }
}
