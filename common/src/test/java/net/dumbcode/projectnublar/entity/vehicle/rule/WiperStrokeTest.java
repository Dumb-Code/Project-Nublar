package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.WiperStroke.Weather;
import org.junit.jupiter.api.Test;

/** The time of a wiper stroke in each weather, its end, and the angles of the arm and the blade. */
class WiperStrokeTest {

    private static final double TOLERANCE = 1.0E-6;
    private static final double JEEP_SWEEP = 104.0;

    @Test
    void rainTakesTwentyTwoTicks() {
        assertEquals(22, ticksPerStroke(Weather.RAIN));

        WiperStroke wipers = new WiperStroke();
        run(wipers, Weather.RAIN, 11);
        assertEquals(0.5, wipers.stroke(1.0), TOLERANCE);
        assertEquals(10.5 / 22.0, wipers.stroke(0.5), TOLERANCE);
        assertEquals(104.0, WiperStroke.angle(wipers.stroke(1.0), JEEP_SWEEP), TOLERANCE);

        // The next stroke follows with no stop.
        run(wipers, Weather.RAIN, 16);
        assertEquals(5.0 / 22.0, wipers.stroke(1.0), TOLERANCE);
    }

    @Test
    void snowIsSlowerAndAStormFaster() {
        assertEquals(36, ticksPerStroke(Weather.SNOW));
        assertEquals(14, ticksPerStroke(Weather.THUNDERSTORM));
    }

    @Test
    void theStrokeEndsWhenTheRainStops() {
        WiperStroke wipers = new WiperStroke();
        run(wipers, Weather.RAIN, 6);
        double before = wipers.stroke(1.0);
        for (int tick = 7; tick <= 22; tick++) {
            wipers.tick(Weather.NONE);
            assertEquals(before, wipers.stroke(0.0), TOLERANCE);
            assertEquals(tick / 22.0, wipers.stroke(1.0), TOLERANCE);
            before = wipers.stroke(1.0);
        }

        // The end of the stroke is the place at rest, and there the wipers stay.
        for (int tick = 0; tick < 30; tick++) {
            wipers.tick(Weather.NONE);
            assertEquals(0.0, wipers.stroke(0.0), 0.0);
            assertEquals(0.0, wipers.stroke(1.0), 0.0);
        }

        wipers.tick(Weather.RAIN);
        assertEquals(1.0 / 22.0, wipers.stroke(1.0), TOLERANCE);
    }

    @Test
    void snowThatStopsWithTheStrokeStartsNoNewOne() {
        for (int strokes = 1; strokes <= 50; strokes++) {
            WiperStroke wipers = new WiperStroke();
            run(wipers, Weather.SNOW, 36 * strokes);
            wipers.tick(Weather.NONE);
            assertEquals(0.0, wipers.stroke(1.0), TOLERANCE, strokes + " strokes");
        }
    }

    @Test
    void theLastTickOfAStrokeGoesToTheEndAndNoFurther() {
        WiperStroke wipers = new WiperStroke();
        run(wipers, Weather.RAIN, 5);
        run(wipers, Weather.THUNDERSTORM, 3);
        run(wipers, Weather.NONE, 12);
        assertEquals(0.0, wipers.stroke(0.0), 0.0);
        assertEquals(0.0, wipers.stroke(1.0), 0.0);
    }

    @Test
    void theWipersNeverJump() {
        Weather[] changes = {
            Weather.RAIN, Weather.THUNDERSTORM, Weather.NONE, Weather.SNOW, Weather.NONE
        };
        WiperStroke wipers = new WiperStroke();
        double angle = 0.0;
        for (int tick = 0; tick < 400; tick++) {
            wipers.tick(changes[tick / 17 % changes.length]);
            for (int part = 0; part <= 4; part++) {
                double next = WiperStroke.angle(wipers.stroke(part / 4.0), JEEP_SWEEP);
                assertTrue(Math.abs(next - angle) < 6.0, "a jump at tick " + tick);
                angle = next;
            }
        }
    }

    @Test
    void restIsAngleZero() {
        WiperStroke wipers = new WiperStroke();
        run(wipers, Weather.NONE, 5);
        assertEquals(0.0, WiperStroke.angle(wipers.stroke(0.5), JEEP_SWEEP), 0.0);
        assertEquals(0.0, WiperStroke.angle(1.0, JEEP_SWEEP), TOLERANCE);
        assertEquals(-32.0, WiperStroke.angle(0.25, -64.0), TOLERANCE);
    }

    @Test
    void theBladeTipIsZeroAtBothEndsOfAStrokeAndThirtyFourDegreesAtItsMiddle() {
        // The two ends of the way over the glass: the wiper at rest and the far end.
        assertEquals(0.0, WiperStroke.bladeTip(0.0), TOLERANCE);
        assertEquals(0.0, WiperStroke.bladeTip(0.5), TOLERANCE);
        assertEquals(0.0, WiperStroke.bladeTip(1.0), TOLERANCE);

        // The middle of the way out and of the way back. The curve is highest just before it.
        assertEquals(33.08, WiperStroke.bladeTip(0.25), 0.01);
        assertEquals(33.08, WiperStroke.bladeTip(0.75), 0.01);
        double highest = 0.0;
        for (int i = 0; i <= 1000; i++) {
            highest = Math.max(highest, WiperStroke.bladeTip(i / 1000.0));
        }
        assertEquals(34.0, highest, 1.0E-3);
    }

    /** Counts the ticks from rest until the wipers are back at rest. */
    private static int ticksPerStroke(Weather weather) {
        WiperStroke wipers = new WiperStroke();
        wipers.tick(weather);
        int ticks = 1;
        while (WiperStroke.angle(wipers.stroke(1.0), JEEP_SWEEP) > 1.0E-3 && ticks < 200) {
            wipers.tick(weather);
            ticks++;
        }
        return ticks;
    }

    private static void run(WiperStroke wipers, Weather weather, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            wipers.tick(weather);
        }
    }
}
