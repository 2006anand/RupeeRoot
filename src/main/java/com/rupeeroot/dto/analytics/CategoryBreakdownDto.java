package com.rupeeroot.dto.analytics;

import java.math.BigDecimal;

public record CategoryBreakdownDto(
        String category,
        BigDecimal total,
        BigDecimal percentage
) {
}
