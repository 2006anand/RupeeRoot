package com.rupeeroot.dto.transaction;

import com.rupeeroot.entity.PaymentMethod;
import com.rupeeroot.entity.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionRequest(
        @NotNull(message = "Transaction type is required")
        TransactionType type,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        @Digits(integer = 13, fraction = 2, message = "Amount supports up to 2 decimal places")
        BigDecimal amount,

        @NotBlank(message = "Category is required")
        @Size(max = 50)
        String category,

        @Size(max = 255)
        String description,

        @NotNull(message = "Date is required")
        LocalDate transactionDate,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod
) {
}
