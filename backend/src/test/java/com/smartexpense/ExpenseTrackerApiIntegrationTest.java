package com.smartexpense;

import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Exercises the public API through Spring MVC and an in-memory relational database. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:expense_tracker;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ExpenseTrackerApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void userCanRegisterRecordTransactionsAndReadOwnReports() throws Exception {
        String token = register("api.user@example.com");
        JsonNode categories = getJson("/api/categories", token);
        long expenseCategoryId = categoryId(categories, "Eating Out");
        long incomeCategoryId = categoryId(categories, "Salary");

        long expenseId = createTransaction(token, 1250.50, "EXPENSE", "2026-11-20", expenseCategoryId, "Client lunch");
        createTransaction(token, 5000.00, "INCOME", "2026-11-01", incomeCategoryId, "November salary");

        mvc.perform(get("/api/transactions/{id}", expenseId).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(1250.50))
                .andExpect(jsonPath("$.categoryName").value("Eating Out"));
        mvc.perform(get("/api/transactions").param("search", "lunch").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/reports/summary").param("month", "2026-11").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(5000.00))
                .andExpect(jsonPath("$.totalExpense").value(1250.50))
                .andExpect(jsonPath("$.netSavings").value(3749.50));
    }

    @Test
    void apiRejectsInvalidRequestsAndPreventsCrossUserAccess() throws Exception {
        String firstToken = register("owner@example.com");
        JsonNode firstCategories = getJson("/api/categories", firstToken);
        long firstExpenseCategoryId = categoryId(firstCategories, "Eating Out");
        long transactionId = createTransaction(firstToken, 20.00, "EXPENSE", "2026-11-20", firstExpenseCategoryId, "Private");
        String otherToken = register("other@example.com");

        mvc.perform(get("/api/transactions/{id}", transactionId).header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/transactions")
                        .header("Authorization", bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "amount", 0,
                                "type", "EXPENSE",
                                "date", "2026-11-20",
                                "categoryId", firstExpenseCategoryId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasKey("amount")));
        mvc.perform(get("/api/transactions").param("from", "2026-12-01").param("to", "2026-11-01")
                        .header("Authorization", bearer(otherToken)))
                .andExpect(status().isBadRequest());
    }

    private String register(String email) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "name", "API Test User",
                                "email", email,
                                "password", "password123"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).path("token").asText();
    }

    private JsonNode getJson(String path, String token) throws Exception {
        MvcResult result = mvc.perform(get(path).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    private long categoryId(JsonNode categories, String name) {
        for (JsonNode category : categories) {
            if (name.equals(category.path("name").asText())) {
                return category.path("id").asLong();
            }
        }
        throw new AssertionError("Default category not found: " + name);
    }

    private long createTransaction(String token, double amount, String type, String date,
                                   long categoryId, String description) throws Exception {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("amount", amount);
        request.put("type", type);
        request.put("date", date);
        request.put("categoryId", categoryId);
        request.put("description", description);
        MvcResult result = mvc.perform(post("/api/transactions")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).path("id").asLong();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
