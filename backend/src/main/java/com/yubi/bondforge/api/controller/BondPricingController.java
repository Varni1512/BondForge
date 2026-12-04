package com.yubi.bondforge.api.controller;

import com.yubi.bondforge.api.dto.BondPriceResponse;
import com.yubi.bondforge.api.dto.PriceBondRequest;
import com.yubi.bondforge.api.dto.RiskAnalyticsRequest;
import com.yubi.bondforge.api.dto.RiskAnalyticsResponse;
import com.yubi.bondforge.api.dto.YieldCalculationRequest;
import com.yubi.bondforge.api.dto.YieldCalculationResponse;
import com.yubi.bondforge.api.service.BondAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pricing")
@Tag(name = "Bond Pricing & Risk Analytics", description = "High-precision bond valuation, YTM solving, and risk analytics")
public class BondPricingController {

    private final BondAnalyticsService service;

    public BondPricingController(BondAnalyticsService service) {
        this.service = service;
    }

    @PostMapping("/price")
    @Operation(summary = "Price a bond", description = "Computes dirty price, accrued interest, clean price, per-100 quotes, and cash-flow present values.")
    public BondPriceResponse priceBond(@Valid @RequestBody PriceBondRequest request) {
        return service.priceBond(request);
    }

    @PostMapping("/yield")
    @Operation(summary = "Solve Yield to Maturity", description = "Solves annualized YTM from a target clean or dirty price.")
    public YieldCalculationResponse calculateYield(@Valid @RequestBody YieldCalculationRequest request) {
        return service.calculateYield(request);
    }

    @PostMapping("/risk")
    @Operation(summary = "Compute risk analytics", description = "Computes Macaulay duration, modified duration, convexity, and DV01.")
    public RiskAnalyticsResponse calculateRisk(@Valid @RequestBody RiskAnalyticsRequest request) {
        return service.calculateRisk(request);
    }
}
