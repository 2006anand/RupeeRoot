package com.rupeeroot.service;

import com.rupeeroot.dto.goal.GoalProgressRequest;
import com.rupeeroot.dto.goal.GoalRequest;
import com.rupeeroot.dto.goal.GoalResponse;

import java.util.List;

public interface SavingsGoalService {
    List<GoalResponse> list(Long userId);
    GoalResponse create(Long userId, GoalRequest request);
    GoalResponse update(Long userId, Long id, GoalRequest request);
    GoalResponse updateProgress(Long userId, Long id, GoalProgressRequest request);
    void delete(Long userId, Long id);
}
