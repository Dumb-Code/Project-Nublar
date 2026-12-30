package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of turns on a path (F2.1). An animal turns a few degrees per tick, so at the speed of a
 * chase it walks a circle of up to 1.7 blocks: it must still reach each place of its path, and prey
 * that it is faster than.
 */
public final class PathTurnGameTests {
    private static final Vec3 SLANT_PLACE = new Vec3(4.5, LandPathGameTests.FLOOR_Y, 3);
    private static final double SLANT_DEGREES = 22.5;
    private static final double SLANT_GAP = 1;

    /** The ticks in which the prey at a slant moves 40 blocks. */
    private static final int SLANT_TICKS = (int) (40 / LandPathGameTests.PREY_STEP);

    /** The length of a wall from the middle of the arena to its side. */
    private static final int ARENA_WALL_BLOCKS = 11;

    private PathTurnGameTests() {
        throw new AssertionError("No PathTurnGameTests instances");
    }

    /**
     * Prey that flees at 22.5 degrees to the block grid: the path to it bends by 45 degrees at most
     * of its places. The slowest hunter runs 0.315 blocks per tick on a straight lane, and this
     * prey 0.28, a ninth less. The hunter must hurt the prey before the prey has moved 40 blocks.
     * The arena is the track of 64 x 24 blocks, so the prey does not come to a wall.
     */
    public static void aHunterCatchesPreyThatFleesAtASlant(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
            Chase chase =
                    new Chase(helper, type, SLANT_PLACE, SLANT_DEGREES, SLANT_GAP, SLANT_TICKS);
            sequence.thenExecute(chase::start)
                    .thenExecute(chase::hunt)
                    .thenIdle(LandPathGameTests.STAND_TICKS)
                    .thenWaitUntil(chase::assertBitten)
                    .thenExecute(chase::end);
        }
        sequence.thenSucceed();
    }

    /** One hunter behind one cow that flees from it in a straight line. */
    static final class Chase {
        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private final Vec3 firstPlace;
        private final double degrees;
        private final double gap;
        private final int flightTicks;
        private @Nullable Dinosaur hunter;
        private @Nullable Cow prey;
        private double lead;
        private int fled;
        private boolean isLate;

        /**
         * Makes the chase.
         *
         * @param firstPlace the place of the hunter in the arena
         * @param degrees the way of the flight, from east to south
         * @param gap how far beyond the bite the prey starts, in blocks
         * @param flightTicks the ticks in which the hunter must hurt the prey
         */
        Chase(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                Vec3 firstPlace,
                double degrees,
                double gap,
                int flightTicks) {
            this.helper = helper;
            this.type = type;
            this.firstPlace = firstPlace;
            this.degrees = degrees;
            this.gap = gap;
            this.flightTicks = flightTicks;
        }

        /** Puts the prey beyond the bite of the hunter. */
        void start() {
            this.hunter = GrowthGameTests.spawn(this.helper, this.type, LandPathGameTests.START, 1);
            this.hunter.setPos(this.helper.absoluteVec(this.firstPlace));
            WalkScenes.face(this.hunter, (float) this.degrees - 90);
            this.hunter.setNoAi(false);
            DinoNeedsUtils.setCurrentStamina(
                    this.hunter, DinoNeedsUtils.getMaxStamina(this.hunter));
            this.prey = this.helper.spawn(EntityTypes.COW, LandPathGameTests.START);
            this.prey.setNoAi(true);
            while (this.hunter.isWithinMeleeAttackRange(this.prey) || this.lead == 0) {
                this.lead += 0.1;
                this.placePrey();
            }
            this.lead += this.gap;
            this.placePrey();
        }

        void hunt() {
            BrainUtil.setTargetOfEntity(this.hunter, this.prey);
        }

        private void placePrey() {
            double radians = Math.toRadians(this.degrees);
            Vec3 way = new Vec3(Math.cos(radians), 0, Math.sin(radians));
            double distance = this.lead + this.fled * LandPathGameTests.PREY_STEP;
            this.prey.setPos(this.helper.absoluteVec(this.firstPlace.add(way.scale(distance))));
        }

        /**
         * The prey flees one step in each tick until it is hurt. After the last step it stands, and
         * a bite then comes too late: the test fails with this message at its time limit.
         */
        void assertBitten() {
            boolean isHurt = this.prey.getHealth() < this.prey.getMaxHealth();
            if (!isHurt && this.fled == this.flightTicks) {
                this.isLate = true;
            } else if (!isHurt) {
                this.fled++;
                this.placePrey();
            }
            double gap = this.hunter.distanceTo(this.prey);
            this.helper.assertTrue(
                    isHurt && !this.isLate,
                    this.type + " is " + gap + " behind its prey after " + this.fled + " ticks");
        }

        void end() {
            this.hunter.discard();
            this.prey.discard();
        }
    }

    /**
     * Each species in a chase round the end of a wall, from each of the four sides. Its prey stands
     * beyond its goal: only a hunter turns quickly at its run. A body that turns too wide circles
     * the next place of its path and never gets there.
     */
    public static void noSpeciesCirclesAPlaceOfItsPathRoundTheEndOfAWall(GameTestHelper helper) {
        List<EntityType<? extends Dinosaur>> species = allSpecies();
        BlockPos middle =
                new BlockPos(
                        LandPathGameTests.MIDDLE_ROW,
                        LandPathGameTests.FLOOR_Y,
                        LandPathGameTests.MIDDLE_ROW);
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (Direction way : Direction.Plane.HORIZONTAL) {
            Direction side = way.getClockWise();
            sequence.thenExecute(
                    () -> fillHalfWall(helper, middle, side, ARENA_WALL_BLOCKS, Blocks.STONE));
            for (EntityType<? extends Dinosaur> type : species) {
                Turn turn = new Turn(helper, type);
                sequence.thenExecute(() -> turn.start(startAtHalfWall(type, middle, way)))
                        .thenExecuteAfter(
                                LandPathGameTests.STAND_TICKS,
                                () ->
                                        turn.hunt(
                                                middle.relative(way, 5).relative(side, 3),
                                                middle.relative(way, 9).relative(side, 3)))
                        .thenWaitUntil(turn::assertArrivesInTime)
                        .thenExecute(turn::end);
            }
            sequence.thenExecute(
                    () -> fillHalfWall(helper, middle, side, ARENA_WALL_BLOCKS, Blocks.AIR));
        }
        sequence.thenSucceed();
    }

    /**
     * As the scene before, at the same speed, but with no prey: the Brachiosaurus then keeps its
     * wide curve. A place 6 blocks behind it takes it more than 100 ticks with no circle, so the
     * scene counts the degrees that it turns, and not the ticks. It has a field of 112 blocks: it
     * goes back by up to 19 blocks for one curve to its goal, and in the arena of 24 the barrier
     * stops it before that. The wall is so long that no curve leads round its other end.
     */
    public static void aBrachiosaurusWithNoPreyCirclesNoPlaceRoundTheEndOfAWall(
            GameTestHelper helper) {
        int middleRow = WalkScenes.FIELD_BLOCKS / 2;
        BlockPos middle = new BlockPos(middleRow, LandPathGameTests.FLOOR_Y, middleRow);
        int wallBlocks = 24;
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (Direction way : Direction.Plane.HORIZONTAL) {
            Direction side = way.getClockWise();
            Turn turn = new Turn(helper, EntityInit.BRACHIOSAURUS.get());
            sequence.thenExecute(
                            () -> {
                                fillHalfWall(helper, middle, side, wallBlocks, Blocks.STONE);
                                turn.start(middle.relative(way, -4).relative(side, 2));
                            })
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> turn.walkTo(middle.relative(way, 5).relative(side, 3)))
                    .thenWaitUntil(turn::assertArrivesWithNoCircle)
                    .thenExecute(() -> {
                        turn.end();
                        fillHalfWall(helper, middle, side, wallBlocks, Blocks.AIR);
                    });
        }
        sequence.thenSucceed();
    }

    /**
     * The way of a Velociraptor leads level to the foot of a step. Its body lies a hair over the
     * edge of the step, so it stands a block higher than its goal, and beside the middle of it. It
     * is there, and its path ends. Before, a hunter on stairs walked on and round to its goal
     * again, and lost the time in which it looks for a new way.
     */
    public static void aPathThatEndsAtTheFootOfAStepEndsForAnAnimalThatStandsOnTheStep(
            GameTestHelper helper) {
        int row = LandPathGameTests.MIDDLE_ROW;
        BlockPos goal = new BlockPos(row - 1, LandPathGameTests.FLOOR_Y, row);
        for (int z = row - 3; z <= row + 3; z++) {
            helper.setBlock(new BlockPos(row, LandPathGameTests.FLOOR_Y, z), Blocks.STONE);
        }
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), goal.above(), 1);
        double overStep = 0.05;
        double x = row + overStep - animal.getBbWidth() / 2;
        Vec3 place = helper.absoluteVec(new Vec3(x, goal.getY() + 1, row + 0.5));
        animal.snapTo(place.x, place.y, place.z, Direction.NORTH.toYRot(), 0F);
        animal.setYBodyRot(Direction.NORTH.toYRot());
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    animal.position(), place, "the place on the step");
                            BlockPos end = helper.absolutePos(goal);
                            Path path =
                                    new Path(List.of(nodeAt(end.west()), nodeAt(end)), end, true);
                            path.advance();
                            animal.getNavigation().moveTo(path, 1);
                        })
                .thenExecuteAfter(
                        3,
                        () ->
                                helper.assertTrue(
                                        animal.getNavigation().isDone(),
                                        "it walks on, to "
                                                + LandPathGameTests.relative(helper, animal)))
                .thenSucceed();
    }

    private static List<EntityType<? extends Dinosaur>> allSpecies() {
        List<EntityType<? extends Dinosaur>> species = new ArrayList<>(LandPathGameTests.hunters());
        species.add(EntityInit.GALLIMIMUS.get());
        species.add(EntityInit.PARASAUROLOPHUS.get());
        species.add(EntityInit.TRICERATOPS.get());
        species.add(EntityInit.BRACHIOSAURUS.get());
        return species;
    }

    private static Node nodeAt(BlockPos pos) {
        return new Node(pos.getX(), pos.getY(), pos.getZ());
    }

    /**
     * Each species walks at half its pace from a ledge a block high to a goal at its foot, and goes
     * on until it stands on the ground there. Where the middle of its body is in reach of the goal,
     * a part of the body still lies on the ledge. A path that ended there would leave each species
     * but the Brachiosaurus on the ledge. At a full walk most of them would roll down anyway.
     */
    public static void aPathThatEndsAtTheFootOfALedgeEndsOnTheGroundThere(GameTestHelper helper) {
        int row = LandPathGameTests.MIDDLE_ROW;
        BlockPos.betweenClosed(
                        new BlockPos(row, LandPathGameTests.FLOOR_Y, row - 5),
                        new BlockPos(row + 9, LandPathGameTests.FLOOR_Y, row + 5))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        BlockPos ledge = new BlockPos(row + 1, LandPathGameTests.FLOOR_Y + 1, row);
        double halfPace = 0.5;
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : allSpecies()) {
            int width = Mth.ceil(type.getWidth());
            BlockPos goal = new BlockPos(row - width, LandPathGameTests.FLOOR_Y, row);
            Dinosaur[] animal = new Dinosaur[1];
            sequence.thenExecute(
                            () -> {
                                animal[0] = LandPathGameTests.walker(helper, type, ledge, 1);
                                Vec3 place = animal[0].position();
                                animal[0].snapTo(place, Direction.WEST.toYRot(), 0);
                            })
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> {
                                Path path = LandPathGameTests.findPath(helper, animal[0], goal);
                                helper.assertTrue(path.canReach(), type + " finds no way down");
                                helper.assertTrue(
                                        path.getNode(0).y > path.getEndNode().y,
                                        type + " does not start on the ledge");
                                animal[0].getNavigation().moveTo(path, halfPace);
                            })
                    .thenWaitUntil(() ->
                            helper.assertTrue(
                                    animal[0].getNavigation().isDone(),
                                    type + " is still on its way"))
                    .thenExecuteAfter(
                            20,
                            () -> {
                                Vec3 place = LandPathGameTests.relative(helper, animal[0]);
                                helper.assertTrue(
                                        place.y == LandPathGameTests.FLOOR_Y,
                                        type + " ended its walk on the ledge, at " + place);
                                animal[0].discard();
                            });
        }
        sequence.thenSucceed();
    }

    /**
     * Returns where an animal starts, 4 blocks before the wall and 2 beside its end. It faces east.
     *
     * <p>The arena is too small for two starts of the Brachiosaurus, whose circle is 12 wide.
     * Facing away from its goal it needs 13.7 blocks beside it for its half turn with the trunk,
     * and has 12.5 there. Behind it the wall leaves 2.3 blocks: a curve backward turns it by 23
     * degrees, and it still lacks 0.2 blocks. So it starts 2 blocks farther from the end.
     *
     * <p>Facing the wall it has too little room behind it for one curve round the end from most
     * starts: it goes back a second time. From 5 blocks before the wall it goes back once.
     */
    private static BlockPos startAtHalfWall(
            EntityType<? extends Dinosaur> type, BlockPos middle, Direction way) {
        boolean isWide = type == EntityInit.BRACHIOSAURUS.get();
        int before = isWide && way == Direction.EAST ? 5 : 4;
        int beside = isWide && way == Direction.WEST ? 4 : 2;
        return middle.relative(way, -before).relative(way.getClockWise(), beside);
    }

    /** A wall 4 blocks high from its end to one side. */
    private static void fillHalfWall(
            GameTestHelper helper, BlockPos end, Direction side, int blocks, Block block) {
        for (int out = 0; out < blocks; out++) {
            for (int up = 0; up < 4; up++) {
                helper.setBlock(end.relative(side, out).above(up), block);
            }
        }
    }

    /** One animal with no behaviours on a path at the speed of a chase. */
    private static final class Turn {
        private static final double CHASE_SPEED = 1.5;

        /** The ticks that a hunter may take to one place of its path. */
        private static final int PLACE_TICKS = 60;

        /**
         * As {@link #PLACE_TICKS}, for the species that need longer to come round the end of a
         * wall: 93, 126, 186 and 196 ticks. The Brachiosaurus goes backward once before it. The
         * number of the Parasaurolophus is a guess: that way at its own speed.
         */
        private static final Map<EntityType<?>, Integer> LONG_PLACE_TICKS =
                Map.of(
                        EntityInit.DILOPHOSAURUS.get(), 105,
                        EntityInit.TYRANNOSAURUS_REX.get(), 140,
                        EntityInit.PARASAUROLOPHUS.get(), 160,
                        EntityInit.TRICERATOPS.get(), 205,
                        EntityInit.BRACHIOSAURUS.get(), 215);

        /** Once and a half round: the most that an animal may turn on its way to one place. */
        private static final int PLACE_DEGREES = 540;

        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private final int placeTicks;
        private @Nullable Dinosaur animal;
        private @Nullable Cow prey;
        private @Nullable Path path;
        private int nextPlace;
        private int ticksAtPlace;
        private float yaw;
        private double degreesAtPlace;
        private boolean wasBackward;
        private int backwardStarts;

        Turn(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
            this.helper = helper;
            this.type = type;
            this.placeTicks = LONG_PLACE_TICKS.getOrDefault(type, PLACE_TICKS);
        }

        void start(BlockPos place) {
            this.animal = LandPathGameTests.walker(this.helper, this.type, place, 1);
        }

        void hunt(BlockPos goal, BlockPos preyPlace) {
            this.prey = this.helper.spawn(EntityTypes.COW, preyPlace);
            this.prey.setNoAi(true);
            BrainUtil.setTargetOfEntity(this.animal, this.prey);
            this.walkTo(goal);
        }

        void walkTo(BlockPos goal) {
            this.path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.helper.assertTrue(this.path.canReach(), this.type + " finds no way to " + goal);
            this.animal.getNavigation().moveTo(this.path, CHASE_SPEED);
            this.yaw = this.animal.getYRot();
        }

        /** Whether it is at the end of its path, and took no place too long. */
        void assertArrivesInTime() {
            // Once above the limit it stays there, so that the test fails with this message.
            if (this.ticksAtPlace <= this.placeTicks) {
                this.watchPlace();
            }
            this.helper.assertTrue(
                    this.ticksAtPlace <= this.placeTicks,
                    this.type + " takes too long to place " + this.nextPlace + " of its path");
            this.helper.assertTrue(this.path.isDone(), this.type + " is still on its way");
        }

        /** Whether it is at the end of its path, and walked round and round no place of it. */
        void assertArrivesWithNoCircle() {
            // As above: the message names the first place that it circles.
            if (this.degreesAtPlace <= PLACE_DEGREES) {
                this.watchPlace();
            }
            this.helper.assertTrue(
                    this.degreesAtPlace <= PLACE_DEGREES,
                    this.type + " circles place " + this.nextPlace + " of its path");
            this.helper.assertTrue(this.path.isDone(), this.type + " is still on its way");
        }

        private void watchPlace() {
            // Before the counts go on, so that the test fails with this message.
            this.helper.assertTrue(
                    this.backwardStarts <= 1, this.type + " goes backward a second time");
            int place = this.path.getNextNodeIndex();
            boolean isSame = place == this.nextPlace;
            float now = this.animal.getYRot();
            this.ticksAtPlace = isSame ? this.ticksAtPlace + 1 : 0;
            this.degreesAtPlace =
                    isSame ? this.degreesAtPlace + Mth.degreesDifferenceAbs(this.yaw, now) : 0;
            this.nextPlace = place;
            this.yaw = now;
            boolean isBackward = this.animal.getEntityData().get(Dinosaur.REVERSING);
            this.backwardStarts += isBackward && !this.wasBackward ? 1 : 0;
            this.wasBackward = isBackward;
        }

        void end() {
            this.animal.discard();
            if (this.prey != null) {
                this.prey.discard();
            }
        }
    }
}
