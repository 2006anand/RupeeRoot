package com.rupeeroot.service.impl;

import com.rupeeroot.dto.goal.GoalProgressRequest;
import com.rupeeroot.dto.goal.GoalRequest;
import com.rupeeroot.dto.goal.GoalResponse;
import com.rupeeroot.entity.GoalStatus;
import com.rupeeroot.entity.GoalType;
import com.rupeeroot.entity.SavingsGoal;
import com.rupeeroot.entity.User;
import com.rupeeroot.exception.BadRequestException;
import com.rupeeroot.exception.DuplicateResourceException;
import com.rupeeroot.exception.ResourceNotFoundException;
import com.rupeeroot.repository.SavingsGoalRepository;
import com.rupeeroot.repository.UserRepository;
import com.rupeeroot.service.SavingsGoalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

@Service
public class SavingsGoalServiceImpl implements SavingsGoalService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final SavingsGoalRepository goalRepository;
    private final UserRepository userRepository;

    public SavingsGoalServiceImpl(SavingsGoalRepository goalRepository, UserRepository userRepository) {
        this.goalRepository = goalRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GoalResponse> list(Long userId) {
        return goalRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(SavingsGoalServiceImpl::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public GoalResponse create(Long userId, GoalRequest request) {
        GoalType type = request.goalType() != null ? request.goalType() : GoalType.OTHER;
        if (type == GoalType.EMERGENCY_FUND
                && goalRepository.existsByUserIdAndGoalType(userId, GoalType.EMERGENCY_FUND)) {
            throw new DuplicateResourceException("You can only have one Emergency Fund goal");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        SavingsGoal goal = new SavingsGoal();
        goal.setUser(user);
        applyRequest(goal, request);
        return toResponse(goalRepository.save(goal));
    }

    @Override
    @Transactional
    public GoalResponse update(Long userId, Long id, GoalRequest request) {
        SavingsGoal goal = goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
        GoalType type = request.goalType() != null ? request.goalType() : GoalType.OTHER;
        if (type == GoalType.EMERGENCY_FUND
                && goalRepository.existsByUserIdAndGoalTypeAndIdNot(userId, GoalType.EMERGENCY_FUND, id)) {
            throw new DuplicateResourceException("You can only have one Emergency Fund goal");
        }
        applyRequest(goal, request);
        return toResponse(goalRepository.save(goal));
    }

    @Override
    @Transactional
    public GoalResponse updateProgress(Long userId, Long id, GoalProgressRequest request) {
        SavingsGoal goal = goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));

        String mode = request.mode().trim().toUpperCase(Locale.ROOT);
        BigDecimal nextAmount = switch (mode) {
            case "ADD" -> goal.getCurrentAmount().add(request.amount());
            case "SET" -> request.amount();
            default -> throw new BadRequestException("Invalid progress mode: use ADD or SET");
        };

        goal.setCurrentAmount(nextAmount);
        if (nextAmount.compareTo(goal.getTargetAmount()) >= 0) {
            goal.setStatus(GoalStatus.COMPLETED);
        } else if (goal.getStatus() == GoalStatus.COMPLETED) {
            goal.setStatus(GoalStatus.ACTIVE);
        }

        return toResponse(goalRepository.save(goal));
    }

    @Override
    @Transactional
    public void delete(Long userId, Long id) {
        SavingsGoal goal = goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
        goalRepository.delete(goal);
    }

    private static void applyRequest(SavingsGoal goal, GoalRequest req) {
        goal.setName(req.name().trim());
        goal.setTargetAmount(req.targetAmount());
        BigDecimal current = req.currentAmount() != null ? req.currentAmount() : BigDecimal.ZERO;
        goal.setCurrentAmount(current);
        goal.setTargetDate(req.targetDate());
        goal.setGoalType(req.goalType() != null ? req.goalType() : GoalType.OTHER);
        GoalStatus requestedStatus = req.status() != null ? req.status() : GoalStatus.ACTIVE;
        if (current.compareTo(req.targetAmount()) >= 0) {
            goal.setStatus(GoalStatus.COMPLETED);
        } else {
            goal.setStatus(requestedStatus);
        }
    }

    private static GoalResponse toResponse(SavingsGoal g) {
        BigDecimal progress = g.getTargetAmount().compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : g.getCurrentAmount().multiply(HUNDRED).divide(g.getTargetAmount(), 2, RoundingMode.HALF_UP);
        return new GoalResponse(
                g.getId(),
                g.getName(),
                g.getTargetAmount(),
                g.getCurrentAmount(),
                g.getTargetDate(),
                g.getStatus(),
                g.getGoalType(),
                progress
        );
    }
}
