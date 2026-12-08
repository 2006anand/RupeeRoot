package com.rupeeroot.service.impl;

import com.rupeeroot.dto.analytics.*;
import com.rupeeroot.dto.budget.BudgetResponse;
import com.rupeeroot.entity.TransactionType;
import com.rupeeroot.repository.TransactionRepository;
import com.rupeeroot.service.AnalyticsService;
import com.rupeeroot.service.BudgetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.*;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);

    private final TransactionRepository transactionRepository;
    private final BudgetService budgetService;

    public AnalyticsServiceImpl(TransactionRepository transactionRepository, BudgetService budgetService) {
        this.transactionRepository = transactionRepository;
        this.budgetService = budgetService;
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsSummaryDto getSummary(Long userId, LocalDate startDate, LocalDate endDate) {
        BigDecimal totalIncome = transactionRepository.sumAmountByUserAndType(
                userId, TransactionType.INCOME);
        BigDecimal totalExpenses = transactionRepository.sumAmountByUserAndType(
                userId, TransactionType.EXPENSE);
        BigDecimal totalBalance = totalIncome.subtract(totalExpenses);

        YearMonth currentMonth = YearMonth.now();
        LocalDate monthStart = currentMonth.atDay(1);
        LocalDate monthEnd = currentMonth.atEndOfMonth();

        BigDecimal monthlyIncome = transactionRepository.sumAmountByUserAndTypeAndDateBetween(
                userId, TransactionType.INCOME, monthStart, monthEnd);
        BigDecimal monthlyExpenses = transactionRepository.sumAmountByUserAndTypeAndDateBetween(
                userId, TransactionType.EXPENSE, monthStart, monthEnd);
        BigDecimal monthlySavings = monthlyIncome.subtract(monthlyExpenses);

        LocalDate effStart = startDate != null ? startDate : (endDate != null ? LocalDate.of(1900, 1, 1) : monthStart);
        LocalDate effEnd = endDate != null ? endDate : (startDate != null ? LocalDate.of(2999, 12, 31) : monthEnd);
        BigDecimal filteredIncome = (startDate == null && endDate == null)
                ? monthlyIncome
                : transactionRepository.sumAmountByUserAndTypeAndDateBetween(userId, TransactionType.INCOME, effStart, effEnd);
        BigDecimal filteredExpenses = (startDate == null && endDate == null)
                ? monthlyExpenses
                : transactionRepository.sumAmountByUserAndTypeAndDateBetween(userId, TransactionType.EXPENSE, effStart, effEnd);
        BigDecimal filteredSavings = filteredIncome.subtract(filteredExpenses);

        BigDecimal savingsRate = filteredIncome.compareTo(BigDecimal.ZERO) > 0
                ? filteredSavings.multiply(HUNDRED).divide(filteredIncome, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<BudgetResponse> currentBudgets = budgetService.listByMonth(
                userId, currentMonth.getMonthValue(), currentMonth.getYear());
        BigDecimal poolRemaining;
        if (!currentBudgets.isEmpty()) {
            poolRemaining = currentBudgets.stream()
                    .map(BudgetResponse::remaining)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
            poolRemaining = monthlySavings;
        }
        int remainingDays = Math.max(1, currentMonth.lengthOfMonth() - LocalDate.now().getDayOfMonth() + 1);
        BigDecimal dailySafeToSpend = poolRemaining.compareTo(BigDecimal.ZERO) > 0
                ? poolRemaining.divide(BigDecimal.valueOf(remainingDays), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return new AnalyticsSummaryDto(
                totalBalance,
                totalIncome,
                totalExpenses,
                monthlyIncome,
                monthlyExpenses,
                monthlySavings,
                filteredIncome,
                filteredExpenses,
                filteredSavings,
                savingsRate,
                dailySafeToSpend
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<MonthlyPointDto> getMonthlySeries(Long userId, int months, LocalDate startDate, LocalDate endDate) {
        int clampedMonths = Math.max(1, Math.min(24, months));
        YearMonth endYm = endDate != null ? YearMonth.from(endDate) : YearMonth.now();
        YearMonth startYm = startDate != null ? YearMonth.from(startDate) : endYm.minusMonths(clampedMonths - 1L);
        if (startYm.isAfter(endYm)) {
            startYm = endYm;
        }

        LocalDate rangeStart = startDate != null ? startDate : startYm.atDay(1);
        LocalDate rangeEnd = endDate != null ? endDate : endYm.atEndOfMonth();

        Map<YearMonth, BigDecimal> incomeByMonth = new HashMap<>();
        Map<YearMonth, BigDecimal> expenseByMonth = new HashMap<>();

        for (Object[] row : transactionRepository.sumDailyTotals(userId, rangeStart, rangeEnd)) {
            LocalDate date = (LocalDate) row[0];
            TransactionType type = (TransactionType) row[1];
            BigDecimal amount = (BigDecimal) row[2];
            YearMonth ym = YearMonth.from(date);
            if (type == TransactionType.INCOME) {
                incomeByMonth.merge(ym, amount, BigDecimal::add);
            } else {
                expenseByMonth.merge(ym, amount, BigDecimal::add);
            }
        }

        List<MonthlyPointDto> points = new ArrayList<>();
        YearMonth cursor = startYm;
        while (!cursor.isAfter(endYm)) {
            BigDecimal inc = incomeByMonth.getOrDefault(cursor, BigDecimal.ZERO);
            BigDecimal exp = expenseByMonth.getOrDefault(cursor, BigDecimal.ZERO);
            points.add(new MonthlyPointDto(
                    cursor.format(MONTH_LABEL),
                    cursor.getYear(),
                    cursor.getMonthValue(),
                    inc,
                    exp,
                    inc.subtract(exp)
            ));
            cursor = cursor.plusMonths(1);
        }
        return points;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryBreakdownDto> getCategoryBreakdown(Long userId, TransactionType type, LocalDate startDate, LocalDate endDate) {
        TransactionType effType = type != null ? type : TransactionType.EXPENSE;
        YearMonth currentMonth = YearMonth.now();
        LocalDate effStart = startDate != null ? startDate : currentMonth.atDay(1);
        LocalDate effEnd = endDate != null ? endDate : currentMonth.atEndOfMonth();

        List<Object[]> rows = transactionRepository.sumByCategory(userId, effType, effStart, effEnd);
        return buildCategoryBreakdownList(rows, false);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseBreakdownResponse getExpenseBreakdown(Long userId, AnalyticsPeriod period, boolean includeAllCategories) {
        AnalyticsPeriod effPeriod = period != null ? period : AnalyticsPeriod.MONTHLY;
        LocalDate today = LocalDate.now();
        LocalDate startDate;
        LocalDate endDate;

        switch (effPeriod) {
            case WEEKLY -> {
                startDate = today.minusDays(6);
                endDate = today;
            }
            case MONTHLY -> {
                YearMonth ym = YearMonth.from(today);
                startDate = ym.atDay(1);
                endDate = ym.atEndOfMonth();
            }
            case QUARTERLY -> {
                int qStartMonth = ((today.getMonthValue() - 1) / 3) * 3 + 1;
                startDate = LocalDate.of(today.getYear(), qStartMonth, 1);
                endDate = startDate.plusMonths(2).withDayOfMonth(startDate.plusMonths(2).lengthOfMonth());
            }
            case BIANNUAL -> {
                startDate = today.minusMonths(5).withDayOfMonth(1);
                endDate = YearMonth.from(today).atEndOfMonth();
            }
            case ANNUAL -> {
                startDate = LocalDate.of(today.getYear(), 1, 1);
                endDate = LocalDate.of(today.getYear(), 12, 31);
            }
            default -> {
                YearMonth ym = YearMonth.from(today);
                startDate = ym.atDay(1);
                endDate = ym.atEndOfMonth();
            }
        }

        List<Object[]> rows = transactionRepository.sumByCategory(userId, TransactionType.EXPENSE, startDate, endDate);
        List<CategoryBreakdownDto> categories = buildCategoryBreakdownList(rows, includeAllCategories);
        BigDecimal grandTotal = categories.stream()
                .map(CategoryBreakdownDto::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ExpenseBreakdownResponse(effPeriod, startDate, endDate, grandTotal, categories);
    }

    private List<CategoryBreakdownDto> buildCategoryBreakdownList(List<Object[]> rows, boolean includeAllExpenseCategories) {
        Map<String, BigDecimal> totalsByCategory = new LinkedHashMap<>();
        for (Object[] r : rows) {
            totalsByCategory.put((String) r[0], (BigDecimal) r[1]);
        }

        if (includeAllExpenseCategories) {
            List<String> sortedAll = TransactionServiceImpl.EXPENSE_CATEGORIES.stream().sorted().toList();
            for (String cat : sortedAll) {
                totalsByCategory.putIfAbsent(cat, BigDecimal.ZERO);
            }
        }

        BigDecimal grandTotal = totalsByCategory.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return totalsByCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(e -> {
                    BigDecimal total = e.getValue();
                    BigDecimal pct = grandTotal.compareTo(BigDecimal.ZERO) == 0
                            ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                            : total.multiply(HUNDRED).divide(grandTotal, 2, RoundingMode.HALF_UP);
                    return new CategoryBreakdownDto(e.getKey(), total, pct);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsTrendsDto getTrends(Long userId, LocalDate startDate, LocalDate endDate) {
        LocalDate effEnd = endDate != null ? endDate : LocalDate.now();
        LocalDate effStart = startDate != null ? startDate : effEnd.minusWeeks(7);

        Map<String, BigDecimal> weekTotals = new LinkedHashMap<>();
        WeekFields wf = WeekFields.ISO;
        for (Object[] row : transactionRepository.sumDailyTotals(userId, effStart, effEnd)) {
            LocalDate date = (LocalDate) row[0];
            TransactionType type = (TransactionType) row[1];
            BigDecimal amount = (BigDecimal) row[2];
            if (type == TransactionType.EXPENSE) {
                int week = date.get(wf.weekOfWeekBasedYear());
                int year = date.get(wf.weekBasedYear());
                String key = String.format("%d-W%02d", year, week);
                weekTotals.merge(key, amount, BigDecimal::add);
            }
        }

        List<WeeklySpendDto> weekly = weekTotals.entrySet().stream()
                .map(e -> new WeeklySpendDto(e.getKey(), e.getValue()))
                .toList();

        YearMonth now = YearMonth.now();
        List<BudgetResponse> budgets = budgetService.listByMonth(userId, now.getMonthValue(), now.getYear());
        return new AnalyticsTrendsDto(weekly, budgets);
    }
}
