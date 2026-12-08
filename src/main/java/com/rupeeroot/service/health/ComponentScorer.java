package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentType;

public interface ComponentScorer {
    ComponentType type();
    ComponentScoreDto score(HealthInputs inputs);
}
