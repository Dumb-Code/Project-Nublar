package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.OwnStepGameTests.Driven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Seven adults walk curves side by side on the open field, and something comes into the way of each
 * (F2.2, design, check 13): it stops before it. That the order then goes on by another way, or ends
 * with none, is in {@link WalkMeasureGameTests#afterEachInterventionItFindsAnotherWayOrHasNoWay}.
 */
public final class CurveStopGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final float EAST = Direction.EAST.toYRot();

    /** How far a goal lies beside the first heading, in blocks. */
    private static final int GOAL_ASIDE = 12;

    /** An animal is on its curve when it has turned so far, in degrees. */
    private static final double ON_CURVE = 10;

    /** The test watches each animal for so long after something came into its way. */
    private static final int WATCH_TICKS = 80;

    /** The side of a fence lies so far inside its block. */
    private static final double FENCE_INSET = 0.375;

    /** An animal that goes down a step or a pit is lower than this, in blocks. */
    private static final double DOWN = 0.1;

    private CurveStopGameTests() {
        throw new AssertionError("No CurveStopGameTests instances");
    }

    /** The whole path lies behind each of them. In open ground there is room for its circle. */
    public static void aFirstPlaceBehindItGivesNoStepBackWhereTheCircleHasRoom(
            GameTestHelper helper) {
        List<Driven> herd = OwnStepGameTests.herd(helper);
        herd.forEach(driven -> MoveMetrics.noStandingTurn(helper, driven.animal()));
        helper.onEachTick(() -> {
            for (Driven driven : herd) {
                double own = driven.animal().ownMoveControl().ownMove();
                helper.assertTrue(own >= 0, driven + " goes backward by " + own);
            }
        });
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecute(() -> herd.forEach(driven -> walkTo(helper, driven, -10, 0)))
                .thenWaitUntil(() -> {
                    for (Driven driven : herd) {
                        double west = -driven.ahead();
                        helper.assertTrue(
                                west > 8 && driven.animal().getNavigation().isDone(),
                                driven + " came only " + west + " blocks to the west");
                    }
                })
                .thenSucceed();
    }

    /** Three fences high, so that none jumps over it, as near as the animal can still stop. */
    public static void aFenceAcrossTheCurveStopsItBeforeTheFence(GameTestHelper helper) {
        stopsBefore(
                helper,
                (driven, first) ->
                        driven.fill(first, first, FLOOR_Y, FLOOR_Y + 2, Blocks.OAK_FENCE),
                (driven, first) -> {
                    double nose = driven.ahead() + driven.animal().getBbWidth() / 2 + 0.5;
                    helper.assertTrue(
                            !driven.animal().horizontalCollision && nose < first + FENCE_INSET,
                            driven + " touches the fence " + first + " ahead, at " + nose);
                });
    }

    /** A pit too wide and too deep for each, as near as the animal can still stop. */
    public static void theFloorTakenAwayStopsItBeforeTheEdge(GameTestHelper helper) {
        stopsBefore(
                helper,
                (driven, first) ->
                        driven.fill(first, first + 5, FLOOR_Y - 5, FLOOR_Y - 1, Blocks.AIR),
                (driven, first) -> {
                    double down = driven.start().y - driven.animal().getY();
                    helper.assertTrue(down < DOWN, driven + " is " + down + " blocks down");
                });
    }

    /**
     * Each walks along a wall, and a push takes it aside toward the wall. When the push is used up
     * it is at another place than its curve: its own steps lead it on, and none into the wall.
     */
    public static void pushedOffItsCurveItTakesNoStepIntoTheWall(GameTestHelper helper) {
        List<Driven> herd = OwnStepGameTests.herd(helper);
        for (Driven driven : herd) {
            int aside = Mth.ceil(driven.animal().getBbWidth() / 2 + 0.5);
            driven.fillBeside(aside, FLOOR_Y, FLOOR_Y + 3, Blocks.STONE);
        }
        // What moved each from outside one tick ago; null before the push.
        Vec3[] outside = new Vec3[herd.size()];
        helper.onEachTick(() -> {
            for (int i = 0; i < herd.size(); i++) {
                if (outside[i] == null) {
                    continue;
                }
                Dinosaur animal = herd.get(i).animal();
                boolean isPushed = outside[i].horizontalDistance() > 0;
                outside[i] = animal.getDeltaMovement();
                helper.assertTrue(
                        isPushed || !animal.horizontalCollision,
                        herd.get(i) + " walks into the wall");
            }
        });
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecute(() -> herd.forEach(driven -> walkTo(helper, driven, 14, -3)))
                .thenIdle(15)
                .thenExecute(() -> {
                    for (int i = 0; i < herd.size(); i++) {
                        Dinosaur animal = herd.get(i).animal();
                        animal.push(0, 0, 0.5);
                        outside[i] = animal.getDeltaMovement();
                    }
                })
                .thenWaitUntil(() -> {
                    for (Driven driven : herd) {
                        helper.assertTrue(
                                driven.ahead() > 12 && driven.animal().getNavigation().isDone(),
                                driven + " came only " + driven.ahead() + " blocks ahead");
                    }
                })
                .thenSucceed();
    }

    /** What happens to an animal, or what the test asks of it then. */
    @FunctionalInterface
    private interface Step {
        /**
         * Does it.
         *
         * @param driven the animal
         * @param firstAhead the first column that it does not reach when it brakes at once, from
         *     its start
         */
        void accept(Driven driven, int firstAhead);
    }

    /** Lets something happen to each animal on its curve. It stops, and the check always holds. */
    private static void stopsBefore(GameTestHelper helper, Step happens, Step check) {
        List<Curve> curves =
                OwnStepGameTests.herd(helper).stream()
                        .map(driven -> new Curve(helper, driven, happens, check))
                        .toList();
        helper.onEachTick(() -> curves.forEach(Curve::tick));
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecute(
                        () -> curves.forEach(curve -> walkTo(helper, curve.driven, 12, GOAL_ASIDE)))
                .thenWaitUntil(() -> curves.forEach(Curve::assertIsOver))
                .thenSucceed();
    }

    /** One animal on its curve. */
    private static final class Curve {
        private final GameTestHelper helper;
        private final Driven driven;
        private final Step happens;
        private final Step check;

        /** Where the thing in its way begins; null until it is there. */
        private @Nullable Integer firstAhead;

        private int ticks;
        private boolean hasStopped;

        Curve(GameTestHelper helper, Driven driven, Step happens, Step check) {
            this.helper = helper;
            this.driven = driven;
            this.happens = happens;
            this.check = check;
        }

        void tick() {
            Dinosaur animal = this.driven.animal();
            if (this.firstAhead == null) {
                if (Mth.degreesDifferenceAbs(animal.getYRot(), EAST) >= ON_CURVE) {
                    double nose = this.driven.ahead() + animal.getBbWidth() / 2 + 0.5;
                    this.firstAhead = Mth.ceil(nose + PathWalkGameTests.restBlocks(animal));
                    this.happens.accept(this.driven, this.firstAhead);
                }
                return;
            }
            if (this.ticks++ < WATCH_TICKS) {
                this.check.accept(this.driven, this.firstAhead);
                this.hasStopped |= animal.ownMoveControl().pose().speed() == 0;
            }
        }

        void assertIsOver() {
            this.helper.assertTrue(this.ticks >= WATCH_TICKS, this.driven + " is on its way");
            this.helper.assertTrue(this.hasStopped, this.driven + " never stopped");
        }
    }

    private static void walkTo(GameTestHelper helper, Driven driven, int ahead, int aside) {
        BlockPos goal = BlockPos.containing(driven.start().add(ahead, 0, aside));
        Path path = driven.animal().getNavigation().createPath(goal, 0);
        helper.assertTrue(path != null && path.canReach(), driven + " finds no path");
        driven.animal().getNavigation().moveTo(path, 1);
    }
}
