package com.rupeeroot.dto.recurring;

import com.rupeeroot.entity.PaymentMethod;
import com.rupeeroot.entity.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 100)
        String title,

        @NotNull(message = "Type is required")
        TransactionType type,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        BigDecimal amount,

        @NotBlank(message = "Category is required")
        @Size(max = 50)
        String category,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @NotNull(message = "Day of month is required")
        @Min(1) @Max(28)
        Integer dayOfMonth,

        LocalDate nextDueDate,

        Boolean active
) {
}
