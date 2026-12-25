package net.dumbcode.projectnublar.power.rule;

import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.bolt;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.chargedFlagShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.closePressed;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.closedFlagShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.drawerShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.fuelMeter;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.fuelNumber;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.fuelShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.fuelTimeText;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.harnessShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.lightsShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.openPressed;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.outputDigitsShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.outputMeter;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.outputNumber;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.outputShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.overloadMeterShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.phase;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.portLampsShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.powered;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.pumpDegrees;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.screenShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.shakeDegrees;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.smokeArgb;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.smokePuffsPerSecond;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.stateKey;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.storedMeter;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.storedNumber;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.storedShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.tailAndMarkerShown;
import static net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.tripSeconds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Bolt;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Phase;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Reading;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Vent;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import org.junit.jupiter.api.Test;

/** The rear door, chip and smoke use the same generator reading. Ages include partial ticks. */
class AdvancedGeneratorDisplayTest {
    private static final float EPSILON = 0.0001f;

    private static Reading running(float age, int load) {
        return new Reading()
                .set(
                        State.ON, true, false, true, false, 20_000, 80_000, load, 800, 2400, 3200,
                        age, 100);
    }

    private static Reading ride(float age) {
        return new Reading()
                .set(
                        State.ON, true, true, true, false, 20_000, 80_000, 1000, 800, 2400, 3200,
                        age, 100);
    }

    private static Reading stopped(State state, float age) {
        return new Reading()
                .set(
                        state, false, false, true, false, 20_000, 80_000, 400, 800, 2400, 3200, age,
                        100);
    }

    private static Reading dark(State state, float age, float sinceLit) {
        return new Reading()
                .set(state, false, false, false, false, 0, 80_000, 400, 800, 0, 0, age, sinceLit);
    }

    @Test
    void noDrawerAtIdleFourAtHalfLoadSevenAtFullLoad() {
        assertDrawers(running(200, 0), 0);
        assertDrawers(running(200, 1), 1);
        assertDrawers(running(200, 400), 4);
        assertDrawers(running(200, 800), 7);
        assertDrawers(stopped(State.STARTING, 60), 0);
        assertDrawers(running(93.9f, 800), 0);
        assertDrawers(running(94, 0), 1);
        assertDrawers(running(98.4f, 0), 2);
        assertDrawers(running(120.4f, 0), 7);
        assertFalse(drawerShown(running(132, 0), 1));
        assertTrue(drawerShown(running(132, 0), 2));
        assertFalse(drawerShown(running(134.2f, 0), 2));
        assertDrawers(running(145.5f, 800), 0);
        assertDrawers(running(146, 800), 7);
    }

    private static void assertDrawers(Reading reading, int last) {
        for (int drawer = 1; drawer <= 7; drawer++) {
            assertEquals(drawer <= last, drawerShown(reading, drawer), "Drawer " + drawer);
        }
    }

    @Test
    void theBoltIsGreenRunningGreyOffRedOnOverload() {
        assertEquals(Bolt.ON, bolt(running(200, 0)));
        assertEquals(Bolt.ON_PULSE, bolt(running(200, 1)));
        assertEquals(Bolt.ON, bolt(running(210, 1)));
        assertEquals(Bolt.NONE, bolt(running(85.9f, 0)));
        assertEquals(Bolt.ON, bolt(running(86, 0)));
        assertEquals(Bolt.OFF, bolt(stopped(State.ON, 146)));
        assertEquals(Bolt.ON, bolt(stopped(State.OFF, 13)));
        assertEquals(Bolt.OFF, bolt(stopped(State.OFF, 14)));
        assertEquals(Bolt.OFF, bolt(stopped(State.STARTING, 5)));
        assertEquals(Bolt.OVERLOAD, bolt(ride(200)));
        assertEquals("gui.projectnublar.generator.off", stateKey(State.OFF, false, true, 0));
        assertEquals(
                "gui.projectnublar.advanced_generator.starting",
                stateKey(State.STARTING, false, true, 0));
        assertEquals("gui.projectnublar.machine.idle", stateKey(State.ON, true, false, 0));
        assertEquals(
                "gui.projectnublar.advanced_generator.working", stateKey(State.ON, true, false, 1));
        assertEquals("gui.projectnublar.generator.overload", stateKey(State.ON, true, true, 1000));
    }

