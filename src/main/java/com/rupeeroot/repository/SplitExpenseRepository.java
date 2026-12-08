package com.rupeeroot.repository;

import com.rupeeroot.entity.SplitExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface SplitExpenseRepository extends JpaRepository<SplitExpense, Long> {
    List<SplitExpense> findAllByUserIdOrderBySettledAscExpenseDateDesc(Long userId);
    Optional<SplitExpense> findByIdAndUserId(Long id, Long userId);

    @Query("""
        SELECT COALESCE(SUM(s.amount), 0)
        FROM SplitExpense s
        WHERE s.user.id = :userId
          AND s.settled = false
          AND s.direction = com.rupeeroot.entity.SplitDirection.I_OWE
    """)
    BigDecimal sumOutstandingOwed(@Param("userId") Long userId);
}
