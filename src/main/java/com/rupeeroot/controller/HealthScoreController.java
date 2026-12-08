package com.rupeeroot.controller;

import com.rupeeroot.dto.health.HealthScoreResponse;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.HealthScoreService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health-score")
public class HealthScoreController {

    private final HealthScoreService healthScoreService;

    public HealthScoreController(HealthScoreService healthScoreService) {
        this.healthScoreService = healthScoreService;
    }

    @GetMapping
    public ResponseEntity<HealthScoreResponse> getHealthScore(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(healthScoreService.calculate(user.getUserId()));
    }
}
