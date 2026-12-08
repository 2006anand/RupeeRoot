package com.rupeeroot.repository;

import com.rupeeroot.entity.GoalType;
import com.rupeeroot.entity.SavingsGoal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {
    List<SavingsGoal> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<SavingsGoal> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndGoalType(Long userId, GoalType goalType);
    boolean existsByUserIdAndGoalTypeAndIdNot(Long userId, GoalType goalType, Long id);
    Optional<SavingsGoal> findFirstByUserIdAndGoalTypeOrderByCreatedAtDesc(Long userId, GoalType goalType);
}
