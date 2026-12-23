package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.junit.jupiter.api.Test;

/** The run, the places on the bed, the gauge, the screen state and the fault of the Incubator. */
class IncubatorRulesTest {
    private static final float NEST_TOLERANCE = 0.001F;
    private static final IncubatorFacts EMPTY = new IncubatorFacts(0, 0, 0, false, 0, 0);
    private static final IncubatorFacts PLANTS_ONLY = new IncubatorFacts(0, 0, 0, false, 100, 5);
    private static final IncubatorFacts RUNNING = new IncubatorFacts(2, 1, 0, true, 100, 0);
    private static final IncubatorFacts NO_PLANTS = new IncubatorFacts(1, 0, 0, false, 0, 0);
    private static final IncubatorFacts DEAD_EGG = new IncubatorFacts(0, 1, 1, false, 100, 0);
    private static final IncubatorFacts READY_EGG = new IncubatorFacts(0, 1, 0, false, 100, 0);

    @Test
    void theUsablePartOfThePaneMapsOntoTheWholeTrayUnderTheGlass() {
        assertEquals(7.5F, IncubatorRules.nestX(8), NEST_TOLERANCE);
        assertEquals(8.5F, IncubatorRules.nestZ(30), NEST_TOLERANCE);
        assertEquals(24.5F, IncubatorRules.nestX(149), NEST_TOLERANCE);
        assertEquals(-8.5F, IncubatorRules.nestZ(90), NEST_TOLERANCE);
        assertEquals(15.94F, IncubatorRules.nestX(78), NEST_TOLERANCE);
        assertEquals(0, IncubatorRules.nestZ(60), NEST_TOLERANCE);
    }

    @Test
    void aPlaceUnderAControlOrOutsideThePaneIsRefused() {
        assertTrue(IncubatorRules.inPane(8, 30));
        assertTrue(IncubatorRules.inPane(149, 90));
        assertFalse(IncubatorRules.inPane(7, 60));
        assertFalse(IncubatorRules.inPane(150, 60));
        assertFalse(IncubatorRules.inPane(78, 29));
        assertFalse(IncubatorRules.inPane(78, 91));
    }

    /** The places are the ones of the approved screen, from the frame's top left. */
    @Test
    void noMarkerOfAUsablePlaceMeetsTheSlotsTheBarOrTheChip() {
        int[][] controls = {
            {15, 18, 145, 11}, // the chip at its widest
            {7, 110, 16, 16}, // the plant matter slot
            {28, 111, 63, 14}, // the number and the bar under it
            {128, 109, 16, 16}, // the bulb slot
            {148, 109, 16, 16} // the container slot
        };
        for (int px = 0; px <= 158; px++) {
            for (int py = 0; py <= 115; py++) {
                if (!IncubatorRules.inPane(px, py)) {
                    continue;
                }
                int left = 9 + px - 8;
                int top = 9 + py - 8;
                String place = px + ", " + py;
                assertTrue(left >= 9 && left + 16 <= 9 + 158, place);
                assertTrue(top >= 9 && top + 16 <= 9 + 115, place);
                for (int[] control : controls) {
                    boolean meets =
                            left < control[0] + control[2]
                                    && left + 16 > control[0]
                                    && top < control[1] + control[3]
                                    && top + 16 > control[1];
                    assertFalse(meets, place);
                }
            }
        }
    }

    @Test
    void thePaneAndTheNestMapBackAndForth() {
        for (int px = 8; px <= 149; px++) {
            assertEquals(px, IncubatorRules.paneX(IncubatorRules.nestX(px)));
        }
        for (int py = 30; py <= 90; py++) {
            assertEquals(py, IncubatorRules.paneY(IncubatorRules.nestZ(py)));
        }
    }

    @Test
    void theGaugeTakesWhatFits() {
        assertEquals(64, IncubatorRules.intake(64, 0, 100));
        assertEquals(40, IncubatorRules.intake(64, 60, 100));
        assertEquals(0, IncubatorRules.intake(64, 100, 100));
        assertEquals(0, IncubatorRules.intake(64, 170, 150));
        assertEquals(3, IncubatorRules.intake(3, 60, 100));
    }

