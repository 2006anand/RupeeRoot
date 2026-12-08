package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.CategorySpendAggregate;
import com.rupeeroot.dto.health.MonthlyTypeAggregate;
import com.rupeeroot.entity.Budget;
import com.rupeeroot.entity.GoalType;
import com.rupeeroot.entity.SavingsGoal;
import com.rupeeroot.entity.TransactionType;
import com.rupeeroot.repository.BudgetRepository;
import com.rupeeroot.repository.SavingsGoalRepository;
import com.rupeeroot.repository.SplitExpenseRepository;
import com.rupeeroot.repository.TransactionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Component
public class HealthInputsLoader {

    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final SplitExpenseRepository splitExpenseRepository;

    public HealthInputsLoader(
            TransactionRepository transactionRepository,
            BudgetRepository budgetRepository,
            SavingsGoalRepository savingsGoalRepository,
            SplitExpenseRepository splitExpenseRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.splitExpenseRepository = splitExpenseRepository;
    }

    @Transactional(readOnly = true)
    public HealthInputs load(Long userId) {
        YearMonth currentMonth = YearMonth.now();
        YearMonth lastFullMonth = currentMonth.minusMonths(1);
        YearMonth windowStartMonth = currentMonth.minusMonths(HealthScoreConfig.LOOKBACK_FULL_MONTHS);

        LocalDate windowStart = windowStartMonth.atDay(1);
        LocalDate windowEnd = lastFullMonth.atEndOfMonth();

        // 1. Grouped transaction sums over the last 3 full months
        List<MonthlyTypeAggregate> monthlyAggs = transactionRepository.sumMonthlyByType(userId, windowStart, windowEnd);
        Set<YearMonth> distinctMonths = new HashSet<>();
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;

        for (MonthlyTypeAggregate agg : monthlyAggs) {
            distinctMonths.add(YearMonth.of(agg.year(), agg.month()));
            if (agg.type() == TransactionType.INCOME) {
                totalIncome = totalIncome.add(agg.total());
            } else {
                totalExpense = totalExpense.add(agg.total());
            }
        }

        int fullMonths = distinctMonths.size();
        BigDecimal avgIncome = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgExpense = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (fullMonths > 0) {
            BigDecimal divisor = BigDecimal.valueOf(fullMonths);
            avgIncome = totalIncome.divide(divisor, 2, RoundingMode.HALF_UP);
            avgExpense = totalExpense.divide(divisor, 2, RoundingMode.HALF_UP);
        }

        // 2. Budgets and grouped category spend for the last full month (no per-budget DB loop)
        List<Budget> rawBudgets = budgetRepository.findAllByUserIdAndBudgetMonthAndBudgetYearOrderByCategoryAsc(
                userId, lastFullMonth.getMonthValue(), lastFullMonth.getYear());
        List<HealthInputs.BudgetUtilization> budgetUtils = List.of();
        if (!rawBudgets.isEmpty()) {
            List<CategorySpendAggregate> spendAggs = transactionRepository.sumCategoryTotals(
                    userId, TransactionType.EXPENSE, lastFullMonth.atDay(1), lastFullMonth.atEndOfMonth());
            Map<String, BigDecimal> spentByCat = new HashMap<>();
            for (CategorySpendAggregate s : spendAggs) {
                spentByCat.put(s.category(), s.total());
            }
            budgetUtils = rawBudgets.stream()
                    .map(b -> new HealthInputs.BudgetUtilization(
                            b.getCategory(),
                            b.getLimitAmount(),
                            spentByCat.getOrDefault(b.getCategory(), BigDecimal.ZERO)
                    ))
                    .toList();
        }

        // 3. Emergency fund goal (single query)
        Optional<SavingsGoal> efGoal = savingsGoalRepository.findFirstByUserIdAndGoalTypeOrderByCreatedAtDesc(
                userId, GoalType.EMERGENCY_FUND);
        boolean hasEf = efGoal.isPresent();
        BigDecimal efAmount = efGoal.map(SavingsGoal::getCurrentAmount).orElse(BigDecimal.ZERO);

        // 4. Outstanding debt I owe from unsettled splits (single aggregate query)
        BigDecimal outstandingOwed = splitExpenseRepository.sumOutstandingOwed(userId);
        if (outstandingOwed == null) {
            outstandingOwed = BigDecimal.ZERO;
        }

        return new HealthInputs(
                fullMonths,
                avgIncome,
                avgExpense,
                budgetUtils,
                hasEf,
                efAmount.setScale(2, RoundingMode.HALF_UP),
                outstandingOwed.setScale(2, RoundingMode.HALF_UP)
        );
    }
}
