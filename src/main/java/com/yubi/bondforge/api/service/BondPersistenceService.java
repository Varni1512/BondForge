package com.yubi.bondforge.api.service;

import com.yubi.bondforge.api.dto.BondSummaryResponse;
import com.yubi.bondforge.api.dto.BondTermSheetRequest;
import com.yubi.bondforge.api.dto.PageResponse;
import com.yubi.bondforge.api.dto.PricingHistoryResponse;
import com.yubi.bondforge.api.dto.RiskHistoryResponse;
import com.yubi.bondforge.api.dto.YieldHistoryResponse;
import com.yubi.bondforge.api.exception.BondNotFoundException;
import com.yubi.bondforge.api.exception.DuplicateBondException;
import com.yubi.bondforge.api.mapper.BondApiMapper;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import com.yubi.bondforge.core.validation.TermSheetValidator;
import com.yubi.bondforge.persistence.entity.BondEntity;
import com.yubi.bondforge.persistence.entity.PricingRecordEntity;
import com.yubi.bondforge.persistence.entity.RiskRecordEntity;
import com.yubi.bondforge.persistence.entity.YieldRecordEntity;
import com.yubi.bondforge.persistence.mapper.BondPersistenceMapper;
import com.yubi.bondforge.persistence.repository.BondRepository;
import com.yubi.bondforge.persistence.repository.PricingRecordRepository;
import com.yubi.bondforge.persistence.repository.RiskRecordRepository;
import com.yubi.bondforge.persistence.repository.YieldRecordRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.function.Function;

/**
 * Orchestrates persistence of registered bonds and historical valuation/analytics records
 * using short transaction boundaries and keeping all financial calculations outside transactions.
 */
