package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import org.junit.jupiter.api.Test;

class AnglesTest {
    private static final double ROUNDING = 1.0E-14;

    @Test
    void theAngleOfAWayIsThatOfTheGame() {
        Random random = new Random(1);
        for (int i = 0; i < 100_000; i++) {
            double size = Math.pow(10, random.nextDouble(-6, 6));
            double y = random.nextDouble(-size, size);
            double x = random.nextDouble(-1, 1);
            assertEquals(Math.atan2(y, x), Angles.atan2(y, x), ROUNDING, y + ", " + x);
        }
    }

    @Test
    void alongTheAxesAndTheDiagonalsItIsExact() {
        double[] sides = {-1, -0.0, 0.0, 1};
        for (double y : sides) {
            for (double x : sides) {
                assertEquals(Math.atan2(y, x), Angles.atan2(y, x), ROUNDING, y + ", " + x);
            }
        }
    }

    @Test
    void anAngleOfManyCirclesIsTheSameDirection() {
        for (double angle = -40; angle < 40; angle += 0.01) {
            assertEquals(Math.IEEEremainder(angle, 2 * Math.PI), Angles.wrap(angle), 1.0E-13);
        }
    }
}
