package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentType;
import com.rupeeroot.dto.health.TipDto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;

public interface TipRule {
    ComponentType component();
    Optional<TipDto> evaluate(HealthInputs inputs, ComponentScoreDto current, int baselineTotalScore);

    static String formatInrWhole(BigDecimal amount) {
        NumberFormat fmt = NumberFormat.getIntegerInstance(Locale.of("en", "IN"));
        BigDecimal rounded = amount.setScale(0, RoundingMode.CEILING);
        return "₹" + fmt.format(rounded);
    }
}
