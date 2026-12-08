package com.rupeeroot;

import com.rupeeroot.dto.health.*;
import com.rupeeroot.service.health.*;
import com.rupeeroot.service.impl.HealthScoreServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HealthScoreUnitTest {

    private final SavingsRateScorer savingsScorer = new SavingsRateScorer();
    private final BudgetAdherenceScorer budgetScorer = new BudgetAdherenceScorer();
    private final EmergencyFundScorer efScorer = new EmergencyFundScorer();
    private final DebtLoadScorer debtScorer = new DebtLoadScorer();

    private final HealthScoreCalculator calculator = new HealthScoreCalculator(
            List.of(savingsScorer, budgetScorer, efScorer, debtScorer)
    );

    private final HealthScoreServiceImpl service = new HealthScoreServiceImpl(
            null,
            calculator,
            List.of(
                    new SavingsRateTipRule(calculator),
                    new BudgetAdherenceTipRule(calculator),
                    new EmergencyFundTipRule(calculator),
                    new DebtLoadTipRule(calculator)
            )
    );

    @Test
    void savingsRateExactBoundaries() {
        HealthInputs rate14 = new HealthInputs(3, new BigDecimal("10000"), new BigDecimal("8600"), List.of(), false, BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(0, new BigDecimal("70.00").compareTo(savingsScorer.score(rate14).score()));

        HealthInputs rate25 = new HealthInputs(3, new BigDecimal("10000"), new BigDecimal("7500"), List.of(), false, BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(0, new BigDecimal("100.00").compareTo(savingsScorer.score(rate25).score()));

        HealthInputs negative = new HealthInputs(3, new BigDecimal("10000"), new BigDecimal("12000"), List.of(), false, BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(0, new BigDecimal("0.00").compareTo(savingsScorer.score(negative).score()));
    }

    @Test
    void budgetEmergencyAndDebtExactValues() {
        HealthInputs inputs = new HealthInputs(
                3,
                new BigDecimal("20000"),
                new BigDecimal("16000"),
                List.of(new HealthInputs.BudgetUtilization("Food", new BigDecimal("4000"), new BigDecimal("6000"))), // util 1.5 -> 0
                true,
                new BigDecimal("24000"), // 1.5 months of 16000 -> 50
                new BigDecimal("10000") // half of 20000 -> 50
        );

        assertEquals(0, new BigDecimal("0.00").compareTo(budgetScorer.score(inputs).score()));
        assertEquals(0, new BigDecimal("50.00").compareTo(efScorer.score(inputs).score()));
        assertEquals(0, new BigDecimal("50.00").compareTo(debtScorer.score(inputs).score()));

        HealthInputs noGoal = new HealthInputs(3, new BigDecimal("20000"), new BigDecimal("16000"), List.of(), false, BigDecimal.ZERO, BigDecimal.ZERO);
        ComponentScoreDto efNoGoal = efScorer.score(noGoal);
        assertEquals(ComponentStatus.OK, efNoGoal.status());
        assertEquals(0, BigDecimal.ZERO.compareTo(efNoGoal.score()));
    }

    @Test
    void weightRescalingWhenNoBudgetsAndGuards() {
        HealthInputs noBudgets = new HealthInputs(
                3,
                new BigDecimal("20000"),
                new BigDecimal("16000"), // 20% -> 100
                List.of(), // NO_DATA
                true,
                new BigDecimal("24000"), // 1.5m -> 50
                new BigDecimal("10000")  // 0.5 -> 50
        );

        HealthScoreResponse res = service.evaluate(noBudgets);
        assertNotNull(res.score());
        BigDecimal weightSum = res.components().stream()
                .map(ComponentScoreDto::weight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, new BigDecimal("100.00").compareTo(weightSum));

        ComponentScoreDto budgetComp = res.components().stream()
                .filter(c -> c.type() == ComponentType.BUDGET_ADHERENCE)
                .findFirst().orElseThrow();
        assertEquals(ComponentStatus.NO_DATA, budgetComp.status());
        assertTrue(res.warnings().stream().anyMatch(w -> w.contains("rescaled")));
    }

    @Test
    void lessThanOneMonthAndFewerThanTwoComponentsReturnNullScore() {
        HealthInputs empty = new HealthInputs(0, BigDecimal.ZERO, BigDecimal.ZERO, List.of(), false, BigDecimal.ZERO, BigDecimal.ZERO);
        HealthScoreResponse rEmpty = service.evaluate(empty);
        assertNull(rEmpty.score());
        assertFalse(rEmpty.warnings().isEmpty());

        HealthInputs oneCompOnly = new HealthInputs(2, BigDecimal.ZERO, BigDecimal.ZERO, List.of(), false, BigDecimal.ZERO, BigDecimal.ZERO);
        HealthScoreResponse rOne = service.evaluate(oneCompOnly);
        assertNull(rOne.score());
        assertTrue(rOne.warnings().stream().anyMatch(w -> w.contains("At least 2")));
    }

    @Test
    void zeroIncomeAndZeroExpenseGuardsDoNotThrow() {
        HealthInputs zeroAll = new HealthInputs(1, BigDecimal.ZERO, BigDecimal.ZERO,
                List.of(new HealthInputs.BudgetUtilization("Food", BigDecimal.ZERO, new BigDecimal("100"))),
                true, new BigDecimal("5000"), new BigDecimal("1000"));
        assertDoesNotThrow(() -> service.evaluate(zeroAll));
    }

    @Test
    void tipsOrderedByPointsGainConsistentAndAbove90KeepItUp() {
        HealthInputs improvable = new HealthInputs(
                3,
                new BigDecimal("20000"),
                new BigDecimal("18000"), // 10% savings rate -> 50
                List.of(new HealthInputs.BudgetUtilization("Food", new BigDecimal("4000"), new BigDecimal("5200"))), // util 1.3 -> 40
                true,
                new BigDecimal("18000"), // 1 month -> 33.33
                new BigDecimal("6000")   // 0.30 -> 70
        );

        HealthScoreResponse res = service.evaluate(improvable);
        assertNotNull(res.score());
        assertTrue(res.score() < 90);
        assertFalse(res.tips().isEmpty());
        assertTrue(res.tips().size() <= 3);

        for (int i = 0; i < res.tips().size(); i++) {
            TipDto tip = res.tips().get(i);
            assertTrue(tip.pointsGain() >= 1);
            assertFalse(tip.message().contains("!"));
            assertFalse(tip.message().toLowerCase().contains("please"));
            if (i > 0) {
                assertTrue(res.tips().get(i - 1).pointsGain() >= tip.pointsGain());
            }
        }

        // Verify savings rate tip gain matches actual re-run
        TipDto savingsTip = res.tips().stream()
                .filter(t -> t.component() == ComponentType.SAVINGS_RATE)
                .findFirst().orElse(null);
        if (savingsTip != null) {
            int rescored = calculator.calculateBase(improvable.withAvgMonthlyExpense(new BigDecimal("16000"))).score();
            assertEquals(rescored - res.score(), savingsTip.pointsGain());
        }

        HealthInputs excellent = new HealthInputs(
                3,
                new BigDecimal("30000"),
                new BigDecimal("20000"), // 33.3% -> 100
                List.of(new HealthInputs.BudgetUtilization("Food", new BigDecimal("5000"), new BigDecimal("4000"))), // 100
                true,
                new BigDecimal("70000"), // 3.5m -> 100
                BigDecimal.ZERO          // 100
        );
        HealthScoreResponse rExc = service.evaluate(excellent);
        assertEquals(100, rExc.score());
        assertEquals(HealthBand.EXCELLENT, rExc.band());
        assertEquals(1, rExc.tips().size());
        assertFalse(rExc.tips().get(0).message().contains("!"));
    }
}
