package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of what a swim takes out of an animal (F2.1, D755): the sprint, the stamina, and the
 * way of a tired swimmer to a bank. Run a test with {@code /test run projectnublar:<name>}, where
 * the name is the method name in lower case.
 *
 * <p>The water is a pit in the floor of the arena, so the floor is the bank, or a tank on it with a
 * high wall, which has no bank. An animal with no behaviours keeps still or swims where the test
 * sends it. A {@link TestSwimmer} has the behaviours that run all the time, and notes its bank
 * searches.
 *
 * <p>The full stamina bars: Gallimimus 203, Velociraptor 149, Triceratops 162. A calm swim empties
 * each of them in 120 seconds and a sprint in 60.
 */
public final class SwimEffortGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int FIRST = 1;
    private static final int LAST = 22;
    private static final int MIDDLE = LandPathGameTests.MIDDLE_ROW;

    /** The first and the last column of water of the pond, on both axes. */
    private static final int POND_FIRST = 8;

    private static final int POND_LAST = 14;

    private static final int POND_MIDDLE = 11;
    private static final int DEEP = 4;
    private static final float EAST = -90;

    private static final double SPRINT = 1.5;
    private static final double EXACT = 1.0E-6;
    private static final int DRAIN_TICKS = 20;

    /** Ticks for an animal to reach its waterline, or to be at its full speed. */
    private static final int SETTLE_TICKS = 40;

    /** The ticks between two looks of a swimmer at its stamina, and a few more. */
    private static final int CHECK_TICKS = 25;

    private static final int RETRY_TICKS = 200;

    private static final float TIRED_SHARE = 0.3F;
    private static final double RESTED_SHARE = 0.67;

    /** In 24 runs the last of four swimmers got out at one exit after 480 to 1,278 ticks. */
    private static final int SAME_EXIT_TICKS = 2_000;

    private SwimEffortGameTests() {
        throw new AssertionError("No SwimEffortGameTests instances");
    }

    // The sprint.

    /** It goes 1.5 times as far as a calm one that swims beside it. */
    public static void aHuntingVelociraptorSwimsAtOnePointFiveAfterExactlySixTicks(
            GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, FIRST, LAST, FIRST, LAST, DEEP);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur hunter = lake.swimmer(type, 1, 3, 6);
        Dinosaur calm = lake.swimmer(type, 1, 3, 17);
        Pig prey = lake.prey(LAST, 6);
        double[] start = new double[2];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.swimTo(hunter, LAST - 2, 6);
                            lake.swimTo(calm, LAST - 2, 17);
                            TestSwimmer.hunt(hunter, prey);
                            lake.assertFactor(hunter, 1);
                        })
                .thenExecuteAfter(5, () -> lake.assertFactor(hunter, 1 + (SPRINT - 1) * 5 / 6))
                .thenExecuteAfter(1, () -> lake.assertFactor(hunter, SPRINT))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            start[0] = hunter.getX();
                            start[1] = calm.getX();
                        })
                .thenExecuteAfter(
                        2 * SETTLE_TICKS,
                        () -> {
                            lake.assertFactor(hunter, SPRINT);
                            lake.assertFactor(calm, 1);
                            double way = hunter.getX() - start[0];
                            double calmWay = calm.getX() - start[1];
                            GrowthGameTests.assertNear(
                                    helper, way / calmWay, SPRINT, 0.05 * SPRINT, "the speed");
                            lake.end(hunter, calm, prey);
                        })
                .thenSucceed();
    }

    public static void whenTheHuntEndsItIsBackAtOnePointZeroWithinFourTicks(GameTestHelper helper) {
        brakesInFourTicks(helper, TestSwimmer::forgetHunt);
    }

    /** The config no longer allows the sprint that runs. The step down stays that of 1.5. */
    public static void aSwimmerBrakesInFourTicksAlsoWhenTheConfigGoesToOnePointZero(
            GameTestHelper helper) {
        brakesInFourTicks(helper, hunter -> setConfig("water.swim_sprint_factor", 1));
    }

    private static void brakesInFourTicks(GameTestHelper helper, Consumer<Dinosaur> end) {
        SwimLake lake = SwimLake.pit(helper, FIRST, LAST, FIRST, LAST, DEEP);
        Dinosaur hunter = lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, 3, MIDDLE);
        Pig prey = lake.prey(LAST, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.swimTo(hunter, LAST - 2, MIDDLE);
                            TestSwimmer.hunt(hunter, prey);
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            lake.assertFactor(hunter, SPRINT);
                            end.accept(hunter);
                        })
                .thenExecuteAfter(3, () -> lake.assertFactor(hunter, 1.125))
                .thenExecuteAfter(
                        1,
                        () -> {
                            lake.assertFactor(hunter, 1);
                            lake.end(hunter, prey);
                        })
                .thenSucceed();
    }

    /** With its prey in sight but no path it keeps its calm pace. */
    public static void aHatchlingReachesOnePointFiveInTwoTicks(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, 1);
        Dinosaur hunter =
                lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 0, POND_FIRST + 1, POND_MIDDLE);
        Pig prey = lake.prey(LAST, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> TestSwimmer.hunt(hunter, prey))
                .thenExecuteFor(5, () -> lake.assertFactor(hunter, 1))
                .thenExecute(() -> lake.swimTo(hunter, POND_LAST, POND_MIDDLE))
                .thenExecuteAfter(1, () -> lake.assertFactor(hunter, 1.25))
                .thenExecuteAfter(
                        1,
                        () -> {
                            lake.assertFactor(hunter, SPRINT);
                            lake.end(hunter, prey);
                        })
                .thenSucceed();
    }

    /** At a third of its stamina it does sprint. */
    public static void aHunterBelowAThirdOfItsStaminaKeepsOnePointZero(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, FIRST, LAST, FIRST, LAST, DEEP);
        Dinosaur hunter = lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, 3, MIDDLE);
        Pig prey = lake.prey(LAST, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.setStamina(hunter, 0.33);
                            lake.swimTo(hunter, LAST - 2, MIDDLE);
                            TestSwimmer.hunt(hunter, prey);
                        })
                .thenExecuteFor(DRAIN_TICKS, () -> lake.assertFactor(hunter, 1))
                .thenExecute(() -> lake.setStamina(hunter, 0.36))
                .thenExecuteAfter(
                        6,
                        () -> {
                            lake.assertFactor(hunter, SPRINT);
                            lake.end(hunter, prey);
                        })
                .thenSucceed();
    }

    /**
     * It goes backward when its hunt begins, so it neither speeds up nor pays for a sprint yet.
     * Then its path leads it forward, and it does both.
     */
    public static void aHunterThatSwimsBackwardDoesNotSprint(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, FIRST, LAST, FIRST, LAST, DEEP);
        Dinosaur hunter = lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, MIDDLE, MIDDLE);
        WalkScenes.face(hunter, EAST);
        Pig prey = lake.prey(LAST, MIDDLE);
        DinoMoveControl control = hunter.ownMoveControl();
        double[] calm = new double[1];
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(DRAIN_TICKS, () -> control.drive(-control.backPace(), 0, true))
                .thenExecute(() -> {
                    helper.assertTrue(control.ownMove() < 0, "it does not go backward");
                    calm[0] = SwimEffort.drainPerSecond(hunter);
                    lake.swimTo(hunter, LAST - 2, MIDDLE);
                    TestSwimmer.hunt(hunter, prey);
                    helper.assertValueEqual(
                            SwimEffort.drainPerSecond(hunter), calm[0], "the drain backward");
                })
                .thenExecuteAfter(1, () -> lake.assertFactor(hunter, 1))
                .thenWaitUntil(() -> {
                    helper.assertTrue(control.ownMove() > 0, "it does not go forward");
                    lake.assertFactor(hunter, SPRINT);
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            SwimEffort.drainPerSecond(hunter) > calm[0],
                            "its sprint costs no more");
                    lake.end(hunter, prey);
                })
                .thenSucceed();
    }

    // The stamina.

    public static void aCalmGallimimusHasHalfItsStaminaAfter1200TicksAndACalmVelociraptorToo(
            GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        Dinosaur gallimimus =
                lake.swimmer(EntityInit.GALLIMIMUS.get(), 1, POND_FIRST + 1, POND_MIDDLE);
        Dinosaur velociraptor =
                lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, POND_LAST - 1, POND_MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.setStamina(gallimimus, 1);
                            lake.setStamina(velociraptor, 1);
                        })
                .thenExecuteAfter(
                        1_200,
                        () -> {
                            lake.assertStamina(gallimimus, 101.5, 0.05 * 101.5);
                            lake.assertStamina(velociraptor, 74.5, 0.05 * 74.5);
                            lake.end(gallimimus, velociraptor);
                        })
                .thenSucceed();
    }

    /** It swims from one end of the arena to the other, and turns when it is there. */
    public static void aSprintingSwimmerHasHalfAfter600Ticks(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, FIRST, LAST, FIRST, LAST, DEEP);
        Dinosaur hunter = lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, 3, MIDDLE);
        Pig prey = lake.prey(LAST, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            TestSwimmer.hunt(hunter, prey);
                            lake.setStamina(hunter, 1);
                        })
                .thenExecuteFor(600, () -> lake.swimToAndFro(hunter))
                .thenExecute(() -> {
                    lake.assertStamina(hunter, 74.5, 0.05 * 74.5);
                    lake.end(hunter, prey);
                })
                .thenSucceed();
    }

    /** Its environment sets {@code water.calm_swim_drain_share} to 0.25. */
    public static void withAShareOfZeroPointTwoFiveACalmSwimmerLosesAQuarterIn1200Ticks(
            GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        Dinosaur swimmer = lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, POND_MIDDLE, POND_MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> lake.setStamina(swimmer, 1))
                .thenExecuteAfter(
                        1_200,
                        () -> {
                            lake.assertStamina(swimmer, 111.75, 0.05 * 37.25);
                            lake.end(swimmer);
                        })
                .thenSucceed();
    }

    /** Its environment sets {@code water.swim_sprint_factor} to 1.0. In 100 ticks it loses 5/60. */
    public static void withASprintFactorOfOnePointZeroTheFactorStaysAndTheDrainIsTheSprintDrain(
            GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, FIRST, LAST, FIRST, LAST, DEEP);
        Dinosaur hunter = lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, 3, MIDDLE);
        Pig prey = lake.prey(LAST, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.swimTo(hunter, LAST - 2, MIDDLE);
                            TestSwimmer.hunt(hunter, prey);
                            lake.setStamina(hunter, 1);
                        })
                .thenExecuteFor(100, () -> lake.assertFactor(hunter, 1))
                .thenExecute(() -> {
                    lake.assertStamina(hunter, 149 - 149 * 5 / 60.0, 149 / 120.0);
                    lake.end(hunter, prey);
                })
                .thenSucceed();
    }

    /** 162 to 148.5: 1.35 each second. A hatchling has the bar of an adult. */
    public static void aTriceratopsHatchlingThatFloatsStillFor200TicksLosesATwelfthOfItsStamina(
            GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, 5);
        Dinosaur hatchling =
                lake.swimmer(EntityInit.TRICERATOPS.get(), 0, POND_MIDDLE, POND_MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.setStamina(hatchling, 1);
                            lake.assertStamina(hatchling, 162, EXACT);
                        })
                .thenExecuteFor(RETRY_TICKS, () -> lake.assertMode(hatchling, Mode.SWIM))
                .thenExecute(() -> {
                    lake.assertStamina(hatchling, 148.5, 1.35 + EXACT);
                    lake.end(hatchling);
                })
                .thenSucceed();
    }

    /** It swims from more than 1.65 blocks on. In the pool 2 deep it does and loses its share. */
    public static void anAdultTriceratopsInWaterOneBlockTooShallowToSwimLosesNone(
            GameTestHelper helper) {
        SwimLake deep = SwimLake.pit(helper, 4, 9, POND_FIRST, POND_LAST, 2);
        SwimLake shallow = SwimLake.pit(helper, 14, 19, POND_FIRST, POND_LAST, 1);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur swimmer = deep.swimmer(type, 1, 6, POND_MIDDLE);
        Dinosaur wader = shallow.swimmer(type, 1, 16, POND_MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            deep.setStamina(swimmer, 1);
                            shallow.setStamina(wader, 1);
                        })
                .thenExecuteFor(
                        RETRY_TICKS,
                        () -> {
                            deep.assertMode(swimmer, Mode.SWIM);
                            shallow.assertMode(wader, Mode.WADE);
                        })
                .thenExecute(() -> {
                    deep.assertStamina(swimmer, 148.5, 1.35 + EXACT);
                    shallow.assertStamina(wader, 162, EXACT);
                    // A step costs it what a walk on land costs: 0.75 of 2 points.
                    DinoNeedsUtils.tickStamina(wader);
                    shallow.assertStamina(wader, 160.5, EXACT);
                    deep.end(swimmer);
                    shallow.end(wader);
                })
                .thenSucceed();
    }

    /** It is so tired that it would lie down at once on land. */
    public static void aSwimmerGetsNoStaminaBackAndDoesNotStartToRest(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.tank(helper, 5, 18, 5, 18);
        Dinosaur swimmer = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, MIDDLE, MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        BrainUtil.setMemory(swimmer, MemoryModuleTypeInit.IS_TIRED.get(), true);
        float[] last = {DinoNeedsUtils.getCurrentStamina(swimmer)};
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenExecuteFor(
                        2 * RETRY_TICKS,
                        () -> {
                            float stamina = DinoNeedsUtils.getCurrentStamina(swimmer);
                            helper.assertTrue(stamina <= last[0], "it got stamina back");
                            last[0] = stamina;
                            lake.assertRests(swimmer, false);
                        })
                .thenExecute(() -> {
                    // 20 drains of 149 / 120.
                    double before = TIRED_SHARE * 149.0;
                    lake.assertStamina(swimmer, before - 20 * 149 / 120.0, 2 * 149 / 120.0);
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    public static void anAnimalThatRestsWhenTheWaterRisesStopsItsRestAndDrains(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.tank(helper, 9, 14, 9, 14);
        lake.fill(Blocks.AIR);
        Dinosaur animal = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, MIDDLE, MIDDLE);
        lake.setStamina(animal, 0.39);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
        float[] before = new float[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(animal.isResting(), "it does not rest"))
                .thenExecuteAfter(
                        DRAIN_TICKS,
                        () -> {
                            helper.assertTrue(animal.isResting(), "it does not rest any more");
                            lake.fill(Blocks.WATER);
                        })
                .thenWaitUntil(() -> lake.assertMode(animal, Mode.SWIM))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(animal.isResting(), "it rests in deep water");
                            before[0] = DinoNeedsUtils.getCurrentStamina(animal);
                        })
                .thenExecuteFor(
                        3 * DRAIN_TICKS,
                        () -> helper.assertFalse(animal.isResting(), "it rests in deep water"))
                .thenExecute(() -> {
                    double lost = before[0] - DinoNeedsUtils.getCurrentStamina(animal);
                    GrowthGameTests.assertNear(
                            helper, lost, 3 * 149 / 120.0, 149 / 120.0 + EXACT, "the drain");
                    lake.end(animal);
                })
                .thenSucceed();
    }

    // Who looks for a bank.

    /** A tired one with no fight beside it does. */
    public static void anAnimalThatFightsInPlaceInTheWaterDoesNotSprintAndDoesNotSeekTheBank(
            GameTestHelper helper) {
        staysInTheWaterWhile(
                helper,
                (swimmer, prey) ->
                        BrainUtil.setMemory(swimmer, MemoryModuleType.ATTACK_TARGET, prey),
                false);
    }

    /** It hunts and has no prey yet, or none any more, so it has no path. */
    public static void aHunterBetweenTwoPathsDoesNotSeekTheBank(GameTestHelper helper) {
        staysInTheWaterWhile(
                helper,
                (swimmer, prey) -> {
                    TestSwimmer.makeHungry(swimmer);
                    BrainUtil.setMemory(swimmer, MemoryModuleTypeInit.HUNTING.get(), true);
                },
                false);
    }

    public static void aHuntingSwimmerBelowAThirdDoesNotSeekTheBank(GameTestHelper helper) {
        staysInTheWaterWhile(helper, TestSwimmer::hunt, true);
    }

    /** What makes a swimmer busy. */
    @FunctionalInterface
    private interface Task {
        void give(Dinosaur swimmer, Pig prey);
    }

    /** The behaviour that looks for a bank is the only one of the animal, in a pond with banks. */
    private static void staysInTheWaterWhile(GameTestHelper helper, Task task, boolean hasPath) {
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        TestSwimmer swimmer =
                lake.add(TestSwimmer.onlySeeking(helper), 1, POND_MIDDLE, POND_MIDDLE);
        Pig prey = lake.prey(LAST, LAST);
        lake.setStamina(swimmer, TIRED_SHARE);
        task.give(swimmer, prey);
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenExecuteFor(
                        5 * CHECK_TICKS,
                        () -> {
                            if (hasPath) {
                                lake.keepSwimming(swimmer, POND_MIDDLE + 1, POND_MIDDLE);
                            }
                            lake.assertFactor(swimmer, 1);
                            helper.assertFalse(swimmer.seeksBank(), "it looks for a bank");
                            helper.assertValueEqual(
                                    swimmer.searches.size(), 0, "the searches of a busy animal");
                        })
                .thenExecute(() -> {
                    helper.assertFalse(swimmer.isWaterTired(), "a busy animal is tired");
                    TestSwimmer.forgetHunt(swimmer);
                })
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecute(() -> {
                    helper.assertTrue(swimmer.isWaterTired(), "it is not tired");
                    lake.end(swimmer, prey);
                })
                .thenSucceed();
    }

    /** With its stamina full it goes to its water, on the far side of the pond. */
    public static void aTiredThirstySwimmerGoesToTheBankBeforeItsWater(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, FIRST, LAST, FIRST, LAST - 6, DEEP);
        TestSwimmer swimmer = lake.add(TestSwimmer.withNeeds(helper), 1, MIDDLE, 9);
        BlockPos water = helper.absolutePos(new BlockPos(MIDDLE, FLOOR_Y - 1, FIRST));
        TestSwimmer.makeThirsty(swimmer, water);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    lake.assertMode(swimmer, Mode.SWIM);
                    helper.assertTrue(
                            TestSwimmer.walksTo(swimmer, water), "it does not go to its water");
                })
                .thenExecute(() -> lake.setStamina(swimmer, TIRED_SHARE))
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecuteAfter(
                        3,
                        () ->
                                helper.onEachTick(() ->
                                        helper.assertFalse(
                                                swimmer.seeksBank()
                                                        && TestSwimmer.walksTo(swimmer, water),
                                                "it goes to its water first")))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    double z = LandPathGameTests.relative(helper, swimmer).z;
                    helper.assertTrue(z > LAST - 6, "it got out at z " + z);
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /**
     * The nearest bank is 8.5 blocks away. Two rounds of the drink clip take 274 ticks, and an
     * animal that stands still for 200 ticks gives its bank up. Then it looks for no bank for a
     * while.
     */
    public static void aTiredThirstySwimmerDoesNotDrinkBeforeItIsOnItsFirstBank(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 3, 20, FIRST, LAST, DEEP);
        Dinosaur swimmer = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, MIDDLE, MIDDLE);
        helper.startSequence()
                // The first tick of an animal fills its bars.
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenExecute(() -> lake.setStamina(swimmer, TIRED_SHARE))
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecute(() -> {
                    TestSwimmer.makeThirsty(swimmer, swimmer.blockPosition());
                    DinoNeedsUtils.setCurrentThirst(
                            swimmer, 0.05F * DinoNeedsUtils.getMaxThirst(swimmer));
                    helper.onEachTick(() -> {
                        boolean isInWater = swimmer.waterMode() == Mode.SWIM;
                        helper.assertValueEqual(
                                swimmer.seeksBank(), isInWater, "it looks for a bank");
                        helper.assertFalse(
                                swimmer.seeksBank() && swimmer.isDrinking(),
                                "it drinks on its way to the bank");
                    });
                })
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> lake.end(swimmer))
                .thenSucceed();
    }

    // The way to the bank.

    /** The track arena is 64 blocks long. The west bank is 30 blocks away, the east one 10. */
    public static void aTiredGallimimusSwimsToTheNearestBankTenBlocksAwayNotToTheFarOne(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 5, 45, FIRST, LAST, DEEP);
        Dinosaur swimmer = lake.dinosaur(EntityInit.GALLIMIMUS.get(), 1, 35, MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    double x = LandPathGameTests.relative(helper, swimmer).x;
                    helper.assertTrue(x > 44, "it got out at x " + x);
                    helper.assertTrue(swimmer.isWaterTired(), "it is no longer tired");
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /** Vanilla's search does not see a bank that far away, so it goes there in parts. */
    public static void aTiredSwimmerGetsToABankTwentyFiveBlocksAway(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, FIRST, 50, FIRST, LAST, DEEP);
        TestSwimmer swimmer = lake.add(TestSwimmer.withNeeds(helper), 1, 25, MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecute(() ->
                        helper.onEachTick(() -> {
                            boolean isInWater = swimmer.waterMode() == Mode.SWIM;
                            helper.assertValueEqual(
                                    swimmer.seeksBank(), isInWater, "it looks for a bank");
                        }))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    helper.assertValueEqual(swimmer.searches.size(), 1, "the runs");
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /** It lies down on the bank. At the end it may swim again, and a path goes over the water. */
    public static void itClimbsOutAndDoesNotSwimAgainUntilTwoThirds(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, FIRST, LAST, DEEP);
        Dinosaur swimmer = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, POND_MIDDLE, MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    helper.assertTrue(swimmer.isWaterTired(), "it is not tired");
                    helper.assertFalse(lake.canCross(swimmer), "a tired animal has a way");
                    helper.onEachTick(() ->
                            helper.assertFalse(
                                    swimmer.isWaterTired() && swimmer.waterMode() == Mode.SWIM,
                                    "a tired animal swims"));
                })
                .thenWaitUntil(
                        () -> helper.assertFalse(swimmer.isWaterTired(), "it is still tired"))
                .thenExecute(() -> {
                    double share =
                            DinoNeedsUtils.getCurrentStamina(swimmer)
                                    / DinoNeedsUtils.getMaxStamina(swimmer);
                    helper.assertTrue(share >= RESTED_SHARE, "it is rested at " + share);
                    helper.assertTrue(lake.canCross(swimmer), "a rested animal has no way");
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    public static void theFlagClearsOnLandAtTwoThirds(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur onLand = LandPathGameTests.walker(helper, type, new BlockPos(3, FLOOR_Y, 3), 1);
        Dinosaur swimmer = lake.swimmer(type, 1, POND_MIDDLE, POND_MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            onLand.setWaterTired(true);
                            swimmer.setWaterTired(true);
                            lake.setStamina(onLand, 0.66);
                            lake.setStamina(swimmer, 1);
                        })
                .thenExecuteFor(
                        DRAIN_TICKS,
                        () -> helper.assertTrue(onLand.isWaterTired(), "it is rested at 0.66"))
                .thenExecute(() -> lake.setStamina(onLand, 0.68))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertFalse(onLand.isWaterTired(), "it is tired at 0.68");
                            helper.assertTrue(swimmer.isWaterTired(), "a swimmer is rested");
                            lake.end(onLand, swimmer);
                        })
                .thenSucceed();
    }

    /** The prey stands on the bank. It ends the bank search and then bites. */
    public static void aBankSearchEndsInTheTickInWhichAFightStarts(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        TestSwimmer swimmer =
                lake.add(TestSwimmer.withNeeds(helper), 1, POND_FIRST + 2, POND_MIDDLE);
        Pig prey = lake.prey(POND_LAST + 2, POND_MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertTrue(swimmer.seeksBank(), "its way has an end already");
                            BrainUtil.setMemory(swimmer, MemoryModuleType.ATTACK_TARGET, prey);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(swimmer.isWaterTired(), "it is no longer tired");
                            helper.onEachTick(() ->
                                    helper.assertFalse(
                                            swimmer.seeksBank(), "it looks for a bank in a fight"));
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                prey.getHealth() < prey.getMaxHealth(),
                                "it does not bite its prey"))
                .thenExecute(() -> lake.end(swimmer, prey))
                .thenSucceed();
    }

    /** The tank has no bank. It looks again {@value #RETRY_TICKS} ticks later. */
    public static void afterAFailedSearchAThirstySwimmerMayWalkToItsWater(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.tank(helper, 3, 20, 3, 20);
        TestSwimmer swimmer = lake.add(TestSwimmer.withNeeds(helper), 1, 5, MIDDLE);
        BlockPos water =
                helper.absolutePos(new BlockPos(20, FLOOR_Y + SwimLake.TANK_DEPTH - 1, MIDDLE));
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertValueEqual(swimmer.searches.size(), 1, "searches"))
                .thenExecute(() -> {
                    helper.assertFalse(swimmer.seeksBank(), "the search goes on");
                    helper.assertTrue(swimmer.isWaterTired(), "it is not tired");
                    TestSwimmer.makeThirsty(swimmer, water);
                })
                .thenExecuteAfter(
                        DRAIN_TICKS,
                        () ->
                                helper.assertTrue(
                                        TestSwimmer.walksTo(swimmer, water),
                                        "it does not go there"))
                .thenWaitUntil(
                        () -> helper.assertValueEqual(swimmer.searches.size(), 2, "searches"))
                .thenExecute(() -> {
                    long wait = swimmer.searches.get(1) - swimmer.searches.get(0);
                    helper.assertValueEqual(wait, (long) RETRY_TICKS, "the wait");
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /** It goes on to its walk target, so that it does not stop on the edge. */
    public static void theBankSearchEndsOnArrival(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        TestSwimmer swimmer =
                lake.add(TestSwimmer.withNeeds(helper), 1, POND_LAST - 1, POND_MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecute(() ->
                        helper.onEachTick(() -> {
                            boolean isInWater = swimmer.waterMode() == Mode.SWIM;
                            helper.assertValueEqual(
                                    swimmer.seeksBank(), isInWater, "it looks for a bank");
                        }))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.assertOnBank(swimmer);
                            helper.assertTrue(swimmer.isWaterTired(), "it is no longer tired");
                            lake.end(swimmer);
                        })
                .thenSucceed();
    }

    /** A walk has a longest time, and it can end while the animal is half out of the water. */
    public static void aBankSearchGoesOnWhenItsWalkEndsInTheClimb(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        TestSwimmer swimmer =
                lake.add(TestSwimmer.withNeeds(helper), 1, POND_LAST - 1, POND_MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(swimmer.isClimbingOut(), "it does not climb"))
                .thenExecute(() -> {
                    helper.assertTrue(swimmer.seeksBank(), "it does not look for a bank");
                    swimmer.getNavigation().stop();
                    BrainUtil.clearMemory(swimmer, MemoryModuleType.WALK_TARGET);
                    helper.onEachTick(() -> {
                        boolean isInWater = swimmer.waterMode() == Mode.SWIM;
                        helper.assertValueEqual(
                                swimmer.seeksBank(), isInWater, "it looks for a bank");
                    });
                })
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    helper.assertValueEqual(swimmer.searches.size(), 1, "the searches");
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /** It has no stamina at the end, and still goes where it wants. */
    public static void inALakeWithNoBankItKeepsItsGoalAndSearchesOncePer200Ticks(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.tank(helper, FIRST, LAST, FIRST, LAST);
        TestSwimmer swimmer = lake.add(TestSwimmer.withNeeds(helper), 1, 3, MIDDLE);
        BlockPos goal =
                helper.absolutePos(
                        new BlockPos(LAST - 1, FLOOR_Y + SwimLake.TANK_DEPTH - 1, MIDDLE));
        lake.setStamina(swimmer, 0.05);
        WalkTarget walk = new WalkTarget(goal, 1, 1);
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                // The first look comes within 20 ticks. A sixth one must not fall into the time.
                .thenExecuteFor(
                        5 * RETRY_TICKS - DRAIN_TICKS,
                        () -> {
                            if (!BrainUtil.hasMemory(swimmer, MemoryModuleType.WALK_TARGET)) {
                                BrainUtil.setMemory(swimmer, MemoryModuleType.WALK_TARGET, walk);
                            }
                            helper.assertTrue(
                                    TestSwimmer.walksTo(swimmer, goal),
                                    "it lost its goal at " + swimmer.position());
                            helper.assertTrue(
                                    DinoNeedsUtils.getCurrentStamina(swimmer) >= 0,
                                    "it has less than no stamina");
                        })
                .thenExecute(() -> {
                    lake.assertStamina(swimmer, 0, EXACT);
                    helper.assertTrue(
                            swimmer.position().closerThan(Vec3.atCenterOf(goal), 3),
                            "it is at " + swimmer.position());
                    helper.assertValueEqual(swimmer.searches.size(), 5, "the searches");
                    for (int i = 1; i < swimmer.searches.size(); i++) {
                        long wait = swimmer.searches.get(i) - swimmer.searches.get(i - 1);
                        helper.assertValueEqual(wait, (long) RETRY_TICKS, "the wait");
                    }
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /** Their numbers differ by 20, so all of them look in the same tick. */
    public static void twentyTiredSwimmersWithTheSameIdPhaseStartAtMostTwoSearchesInOneTick(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.tank(helper, FIRST, LAST, FIRST, LAST);
        List<TestSwimmer> swimmers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            TestSwimmer swimmer = TestSwimmer.onlySeeking(helper);
            swimmer.setId(1_000_000 + 20 * i);
            swimmers.add(lake.add(swimmer, 1, 4 + i % 5 * 4, 4 + i / 5 * 4));
            lake.setStamina(swimmer, TIRED_SHARE);
        }
        helper.startSequence()
                .thenWaitUntil(() ->
                        swimmers.forEach(each ->
                                helper.assertFalse(
                                        each.searches.isEmpty(), "one has not looked yet")))
                .thenExecute(() -> {
                    Map<Long, Integer> searches = new LinkedHashMap<>();
                    swimmers.forEach(
                            each -> searches.merge(each.searches.getFirst(), 1, Integer::sum));
                    helper.assertValueEqual(
                            List.copyOf(searches.values()),
                            Collections.nCopies(10, 2),
                            "the searches in a tick");
                    lake.end(swimmers.toArray(Entity[]::new));
                })
                .thenSucceed();
    }

    /** The banks are 2 and 3 blocks above the floor in turn, with one gap in the east. */
    public static void onAnUnevenBankATiredSwimmerGetsOutAtTheOnlyLowPlace(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 5, 18, 5, 18, DEEP);
        lake.raiseBanks();
        for (int x = 5; x <= 18; x += 2) {
            lake.fill(
                    new BlockPos(x, FLOOR_Y + 2, 3), new BlockPos(x, FLOOR_Y + 2, 4), Blocks.STONE);
        }
        lake.openBank(19, 20, 16, 16);
        Dinosaur swimmer = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, 8, 7);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    helper.assertTrue(swimmer.isWaterTired(), "it is not tired");
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /**
     * The exit is one block wide, and a tired animal lies down in it as soon as it is out. No rule
     * of the game is made for that. The push between bodies holds a mate back in the water, and it
     * also moves the lying one on until there is room. The scene watches that this goes on working:
     * each of the four gets out. A rested one may swim again, so they need not be out together.
     */
    public static void fourTiredSwimmersGetOutAtTheSameExit(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 5, 18, 5, 18, DEEP);
        lake.raiseBanks();
        lake.openBank(19, 20, MIDDLE, MIDDLE);
        List<Dinosaur> swimmers = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Dinosaur swimmer =
                    lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, 9 + i % 3 * 3, 9 + i / 3 * 5);
            lake.setStamina(swimmer, TIRED_SHARE);
            swimmers.add(swimmer);
        }
        Set<Dinosaur> gotOut = new HashSet<>();
        helper.onEachTick(() -> {
            swimmers.stream().filter(each -> each.waterMode() == Mode.LAND).forEach(gotOut::add);
            helper.assertTrue(
                    gotOut.size() == swimmers.size() || helper.getTick() <= SAME_EXIT_TICKS,
                    "only " + gotOut.size() + " of them got out");
        });
        helper.startSequence()
                .thenWaitUntil(() -> swimmers.forEach(each -> lake.assertMode(each, Mode.SWIM)))
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                gotOut.size(), swimmers.size(), "the animals that got out"))
                .thenExecute(() -> lake.end(swimmers.toArray(Entity[]::new)))
                .thenSucceed();
    }

    /** The fence stands in the water before the near bank. The open one is three times as far. */
    public static void aTiredSwimmerGoesToTheOpenBankNotToTheOneBehindAnElectricFence(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 4, 20, 3, 20, DEEP);
        lake.raiseBanks();
        lake.openBank(2, 3, 3, 20);
        lake.openBank(21, 22, 3, 20);
        int fence = 19;
        lake.placeFence(fence, 3, MIDDLE, 20);
        Dinosaur swimmer = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, 16, MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenExecute(() ->
                        helper.onEachTick(() ->
                                helper.assertTrue(
                                        LandPathGameTests.relative(helper, swimmer).x < fence,
                                        "it went through the fence")))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    double x = LandPathGameTests.relative(helper, swimmer).x;
                    helper.assertTrue(x < 5, "it got out at x " + x);
                    helper.assertValueEqual(
                            swimmer.getHealth(), swimmer.getMaxHealth(), "its health");
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    /** It is on its way to a ledge when it gets tired, and goes on to the same one. */
    public static void aTiredSwimmerGoesOnWithTheWayOfItsClimbOut(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 3, 20, 3, 20, DEEP);
        Dinosaur swimmer = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), 1, 13, 10);
        BlockPos[] ledge = new BlockPos[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    lake.assertMode(swimmer, Mode.SWIM);
                    helper.assertTrue(
                            swimmer.getNavigation().isInProgress()
                                    && !BrainUtil.hasMemory(swimmer, MemoryModuleType.WALK_TARGET),
                            "it does not go to a ledge");
                })
                .thenExecute(() -> {
                    ledge[0] = swimmer.getNavigation().getPath().getTarget();
                    lake.setStamina(swimmer, TIRED_SHARE);
                })
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecuteAfter(
                        2,
                        () ->
                                helper.assertTrue(
                                        TestSwimmer.walksTo(swimmer, ledge[0]),
                                        "it goes to another ledge"))
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> lake.end(swimmer))
                .thenSucceed();
    }

    /** Its follow rule must not take the walk over: each time costs a search for another bank. */
    public static void aTiredCalfGoesToTheBankNotToItsParent(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 3, 20, 3, 20, DEEP);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur parent = lake.swimmer(type, 1, 7, MIDDLE);
        Dinosaur calf = lake.dinosaur(type, 0.1, 13, MIDDLE);
        UUID family = UUID.randomUUID();
        parent.setDinoFamilyUuid(family);
        calf.setDinoFamilyUuid(family);
        WalkTarget[] walk = new WalkTarget[1];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(TestSwimmer.walksAfter(calf, parent), "it stays away"))
                .thenExecute(() -> lake.setStamina(calf, TIRED_SHARE))
                .thenWaitUntil(() -> helper.assertTrue(calf.seeksBank(), "it does not look"))
                .thenExecuteAfter(
                        2, () -> walk[0] = BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET))
                .thenExecuteFor(
                        100,
                        () -> {
                            helper.assertFalse(
                                    TestSwimmer.walksAfter(calf, parent), "it goes back");
                            helper.assertTrue(
                                    BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET)
                                            == walk[0],
                                    "it has another way");
                        })
                .thenWaitUntil(() -> lake.assertOnBank(calf))
                .thenExecute(() -> lake.end(calf, parent))
                .thenSucceed();
    }

    // The search by rays.

    /**
     * Round the tank is the floor of the arena, 2 blocks below the surface. A Triceratops swims in
     * 2 blocks of water and wades in one, as on the shelf.
     */
    public static void aShelfInTheWaterIsABankAndDryGroundBehindTheWallIsNone(
            GameTestHelper helper) {
        SwimLake lake = SwimLake.tank(helper, 5, 18, 5, 18);
        Dinosaur swimmer = lake.swimmer(EntityInit.TRICERATOPS.get(), 1, 8, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.assertMode(swimmer, Mode.SWIM);
                            // The blocks of a test beside this one stay, and can be a bank.
                            helper.assertTrue(
                                    SwimEffort.findBanks(swimmer).stream()
                                            .map(Vec3::atCenterOf)
                                            .noneMatch(helper.getBounds()::contains),
                                    "a bank in the tank or behind its wall");
                            lake.fill(
                                    new BlockPos(13, FLOOR_Y, 5),
                                    new BlockPos(18, FLOOR_Y, 18),
                                    Blocks.STONE);
                            List<BlockPos> banks = SwimEffort.findBanks(swimmer);
                            helper.assertFalse(banks.isEmpty(), "the shelf is no bank");
                            BlockPos shelf = lake.relative(banks.getFirst());
                            helper.assertTrue(
                                    shelf.getX() >= 13 && shelf.getX() <= 18, "it is at " + shelf);
                            helper.assertValueEqual(shelf.getY(), FLOOR_Y + 1, "its height");
                            lake.end(swimmer);
                        })
                .thenSucceed();
    }

    /**
     * Its environment sets {@code water.bank_search_radius} to 64, farther than the chunks of the
     * arena. A chunk beside them, at another distance each time, is loaded and does not tick.
     */
    public static void aBankInAChunkThatDoesNotTickIsNotFoundAndNoChunkLoads(
            GameTestHelper helper) {
        SwimLake lake = SwimLake.tank(helper, 9, 14, 9, 14);
        Dinosaur swimmer = lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, MIDDLE, MIDDLE);
        ServerLevel level = helper.getLevel();
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lake.assertMode(swimmer, Mode.SWIM);
                            BlockPos middle =
                                    lake.relative(swimmer.blockPosition())
                                            .atY(FLOOR_Y + SwimLake.TANK_DEPTH);
                            int still = 2;
                            while (level.isPositionEntityTicking(
                                    helper.absolutePos(middle.east(still)))) {
                                still += 2;
                            }
                            helper.assertTrue(still < 64, "all chunks in reach tick");
                            helper.assertTrue(
                                    level.isLoaded(helper.absolutePos(middle.east(still))),
                                    "the chunk beside is not loaded");
                            // The blocks of a test beside this one stay, and can be a bank.
                            List<BlockPos> before = SwimEffort.findBanks(swimmer);
                            int chunks = level.getChunkSource().getLoadedChunksCount();
                            lake.placeIsland(middle.east(still + 2));
                            helper.assertValueEqual(
                                    SwimEffort.findBanks(swimmer), before, "far banks");
                            helper.assertValueEqual(
                                    level.getChunkSource().getLoadedChunksCount(),
                                    chunks,
                                    "the loaded chunks");
                            // Between the tank and the wall of the arena.
                            lake.placeIsland(middle.east(6));
                            helper.assertValueEqual(
                                    SwimEffort.findBanks(swimmer).getFirst(),
                                    helper.absolutePos(middle.east(6)),
                                    "the bank in a chunk that ticks");
                            lake.end(swimmer);
                        })
                .thenSucceed();
    }

    // The save.

    public static void theTiredFlagSurvivesSaveAndLoad(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur swimmer = lake.dinosaur(type, 1, POND_MIDDLE, POND_MIDDLE);
        lake.setStamina(swimmer, TIRED_SHARE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecute(() -> {
                    CompoundTag saved = GrowthGameTests.save(helper, swimmer);
                    Dinosaur loaded = GrowthGameTests.load(helper, type, saved);
                    helper.assertTrue(loaded.isWaterTired(), "it is no longer tired");
                    helper.assertFalse(loaded.seeksBank(), "it looks for a bank from the save");
                    lake.end(swimmer, loaded);
                })
                .thenSucceed();
    }

    @SuppressWarnings("unchecked")
    private static void setConfig(String path, double value) {
        Object entry = NublarConfig.SERVER_SPEC.getValues().get(path);
        ((ModConfigSpec.ConfigValue<Double>) entry).set(value);
        RuleReloads.changed();
    }
}