@Service
public class BondPersistenceService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> BOND_SORT_FIELDS = Set.of(
            "createdAt", "isin", "maturityDate", "issueDate", "couponRate", "faceValue");
    private static final Set<String> PRICING_SORT_FIELDS = Set.of(
            "createdAt", "settlementDate", "isin", "dirtyPrice", "cleanPrice", "marketYield");
    private static final Set<String> YIELD_SORT_FIELDS = Set.of(
            "createdAt", "settlementDate", "isin", "yieldToMaturity", "targetPrice");
    private static final Set<String> RISK_SORT_FIELDS = Set.of(
            "createdAt", "settlementDate", "isin", "macaulayDuration", "modifiedDuration", "convexity", "dv01");

    private final BondRepository bondRepository;
    private final PricingRecordRepository pricingRecordRepository;
    private final YieldRecordRepository yieldRecordRepository;
    private final RiskRecordRepository riskRecordRepository;

    public BondPersistenceService(
            BondRepository bondRepository,
            PricingRecordRepository pricingRecordRepository,
            YieldRecordRepository yieldRecordRepository,
            RiskRecordRepository riskRecordRepository
    ) {
        this.bondRepository = bondRepository;
        this.pricingRecordRepository = pricingRecordRepository;
        this.yieldRecordRepository = yieldRecordRepository;
        this.riskRecordRepository = riskRecordRepository;
    }

    @Transactional
    public BondSummaryResponse registerBond(BondTermSheetRequest request) {
        Bond bond = BondApiMapper.toDomain(request);
        TermSheetValidator.validateBond(bond);
        if (bondRepository.existsByIsin(bond.isin())) {
            throw new DuplicateBondException("Bond already registered with ISIN: " + bond.isin());
        }
        BondEntity saved = bondRepository.saveAndFlush(BondPersistenceMapper.toEntity(bond));
        return toBondSummary(saved);
    }

    @Transactional(readOnly = true)
    public BondSummaryResponse getBondByIsin(String isin) {
        BondEntity entity = bondRepository.findByIsin(isin)
                .orElseThrow(() -> new BondNotFoundException("Bond not found for ISIN: " + isin));
        return toBondSummary(entity);
    }

    @Transactional(readOnly = true)
    public PageResponse<BondSummaryResponse> listBonds(int page, int size, String sortBy, String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir, BOND_SORT_FIELDS);
        return toPageResponse(bondRepository.findAll(pageable), BondPersistenceService::toBondSummary);
    }

    @Transactional
    public void savePricingRecord(BondPricingResult result, ScheduleDirection direction) {
        Long bondId = findBondIdIfRegistered(result.isin());
        pricingRecordRepository.saveAndFlush(
                BondPersistenceMapper.toPricingEntity(result, direction, bondId));
    }

    @Transactional
    public void saveYieldRecord(
            String isin,
            LocalDate settlementDate,
            BigDecimal targetPrice,
            String priceType,
            CompoundingConvention convention,
            Integer compoundingFrequency,
            BigDecimal yieldToMaturity
    ) {
        Long bondId = findBondIdIfRegistered(isin);
        yieldRecordRepository.saveAndFlush(
                BondPersistenceMapper.toYieldEntity(
                        isin, settlementDate, targetPrice, priceType,
                        convention, compoundingFrequency, yieldToMaturity, bondId));
    }

    @Transactional
    public void saveRiskRecord(BondPricingResult pricing, BondRiskMetrics metrics) {
        Long bondId = findBondIdIfRegistered(pricing.isin());
        riskRecordRepository.saveAndFlush(
                BondPersistenceMapper.toRiskEntity(pricing, metrics, bondId));
    }

    @Transactional(readOnly = true)
    public PageResponse<PricingHistoryResponse> getPricingHistory(
            String isin, int page, int size, String sortBy, String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir, PRICING_SORT_FIELDS);
        Page<PricingRecordEntity> result = (isin != null && !isin.isBlank())
                ? pricingRecordRepository.findByIsin(isin, pageable)
                : pricingRecordRepository.findAll(pageable);
        return toPageResponse(result, BondPersistenceService::toPricingHistory);
    }

    @Transactional(readOnly = true)
    public PageResponse<YieldHistoryResponse> getYieldHistory(
            String isin, int page, int size, String sortBy, String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir, YIELD_SORT_FIELDS);
        Page<YieldRecordEntity> result = (isin != null && !isin.isBlank())
                ? yieldRecordRepository.findByIsin(isin, pageable)
                : yieldRecordRepository.findAll(pageable);
        return toPageResponse(result, BondPersistenceService::toYieldHistory);
    }

    @Transactional(readOnly = true)
    public PageResponse<RiskHistoryResponse> getRiskHistory(
            String isin, int page, int size, String sortBy, String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir, RISK_SORT_FIELDS);
        Page<RiskRecordEntity> result = (isin != null && !isin.isBlank())
                ? riskRecordRepository.findByIsin(isin, pageable)
                : riskRecordRepository.findAll(pageable);
        return toPageResponse(result, BondPersistenceService::toRiskHistory);
    }

    private Long findBondIdIfRegistered(String isin) {
        return bondRepository.findByIsin(isin).map(BondEntity::getId).orElse(null);
    }

    private static Pageable buildPageable(
            int page,
            int size,
            String sortBy,
            String sortDir,
            Set<String> allowedSortFields
    ) {
        if (page < 0) {
            throw new IllegalArgumentException("page index must be >= 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "page size must be between 1 and " + MAX_PAGE_SIZE + ", got: " + size);
        }
        String field = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy;
        if (!allowedSortFields.contains(field)) {
            throw new IllegalArgumentException(
                    "Unsupported sort field '" + field + "'. Allowed: " + allowedSortFields);
        }
        Sort.Direction direction;
        if (sortDir == null || sortDir.isBlank()) {
            direction = Sort.Direction.DESC;
        } else {
            try {
                direction = Sort.Direction.fromString(sortDir);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("sortDir must be ASC or DESC, got: " + sortDir);
            }
        }
        return PageRequest.of(page, size, Sort.by(direction, field).and(Sort.by(direction, "id")));
    }

    private static <E, D> PageResponse<D> toPageResponse(Page<E> page, Function<E, D> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    private static BondSummaryResponse toBondSummary(BondEntity e) {
        return new BondSummaryResponse(
                e.getId(),
                e.getIsin(),
                e.getFaceValue(),
                e.getCouponRate(),
                e.getIssueDate(),
                e.getMaturityDate(),
                e.getFirstCouponDate(),
                e.getPenultimateCouponDate(),
                e.getCouponFrequency(),
                e.getDayCountConvention(),
                e.getBusinessDayConvention(),
                e.isEndOfMonth(),
                e.getCurrency(),
                e.getCreatedAt()
        );
    }

    private static PricingHistoryResponse toPricingHistory(PricingRecordEntity e) {
        return new PricingHistoryResponse(
                e.getId(),
                e.getBondId(),
                e.getIsin(),
                e.getCurrency(),
                e.getSettlementDate(),
                e.getMarketYield(),
                e.getCompoundingConvention(),
                e.getEffectiveCompoundingFrequency(),
                e.getScheduleDirection(),
                e.getDirtyPrice(),
                e.getAccruedInterest(),
                e.getCleanPrice(),
                e.getDirtyPricePer100(),
                e.getAccruedInterestPer100(),
                e.getCleanPricePer100(),
                e.getCashFlowCount(),
                e.getCreatedAt()
        );
    }

    private static YieldHistoryResponse toYieldHistory(YieldRecordEntity e) {
        return new YieldHistoryResponse(
                e.getId(),
                e.getBondId(),
                e.getIsin(),
                e.getSettlementDate(),
                e.getTargetPrice(),
                e.getPriceType(),
                e.getCompoundingConvention(),
                e.getCompoundingFrequency(),
                e.getYieldToMaturity(),
                e.getCreatedAt()
        );
    }

    private static RiskHistoryResponse toRiskHistory(RiskRecordEntity e) {
        return new RiskHistoryResponse(
                e.getId(),
                e.getBondId(),
                e.getIsin(),
                e.getCurrency(),
                e.getSettlementDate(),
                e.getMarketYield(),
                e.getCompoundingConvention(),
                e.getEffectiveCompoundingFrequency(),
                e.getDirtyPrice(),
                e.getCleanPrice(),
                e.getAccruedInterest(),
                e.getMacaulayDuration(),
                e.getModifiedDuration(),
                e.getConvexity(),
                e.getDv01(),
                e.getDv01Per100(),
                e.getCreatedAt()
        );
    }
}
