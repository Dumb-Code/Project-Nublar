package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.StuckDetector.Doing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.StuckDetector.Report;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** When blocks hold an animal, and when it only stands. One look counts for 2 ticks. */
class StuckDetectorTest {
    /** The walk of a Velociraptor, 2.2 blocks per second. */
    private static final double WALK = 0.11;

    /**
     * The walks of a Triceratops and a Brachiosaurus that graze, in blocks per tick: 0.6 of the
     * walks of 1.4 and 1.3 blocks per second gives less than the least speed of a walk, 0.0279.
     */
    private static final double TRICERATOPS_GRAZE = 1.4 / 20 * 0.6 * 0.6;

    private static final double BRACHIOSAURUS_GRAZE = 1.3 / 20 * 0.6 * 0.6;
    private static final double LEAST_WALK = 0.0279;

    private static final int WINDOW = StuckDetector.WINDOW_TICKS;
    private static final Vec3 HERE = new Vec3(100, 64, -30);

    private StuckDetector detector;

    @BeforeEach
    void makeDetector() {
        this.detector = new StuckDetector();
    }

    @Test
    void everySecondTickIsLookedAt() {
        int looks = 0;
        for (int tick = 0; tick < 60; tick++) {
            looks += this.detector.isDue() ? 1 : 0;
        }
        assertEquals(30, looks);
    }

    @Test
    void aMoveOfTwoBlocksSetsBothCountsToZero() {
        this.lookQuietly(29, HERE, Doing.TRIES);
        assertEquals(Report.NOTHING, this.look(HERE.add(1.99, 0, 0), Doing.WAITS));
        Vec3 there = HERE.add(2, 0, 0);
        assertEquals(Report.PROGRESS, this.look(there, Doing.TRIES));

        this.lookQuietly(29, there, Doing.TRIES);
        assertEquals(Report.STUCK, this.look(there, Doing.TRIES));
    }

    /** So the ladder can drop its ask for a path between two looks. */
    @Test
    void anAnimalHasGotOnAsSoonAsItIsTwoBlocksFromTheStartOfItsWindow() {
        assertFalse(this.detector.hasGotOn(HERE, WALK), "no window has begun");
        this.look(HERE, Doing.TRIES);
        assertFalse(this.detector.hasGotOn(HERE.add(1.99, 0, 0), WALK));
        assertTrue(this.detector.hasGotOn(HERE.add(2, 0, 0), WALK));
        assertEquals(Report.PROGRESS, this.look(HERE.add(2, 0, 0), Doing.TRIES), "it asks only");
    }

    @Test
    void atSixtyCountedTicksATryingAnimalIsStuck() {
        this.lookQuietly(29, HERE, Doing.TRIES);
        assertEquals(Report.STUCK, this.look(HERE, Doing.TRIES));
        this.lookQuietly(29, HERE, Doing.TRIES);
        assertEquals(Report.STUCK, this.look(HERE, Doing.TRIES), "the next window");
    }

    /** By the {@code MOVEMENT_SPEED} of the adults. */
    @Test
    void aSlowAnimalHasALongerWindow() {
        assertEquals(60, StuckDetector.windowTicks(0.252111), "Gallimimus");
        assertEquals(60, StuckDetector.windowTicks(0.223473), "Tyrannosaurus");
        assertEquals(79, StuckDetector.windowTicks(0.178269), "Triceratops");
        assertEquals(85, StuckDetector.windowTicks(0.171783), "Brachiosaurus");
    }

    /** It sets off from a stand, and has come 1.9 blocks far after 60 ticks. */
    @Test
    void aBrachiosaurusThatSetsOffIsNotStuck() {
        int window = StuckDetector.windowTicks(0.171783);
        for (int look = 0; look < 30; look++) {
            Vec3 place = HERE.add(1.9 * look / 30, 0, 0);
            Report report = this.detector.look(place, 0.09, window, Doing.TRIES);
            assertEquals(Report.NOTHING, report, "look " + look);
        }
        Vec3 there = HERE.add(2, 0, 0);
        assertEquals(Report.PROGRESS, this.detector.look(there, 0.09, window, Doing.TRIES));
    }

    /** 9 of 30 looks are less than a third, and 10 are a third. */
    @Test
    void withLessThanAThirdTryingItIsNot() {
        this.lookQuietly(20, HERE, Doing.RESTS);
        this.lookQuietly(9, HERE, Doing.TRIES);
        assertEquals(Report.CALM, this.look(HERE, Doing.RESTS));

        this.lookQuietly(20, HERE, Doing.RESTS);
        this.lookQuietly(9, HERE, Doing.TRIES);
        assertEquals(Report.STUCK, this.look(HERE, Doing.TRIES));
    }

    @Test
    void standingOnPurposeStopsBothCounts() {
        this.lookQuietly(29, HERE, Doing.TRIES);
        this.lookQuietly(500, HERE, Doing.WAITS);
        assertEquals(Report.STUCK, this.look(HERE, Doing.TRIES), "the counts were kept");
    }

    @Test
    void aSwimmerIsNeverStuck() {
        this.lookQuietly(500, HERE, Doing.SWIMS);
        this.lookQuietly(29, HERE, Doing.TRIES);
        this.lookQuietly(500, HERE, Doing.SWIMS);
    }

    @Test
    void aTriceratopsAndABrachiosaurusThatGrazeAreNotStuck() {
        for (double pace : new double[] {TRICERATOPS_GRAZE, BRACHIOSAURUS_GRAZE}) {
            this.makeDetector();
            assertTrue(pace < LEAST_WALK, "the walk of this test is not the slowest one");
            for (int look = 1; look <= 300; look++) {
                Vec3 place = HERE.add(0, 0, look * 2 * LEAST_WALK);
                Report report = this.detector.look(place, pace, WINDOW, Doing.TRIES);
                assertFalse(report == Report.STUCK, "stuck at look " + look);
            }
        }
    }

    /** It is pressed against a block and slides half a block along it. */
    @Test
    void aTriceratopsAndABrachiosaurusThatAreHeldWhileTheyGrazeAreStuckAtSixty() {
        for (double pace : new double[] {TRICERATOPS_GRAZE, BRACHIOSAURUS_GRAZE}) {
            this.makeDetector();
            for (int look = 1; look < 30; look++) {
                Vec3 place = HERE.add(0, 0, look * 0.5 / 30);
                assertEquals(Report.NOTHING, this.detector.look(place, pace, WINDOW, Doing.TRIES));
            }
            assertEquals(
                    Report.STUCK,
                    this.detector.look(HERE.add(0, 0, 0.5), pace, WINDOW, Doing.TRIES));
        }
    }

    @Test
    void theNeededWayIsTwoBlocksAndLessForASlowWalkOnly() {
        assertEquals(2, StuckDetector.progressBlocks(WALK));
        assertEquals(2, StuckDetector.progressBlocks(0.07), "a Triceratops that walks");
        assertEquals(1.5, StuckDetector.progressBlocks(0.05), 1.0E-9);
        assertEquals(0.84, StuckDetector.progressBlocks(LEAST_WALK), 0.01);
        assertEquals(0.84, StuckDetector.progressBlocks(0), 0.01, "it brakes for a tick");
    }

    private void lookQuietly(int looks, Vec3 place, Doing doing) {
        for (int i = 0; i < looks; i++) {
            assertEquals(Report.NOTHING, this.look(place, doing), doing + " " + i);
        }
    }

    private Report look(Vec3 place, Doing doing) {
        return this.detector.look(place, WALK, WINDOW, doing);
    }
}
