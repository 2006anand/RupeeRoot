package com.rupeeroot.controller;

import com.rupeeroot.dto.goal.GoalProgressRequest;
import com.rupeeroot.dto.goal.GoalRequest;
import com.rupeeroot.dto.goal.GoalResponse;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.SavingsGoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class SavingsGoalController {

    private final SavingsGoalService goalService;

    public SavingsGoalController(SavingsGoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public ResponseEntity<List<GoalResponse>> list(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(goalService.list(user.getUserId()));
    }

    @PostMapping
    public ResponseEntity<GoalResponse> create(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody GoalRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(goalService.create(user.getUserId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<GoalResponse> update(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody GoalRequest request
    ) {
        return ResponseEntity.ok(goalService.update(user.getUserId(), id, request));
    }

    @PatchMapping("/{id}/progress")
    public ResponseEntity<GoalResponse> updateProgress(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody GoalProgressRequest request
    ) {
        return ResponseEntity.ok(goalService.updateProgress(user.getUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id
    ) {
        goalService.delete(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
