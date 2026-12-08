package com.rupeeroot.service.impl;

import com.rupeeroot.dto.budget.BudgetRequest;
import com.rupeeroot.dto.budget.BudgetResponse;
import com.rupeeroot.entity.Budget;
import com.rupeeroot.entity.TransactionType;
import com.rupeeroot.entity.User;
import com.rupeeroot.exception.BadRequestException;
import com.rupeeroot.exception.DuplicateResourceException;
import com.rupeeroot.exception.ResourceNotFoundException;
import com.rupeeroot.repository.BudgetRepository;
import com.rupeeroot.repository.TransactionRepository;
import com.rupeeroot.repository.UserRepository;
import com.rupeeroot.service.BudgetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BudgetServiceImpl implements BudgetService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal WARNING_THRESHOLD = new BigDecimal("80");

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public BudgetServiceImpl(
            BudgetRepository budgetRepository,
            TransactionRepository transactionRepository,
            UserRepository userRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BudgetResponse> listByMonth(Long userId, int month, int year) {
        if (month < 1 || month > 12 || year < 2000 || year > 2100) {
            throw new BadRequestException("Invalid month or year");
        }
        List<Budget> budgets = budgetRepository.findAllByUserIdAndBudgetMonthAndBudgetYearOrderByCategoryAsc(userId, month, year);
        if (budgets.isEmpty()) {
            return List.of();
        }
        Map<String, BigDecimal> spentByCategory = loadMonthlySpentMap(userId, month, year);
        return budgets.stream()
                .map(b -> toResponse(b, spentByCategory.getOrDefault(b.getCategory(), BigDecimal.ZERO)))
                .toList();
    }

    @Override
    @Transactional
    public BudgetResponse create(Long userId, BudgetRequest request) {
        String category = request.category().trim();
        if (!TransactionServiceImpl.EXPENSE_CATEGORIES.contains(category)) {
            throw new BadRequestException("Invalid expense category for budget: " + category);
        }
        if (budgetRepository.existsByUserIdAndCategoryAndBudgetMonthAndBudgetYear(
                userId, category, request.budgetMonth(), request.budgetYear())) {
            throw new DuplicateResourceException("A budget for this category and month already exists");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Budget budget = new Budget();
        budget.setUser(user);
        budget.setCategory(category);
        budget.setBudgetMonth(request.budgetMonth());
        budget.setBudgetYear(request.budgetYear());
        budget.setLimitAmount(request.limitAmount());
        Budget saved = budgetRepository.save(budget);

        Map<String, BigDecimal> spentMap = loadMonthlySpentMap(userId, saved.getBudgetMonth(), saved.getBudgetYear());
        return toResponse(saved, spentMap.getOrDefault(saved.getCategory(), BigDecimal.ZERO));
    }

    @Override
    @Transactional
    public BudgetResponse update(Long userId, Long id, BudgetRequest request) {
        Budget budget = budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        budget.setLimitAmount(request.limitAmount());
        Budget saved = budgetRepository.save(budget);

        Map<String, BigDecimal> spentMap = loadMonthlySpentMap(userId, saved.getBudgetMonth(), saved.getBudgetYear());
        return toResponse(saved, spentMap.getOrDefault(saved.getCategory(), BigDecimal.ZERO));
    }

    @Override
    @Transactional
    public void delete(Long userId, Long id) {
        Budget budget = budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        budgetRepository.delete(budget);
    }

    private Map<String, BigDecimal> loadMonthlySpentMap(Long userId, int month, int year) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        Map<String, BigDecimal> map = new HashMap<>();
        for (Object[] row : transactionRepository.sumByCategory(userId, TransactionType.EXPENSE, start, end)) {
            map.put((String) row[0], (BigDecimal) row[1]);
        }
        return map;
    }

    private static BudgetResponse toResponse(Budget b, BigDecimal spent) {
        BigDecimal limit = b.getLimitAmount();
        BigDecimal remaining = limit.subtract(spent);
        BigDecimal utilization = limit.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : spent.multiply(HUNDRED).divide(limit, 2, RoundingMode.HALF_UP);

        String alertLevel = "NORMAL";
        if (spent.compareTo(limit) > 0) {
            alertLevel = "EXCEEDED";
        } else if (utilization.compareTo(WARNING_THRESHOLD) >= 0) {
            alertLevel = "WARNING";
        }

        return new BudgetResponse(
                b.getId(),
                b.getCategory(),
                b.getBudgetMonth(),
                b.getBudgetYear(),
                limit,
                spent,
                remaining,
                utilization,
                alertLevel
        );
    }
}
