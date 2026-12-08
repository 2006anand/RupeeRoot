package com.rupeeroot.dto.health;

import java.math.BigDecimal;

public record CategorySpendAggregate(
        String category,
        BigDecimal total
) {
}
