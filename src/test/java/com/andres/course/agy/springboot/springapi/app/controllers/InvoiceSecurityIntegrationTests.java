package com.andres.course.agy.springboot.springapi.app.controllers;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.dto.InvoiceItemDto;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class InvoiceSecurityIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private jakarta.servlet.Filter springSecurityFilterChain;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .addFilters(springSecurityFilterChain)
                .build();
    }

    private Cookie loginAndGetCookie(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = result.getResponse().getCookie("jwt_token");
        assertNotNull(cookie);
        return cookie;
    }

    @Test
    void testUnauthenticatedInvoiceAccessBlocked() throws Exception {
        mockMvc.perform(get("/api/invoices"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/customers/1/invoices"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testUserRoleCanViewCustomersAndInvoicesButCannotManageInvoices() throws Exception {
        Cookie userCookie = loginAndGetCookie("user@example.com", "user123");

        // User can list customers and view a customer's invoices and global invoices
        mockMvc.perform(get("/api/customers").cookie(userCookie))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/customers/1/invoices").cookie(userCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/invoices").cookie(userCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        // User cannot create, update, or delete invoices
        InvoiceDto createPayload = new InvoiceDto(
                null, 1L, null, "INV-USER-BLOCKED", "Blocked",
                null, InvoiceStatus.PENDING, LocalDate.now(), null,
                List.of(new InvoiceItemDto(null, "Service", 1, new BigDecimal("100.00"), null))
        );
        String json = objectMapper.writeValueAsString(createPayload);

        mockMvc.perform(post("/api/invoices")
                        .cookie(userCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers/1/invoices")
                        .cookie(userCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/invoices/1")
                        .cookie(userCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/invoices/1")
                        .cookie(userCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void testAdminCanCreateUpdateAndDeleteCustomerInvoice() throws Exception {
        Cookie adminCookie = loginAndGetCookie("admin@example.com", "admin123");
        String uniqueNumber = "INV-TEST-" + System.currentTimeMillis();
        Long createdInvoiceId = null;

        try {
            // 1. Create invoice for customer 1 via /api/customers/1/invoices
            InvoiceDto createPayload = new InvoiceDto(
                    null,
                    null,
                    null,
                    uniqueNumber,
                    "Integration Test Invoice",
                    null,
                    InvoiceStatus.PENDING,
                    LocalDate.of(2026, 12, 10),
                    LocalDate.of(2026, 12, 25),
                    List.of(
                            new InvoiceItemDto(null, "Item A", 2, new BigDecimal("125.00"), null),
                            new InvoiceItemDto(null, "Item B", 1, new BigDecimal("50.00"), null)
                    )
            );

            MvcResult createResult = mockMvc.perform(post("/api/customers/1/invoices")
                            .cookie(adminCookie)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createPayload)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.customerId").value(1))
                    .andExpect(jsonPath("$.invoiceNumber").value(uniqueNumber))
                    .andExpect(jsonPath("$.total").value(300.0))
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andReturn();

            InvoiceDto created = objectMapper.readValue(createResult.getResponse().getContentAsString(), InvoiceDto.class);
            createdInvoiceId = created.id();
            assertNotNull(createdInvoiceId);

            // 2. Read invoice by ID
            mockMvc.perform(get("/api/invoices/" + createdInvoiceId).cookie(adminCookie))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.invoiceNumber").value(uniqueNumber));

            // 3. Update invoice
            InvoiceDto updatePayload = new InvoiceDto(
                    null,
                    1L,
                    null,
                    uniqueNumber,
                    "Updated Test Invoice",
                    null,
                    InvoiceStatus.PAID,
                    LocalDate.of(2026, 12, 10),
                    LocalDate.of(2026, 12, 30),
                    List.of(new InvoiceItemDto(null, "Updated Item", 3, new BigDecimal("150.00"), null))
            );

            mockMvc.perform(put("/api/invoices/" + createdInvoiceId)
                            .cookie(adminCookie)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updatePayload)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("PAID"))
                    .andExpect(jsonPath("$.description").value("Updated Test Invoice"))
                    .andExpect(jsonPath("$.total").value(450.0))
                    .andExpect(jsonPath("$.items.length()").value(1));

            // 4. Delete invoice
            mockMvc.perform(delete("/api/invoices/" + createdInvoiceId).cookie(adminCookie))
                    .andExpect(status().isNoContent());

            // 5. Verify deleted (404 Not Found)
            mockMvc.perform(get("/api/invoices/" + createdInvoiceId).cookie(adminCookie))
                    .andExpect(status().isNotFound());

            createdInvoiceId = null;
        } finally {
            if (createdInvoiceId != null) {
                mockMvc.perform(delete("/api/invoices/" + createdInvoiceId).cookie(adminCookie));
            }
        }
    }
}
