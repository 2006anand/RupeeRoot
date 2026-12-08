package com.rupeeroot.repository;

import com.rupeeroot.entity.RecurringTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurringTransactionRepository extends JpaRepository<RecurringTransaction, Long> {
    List<RecurringTransaction> findAllByUserIdOrderByNextDueDateAsc(Long userId);
    List<RecurringTransaction> findAllByUserIdAndActiveTrueAndNextDueDateLessThanEqualOrderByNextDueDateAsc(Long userId, LocalDate dueDate);
    Optional<RecurringTransaction> findByIdAndUserId(Long id, Long userId);
}
