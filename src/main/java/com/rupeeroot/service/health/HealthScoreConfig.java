package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentType;

import java.math.BigDecimal;
import java.util.Map;

public final class HealthScoreConfig {

    private HealthScoreConfig() {
    }

    public static final int LOOKBACK_FULL_MONTHS = 3;
    public static final int MIN_FULL_MONTHS_REQUIRED = 1;
    public static final int MIN_ACTIVE_COMPONENTS = 2;

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    public static final BigDecimal HUNDRED = new BigDecimal("100.00");
    public static final BigDecimal TARGET_SAVINGS_RATE = new BigDecimal("0.20");
    public static final BigDecimal BUDGET_OVER_PENALTY_FACTOR = new BigDecimal("200");
    public static final BigDecimal TARGET_EMERGENCY_MONTHS = new BigDecimal("3");

    public static final int BAND_EXCELLENT_MIN = 80;
    public static final int BAND_GOOD_MIN = 60;
    public static final int BAND_FAIR_MIN = 40;

    public static final Map<ComponentType, BigDecimal> BASE_WEIGHTS = Map.of(
            ComponentType.SAVINGS_RATE, new BigDecimal("30"),
            ComponentType.BUDGET_ADHERENCE, new BigDecimal("25"),
            ComponentType.EMERGENCY_FUND, new BigDecimal("25"),
            ComponentType.DEBT_LOAD, new BigDecimal("20")
    );
}
