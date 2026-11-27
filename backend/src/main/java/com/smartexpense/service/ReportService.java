package com.smartexpense.service;

import com.smartexpense.dto.CategoryTotal;
import com.smartexpense.dto.ReportDtos.CategoryReportItem;
import com.smartexpense.dto.ReportDtos.MonthlyPoint;
import com.smartexpense.dto.ReportDtos.MonthlySummary;
import com.smartexpense.entity.TransactionType;
import com.smartexpense.entity.User;
import com.smartexpense.repository.TransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final TransactionRepository transactions;

    public ReportService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    public MonthlySummary monthlySummary(User user, YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        BigDecimal income = nz(transactions.sumByType(user.getId(), TransactionType.INCOME, from, to));
        BigDecimal expense = nz(transactions.sumByType(user.getId(), TransactionType.EXPENSE, from, to));
        BigDecimal net = income.subtract(expense);
        double rate = income.signum() > 0
                ? net.divide(income, 4, RoundingMode.HALF_UP).doubleValue()
                : 0.0;
        return new MonthlySummary(month.toString(), income, expense, net, rate);
    }

    /** Income vs expense for each of the 12 months of a year (months with no data are zero). */
    public List<MonthlyPoint> yearlyTrend(User user, int year) {
        BigDecimal[] income = new BigDecimal[12];
        BigDecimal[] expense = new BigDecimal[12];
        for (int i = 0; i < 12; i++) {
            income[i] = BigDecimal.ZERO;
            expense[i] = BigDecimal.ZERO;
        }
        for (Object[] row : transactions.monthlyTotals(user.getId(), LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))) {
            int idx = ((Number) row[0]).intValue() - 1;
            TransactionType type = (TransactionType) row[1];
            BigDecimal total = nz((BigDecimal) row[2]);
            if (type == TransactionType.INCOME) income[idx] = total; else expense[idx] = total;
        }
        List<MonthlyPoint> points = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            points.add(new MonthlyPoint(i + 1, income[i], expense[i]));
        }
        return points;
    }

    public List<CategoryReportItem> categoryReport(User user, YearMonth month, TransactionType type) {
        List<CategoryTotal> totals = transactions.categoryTotals(user.getId(), type, month.atDay(1), month.atEndOfMonth());
        BigDecimal sum = totals.stream().map(CategoryTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return totals.stream().map(c -> new CategoryReportItem(
                c.categoryId(),
                c.name(),
                c.total(),
                sum.signum() > 0 ? c.total().multiply(BigDecimal.valueOf(100)).divide(sum, 2, RoundingMode.HALF_UP).doubleValue() : 0.0
        )).toList();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
