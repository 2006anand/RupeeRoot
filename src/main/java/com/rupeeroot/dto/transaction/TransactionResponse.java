package com.rupeeroot.dto.transaction;

import com.rupeeroot.entity.PaymentMethod;
import com.rupeeroot.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TransactionResponse(
        Long id,
        TransactionType type,
        BigDecimal amount,
        String category,
        String description,
        LocalDate transactionDate,
        PaymentMethod paymentMethod,
        Instant createdAt
) {
}
