package com.rupeeroot.dto.analytics;

import java.math.BigDecimal;

public record MonthlyPointDto(
        String label,
        int year,
        int month,
        BigDecimal income,
        BigDecimal expenses,
        BigDecimal savings
) {
}
