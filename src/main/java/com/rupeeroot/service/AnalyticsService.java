package com.rupeeroot.service;

import com.rupeeroot.dto.analytics.*;
import com.rupeeroot.entity.TransactionType;

import java.time.LocalDate;
import java.util.List;

public interface AnalyticsService {
    AnalyticsSummaryDto getSummary(Long userId, LocalDate startDate, LocalDate endDate);
    List<MonthlyPointDto> getMonthlySeries(Long userId, int months, LocalDate startDate, LocalDate endDate);
    List<CategoryBreakdownDto> getCategoryBreakdown(Long userId, TransactionType type, LocalDate startDate, LocalDate endDate);
    ExpenseBreakdownResponse getExpenseBreakdown(Long userId, AnalyticsPeriod period, boolean includeAllCategories);
    AnalyticsTrendsDto getTrends(Long userId, LocalDate startDate, LocalDate endDate);
}
