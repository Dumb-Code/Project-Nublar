package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import net.dumbcode.projectnublar.machine.rule.RunCost;
import org.junit.jupiter.api.Test;

/**
 * The power budget of the spec (feature-specs, F1.11 "Power numbers"): the draw table through the
 * F1.10 run-cost rule, the lab peaks and the starter park.
 */
class PowerBudgetTest {

    /** The base draw of each lab machine in the spec table, FE per tick. */
    private static final int BASE_DRAW = 20;

    /** The default run-cost factors of tiers 0 to 3 ({@code power.run_cost_factor}). */
    private static final double[] FACTORS = {1.0, 1.05, 1.10, 1.15};

    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_PER_MINUTE = 60 * TICKS_PER_SECOND;

    /** The spec's run times in minutes, base to tier 3. */
    private static final int[] PROCESSOR_MINUTES = {4, 3, 2, 1};

    private static final int[] SYNTHESIS_MINUTES = {10, 7, 4, 2};
    private static final int[] EGG_PRINTER_MINUTES = {10, 8, 6, 4};
    private static final int[] INCUBATOR_MINUTES = {30, 25, 20, 15};

    /** Sequencing: the Hard Drive's 10 s at base, the SSD's 5 s at tier 1. */
    private static final int[] SEQUENCING_SECONDS = {10, 5};

    @Test
    void theRunCostRuleGivesTheSpecTable() {
        assertTierDraws(PROCESSOR_MINUTES, TICKS_PER_MINUTE, 20, 28, 44, 92);
        assertTierDraws(SYNTHESIS_MINUTES, TICKS_PER_MINUTE, 20, 30, 55, 115);
        assertTierDraws(EGG_PRINTER_MINUTES, TICKS_PER_MINUTE, 20, 26, 37, 58);
        assertTierDraws(INCUBATOR_MINUTES, TICKS_PER_MINUTE, 20, 25, 33, 46);
        assertTierDraws(SEQUENCING_SECONDS, TICKS_PER_SECOND, 20, 42);
    }

    @Test
    void labPeaksAre80And169And311() {
        assertEquals(PowerBudget.LAB_PEAK_BASE_FE_PER_TICK, labPeak(0));
        assertEquals(80, PowerBudget.LAB_PEAK_BASE_FE_PER_TICK);
        assertEquals(PowerBudget.LAB_PEAK_TIER_2_FE_PER_TICK, labPeak(2));
        assertEquals(169, PowerBudget.LAB_PEAK_TIER_2_FE_PER_TICK);
        assertEquals(PowerBudget.LAB_PEAK_TIER_3_FE_PER_TICK, labPeak(3));
        assertEquals(311, PowerBudget.LAB_PEAK_TIER_3_FE_PER_TICK);
    }

    /** D506: the Sequencer draws the sum of its two jobs while both run. */
    @Test
    void aSequencerWithBothJobsDrawsTheSum() {
        int base =
                draw(SYNTHESIS_MINUTES, TICKS_PER_MINUTE, 0)
                        + draw(SEQUENCING_SECONDS, TICKS_PER_SECOND, 0);
        int top =
                draw(SYNTHESIS_MINUTES, TICKS_PER_MINUTE, 3)
                        + draw(SEQUENCING_SECONDS, TICKS_PER_SECOND, 1);

        assertEquals(PowerBudget.SEQUENCER_BOTH_JOBS_BASE_FE_PER_TICK, base);
        assertEquals(40, base);
        assertEquals(PowerBudget.SEQUENCER_BOTH_JOBS_TOP_FE_PER_TICK, top);
        assertEquals(157, top);
    }

    @Test
    void starterParkLeaves20SpareAndNoneWithBothSequencerJobs() {
        int posts = PowerBudget.STARTER_PARK_POSTS * PowerBudget.POST_DRAW_FE_PER_TICK;
        int starterPark = PowerBudget.LAB_PEAK_BASE_FE_PER_TICK + posts;
        assertEquals(PowerBudget.STARTER_PARK_FE_PER_TICK, starterPark);
        assertEquals(180, starterPark);
        assertEquals(20, PowerBudget.BASIC_GENERATOR_FE_PER_TICK - starterPark);

        // The Sequencer's second job adds one more base draw.
        int bothSequencerJobs =
                starterPark
                        + PowerBudget.SEQUENCER_BOTH_JOBS_BASE_FE_PER_TICK
                        - draw(SYNTHESIS_MINUTES, TICKS_PER_MINUTE, 0);
        assertEquals(0, PowerBudget.BASIC_GENERATOR_FE_PER_TICK - bothSequencerJobs);

        int secondPaddock = starterPark + posts;
        assertEquals(PowerBudget.SECOND_PADDOCK_FE_PER_TICK, secondPaddock);
        assertEquals(280, secondPaddock);
    }

    @Test
    void theGeneratorBufferIsFiveSecondsOfFullOutput() {
        assertEquals(200, PowerBudget.BASIC_GENERATOR_FE_PER_TICK);
        assertEquals(20_000, PowerBudget.BASIC_GENERATOR_BUFFER_FE);
        assertEquals(
                5 * TICKS_PER_SECOND * PowerBudget.BASIC_GENERATOR_FE_PER_TICK,
                PowerBudget.BASIC_GENERATOR_BUFFER_FE);
    }

    /** The four machines at one tier: the Sequencer counts its synthesis job. */
    private static int labPeak(int tier) {
        return draw(PROCESSOR_MINUTES, TICKS_PER_MINUTE, tier)
                + draw(SYNTHESIS_MINUTES, TICKS_PER_MINUTE, tier)
                + draw(EGG_PRINTER_MINUTES, TICKS_PER_MINUTE, tier)
                + draw(INCUBATOR_MINUTES, TICKS_PER_MINUTE, tier);
    }

    private static int draw(int[] runTimes, int ticksPerUnit, int tier) {
        return RunCost.drawFePerTick(
                BASE_DRAW,
                runTimes[0] * ticksPerUnit,
                runTimes[tier] * ticksPerUnit,
                FACTORS[tier]);
    }

    private static void assertTierDraws(int[] runTimes, int ticksPerUnit, int... expected) {
        for (int tier = 0; tier < expected.length; tier++) {
            assertEquals(
                    expected[tier],
                    draw(runTimes, ticksPerUnit, tier),
                    "tier " + tier + " of run times " + Arrays.toString(runTimes));
        }
    }
}
