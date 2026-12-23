package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** The side from which the claw takes an egg, and the saved form of a spot. */
class EggSpotTest {
    private static final float TOLERANCE = 1.0E-6F;

    @Test
    void theDirectionIsAUnitVector() {
        for (float pitch = 25; pitch <= 80; pitch += 5) {
            for (float yawOffset = -60; yawOffset <= 60; yawOffset += 15) {
                EggSpot spot = EggSpot.of(9, -7, pitch, yawOffset, EggShapes.NORMAL);
                double level = Math.hypot(spot.dirX(), spot.dirZ());
                assertEquals(1, Math.hypot(level, spot.dirY()), TOLERANCE);
                assertEquals(pitch, Math.toDegrees(Math.atan2(spot.dirY(), level)), 1.0E-4);
            }
        }
    }

    @Test
    void aPitchOfNinetyStandsUpright() {
        for (float yawOffset : new float[] {-60, 0, 45, 180}) {
            assertDirection(0, 1, 0, EggSpot.of(16, 3, 90, yawOffset, EggShapes.ROUND));
        }
    }

    @Test
    void aYawOffsetOfZeroPointsAtTheArmsAxis() {
        assertDirection(-0.999_998F, 0, 0.002_147F, EggSpot.of(16, 0, 0, 0, EggShapes.ROUND));
        assertDirection(
                -0.499_999F, 0.866_025F, 0.001_073F, EggSpot.of(16, 0, 60, 0, EggShapes.ROUND));
    }

    @Test
    void aPositiveYawOffsetTurnsTowardTheBackOfTheMachine() {
        assertDirection(0.002_147F, 0, 0.999_998F, EggSpot.of(16, 0, 0, 90, EggShapes.ROUND));
        assertDirection(-0.002_147F, 0, -0.999_998F, EggSpot.of(16, 0, 0, -90, EggShapes.ROUND));
    }

    private static void assertDirection(float x, float y, float z, EggSpot spot) {
        assertEquals(x, spot.dirX(), TOLERANCE);
        assertEquals(y, spot.dirY(), TOLERANCE);
        assertEquals(z, spot.dirZ(), TOLERANCE);
    }

    @Test
    void theCodecRoundTrips() {
        for (float x = 7.5F; x <= 24.5F; x += 4.25F) {
            for (float z = -8.5F; z <= 8.5F; z += 4.25F) {
                for (float pitch = 25; pitch <= 80; pitch += 5) {
                    for (float yawOffset = -60; yawOffset <= 60; yawOffset += 15) {
                        for (int shape = 0; shape < 5; shape++) {
                            assertRoundTrips(EggSpot.of(x, z, pitch, yawOffset, shape));
                        }
                    }
                }
            }
        }
    }

    private static void assertRoundTrips(EggSpot spot) {
        var encoded = EggSpot.CODEC.encodeStart(JsonOps.INSTANCE, spot).getOrThrow();
        assertEquals(spot, EggSpot.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }

    @Test
    void aDirectionThatIsNoUnitVectorIsRefused() {
        EggSpot spot = new EggSpot(16, 0, 0, 1, 0, EggShapes.ROUND);
        JsonObject saved =
                EggSpot.CODEC.encodeStart(JsonOps.INSTANCE, spot).getOrThrow().getAsJsonObject();
        for (float dirY : new float[] {0, 0.99F, 1.01F, 2}) {
            saved.addProperty("dir_y", dirY);
            assertTrue(EggSpot.CODEC.parse(JsonOps.INSTANCE, saved).isError());
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new EggSpot(16, 0, 0, dirY, 0, EggShapes.ROUND));
        }
        assertThrows(
                IllegalArgumentException.class,
                () -> new EggSpot(16, 0, 0, Float.NaN, 0, EggShapes.ROUND));
    }

    @Test
    void anUnknownShapeIsRefused() {
        EggSpot spot = EggSpot.of(13.5F, -6.5F, 70, 45, EggShapes.ROUND);
        JsonObject saved =
                EggSpot.CODEC.encodeStart(JsonOps.INSTANCE, spot).getOrThrow().getAsJsonObject();
        for (int shape : new int[] {-1, 5}) {
            saved.addProperty("shape", shape);
            assertTrue(EggSpot.CODEC.parse(JsonOps.INSTANCE, saved).isError());
            assertThrows(IndexOutOfBoundsException.class, () -> new EggSpot(16, 0, 0, 1, 0, shape));
        }
    }
}
