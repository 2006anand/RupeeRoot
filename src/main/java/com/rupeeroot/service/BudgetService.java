package com.rupeeroot.service;

import com.rupeeroot.dto.budget.BudgetRequest;
import com.rupeeroot.dto.budget.BudgetResponse;

import java.util.List;

public interface BudgetService {
    List<BudgetResponse> listByMonth(Long userId, int month, int year);
    BudgetResponse create(Long userId, BudgetRequest request);
    BudgetResponse update(Long userId, Long id, BudgetRequest request);
    void delete(Long userId, Long id);
}
