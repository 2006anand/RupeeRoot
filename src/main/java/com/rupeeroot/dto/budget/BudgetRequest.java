package com.rupeeroot.dto.budget;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record BudgetRequest(
        @NotBlank(message = "Category is required")
        @Size(max = 50)
        String category,

        @NotNull(message = "Budget month is required")
        @Min(1) @Max(12)
        Integer budgetMonth,

        @NotNull(message = "Budget year is required")
        @Min(2000) @Max(2100)
        Integer budgetYear,

        @NotNull(message = "Limit amount is required")
        @DecimalMin(value = "0.01", message = "Budget limit must be greater than 0")
        BigDecimal limitAmount
) {
}
