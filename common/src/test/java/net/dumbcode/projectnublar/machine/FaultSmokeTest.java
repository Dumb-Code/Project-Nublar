package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class FaultSmokeTest {
    private static final double EPSILON = 1.0E-6;

    @Test
    void noSmokeStartsInsideTheBarOfThePanel() {
        // Processor, facing north. The eye looks from the front at the panel.
        var processor = new BlockPos(-1, 2, 1);
        checkPuff(processor, 2, 1.743929);
        checkPuff(processor, 6, 2);
        checkPuff(processor, 10, 2);
    }

    @Test
    void thePuffStaysInTheLineOfTheRowOnTheViewersRight() {
        var far = new BlockPos(-1, 2, 1);
        for (int degrees = -85; degrees <= 85; degrees += 10) {
            double x = Math.sin(Math.toRadians(degrees));
            double z = Math.cos(Math.toRadians(degrees));
            var puff = new Puff();
            // North of the machine, east is to the left. Far to a side the puff is on the far side.
            FaultSmoke.send(BlockPos.ZERO, far, Direction.NORTH, 6 * x, 1.62, 1 - 6 * z, puff);
            assertEquals(1, puff.z, EPSILON);
            assertEquals(degrees < -60 ? 2 : -2, puff.x, EPSILON);
            FaultSmoke.send(BlockPos.ZERO, far, Direction.SOUTH, 6 * x, 1.62, 1 + 6 * z, puff);
            assertEquals(1, puff.z, EPSILON);
            assertEquals(degrees > 60 ? -2 : 2, puff.x, EPSILON);
        }
    }

    @Test
    void seenFromTheFrontNoPuffIsBeforeAPanelOfTheRow() {
        // Half a panel and one block of depth, at a field of view of 70 degrees.
        double halfPanel = 66 * 6 / 5.0 / 240 * Math.tan(Math.toRadians(35));
        var far = new BlockPos(-1, 2, 0);
        for (int spacing = 2; spacing <= 4; spacing++) {
            for (double eyeX = -5; eyeX <= 5; eyeX += .5) {
                for (double eyeZ = -2.5; eyeZ >= -9.5; eyeZ -= .5) {
                    var puff = new Puff();
                    FaultSmoke.send(BlockPos.ZERO, far, Direction.NORTH, eyeX, 1.62, eyeZ, puff);
                    for (int panel = -3 * spacing; panel <= 3 * spacing; panel += spacing) {
                        double angle = Math.atan2(panel - eyeX, .5 - eyeZ);
                        double distance = Math.hypot(panel - eyeX, .5 - eyeZ);
                        double puffAngle = Math.atan2(puff.x - eyeX, puff.z - eyeZ);
                        double puffDistance = Math.hypot(puff.x - eyeX, puff.z - eyeZ);
                        boolean overlap =
                                Math.abs(angle - puffAngle)
                                        < Math.atan(halfPanel) + Math.atan(.375 / puffDistance);
                        if (overlap && Math.abs(angle) < Math.toRadians(25)) {
                            assertTrue(
                                    puffDistance > distance - 1,
                                    "eye " + eyeX + ", " + eyeZ + " and panel " + panel);
                        }
                    }
                }
            }
        }
    }

    private static void checkPuff(BlockPos far, int distance, double expected) {
        double across = Math.sqrt(distance * distance - 1.12 * 1.12);
        var puff = new Puff();
        FaultSmoke.send(BlockPos.ZERO, far, Direction.NORTH, .5, 1.62, .5 - across, puff);
        assertEquals(-expected, puff.x, EPSILON);
        assertEquals(1, puff.z, EPSILON);
        assertEquals(3.2, puff.y, EPSILON);
        // Even the largest puff starts to the right of the Processor bar.
        assertTrue(expected - .375 > 0);
    }

    @Test
    void seenAlongTheFrontThePuffIsBehindTheIncubator() {
        var far = new BlockPos(-1, 1, 0);
        for (int distance : new int[] {2, 6, 10}) {
            double across = Math.sqrt(distance * distance - 1.12 * 1.12);
            var puff = new Puff();
            FaultSmoke.send(BlockPos.ZERO, far, Direction.NORTH, .5 + across, 1.62, .5, puff);
            assertEquals(.5, puff.z, EPSILON);
            assertEquals(2.2, puff.y, EPSILON);
            assertEquals(distance == 2 ? -1.472909 : -2, puff.x, EPSILON);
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
