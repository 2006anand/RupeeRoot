package com.rupeeroot;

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

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HealthScoreIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession register(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "HS User",
                                "email", email,
                                "password", "StrongPass123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    @Test
    void unauthenticatedReturns401AndScoresAreUserIsolated() throws Exception {
        mockMvc.perform(get("/api/health-score"))
                .andExpect(status().isUnauthorized());

        MockHttpSession sessionA = register("hsa@example.com");
        MockHttpSession sessionB = register("hsb@example.com");

        YearMonth lastFull = YearMonth.now().minusMonths(1);
        LocalDate txDate = lastFull.atDay(10);

        // User A: income 20000, expense 15000 (25% savings -> 100), Food budget 5000 vs 4000 spent (100), EF 45000 (3m -> 100), no debt (100)
        mockMvc.perform(post("/api/income").session(sessionA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "20000.00", "category", "Salary",
                                "transactionDate", txDate.toString(), "paymentMethod", "BANK_TRANSFER"))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/expenses").session(sessionA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "4000.00", "category", "Food",
                                "transactionDate", txDate.toString(), "paymentMethod", "UPI"))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/expenses").session(sessionA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "11000.00", "category", "Rent",
                                "transactionDate", txDate.toString(), "paymentMethod", "UPI"))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/budgets").session(sessionA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "category", "Food", "budgetMonth", lastFull.getMonthValue(),
                                "budgetYear", lastFull.getYear(), "limitAmount", "5000.00"))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/goals").session(sessionA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Emergency", "targetAmount", "45000.00",
                                "currentAmount", "45000.00", "goalType", "EMERGENCY_FUND"))))
                .andExpect(status().isCreated());

        // User B: empty history -> score null, does not affect User A
        mockMvc.perform(get("/api/health-score").session(sessionB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").isEmpty())
                .andExpect(jsonPath("$.warnings[0]").exists());

        mockMvc.perform(get("/api/health-score").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(100))
                .andExpect(jsonPath("$.band").value("EXCELLENT"))
                .andExpect(jsonPath("$.components.length()").value(4));
    }
}
