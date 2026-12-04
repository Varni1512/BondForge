package com.yubi.bondforge.benchmark;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.pricing.BondPricer;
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
import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@BenchmarkMode({Mode.Throughput, Mode.AverageTime})
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(value = 2, jvmArgsAppend = {"-Xms512m", "-Xmx512m", "-XX:+UseG1GC"})
public class BondPricerBenchmark {

    private Bond bond5Year;
    private Bond bond30YearMonthly;
    private MarketDataSnapshot periodic5Y;
    private MarketDataSnapshot continuous5Y;
    private MarketDataSnapshot periodic30Y;

    @Setup(Level.Trial)
    public void setup() {
        bond5Year = Bond.builder()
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

        periodic5Y = new MarketDataSnapshot(
                LocalDate.of(2025, 4, 15), new BigDecimal("0.05"), 2, CompoundingConvention.PERIODIC);
        continuous5Y = new MarketDataSnapshot(
                LocalDate.of(2025, 4, 15), new BigDecimal("0.05"), null, CompoundingConvention.CONTINUOUS);
        periodic30Y = new MarketDataSnapshot(
                LocalDate.of(2025, 4, 20), new BigDecimal("0.052"), 12, CompoundingConvention.PERIODIC);
    }

    @Benchmark
    public BondPricingResult periodic5YearMidPeriod() {
        return BondPricer.price(bond5Year, periodic5Y);
    }

    @Benchmark
    public BondPricingResult continuous5YearMidPeriod() {
        return BondPricer.price(bond5Year, continuous5Y);
    }

    @Benchmark
    public BondPricingResult periodic30YearMonthly() {
        return BondPricer.price(bond30YearMonthly, periodic30Y);
    }
}
