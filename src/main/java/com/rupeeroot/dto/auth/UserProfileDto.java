package com.rupeeroot.dto.auth;

import java.math.BigDecimal;

public record UserProfileDto(
        Long id,
        String fullName,
        String email,
        BigDecimal monthlyAllowanceGoal
) {
}
