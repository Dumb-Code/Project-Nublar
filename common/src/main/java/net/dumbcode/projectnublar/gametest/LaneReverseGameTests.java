package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * GameTest of two animals that back out of a lane too narrow for a turn (F2.2). Run it with {@code
 * /test run projectnublar:<name>}, where the name is the method name in lower case. {@link
 * BackOutGameTests} has the tests of one animal that backs out.
 */
public final class LaneReverseGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;

    /** Higher than the head of a Triceratops, in blocks. */
    private static final int WALL_HEIGHT = 4;

    private LaneReverseGameTests() {
        throw new AssertionError("No LaneReverseGameTests instances");
    }

    /**
     * Two adults stand one behind the other in a lane 3 wide with a closed end, and both want to go
     * out behind them. Neither has room to turn. The front one starts a little earlier, so it comes
     * to the back of the other one. It waits there and does not turn between the walls: its trunk
     * never lies in one.
     */
    public static void
            theFrontOneOfTwoThatBackOutOfALaneWaitsForTheOneBehindItAndDoesNotTurnInTheLane(
                    GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int lastX = 12;
        int row = 14;
        AABB end = wall(helper, 2, 2, row - 1, row + 1);
        AABB north = wall(helper, 2, lastX, row - 2, row - 2);
        AABB south = wall(helper, 2, lastX, row + 2, row + 2);
        List<AABB> walls = List.of(end, north, south);
        WalkVerdict verdict = WalkVerdict.of(helper, walls);
        Dinosaur front = backer(helper, 5.2, row + 0.5);
        Dinosaur rear = backer(helper, 6.8, row + 0.5);
        verdict.watch(front);
        verdict.watch(rear);
        BlockPos goal = new BlockPos(19, FLOOR_Y, row);
        boolean[] goes = new boolean[2];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (goes[0]) {
                walkOn(helper, front, goal);
                assertHoldsNoTrunk(helper, front, walls);
            }
            if (goes[1]) {
                walkOn(helper, rear, goal);
                assertHoldsNoTrunk(helper, rear, walls);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> goes[0] = true)
                .thenExecuteAfter(10, () -> goes[1] = true)
                .thenWaitUntil(() -> {
                    double x =
                            Math.min(
                                    LandPathGameTests.relative(helper, front).x,
                                    LandPathGameTests.relative(helper, rear).x);
                    helper.assertTrue(x > lastX + 3, "one of them is only at x " + x);
                })
                .thenExecute(() -> {
                    front.discard();
                    rear.discard();
                })
                .thenSucceed();
    }

    /** An adult Triceratops with no behaviours that looks to the west. */
    private static Dinosaur backer(GameTestHelper helper, double x, double z) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), LandPathGameTests.START, 1);
        Vec3 place = helper.absoluteVec(new Vec3(x, FLOOR_Y, z));
        animal.snapTo(place.x, place.y, place.z, 90, 0);
        animal.setYBodyRot(90);
        animal.setYHeadRot(90);
        return animal;
    }

    /** Sends an animal to its goal again when its walk ended. */
    private static void walkOn(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        boolean isThere = LandPathGameTests.relative(helper, animal).x > goal.getX() - 1;
        if (!isThere && animal.getNavigation().isDone() && animal.onGround()) {
            LandPathGameTests.findPath(helper, animal, goal);
        }
    }

    /**
     * Fails when the trunk of an adult Triceratops lies in a wall, by the numbers of its species
     * file: two boxes, 1.67 wide. It may touch a corner of the lane while it turns outside.
     */
    private static void assertHoldsNoTrunk(
            GameTestHelper helper, Dinosaur animal, List<AABB> walls) {
        double half = 0.835 - 0.15;
        Vec3 feet = helper.relativeVec(animal.position());
        Vec3 ahead = Vec3.directionFromRotation(0, animal.yBodyRot);
        for (double blocks : new double[] {1.17, -0.51}) {
            Vec3 middle = feet.add(ahead.scale(blocks));
            AABB trunk =
                    new AABB(
                            middle.x - half,
                            feet.y + 0.9,
                            middle.z - half,
                            middle.x + half,
                            feet.y + 2.81,
                            middle.z + half);
            for (AABB wall : walls) {
                helper.assertFalse(
                        trunk.intersects(wall),
                        "a trunk is in a wall at " + feet + ", body yaw " + animal.yBodyRot);
            }
        }
    }

    /** Sets stone on the columns and the rows, the last ones too, and returns its box. */
    private static AABB wall(GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(firstX, FLOOR_Y, firstZ),
                        new BlockPos(lastX, FLOOR_Y + WALL_HEIGHT - 1, lastZ))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        return new AABB(firstX, FLOOR_Y, firstZ, lastX + 1, FLOOR_Y + WALL_HEIGHT, lastZ + 1);
    }
}