    @Test
    void theRunTimesAre36000And30000And24000And18000Ticks() {
        assertEquals(36_000, IncubatorRules.runTicks(30, 1));
        assertEquals(30_000, IncubatorRules.runTicks(30, 25.0 / 30.0));
        assertEquals(24_000, IncubatorRules.runTicks(30, 20.0 / 30.0));
        assertEquals(18_000, IncubatorRules.runTicks(30, 15.0 / 30.0));
        assertEquals(1, IncubatorRules.runTicks(1, 0));
    }

    @Test
    void anEggAtFortyPercentStartsAtFortyPercentOfTheRun() {
        assertEquals(14_400, IncubatorRules.startTicks(0.4, 36_000));
        assertEquals(0, IncubatorRules.startTicks(-1, 36_000));
        assertEquals(35_999, IncubatorRules.startTicks(1.0, 36_000));
    }

    @Test
    void aChangedRunTimeKeepsTheShare() {
        assertEquals(4500, IncubatorRules.rescaled(9000, 36_000, 18_000));
        int ticks = 9000;
        for (int swap = 0; swap < 10; swap++) {
            ticks = IncubatorRules.rescaled(ticks, 36_000, 18_000);
            assertEquals(4500, ticks);
            ticks = IncubatorRules.rescaled(ticks, 18_000, 36_000);
            assertEquals(9000, ticks);
        }
        assertEquals(199, IncubatorRules.rescaled(35_999, 36_000, 200));
    }

    @Test
    void halfATickOfAChangedRunTimeRoundsUp() {
        assertEquals(45, IncubatorRules.rescaled(89, 36_000, 18_000));
        assertEquals(44, IncubatorRules.rescaled(88, 36_000, 18_000));
    }

    @Test
    void theEggCarriesWholePercent() {
        assertEquals(0, IncubatorRules.percent(0, 36_000));
        assertEquals(39, IncubatorRules.percent(14_399, 36_000));
        assertEquals(40, IncubatorRules.percent(14_400, 36_000));
        assertEquals(99, IncubatorRules.percent(35_999, 36_000));
        assertEquals(99, IncubatorRules.percent(36_000, 36_000));
    }

    @Test
    void anEggStalledFor5999TicksLivesAndFor6000Dies() {
        assertFalse(IncubatorRules.dies(5999, 5));
        assertTrue(IncubatorRules.dies(6000, 5));
        assertTrue(IncubatorRules.dies(6001, 5));
    }

    @Test
    void theStallTimeFollowsTheConfiguredMinutes() {
        assertFalse(IncubatorRules.dies(2399, 2));
        assertTrue(IncubatorRules.dies(2400, 2));
        assertFalse(IncubatorRules.dies(6001, 10));
    }

    @Test
    void aRollUnderTheChanceFails() {
        assertTrue(IncubatorRules.fails(0.26F, 0.27));
        assertFalse(IncubatorRules.fails(0.27F, 0.27));
        assertFalse(IncubatorRules.fails(0.0F, 0));
    }

    @Test
    void noPowerComesBeforeEveryOtherState() {
        IncubatorFacts[] cases = {EMPTY, PLANTS_ONLY, RUNNING, NO_PLANTS, DEAD_EGG, READY_EGG};
        for (IncubatorFacts facts : cases) {
            assertEquals(IncubatorState.NO_POWER, IncubatorRules.state(true, facts));
        }
    }

    @Test
    void anEggWithNoPlantMatterShowsNoPlantMatter() {
        assertEquals(IncubatorState.NO_PLANT_MATTER, IncubatorRules.state(false, NO_PLANTS));
        IncubatorFacts besideADeadEgg = new IncubatorFacts(1, 1, 1, false, 0, 0);
        assertEquals(IncubatorState.NO_PLANT_MATTER, IncubatorRules.state(false, besideADeadEgg));
    }

