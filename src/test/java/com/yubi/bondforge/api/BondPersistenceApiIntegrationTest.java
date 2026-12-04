package com.yubi.bondforge.api;

import com.yubi.bondforge.persistence.entity.BondEntity;
import com.yubi.bondforge.persistence.repository.BondRepository;
import com.yubi.bondforge.persistence.repository.PricingRecordRepository;
import com.yubi.bondforge.persistence.repository.RiskRecordRepository;
import com.yubi.bondforge.persistence.repository.YieldRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class BondPersistenceApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BondRepository bondRepository;

    @MockitoSpyBean
    private PricingRecordRepository pricingRecordRepository;

    @MockitoSpyBean
    private YieldRecordRepository yieldRecordRepository;

    @MockitoSpyBean
    private RiskRecordRepository riskRecordRepository;

    @BeforeEach
    void cleanDatabase() {
        riskRecordRepository.deleteAll();
        yieldRecordRepository.deleteAll();
        pricingRecordRepository.deleteAll();
        bondRepository.deleteAll();
    }

    @Test
    void registersRetrievesAndEnforcesDuplicateAndValidationErrors() throws Exception {
        String validBond = bondJson("US912828ZT04", "1000", "0.06");

        mockMvc.perform(post("/api/v1/bonds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBond))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isin").value("US912828ZT04"))
                .andExpect(jsonPath("$.faceValue").value("1000"));

        mockMvc.perform(get("/api/v1/bonds/US912828ZT04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isin").value("US912828ZT04"));

        // Duplicate ISIN -> 409 Conflict
        mockMvc.perform(post("/api/v1/bonds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBond))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Resource Conflict"));

        // Invalid term sheet (bad ISIN check digit) -> 422
        mockMvc.perform(post("/api/v1/bonds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bondJson("US0378331006", "1000", "0.06")))
                .andExpect(status().isUnprocessableContent());

        // Missing bond -> 404
        mockMvc.perform(get("/api/v1/bonds/US0378331005"))
                .andExpect(status().isNotFound());
    }

    @Test
    void respectsPersistFlagAndAssociatesBondIdOnlyWhenRegistered() throws Exception {
        // 1. persist=false (or omitted) writes zero records
        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(priceJson("US912828ZT04", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dirtyPrice").value("1031.396023948946317397478770955274"));
        assertEquals(0, pricingRecordRepository.count());

        // 2. Register US912828ZT04, keep US0378331005 unregistered
        mockMvc.perform(post("/api/v1/bonds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bondJson("US912828ZT04", "1000", "0.06")))
                .andExpect(status().isCreated());

        // 3. persist=true on registered ISIN -> links bondId; on unregistered ISIN -> bondId=null, no auto-register
        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(priceJson("US912828ZT04", true)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(priceJson("US0378331005", true)))
                .andExpect(status().isOk());

        assertEquals(1, bondRepository.count());
        assertEquals(2, pricingRecordRepository.count());

        mockMvc.perform(post("/api/v1/pricing/yield")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(yieldJson("US912828ZT04", true)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/pricing/risk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(riskJson("US912828ZT04", true)))
                .andExpect(status().isOk());

        // History filtering with & without ISIN
        mockMvc.perform(get("/api/v1/history/pricing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/history/pricing?isin=US0378331005"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].bondId").doesNotExist());
        mockMvc.perform(get("/api/v1/history/yields?isin=US912828ZT04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/v1/history/risk?isin=US912828ZT04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Verify ON DELETE SET NULL across pricing, yield, and risk records
        BondEntity registered = bondRepository.findByIsin("US912828ZT04").orElseThrow();
        assertNotNull(registered.getId());
        bondRepository.deleteById(registered.getId());
        bondRepository.flush();

        pricingRecordRepository.findAll().forEach(r -> assertNull(r.getBondId()));
        yieldRecordRepository.findAll().forEach(r -> assertNull(r.getBondId()));
        riskRecordRepository.findAll().forEach(r -> assertNull(r.getBondId()));
    }

    @Test
    void enforcesPaginationLimitsAndSortWhitelists() throws Exception {
        mockMvc.perform(get("/api/v1/bonds?size=101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Request Parameter"));

        mockMvc.perform(get("/api/v1/history/pricing?sortBy=nonExistentField"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Request Parameter"));

        mockMvc.perform(get("/api/v1/history/risk?page=-1"))
                .andExpect(status().isBadRequest());

        // Paginated GET /api/v1/bonds with multiple registered bonds
        mockMvc.perform(post("/api/v1/bonds").contentType(MediaType.APPLICATION_JSON)
                        .content(bondJson("US912828ZT04", "1000", "0.06")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/bonds").contentType(MediaType.APPLICATION_JSON)
                        .content(bondJson("US0378331005", "1000", "0.05")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/bonds").contentType(MediaType.APPLICATION_JSON)
                        .content(bondJson("GB0002634946", "1000", "0.04")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/bonds?page=0&size=2&sortBy=isin&sortDir=ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content[0].isin").value("GB0002634946"))
                .andExpect(jsonPath("$.content[1].isin").value("US0378331005"));

        mockMvc.perform(get("/api/v1/bonds?page=1&size=2&sortBy=isin&sortDir=ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].isin").value("US912828ZT04"));
    }

    @Test
    void returnsSafe503WhenPersistenceFailsAfterCalculation() throws Exception {
        doThrow(new DataAccessResourceFailureException("jdbc:postgresql://secret-host:5432/bondforge"))
                .when(pricingRecordRepository).saveAndFlush(any());
        doThrow(new DataAccessResourceFailureException("jdbc:postgresql://secret-host:5432/bondforge"))
                .when(yieldRecordRepository).saveAndFlush(any());
        doThrow(new DataAccessResourceFailureException("jdbc:postgresql://secret-host:5432/bondforge"))
                .when(riskRecordRepository).saveAndFlush(any());

        mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(priceJson("US912828ZT04", true)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Persistence Unavailable"))
                .andExpect(jsonPath("$.detail").value("Database service is temporarily unavailable"))
                .andExpect(content().string(not(containsString("secret-host"))))
                .andExpect(content().string(not(containsString("DataAccessResourceFailureException"))));

        mockMvc.perform(post("/api/v1/pricing/yield")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(yieldJson("US912828ZT04", true)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Persistence Unavailable"))
                .andExpect(content().string(not(containsString("secret-host"))));

        mockMvc.perform(post("/api/v1/pricing/risk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(riskJson("US912828ZT04", true)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Persistence Unavailable"))
                .andExpect(content().string(not(containsString("secret-host"))));
    }

    private static String bondJson(String isin, String faceValue, String couponRate) {
        return """
                {
                  "isin": "%s",
                  "faceValue": "%s",
                  "couponRate": "%s",
                  "issueDate": "2025-01-15",
                  "maturityDate": "2027-01-15",
                  "couponFrequency": "SEMI_ANNUAL",
                  "dayCountConvention": "ACT_ACT_ICMA"
                }
                """.formatted(isin, faceValue, couponRate);
    }

    private static String priceJson(String isin, boolean persist) {
        return """
                {
                  "bond": %s,
                  "settlementDate": "2025-04-15",
                  "marketYield": "0.05",
                  "persist": %s
                }
                """.formatted(bondJson(isin, "1000", "0.06"), persist);
    }

    private static String yieldJson(String isin, boolean persist) {
        return """
                {
                  "bond": %s,
                  "settlementDate": "2025-04-15",
                  "targetPrice": "1016.478896877123112977589268192843",
                  "priceType": "CLEAN",
                  "persist": %s
                }
                """.formatted(bondJson(isin, "1000", "0.06"), persist);
    }

    private static String riskJson(String isin, boolean persist) {
        return """
                {
                  "bond": %s,
                  "settlementDate": "2025-04-15",
                  "marketYield": "0.05",
                  "persist": %s
                }
                """.formatted(bondJson(isin, "1000", "0.06"), persist);
    }
}