    @Test
    void theTripTimeRoundsUpUntilTheBreakerTrips() {
        long start = 3_000_000_000L;
        long trip = start + 396;
        assertEquals(20, tripSeconds(trip, start));
        assertEquals(20, tripSeconds(trip, start + 15));
        assertEquals(19, tripSeconds(trip, start + 16));
        assertEquals(10, tripSeconds(trip, start + 200));
        assertEquals(1, tripSeconds(trip, trip - 1));
        assertEquals(0, tripSeconds(trip, trip));
        assertEquals(0, tripSeconds(trip, trip + 21));
        assertEquals(500_000, tripSeconds(start + 10_000_000, start));
    }

    @Test
    void anOffClickKeepsTheGreenBoltOnlyWithBurnTimeLeft() {
        Reading reading = new Reading();
        reading.set(State.OFF, false, false, true, false, 800, 80_000, 400, 800, 1, 3200, 5, 100);
        assertEquals(Bolt.ON, bolt(reading));
        reading.set(State.OFF, false, false, true, false, 800, 80_000, 400, 800, 0, 0, 5, 100);
        assertEquals(Bolt.OFF, bolt(reading));
    }

    @Test
    void withNoPowerEverythingButTheBreakerPartsIsDark() {
        Reading reading = dark(State.ON, 200, 14);
        assertFalse(powered(reading));
        assertFalse(screenShown(reading));
        assertFalse(storedShown(reading));
        assertFalse(outputShown(reading));
        assertFalse(outputDigitsShown(reading));
        assertFalse(fuelShown(reading));
        assertEquals(0, outputMeter(reading), EPSILON);
        assertFalse(overloadMeterShown(reading));
        assertEquals(Bolt.NONE, bolt(reading));
        assertDrawers(reading, 0);
        assertFalse(portLampsShown(reading));
        assertFalse(lightsShown(reading));
        assertFalse(harnessShown(reading));
        assertFalse(tailAndMarkerShown(reading));
        assertTrue(chargedFlagShown(reading));
        assertTrue(closedFlagShown(reading));
        assertTrue(openPressed(dark(State.OFF, 12, 100)));
        assertEquals(58, pumpDegrees(dark(State.OFF, 7, 100)), EPSILON);
    }

    @Test
    void aTrippedGeneratorKeepsTheRedBolt() {
        Reading tripped = stopped(State.TRIPPED, 205);
        assertTrue(chargedFlagShown(tripped));
        assertTrue(closedFlagShown(stopped(State.TRIPPED, 1.9f)));
        assertFalse(closedFlagShown(stopped(State.TRIPPED, 2)));
        assertEquals(Bolt.OVERLOAD, bolt(tripped));
        assertDrawers(tripped, 0);
        assertEquals(
                "gui.projectnublar.advanced_generator.tripped",
                stateKey(State.TRIPPED, false, true, 1000));
        Reading cleared =
                new Reading()
                        .set(
                                State.OFF, false, false, true, true, 800, 80_000, 0, 0, 10, 20, 13,
                                100);
        assertEquals(Bolt.OVERLOAD, bolt(cleared));
        assertFalse(closedFlagShown(cleared));
        assertSame(
                cleared,
                cleared.set(
                        State.OFF, false, false, true, true, 800, 80_000, 0, 0, 10, 20, 14, 100));
        assertEquals(Bolt.OFF, bolt(cleared));
    }

    @Test
    void numbersRunFromZeroToNinetyNine() {
        Reading reading =
                new Reading().set(State.ON, true, false, true, false, 0, 0, 1, 0, 0, 0, 200, 100);
        assertEquals(0, storedNumber(reading));
        assertEquals(0, outputNumber(reading));
        assertEquals(0, fuelNumber(reading));
        reading.set(
                State.ON, true, false, true, false, 80_000, 80_000, 810, 800, 3200, 3200, 200, 100);
        assertEquals(99, storedNumber(reading));
        assertEquals(99, outputNumber(reading));
        assertEquals(99, fuelNumber(reading));
        reading.set(
                State.ON,
                true,
                false,
                true,
                false,
                1_000_000_000,
                2_000_000_000,
                29,
                100,
                2,
                3,
                200,
                100);
        assertEquals(50, storedNumber(reading));
        assertEquals(29, outputNumber(reading));
        assertEquals(66, fuelNumber(reading));
        Reading test = running(70, 400);
        assertEquals(88, storedNumber(test));
        assertEquals(88, outputNumber(test));
        assertEquals(88, fuelNumber(test));
        assertEquals(88, outputNumber(running(85.9f, 400)));
        assertEquals(50, outputNumber(running(86, 400)));
    }

