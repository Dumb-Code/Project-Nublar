package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the places that an animal enters lined up (F2.2, rule 4): gates, doors, take-offs,
 * the edge of deep water, and gaps in walls. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>In most scenes a wall goes across the arena with one opening in it. The animal comes along a
 * lane beside the wall, so the opening lies right after a bend.
 */
public final class PassPointGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;
    private static final float EAST = Direction.EAST.toYRot();
    private static final float WEST = Direction.WEST.toYRot();
    private static final float NORTH = Direction.NORTH.toYRot();

    /** The wall with the opening, and the other side of the lane before it. */
    private static final int WALL_X = 12;

    private static final int LANE_X = 5;
    private static final int WALL_HEIGHT = 4;

    /** The row of the opening. */
    private static final int ROW = 14;

    private static final double MIDDLE_Z = ROW + 0.5;

    private static final Vec3 IN_LANE = new Vec3(8.5, FLOOR_Y, 4.5);
    private static final BlockPos BEHIND = new BlockPos(18, FLOOR_Y, ROW);

    /** An animal is on its line within this, in blocks and degrees (task W7). */
    private static final double LINE_BLOCKS = 0.25;

    private static final double LINE_DEGREES = 3;

    /** The walk of a player, in blocks per tick. */
    private static final double PLAYER_STEP = 0.2;

    /** A player who leads an animal waits for it when it is farther behind than this, in blocks. */
    private static final double LEAD_BLOCKS = 6;

    /** So long a take-off is refused after a jump that failed. */
    private static final int REFUSED_TICKS = 100;

    /** The test sees the refusal, and the end of it, at most so many ticks later. */
    private static final int SEEN_TICKS = 5;

    private PassPointGameTests() {
        throw new AssertionError("No PassPointGameTests instances");
    }

    // Openings right after a bend.

    public static void aGateRightAfterABendIsPassedInTheMiddle(GameTestHelper helper) {
        placeLane(helper);
        placeGate(helper);
        entersLinedUp(helper, EntityInit.GALLIMIMUS.get(), MIDDLE_Z);
    }

    /** The panel of the open door stands on the north side, and the free part beside it. */
    public static void aDoorRightAfterABend(GameTestHelper helper) {
        placeLane(helper);
        BlockState lower =
                Blocks.OAK_DOOR
                        .defaultBlockState()
                        .setValue(DoorBlock.FACING, Direction.EAST)
                        .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                        .setValue(DoorBlock.OPEN, true);
        setInOpening(helper, 0, lower);
        setInOpening(helper, 1, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        entersLinedUp(helper, EntityInit.VELOCIRAPTOR.get(), ROW + 19.0 / 32.0);
    }

    public static void aTakeOffRightAfterABend(GameTestHelper helper) {
        placeLane(helper);
        setInOpening(helper, 0, Blocks.OAK_FENCE.defaultBlockState());
        entersLinedUp(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE_Z);
    }

    /** A channel of deep water lies across the arena, right behind the end of the lane. */
    public static void theWatersEdgeRightAfterABend(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper, LANE_X, 1, 22);
        fillWall(helper, WALL_X, 1, ROW - 3);
        WaterPathGameTests.fillWater(helper, WALL_X, WALL_X + 2, ROW - 2, 22, 3);
        Dinosaur animal = place(helper, EntityInit.VELOCIRAPTOR.get(), IN_LANE, Direction.SOUTH);
        Crossing crossing = new Crossing(helper, animal, WALL_X, 0, Double.NaN);
        MoveMetrics.noStandingTurn(helper, animal);
        walkBehind(helper, animal).thenExecute(crossing::assertPassed).thenSucceed();
    }

    /** Brings an animal through the lane and the opening, on the middle line of that. */
    private static void entersLinedUp(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double middle) {
        Dinosaur animal = place(helper, type, IN_LANE, Direction.SOUTH);
        Crossing crossing = new Crossing(helper, animal, WALL_X, 1, middle);
        MoveMetrics.noStandingTurn(helper, animal);
        walkBehind(helper, animal).thenExecute(crossing::assertPassed).thenSucceed();
    }

    /** The lane is 2 blocks wide, so the Gallimimus has no room to turn to the gate beside it. */
    public static void aGateThatItCannotLineUpWithIsNotEntered(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper, WALL_X, 1, 22);
        fillWall(helper, WALL_X - 3, 1, 22);
        placeGate(helper);
        Vec3 start = new Vec3(WALL_X - 1, FLOOR_Y, IN_LANE.z);
        Dinosaur animal = place(helper, EntityInit.GALLIMIMUS.get(), start, Direction.SOUTH);
        MoveMetrics.noStandingTurn(helper, animal);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS, () -> LandPathGameTests.findPath(helper, animal, BEHIND))
                .thenWaitUntil(() -> {
                    double z = LandPathGameTests.relative(helper, animal).z;
                    helper.assertTrue(z > ROW - 3, "it came only to z " + z);
                })
                .thenExecuteFor(
                        200,
                        () -> {
                            double x = LandPathGameTests.relative(helper, animal).x;
                            helper.assertTrue(x < WALL_X, "it is in the gate, at x " + x);
                            helper.assertFalse(
                                    animal.horizontalCollision, "it runs against a post");
                        })
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /** No block update tells of the gate, so vanilla plans no new path. */
    public static void aGateThatClosesStopsItBeforeTheGate(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper, WALL_X, 1, 22);
        placeGate(helper);
        Dinosaur animal = placeBefore(helper, EntityInit.GALLIMIMUS.get(), MIDDLE_Z);
        MoveMetrics.noStandingTurn(helper, animal);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS, () -> LandPathGameTests.findPath(helper, animal, BEHIND))
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, animal).x;
                    helper.assertTrue(x > WALL_X - 1.5, "it is only at x " + x);
                })
                .thenExecute(() -> setInOpening(helper, 0, gate(false)))
                .thenExecuteFor(
                        60,
                        () -> {
                            double x = LandPathGameTests.relative(helper, animal).x;
                            helper.assertTrue(x < WALL_X, "it is in the gate, at x " + x);
                            helper.assertFalse(animal.horizontalCollision, "it touches the gate");
                        })
                .thenExecute(() -> {
                    double speed = animal.ownMoveControl().pose().speed();
                    helper.assertTrue(speed == 0, "it still walks at " + speed);
                    animal.discard();
                })
                .thenSucceed();
    }

    /** It comes at a slant, and on its way to the gate it stops twice and gets its path again. */
    public static void aPathTakenUpAgainDoesNotSkipTheGate(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper, WALL_X, 1, 22);
        placeGate(helper);
        Dinosaur animal = placeBefore(helper, EntityInit.GALLIMIMUS.get(), ROW - 4);
        Crossing crossing = new Crossing(helper, animal, WALL_X, 1, MIDDLE_Z);
        MoveMetrics.noStandingTurn(helper, animal);
        double[] stops = {6.5, 8.5, Double.POSITIVE_INFINITY};
        int[] next = {0};
        helper.onEachTick(() -> {
            Path path = animal.getNavigation().getPath();
            double x = LandPathGameTests.relative(helper, animal).x;
            if (path != null && !path.isDone() && x > stops[next[0]]) {
                next[0]++;
                animal.getNavigation().stop();
                animal.getNavigation().moveTo(path, 1);
            }
        });
        walkBehind(helper, animal).thenExecute(crossing::assertPassed).thenSucceed();
    }

    // Gaps.

    /**
     * Long walls stand on open ground, and each has gaps 3 blocks wide. A large animal comes to one
     * from 12 blocks before it, from 5 places beside each other, and faces 45 degrees off to one
     * side or the other. It goes backward at most once.
     */
    public static void aGapThreeWideInALongWallIsPassedFromASlantWithAtMostOneWayBack(
            GameTestHelper helper) {
        List<GapWalk> walks = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : largeSpecies()) {
            for (int beside = -8; beside <= 8; beside += 4) {
                walks.add(new GapWalk(helper, type, 12, beside, EAST - 45));
                walks.add(new GapWalk(helper, type, 12, beside, EAST + 45));
            }
        }
        walkThroughGaps(helper, 3, walks);
    }

    /**
     * As {@link #aGapThreeWideInALongWallIsPassedFromASlantWithAtMostOneWayBack}, from 8 blocks
     * before the wall and from 22: from there the gap comes into sight on the way. The animal faces
     * away from the wall, or along it to the gap or away from that.
     */
    public static void aGapThreeWideIsPassedFromAStartThatFacesAwayOrAlongTheWall(
            GameTestHelper helper) {
        List<GapWalk> walks = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : largeSpecies()) {
            walks.add(new GapWalk(helper, type, 8, 0, WEST));
            walks.add(new GapWalk(helper, type, 8, -12, NORTH));
            walks.add(new GapWalk(helper, type, 8, 6, NORTH));
            walks.add(new GapWalk(helper, type, 22, 0, NORTH));
            walks.add(new GapWalk(helper, type, 22, 8, WEST));
            walks.add(new GapWalk(helper, type, 22, -8, EAST + 30));
        }
        walkThroughGaps(helper, 3, walks);
    }

    /**
     * The gaps are as wide as the blocks of a Triceratops, and it comes from 18 blocks before the
     * wall: the gap comes into sight when the plan is made already, and a start that faces along
     * the wall needs the long way round.
     */
    public static void aTriceratopsFromAfarPassesAGapAsWideAsItselfWithAtMostOneWayBack(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<GapWalk> walks =
                List.of(
                        new GapWalk(helper, type, 18, -8, EAST - 30),
                        new GapWalk(helper, type, 18, 8, EAST + 71),
                        new GapWalk(helper, type, 18, -12, NORTH + 7),
                        new GapWalk(helper, type, 18, 10, EAST + 29));
        walkThroughGaps(helper, 2, walks);
    }

    /**
     * A player leads a Brachiosaurus on a lead through three open fence gates side by side: its
     * trunk is 2.8 blocks wide. The player goes straight through the middle one, and waits for the
     * animal.
     */
    public static void aBrachiosaurusOnALeadComesThroughAnOpenGateOfItsWidth(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int wall = 22;
        fillWall(helper, wall, 5, 28);
        fillWall(helper, wall, 32, 55);
        for (int row = 29; row <= 31; row++) {
            helper.setBlock(new BlockPos(wall, FLOOR_Y, row), gate(true));
        }
        Vec3 start = new Vec3(6, FLOOR_Y, 30.5);
        Dinosaur animal = place(helper, EntityInit.BRACHIOSAURUS.get(), start, Direction.EAST);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(start.add(4, 0, 0)));
        helper.getLevel().addFreshEntity(player);
        TestCleanup.atEnd(helper, player::discard);
        helper.onEachTick(() -> {
            double x = helper.relativeVec(player.position()).x;
            if (animal.isLeashed() && x < wall + 14 && player.distanceTo(animal) < LEAD_BLOCKS) {
                player.setPos(helper.absoluteVec(new Vec3(x + PLAYER_STEP, FLOOR_Y, start.z)));
            }
        });
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> animal.setLeashedTo(player, true))
                .thenWaitUntil(() -> {
                    Vec3 at = helper.relativeVec(animal.position());
                    helper.assertTrue(at.x > wall + 4, "it is only at " + at);
                })
                .thenExecute(() -> helper.assertTrue(animal.isLeashed(), "its lead snapped"))
                .thenSucceed();
    }

    private static List<EntityType<? extends Dinosaur>> largeSpecies() {
        return List.of(
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.TRICERATOPS.get(),
                EntityInit.BRACHIOSAURUS.get());
    }

    /** Builds the walls with their gaps, and lets one animal go through each of them at a time. */
    private static void walkThroughGaps(GameTestHelper helper, int wide, List<GapWalk> walks) {
        for (int wall : GapWalk.WALLS) {
            fillWall(helper, wall, 1, 110);
            for (int gap : GapWalk.GAPS) {
                int first = GapWalk.firstRow(gap, wide);
                for (int row = first; row < first + wide; row++) {
                    for (int up = 0; up < WALL_HEIGHT; up++) {
                        helper.setBlock(new BlockPos(wall, FLOOR_Y + up, row), Blocks.AIR);
                    }
                }
            }
        }
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        int gaps = GapWalk.WALLS.length * GapWalk.GAPS.length;
        for (int first = 0; first < walks.size(); first += gaps) {
            List<GapWalk> together = walks.subList(first, Math.min(first + gaps, walks.size()));
            sequence.thenExecute(
                            () -> {
                                for (int i = 0; i < together.size(); i++) {
                                    together.get(i).place(i, wide);
                                }
                            })
                    .thenExecuteAfter(STAND_TICKS, () -> together.forEach(GapWalk::start))
                    .thenWaitUntil(() -> together.forEach(GapWalk::assertBehind))
                    .thenExecute(() -> together.forEach(GapWalk::end));
        }
        sequence.thenSucceed();
    }

    /** One walk of a large animal through a gap. */
    private static final class GapWalk {
        static final int[] WALLS = {30, 84};
        static final int[] GAPS = {22, 56, 90};

        /** An animal that stands longer than this on its way stalls, as in PathWalkGameTests. */
        private static final int MOST_STAND_TICKS = 80;

        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private final int before;
        private final int beside;
        private final float yaw;
        private @Nullable Dinosaur animal;
        private int wall;
        private int gap;
        private double lastWay;
        private int waysBack;
        private int standTicks;

        /**
         * One walk.
         *
         * @param before the way from its start to the wall, in blocks
         * @param beside how far its start lies beside the middle of the gap, in blocks
         * @param yaw where it faces at its start
         */
        GapWalk(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int before,
                int beside,
                float yaw) {
            this.helper = helper;
            this.type = type;
            this.before = before;
            this.beside = beside;
            this.yaw = yaw;
            helper.onEachTick(this::tick);
        }

        /** Returns the first row of a gap so many blocks wide. */
        static int firstRow(int gap, int wide) {
            return gap - (wide - 1) / 2;
        }

        void place(int index, int wide) {
            this.wall = WALLS[index / GAPS.length];
            this.gap = GAPS[index % GAPS.length];
            double z = firstRow(this.gap, wide) + wide / 2.0 + this.beside;
            this.animal =
                    PassPointGameTests.place(
                            this.helper,
                            this.type,
                            new Vec3(this.wall - this.before, FLOOR_Y, z),
                            this.yaw);
        }

        void start() {
            BlockPos goal = new BlockPos(this.wall + 10, FLOOR_Y, this.gap);
            LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.standTicks = 0;
        }

        private void tick() {
            if (this.animal == null) {
                return;
            }
            double way = this.animal.ownMoveControl().ownMove();
            if (way == 0) {
                this.standTicks += this.relative().x < this.wall ? 1 : 0;
                this.helper.assertTrue(
                        this.standTicks <= MOST_STAND_TICKS,
                        this + " stands, at " + this.relative());
                return;
            }
            this.standTicks = 0;
            if (way < 0 && this.lastWay >= 0) {
                this.waysBack++;
                this.helper.assertTrue(
                        this.waysBack <= 1, this + " goes backward again, at " + this.relative());
            }
            this.lastWay = way;
        }

        private Vec3 relative() {
            return LandPathGameTests.relative(this.helper, this.animal);
        }

        void assertBehind() {
            this.helper.assertFalse(
                    this.animal.getNavigation().isDone() && this.relative().x < this.wall,
                    this + " ended its walk at " + this.relative());
            this.helper.assertTrue(
                    this.relative().x > this.wall + 1 + Trunk.reach(this.animal),
                    this + " is only at " + this.relative());
        }

        void end() {
            this.animal.discard();
            this.animal = null;
        }

        @Override
        public String toString() {
            return this.type.toShortString()
                    + (", " + this.before + " before, " + this.beside + " beside, yaw " + this.yaw);
        }
    }

    // Jumps.

    /** It comes to a long fence at a slant. */
    public static void inTheTickOfTheLaunchItFacesItsFlightAndNoTickOfTheFlightTurnsIt(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        LandPathGameTests.fillLine(helper, WALL_X, FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState());
        Dinosaur animal = placeBefore(helper, EntityInit.VELOCIRAPTOR.get(), ROW - 8);
        MoveMetrics.noStandingTurn(helper, animal);
        float[] flightYaw = {Float.NaN};
        helper.onEachTick(() -> {
            if (!isJumping(animal)) {
                return;
            }
            float yaw = animal.getYRot();
            if (Float.isNaN(flightYaw[0])) {
                flightYaw[0] = yaw;
                assertAlong(helper, animal, "in the tick of the launch");
            }
            helper.assertValueEqual(yaw, flightYaw[0], "the yaw in the flight");
        });
        walkBehind(helper, animal)
                .thenExecute(() -> helper.assertFalse(Float.isNaN(flightYaw[0]), "it made no jump"))
                .thenSucceed();
    }

    /**
     * There are two places to jump from, and the jump fails at each. The nearer one opens again
     * first. The animal then stands, and asks for a path in each tick.
     */
    public static void twoFailedTakeOffsEachOpenAfterTheirOwn100Ticks(GameTestHelper helper) {
        TakeOffs takeOffs = new TakeOffs(helper, List.of(ROW, ROW - 6));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> takeOffs.failAt(0))
                .thenWaitUntil(() -> takeOffs.assertFailed(1))
                .thenIdle(40)
                .thenExecute(() -> takeOffs.failAt(1))
                .thenWaitUntil(() -> takeOffs.assertFailed(2))
                .thenWaitUntil(() -> takeOffs.assertOpen(0))
                .thenExecute(() -> {
                    takeOffs.assertOpenedInTime(0);
                    takeOffs.shut(0);
                })
                .thenIdle(STAND_TICKS)
                .thenWaitUntil(() -> takeOffs.assertOpen(1))
                .thenExecute(() -> takeOffs.assertOpenedInTime(1))
                .thenExecute(takeOffs::end)
                .thenSucceed();
    }

    /** All nine jumps fail within the time for which the first place is refused. */
    public static void aNinthFailedTakeOffDoesNotReopenTheFirst(GameTestHelper helper) {
        TakeOffs takeOffs = new TakeOffs(helper, List.of(3, 5, 7, 9, 11, 13, 15, 17, 19));
        GameTestSequence sequence = helper.startSequence();
        sequence.thenIdle(STAND_TICKS);
        for (int i = 0; i < 9; i++) {
            int place = i;
            sequence.thenExecute(() -> takeOffs.failAt(place))
                    .thenWaitUntil(() -> takeOffs.assertFailed(place + 1));
        }
        sequence.thenExecute(
                        () -> {
                            helper.assertTrue(
                                    takeOffs.ticksSince(0) < REFUSED_TICKS - SEEN_TICKS,
                                    "the nine jumps took " + takeOffs.ticksSince(0) + " ticks");
                            for (int i = 1; i < 9; i++) {
                                takeOffs.shut(i);
                            }
                        })
                .thenWaitUntil(() -> takeOffs.assertOpen(0))
                .thenExecute(() -> takeOffs.assertOpenedInTime(0))
                .thenExecute(takeOffs::end)
                .thenSucceed();
    }

    /**
     * A fence stands beside a lane 2 blocks wide, in which the animal has no room to turn to it.
     * That closes only the way along the lane. Set down before the fence with its face to it, the
     * animal finds its jump at once.
     */
    public static void aTakeOffThatItCannotLineUpWithStaysOpenFromTheFront(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper, WALL_X, 1, 22);
        fillWall(helper, WALL_X - 3, 1, 22);
        for (int up = 0; up < WALL_HEIGHT; up++) {
            Block block = up == 0 ? Blocks.OAK_FENCE : Blocks.AIR;
            setInOpening(helper, up, block.defaultBlockState());
        }
        Vec3 start = new Vec3(WALL_X - 1, FLOOR_Y, IN_LANE.z);
        Dinosaur animal = place(helper, EntityInit.VELOCIRAPTOR.get(), start, Direction.SOUTH);
        int[] stood = new int[1];
        helper.onEachTick(() -> {
            boolean isAtFence = LandPathGameTests.relative(helper, animal).z > ROW - 3;
            boolean stands = isAtFence && animal.ownMoveControl().ownMove() == 0;
            stood[0] = stands ? stood[0] + 1 : 0;
        });
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            Path path = LandPathGameTests.findPath(helper, animal, BEHIND);
                            helper.assertTrue(path.canReach(), "no way over the fence");
                        })
                .thenWaitUntil(
                        () -> helper.assertTrue(stood[0] > SEEN_TICKS, "it does not stand there"))
                .thenExecute(() -> {
                    Vec3 front = new Vec3(WALL_X - 1, FLOOR_Y, MIDDLE_Z);
                    animal.setPos(helper.absoluteVec(front));
                    WalkScenes.face(animal, EAST);
                    animal.getNavigation().stop();
                    Path path = animal.getNavigation().createPath(helper.absolutePos(BEHIND), 0);
                    helper.assertTrue(
                            path != null && path.canReach(), "the jump is refused from here too");
                })
                .thenSucceed();
    }

    /** A wall with some places to jump over it, and an animal whose jumps all fail. */
    private static final class TakeOffs {
        private final GameTestHelper helper;
        private final List<Integer> rows;
        private final Dinosaur animal;
        private final List<Long> failed = new ArrayList<>();
        private int now = -1;
        private boolean isStopped;
        private @Nullable Path order;

        TakeOffs(GameTestHelper helper, List<Integer> rows) {
            this.helper = helper;
            this.rows = rows;
            WalkScenes.removeLeftoverDinosaurs(helper);
            fillWall(helper, WALL_X, 1, 22);
            for (int row : rows) {
                for (int up = 0; up < WALL_HEIGHT; up++) {
                    Block block = up == 0 ? Blocks.OAK_FENCE : Blocks.AIR;
                    helper.setBlock(new BlockPos(WALL_X, FLOOR_Y + up, row), block);
                }
            }
            this.animal = placeBefore(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE_Z);
            helper.onEachTick(this::tick);
        }

        /** Puts the animal before a place and sends it over. */
        void failAt(int place) {
            this.now = place;
            int row = this.rows.get(place);
            this.putBefore(row);
            BlockPos behind = new BlockPos(WALL_X + 4, FLOOR_Y, row);
            this.order = LandPathGameTests.findPath(this.helper, this.animal, behind);
        }

        private void putBefore(int row) {
            Vec3 place = new Vec3(WALL_X - 1, FLOOR_Y, row + 0.5);
            this.animal.setPos(this.helper.absoluteVec(place));
            this.animal.setDeltaMovement(Vec3.ZERO);
        }

        /** Stops each jump right after its launch. The animal then gives up its path. */
        private void tick() {
            if (this.now < 0) {
                return;
            }
            if (isJumping(this.animal)) {
                this.animal.ownMoveControl().end(MoveOperation.JUMP);
                this.putBefore(this.rows.get(this.now));
                this.isStopped = true;
            } else if (this.isStopped && this.animal.getNavigation().getPath() != this.order) {
                this.animal.getNavigation().stop();
                this.isStopped = false;
                this.now = -1;
                this.failed.add(this.helper.getTick());
            }
        }

        void assertFailed(int count) {
            this.helper.assertValueEqual(this.failed.size(), count, "the jumps that failed");
        }

        long ticksSince(int place) {
            return this.helper.getTick() - this.failed.get(place);
        }

        /** Whether the animal finds a way over the wall at a place now. */
        void assertOpen(int place) {
            this.animal.getNavigation().stop();
            int row = this.rows.get(place);
            BlockPos goal = this.helper.absolutePos(new BlockPos(WALL_X + 4, FLOOR_Y, row));
            Path path = this.animal.getNavigation().createPath(goal, 0);
            this.helper.assertTrue(
                    path != null && path.canReach(), "the place in row " + row + " is refused");
        }

        void assertOpenedInTime(int place) {
            long ticks = this.ticksSince(place);
            this.helper.assertTrue(
                    Math.abs(ticks - REFUSED_TICKS) <= SEEN_TICKS,
                    "place " + place + " opened after " + ticks + " ticks");
        }

        void shut(int place) {
            for (int up = 0; up < WALL_HEIGHT; up++) {
                BlockPos column = new BlockPos(WALL_X, FLOOR_Y + up, this.rows.get(place));
                this.helper.setBlock(column, Blocks.STONE);
            }
        }

        void end() {
            this.animal.discard();
        }
    }

    // The scene.

    private static void fillWall(GameTestHelper helper, int x, int firstRow, int lastRow) {
        for (int row = firstRow; row <= lastRow; row++) {
            for (int up = 0; up < WALL_HEIGHT; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, row), Blocks.STONE);
            }
        }
    }

    /** Sets a lane 6 blocks wide. On its east side is an opening, a block wide. */
    private static void placeLane(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper, LANE_X, 1, 22);
        fillWall(helper, WALL_X, 1, 22);
        for (int up = 0; up < WALL_HEIGHT; up++) {
            setInOpening(helper, up, Blocks.AIR.defaultBlockState());
        }
    }

    private static void setInOpening(GameTestHelper helper, int up, BlockState state) {
        BlockPos place = helper.absolutePos(new BlockPos(WALL_X, FLOOR_Y + up, ROW));
        helper.getLevel().setBlock(place, state, Block.UPDATE_KNOWN_SHAPE);
    }

    /** Sets an open gate in the wall, and a beam over it: no animal jumps the closed one. */
    private static void placeGate(GameTestHelper helper) {
        setInOpening(helper, 0, gate(true));
        for (int up = 1; up < WALL_HEIGHT; up++) {
            setInOpening(helper, up, Blocks.AIR.defaultBlockState());
        }
        // The beam is above the arena, which vanilla does not clear.
        TestCleanup.atEnd(
                helper, () -> setInOpening(helper, WALL_HEIGHT, Blocks.AIR.defaultBlockState()));
        setInOpening(helper, WALL_HEIGHT, Blocks.STONE.defaultBlockState());
    }

    private static BlockState gate(boolean isOpen) {
        return Blocks.OAK_FENCE_GATE
                .defaultBlockState()
                .setValue(FenceGateBlock.FACING, Direction.EAST)
                .setValue(FenceGateBlock.OPEN, isOpen);
    }

    private static Dinosaur placeBefore(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double z) {
        return place(helper, type, new Vec3(4.5, FLOOR_Y, z), Direction.EAST);
    }

    private static Dinosaur place(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 at, Direction facing) {
        return place(helper, type, at, facing.toYRot());
    }

    private static Dinosaur place(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 at, float yaw) {
        Dinosaur animal = LandPathGameTests.walker(helper, type, BlockPos.containing(at), 1);
        animal.setPos(helper.absoluteVec(at));
        WalkScenes.face(animal, yaw);
        return animal;
    }

    /** Sends the animal through the wall, again when its path ends before that. */
    private static GameTestSequence walkBehind(GameTestHelper helper, Dinosaur animal) {
        return helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, animal).x;
                    if (animal.getNavigation().isDone() && x < BEHIND.getX() - 1) {
                        LandPathGameTests.findPath(helper, animal, BEHIND);
                    }
                    helper.assertTrue(x > BEHIND.getX() - 0.5, "it is only at x " + x);
                });
    }

    private static boolean isJumping(Dinosaur animal) {
        return animal.ownMoveControl().moveOperation() == MoveOperation.JUMP;
    }

    private static void assertAlong(GameTestHelper helper, Dinosaur animal, String when) {
        double turn = Mth.degreesDifference(EAST, animal.getYRot());
        GrowthGameTests.assertNear(helper, turn, 0, LINE_DEGREES, "its turn off the line " + when);
    }

    /**
     * Watches an animal that goes to the east through an opening: from the tick in which its trunk
     * comes into it until the trunk is out, the body is on the line and along it. It never touches
     * a block.
     */
    private static final class Crossing {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final double firstX;
        private final double lastX;
        private final double reach;
        private double middle;
        private int ticksInside;

        /**
         * Starts to watch.
         *
         * @param x where the opening begins
         * @param depth how deep it is, in blocks
         * @param middle the middle line of it; NaN for the line on which the animal comes
         */
        Crossing(GameTestHelper helper, Dinosaur animal, double x, double depth, double middle) {
            this.helper = helper;
            this.animal = animal;
            this.firstX = x;
            this.lastX = x + depth;
            this.reach = Trunk.reach(animal);
            this.middle = middle;
            helper.onEachTick(this::tick);
        }

        private void tick() {
            if (!this.animal.isAlive()) {
                return;
            }
            Vec3 place = LandPathGameTests.relative(this.helper, this.animal);
            this.helper.assertFalse(
                    this.animal.horizontalCollision, "it runs against a block at " + place);
            double facing = Mth.degreesDifference(EAST, this.animal.getYRot());
            double front = place.x + this.reach * Math.cos(Math.toRadians(facing));
            if (front < this.firstX || place.x > this.lastX + this.reach) {
                return;
            }
            this.ticksInside++;
            this.middle = Double.isNaN(this.middle) ? place.z : this.middle;
            GrowthGameTests.assertNear(
                    this.helper, place.z, this.middle, LINE_BLOCKS, "its line at x " + place.x);
            assertAlong(this.helper, this.animal, "at x " + place.x);
        }

        void assertPassed() {
            this.helper.assertTrue(this.ticksInside > 0, "it did not go through the opening");
            this.animal.discard();
        }
    }
}
