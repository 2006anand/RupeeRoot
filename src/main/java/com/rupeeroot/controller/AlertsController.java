package com.rupeeroot.controller;

import com.rupeeroot.dto.analytics.AlertItemDto;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.AlertsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertsController {

    private final AlertsService alertsService;

    public AlertsController(AlertsService alertsService) {
        this.alertsService = alertsService;
    }

    @GetMapping
    public ResponseEntity<List<AlertItemDto>> list(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(alertsService.listAlerts(user.getUserId()));
    }
}
