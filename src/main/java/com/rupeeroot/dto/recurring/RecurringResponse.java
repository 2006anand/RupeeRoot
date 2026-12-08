package com.rupeeroot.dto.recurring;

import com.rupeeroot.entity.PaymentMethod;
import com.rupeeroot.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringResponse(
        Long id,
        String title,
        TransactionType type,
        BigDecimal amount,
        String category,
        PaymentMethod paymentMethod,
        Integer dayOfMonth,
        LocalDate nextDueDate,
        boolean active,
        boolean dueSoon
) {
}
