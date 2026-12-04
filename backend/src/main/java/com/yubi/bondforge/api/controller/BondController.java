package com.yubi.bondforge.api.controller;

import com.yubi.bondforge.api.dto.BondSummaryResponse;
import com.yubi.bondforge.api.dto.BondTermSheetRequest;
import com.yubi.bondforge.api.dto.PageResponse;
import com.yubi.bondforge.api.service.BondPersistenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bonds")
@Tag(name = "Bond Registry", description = "Register and query fixed-rate bond term sheets")
public class BondController {

    private final BondPersistenceService persistenceService;

    public BondController(BondPersistenceService persistenceService) {
        this.persistenceService = persistenceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a bond term sheet")
    public BondSummaryResponse registerBond(@Valid @RequestBody BondTermSheetRequest request) {
        return persistenceService.registerBond(request);
    }

    @GetMapping
    @Operation(summary = "List registered bonds with pagination and sorting")
    public PageResponse<BondSummaryResponse> listBonds(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        return persistenceService.listBonds(page, size, sortBy, sortDir);
    }

    @GetMapping("/{isin}")
    @Operation(summary = "Retrieve a registered bond by ISIN")
    public BondSummaryResponse getBond(@PathVariable String isin) {
        return persistenceService.getBondByIsin(isin);
    }
}
