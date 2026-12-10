package com.woodlogix.server.api.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.woodlogix.application.customer.CustomerCatalog;
import com.woodlogix.application.customer.CustomerInput;
import com.woodlogix.application.customer.CustomerRow;
import com.woodlogix.application.sales.SalesPipeline;
import com.woodlogix.application.sales.SalesProjectInput;
import com.woodlogix.application.sales.SalesProjectRow;
import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.server.WoodLogixServerApplication;
import com.woodlogix.server.api.dto.ApiErrorResponse;
import com.woodlogix.server.api.dto.ProposalCreateRequest;
import com.woodlogix.server.api.dto.ProposalResponse;
import com.woodlogix.server.api.dto.ProposalSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = WoodLogixServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureMockMvc
class ProposalControllerIntegrationTest {
    @TempDir
    static Path temporaryDirectory;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CustomerCatalog customerCatalog;

    @Autowired
    private SalesPipeline salesPipeline;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("woodlogix.database.path",
                () -> temporaryDirectory.resolve("proposal-api.db").toString());
        registry.add("spring.main.banner-mode", () -> "off");
        registry.add("logging.level.root", () -> "ERROR");
        registry.add("logging.file.name", () -> "");
    }

    @BeforeEach
    void clearFixtures() {
        jdbcTemplate.update("DELETE FROM proposal_draft_items");
        jdbcTemplate.update("DELETE FROM proposal_drafts");
        jdbcTemplate.update("DELETE FROM proposals");
        jdbcTemplate.update("DELETE FROM proposal_id_sequences");
        jdbcTemplate.update("DELETE FROM project_estimate_hardwares");
        jdbcTemplate.update("DELETE FROM project_estimate_workpieces");
        jdbcTemplate.update("DELETE FROM project_estimates");
        jdbcTemplate.update("DELETE FROM project_workpieces");
        jdbcTemplate.update("DELETE FROM sales_projects");
        jdbcTemplate.update("DELETE FROM project_environments");
        jdbcTemplate.update("DELETE FROM customers");
    }

    @Test
    void createsProposalReturns201AndPersistsInitialDraftAndItems() throws Exception {
        SalesProjectRow project = project();
        ProposalCreateRequest request = validRequest(project.id());

        ProposalResponse created = read(objectMapper, mockMvc.perform(post("/api/v1/proposals")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andReturn(), new TypeReference<>() {
        });

        assertNotNull(created.id());
        assertEquals(project.id(), created.salesProjectId());
        assertEquals(2, created.draft().items().size());
        assertEquals("line-1", created.draft().items().get(0).lineId());
        assertEquals(new BigDecimal("12.345678"),
                created.draft().items().get(1).unitPriceAmount());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM proposals WHERE id = ?",
                Integer.class, created.id()));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM proposal_drafts WHERE proposal_id = ?",
                Integer.class, created.id()));
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM proposal_draft_items "
                        + "WHERE draft_id = ?",
                Integer.class, created.draft().id()));
    }

    @Test
    void getsProposalByIdReturningPersistedValues() throws Exception {
        SalesProjectRow project = project();
        ProposalResponse created = create(project.id());

        ProposalResponse loaded = read(objectMapper, mockMvc.perform(
                        get("/api/v1/proposals/{id}", created.id())
                                .accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andReturn(), new TypeReference<>() {
        });

        assertEquals(created.id(), loaded.id());
        assertEquals(project.id(), loaded.salesProjectId());
        assertEquals(created.draft().items(), loaded.draft().items());
        assertEquals(new BigDecimal("0.006"),
                loaded.draft().items().get(1).quantity());
    }

    @Test
    void getAndListMissingResourcesReturn404() throws Exception {
        assertError(objectMapper, mockMvc.perform(get("/api/v1/proposals/{id}", "PROP-2099-9999")
                        .accept(APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andReturn(), "error.proposal-not-found");

        assertError(objectMapper, mockMvc.perform(
                        get("/api/v1/sales-projects/{projectId}/proposals", "missing")
                                .accept(APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andReturn(), "error.project-not-found");
    }

    @Test
    void listsProposalsByProject() throws Exception {
        SalesProjectRow project = project();
        ProposalResponse first = create(project.id());
        ProposalResponse second = create(project.id());

        List<ProposalSummaryResponse> responses = read(objectMapper, mockMvc.perform(
                        get("/api/v1/sales-projects/{projectId}/proposals", project.id())
                                .accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andReturn(), new TypeReference<>() {
        });

        assertEquals(List.of(first.id(), second.id()),
                responses.stream().map(ProposalSummaryResponse::id).toList());
    }

    @Test
    void invalidPostAndInvalidJsonReturn400() throws Exception {
        SalesProjectRow project = project();
        ProposalCreateRequest valid = validRequest(project.id());
        com.fasterxml.jackson.databind.JsonNode invalidJson =
                objectMapper.valueToTree(valid);
        ((com.fasterxml.jackson.databind.node.ObjectNode) invalidJson)
                .putNull("commercialTerms");

        assertError(objectMapper, mockMvc.perform(post("/api/v1/proposals")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(invalidJson)))
                .andExpect(status().isBadRequest())
                .andReturn(), "validation.proposal-invalid");

        assertError(objectMapper, mockMvc.perform(post("/api/v1/proposals")
                        .contentType(APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andReturn(), "validation.proposal-invalid");
    }

    @Test
    void missingProjectReturns404WithoutCreatingProposal() throws Exception {
        ProposalCreateRequest request = validRequest("missing-project");

        assertError(objectMapper, mockMvc.perform(post("/api/v1/proposals")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isNotFound())
                .andReturn(), "error.project-not-found");
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM proposals", Integer.class));
    }

    private ProposalResponse create(String projectId) throws Exception {
        return read(objectMapper, mockMvc.perform(post("/api/v1/proposals")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(validRequest(projectId))))
                .andExpect(status().isCreated())
                .andReturn(), new TypeReference<>() {
        });
    }

    private SalesProjectRow project() {
        CustomerRow customer = customerCatalog.create(
                new CustomerInput("Proposal customer", null, null, null));
        return salesPipeline.create(new SalesProjectInput(
                customer.id(), null, "Proposal project",
                new BigDecimal("100.00")));
    }

    private static ProposalCreateRequest validRequest(String projectId) {
        ProposalCreateRequest.DraftItemRequest first =
                new ProposalCreateRequest.DraftItemRequest(
                        "line-1",
                        "Door",
                        new BigDecimal("1.250"),
                        "m2",
                        new BigDecimal("10.00"),
                        CurrencyCode.USD,
                        new ProposalCreateRequest.DiscountRequest(
                                "FIXED", null, new BigDecimal("1.00"), CurrencyCode.USD),
                        new ProposalCreateRequest.TaxRequest(
                                "EXCLUDED", new BigDecimal("22.00")),
                        new ProposalCreateRequest.CatalogReferenceRequest(
                                "MATERIAL", "material-1"),
                        null);
        ProposalCreateRequest.DraftItemRequest second =
                new ProposalCreateRequest.DraftItemRequest(
                        "line-2",
                        "Shelf",
                        new BigDecimal("0.006"),
                        "m",
                        new BigDecimal("12.345678"),
                        CurrencyCode.USD,
                        null,
                        new ProposalCreateRequest.TaxRequest(
                                "INCLUDED", new BigDecimal("22.125")),
                        new ProposalCreateRequest.CatalogReferenceRequest(
                                "HARDWARE", "hardware-2"),
                        null);

        return new ProposalCreateRequest(
                projectId,
                new ProposalCreateRequest.RecipientRequest(
                        "Recipient",
                        new ProposalCreateRequest.ContactRequest(
                                "Contact", "+598123456", "recipient@example.test")),
                CurrencyCode.USD,
                new BigDecimal("40.125"),
                List.of(first, second),
                new ProposalCreateRequest.DiscountRequest(
                        "PERCENTAGE", new BigDecimal("5.50"), null, null),
                45,
                new ProposalCreateRequest.CommercialTermsRequest(
                        "Net 30", "10 days", "FOB", "Included", "Notes"));
    }

    private static <T> T read(
            ObjectMapper objectMapper,
            MvcResult result,
            TypeReference<T> type) throws Exception {
        return objectMapper.readValue(result.getResponse().getContentAsString(), type);
    }

    private static void assertError(
            ObjectMapper objectMapper,
            MvcResult result,
            String messageKey) throws Exception {
        ApiErrorResponse error = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                ApiErrorResponse.class);
        assertEquals(messageKey, error.messageKey());
    }
}
