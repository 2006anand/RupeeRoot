package com.rupeeroot.dto.goal;

import com.rupeeroot.entity.GoalStatus;
import com.rupeeroot.entity.GoalType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GoalRequest(
        @NotBlank(message = "Goal name is required")
        @Size(max = 120)
        String name,

        @NotNull(message = "Target amount is required")
        @DecimalMin(value = "0.01", message = "Target amount must be greater than 0")
        BigDecimal targetAmount,

        @DecimalMin(value = "0.00", message = "Current amount cannot be negative")
        BigDecimal currentAmount,

        LocalDate targetDate,

        GoalStatus status,

        GoalType goalType
) {
}