    @Test
    void outputShowsDashesWhenOffStartingOrTripped() {
        for (State state : new State[] {State.OFF, State.STARTING, State.TRIPPED}) {
            Reading reading = stopped(state, 75);
            assertEquals(-1, outputNumber(reading));
            assertEquals(0, outputMeter(reading), EPSILON);
            assertEquals(25, storedNumber(reading));
            assertEquals(75, fuelNumber(reading));
            assertTrue(outputDigitsShown(reading));
        }
    }

    @Test
    void overloadShowsNinetyNineAndBlinks() {
        Reading on = ride(200);
        assertEquals(99, outputNumber(on));
        assertDrawers(on, 7);
        assertTrue(outputDigitsShown(ride(204.9f)));
        assertTrue(tailAndMarkerShown(on));
        Reading off = ride(205);
        assertEquals(Bolt.NONE, bolt(off));
        assertTrue(outputShown(off));
        assertFalse(outputDigitsShown(off));
        assertDrawers(off, 5);
        assertTrue(tailAndMarkerShown(off));
        assertTrue(outputDigitsShown(ride(210)));
        assertEquals(Bolt.OVERLOAD, bolt(ride(210)));
        assertFalse(tailAndMarkerShown(ride(210)));
        assertTrue(tailAndMarkerShown(ride(220)));
    }

    @Test
    void anOverloadInThePowerOnShowShowsTheOverloadAtOnce() {
        Reading on = ride(70);
        assertEquals(99, outputNumber(on));
        assertEquals(25, storedNumber(on));
        assertEquals(75, fuelNumber(on));
        assertEquals(0.25f, storedMeter(on), EPSILON);
        assertEquals(0, outputMeter(on), EPSILON);
        assertTrue(overloadMeterShown(on));
        assertEquals(Bolt.OVERLOAD, bolt(on));
        assertDrawers(on, 7);
        assertFalse(outputDigitsShown(ride(75)));
        assertDrawers(ride(100), 7);
        assertEquals(Phase.RIDE, phase(on));
    }

    @Test
    void aRideAtAge64ShowsTheDisplayParentTheRedBoltAndTheOutputDigits() {
        assertFalse(screenShown(running(63, 400)));
        assertFalse(screenShown(running(69.9f, 400)));
        assertTrue(screenShown(running(70, 400)));
        Reading on = ride(64);
        assertTrue(screenShown(on));
        assertTrue(outputShown(on));
        assertTrue(outputDigitsShown(on));
        assertEquals(99, outputNumber(on));
        assertEquals(Bolt.OVERLOAD, bolt(on));
        assertTrue(lightsShown(on));
        assertTrue(tailAndMarkerShown(on));
        assertTrue(portLampsShown(on));
    }

    @Test
    void aGeneratorWithNoFuelOnARidingNetworkShowsNoFuelAndNoSmoke() {
        Reading reading =
                new Reading()
                        .set(
                                State.ON, false, true, true, false, 10, 80_000, 900, 800, 0, 0, 205,
                                100);
        assertEquals(
                "gui.projectnublar.advanced_generator.no_fuel",
                stateKey(State.ON, false, true, 900));
        assertEquals(Phase.NONE, phase(reading));
        assertEquals(Bolt.OFF, bolt(reading));
        assertTrue(outputDigitsShown(reading));
        assertFalse(overloadMeterShown(reading));
        assertEquals(1, outputMeter(reading), EPSILON);
        assertEquals(0, shakeDegrees(reading), EPSILON);
    }

    @Test
    void theMetersAreTheThreeShares() {
        Reading reading = running(200, 267);
        assertEquals(0.25f, storedMeter(reading), EPSILON);
        assertEquals(0.33375f, outputMeter(reading), EPSILON);
        assertEquals(0.75f, fuelMeter(reading), EPSILON);
        assertFalse(overloadMeterShown(reading));
        Reading test = running(70, 400);
        assertEquals(1, storedMeter(test), EPSILON);
        assertEquals(1, outputMeter(test), EPSILON);
        assertEquals(1, fuelMeter(test), EPSILON);
        reading.set(State.ON, true, false, true, false, 0, 0, 1, 0, 0, 0, 200, 100);
        assertEquals(0, storedMeter(reading), EPSILON);
        assertEquals(0, outputMeter(reading), EPSILON);
        assertEquals(0, fuelMeter(reading), EPSILON);
    }

