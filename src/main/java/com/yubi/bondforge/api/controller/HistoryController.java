package com.yubi.bondforge.api.controller;

import com.yubi.bondforge.api.dto.PageResponse;
import com.yubi.bondforge.api.dto.PricingHistoryResponse;
import com.yubi.bondforge.api.dto.RiskHistoryResponse;
import com.yubi.bondforge.api.dto.YieldHistoryResponse;
import com.yubi.bondforge.api.service.BondPersistenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/history")
@Tag(name = "Calculation History", description = "Paginated audit history for persisted pricing, yield, and risk records")
public class HistoryController {

    private final BondPersistenceService persistenceService;

    public HistoryController(BondPersistenceService persistenceService) {
        this.persistenceService = persistenceService;
    }

    @GetMapping("/pricing")
    @Operation(summary = "Query persisted pricing history")
    public PageResponse<PricingHistoryResponse> getPricingHistory(
            @RequestParam(required = false) String isin,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        return persistenceService.getPricingHistory(isin, page, size, sortBy, sortDir);
    }

    @GetMapping("/yields")
    @Operation(summary = "Query persisted yield calculation history")
    public PageResponse<YieldHistoryResponse> getYieldHistory(
            @RequestParam(required = false) String isin,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        return persistenceService.getYieldHistory(isin, page, size, sortBy, sortDir);
    }

    @GetMapping("/risk")
    @Operation(summary = "Query persisted risk analytics history")
    public PageResponse<RiskHistoryResponse> getRiskHistory(
            @RequestParam(required = false) String isin,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        return persistenceService.getRiskHistory(isin, page, size, sortBy, sortDir);
    }
}
