package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the way out backward (F2.2). Run a test with {@code /test run projectnublar:<name>},
 * where the name is the method name in lower case.
 *
 * <p>The field has a strip for each species. A lane goes along x in it, with its closed end to the
 * west, and the adult in it looks to that end. It has no behaviours: the test sends it out.
 */
public final class BackOutGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;

    /** The rows of the strip of one animal. */
    private static final int STRIP_BLOCKS = WalkScenes.FIELD_BLOCKS / 6;

    /** Higher than the trunk of a Brachiosaurus, in blocks. */
    private static final int WALL_BLOCKS = 6;

    /** The column of the closed end of a lane. */
    private static final int END_X = 24;

    private static final int LANE_BLOCKS = 10;

    /** So far behind the mouth of a lane lies the goal, in blocks. */
    private static final int GOAL_BLOCKS = 14;

    /** An animal that is so near its goal is there, in blocks. */
    private static final double THERE_BLOCKS = 2;

    /** The front of an animal is so far from the end of its lane, in blocks. */
    private static final double GAP_BLOCKS = 0.3;

    /** A body that turned so far looks beside its first heading, in degrees. */
    private static final double TURNED_DEGREES = 90;

    private BackOutGameTests() {
        throw new AssertionError("No BackOutGameTests instances");
    }

    /** The adults, with the least width of a lane that has a block more than the body. */
    private enum Adult {
        TYRANNOSAURUS(3, 4),
        GALLIMIMUS(2, 2),
        BRACHIOSAURUS(4, 5),
        VELOCIRAPTOR(2, 2),
        TRICERATOPS(3, 3),
        DILOPHOSAURUS(2, 2);

        /** The rows of its narrow lane, and of the narrowest lane round whose corner it gets. */
        private final int rows;

        private final int cornerRows;

        Adult(int rows, int cornerRows) {
            this.rows = rows;
            this.cornerRows = cornerRows;
        }

        private EntityType<? extends Dinosaur> type() {
            return switch (this) {
                case TYRANNOSAURUS -> EntityInit.TYRANNOSAURUS_REX.get();
                case GALLIMIMUS -> EntityInit.GALLIMIMUS.get();
                case BRACHIOSAURUS -> EntityInit.BRACHIOSAURUS.get();
                case VELOCIRAPTOR -> EntityInit.VELOCIRAPTOR.get();
                case TRICERATOPS -> EntityInit.TRICERATOPS.get();
                case DILOPHOSAURUS -> EntityInit.DILOPHOSAURUS.get();
            };
        }
    }

    // Out of a dead end.

    /** It goes back once and out forward once, and comes to its goal. */
    public static void itBacksOutOfADeadEndOnce(GameTestHelper helper) {
        Field field = new Field(helper);
        for (Adult adult : Adult.values()) {
            field.add(new Lane(field, adult, adult.rows, LANE_BLOCKS));
        }
        field.run(Lane::assertWentOutOnce);
    }

    /** The lane is 40 blocks long: there is no limit of blocks or ticks. */
    public static void aDeadEndFortyBlocksLong(GameTestHelper helper) {
        Field field = new Field(helper);
        for (Adult adult : Adult.values()) {
            field.add(new Lane(field, adult, adult.rows, 40));
        }
        field.run(Lane::assertWentOutOnce);
    }

    /** Its smallest circle is 8 blocks wide: it has room for its turn only before the lane. */
    public static void itBacksOutOfOne3AndOne5Wide(GameTestHelper helper) {
        Field field = new Field(helper);
        field.add(new Lane(field, Adult.TRICERATOPS, 1, 3, LANE_BLOCKS));
        field.add(new Lane(field, Adult.TRICERATOPS, 3, 5, LANE_BLOCKS));
        field.run(Lane::assertWentOutOnce);
    }

    /** It stands beside one wall, and its half circle ends beside the other one. */
    public static void anAdultTriceratopsTurnsRoundInADeadEndWhereItsCircleAndTrunkFit(
            GameTestHelper helper) {
        Field field = new Field(helper);
        Lane lane = new Lane(field, Adult.TRICERATOPS, 2, 13, 20);
        lane.place(END_X + 11, lane.firstRow + 2.5);
        field.add(lane);
        field.run(Lane::assertTurnedInside);
    }

    /** The scene of one lane, and what its animal did. */
    private static final class Lane {
        private final Field field;
        private final Adult adult;
        private final int firstRow;
        private final int rows;
        private final int mouthX;
        private final Dinosaur animal;
        private final BackWatch watch;
        private BlockPos goal;

        /** How often it went over from forward to backward, or from backward to forward. */
        private int changes;

        private double lastMove;

        /** Whether it stood between its way backward and its way forward. */
        private boolean stoodInChange;

        /** The column at which it looked beside its first heading; NaN before that. */
        private double turnedAtX = Double.NaN;

        Lane(Field field, Adult adult, int rows, int blocks) {
            this(field, adult, adult.ordinal(), rows, blocks);
        }

        Lane(Field field, Adult adult, int strip, int rows, int blocks) {
            this.field = field;
            this.adult = adult;
            this.rows = rows;
            this.firstRow = strip * STRIP_BLOCKS + (STRIP_BLOCKS - rows) / 2;
            this.mouthX = END_X + 1 + blocks;
            int lastRow = this.firstRow + rows - 1;
            field.fill(END_X, END_X, this.firstRow - 1, lastRow + 1);
            field.fill(END_X, this.mouthX - 1, this.firstRow - 1, this.firstRow - 1);
            field.fill(END_X, this.mouthX - 1, lastRow + 1, lastRow + 1);
            this.goal = new BlockPos(this.mouthX + GOAL_BLOCKS, FLOOR_Y, this.firstRow + rows / 2);
            this.animal =
                    LandPathGameTests.walker(
                            field.helper,
                            adult.type(),
                            new BlockPos(END_X + 3, FLOOR_Y, this.firstRow),
                            1);
            this.place(
                    END_X + 1 + GAP_BLOCKS + this.animal.getBbWidth() / 2,
                    this.firstRow + this.rows / 2.0);
            this.watch = new BackWatch(this.animal);
        }

        /** Puts the animal at a place in its lane. It looks to the end. */
        private void place(double x, double z) {
            Vec3 at = new Vec3(x, FLOOR_Y, z);
            Vec3 place = this.field.helper.absoluteVec(at);
            this.animal.snapTo(place.x, place.y, place.z, Direction.WEST.toYRot(), 0);
            WalkScenes.face(this.animal, Direction.WEST.toYRot());
        }

        private Vec3 at() {
            return LandPathGameTests.relative(this.field.helper, this.animal);
        }

        private boolean isThere() {
            return this.at().closerThan(Vec3.atBottomCenterOf(this.goal), THERE_BLOCKS);
        }

        private void tick() {
            this.watch.tick();
            double move = this.animal.ownMoveControl().ownMove();
            if (move * this.lastMove < 0) {
                this.changes++;
            }
            this.stoodInChange |= move == 0 && this.lastMove < 0;
            this.lastMove = move;
            double turned =
                    Mth.degreesDifferenceAbs(this.animal.getYRot(), Direction.WEST.toYRot());
            if (Double.isNaN(this.turnedAtX) && turned >= TURNED_DEGREES) {
                this.turnedAtX = this.at().x;
            }
            if (!this.isThere() && this.animal.getNavigation().isDone() && this.animal.onGround()) {
                this.walkOn();
            }
        }

        private void walkOn() {
            BlockPos place = this.field.helper.absolutePos(this.goal);
            Path path = this.animal.getNavigation().createPath(place, 0);
            this.animal.getNavigation().moveTo(path, 1);
        }

        private void assertWentOutOnce() {
            GameTestHelper helper = this.field.helper;
            helper.assertValueEqual(this.watch.starts, 1, this.adult + ": its ways backward");
            helper.assertValueEqual(this.changes, 1, this.adult + ": its changes of direction");
            helper.assertFalse(this.stoodInChange, this.adult + " stood between the two");
        }

        private void assertTurnedInside() {
            GameTestHelper helper = this.field.helper;
            helper.assertValueEqual(this.watch.starts, 0, this.adult + ": its ways backward");
            helper.assertTrue(
                    this.turnedAtX < this.mouthX, this.adult + " turned at x " + this.turnedAtX);
        }
    }

    /** All lanes of a test. */
    private static final class Field {
        private final GameTestHelper helper;
        private final List<AABB> walls = new ArrayList<>();
        private final List<Lane> lanes = new ArrayList<>();

        Field(GameTestHelper helper) {
            this.helper = helper;
            WalkScenes.removeLeftoverDinosaurs(helper);
            ChunkLoadWatch.guard(helper);
        }

        void add(Lane lane) {
            this.lanes.add(lane);
        }

        /** Sets a wall on the columns and the rows, the last ones too. */
        void fill(int firstX, int lastX, int firstZ, int lastZ) {
            BlockState stone = Blocks.STONE.defaultBlockState();
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(firstX, FLOOR_Y, firstZ),
                            new BlockPos(lastX, FLOOR_Y + WALL_BLOCKS - 1, lastZ))) {
                this.helper.setBlock(pos, stone);
            }
            this.walls.add(
                    new AABB(firstX, FLOOR_Y, firstZ, lastX + 1, FLOOR_Y + WALL_BLOCKS, lastZ + 1));
        }

        /** Sends all animals out. The test ends when each is at its goal and has passed. */
        void run(Consumer<Lane> check) {
            WalkVerdict verdict = WalkVerdict.of(this.helper, this.walls);
            for (Lane lane : this.lanes) {
                verdict.watch(lane.animal);
                MoveMetrics.noStandingTurn(this.helper, lane.animal);
            }
            boolean[] goes = new boolean[1];
            this.helper.onEachTick(() -> {
                if (goes[0]) {
                    this.lanes.forEach(Lane::tick);
                }
            });
            this.helper
                    .startSequence()
                    .thenExecuteAfter(STAND_TICKS, () -> goes[0] = true)
                    .thenWaitUntil(() ->
                            this.lanes.forEach(lane ->
                                    this.helper.assertTrue(
                                            lane.isThere(),
                                            lane.adult
                                                    + " is only at "
                                                    + lane.at()
                                                    + ", its order says "
                                                    + lane.animal.orderProgress().answer())))
                    .thenExecute(() -> this.lanes.forEach(check))
                    .thenSucceed();
        }
    }
}