    @Test
    void aDeadEggShowsEggDied() {
        assertEquals(IncubatorState.EGG_DIED, IncubatorRules.state(false, DEAD_EGG));
        IncubatorFacts noPlants = new IncubatorFacts(0, 0, 1, false, 0, 0);
        assertEquals(IncubatorState.EGG_DIED, IncubatorRules.state(false, noPlants));
    }

    @Test
    void aDeadEggShowsBeforeIncubating() {
        IncubatorFacts running = new IncubatorFacts(2, 0, 1, true, 100, 0);
        assertEquals(IncubatorState.EGG_DIED, IncubatorRules.state(false, running));
    }

    @Test
    void aRunningTaskShowsIncubatingAlsoBesideAReadyEgg() {
        assertEquals(IncubatorState.INCUBATING, IncubatorRules.state(false, RUNNING));
    }

    @Test
    void anIncubatedEggShowsDone() {
        assertEquals(IncubatorState.DONE, IncubatorRules.state(false, READY_EGG));
    }

    @Test
    void plantMatterInTheGaugeOrTheSlotWithNoEggAsksForAnEgg() {
        IncubatorFacts gauge = new IncubatorFacts(0, 0, 0, false, 1, 0);
        IncubatorFacts slot = new IncubatorFacts(0, 0, 0, false, 0, 1);
        assertEquals(IncubatorState.ADD_EGG, IncubatorRules.state(false, gauge));
        assertEquals(IncubatorState.ADD_EGG, IncubatorRules.state(false, slot));
    }

    @Test
    void anIncubatorWithNothingInItIsEmpty() {
        assertEquals(IncubatorState.EMPTY, IncubatorRules.state(false, EMPTY));
    }

    @Test
    void aBedWithPlantMatterAndNoEggRaisesNoFault() {
        assertEquals(0, IncubatorRules.issueBits(PLANTS_ONLY));
        assertEquals(0, IncubatorRules.issueBits(EMPTY));
        assertEquals(0, IncubatorRules.issueBits(new IncubatorFacts(0, 1, 1, false, 0, 0)));
    }

    @Test
    void anEggThatWaitsForPlantMatterRaisesNoPlantMatter() {
        int noPlantMatter = MachineIssue.maskOf(MachineIssue.NO_PLANT_MATTER);
        assertEquals(noPlantMatter, IncubatorRules.issueBits(NO_PLANTS));
        assertEquals(0, IncubatorRules.issueBits(RUNNING));
    }

    @Test
    void theScreenShowsOneRowPerSixthOfTheProgress() {
        assertEquals(0, IncubatorRules.screenRows(0));
        assertEquals(1, IncubatorRules.screenRows(0.01F));
        assertEquals(2, IncubatorRules.screenRows(0.17F));
        assertEquals(3, IncubatorRules.screenRows(0.5F));
        assertEquals(6, IncubatorRules.screenRows(1));
    }

    @Test
    void theScreenStatesKeepTheirWireIds() {
        IncubatorState[] states = {
            IncubatorState.EMPTY,
            IncubatorState.ADD_EGG,
            IncubatorState.INCUBATING,
            IncubatorState.NO_PLANT_MATTER,
            IncubatorState.NO_POWER,
            IncubatorState.EGG_DIED,
            IncubatorState.DONE
        };
        for (int id = 0; id < states.length; id++) {
            assertEquals(id, states[id].id());
            assertEquals(states[id], IncubatorState.byId(id));
        }
    }

    @Test
    void anUnknownStateIdIsEmpty() {
        assertEquals(IncubatorState.EMPTY, IncubatorState.byId(-1));
        assertEquals(IncubatorState.EMPTY, IncubatorState.byId(7));
    }

    @Test
    void theEggKindsKeepTheirWireIds() {
        EggKind[] kinds = {EggKind.NONE, EggKind.INCUBATING, EggKind.READY, EggKind.DEAD};
        for (int id = 0; id < kinds.length; id++) {
            assertEquals(id, kinds[id].id());
            assertEquals(kinds[id], EggKind.byId(id));
        }
    }

    @Test
    void anUnknownEggKindIsNone() {
        assertEquals(EggKind.NONE, EggKind.byId(-1));
        assertEquals(EggKind.NONE, EggKind.byId(4));
    }
}
