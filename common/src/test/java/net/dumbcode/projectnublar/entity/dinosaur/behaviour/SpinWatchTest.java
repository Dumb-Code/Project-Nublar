package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** When an animal that turns on its spot is reported. */
class SpinWatchTest {
    private static final double SPINS = 8;

    /** The first tick of a window only begins it. */
    private static final int WINDOW = SpinWatch.WINDOW_TICKS + 1;

    @Test
    void eightDegreesATickFor100TicksAndOneBlockMovedReportsOnce() {
        Animal animal = new Animal();
        animal.go(WINDOW, SPINS, 1.0 / SpinWatch.WINDOW_TICKS, 0);
        assertEquals(List.of(100L), animal.reports);
        animal.go(SpinWatch.WINDOW_TICKS, SPINS, 0, 0);
        assertEquals(List.of(100L), animal.reports, "its next window");
    }

    @Test
    void eightDegreesToTheOtherSideAndToEachSideInTurnReportToo() {
        Animal left = new Animal();
        left.go(WINDOW, -SPINS, 0, 0);
        assertEquals(1, left.reports.size());

        Animal both = new Animal();
        for (int i = 0; i < WINDOW; i++) {
            both.go(1, i % 2 == 0 ? SPINS : -SPINS, 0, 0);
        }
        assertEquals(1, both.reports.size());
    }

    @Test
    void aSecondSpinWithin600TicksReportsNothing() {
        Animal animal = new Animal();
        animal.go(1 + 7 * SpinWatch.WINDOW_TICKS, SPINS, 0, 0);
        // The windows end each 100 ticks: the sixth one after the first report comes 600 later.
        assertEquals(List.of(100L, 700L), animal.reports);
    }

    @Test
    void sixDegreesATickReportsNothing() {
        Animal animal = new Animal();
        animal.go(10 * WINDOW, 6, 0, 0);
        assertEquals(List.of(), animal.reports);
    }

    @Test
    void twoBlocksMovedReportNothing() {
        Animal animal = new Animal();
        animal.go(10 * WINDOW, SPINS, 2.0 / SpinWatch.WINDOW_TICKS, 0);
        assertEquals(List.of(), animal.reports);
    }

    @Test
    void aSpiralRampOf2BlocksUpReportsNothing() {
        Animal animal = new Animal();
        animal.go(10 * WINDOW, SPINS, 0, 2.0 / SpinWatch.WINDOW_TICKS);
        assertEquals(List.of(), animal.reports);
    }

    @Test
    void aJumpInTheWindowStartsANewOne() {
        Animal animal = new Animal();
        animal.go(90, SPINS, 0, 0);
        animal.jump();
        animal.go(WINDOW - 1, SPINS, 0, 0);
        assertEquals(List.of(), animal.reports);
        animal.go(1, SPINS, 0, 0);
        assertEquals(List.of(191L), animal.reports);
    }

    /** An animal that turns and goes some way in each tick, and the times of its reports. */
    private static final class Animal {
        private final SpinWatch watch = new SpinWatch();
        private final List<Long> reports = new ArrayList<>();
        private double yaw;
        private double x = 1000;
        private double y = 64;
        private long now;

        void go(int ticks, double degrees, double blocks, double blocksUp) {
            for (int i = 0; i < ticks; i++) {
                this.tick(true);
                this.yaw += degrees;
                this.x += blocks;
                this.y += blocksUp;
            }
        }

        void jump() {
            this.tick(false);
        }

        private void tick(boolean counts) {
            // The game holds the yaw of an animal in one turn of the circle.
            float yawNow = (float) ((this.yaw + 180) % 360 - 180);
            if (this.watch.tick(yawNow, this.x, this.y, -3, counts, this.now)) {
                this.reports.add(this.now);
            }
            this.now++;
        }
    }
}
