package com.rupeeroot.dto.analytics;

import java.math.BigDecimal;

public record WeeklySpendDto(
        String weekLabel,
        BigDecimal spent
) {
}
