package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.SweptBody;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What the own step of an animal does to its body, tick by tick (F2.2, rule 6): the body goes and
 * turns as its planner asks, and nothing else turns it. Seven adults do the same side by side on
 * the open field. In most scenes the test drives their controls itself: with no path and no place
 * to go to a planner asks for nothing.
 */
public final class OwnStepGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The first animal, and how far the next one is to the east or to the south, in blocks. */
    private static final int FIRST_X = 14;

    private static final int FIRST_Z = 20;
    private static final int NEXT_BLOCKS = 37;
    private static final int COLUMNS = 3;

    private static final float EAST = Direction.EAST.toYRot();

    /** The body is at the pose that was asked for within this, in blocks and degrees (task W10). */
    private static final double SAME_PLACE = 0.02;

    private static final double SAME_YAW = 0.1;

    /** What a body that does not turn may turn by the rounding of its yaw, in degrees. */
    private static final double NO_TURN = 0.001;

    /** The rounding of a place of an entity, in blocks. */
    private static final double ROUNDING = 1.0E-6;

    /** The bend that the test asks for, as a share of that of the smallest circle. */
    private static final double BEND_SHARE = 0.8;

    /** So long a test drives its animals along their curves. */
    static final int CURVE_TICKS = 200;

    /** The impulse of a push, in blocks per tick, and the way that friction leaves of it. */
    private static final double PUSH = 0.3;

    private static final double PUSHED_BLOCKS = 0.6;

    /** After so many ticks nothing is left of a push. */
    private static final int PUSH_TICKS = 25;

    /** So long a body runs before nothing leads it any more: its braking takes some blocks. */
    private static final int RUN_TICKS = 30;

    /** Between two bodies that stand one behind the other, in blocks. */
    private static final double GAP_BLOCKS = 0.05;

    /** A swimmer comes to its height in the water in so many ticks. */
    private static final int SETTLE_TICKS = 40;

    private OwnStepGameTests() {
        throw new AssertionError("No OwnStepGameTests instances");
    }

    /** Half of the time to one side and half to the other, on flat ground. */
    public static void inEveryTickTheBodyIsWhereThePoseIs(GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        int[] tick = {0};
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(
                        CURVE_TICKS,
                        () -> {
                            boolean isFirstHalf = tick[0]++ < CURVE_TICKS / 2;
                            for (Driven driven : herd) {
                                driven.assertIsWhereAsked();
                                driven.driveOnCurve(isFirstHalf);
                            }
                        })
                .thenExecute(() -> {
                    for (Driven driven : herd) {
                        driven.assertIsWhereAsked();
                        driven.assertTurnedAtLeast(60);
                    }
                })
                .thenSucceed();
    }

    /**
     * On its curve a push takes each body from the side and one from ahead, and one takes just the
     * step of a tick away again. Then it comes up a step and slides along a wall.
     */
    public static void inEveryTickTheTurnIsAtMostTheControlledWayOverTheRadius(
            GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        herd.forEach(driven -> {
            driven.fill(2, 12, FLOOR_Y, FLOOR_Y, Blocks.SMOOTH_STONE_SLAB);
            driven.fill(9, 9, FLOOR_Y, FLOOR_Y + 4, Blocks.STONE);
        });
        int[] tick = {0};
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(
                        CURVE_TICKS,
                        () -> {
                            tick[0]++;
                            for (Driven driven : herd) {
                                driven.assertTurnedByItsOwnWay();
                                if (tick[0] == 20) {
                                    driven.animal.push(0, 0, PUSH);
                                } else if (tick[0] == 50) {
                                    driven.animal.push(-PUSH, 0, 0);
                                }
                                driven.drive(driven.walk, driven.bend() / 4);
                                if (tick[0] == 80) {
                                    driven.pushItsStepAway();
                                }
                            }
                        })
                .thenExecute(() -> {
                    for (Driven driven : herd) {
                        driven.assertTurnedByItsOwnWay();
                        driven.assertTurnedAtLeast(5);
                        driven.assertCameUpAndWasHeld();
                    }
                })
                .thenSucceed();
    }

    /** Each body stands right before a wall. It walks into it, and then a push goes into it too. */
    public static void aBlockedStepAndAPushIntoAWallGiveNoYawAndNoSpeed(GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        for (Driven driven : herd) {
            driven.fill(3, 3, FLOOR_Y, FLOOR_Y + 4, Blocks.STONE);
            Vec3 at = driven.start;
            double beside = 2.5 - driven.animal.getBbWidth() / 2 - ROUNDING;
            driven.animal.setPos(at.x + beside, at.y, at.z);
        }
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(
                        40,
                        () -> {
                            for (Driven driven : herd) {
                                driven.assertFaces(EAST);
                                driven.drive(driven.walk, driven.bend());
                            }
                        })
                .thenExecute(() -> herd.forEach(driven -> driven.animal.push(PUSH, 0, 0)))
                .thenExecuteAfter(
                        1,
                        () -> {
                            for (Driven driven : herd) {
                                driven.assertFaces(EAST);
                                driven.assertHasNoSpeedFromOutside();
                                helper.assertTrue(
                                        driven.control.pose().speed() < 0.01,
                                        driven + " still has a speed");
                            }
                        })
                .thenSucceed();
    }

    /** They stand. Each cause gets its own time, and each push really moves the body. */
    public static void nothingFromOutsideTurnsABodyThatStands(GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        Consumer<Driven> check =
                driven -> {
                    driven.assertFaces(EAST);
                    helper.assertValueEqual(
                            driven.control.ownMove(), 0.0, "the own way of " + driven);
                };
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(10, () -> herd.forEach(check))
                .thenExecuteFor(
                        10,
                        () -> {
                            for (Driven driven : herd) {
                                check.accept(driven);
                                driven.animal.lookAt(Anchor.FEET, driven.start.add(0, 0, 5));
                                driven.animal.setYRot(EAST + 90);
                            }
                        })
                .thenExecute(() -> herd.forEach(driven -> driven.animal.push(0, 0, PUSH)))
                .thenExecuteFor(PUSH_TICKS, () -> herd.forEach(check))
                .thenExecute(() -> {
                    for (Driven driven : herd) {
                        driven.assertCameAside(PUSHED_BLOCKS);
                        driven.animal.knockback(
                                1, 0, -1, driven.animal.damageSources().generic(), 1);
                    }
                })
                .thenExecuteFor(PUSH_TICKS, () -> herd.forEach(check))
                .thenSucceed();
    }

    /**
     * They walk straight on. A push from the side takes each body along beside its way, and its own
     * steps go on. A teleport on the way ends the walk: with no yaw of its own it gives no turn,
     * and with one the body faces that way at once.
     */
    public static void aPushAndATeleportOfAWalkerGiveNoYawOfItsOwn(GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        Runnable walkOn =
                () -> {
                    for (Driven driven : herd) {
                        driven.assertFaces(EAST);
                        driven.assertMadeItsStep();
                        driven.drive(driven.walk, 0);
                    }
                };
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(20, walkOn)
                .thenExecute(() -> herd.forEach(driven -> driven.animal.push(0, 0, PUSH)))
                .thenExecuteFor(PUSH_TICKS, walkOn)
                .thenExecute(() -> {
                    for (Driven driven : herd) {
                        driven.assertCameAside(PUSHED_BLOCKS);
                        Vec3 to = driven.animal.position().add(0, 0, -3);
                        driven.animal.teleportTo(to.x, to.y, to.z);
                        driven.assertFaces(EAST);
                        driven.assertRests();
                    }
                })
                .thenExecuteFor(20, walkOn)
                .thenExecute(() -> {
                    for (Driven driven : herd) {
                        Vec3 to = driven.animal.position();
                        driven.animal.teleportTo(
                                helper.getLevel(), to.x, to.y, to.z, Set.of(), 0F, 0F, false);
                        driven.assertFaces(0);
                        driven.assertRests();
                    }
                })
                .thenSucceed();
    }

    /**
     * Each runs straight on. Then nothing leads it any more, and another animal stands right before
     * it: it stops, and does not roll into it.
     */
    public static void aBodyThatNothingLeadsRollsIntoNobody(GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(
                        RUN_TICKS,
                        () -> {
                            for (Driven driven : herd) {
                                driven.drive(driven.animal.runBlocksPerTick(), 0);
                            }
                        })
                .thenExecuteAfter(1, () -> herd.forEach(Driven::putOneBeforeIt))
                .thenExecuteFor(PUSH_TICKS, () -> herd.forEach(Driven::assertIsInNobody))
                .thenSucceed();
    }

    /**
     * Its order lets each sprint, and it has to go back on its way. That is a calm walk in its
     * start and for its stamina. Forward it sprints again.
     */
    public static void aStepBackwardIsNoSprint(GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(
                        20,
                        () -> {
                            for (Driven driven : herd) {
                                driven.assertMadeItsStep();
                                helper.assertFalse(
                                        driven.animal.sprints(), driven + " sprints backward");
                                driven.driveBackInASprint();
                            }
                        })
                .thenExecuteFor(
                        60,
                        () -> herd.forEach(driven -> driven.control.drive(driven.walk, 0, true)))
                .thenExecute(() -> {
                    for (Driven driven : herd) {
                        helper.assertTrue(
                                driven.control.ownMove() > 0 && driven.animal.sprints(),
                                driven + " does not sprint forward");
                    }
                })
                .thenSucceed();
    }

    /** Two swim in one line, and the one ahead goes straight back to the other. */
    public static void aSwimmerGoesBackIntoNobody(GameTestHelper helper) {
        SwimLake lake = SwimLake.tank(helper, 2, 21, 2, 21);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur behind = lake.swimmer(type, 1, 8, 11);
        Dinosaur swimmer = lake.swimmer(type, 1, 13, 11);
        WalkScenes.face(behind, EAST);
        WalkScenes.face(swimmer, EAST);
        DinoMoveControl control = swimmer.ownMoveControl();
        boolean[] wasHeld = {false};
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        CURVE_TICKS,
                        () -> {
                            lake.assertMode(swimmer, Mode.SWIM);
                            assertIsInNobody(helper, swimmer);
                            wasHeld[0] |= control.isHeldBackward();
                            control.drive(-control.backPace(), 0, false);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(wasHeld[0], "nobody held it");
                    lake.end(behind, swimmer);
                })
                .thenSucceed();
    }

    /** It lies in no other animal, but for a light touch. */
    private static void assertIsInNobody(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(
                SweptBody.isApartAt(animal, animal.position()), animal + " is in another one");
    }

    /**
     * Each is asked straight to a place ahead and beside it, in each tick, as vanilla's control is
     * asked. The planner leads it there on a curve and makes no path.
     */
    public static void aDirectRequestIsWalkedByThePlannerWithNoPath(GameTestHelper helper) {
        List<Driven> herd = herd(helper);
        herd.forEach(driven -> MoveMetrics.noStandingTurn(helper, driven.animal));
        helper.onEachTick(() -> {
            for (Driven driven : herd) {
                helper.assertTrue(
                        driven.animal.getNavigation().getPath() == null, driven + " has a path");
                driven.assertTurnedByItsOwnWay();
            }
        });
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(() -> {
                    boolean areAllThere = true;
                    for (Driven driven : herd) {
                        Vec3 goal = driven.start.add(12, 0, 8);
                        boolean isThere =
                                driven.animal.position().subtract(goal).horizontalDistance() < 1;
                        driven.isThere |= isThere;
                        if (!driven.isThere) {
                            driven.control.setWantedPosition(goal.x, goal.y, goal.z, 1);
                        }
                        areAllThere &= driven.isThere;
                    }
                    helper.assertTrue(areAllThere, "not all came to their places");
                })
                .thenExecute(() -> herd.forEach(driven -> driven.assertTurnedAtLeast(20)))
                .thenSucceed();
    }

    /** Puts the seven adults on the field. They face to the east and have no behaviours. */
    static List<Driven> herd(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        ChunkLoadWatch.guard(helper);
        List<EntityType<? extends Dinosaur>> species = new ArrayList<>(LandPathGameTests.hunters());
        species.add(EntityInit.GALLIMIMUS.get());
        species.add(EntityInit.TRICERATOPS.get());
        species.add(EntityInit.BRACHIOSAURUS.get());
        species.add(EntityInit.PARASAUROLOPHUS.get());
        List<Driven> herd = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : species) {
            int number = herd.size();
            BlockPos place =
                    new BlockPos(
                            FIRST_X + number % COLUMNS * NEXT_BLOCKS,
                            FLOOR_Y,
                            FIRST_Z + number / COLUMNS * NEXT_BLOCKS);
            Dinosaur animal = LandPathGameTests.walker(helper, type, place, 1);
            WalkScenes.face(animal, EAST);
            herd.add(new Driven(helper, animal));
        }
        return herd;
    }

    /** An animal whose control the test drives, and what the control was asked for last. */
    static final class Driven {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final DinoMoveControl control;
        private final Vec3 start;

        /** Its calm pace, in blocks per tick. */
        private final double walk;

        /** Where it was one tick ago, and the pose that was asked for; null before the first. */
        private Vec3 place;

        private double yaw;
        private Pose asked;

        /** What it can do in a calm walk; null before a test asks for its sprint. */
        private Limits calm;

        private double turned;
        private boolean isThere;

        /** In so many ticks a block took a part of its step. */
        private int heldTicks;

        private double mostUp;

        Driven(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            this.animal = animal;
            this.control = animal.ownMoveControl();
            this.start = animal.position();
            this.walk = this.control.groundSpeed(1);
            this.place = this.start;
            this.yaw = animal.getYRot();
        }

        /** Returns the bend that the tests ask for, in 1/blocks. */
        double bend() {
            return BEND_SHARE / this.control.limits().radius();
        }

        /** Asks for the step of the next tick, as the planner does. */
        void drive(double speed, double bend) {
            Limits limits = this.control.limits();
            this.asked = CurveStep.next(this.control.pose(), speed, bend, limits, false);
            this.control.drive(speed, bend, false);
        }

        /** Asks for a step on a curve to one side or to the other. */
        void driveOnCurve(boolean isToTheRight) {
            this.drive(this.walk, isToTheRight ? this.bend() : -this.bend());
        }

        /** Gives it a velocity that takes the step away again for which it was just asked. */
        void pushItsStepAway() {
            Vec3 at = this.animal.position();
            double up = this.animal.getDeltaMovement().y;
            this.animal.setDeltaMovement(at.x - this.asked.x(), up, at.z - this.asked.z());
        }

        /** Asks for a step straight back in a sprint. A calm body would make the same one. */
        void driveBackInASprint() {
            if (this.calm == null) {
                this.calm = this.control.limits();
            }
            double speed = -this.control.backPace();
            this.asked = CurveStep.next(this.control.pose(), speed, 0, this.calm, false);
            this.control.drive(speed, 0, true);
        }

        /** Lets a Triceratops stand right before it, which faces the same way. */
        void putOneBeforeIt() {
            Vec3 at = this.animal.position();
            BlockPos place = BlockPos.containing(this.helper.relativeVec(at));
            Dinosaur other =
                    LandPathGameTests.walker(this.helper, EntityInit.TRICERATOPS.get(), place, 1);
            WalkScenes.face(other, EAST);
            double apart = Trunk.reach(this.animal) + Trunk.reach(other) + GAP_BLOCKS;
            other.setPos(at.x + apart, at.y, at.z);
        }

        void assertIsInNobody() {
            OwnStepGameTests.assertIsInNobody(this.helper, this.animal);
        }

        /** As a walker it is where it was asked to go, and it turned by its own way only. */
        void assertSwims() {
            this.helper.assertValueEqual(
                    this.animal.waterMode(), Mode.SWIM, "the water mode of " + this);
            this.assertIsWhereAsked();
        }

        /** It is where the step that was asked for ends, and nothing of it is in its velocity. */
        void assertIsWhereAsked() {
            this.readTurn();
            if (this.asked == null) {
                return;
            }
            Vec3 at = this.animal.position();
            double off = Math.hypot(at.x - this.asked.x(), at.z - this.asked.z());
            this.helper.assertTrue(off <= SAME_PLACE, this + " is " + off + " blocks beside it");
            double turn =
                    Mth.degreesDifferenceAbs(
                            this.animal.getYRot(), (float) Math.toDegrees(this.asked.yaw()));
            this.helper.assertTrue(turn <= SAME_YAW, this + " faces " + turn + " beside it");
            this.assertHasNoSpeedFromOutside();
        }

        /**
         * In the last tick it turned by at most its own way ÷ the radius of its smallest circle,
         * and that way is no longer than the step that was asked for, and no longer than the body
         * moved. What pushed it may have taken a part of its step away.
         */
        void assertTurnedByItsOwnWay() {
            double turn = Math.toRadians(Math.abs(this.readTurn()));
            double own = Math.abs(this.control.ownMove());
            double most = own / this.control.limits().radius();
            this.helper.assertTrue(
                    turn <= most + ROUNDING,
                    this + " turned by " + turn + " on " + own + " blocks of its own");
            Vec3 now = this.animal.position();
            this.mostUp = Math.max(this.mostUp, now.y - this.start.y);
            double moved = now.subtract(this.place).horizontalDistance();
            this.place = now;
            this.helper.assertTrue(
                    own <= moved + ROUNDING,
                    this + " claims " + own + " blocks and moved by " + moved);
            if (this.asked != null) {
                this.helper.assertTrue(
                        own <= Math.abs(this.asked.speed()) + ROUNDING,
                        this + " claims " + own + " blocks for a step of " + this.asked.speed());
                this.heldTicks += own < this.asked.speed() - ROUNDING ? 1 : 0;
            }
        }

        private double readTurn() {
            double turn = Mth.wrapDegrees(this.animal.getYRot() - this.yaw);
            this.yaw = this.animal.getYRot();
            this.turned += Math.abs(turn);
            return turn;
        }

        void assertTurnedAtLeast(double degrees) {
            this.helper.assertTrue(
                    this.turned >= degrees, this + " turned only by " + this.turned + " degrees");
        }

        void assertFaces(float yaw) {
            double off = Mth.degreesDifferenceAbs(this.animal.getYRot(), yaw);
            this.helper.assertTrue(off <= NO_TURN, this + " turned by " + off + " degrees");
        }

        void assertHasNoSpeedFromOutside() {
            double speed = this.animal.getDeltaMovement().horizontalDistance();
            this.helper.assertTrue(speed <= ROUNDING, this + " has a velocity of " + speed);
        }

        /** It made the whole step that was asked for with its own legs. */
        void assertMadeItsStep() {
            if (this.asked != null) {
                GrowthGameTests.assertNear(
                        this.helper,
                        this.control.ownMove(),
                        this.asked.speed(),
                        ROUNDING,
                        "the own way of " + this);
            }
        }

        /** It stands, and made no way of its own. */
        void assertRests() {
            this.helper.assertValueEqual(this.control.ownMove(), 0.0, "the own way of " + this);
            this.helper.assertValueEqual(this.control.pose().speed(), 0.0, "the speed of " + this);
            this.asked = null;
        }

        /** The pushes took it at least so far to the south. */
        void assertCameAside(double blocks) {
            double aside = this.animal.getZ() - this.start.z;
            this.helper.assertTrue(aside >= blocks, this + " came only " + aside + " aside");
        }

        void assertCameUpAndWasHeld() {
            this.helper.assertTrue(
                    this.mostUp > 0.4, this + " came only " + this.mostUp + " blocks up");
            this.helper.assertTrue(this.heldTicks > 5, this + " was held by no wall");
        }

        Dinosaur animal() {
            return this.animal;
        }

        Vec3 start() {
            return this.start;
        }

        /** Returns how far it is to the east of its start, in blocks. */
        double ahead() {
            return this.animal.getX() - this.start.x;
        }

        /** Fills blocks ahead of its start, 8 to each side, in rows of the test. */
        void fill(int firstAhead, int lastAhead, int firstY, int lastY, Block block) {
            BlockPos from = new BlockPos(firstAhead, firstY, -8);
            this.fill(from, new BlockPos(lastAhead, lastY, 8), block);
        }

        /** Fills a row of blocks to the right of its start, 20 long. */
        void fillBeside(int aside, int firstY, int lastY, Block block) {
            this.fill(new BlockPos(-2, firstY, aside), new BlockPos(18, lastY, aside), block);
        }

        private void fill(BlockPos fromStart, BlockPos toEnd, Block block) {
            BlockPos at = BlockPos.containing(this.helper.relativeVec(this.start)).atY(0);
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(fromStart), at.offset(toEnd))) {
                this.helper.setBlock(pos, block);
            }
        }

        @Override
        public String toString() {
            return this.animal.getType().toShortString();
        }
    }
}
