package com.rupeeroot.controller;

import com.rupeeroot.dto.analytics.AnalyticsPeriod;
import com.rupeeroot.dto.analytics.AnalyticsSummaryDto;
import com.rupeeroot.dto.analytics.AnalyticsTrendsDto;
import com.rupeeroot.dto.analytics.CategoryBreakdownDto;
import com.rupeeroot.dto.analytics.ExpenseBreakdownResponse;
import com.rupeeroot.dto.analytics.MonthlyPointDto;
import com.rupeeroot.entity.TransactionType;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryDto> summary(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(analyticsService.getSummary(user.getUserId(), startDate, endDate));
    }

    @GetMapping("/monthly")
    public ResponseEntity<List<MonthlyPointDto>> monthly(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "6") int months,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(analyticsService.getMonthlySeries(user.getUserId(), months, startDate, endDate));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryBreakdownDto>> categories(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "EXPENSE") TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(analyticsService.getCategoryBreakdown(user.getUserId(), type, startDate, endDate));
    }

    @GetMapping("/expense-breakdown")
    public ResponseEntity<ExpenseBreakdownResponse> expenseBreakdown(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "MONTHLY") AnalyticsPeriod period,
            @RequestParam(defaultValue = "true") boolean includeAll
    ) {
        return ResponseEntity.ok(analyticsService.getExpenseBreakdown(user.getUserId(), period, includeAll));
    }

    @GetMapping("/trends")
    public ResponseEntity<AnalyticsTrendsDto> trends(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(analyticsService.getTrends(user.getUserId(), startDate, endDate));
    }
}
