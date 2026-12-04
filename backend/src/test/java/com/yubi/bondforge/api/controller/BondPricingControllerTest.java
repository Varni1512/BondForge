package com.yubi.bondforge.api.controller;

import com.yubi.bondforge.api.config.JacksonConfig;
import com.yubi.bondforge.api.dto.BondPriceResponse;
import com.yubi.bondforge.api.service.BondAnalyticsService;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BondPricingController.class)
@Import(JacksonConfig.class)
class BondPricingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BondAnalyticsService service;

    @Test
    void returns400ForMissingRequiredFields() throws Exception {
        String missingFields = """
                {
                  "bond": {
                    "isin": "",
                    "faceValue": 0
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingFields))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Request Validation Failed"));
    }

    @Test
    void returns400ForInvalidDateAndUnsupportedEnum() throws Exception {
        String badDate = """
                {
                  "bond": {
                    "isin": "US912828ZT04",
                    "faceValue": 1000,
                    "couponRate": 0.05,
                    "issueDate": "2025-02-30",
                    "maturityDate": "2030-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "dayCountConvention": "ACT_ACT_ICMA"
                  },
                  "settlementDate": "2026-01-15",
                  "marketYield": 0.05
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badDate))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed Request Payload"));

        String badEnum = badDate.replace("2025-02-30", "2025-01-15")
                .replace("ACT_ACT_ICMA", "UNSUPPORTED_CONVENTION");

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badEnum))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed Request Payload"));
    }

    @Test
    void returns422ForDomainValidationFailure() throws Exception {
        when(service.priceBond(any())).thenThrow(new BondValidationException("Invalid ISIN check digit"));

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPricePayload()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Unprocessable Financial Request"))
                .andExpect(jsonPath("$.detail").value("Invalid ISIN check digit"));
    }

    @Test
    void returnsSafe500WithoutStackTraceForUnexpectedError() throws Exception {
        when(service.priceBond(any())).thenThrow(new IllegalStateException("Internal secret DB detail"));

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPricePayload()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("An unexpected internal error occurred"))
                .andExpect(content().string(not(containsString("Internal secret DB detail"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));
    }

    @Test
    void serializesBigDecimalsAsPlainDecimalStringsWithoutScientificNotation() throws Exception {
        BondPriceResponse response = new BondPriceResponse(
                "US912828ZT04",
                "USD",
                LocalDate.of(2025, 1, 15),
                new BigDecimal("0.0000000001"),
                CompoundingConvention.PERIODIC,
                2,
                new BigDecimal("412600.1234567890123456789012345678"),
                BigDecimal.ZERO,
                new BigDecimal("412600.1234567890123456789012345678"),
                new BigDecimal("41260.01234567890123456789012345678"),
                BigDecimal.ZERO,
                new BigDecimal("41260.01234567890123456789012345678"),
                List.of()
        );
        when(service.priceBond(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPricePayload()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marketYield").value("0.0000000001"))
                .andExpect(jsonPath("$.dirtyPrice").value("412600.1234567890123456789012345678"))
                .andExpect(content().string(containsString("\"0.0000000001\"")))
                .andExpect(content().string(not(containsString("E-"))));
    }

    private static String validPricePayload() {
        return """
                {
                  "bond": {
                    "isin": "US912828ZT04",
                    "faceValue": 1000,
                    "couponRate": 0.06,
                    "issueDate": "2025-01-15",
                    "maturityDate": "2030-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "dayCountConvention": "ACT_ACT_ICMA"
                  },
                  "settlementDate": "2026-01-15",
                  "marketYield": 0.05
                }
                """;
    }
}
