package com.smartexpense.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.smartexpense.dto.CategoryTotal;
import com.smartexpense.dto.ReportDtos.InsightResponse;
import com.smartexpense.dto.ReportDtos.Suggestion;
import com.smartexpense.entity.TransactionType;
import com.smartexpense.entity.User;
import com.smartexpense.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InsightServiceTest {

    private TransactionRepository repo;
    private InsightService service;
    private User user;

    @BeforeEach
    void setUp() {
        repo = mock(TransactionRepository.class);
        service = new InsightService(repo);
        user = new User();
        user.setId(1L);
    }

    private void stubMonth(String income, String... unused) {
        when(repo.sumByType(eq(1L), eq(TransactionType.INCOME), any(), any())).thenReturn(new BigDecimal(income));
        when(repo.sumByType(eq(1L), eq(TransactionType.EXPENSE), any(), any())).thenReturn(new BigDecimal("28000.00"));
        when(repo.categoryTotals(eq(1L), eq(TransactionType.EXPENSE), any(), any())).thenReturn(List.of(
                new CategoryTotal(1L, "Rent", false, 0.0, new BigDecimal("15000.00")),
                new CategoryTotal(2L, "Groceries", false, 0.4, new BigDecimal("5000.00")),
                new CategoryTotal(3L, "Eating Out", true, 0.9, new BigDecimal("5000.00")),
                new CategoryTotal(4L, "Entertainment", true, 0.85, new BigDecimal("3000.00"))));
    }

    @Test
    void closesSavingsGapGreedilyByPriority() {
        stubMonth("50000.00");
        user.setMonthlySavingsGoal(new BigDecimal("30000.00")); // actual savings = 22000 -> gap 8000

        InsightResponse r = service.insights(user, YearMonth.of(2026, 11));

        assertEquals(0, new BigDecimal("8000.00").compareTo(r.savingsGap()));
        assertTrue(r.optimizationFeasible());
        assertEquals("Eating Out", r.suggestions().get(0).category());
        assertEquals(0, new BigDecimal("4500.00").compareTo(r.suggestions().get(0).suggestedCut()));
        BigDecimal totalCut = r.suggestions().stream().map(Suggestion::suggestedCut).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, new BigDecimal("8000.00").compareTo(totalCut));
    }

    @Test
    void computesStressScoreAndProfile() {
        stubMonth("50000.00");
        user.setMonthlySavingsGoal(BigDecimal.ZERO);

        InsightResponse r = service.insights(user, YearMonth.of(2026, 11));

        assertEquals(0.4, r.mandatoryRatio(), 1e-9);
        assertEquals(0.16, r.discretionaryRatio(), 1e-9);
        assertEquals(0.316, r.stressScore(), 1e-9); // 0.65 * 0.40 + 0.35 * 0.16
        assertEquals("Conservative", r.spendingProfile());
        assertTrue(r.suggestions().isEmpty());
    }

    @Test
    void noIncomeGivesNeutralProfile() {
        stubMonth("0");
        InsightResponse r = service.insights(user, YearMonth.of(2026, 11));
        assertEquals("No income recorded", r.spendingProfile());
        assertEquals(0.0, r.stressScore(), 1e-9);
    }
}
