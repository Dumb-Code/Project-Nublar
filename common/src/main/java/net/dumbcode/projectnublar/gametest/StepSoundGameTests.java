package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the step sound (F2.2, rule 6): each foot that lands gives one, forward and backward,
 * and nothing else does. Run a test with {@code /test run projectnublar:<name>}, where the name is
 * the method name in lower case.
 *
 * <p>The animals have no behaviours: they go only where the test sends them. Each test counts the
 * landings by itself, from the way of the body and the measured legs of the species.
 */
public final class StepSoundGameTests {
    /** The row and the start of each lane on the track, and the last column of a way there. */
    private static final int REX_ROW = 6;

    private static final int TRICERATOPS_ROW = 17;
    private static final int START_X = 3;
    private static final int END_X = 61;

    /** The longest way that a search may plan: more than the length of the track. */
    private static final float PATH_BLOCKS = 64;

    /** The wish of the slowest walk ({@link Dinosaur#paceModifier}), with the walk clip alone. */
    private static final double AMBLE = 0;

    /** The cycles of a stroll, in which each foot lands once. */
    private static final int CYCLES = 10;

    /** A walk brakes and stands in this time, and its legs still keep their step then (a guess). */
    private static final int STOP_TICKS = 25;

    /** So long an animal goes backward: 3 cycles of its walk and more. */
    private static final int BACK_TICKS = 60;

    private static final int TICKS_PER_SECOND = 20;

    private StepSoundGameTests() {
        throw new AssertionError("No StepSoundGameTests instances");
    }

    /** 20 sounds of a biped and 40 of a quadruped. */
    public static void oneSoundPerLandingAtAStroll(GameTestHelper helper) {
        List<Walker> walkers = walkers(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> walkers.forEach(walker -> walker.go(walker.animal.slowestStroll())))
                .thenWaitUntil(() ->
                        walkers.forEach(walker ->
                                helper.assertTrue(
                                        walker.cycles >= CYCLES,
                                        walker + " went " + walker.cycles + " cycles")))
                .thenExecute(() -> {
                    for (Walker walker : walkers) {
                        int landings = CYCLES * walker.legs.steps().size();
                        helper.assertTrue(
                                Math.abs(walker.heardInCycles - landings) <= 1,
                                walker + " made " + walker.heardInCycles + " for " + landings);
                    }
                })
                .thenSucceed();
    }

    public static void theSameOnTheWayBack(GameTestHelper helper) {
        List<Walker> walkers = walkers(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> walkers.forEach(walker -> walker.go(AMBLE)))
                .thenExecuteAfter(60, () -> walkers.forEach(Walker::stop))
                .thenExecuteAfter(STOP_TICKS, () -> walkers.forEach(Walker::goBack))
                .thenIdle(1)
                .thenWaitUntil(() -> walkers.forEach(Walker::assertStands))
                .thenExecute(() -> {
                    for (Walker walker : walkers) {
                        helper.assertTrue(walker.landingsBack > 0, walker + " landed no foot");
                        walker.assertHeardEachLanding();
                    }
                })
                .thenSucceed();
    }

    public static void noSoundWhileItStands(GameTestHelper helper) {
        List<Walker> walkers = walkers(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> walkers.forEach(walker -> walker.assertHeard(0)))
                .thenExecuteFor(60, () -> walkers.forEach(walker -> walker.assertHeard(0)))
                .thenSucceed();
    }

    /** Five pushes that take the body some blocks along. */
    public static void aPushedBodyMakesNone(GameTestHelper helper) {
        List<Walker> walkers = walkers(helper);
        for (int push = 1; push <= 5; push++) {
            helper.runAtTickTime(
                    10L * push,
                    () ->
                            walkers.forEach(
                                    walker -> walker.animal.setDeltaMovement(new Vec3(0.6, 0, 0))));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        70,
                        () -> {
                            for (Walker walker : walkers) {
                                helper.assertTrue(walker.blocks > 2, walker + " did not move");
                                walker.assertHeard(0);
                            }
                        })
                .thenSucceed();
    }

