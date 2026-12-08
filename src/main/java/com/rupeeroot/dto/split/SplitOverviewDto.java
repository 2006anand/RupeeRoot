package com.rupeeroot.dto.split;

import java.math.BigDecimal;
import java.util.List;

public record SplitOverviewDto(
        BigDecimal owedToMeTotal,
        BigDecimal iOweTotal,
        BigDecimal netBalance,
        List<SplitResponse> items
) {
}
