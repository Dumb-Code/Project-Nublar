package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
    private PathTurnGameTests() {
        throw new AssertionError("No PathTurnGameTests instances");
    }

    /**
     * Prey that flees at 22.5 degrees to the block grid: the path to it bends by 45 degrees at most
     * of its places. A hunter runs 0.31 blocks per tick on a straight lane, and this prey 0.28, a
     * tenth less. The hunter must have the prey within its bite before the prey has moved 40
     * blocks. The bite itself takes 20 ticks and misses a runner, so the test does not ask for a
     * hurt. The arena is the track of 64 x 24 blocks, so the prey does not come to a wall.
     */
    public static void aHunterCatchesPreyThatFleesAtASlant(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
            Chase chase = new Chase(helper, type);
            sequence.thenExecute(chase::start)
                    .thenIdle(LandPathGameTests.STAND_TICKS)
                    .thenWaitUntil(chase::assertCaught)
                    .thenExecute(chase::end);
        }
        sequence.thenSucceed();
    }

    /** One hunter behind one cow that flees from it in a straight line. */
    private static final class Chase {
        private static final Vec3 FIRST_PLACE = new Vec3(4.5, LandPathGameTests.FLOOR_Y, 3);
        private static final Vec3 WAY =
                new Vec3(Math.cos(Math.toRadians(22.5)), 0, Math.sin(Math.toRadians(22.5)));
        private static final double FLIGHT_BLOCKS = 40;

        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private @Nullable Dinosaur hunter;
        private @Nullable Cow prey;
        private double lead;
        private double flown;
        private boolean isCaught;

        Chase(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
            this.helper = helper;
            this.type = type;
        }

        /** The prey starts one block beyond the bite. */
        void start() {
            this.hunter = GrowthGameTests.spawn(this.helper, this.type, LandPathGameTests.START, 1);
            this.hunter.setPos(this.helper.absoluteVec(FIRST_PLACE));
            this.hunter.setYRot(-67.5F);
            this.hunter.setNoAi(false);
            DinoNeedsUtils.setCurrentStamina(
                    this.hunter, DinoNeedsUtils.getMaxStamina(this.hunter));
            this.prey = this.helper.spawn(EntityTypes.COW, LandPathGameTests.START);
            this.prey.setNoAi(true);
            while (this.hunter.isWithinMeleeAttackRange(this.prey) || this.lead == 0) {
                this.lead += 0.1;
                this.placePrey();
            }
            this.lead += 1;
            this.placePrey();
            BrainUtil.setTargetOfEntity(this.hunter, this.prey);
        }

        private void placePrey() {
            Vec3 place = FIRST_PLACE.add(WAY.scale(this.lead + this.flown));
            this.prey.setPos(this.helper.absoluteVec(place));
        }

        void assertCaught() {
            this.isCaught |= this.hunter.isWithinMeleeAttackRange(this.prey);
            if (!this.isCaught && this.flown < FLIGHT_BLOCKS) {
                this.flown += LandPathGameTests.PREY_STEP;
                this.placePrey();
            }
            double gap = this.hunter.distanceTo(this.prey);
            this.helper.assertTrue(
                    this.isCaught && this.flown < FLIGHT_BLOCKS,
                    this.type + " is " + gap + " behind its prey after " + this.flown + " blocks");
        }

        void end() {
            this.hunter.discard();
            this.prey.discard();
        }
    }

    /**
     * Each species at the speed of a chase round the end of a wall, from each of the four sides. A
     * body that turns too wide circles the next place of its path and never gets there.
     */
    public static void noSpeciesCirclesAPlaceOfItsPathRoundTheEndOfAWall(GameTestHelper helper) {
        List<EntityType<? extends Dinosaur>> species = new ArrayList<>(LandPathGameTests.hunters());
        species.add(EntityInit.GALLIMIMUS.get());
        species.add(EntityInit.TRICERATOPS.get());
        species.add(EntityInit.BRACHIOSAURUS.get());
        BlockPos middle =
                new BlockPos(
                        LandPathGameTests.MIDDLE_ROW,
                        LandPathGameTests.FLOOR_Y,
                        LandPathGameTests.MIDDLE_ROW);
        GameTestSequence sequence = helper.startSequence();
        for (Direction way : Direction.Plane.HORIZONTAL) {
            Direction side = way.getClockWise();
            sequence.thenExecute(() -> fillHalfWall(helper, middle, side, Blocks.STONE));
            for (EntityType<? extends Dinosaur> type : species) {
                Turn turn = new Turn(helper, type);
                sequence.thenExecute(() -> turn.start(middle.relative(way, -4).relative(side, 2)))
                        .thenExecuteAfter(
                                LandPathGameTests.STAND_TICKS,
                                () -> turn.walkTo(middle.relative(way, 5).relative(side, 3)))
                        .thenWaitUntil(turn::assertArrives)
                        .thenExecute(turn::end);
            }
            sequence.thenExecute(() -> fillHalfWall(helper, middle, side, Blocks.AIR));
        }
        sequence.thenSucceed();
    }

    /** A wall 4 blocks high from the middle of the arena to one side of it. */
    private static void fillHalfWall(
            GameTestHelper helper, BlockPos middle, Direction side, Block block) {
        for (int out = 0; out <= 10; out++) {
            for (int up = 0; up < 4; up++) {
                helper.setBlock(middle.relative(side, out).above(up), block);
            }
        }
    }

    /** One animal with no behaviours on a path at the speed of a chase. */
    private static final class Turn {
        private static final int PLACE_TICKS = 60;
        private static final double CHASE_SPEED = 1.5;

        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private @Nullable Dinosaur animal;
        private @Nullable Path path;
        private int nextPlace;
        private int ticksAtPlace;

        Turn(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
            this.helper = helper;
            this.type = type;
        }

        void start(BlockPos place) {
            this.animal = LandPathGameTests.walker(this.helper, this.type, place, 1);
        }

        void walkTo(BlockPos goal) {
            this.path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.helper.assertTrue(this.path.canReach(), this.type + " finds no way to " + goal);
            this.animal.getNavigation().moveTo(this.path, CHASE_SPEED);
        }

        void assertArrives() {
            boolean isNext = this.path.getNextNodeIndex() == this.nextPlace;
            this.nextPlace = this.path.getNextNodeIndex();
            // Once above the limit it stays there, so that the test fails with this message.
            if (this.ticksAtPlace <= PLACE_TICKS) {
                this.ticksAtPlace = isNext ? this.ticksAtPlace + 1 : 0;
            }
            this.helper.assertTrue(
                    this.ticksAtPlace <= PLACE_TICKS,
                    this.type + " circles place " + this.nextPlace + " of its path");
            this.helper.assertTrue(this.path.isDone(), this.type + " is still on its way");
        }

        void end() {
            this.animal.discard();
        }
    }
}
