package com.rupeeroot.dto.health;

import java.math.BigDecimal;

public record ComponentScoreDto(
        ComponentType type,
        BigDecimal score,
        BigDecimal weight,
        ComponentStatus status,
        String detail
) {
}
