package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.DoubleSupplier;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The search for the end of a turn, which the random draws of {@link ArmClearance} give. */
class EggTurnSearchTest {
    private static final int SEEDS = 20;
    private static final int KINDS = ArmSweepTest.FILL_NAMES.size();

    /** The share of the turns that find a new direction, in percent, for a bed of 1 to 5 eggs. */
    private static final List<Double> MEASURED = List.of(87.7, 79.3, 75.2, 70.1, 62.1);

    /** The room below the measured share. A guess. */
    private static final double POINTS = 5;

    private static final int MOST_EGGS = MEASURED.size();

    /** The turns over all beds, by the eggs of the bed, and the ones with a new direction. */
    private record Count(int[] turns, int[] found) {
        Count() {
            this(new int[MOST_EGGS + 1], new int[MOST_EGGS + 1]);
        }
    }

    /**
     * Each egg of each bed gets one turn, on beds of the first eggs that a player placed by hand.
     * The seeds are 0 to 19. Measured on 2026-12-28 with the seeds 0 to 99, which are 600 beds: 1
     * egg 87.7 %, 2 eggs 79.3 %, 3 eggs 75.2 %, 4 eggs 70.1 %, 5 eggs 62.1 %, 6 eggs 53.8 %, 7 eggs
     * 45.7 %, 8 eggs 34.6 %, 9 eggs 26.1 %.
     */
    @Test
    void mostEggsOfABedOfUpToFiveFindANewDirection() {
        List<Count> counts =
                IntStream.range(0, KINDS * SEEDS)
                        .parallel()
                        .mapToObj(i -> turnEachEgg(i / SEEDS, i % SEEDS))
                        .toList();
        for (int eggs = 1; eggs <= MOST_EGGS; eggs++) {
            int bed = eggs;
            int turns = counts.stream().mapToInt(count -> count.turns[bed]).sum();
            int found = counts.stream().mapToInt(count -> count.found[bed]).sum();
            double percent = 100.0 * found / turns;
            assertTrue(
                    percent >= MEASURED.get(eggs - 1) - POINTS,
                    eggs + " eggs: " + found + " of " + turns + " turns, " + percent + " %");
        }
    }

    private static Count turnEachEgg(int kind, int seed) {
        EggSpot[] filled = ArmSweepTest.handFill(kind, seed, MOST_EGGS);
        Random random = new Random(seed);
        Count count = new Count();
        for (int eggs = 1; eggs <= filled.length; eggs++) {
            EggSpot[] bed = Arrays.copyOf(filled, eggs);
            for (int egg = 0; egg < eggs; egg++) {
                EggSpot[] others = ArmSweepTest.without(bed, egg);
                ArmEvent turn = turn(bed[egg], others, random::nextFloat);
                count.turns[eggs]++;
                if (turn.turnTo() != null) {
                    count.found[eggs]++;
                    checkWay(turn, bed[egg], others);
                }
            }
        }
        return count;
    }

    /** The egg stays on its foot and is seen to turn, and nothing is cut on its way. */
    private static void checkWay(ArmEvent turn, EggSpot from, EggSpot[] others) {
        EggSpot to = turn.turnTo();
        assertEquals(from.x(), to.x());
        assertEquals(from.z(), to.z());
        assertEquals(from.shape(), to.shape());
        assertTrue(degreesBetween(from, to) >= 20, "from " + from + " to " + to);
        assertTrue(ArmClearance.fits(to, others, others.length), "no room at " + to);

        EggSpot[] way = new EggSpot[ArmClearance.MOST_EGGS];
        int steps = turn.addWay(way, 0);
        EggSpot last = from;
        for (int step = 0; step < steps; step++) {
            assertTrue(degreesBetween(last, way[step]) <= 15.001, "a long step to " + way[step]);
            assertTrue(ArmClearance.eggFits(way[step], others, others.length), "the egg is cut");
            assertTrue(ArmClearance.armFits(way[step], others, others.length), "the arm is cut");
            last = way[step];
        }
        assertEquals(to, last);
    }

    private static double degreesBetween(EggSpot a, EggSpot b) {
        double cosine = a.dirX() * b.dirX() + a.dirY() * b.dirY() + a.dirZ() * b.dirZ();
        return Math.toDegrees(Math.acos(Math.min(1, cosine)));
    }

