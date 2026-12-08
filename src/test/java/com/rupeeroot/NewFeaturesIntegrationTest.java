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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NewFeaturesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void recurringSplitsCsvAlertsDemoSeedAndDeleteAccount() throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Pro User",
                                "email", "pro.features@example.com",
                                "password", "StrongPass123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        LocalDate today = LocalDate.now();

        // 1. Recurring item + 1-click log
        MvcResult recRes = mockMvc.perform(post("/api/recurring").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Hostel Rent",
                                "type", "EXPENSE",
                                "amount", "6000.00",
                                "category", "Rent",
                                "paymentMethod", "UPI",
                                "dayOfMonth", 5,
                                "nextDueDate", today.plusDays(1).toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dueSoon").value(true))
                .andReturn();
        long recId = objectMapper.readTree(recRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/recurring/" + recId + "/log").session(session).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(6000.00));

        // 2. Splits / IOUs + settle & log
        MvcResult spRes = mockMvc.perform(post("/api/splits").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "friendName", "Rohan",
                                "direction", "OWED_TO_ME",
                                "amount", "750.00",
                                "description", "=SUM(1,2) dinner",
                                "expenseDate", today.toString()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long splitId = objectMapper.readTree(spRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/splits").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owedToMeTotal").value(750.00))
                .andExpect(jsonPath("$.netBalance").value(750.00));

        mockMvc.perform(post("/api/splits/" + splitId + "/settle").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("recordTransaction", true, "paymentMethod", "UPI"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settled").value(true));

        // 3. Seed demo data -> alerts & dailySafeToSpend & CSV export
        mockMvc.perform(post("/api/profile/demo-data").session(session).with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/analytics/summary").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailySafeToSpend").isNumber());

        mockMvc.perform(get("/api/alerts").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/transactions/export").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("rupeeroot-transactions.csv")))
                .andExpect(content().string(containsString("id,date,type,category,payment_method,amount,description")))
                .andExpect(content().string(containsString("Hostel Rent")));

        // 4. Delete account invalidates session
        mockMvc.perform(delete("/api/profile").session(session).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }
}
