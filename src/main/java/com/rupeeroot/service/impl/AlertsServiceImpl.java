package com.rupeeroot.service.impl;

import com.rupeeroot.dto.analytics.AlertItemDto;
import com.rupeeroot.dto.budget.BudgetResponse;
import com.rupeeroot.dto.goal.GoalResponse;
import com.rupeeroot.entity.GoalStatus;
import com.rupeeroot.entity.RecurringTransaction;
import com.rupeeroot.repository.RecurringTransactionRepository;
import com.rupeeroot.service.AlertsService;
import com.rupeeroot.service.BudgetService;
import com.rupeeroot.service.SavingsGoalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
public class AlertsServiceImpl implements AlertsService {

    private final BudgetService budgetService;
    private final RecurringTransactionRepository recurringRepository;
    private final SavingsGoalService goalService;

    public AlertsServiceImpl(
            BudgetService budgetService,
            RecurringTransactionRepository recurringRepository,
            SavingsGoalService goalService
    ) {
        this.budgetService = budgetService;
        this.recurringRepository = recurringRepository;
        this.goalService = goalService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlertItemDto> listAlerts(Long userId) {
        List<AlertItemDto> alerts = new ArrayList<>();
        YearMonth now = YearMonth.now();
        LocalDate today = LocalDate.now();

        for (BudgetResponse b : budgetService.listByMonth(userId, now.getMonthValue(), now.getYear())) {
            if ("EXCEEDED".equals(b.alertLevel())) {
                alerts.add(new AlertItemDto(
                        "DANGER",
                        b.category() + " budget exceeded",
                        "Spent ₹" + b.spent() + " of ₹" + b.limitAmount() + " (" + b.utilizationPercent() + "%)",
                        "/budgets.html"
                ));
            } else if ("WARNING".equals(b.alertLevel())) {
                alerts.add(new AlertItemDto(
                        "WARNING",
                        b.category() + " budget near limit",
                        "At " + b.utilizationPercent() + "% of ₹" + b.limitAmount(),
                        "/budgets.html"
                ));
            }
        }

        for (RecurringTransaction r : recurringRepository
                .findAllByUserIdAndActiveTrueAndNextDueDateLessThanEqualOrderByNextDueDateAsc(userId, today.plusDays(5))) {
            String timing = r.getNextDueDate().isBefore(today) ? "Overdue (" + r.getNextDueDate() + ")"
                    : (r.getNextDueDate().equals(today) ? "Due today" : "Due " + r.getNextDueDate());
            alerts.add(new AlertItemDto(
                    "INFO",
                    r.getTitle() + " (" + timing + ")",
                    "₹" + r.getAmount() + " • " + r.getCategory(),
                    "/recurring.html"
            ));
        }

        LocalDate goalCutoff = today.plusDays(14);
        for (GoalResponse g : goalService.list(userId)) {
            if (g.status() == GoalStatus.ACTIVE && g.targetDate() != null && !g.targetDate().isAfter(goalCutoff)) {
                alerts.add(new AlertItemDto(
                        "WARNING",
                        "Goal deadline approaching: " + g.name(),
                        g.progressPercent() + "% funded • target " + g.targetDate(),
                        "/goals.html"
                ));
            }
        }

        return alerts;
    }
}
