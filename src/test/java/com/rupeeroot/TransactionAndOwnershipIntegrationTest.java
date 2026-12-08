package com.rupeeroot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TransactionAndOwnershipIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession registerAndLogin(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Test User",
                                "email", email,
                                "password", "StrongPass123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    @Test
    void crudValidationAndTwoUserIsolation() throws Exception {
        MockHttpSession sessionA = registerAndLogin("usera.tx@example.com");
        MockHttpSession sessionB = registerAndLogin("userb.tx@example.com");

        // Invalid negative amount -> 400
        mockMvc.perform(post("/api/transactions")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "type", "EXPENSE",
                                "amount", -50,
                                "category", "Food",
                                "transactionDate", "2026-12-01",
                                "paymentMethod", "UPI"
                        ))))
                .andExpect(status().isBadRequest());

        // Create income via /api/income
        mockMvc.perform(post("/api/income")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "25000.00",
                                "category", "Salary",
                                "description", "December stipend",
                                "transactionDate", "2026-12-01",
                                "paymentMethod", "BANK_TRANSFER"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("INCOME"));

        // Create expense via /api/expenses
        MvcResult expRes = mockMvc.perform(post("/api/expenses")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "500.00",
                                "category", "Food",
                                "description", "Lunch",
                                "transactionDate", "2026-12-02",
                                "paymentMethod", "UPI"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode expJson = objectMapper.readTree(expRes.getResponse().getContentAsString());
        long txId = expJson.get("id").asLong();

        // Filter search
        mockMvc.perform(get("/api/transactions?type=EXPENSE&search=lunch").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].category").value("Food"));

        // User B cannot access, update, or delete User A's transaction
        mockMvc.perform(get("/api/transactions/" + txId).session(sessionB))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/transactions/" + txId).session(sessionB).with(csrf()))
                .andExpect(status().isNotFound());

        // User A updates and deletes own transaction
        mockMvc.perform(put("/api/transactions/" + txId)
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "type", "EXPENSE",
                                "amount", "650.00",
                                "category", "Food",
                                "description", "Dinner",
                                "transactionDate", "2026-12-02",
                                "paymentMethod", "UPI"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(650.00));

        mockMvc.perform(delete("/api/transactions/" + txId).session(sessionA).with(csrf()))
                .andExpect(status().isNoContent());
    }
}