    /** The longest way goes from one end of both ranges to the other: 120 and 55 degrees. */
    @Test
    void theLongestWayHasNineSteps() {
        EggSpot from = EggSpot.of(16, 0, ArmGeometry.PITCH_MIN, -60, EggShapes.TALL_3);
        EggSpot to = EggSpot.of(16, 0, ArmGeometry.PITCH_MAX, 60, EggShapes.TALL_3);
        assertEquals(9, ArmSolver.stepsBetween(ArmSolver.grip(from), to));
        EggSpot[] way = new EggSpot[ArmClearance.MOST_EGGS];
        assertEquals(17, turnOf(from).endingAt(to, 1).addWay(way, 8));
        assertEquals(17, ArmClearance.MOST_EGGS);
        assertEquals(3, turnOf(from).addWay(way, 3), "a turn in place has no way");
    }

    /** Every try gives the direction that the egg has, so none is another one. */
    @Test
    void anEggWithNoFreeDirectionTurnsInPlaceByEachNumberOfQuarterTurns() {
        EggSpot egg = EggSpot.of(16.5F, 0, 80, 0, EggShapes.NORMAL);
        for (int quarters = 1; quarters <= 3; quarters++) {
            ArmEvent turn = turn(egg, new EggSpot[0], sameDirection(quarters));
            assertNull(turn.turnTo());
            assertEquals(90 * quarters, turn.spinAtEnd());
        }
    }

    /** One pixel closer, the open claw would cut the other egg when its fingers are level. */
    @Test
    void anEggWithNoRoomForALevelClawGetsHalfATurn() {
        EggSpot egg = EggSpot.of(16.5F, 0, 80, 0, EggShapes.NORMAL);
        EggSpot[] clear = {EggSpot.of(16.5F, 5.5F, 80, 0, EggShapes.NORMAL)};
        EggSpot[] close = {EggSpot.of(16.5F, 4.5F, 80, 0, EggShapes.NORMAL)};
        assertTrue(ArmClearance.fits(egg, clear, 1));
        assertTrue(ArmClearance.fits(egg, close, 1));
        for (int quarters = 1; quarters <= 3; quarters++) {
            assertEquals(90 * quarters, turn(egg, clear, sameDirection(quarters)).spinAtEnd());
            assertEquals(180, turn(egg, close, sameDirection(quarters)).spinAtEnd());
        }
    }

    @Test
    void theFirstDrawThatFitsIsTheNewDirection() {
        EggSpot egg = EggSpot.of(16.5F, 0, 80, 0, EggShapes.NORMAL);
        // Too flat for the claw, then 52.5 degrees of pitch and 30 of yaw, then a quarter turn.
        float[] draws = {0, 0.5F, 0.5F, 0.75F, 0};
        int[] next = new int[1];
        ArmEvent turn = turn(egg, new EggSpot[0], () -> draws[next[0]++]);
        assertNotNull(turn.turnTo());
        assertEquals(EggSpot.of(16.5F, 0, 52.5F, 30, EggShapes.NORMAL), turn.turnTo());
        assertEquals(90, turn.spinAtEnd());
        assertEquals(draws.length, next[0]);
    }

    /** Draws the pitch of 80 and the yaw of 0 for each try, then a number of quarter turns. */
    private static DoubleSupplier sameDirection(int quarterTurns) {
        int[] drawn = new int[1];
        return () -> {
            int draw = drawn[0]++;
            if (draw == 2 * ArmClearance.RANDOM_TRIES) {
                return (quarterTurns - 0.5) / 3;
            }
            return draw % 2 == 0 ? 1 : 0.5;
        };
    }

    private static ArmEvent turn(EggSpot egg, EggSpot[] others, DoubleSupplier draws) {
        return ArmClearance.withDrawnEnd(turnOf(egg), egg, others, others.length, draws);
    }

    private static ArmEvent turnOf(EggSpot egg) {
        float degrees = EggShapes.gripDegrees(egg.shape());
        HandPose grip = ArmSolver.grip(egg);
        return new ArmEvent(ArmEvent.Kind.TURN, 0, 0, 1, HandPose.REST, grip, degrees, 0, 0);
    }
}
