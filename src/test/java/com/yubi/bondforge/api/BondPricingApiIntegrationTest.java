package com.yubi.bondforge.api;

import com.yubi.bondforge.api.service.BondPersistenceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BondPricingApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BondPersistenceService persistenceService;

    @Test
    void pricesMidPeriodBondFromQuotedStringsAndJsonNumbers() throws Exception {
        String quotedStringsPayload = """
                {
                  "bond": {
                    "isin": "US912828ZT04",
                    "faceValue": "1000",
                    "couponRate": "0.06",
                    "issueDate": "2025-01-15",
                    "maturityDate": "2027-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "dayCountConvention": "ACT_ACT_ICMA"
                  },
                  "settlementDate": "2025-04-15",
                  "marketYield": "0.05"
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quotedStringsPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accruedInterest").value("14.91712707182320441988950276243094"))
                .andExpect(jsonPath("$.dirtyPrice").value("1031.396023948946317397478770955274"))
                .andExpect(jsonPath("$.cleanPrice").value("1016.478896877123112977589268192843"))
                .andExpect(jsonPath("$.cashFlowPresentValues.length()").value(4));

        String numericTokensPayload = """
                {
                  "bond": {
                    "isin": "US912828ZT04",
                    "faceValue": 1000,
                    "couponRate": 0.06,
                    "issueDate": "2025-01-15",
                    "maturityDate": "2027-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "dayCountConvention": "ACT_ACT_ICMA"
                  },
                  "settlementDate": "2025-04-15",
                  "marketYield": 0.05
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(numericTokensPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dirtyPrice").value("1031.396023948946317397478770955274"));
    }

    @Test
    void supportsNegativeCouponAndNegativeYieldThroughApi() throws Exception {
        String negativeCouponPayload = """
                {
                  "bond": {
                    "isin": "US912828ZT04",
                    "faceValue": "1000",
                    "couponRate": "-0.01",
                    "issueDate": "2025-01-15",
                    "maturityDate": "2026-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "dayCountConvention": "THIRTY_360_US"
                  },
                  "settlementDate": "2025-01-15",
                  "marketYield": "-0.005"
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(negativeCouponPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marketYield").value("-0.005"));
    }

    @Test
    void solvesYieldAndComputesRiskAnalyticsEndToEnd() throws Exception {
        String yieldPayload = """
                {
                  "bond": {
                    "isin": "US912828ZT04",
                    "faceValue": "1000",
                    "couponRate": "0.06",
                    "issueDate": "2025-01-15",
                    "maturityDate": "2030-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "dayCountConvention": "THIRTY_360_US"
                  },
                  "settlementDate": "2025-01-15",
                  "targetPrice": "1043.760319654854674511162907013381",
                  "priceType": "CLEAN"
                }
                """;

        MvcResult yieldRes = mockMvc.perform(post("/api/v1/pricing/yield")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(yieldPayload))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("E-"))))
                .andReturn();
        String yieldJson = yieldRes.getResponse().getContentAsString();
        String ytmStr = yieldJson.replaceAll(".*\"yieldToMaturity\":\"([^\"]+)\".*", "$1");
        BigDecimal ytmDiff = new BigDecimal(ytmStr).subtract(new BigDecimal("0.05")).abs();
        assertTrue(ytmDiff.compareTo(new BigDecimal("1E-12")) <= 0, "YTM diff=" + ytmDiff);

        String riskPayload = """
                {
                  "bond": {
                    "isin": "US912828ZT04",
                    "faceValue": "1000",
                    "couponRate": "0.06",
                    "issueDate": "2025-01-15",
                    "maturityDate": "2030-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "dayCountConvention": "THIRTY_360_US"
                  },
                  "settlementDate": "2025-01-15",
                  "marketYield": "0.05"
                }
                """;

        MvcResult riskRes = mockMvc.perform(post("/api/v1/pricing/risk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(riskPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.macaulayDuration").value("4.408407590492556385106559265031015"))
                .andExpect(jsonPath("$.modifiedDuration").value("4.300885454139079400103960258566844"))
                .andExpect(content().string(not(containsString("E-"))))
                .andReturn();
        String riskJson = riskRes.getResponse().getContentAsString();
        BigDecimal conv = new BigDecimal(riskJson.replaceAll(".*\"convexity\":\"([^\"]+)\".*", "$1"));
        BigDecimal dv01 = new BigDecimal(riskJson.replaceAll(".*\"dv01\":\"([^\"]+)\".*", "$1"));
        assertTrue(conv.subtract(new BigDecimal("22.07904326352239160129436652773652")).abs()
                .compareTo(new BigDecimal("1E-27")) <= 0);
        assertTrue(dv01.subtract(new BigDecimal("0.4489093796257245888767785911953680")).abs()
                .compareTo(new BigDecimal("1E-27")) <= 0);
    }

    @Test
    void returns422ForInvalidFinancialInputs() throws Exception {
        String badIsin = """
                {
                  "bond": {
                    "isin": "US0378331006",
                    "faceValue": 1000,
                    "couponRate": 0.05,
                    "issueDate": "2025-01-15",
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
                        .content(badIsin))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Unprocessable Financial Request"));
    }

    @Test
    void exposesHealthAndOpenApiDocsButNotSensitiveActuatorEndpoints() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/pricing/price")))
                .andExpect(content().string(containsString("/api/v1/pricing/yield")))
                .andExpect(content().string(containsString("/api/v1/pricing/risk")))
                .andExpect(content().string(containsString("\"type\":\"string\"")));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
