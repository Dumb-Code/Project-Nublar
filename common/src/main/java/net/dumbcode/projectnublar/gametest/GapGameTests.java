package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.SweptBody;
import net.dumbcode.projectnublar.gametest.FitWalkGameTests.Adult;
import net.dumbcode.projectnublar.gametest.FitWalkGameTests.Scene;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Bodies;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Body;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests that the search and the walk have one body (F2.2): a body of exactly 1, 2 or 3 blocks
 * goes through a gap of its own width, and what a path leads over the animal walks over. As in
 * {@link FitWalkGameTests}, {@link WalkVerdict} compares the body with the blocks of the test in
 * each tick, so no answer comes from the search that is judged. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>No species is a whole number of blocks wide. The bodies of the first three tests are adults of
 * a size that makes them so: their species have no width in their files. Such a body has no room to
 * spare in its gap, so it starts in line with it.
 */
public final class GapGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The rows between the walls of an arena. */
    private static final int FIRST_ROW = 1;

    private static final int LAST_ROW = 22;

    /** The first row of each gap; the others lie at higher z. */
    private static final int GAP_ROW = 12;

    /** The column of a wall with a gap, and the last column of a wall as long as a lane. */
    private static final int WALL_X = LandPathGameTests.BANK_X;

    private static final int LANE_END_X = WALL_X + 5;

    /** No body steps over a wall up to here, and each fits under the open sky in its gap. */
    private static final int WALL_TOP_Y = FLOOR_Y + 7;

    /** The path place where a walk through a gap starts, and the one where it ends. */
    private static final int START_X = 4;

    private static final BlockPos GOAL = new BlockPos(19, FLOOR_Y, GAP_ROW);

    /** The end of the way over the three banks of {@link #buildBanks}. */
    private static final BlockPos BEHIND_BANKS = new BlockPos(34, FLOOR_Y, GAP_ROW);

    /** The room that the planner asks for round the trunk at first, in blocks. */
    private static final double TURN_ROOM = 0.2;

    /** The slowest adult needs some 430 steps for the 30 blocks. */
    private static final int MOST_STEPS = 1_000;

    private static final BlockState STONE = Blocks.STONE.defaultBlockState();

    private GapGameTests() {
        throw new AssertionError("No GapGameTests instances");
    }

    /** Returns a body of one, of two and of three whole blocks. */
    private static List<Adult> wholeBodies() {
        return List.of(
                wholeBody(EntityInit.VELOCIRAPTOR.get(), 0.67, 1.53, 1, 2.2),
                wholeBody(EntityInit.TYRANNOSAURUS_REX.get(), 1.56, 3.81, 2, 2.2),
                wholeBody(EntityInit.BRACHIOSAURUS.get(), 2.37, 5.74, 3, 1.3));
    }

    /**
     * Returns an adult whose box is exactly so many blocks wide.
     *
     * @param width the width of an adult of the base height, in blocks
     * @param height the height of its box, in blocks
     * @param walkSpeed the walk of the species, in blocks per second
     */
    private static Adult wholeBody(
            EntityType<? extends Dinosaur> type,
            double width,
            double height,
            int blocks,
            double walkSpeed) {
        // The game multiplies two floats, and not each product is a whole number.
        float size = blocks / (float) width;
        while ((float) width * size < blocks) {
            size = Math.nextUp(size);
        }
        return new Adult(type, size, blocks, height * size, walkSpeed);
    }

    /** Returns the middle of the feet of a body at the start, in line with its gap. */
    private static Vec3 startOf(Adult body) {
        return new Vec3(START_X + body.width() / 2, FLOOR_Y, GAP_ROW + body.width() / 2);
    }

    /** Sets a wall across the arena with a gap. */
    private static void buildWall(Scene scene, int lastX, int gapBlocks) {
        scene.fill(WALL_X, FLOOR_Y, FIRST_ROW, lastX, WALL_TOP_Y, GAP_ROW - 1, STONE);
        scene.fill(WALL_X, FLOOR_Y, GAP_ROW + gapBlocks, lastX, WALL_TOP_Y, LAST_ROW, STONE);
    }

    /** The search of vanilla counts one block more for such a body, and finds no path. */
    public static void itPassesAGapOfItsOwnWidth(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        for (Adult body : wholeBodies()) {
            scene.change(() -> buildWall(scene, WALL_X, (int) body.width()));
            scene.walk(body, startOf(body), GOAL);
        }
        scene.end();
    }

    /**
     * The gap is a lane 6 blocks long. Vanilla's place for such a body lies half a block beside the
     * middle of the lane, so a body that walked to it would stand at the wall.
     */
    public static void itComesToEveryPlaceOfItsPath(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        for (Adult body : wholeBodies()) {
            scene.change(() -> buildWall(scene, LANE_END_X, (int) body.width()));
            scene.walkEachPlace(body, startOf(body), GOAL);
        }
        scene.end();
    }

    /** The gap is one block narrower. In the gap of one block hangs a chain. */
    public static void aNarrowerGapGivesNoPath(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        for (Adult body : wholeBodies()) {
            int gapBlocks = Math.max(1, (int) body.width() - 1);
            scene.change(() -> {
                buildWall(scene, WALL_X, gapBlocks);
                if (body.width() == 1) {
                    scene.hangChain(WALL_X, GAP_ROW);
                }
            });
            scene.stayOut(body, startOf(body), GOAL, WALL_X);
        }
        scene.end();
    }

    /** An adult of each species goes up and down each bank. */
    public static void whatTheSearchCrossesTheStepCrosses(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        buildBanks(scene);
        Vec3 start = new Vec3(START_X + 0.5, FLOOR_Y, GAP_ROW + 0.5);
        scene.walkEach(FitWalkGameTests.adults(), start, BEHIND_BANKS);
        scene.end();
    }

    /**
     * An adult of each species stands a little beside the line of such a path. Each step of the
     * curve that the planner would take to the end of the path is free for its {@link SweptBody},
     * over all three banks. The animal itself does not walk.
     */
    public static void theSweptBodyIsFreeWhereTheSearchLeads(GameTestHelper helper) {
        buildBanks(new Scene(helper));
        GameTestSequence sequence = helper.startSequence();
        for (Body body : Bodies.ALL) {
            if (body.size() != 1) {
                continue;
            }
            for (double beside : new double[] {-0.3, 0.1, 0.2, 0.3}) {
                Vec3 start = new Vec3(body.middle(START_X), FLOOR_Y, body.middle(GAP_ROW) + beside);
                Dinosaur[] animal = new Dinosaur[1];
                sequence.thenExecute(() ->
                                animal[0] =
                                        WalkMeasureGameTests.spawn(
                                                helper, body, helper.absoluteVec(start)))
                        .thenExecuteAfter(
                                LandPathGameTests.STAND_TICKS,
                                () -> {
                                    assertCurveIsFree(helper, body, animal[0], beside);
                                    animal[0].discard();
                                });
            }
        }
        sequence.thenSucceed();
    }

    private static void assertCurveIsFree(
            GameTestHelper helper, Body body, Dinosaur animal, double beside) {
        String name = body.name() + ", " + beside + " beside the line,";
        Path path = LandPathGameTests.findPath(helper, animal, BEHIND_BANKS);
        helper.assertTrue(path.canReach(), name + " finds no way");
        BlockPos end = path.getEndNode().asBlockPos();
        CurveStep.Limits limits = WalkMeasureGameTests.limits(body, animal);
        Pose at = new Pose(animal.getX(), animal.getZ(), Math.toRadians(animal.getYRot()), 0, 0);
        CurveStep.Curve curve =
                CurveStep.curveTo(
                        at,
                        body.middle(end.getX()),
                        body.middle(end.getZ()),
                        Double.NaN,
                        WalkMeasureGameTests.Pace.WALK.speed(animal),
                        0,
                        limits,
                        false);
        helper.assertTrue(curve != null, name + " has no curve to the end of its path");
        animal.sweptBody().resetTested();
        int steps = 0;
        while (!CurveStep.isAtEnd(curve, at)) {
            Pose to = CurveStep.along(curve, at, limits);
            Vec3 place = helper.relativeVec(new Vec3(to.x(), animal.getY(), to.z()));
            helper.assertTrue(
                    SweptBody.isFree(animal, at, to, TURN_ROOM, false),
                    name + " is not free at x " + place.x + ", z " + place.z);
            helper.assertTrue(++steps <= MOST_STEPS, name + " does not come to the end");
            at = to;
        }
    }

    /**
     * Sets across the whole track a bank of slabs, a bank with stairs on both sides and a bank of
     * full blocks, so there is no way round.
     */
    private static void buildBanks(Scene scene) {
        for (int x = 9; x <= 11; x++) {
            scene.fillSlabs(x, FLOOR_Y, FIRST_ROW, LAST_ROW);
        }
        scene.fillStairs(17, FIRST_ROW, LAST_ROW, Direction.EAST);
        scene.fill(18, FLOOR_Y, FIRST_ROW, 19, FLOOR_Y, LAST_ROW, STONE);
        scene.fillStairs(20, FIRST_ROW, LAST_ROW, Direction.WEST);
        scene.fill(26, FLOOR_Y, FIRST_ROW, 28, FLOOR_Y, LAST_ROW, STONE);
    }
}
