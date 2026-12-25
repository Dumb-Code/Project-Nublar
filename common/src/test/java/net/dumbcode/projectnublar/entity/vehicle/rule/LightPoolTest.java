package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The light of the lamps on the road, by its rule and as the picture that the client draws. */
class LightPoolTest {
    private static final double EXACT = 1.0E-9;

    /** The places of the lamps beside the middle: the headlights and the outer rear lamps. */
    private static final double JEEP_HEADLIGHT = 0.91;

    private static final double TRUCK_HEADLIGHT = 1.18;
    private static final double JEEP_TAIL = 0.79;
    private static final double TRUCK_TAIL = 1.50;

    private static final LightPool JEEP = LightPool.headlight(JEEP_HEADLIGHT);
    private static final LightPool TRUCK = LightPool.headlight(TRUCK_HEADLIGHT);
    private static final LightPool JEEP_SHINE = LightPool.tail(JEEP_TAIL);
    private static final LightPool TRUCK_SHINE = LightPool.tail(TRUCK_TAIL);

    private static final List<LightPool> ALL = List.of(JEEP, TRUCK, JEEP_SHINE, TRUCK_SHINE);

    @Test
    void fullStrengthFromTwoToTwelveBlocksAheadForBothVehicles() {
        for (double ahead = 2.0; ahead <= 12.0; ahead += 0.5) {
            assertEquals(1.0, JEEP.strength(ahead, 0.0), EXACT);
            assertEquals(1.0, JEEP.strength(ahead, 0.91), EXACT);
            assertEquals(1.0, TRUCK.strength(ahead, 0.0), EXACT);
            assertEquals(1.0, TRUCK.strength(ahead, -1.18), EXACT);
        }
        // 16 − 0.72 × 8 = 10.24, and 16 − 0.72 × 18 = 3.04, of 15.
        assertEquals(0.682_667, JEEP.strength(20.0, 0.0), 1.0E-6);
        assertEquals(0.202_667, TRUCK.strength(30.0, 0.0), 1.0E-6);
        // At the lamps: 16 − 1.3 × 2 = 13.4.
        assertEquals(0.893_333, JEEP.strength(0.0, 0.0), 1.0E-6);
    }

    @Test
    void noneBehindTheLampsAndNoneAtThirtyFiveBlocks() {
        for (LightPool light : List.of(JEEP, TRUCK)) {
            assertTrue(light.strength(-1.55, 0.0) > 0.0);
            assertEquals(0.0, light.strength(-1.65, 0.0), EXACT);
            assertEquals(0.0, light.strength(-10.0, 0.0), EXACT);
            assertTrue(light.strength(34.0, 0.0) > 0.0);
            assertEquals(0.0, light.strength(35.0, 0.0), EXACT);
        }
    }

    @Test
    void itNarrowsToTheSides() {
        // 10 blocks ahead the light is 1.5 + 1.9 = 3.4 blocks wide beside the lamp at 1.26 of it.
        assertEquals(1.0, JEEP.strength(10.0, 0.91 + 1.0), EXACT);
        assertEquals((16.0 - 10.0) / 15.0, JEEP.strength(10.0, 0.91 + 3.4), EXACT);
        assertEquals((16.0 - 10.0) / 15.0, TRUCK.strength(10.0, -1.18 - 3.4), EXACT);
        assertEquals(0.0, JEEP.strength(10.0, 0.91 + 4.4), EXACT);
        // Near the lamps it is narrower.
        assertEquals(0.0, JEEP.strength(2.0, 0.91 + 2.5), EXACT);
        double before = 1.0;
        for (double side = 0.0; side <= 8.0; side += 0.1) {
            double now = JEEP.strength(20.0, side);
            assertTrue(now <= before, "brighter at " + side);
            assertEquals(now, JEEP.strength(20.0, -side), EXACT);
            before = now;
        }
        assertEquals(0.0, before, EXACT);
    }

