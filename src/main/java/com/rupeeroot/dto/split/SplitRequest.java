package com.rupeeroot.dto.split;

import com.rupeeroot.entity.SplitDirection;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SplitRequest(
        @NotBlank(message = "Friend name is required")
        @Size(max = 100)
        String friendName,

        @NotNull(message = "Direction is required")
        SplitDirection direction,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        BigDecimal amount,

        @NotBlank(message = "Description is required")
        @Size(max = 255)
        String description,

        @NotNull(message = "Date is required")
        LocalDate expenseDate
) {
}
