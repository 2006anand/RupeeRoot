package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
public class HealthScoreCalculator {

    private final Map<ComponentType, ComponentScorer> scorersByType;

    public HealthScoreCalculator(List<ComponentScorer> scorers) {
        Map<ComponentType, ComponentScorer> map = new EnumMap<>(ComponentType.class);
        for (ComponentScorer s : scorers) {
            map.put(s.type(), s);
        }
        this.scorersByType = Collections.unmodifiableMap(map);
    }

    public HealthScoreResponse calculateBase(HealthInputs inputs) {
        List<ComponentScoreDto> rawComponents = new ArrayList<>();
        for (ComponentType type : ComponentType.values()) {
            ComponentScorer scorer = scorersByType.get(type);
            if (scorer != null) {
                rawComponents.add(scorer.score(inputs));
            }
        }

        List<String> warnings = new ArrayList<>();
        if (inputs.fullMonthsCount() < HealthScoreConfig.MIN_FULL_MONTHS_REQUIRED) {
            warnings.add("At least 1 full calendar month of transactions is required to calculate your Financial Health Score.");
            return new HealthScoreResponse(null, null, rawComponents, List.of(), warnings);
        }

        if (inputs.fullMonthsCount() < HealthScoreConfig.LOOKBACK_FULL_MONTHS) {
            warnings.add("Based on " + inputs.fullMonthsCount() + " full month(s) of transaction history (target lookback: 3 months).");
        }

        List<ComponentScoreDto> activeComponents = rawComponents.stream()
                .filter(c -> c.status() == ComponentStatus.OK)
                .toList();

        if (activeComponents.size() < HealthScoreConfig.MIN_ACTIVE_COMPONENTS) {
            warnings.add("At least 2 scored categories with data are needed to calculate your Financial Health Score.");
            return new HealthScoreResponse(null, null, rawComponents, List.of(), warnings);
        }

        BigDecimal totalActiveBaseWeight = activeComponents.stream()
                .map(c -> HealthScoreConfig.BASE_WEIGHTS.get(c.type()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean hasExcluded = rawComponents.size() > activeComponents.size();
        List<ComponentScoreDto> rescaledComponents = rescaleWeights(rawComponents, totalActiveBaseWeight);

        if (hasExcluded) {
            List<String> excludedNames = rawComponents.stream()
                    .filter(c -> c.status() == ComponentStatus.NO_DATA)
                    .map(c -> formatName(c.type()))
                    .toList();
            warnings.add("Excluded due to missing data: " + String.join(", ", excludedNames)
                    + ". Remaining component weights were rescaled to 100%.");
        }

        BigDecimal weightedNumerator = BigDecimal.ZERO;
        for (ComponentScoreDto c : activeComponents) {
            BigDecimal baseW = HealthScoreConfig.BASE_WEIGHTS.get(c.type());
            weightedNumerator = weightedNumerator.add(c.score().multiply(baseW));
        }

        int finalScore = weightedNumerator
                .divide(totalActiveBaseWeight, 0, RoundingMode.HALF_UP)
                .intValue();
        finalScore = Math.max(0, Math.min(100, finalScore));

        return new HealthScoreResponse(finalScore, resolveBand(finalScore), rescaledComponents, List.of(), warnings);
    }

    private static List<ComponentScoreDto> rescaleWeights(List<ComponentScoreDto> raw, BigDecimal totalActiveBaseWeight) {
        List<Integer> activeIndices = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i).status() == ComponentStatus.OK) {
                activeIndices.add(i);
            }
        }

        List<ComponentScoreDto> out = new ArrayList<>(raw.size());
        BigDecimal runningSum = BigDecimal.ZERO;
        int lastActiveIdx = activeIndices.isEmpty() ? -1 : activeIndices.get(activeIndices.size() - 1);

        for (int i = 0; i < raw.size(); i++) {
            ComponentScoreDto c = raw.get(i);
            if (c.status() == ComponentStatus.NO_DATA) {
                out.add(new ComponentScoreDto(c.type(), null, HealthScoreConfig.ZERO, ComponentStatus.NO_DATA, c.detail()));
                continue;
            }
            BigDecimal weight;
            if (i == lastActiveIdx) {
                weight = HealthScoreConfig.HUNDRED.subtract(runningSum).setScale(2, RoundingMode.HALF_UP);
            } else {
                BigDecimal baseW = HealthScoreConfig.BASE_WEIGHTS.get(c.type());
                weight = baseW.multiply(HealthScoreConfig.HUNDRED)
                        .divide(totalActiveBaseWeight, 2, RoundingMode.HALF_UP);
                runningSum = runningSum.add(weight);
            }
            out.add(new ComponentScoreDto(c.type(), c.score(), weight, ComponentStatus.OK, c.detail()));
        }
        return out;
    }

    private static HealthBand resolveBand(int score) {
        if (score >= HealthScoreConfig.BAND_EXCELLENT_MIN) {
            return HealthBand.EXCELLENT;
        }
        if (score >= HealthScoreConfig.BAND_GOOD_MIN) {
            return HealthBand.GOOD;
        }
        if (score >= HealthScoreConfig.BAND_FAIR_MIN) {
            return HealthBand.FAIR;
        }
        return HealthBand.NEEDS_ATTENTION;
    }

    private static String formatName(ComponentType type) {
        return switch (type) {
            case SAVINGS_RATE -> "Savings Rate";
            case BUDGET_ADHERENCE -> "Budget Adherence";
            case EMERGENCY_FUND -> "Emergency Fund";
            case DEBT_LOAD -> "Debt Load";
        };
    }
}
