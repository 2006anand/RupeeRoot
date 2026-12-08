package com.rupeeroot.service.impl;

import com.rupeeroot.dto.health.*;
import com.rupeeroot.service.HealthScoreService;
import com.rupeeroot.service.health.HealthInputs;
import com.rupeeroot.service.health.HealthInputsLoader;
import com.rupeeroot.service.health.HealthScoreCalculator;
import com.rupeeroot.service.health.TipRule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class HealthScoreServiceImpl implements HealthScoreService {

    private final HealthInputsLoader inputsLoader;
    private final HealthScoreCalculator calculator;
    private final Map<ComponentType, TipRule> tipRulesByType;

    public HealthScoreServiceImpl(
            HealthInputsLoader inputsLoader,
            HealthScoreCalculator calculator,
            List<TipRule> tipRules
    ) {
        this.inputsLoader = inputsLoader;
        this.calculator = calculator;
        Map<ComponentType, TipRule> map = new EnumMap<>(ComponentType.class);
        for (TipRule r : tipRules) {
            map.put(r.component(), r);
        }
        this.tipRulesByType = Collections.unmodifiableMap(map);
    }

    @Override
    @Transactional(readOnly = true)
    public HealthScoreResponse calculate(Long userId) {
        return evaluate(inputsLoader.load(userId));
    }

    public HealthScoreResponse evaluate(HealthInputs inputs) {
        HealthScoreResponse base = calculator.calculateBase(inputs);
        if (base.score() == null) {
            return base;
        }

        List<TipDto> tips;
        if (base.score() >= 90) {
            tips = List.of(new TipDto(
                    ComponentType.SAVINGS_RATE,
                    "Keep up your current savings, budget adherence, and emergency buffer habits to stay above 90",
                    0
            ));
        } else {
            tips = base.components().stream()
                    .map(comp -> {
                        TipRule rule = tipRulesByType.get(comp.type());
                        return rule == null
                                ? Optional.<TipDto>empty()
                                : rule.evaluate(inputs, comp, base.score());
                    })
                    .flatMap(Optional::stream)
                    .filter(t -> t.pointsGain() >= 1)
                    .sorted(Comparator.comparingInt(TipDto::pointsGain).reversed()
                            .thenComparing(TipDto::component))
                    .limit(3)
                    .toList();
        }

        return new HealthScoreResponse(
                base.score(),
                base.band(),
                base.components(),
                tips,
                base.warnings()
        );
    }
}
