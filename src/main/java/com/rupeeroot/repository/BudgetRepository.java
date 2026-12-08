package com.rupeeroot.repository;

import com.rupeeroot.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findAllByUserIdAndBudgetMonthAndBudgetYearOrderByCategoryAsc(Long userId, Integer budgetMonth, Integer budgetYear);
    Optional<Budget> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndCategoryAndBudgetMonthAndBudgetYear(Long userId, String category, Integer budgetMonth, Integer budgetYear);
}
