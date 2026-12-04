package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The screen springs use the exact spring formula (D327): a long frame lands where many short
 * frames land, and it never makes a spring pass its target further or shake more than the formula
 * gives.
 */
class ExactSpringTest {

    private static final double FRAME_60_FPS = 1.0 / 60.0;
    private static final double TOLERANCE = 1.0e-6;

    /** The distance under which a spring snaps onto its target. */
    private static final double REST_DISTANCE = 1.0e-3;

    @BeforeEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void theTwoSetUpsHaveTheSpecValues() {
        assertEquals(380, ExactSpring.MARKER.stiffness());
        assertEquals(0.8, ExactSpring.MARKER.dampingRatio());
        assertEquals(800, ExactSpring.SELECTED_ROW.stiffness());
        assertEquals(0.6, ExactSpring.SELECTED_ROW.dampingRatio());
    }

    @Test
    void aSpringReachesItsTarget() {
        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 0);
        spring.set(100);
        assertFalse(spring.atRest());

        for (int frame = 0; frame < 180; frame++) {
            spring.step(FRAME_60_FPS);
        }

        assertTrue(spring.atRest());
        assertEquals(100, spring.value());
    }

    @Test
    void aLongFrameDoesNotJumpOrShake() {
        ExactSpring longFrame = new ExactSpring(ExactSpring.SELECTED_ROW, 0);
        ExactSpring shortFrames = new ExactSpring(ExactSpring.SELECTED_ROW, 0);
        longFrame.set(100);
        shortFrames.set(100);

        longFrame.step(0.25);
        for (int i = 0; i < 10; i++) {
            shortFrames.step(0.025);
        }

        assertEquals(shortFrames.value(), longFrame.value(), TOLERANCE);
        assertEquals(
                100 + formulaOffset(ExactSpring.SELECTED_ROW, -100, 0.25),
                longFrame.value(),
                TOLERANCE);
    }

    @Test
    void eachLongFrameLandsWhereTheFormulaSays() {
        for (ExactSpring.Tuning tuning :
                new ExactSpring.Tuning[] {ExactSpring.MARKER, ExactSpring.SELECTED_ROW}) {
            ExactSpring spring = new ExactSpring(tuning, 0);
            spring.set(100);
            double envelope = Double.MAX_VALUE;
            for (int frame = 1; frame <= 8 && !spring.atRest(); frame++) {
                spring.step(0.25);
                double seconds = frame * 0.25;
                double distance = Math.abs(spring.value() - 100);
                // A spring this close to its target snaps onto it and rests.
                double allowed = spring.atRest() ? REST_DISTANCE : TOLERANCE;

                assertEquals(
                        Math.abs(formulaOffset(tuning, -100, seconds)),
                        distance,
                        allowed,
                        "frame " + frame + " of " + tuning);
                double nextEnvelope = formulaEnvelope(tuning, 100, seconds);
                assertTrue(distance <= nextEnvelope + TOLERANCE, "frame " + frame);
                assertTrue(nextEnvelope < envelope, "the bound on the distance only shrinks");
                envelope = nextEnvelope;
            }
        }
    }

    @Test
    void aVeryLongFrameSettlesOnTheTarget() {
        ExactSpring spring = new ExactSpring(ExactSpring.SELECTED_ROW, 0);
        spring.set(100);

        spring.step(5);

        assertTrue(spring.atRest());
        assertEquals(100, spring.value());
    }

    @Test
    void aSpringAtRestStaysAtRest() {
        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 0);
        spring.snap(50);
        spring.set(50);

        for (double frame : new double[] {FRAME_60_FPS, 0.25, 10, 0, -1, Double.NaN}) {
            spring.step(frame);
            assertTrue(spring.atRest());
            assertEquals(50, spring.value());
        }
    }

    @Test
    void criticalAndOverdampedSpringsNeverPassTheirTarget() {
        for (double damping : new double[] {1.0, 2.0}) {
            ExactSpring spring = new ExactSpring(new ExactSpring.Tuning(500, damping), 0);
            spring.set(100);
            double last = 0;
            for (int frame = 0; frame < 120; frame++) {
                spring.step(frame % 2 == 0 ? FRAME_60_FPS : 0.25);
                assertTrue(spring.value() <= 100 + TOLERANCE, "damping " + damping);
                assertTrue(spring.value() >= last - TOLERANCE, "damping " + damping);
                last = spring.value();
            }
            assertTrue(spring.atRest(), "damping " + damping);
            assertEquals(100, spring.value());
        }
    }

    @Test
    void criticalAndOverdampedLongFramesLandOnTheFormula() {
        for (double damping : new double[] {1.0, 2.0}) {
            ExactSpring.Tuning tuning = new ExactSpring.Tuning(500, damping);
            ExactSpring longFrame = new ExactSpring(tuning, 0);
            ExactSpring shortFrames = new ExactSpring(tuning, 0);
            longFrame.set(100);
            shortFrames.set(100);

            // The second long frame starts from the speed that the first one left, so a wrong
            // speed update fails here.
            for (int frame = 1; frame <= 2; frame++) {
                longFrame.step(0.25);
                for (int i = 0; i < 10; i++) {
                    shortFrames.step(0.025);
                }

                assertFalse(longFrame.atRest(), "damping " + damping + ", frame " + frame);
                assertEquals(
                        shortFrames.value(),
                        longFrame.value(),
                        TOLERANCE,
                        "damping " + damping + ", frame " + frame);
                assertEquals(
                        100 + dampedOffset(tuning, -100, frame * 0.25),
                        longFrame.value(),
                        TOLERANCE,
                        "damping " + damping + ", frame " + frame);
            }
        }
    }

    @Test
    void aBadSetUpIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ExactSpring.Tuning(0, 0.8));
        assertThrows(IllegalArgumentException.class, () -> new ExactSpring.Tuning(380, 0));
        assertThrows(IllegalArgumentException.class, () -> new ExactSpring.Tuning(Double.NaN, 0.8));
    }

    /** The offset from the target after {@code seconds}, for an underdamped spring at rest. */
    private static double formulaOffset(
            ExactSpring.Tuning tuning, double startOffset, double seconds) {
        double natural = Math.sqrt(tuning.stiffness());
        double decay = tuning.dampingRatio() * natural;
        double damped = natural * Math.sqrt(1 - tuning.dampingRatio() * tuning.dampingRatio());
        return startOffset
                * Math.exp(-decay * seconds)
                * (Math.cos(damped * seconds) + decay / damped * Math.sin(damped * seconds));
    }

    /**
     * The offset from the target after {@code seconds}, for a critically damped (ratio 1) or
     * overdamped (ratio above 1) spring that starts at rest.
     */
    private static double dampedOffset(
            ExactSpring.Tuning tuning, double startOffset, double seconds) {
        double natural = Math.sqrt(tuning.stiffness());
        double ratio = tuning.dampingRatio();
        if (ratio == 1) {
            return startOffset * (1 + natural * seconds) * Math.exp(-natural * seconds);
        }
        double spread = Math.sqrt(ratio * ratio - 1);
        double slowRoot = -natural * (ratio - spread);
        double fastRoot = -natural * (ratio + spread);
        double fastPart = -slowRoot * startOffset / (fastRoot - slowRoot);
        double slowPart = startOffset - fastPart;
        return slowPart * Math.exp(slowRoot * seconds) + fastPart * Math.exp(fastRoot * seconds);
    }

    /** The largest offset the formula allows after {@code seconds}, for a spring at rest. */
    private static double formulaEnvelope(
            ExactSpring.Tuning tuning, double startDistance, double seconds) {
        double natural = Math.sqrt(tuning.stiffness());
        double decay = tuning.dampingRatio() * natural;
        double damped = natural * Math.sqrt(1 - tuning.dampingRatio() * tuning.dampingRatio());
        return startDistance * Math.exp(-decay * seconds) * Math.hypot(1, decay / damped);
    }
}
