package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The distance to its goal at which a search ends. {@link StepRuleTest} has the rule on land. */
class FenceAwareNavigationTest {
    @Test
    void aGoalInSwimWaterAddsOneBlockToTheTolerance() {
        assertEquals(1, FenceAwareNavigation.swimReachRange(0, 1.0F));
        assertEquals(2, FenceAwareNavigation.swimReachRange(0, 2.0F));
        assertEquals(2, FenceAwareNavigation.swimReachRange(0, 3.0F));
        assertEquals(4, FenceAwareNavigation.swimReachRange(4, 3.0F));
    }

    /** Vanilla gives the range of a path back when it plans the path again. */
    @Test
    void theToleranceDoesNotGrowWithEachPlan() {
        int first = FenceAwareNavigation.swimReachRange(0, 1.56F);
        assertEquals(first, FenceAwareNavigation.swimReachRange(first, 1.56F));
    }
}
