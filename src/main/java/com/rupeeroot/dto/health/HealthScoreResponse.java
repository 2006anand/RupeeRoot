package com.rupeeroot.dto.health;

import java.util.List;

public record HealthScoreResponse(
        Integer score,
        HealthBand band,
        List<ComponentScoreDto> components,
        List<TipDto> tips,
        List<String> warnings
) {
}
