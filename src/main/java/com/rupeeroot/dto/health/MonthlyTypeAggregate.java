package com.rupeeroot.dto.health;

import com.rupeeroot.entity.TransactionType;

import java.math.BigDecimal;

public record MonthlyTypeAggregate(
        int year,
        int month,
        TransactionType type,
        BigDecimal total
) {
}
