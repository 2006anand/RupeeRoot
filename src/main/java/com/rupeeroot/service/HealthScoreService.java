package com.rupeeroot.service;

import com.rupeeroot.dto.health.HealthScoreResponse;

public interface HealthScoreService {
    HealthScoreResponse calculate(Long userId);
}