    @Test
    void thePortLampsNeedLoad() {
        assertFalse(portLampsShown(running(200, 0)));
        assertFalse(portLampsShown(running(145.9f, 1)));
        assertFalse(portLampsShown(stopped(State.OFF, 200)));
        assertTrue(portLampsShown(running(146, 1)));
        assertTrue(portLampsShown(ride(200)));
        assertFalse(lightsShown(running(66.9f, 1)));
        assertTrue(lightsShown(running(67, 1)));
        assertTrue(harnessShown(running(206.9f, 1)));
        assertFalse(harnessShown(running(207, 1)));
        assertTrue(harnessShown(running(207, 0)));
        assertTrue(harnessShown(running(210, 1)));
    }

    @Test
    void aNewGeneratorWithAnEmptyBufferShowsItsFlagsWhileItStarts() {
        Reading fresh = new Reading();
        assertFalse(powered(fresh));
        assertFalse(chargedFlagShown(fresh));
        assertFalse(closedFlagShown(fresh));
        assertFalse(chargedFlagShown(dark(State.STARTING, 45.9f, 100)));
        assertTrue(chargedFlagShown(dark(State.STARTING, 46, 100)));
        assertFalse(closedFlagShown(dark(State.STARTING, 59.9f, 100)));
        assertTrue(closedFlagShown(dark(State.STARTING, 60, 100)));
        assertTrue(chargedFlagShown(dark(State.OFF, 9, 100)));
        assertFalse(chargedFlagShown(dark(State.OFF, 10, 100)));
        assertTrue(closedFlagShown(dark(State.OFF, 13, 100)));
        assertFalse(closedFlagShown(dark(State.OFF, 14, 100)));
    }

    @Test
    void theCloseButtonIsPressedAtAges58To64AndNotAt65() {
        for (State state : new State[] {State.STARTING, State.ON}) {
            assertFalse(closePressed(dark(state, 57.9f, 100)));
            for (int age = 58; age <= 64; age++) {
                assertTrue(closePressed(dark(state, age, 100)));
            }
            assertFalse(closePressed(dark(state, 65, 100)));
        }
        assertFalse(closePressed(stopped(State.OFF, 60)));
        assertFalse(closePressed(stopped(State.TRIPPED, 60)));
    }

    @Test
    void theOpenButtonIsPressedAtAges12To18() {
        assertFalse(openPressed(stopped(State.OFF, 11.9f)));
        for (int age = 12; age <= 18; age++) {
            assertTrue(openPressed(stopped(State.OFF, age)));
        }
        assertFalse(openPressed(stopped(State.OFF, 19)));
        assertFalse(openPressed(stopped(State.STARTING, 12)));
    }

    @Test
    void anOffClickGivesOneStrokeAtOnce() {
        assertEquals(0, pumpDegrees(stopped(State.OFF, 0)), EPSILON);
        assertEquals(29, pumpDegrees(stopped(State.OFF, 3.4f)), EPSILON);
        assertEquals(58, pumpDegrees(stopped(State.OFF, 6.8f)), EPSILON);
        assertEquals(58, pumpDegrees(stopped(State.OFF, 8.4f)), EPSILON);
        assertEquals(29, pumpDegrees(stopped(State.OFF, 11.6f)), EPSILON);
        assertEquals(0, pumpDegrees(stopped(State.OFF, 14.8f)), EPSILON);
        assertEquals(0, pumpDegrees(stopped(State.OFF, 24)), EPSILON);
        assertEquals(0, pumpDegrees(stopped(State.TRIPPED, 7)), EPSILON);
        for (State state : new State[] {State.STARTING, State.ON}) {
            for (int start : new int[] {2, 19, 36}) {
                assertEquals(0, pumpDegrees(stopped(state, start)), EPSILON);
                assertEquals(58, pumpDegrees(stopped(state, start + 7)), EPSILON);
                assertEquals(0, pumpDegrees(stopped(state, start + 15)), EPSILON);
            }
        }
    }

    @Test
    void theDisplaysGoOutOneByOneUnderAShownParent() {
        Reading reading = dark(State.OFF, 100, 0);
        assertTrue(screenShown(reading));
        assertFalse(storedShown(reading));
        assertTrue(outputShown(dark(State.OFF, 106, 5.9f)));
        assertFalse(outputShown(dark(State.OFF, 106, 6)));
        assertTrue(fuelShown(dark(State.OFF, 112, 11.9f)));
        assertFalse(fuelShown(dark(State.OFF, 112, 12)));
        assertTrue(screenShown(dark(State.OFF, 113, 13.9f)));
        assertFalse(screenShown(dark(State.OFF, 114, 14)));
        assertTrue(storedShown(running(200, 0)));
    }