    @Test
    void eachPictureEndsInZeroOnItsFourEdges() {
        for (LightPool light : ALL) {
            for (int column = 0; column < 64; column++) {
                assertEquals(0.0, light.pixel(column, 0), EXACT);
                assertEquals(0.0, light.pixel(column, 127), EXACT);
            }
            for (int row = 0; row < 128; row++) {
                assertEquals(0.0, light.pixel(0, row), EXACT);
                assertEquals(0.0, light.pixel(63, row), EXACT);
            }
            // The rule itself has nothing there either, so no edge cuts the light.
            for (double share = 0.0; share <= 1.0; share += 0.01) {
                double along = light.start() + (light.end() - light.start()) * share;
                double side = light.halfWidth() * (2.0 * share - 1.0);
                assertEquals(0.0, light.strength(along, light.halfWidth() * 0.97), EXACT);
                assertEquals(0.0, light.strength(light.start() * 0.95, side), EXACT);
                assertEquals(0.0, light.strength(light.end() * 0.98, side), EXACT);
            }
        }
    }

    @Test
    void thePictureDiffersFromTheRuleByLessThanSixHundredths() {
        for (LightPool light : ALL) {
            double brightest = 0.0;
            double worst = 0.0;
            for (double v = 0.0; v <= 1.0; v += 0.001) {
                for (double u = 0.0; u <= 1.0; u += 0.004) {
                    double along = light.start() + (light.end() - light.start()) * v;
                    double side = light.halfWidth() * (2.0 * u - 1.0);
                    double drawn = drawn(light, u, v);
                    brightest = Math.max(brightest, drawn);
                    worst = Math.max(worst, Math.abs(drawn - light.strength(along, side)));
                }
            }
            assertTrue(worst < 0.06, "differs by " + worst);
            assertTrue(brightest > 0.95, "only " + brightest);
        }
    }

    /** The picture as a graphics card reads it: smooth between the middles of the pixels. */
    private static double drawn(LightPool light, double u, double v) {
        double x = Math.clamp(u * 64.0 - 0.5, 0.0, 63.0);
        double y = Math.clamp(v * 128.0 - 0.5, 0.0, 127.0);
        int left = (int) Math.min(x, 62.0);
        int top = (int) Math.min(y, 126.0);
        double across = x - left;
        double down = y - top;
        double first =
                light.pixel(left, top) * (1.0 - across) + light.pixel(left + 1, top) * across;
        double second =
                light.pixel(left, top + 1) * (1.0 - across)
                        + light.pixel(left + 1, top + 1) * across;
        return first * (1.0 - down) + second * down;
    }

    @Test
    void theRedShineEndsAtItsLengthAndIsLongerWhileBraking() {
        assertEquals(3.5, LightPool.tailLength(0.0), EXACT);
        assertEquals(5.0, LightPool.tailLength(1.0), EXACT);
        for (LightPool shine : List.of(JEEP_SHINE, TRUCK_SHINE)) {
            assertEquals(1.0, shine.strength(0.0, 0.0), EXACT);
            assertEquals(0.75, shine.strength(0.5, 0.0), EXACT);
            assertEquals(0.0, shine.strength(1.0, 0.0), EXACT);
            assertEquals(0.0, shine.strength(1.1, 0.0), EXACT);
            // Under the car it ends soon.
            assertEquals(0.0, shine.strength(-0.23, 0.0), EXACT);
        }
    }

    @Test
    void theShineOfTheTruckIsWiderThanThatOfTheJeep() {
        assertEquals(1.0, TRUCK_SHINE.strength(0.0, 1.50), EXACT);
        assertEquals(0.75, TRUCK_SHINE.strength(0.0, 1.50 + 0.6), EXACT);
        assertEquals(0.75, JEEP_SHINE.strength(0.0, 0.79 + 0.6), EXACT);
        assertTrue(JEEP_SHINE.strength(0.0, 1.50) < 0.7);
        assertEquals(0.0, JEEP_SHINE.strength(0.0, 2.0), EXACT);
        assertEquals(0.0, TRUCK_SHINE.strength(0.0, 2.75), EXACT);
        assertEquals(2.29, JEEP_SHINE.halfWidth(), EXACT);
        assertEquals(3.0, TRUCK_SHINE.halfWidth(), EXACT);
    }
}
