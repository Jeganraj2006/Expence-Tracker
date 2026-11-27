package com.smartexpense.controller;

import com.smartexpense.dto.ReportDtos.CategoryReportItem;
import com.smartexpense.dto.ReportDtos.InsightResponse;
import com.smartexpense.dto.ReportDtos.MonthlyPoint;
import com.smartexpense.dto.ReportDtos.MonthlySummary;
import com.smartexpense.entity.TransactionType;
import com.smartexpense.security.CurrentUser;
import com.smartexpense.service.InsightService;
import com.smartexpense.service.ReportService;
import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final CurrentUser currentUser;
    private final ReportService reportService;
    private final InsightService insightService;

    public ReportController(CurrentUser currentUser, ReportService reportService, InsightService insightService) {
        this.currentUser = currentUser;
        this.reportService = reportService;
        this.insightService = insightService;
    }

    /** Month format: yyyy-MM (defaults to the current month). */
    @GetMapping("/summary")
    public MonthlySummary summary(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return reportService.monthlySummary(currentUser.get(), month == null ? YearMonth.now() : month);
    }

    @GetMapping("/trend")
    public List<MonthlyPoint> trend(@RequestParam(required = false) Integer year) {
        return reportService.yearlyTrend(currentUser.get(), year == null ? YearMonth.now().getYear() : year);
    }

    @GetMapping("/categories")
    public List<CategoryReportItem> categories(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            @RequestParam(defaultValue = "EXPENSE") TransactionType type) {
        return reportService.categoryReport(currentUser.get(), month == null ? YearMonth.now() : month, type);
    }

    @GetMapping("/insights")
    public InsightResponse insights(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return insightService.insights(currentUser.get(), month == null ? YearMonth.now() : month);
    }
}