    @Test
    void theShakeGrowsWithTheLoad() {
        assertEquals(0.055f, shakeDegrees(running(200, 0)), EPSILON);
        assertEquals(0.1275f, shakeDegrees(running(200, 400)), EPSILON);
        assertEquals(0.20f, shakeDegrees(running(200, 800)), EPSILON);
        assertEquals(0.35f, shakeDegrees(ride(200)), EPSILON);
        assertEquals(0.39f, shakeDegrees(ride(63)), EPSILON);
        assertEquals(0.39f, shakeDegrees(running(82.9f, 0)), EPSILON);
        assertEquals(0.055f, shakeDegrees(running(83, 0)), EPSILON);
        assertEquals(0.315f, shakeDegrees(stopped(State.TRIPPED, 17.5f)), EPSILON);
        assertEquals(0, shakeDegrees(stopped(State.TRIPPED, 35)), EPSILON);
        Reading full = running(200, 800);
        assertEquals(0.20f, AdvancedGeneratorDisplay.shakeZDegrees(full, 0.25 / 9.1), EPSILON);
        assertEquals(0.12f, AdvancedGeneratorDisplay.shakeXDegrees(full, 0.25 / 7.3), EPSILON);
        assertEquals(0.30f, AdvancedGeneratorDisplay.doorLiftPixels(full, 0.25 / 9.1), EPSILON);
    }

    @Test
    void noSmokeWithoutFire() {
        for (State state : State.values()) {
            assertEquals(Phase.NONE, phase(stopped(state, 70)));
        }
        Reading reading = ride(70);
        for (State state : new State[] {State.OFF, State.STARTING, State.TRIPPED}) {
            // A stop wins even if the last burning and overload flags are still present.
            reading.set(state, true, true, true, false, 800, 80_000, 900, 800, 10, 20, 70, 100);
            assertEquals(Phase.NONE, phase(reading));
        }
        assertSmoke(Phase.NONE, 0, 0, 0);
    }

    @Test
    void theSidesSmokeOnlyWithLoad() {
        assertEquals(Phase.ENGINE_START, phase(running(63, 400)));
        assertEquals(Phase.ENGINE_START, phase(running(92.9f, 400)));
        assertEquals(Phase.IDLE, phase(running(93, 0)));
        assertEquals(Phase.WORKING, phase(running(93, 1)));
        assertEquals(Phase.RIDE, phase(ride(64)));
        assertSmoke(Phase.ENGINE_START, 14, 0, 0xCC808080);
        assertSmoke(Phase.IDLE, 2.2f, 0, 0x99B8B8B8);
        assertSmoke(Phase.WORKING, 5, 1, 0xCC808080);
        assertSmoke(Phase.RIDE, 13, 4.5f, 0xE62A2A2A);
    }

    private static void assertSmoke(Phase phase, float roof, float side, int shade) {
        assertEquals(roof, smokePuffsPerSecond(phase, Vent.ROOF), EPSILON);
        assertEquals(side, smokePuffsPerSecond(phase, Vent.LEFT), EPSILON);
        assertEquals(side, smokePuffsPerSecond(phase, Vent.RIGHT), EPSILON);
        assertEquals(shade, smokeArgb(phase));
    }

    @Test
    void eachGlyphLightsItsSegments() {
        String[] expected = {
            "g", "abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg",
            "abcdfg"
        };
        for (int glyph = -1; glyph <= 9; glyph++) {
            for (char segment = 'a'; segment <= 'g'; segment++) {
                assertEquals(
                        expected[glyph + 1].indexOf(segment) >= 0,
                        AdvancedGeneratorDisplay.segmentShown(glyph, segment),
                        "Glyph " + glyph + ", segment " + segment);
            }
        }
    }

    @Test
    void fuelTimeHasItsThreeForms() {
        assertEquals("0:00", fuelTimeText(0));
        assertEquals("1:05", fuelTimeText(1300));
        assertEquals("59:59", fuelTimeText(71_999));
        assertEquals("1.0 h", fuelTimeText(72_000));
        assertEquals("1.0 h", fuelTimeText(79_199));
        assertEquals("1.1 h", fuelTimeText(79_200));
        assertEquals("9.9 h", fuelTimeText(719_999));
        assertEquals("10 h", fuelTimeText(720_000));
        assertEquals("10 h", fuelTimeText(791_999));
        assertEquals("100 h", fuelTimeText(7_200_000));
    }
}
