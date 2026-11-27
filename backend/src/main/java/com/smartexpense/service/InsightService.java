package com.smartexpense.service;

import com.smartexpense.dto.CategoryTotal;
import com.smartexpense.dto.ReportDtos.InsightResponse;
import com.smartexpense.dto.ReportDtos.Suggestion;
import com.smartexpense.entity.TransactionType;
import com.smartexpense.entity.User;
import com.smartexpense.repository.TransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spending insights, ported from the Python modules of the original Smart Spending Analysis project:
 * financial stress score (spending_pattern_analysis.py) and the elasticity-weighted
 * greedy savings optimizer (savings_optimization_engine.py).
 */
@Service
@Transactional(readOnly = true)
public class InsightService {

    static final double MANDATORY_WEIGHT = 0.65;
    static final double DISCRETIONARY_WEIGHT = 0.35;
    static final double CONSERVATIVE_MAX = 0.35;
    static final double BALANCED_MAX = 0.50;

    private final TransactionRepository transactions;

    public InsightService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    public InsightResponse insights(User user, YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();

        BigDecimal income = nz(transactions.sumByType(user.getId(), TransactionType.INCOME, from, to));
        BigDecimal expenses = nz(transactions.sumByType(user.getId(), TransactionType.EXPENSE, from, to));
        List<CategoryTotal> cats = transactions.categoryTotals(user.getId(), TransactionType.EXPENSE, from, to);

        BigDecimal mandatory = BigDecimal.ZERO;
        BigDecimal discretionary = BigDecimal.ZERO;
        for (CategoryTotal c : cats) {
            if (c.discretionary()) discretionary = discretionary.add(c.total());
            else mandatory = mandatory.add(c.total());
        }

        BigDecimal savings = income.subtract(expenses);
        BigDecimal goal = user.getMonthlySavingsGoal() == null ? BigDecimal.ZERO : user.getMonthlySavingsGoal();
        BigDecimal gap = goal.subtract(savings).max(BigDecimal.ZERO);

        double mandatoryRatio = ratio(mandatory, income);
        double discretionaryRatio = ratio(discretionary, income);
        double stress = round4(MANDATORY_WEIGHT * mandatoryRatio + DISCRETIONARY_WEIGHT * discretionaryRatio);
        String profile = profile(income, stress);

        // Savings optimizer: biggest (elasticity x spend share) categories are trimmed first.
        List<CategoryTotal> candidates = cats.stream()
                .filter(c -> c.elasticity() > 0)
                .sorted(Comparator.comparingDouble((CategoryTotal c) -> priority(c, income)).reversed())
                .toList();

        List<Suggestion> suggestions = new ArrayList<>();
        BigDecimal remaining = gap;
        BigDecimal totalOptimizable = BigDecimal.ZERO;
        for (CategoryTotal c : candidates) {
            BigDecimal capacity = c.total().multiply(BigDecimal.valueOf(c.elasticity())).setScale(2, RoundingMode.HALF_UP);
            totalOptimizable = totalOptimizable.add(capacity);
            if (remaining.signum() > 0) {
                BigDecimal cut = capacity.min(remaining);
                if (cut.signum() > 0) {
                    suggestions.add(new Suggestion(c.name(), c.total(), cut, c.elasticity()));
                    remaining = remaining.subtract(cut);
                }
            }
        }
        boolean feasible = totalOptimizable.compareTo(gap) >= 0;

        return new InsightResponse(month.toString(), income, expenses, savings, goal, gap,
                mandatory, discretionary, mandatoryRatio, discretionaryRatio, stress, profile, feasible, suggestions);
    }

    private static double priority(CategoryTotal c, BigDecimal income) {
        double share = income.signum() > 0 ? c.total().doubleValue() / income.doubleValue() : c.total().doubleValue();
        return c.elasticity() * share;
    }

    private static String profile(BigDecimal income, double stress) {
        if (income.signum() <= 0) return "No income recorded";
        if (stress <= CONSERVATIVE_MAX) return "Conservative";
        if (stress <= BALANCED_MAX) return "Balanced";
        return "Aggressive";
    }

    private static double ratio(BigDecimal part, BigDecimal income) {
        if (income.signum() <= 0) return 0.0;
        return round4(part.divide(income, 6, RoundingMode.HALF_UP).doubleValue());
    }

    private static double round4(double v) {
        return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
