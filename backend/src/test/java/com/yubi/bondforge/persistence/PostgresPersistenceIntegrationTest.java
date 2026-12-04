package com.yubi.bondforge.persistence;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.pricing.BondPricer;
import com.yubi.bondforge.core.pricing.RiskAnalyticsCalculator;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import com.yubi.bondforge.persistence.entity.BondEntity;
import com.yubi.bondforge.persistence.entity.PricingRecordEntity;
import com.yubi.bondforge.persistence.entity.RiskRecordEntity;
import com.yubi.bondforge.persistence.entity.YieldRecordEntity;
import com.yubi.bondforge.persistence.mapper.BondPersistenceMapper;
import com.yubi.bondforge.persistence.repository.BondRepository;
import com.yubi.bondforge.persistence.repository.PricingRecordRepository;
import com.yubi.bondforge.persistence.repository.RiskRecordRepository;
import com.yubi.bondforge.persistence.repository.YieldRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PostgresPersistenceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private BondRepository bondRepository;

    @Autowired
    private PricingRecordRepository pricingRecordRepository;

    @Autowired
    private YieldRecordRepository yieldRecordRepository;

    @Autowired
    private RiskRecordRepository riskRecordRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void cleanTables() {
        riskRecordRepository.deleteAll();
        yieldRecordRepository.deleteAll();
        pricingRecordRepository.deleteAll();
        bondRepository.deleteAll();
    }

    @Test
    void persistsAndRetrievesAllEntitiesWithExact34DigitDecimal128Precision() {
        // 34-significant-digit positive, negative, and very small BigDecimal values
        BigDecimal exact34DigitFace = new BigDecimal("12345678901234567890.12345678901234");
        BigDecimal negativeCoupon = new BigDecimal("-0.0000000000000000000000000000000123");

        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(exact34DigitFace)
                .couponRate(negativeCoupon)
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .currency("USD")
                .build();

        BondEntity savedBond = bondRepository.saveAndFlush(BondPersistenceMapper.toEntity(bond));
        BondEntity loadedBond = bondRepository.findByIsin("US912828ZT04").orElseThrow();

        assertEquals(0, exact34DigitFace.compareTo(loadedBond.getFaceValue()));
        assertEquals(0, negativeCoupon.compareTo(loadedBond.getCouponRate()));
        assertNull(loadedBond.getFirstCouponDate());
        assertNull(loadedBond.getPenultimateCouponDate());
        assertNotNull(loadedBond.getCreatedAt());

        // Real pricing & risk results persisted with unconstrained NUMERIC
        Bond stdBond = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2027, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();
        MarketDataSnapshot market = new MarketDataSnapshot(
                LocalDate.of(2025, 4, 15), new BigDecimal("0.05"));
        BondPricingResult pricing = BondPricer.price(stdBond, market);
        BondRiskMetrics metrics = RiskAnalyticsCalculator.calculate(stdBond, market);

        PricingRecordEntity savedPricing = pricingRecordRepository.saveAndFlush(
                BondPersistenceMapper.toPricingEntity(pricing, ScheduleDirection.BACKWARD, savedBond.getId()));
        PricingRecordEntity loadedPricing = pricingRecordRepository.findById(savedPricing.getId()).orElseThrow();
        assertEquals(0, pricing.dirtyPrice().compareTo(loadedPricing.getDirtyPrice()));
        assertEquals(0, pricing.accruedInterest().compareTo(loadedPricing.getAccruedInterest()));
        assertEquals(0, pricing.cleanPrice().compareTo(loadedPricing.getCleanPrice()));

        YieldRecordEntity savedYield = yieldRecordRepository.saveAndFlush(
                BondPersistenceMapper.toYieldEntity(
                        stdBond.isin(), LocalDate.of(2025, 4, 15), pricing.cleanPrice(),
                        "CLEAN", CompoundingConvention.CONTINUOUS, null,
                        new BigDecimal("0.04999999999999999999999998464939746"), savedBond.getId()));
        YieldRecordEntity loadedYield = yieldRecordRepository.findById(savedYield.getId()).orElseThrow();
        assertNull(loadedYield.getCompoundingFrequency());
        assertEquals(0, new BigDecimal("0.04999999999999999999999998464939746")
                .compareTo(loadedYield.getYieldToMaturity()));

        RiskRecordEntity savedRisk = riskRecordRepository.saveAndFlush(
                BondPersistenceMapper.toRiskEntity(pricing, metrics, savedBond.getId()));
        RiskRecordEntity loadedRisk = riskRecordRepository.findById(savedRisk.getId()).orElseThrow();
        assertEquals(0, metrics.macaulayDuration().compareTo(loadedRisk.getMacaulayDuration()));
        assertEquals(0, metrics.convexity().compareTo(loadedRisk.getConvexity()));
        assertEquals(0, metrics.dv01().compareTo(loadedRisk.getDv01()));
    }

    @Test
    void deletingBondSetsHistoricalBondIdToNullWithoutDeletingHistory() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .firstCouponDate(LocalDate.of(2025, 7, 15))
                .penultimateCouponDate(LocalDate.of(2026, 7, 15))
                .maturityDate(LocalDate.of(2027, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        BondEntity savedBond = bondRepository.saveAndFlush(BondPersistenceMapper.toEntity(bond));
        BondPricingResult pricing = BondPricer.price(bond,
                new MarketDataSnapshot(LocalDate.of(2025, 4, 15), new BigDecimal("0.05")));

        PricingRecordEntity savedPricing = pricingRecordRepository.saveAndFlush(
                BondPersistenceMapper.toPricingEntity(pricing, ScheduleDirection.BACKWARD, savedBond.getId()));

        bondRepository.deleteById(savedBond.getId());
        bondRepository.flush();

        assertTrue(bondRepository.findByIsin("US912828ZT04").isEmpty());
        PricingRecordEntity retained = pricingRecordRepository.findById(savedPricing.getId()).orElseThrow();
        assertNull(retained.getBondId());
        assertEquals("US912828ZT04", retained.getIsin());
        assertEquals(1, pricingRecordRepository.findByIsin("US912828ZT04", PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void transactionRollbackLeavesNoPartiallyPersistedRecords() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        assertThrows(RuntimeException.class, () -> transactionTemplate.executeWithoutResult(status -> {
            bondRepository.saveAndFlush(BondPersistenceMapper.toEntity(bond));
            throw new IllegalStateException("Simulated mid-transaction failure");
        }));

        assertTrue(bondRepository.findByIsin("US912828ZT04").isEmpty());
    }
}