    /** Vanilla's event of a step, which it sends with the sound that a dinosaur does not make. */
    public static void theStepEventForASculkSensorStillFires(GameTestHelper helper) {
        Walker walker = walkers(helper).getFirst();
        BlockPos place = new BlockPos(START_X + 6, LandPathGameTests.FLOOR_Y, REX_ROW + 3);
        helper.setBlock(place, Blocks.SCULK_SENSOR);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walker.go(AMBLE))
                .thenWaitUntil(() -> {
                    helper.assertBlockProperty(
                            place, SculkSensorBlock.PHASE, SculkSensorPhase.ACTIVE);
                    helper.assertValueEqual(
                            helper.getBlockEntity(place, SculkSensorBlockEntity.class)
                                    .getLastVibrationFrequency(),
                            VibrationSystem.getGameEventFrequency(GameEvent.STEP),
                            "the event that the sensor heard");
                })
                .thenSucceed();
    }

    public static void aStopAndAResumeGiveOneSoundPerContact(GameTestHelper helper) {
        List<Walker> walkers = walkers(helper);
        GameTestSequence sequence = helper.startSequence();
        for (int walkTicks : new int[] {60, 47, 80}) {
            sequence.thenExecuteAfter(STOP_TICKS, () -> walkers.forEach(walker -> walker.go(AMBLE)))
                    .thenExecuteAfter(walkTicks, () -> walkers.forEach(Walker::stop));
        }
        sequence.thenExecuteAfter(
                        STOP_TICKS,
                        () -> {
                            for (Walker walker : walkers) {
                                walker.assertStands();
                                walker.assertHeardEachLanding();
                            }
                        })
                .thenSucceed();
    }

    /** It backs out of its walk, and then its walk goes on. */
    public static void aChangeOfDirectionCountsEachContactOnce(GameTestHelper helper) {
        Walker walker = walkers(helper).getFirst();
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walker.go(AMBLE))
                .thenExecuteAfter(60, walker::goBack)
                .thenIdle(1)
                .thenWaitUntil(() -> helper.assertFalse(walker.isReversing(), "it still backs"))
                .thenExecuteAfter(60, walker::stop)
                .thenExecuteAfter(
                        STOP_TICKS,
                        () -> {
                            walker.assertStands();
                            helper.assertTrue(walker.landingsBack > 0, "it landed no foot");
                            walker.assertHeardEachLanding();
                        })
                .thenSucceed();
    }

    /** Three on its way, and many short ones and a long one while it stands. */
    public static void aTeleportMakesNone(GameTestHelper helper) {
        Walker walker = walkers(helper).getFirst();
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walker.go(AMBLE))
                .thenExecuteAfter(40, () -> walker.teleport(2.5))
                .thenExecuteAfter(20, () -> walker.teleport(2.5))
                .thenExecuteAfter(20, () -> walker.teleport(2.5))
                .thenExecuteAfter(20, walker::stop)
                .thenIdle(STOP_TICKS)
                .thenExecuteFor(30, () -> walker.teleport(0.2))
                .thenExecute(() -> walker.teleport(20))
                .thenExecuteAfter(
                        STOP_TICKS,
                        () -> {
                            walker.assertStands();
                            walker.assertHeardEachLanding();
                        })
                .thenSucceed();
    }

    /**
     * At the start, after a push, after a teleport, for a player that begins to see the animal, at
     * each turn to backward and to forward, and at the stop. Not in a bend, nor while it stands.
     */
    public static void theStepStateIsWrittenOnAChangeAndNotPerTick(GameTestHelper helper) {
        Walker walker = walkers(helper).getFirst();
        BlockPos besideIt = new BlockPos(START_X + 30, LandPathGameTests.FLOOR_Y, REX_ROW + 12);
        ServerPlayer viewer = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            walker.assertWrites(0);
                            walker.go(AMBLE, besideIt);
                        })
                .thenExecuteAfter(100, () -> walker.assertWrites(1))
                .thenExecute(walker::pushAhead)
                .thenExecuteAfter(30, () -> walker.assertWrites(2))
                .thenExecute(() -> walker.teleport(0.5))
                .thenExecuteAfter(10, () -> walker.assertWrites(3))
                .thenExecute(() -> walker.animal.startSeenByPlayer(viewer))
                .thenExecuteAfter(10, () -> walker.assertWrites(4))
                .thenExecute(walker::goBack)
                // It brakes first.
                .thenExecuteAfter(30, () -> walker.assertWrites(5))
                .thenWaitUntil(() -> helper.assertFalse(walker.isReversing(), "it still backs"))
                .thenExecuteAfter(20, () -> walker.assertWrites(6))
                .thenExecute(walker::stop)
                .thenExecuteAfter(STOP_TICKS, () -> walker.assertWrites(7))
                .thenExecute(walker::pushAhead)
                .thenExecuteAfter(30, () -> walker.assertWrites(7))
                .thenSucceed();
    }

    /** The legs of the Triceratops stay as they landed, so only the drink ends its last step. */
    public static void aWalkAfterADrinkBeginsAtTheStartPhase(GameTestHelper helper) {
        Walker walker = walkers(helper).getLast();
        double startPhase = walker.numbers.startPhase();
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walker.go(AMBLE))
                .thenExecuteAfter(60, walker::stop)
                .thenExecuteAfter(
                        STOP_TICKS,
                        () -> {
                            walker.assertWrites(2);
                            helper.assertTrue(
                                    Math.abs(walker.writtenPoint() - startPhase) > 0.1,
                                    "it stopped at the start phase");
                            walker.animal.getEntityData().set(Dinosaur.IS_DRINKING_STATE, true);
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            walker.animal.getEntityData().set(Dinosaur.IS_DRINKING_STATE, false);
                            walker.go(AMBLE);
                        })
                .thenWaitUntil(() -> walker.assertWrites(3))
                .thenExecute(() ->
                        GrowthGameTests.assertNear(
                                helper,
                                walker.writtenPoint(),
                                startPhase,
                                0.02,
                                "the point of the first step"))
                .thenSucceed();
    }

    /** An adult Tyrannosaurus and an adult Triceratops at the start of their lanes. */
    private static List<Walker> walkers(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Walker> walkers =
                List.of(
                        new Walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), REX_ROW),
                        new Walker(helper, EntityInit.TRICERATOPS.get(), TRICERATOPS_ROW));
        helper.onEachTick(() -> walkers.forEach(Walker::tick));
        return walkers;
    }

    /** An adult of a species that counts its step sounds, which nobody hears. */
    private static final class Heard extends Dinosaur {
        /** The scale of the model of an adult Triceratops; that of a Tyrannosaurus is 1. */
        private static final float TRICERATOPS_SCALE = 1.32F;

        /** The sounds that are the step sound of the ground. */
        private int steps;

        /** How often the server wrote the state of the step. */
        private int stateWrites;

        Heard(EntityType<? extends Dinosaur> type, Level level) {
            super(type, level, 1);
        }

        @Override
        public void playSound(SoundEvent sound, float volume, float pitch) {
            SoundEvent step = this.getBlockStateOn().getSoundType().getStepSound();
            this.steps += sound == step ? 1 : 0;
        }

        @Override
        public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
            super.onSyncedDataUpdated(accessor);
            this.stateWrites += Dinosaur.STEP_STATE.equals(accessor) ? 1 : 0;
        }

        @Override
        public float adultScaleOffset() {
            return this.getType() == EntityInit.TRICERATOPS.get() ? TRICERATOPS_SCALE : 1;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return this.getType().getDimensions();
        }

        @Override
        public EntityDimensions modelBounds() {
            return this.getType().getDimensions();
        }
    }

    /** An animal in its lane, and the landings of its feet by the way of its body. */
    private static final class Walker {
        private final GameTestHelper helper;
        private final Heard animal;
        private final int row;
        private final WalkLegs legs;
        private final GaitMix.Numbers numbers;
        private Vec3 place;

        /** The point of the step, in cycles; the first walk begins at the start phase. */
        private double point;

        private int landings;

        /** Those on a way backward. */
        private int landingsBack;

        /** For so many more ticks it goes backward. Then its walk goes on, if it had one. */
        private int backTicks;

        private boolean goesOn;

        private BlockPos goal;

        /** The whole way in cycles and in blocks, below 0 backward. */
        private double cycles;

        private double blocks;

        /** The sounds of the first {@link #CYCLES}. */
        private int heardInCycles;

        Walker(GameTestHelper helper, EntityType<? extends Dinosaur> type, int row) {
            this.helper = helper;
            this.animal = new Heard(type, helper.getLevel());
            this.row = row;
            BlockPos start = new BlockPos(START_X, LandPathGameTests.FLOOR_Y, row);
            GrowthGameTests.place(helper, this.animal, start, DefaultBase.cleanGenome(type), 1);
            this.animal.setNoAi(false);
            this.animal.removeFreeWill();
            this.animal.getNavigation().setRequiredPathLength(PATH_BLOCKS);
            this.legs = this.animal.walkLegs();
            this.numbers = new GaitNumbers().of(this.animal);
            this.point = this.numbers.startPhase();
            this.place = this.animal.position();
        }

        void go(double wish) {
            this.go(wish, new BlockPos(END_X, LandPathGameTests.FLOOR_Y, this.row));
        }

        void go(double wish, BlockPos goal) {
            this.goal = goal;
            LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.animal.getNavigation().setSpeedModifier(this.animal.paceModifier(wish));
        }

        void stop() {
            this.animal.getNavigation().stop();
        }

        void goBack() {
            this.goesOn = this.animal.getNavigation().isInProgress();
            this.stop();
            this.backTicks = BACK_TICKS;
            this.driveBack();
        }

        private void driveBack() {
            DinoMoveControl control = this.animal.ownMoveControl();
            control.drive(-control.backPace(), 0, false);
        }

        /** The way of a teleport is no way of the legs. */
        void teleport(double blocks) {
            Vec3 to = this.animal.position().add(blocks, 0, 0);
            this.animal.teleportTo(to.x, to.y, to.z);
            this.place = this.place.add(blocks, 0, 0);
        }

        void pushAhead() {
            Vec3 ahead = Vec3.directionFromRotation(0, this.animal.getYRot());
            this.animal.setDeltaMovement(this.animal.getDeltaMovement().add(ahead.scale(0.3)));
        }

        /** Once per game tick. */
        void tick() {
            if (this.backTicks > 0) {
                this.backTicks--;
                this.driveBack();
                if (this.backTicks == 0 && this.goesOn) {
                    this.go(AMBLE, this.goal);
                }
            }
            Vec3 step = this.animal.position().subtract(this.place);
            this.place = this.animal.position();
            double way = step.dot(Vec3.directionFromRotation(0, this.animal.yBodyRot));
            // Backward there is only the walk clip.
            double share =
                    way < 0
                            ? 0
                            : MassRules.runClipShare(
                                    way * TICKS_PER_SECOND,
                                    this.numbers.walkClipSpeed(),
                                    this.numbers.runClipSpeed());
            double walkCycle = this.numbers.walkCycle();
            double part = way / (walkCycle + share * (this.numbers.runCycle() - walkCycle));
            for (WalkLegs.Step leg : this.legs.steps().values()) {
                double before = this.point - leg.lands();
                int lands = (int) Math.abs(Math.floor(before + part) - Math.floor(before));
                this.landings += lands;
                this.landingsBack += part < 0 ? lands : 0;
            }
            this.point += part;
            this.cycles += part;
            this.blocks += way;
            if (this.cycles < CYCLES) {
                this.heardInCycles = this.animal.steps;
            }
        }

        boolean isReversing() {
            return this.backTicks > 0 || this.animal.getEntityData().get(Dinosaur.REVERSING);
        }

        void assertStands() {
            this.helper.assertFalse(this.isReversing(), this + " still backs");
            this.helper.assertTrue(
                    this.animal.position().equals(this.animal.oldPosition()), this + " moves");
        }

        void assertHeard(int sounds) {
            this.helper.assertValueEqual(this.animal.steps, sounds, "the steps of " + this);
        }

        void assertHeardEachLanding() {
            this.helper.assertTrue(this.landings > 1, this + " landed " + this.landings);
            this.assertHeard(this.landings);
        }

        /** Returns the point of the step that the clients know, 0 to 1. */
        double writtenPoint() {
            GaitMix.Phase client = new GaitMix.Phase();
            client.take(this.animal.getEntityData().get(Dinosaur.STEP_STATE), 0, this.numbers);
            return Mth.positiveModulo(client.pointAt(1), 1);
        }

        void assertWrites(int writes) {
            this.helper.assertValueEqual(this.animal.stateWrites, writes, "the writes");
        }

        @Override
        public String toString() {
            return this.animal.getType().toShortString();
        }
    }
}
