package net.dumbcode.projectnublar.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AmberSampleTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theYieldIsUniformUpToTheMaximum() {
        var random = RandomSource.create(0);
        var uniform = RandomSource.create(0);
        double total = 0;
        int rolls = 10_000;
        for (int i = 0; i < rolls; i++) {
            double fraction = AmberItem.rollYieldFraction(random, 80);
            assertTrue(fraction >= 0 && fraction <= 0.8);
            assertEquals(uniform.nextDouble() * 0.8, fraction, 1e-12);
            total += fraction;
        }
        double mean = total / rolls;
        assertTrue(mean > 0.38 && mean < 0.42);
    }

    @Test
    void aMaximumOfZeroGivesZero() {
        assertEquals(0.0, AmberItem.rollYieldFraction(RandomSource.create(0), 0), 0.0);
    }
}
