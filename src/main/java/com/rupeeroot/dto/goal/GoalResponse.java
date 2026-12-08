package com.rupeeroot.dto.goal;

import com.rupeeroot.entity.GoalStatus;
import com.rupeeroot.entity.GoalType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GoalResponse(
        Long id,
        String name,
        BigDecimal targetAmount,
        BigDecimal currentAmount,
        LocalDate targetDate,
        GoalStatus status,
        GoalType goalType,
        BigDecimal progressPercent
) {
}
