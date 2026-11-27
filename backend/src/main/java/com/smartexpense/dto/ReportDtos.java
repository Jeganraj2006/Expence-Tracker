package com.smartexpense.dto;

import java.math.BigDecimal;
import java.util.List;

public final class ReportDtos {
    private ReportDtos() {}

    public record MonthlySummary(String month, BigDecimal totalIncome, BigDecimal totalExpense,
                                 BigDecimal netSavings, double savingsRate) {}

    public record MonthlyPoint(int month, BigDecimal income, BigDecimal expense) {}

    public record CategoryReportItem(Long categoryId, String category, BigDecimal total, double percentage) {}

    public record Suggestion(String category, BigDecimal currentSpend, BigDecimal suggestedCut, double elasticity) {}

    public record InsightResponse(String month,
                                  BigDecimal income,
                                  BigDecimal expenses,
                                  BigDecimal savings,
                                  BigDecimal savingsGoal,
                                  BigDecimal savingsGap,
                                  BigDecimal mandatorySpend,
                                  BigDecimal discretionarySpend,
                                  double mandatoryRatio,
                                  double discretionaryRatio,
                                  double stressScore,
                                  String spendingProfile,
                                  boolean optimizationFeasible,
                                  List<Suggestion> suggestions) {}
}
