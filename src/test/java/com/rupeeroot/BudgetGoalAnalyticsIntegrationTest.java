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

import java.time.LocalDate;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BudgetGoalAnalyticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void budgetsGoalsAndAnalyticsCalculations() throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Finance User",
                                "email", "finance.calc@example.com",
                                "password", "StrongPass123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        LocalDate today = LocalDate.now();
        String todayStr = today.toString();

        // Income: 30,000; Expense Food: 4,200; Expense Rent: 8,000
        mockMvc.perform(post("/api/income").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "30000.00", "category", "Salary",
                                "transactionDate", todayStr, "paymentMethod", "BANK_TRANSFER"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/expenses").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "4200.00", "category", "Food",
                                "transactionDate", todayStr, "paymentMethod", "UPI"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/expenses").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "amount", "8000.00", "category", "Rent",
                                "transactionDate", todayStr, "paymentMethod", "BANK_TRANSFER"))))
                .andExpect(status().isCreated());

        // Food Budget: 5000 -> spent 4200 (84% -> WARNING, remaining 800)
        mockMvc.perform(post("/api/budgets").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "category", "Food",
                                "budgetMonth", today.getMonthValue(),
                                "budgetYear", today.getYear(),
                                "limitAmount", "5000.00"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.spent").value(4200.00))
                .andExpect(jsonPath("$.remaining").value(800.00))
                .andExpect(jsonPath("$.utilizationPercent").value(84.00))
                .andExpect(jsonPath("$.alertLevel").value("WARNING"));

        // Goal: target 10000, initial 6000, add 4000 -> 100% COMPLETED (defaults to OTHER)
        MvcResult goalRes = mockMvc.perform(post("/api/goals").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Laptop Fund",
                                "targetAmount", "10000.00",
                                "currentAmount", "6000.00"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.progressPercent").value(60.00))
                .andExpect(jsonPath("$.goalType").value("OTHER"))
                .andReturn();

        // Only one EMERGENCY_FUND goal allowed per user
        mockMvc.perform(post("/api/goals").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Emergency Buffer",
                                "targetAmount", "30000.00",
                                "currentAmount", "15000.00",
                                "goalType", "EMERGENCY_FUND"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.goalType").value("EMERGENCY_FUND"));

        mockMvc.perform(post("/api/goals").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Second Emergency",
                                "targetAmount", "10000.00",
                                "goalType", "EMERGENCY_FUND"))))
                .andExpect(status().isConflict());
        JsonNode goalNode = objectMapper.readTree(goalRes.getResponse().getContentAsString());
        long goalId = goalNode.get("id").asLong();

        mockMvc.perform(patch("/api/goals/" + goalId + "/progress").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mode", "ADD", "amount", "4000.00"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(100.00))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Analytics summary: totalBalance = 30000 - 12200 = 17800
        mockMvc.perform(get("/api/analytics/summary").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value(17800.00))
                .andExpect(jsonPath("$.monthlyIncome").value(30000.00))
                .andExpect(jsonPath("$.monthlyExpenses").value(12200.00))
                .andExpect(jsonPath("$.monthlySavings").value(17800.00));

        mockMvc.perform(get("/api/analytics/categories?type=EXPENSE").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Rent"));

        for (String period : new String[]{"WEEKLY", "MONTHLY", "QUARTERLY", "BIANNUAL", "ANNUAL"}) {
            mockMvc.perform(get("/api/analytics/expense-breakdown?period=" + period + "&includeAll=true").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.period").value(period))
                    .andExpect(jsonPath("$.totalExpenses").value(12200.00))
                    .andExpect(jsonPath("$.categories.length()").value(10))
                    .andExpect(jsonPath("$.categories[0].category").value("Rent"))
                    .andExpect(jsonPath("$.categories[0].percentage").value(65.57))
                    .andExpect(jsonPath("$.categories[1].category").value("Food"))
                    .andExpect(jsonPath("$.categories[1].percentage").value(34.43));
        }
    }
}
