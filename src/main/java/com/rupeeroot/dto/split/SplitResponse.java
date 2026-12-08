package com.rupeeroot.dto.split;

import com.rupeeroot.entity.SplitDirection;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record SplitResponse(
        Long id,
        String friendName,
        SplitDirection direction,
        BigDecimal amount,
        String description,
        LocalDate expenseDate,
        boolean settled,
        Instant settledAt
) {
}
