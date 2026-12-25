package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class FaultSmokeTest {
    private static final double EPSILON = 1.0E-6;

    @Test
    void noSmokeStartsInsideTheBarOfThePanel() {
        // Processor, facing north. The eye looks from the front at the panel.
        var processor = new BlockPos(-1, 2, 1);
        checkPuff(processor, 2, 1.743929);
        checkPuff(processor, 6, 2.074911);
        checkPuff(processor, 10, 2.046706);
    }

    @Test
    void theSmokeStaysOnTheRightFromAllEightDirections() {
        var far = new BlockPos(-1, 2, 1);
        for (int degrees = 0; degrees < 360; degrees += 45) {
            double x = Math.sin(Math.toRadians(degrees));
            double z = Math.cos(Math.toRadians(degrees));
            var puff = new Puff();
            FaultSmoke.send(BlockPos.ZERO, far, -6 * x, 1.62, 1 - 6 * z, puff);
            double right = -z * puff.x + x * (puff.z - 1);
            assertEquals(degrees % 90 == 0 ? 2 : 2.414214, right, EPSILON);
            // One block behind the panels, so that none in the row has smoke before it.
            assertEquals(1, x * puff.x + z * (puff.z - 1), EPSILON);
        }
    }

    private static void checkPuff(BlockPos far, int distance, double expected) {
        double across = Math.sqrt(distance * distance - 1.12 * 1.12);
        var puff = new Puff();
        FaultSmoke.send(BlockPos.ZERO, far, .5, 1.62, .5 - across, puff);
        double horizontal = Math.hypot(.5, across + .5);
        double right = (-puff.x * (across + .5) - (puff.z - 1) * .5) / horizontal;
        assertEquals(expected, right, EPSILON);
        assertEquals(1, (-.5 * puff.x + (across + .5) * (puff.z - 1)) / horizontal, EPSILON);
        assertEquals(3.2, puff.y, EPSILON);
        // Even the largest puff starts to the right of the Processor bar.
        assertTrue(right - .375 > 0);
    }

    @Test
    void thePuffStopsOneBlockPastTheNarrowSideOfTheIncubator() {
        var far = new BlockPos(-1, 1, 0);
        for (int distance : new int[] {2, 6, 10}) {
            double across = Math.sqrt(distance * distance - 1.12 * 1.12);
            var puff = new Puff();
            FaultSmoke.send(BlockPos.ZERO, far, .5 + across, 1.62, .5, puff);
            assertEquals(-1, puff.x, EPSILON);
            assertEquals(2.2, puff.y, EPSILON);
            assertEquals(distance == 2 ? -0.972909 : -1, puff.z, EPSILON);
        }
    }

    private static final class Puff implements FaultSmoke.PuffSink {
        private double x;
        private double y;
        private double z;

        @Override
        public void send(
                double x,
                double y,
                double z,
                int count,
                double spreadX,
                double spreadY,
                double spreadZ,
                double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            assertEquals(8, count);
            assertEquals(0, spreadX, 0);
            assertEquals(0, spreadY, 0);
            assertEquals(0, spreadZ, 0);
            assertEquals(0, speed, 0);
        }
    }
}
