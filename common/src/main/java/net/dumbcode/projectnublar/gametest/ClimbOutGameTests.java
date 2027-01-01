package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.GroupBehaviour;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the climb-out (F2.1): a swimmer swims to a dry ledge and kicks itself onto it. Run a
 * test with {@code /test run projectnublar:<name>}, where the name is the method name in lower
 * case.
 *
 * <p>The pond is a pit of 7 x 7 blocks in the floor of the arena, with water 3 blocks deep, so the
 * floor is the bank. An adult Tyrannosaurus swims in it with its feet just at the ground. In most
 * of the tests the climb-out is its only behaviour.
 */
public final class ClimbOutGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    private static final Pit POND = new Pit(8, 14, 8, 14);

    /** The circle of an adult Tyrannosaurus is 10 blocks wide, and with its box it needs 11.6. */
    private static final Pit WIDE_POND = new Pit(3, 14, 5, 17);

    /** A part of the raised bank, 4 blocks wide ({@link #raiseBank}). */
    private static final Pit EAST_LOW_PLACE = new Pit(15, 17, 11, 14);

    /** From one side wall of the arena to the other, so there is no way round it. */
    private static final Pit RIVER = new Pit(10, 14, 1, 22);

    private static final int DEPTH = 3;

    /** An animal of this size has the room for its circle in the pond. */
    private static final double YOUNG_SIZE = 0.4;

    /** The highest water block, with the bank top 1 block or 2 blocks above its top. */
    private static final int WATER_Y = FLOOR_Y - 2;

    private static final int LOW_WATER_Y = FLOOR_Y - 3;

    private static final BlockPos MIDDLE = new BlockPos(11, WATER_Y - 2, 11);

    /** The free block on top of the bank, east of the middle of the pond. */
    private static final BlockPos EAST_LEDGE = new BlockPos(POND.lastX + 1, FLOOR_Y, 11);

    /** Over a bank with a roof this high there is no room for a Tyrannosaurus that ducks. */
    private static final int ROOF_Y = FLOOR_Y + 2;

    /** Ticks for an animal to come to rest at its waterline. */
    private static final int FLOAT_TICKS = 40;

    /** How long a test watches that no kick starts: two searches. */
    private static final int WATCH_TICKS = 220;

    private static final int KICK_TICKS = 10;
    private static final int RUN_TICKS = 600;
    private static final int WAIT_TICKS = 200;
    private static final int TICK_TOLERANCE = 3;
    private static final int MAX_PATH_TESTS = 6;

    /** The rise of an adult Tyrannosaurus from the ground of the pond: 4 blocks in 7 ticks. */
    private static final double RISE_PER_TICK = 4.0 / 7;

    /** Its rise from its waterline, over deeper water: 4.19 blocks in 7 ticks. */
    private static final double LONG_RISE_PER_TICK = 0.6;

    private static final double STAND_REACH = 0.05;
    private static final double BANK_GAP = 0.1;
    private static final double TOLERANCE = 1.0E-4;

    /** A path of an adult Tyrannosaurus ends up to 1 block before its goal. */
    private static final double ARRIVAL_BLOCKS = 1.6;

    /** The length of an adult Gallimimus, in blocks. */
    private static final double GALLIMIMUS_LENGTH = 5.15;

    /** The part of its food with which an animal hunts. */
    private static final float HUNGRY_SHARE = 0.5F;

    private ClimbOutGameTests() {
        throw new AssertionError("No ClimbOutGameTests instances");
    }

    /** It falls in, and it has all its behaviours. */
    public static void anAdultTyrannosaurusInAThreeDeepPondClimbsOutWithin600Ticks(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        POND.dig(helper, WATER_Y);
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur animal = GrowthGameTests.spawn(helper, type, MIDDLE.atY(FLOOR_Y), 1);
        animal.setNoAi(false);
        MoveMetrics.noStandingTurn(helper, animal);
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenWaitUntil(() -> assertOnBank(helper, animal))
                .thenExecute(() -> end(helper, animal))
                .thenSucceed();
    }

    /**
     * The feed rung runs in place of the idle one, and it has a climb of its own. This animal has
     * nothing that works its gates out, so the one that the test opens stays open.
     */
    public static void aSwimmerInFeedWithNoPathClimbsOut(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        Climber animal = Climber.spawn(helper, MIDDLE);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.FEED_DUE.get(), true);
        helper.onEachTick(() -> {
            if (animal.tickCount > 1) {
                helper.assertValueEqual(animal.activity(), DinoActivity.FEED, "its rung");
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenWaitUntil(() -> assertOnBank(helper, animal))
                .thenExecute(() -> end(helper, animal))
                .thenSucceed();
    }

    /** It floats with its feet 3.08 under the surface, so its way up is the longest one. */
    public static void anAdultTyrannosaurusInAFourDeepPondClimbsOutWithALongRise(
            GameTestHelper helper) {
        POND.dig(helper, WATER_Y, DEPTH + 1);
        Climber animal = Climber.spawn(helper, MIDDLE);
        KickWatch watch = new KickWatch(helper, animal, LONG_RISE_PER_TICK);
        double[] startFeet = new double[1];
        helper.onEachTick(() -> {
            if (operation(animal) == MoveOperation.NONE && watch.kickTick < 0) {
                startFeet[0] = feet(helper, animal);
            }
            watch.look();
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(watch.kickTick >= 0, "no kick started"))
                .thenExecuteAfter(
                        KICK_TICKS,
                        () -> {
                            double rise = FLOOR_Y - startFeet[0];
                            helper.assertTrue(rise > 4.1, "it rose only " + rise + " blocks");
                            assertNoOperation(helper, animal);
                            assertOnBank(helper, animal);
                            end(helper, animal);
                        })
                .thenSucceed();
    }

    /** Each tick of the kick: the feet, the box and the rise. */
    public static void itStandsOnTheBankWithinTenTicksOfTheKickAndNeverOverlapsIt(
            GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        Climber animal = Climber.spawn(helper, MIDDLE);
        KickWatch watch = new KickWatch(helper, animal);
        helper.onEachTick(watch::look);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(watch.kickTick >= 0, "no kick started"))
                .thenExecuteAfter(
                        KICK_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    operation(animal), MoveOperation.NONE, "the operation");
                            assertOnBank(helper, animal);
                            end(helper, animal);
                        })
                .thenSucceed();
    }

    public static void aBankTwoBlocksAboveTheWaterBlockIsNotClimbed(GameTestHelper helper) {
        POND.dig(helper, LOW_WATER_Y);
        Climber animal = Climber.spawn(helper, MIDDLE.below());
        helper.onEachTick(() -> assertNoOperation(helper, animal));
        helper.startSequence()
                .thenExecuteAfter(FLOAT_TICKS, () -> goOverEastLedge(helper, animal))
                .thenExecuteAfter(
                        WATCH_TICKS,
                        () -> {
                            assertSwims(helper, animal);
                            end(helper, animal);
                        })
                .thenSucceed();
    }

    /** The same animal at the same place gets out when the roof over the bank is gone. */
    public static void aStoneBlockOverTheLedgeGivesNoKickAndNoOperation(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        fillRoof(helper, Blocks.STONE);
        Climber animal = Climber.spawn(helper, MIDDLE);
        boolean[] isRoofed = {true};
        helper.onEachTick(() -> {
            if (isRoofed[0]) {
                assertNoOperation(helper, animal);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(FLOAT_TICKS, () -> goOverEastLedge(helper, animal))
                .thenExecuteAfter(
                        WATCH_TICKS,
                        () -> {
                            assertSwims(helper, animal);
                            isRoofed[0] = false;
                            fillRoof(helper, Blocks.AIR);
                        })
                .thenWaitUntil(() -> assertOnBank(helper, animal))
                .thenExecute(() -> end(helper, animal))
                .thenSucceed();
    }

    /** After 600 ticks with no ledge it gives up, waits 200 ticks and looks again. */
    public static void aPondWithNoLedgeStopsTheSearchAfter600Ticks(GameTestHelper helper) {
        POND.dig(helper, LOW_WATER_Y);
        Climber animal = Climber.spawn(helper, MIDDLE.below());
        helper.startSequence()
                .thenWaitUntil(() -> assertSearches(helper, animal, true))
                .thenExecuteFor(
                        RUN_TICKS - TICK_TOLERANCE, () -> assertSearches(helper, animal, true))
                .thenExecuteAfter(2 * TICK_TOLERANCE, () -> assertSearches(helper, animal, false))
                .thenExecuteFor(
                        WAIT_TICKS - 3 * TICK_TOLERANCE,
                        () -> assertSearches(helper, animal, false))
                .thenExecuteAfter(4 * TICK_TOLERANCE, () -> assertSearches(helper, animal, true))
                .thenExecute(() -> {
                    helper.assertValueEqual(animal.searches, 0, "paths to no ledge");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /**
     * The roof over the whole bank leaves many ledges that no path reaches. With no roof the first
     * test finds the bank: the hollow under the floor of the arena, below the surface, takes none.
     */
    public static void oneSearchRunsAtMostSixPathTests(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        fillRoof(helper, Blocks.STONE);
        Climber animal = Climber.spawn(helper, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        FLOAT_TICKS,
                        () -> {
                            assertSwims(helper, animal);
                            // Only the test asks: a search of its own would be the one of its tick.
                            animal.removeFreeWill();
                            int before = animal.searches;
                            Path way = findPathToLedge(animal);
                            helper.assertTrue(way == null, "a way: " + way);
                            int tests = animal.searches - before;
                            helper.assertTrue(
                                    tests >= 1 && tests <= MAX_PATH_TESTS,
                                    "the path tests: " + tests);
                        })
                // After a path that failed the animal looks for no other goal in the same tick.
                .thenExecuteAfter(
                        1,
                        () -> {
                            fillRoof(helper, Blocks.AIR);
                            int before = animal.searches;
                            helper.assertTrue(
                                    findPathToLedge(animal) != null, "no ledge with no roof");
                            helper.assertValueEqual(
                                    animal.searches - before, 1, "the path tests with no roof");
                            end(helper, animal);
                        })
                .thenSucceed();
    }

    /** The pads break under an animal, so none of them is a ledge, and the bank is too high. */
    public static void aLilyPadIsNoLedge(GameTestHelper helper) {
        POND.dig(helper, LOW_WATER_Y);
        POND.fill(helper, LOW_WATER_Y + 1, 0, Blocks.LILY_PAD);
        Climber animal = Climber.spawn(helper, MIDDLE.below());
        helper.startSequence()
                .thenExecuteAfter(
                        FLOAT_TICKS,
                        () -> {
                            assertSwims(helper, animal);
                            Path way = findPathToLedge(animal);
                            helper.assertTrue(way == null, "a way: " + way);
                            helper.assertValueEqual(animal.searches, 0, "paths to a pad");
                            end(helper, animal);
                        })
                .thenSucceed();
    }

    /** In a hunt its path leads over the bank, and the search for a ledge does not run. */
    public static void aHunterClimbsOutAfterPreyOnTheBank(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        POND.dig(helper, WATER_Y);
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur hunter = GrowthGameTests.spawn(helper, type, MIDDLE.atY(FLOOR_Y), 1);
        hunter.setNoAi(false);
        MoveMetrics.noStandingTurn(helper, hunter);
        DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY_SHARE * DinoNeedsUtils.getMaxHunger(hunter));
        Pig prey = helper.spawnWithNoFreeWill(EntityTypes.PIG, EAST_LEDGE.east(5));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertSwims(helper, hunter);
                    helper.assertTrue(hunter.getTarget() == prey, "it does not hunt the pig");
                })
                .thenWaitUntil(() -> assertOnBank(helper, hunter))
                .thenExecute(() -> {
                    helper.assertTrue(hunter.getTarget() == prey, "the hunt ended before");
                    prey.discard();
                    end(helper, hunter);
                })
                .thenSucceed();
    }

    /** It has no other path search than the one for its walk, and it goes on to the goal. */
    public static void anAnimalWithAPathOverTheBankClimbsOutWithoutTheSearch(
            GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        Climber animal = Climber.spawn(helper, MIDDLE);
        KickWatch watch = new KickWatch(helper, animal);
        BlockPos goal = EAST_LEDGE.east(4);
        int[] searches = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenExecute(() -> {
                    Path path = LandPathGameTests.findPath(helper, animal, goal);
                    helper.assertTrue(path.canReach(), "no way over the bank");
                    searches[0] = animal.searches;
                    helper.onEachTick(watch::look);
                })
                .thenWaitUntil(() -> {
                    assertSearches(helper, animal, false);
                    assertStandsNear(helper, animal, goal);
                })
                .thenExecute(() -> {
                    helper.assertTrue(watch.kickTick >= 0, "it got out with no kick");
                    helper.assertValueEqual(animal.searches, searches[0], "the path searches");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /** The river goes from one wall to the other, 5 blocks wide. The walk keeps its one path. */
    public static void aTyrannosaurusCrossesARiverBetweenBanksOnOnePath(GameTestHelper helper) {
        RIVER.dig(helper, WATER_Y);
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur animal = LandPathGameTests.walker(helper, type, LandPathGameTests.START, 1);
        MoveMetrics.noStandingTurn(helper, animal);
        BlockPos goal = new BlockPos(RIVER.lastX + 5, FLOOR_Y, LandPathGameTests.MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path path = LandPathGameTests.findPath(helper, animal, goal);
                            helper.assertTrue(path.canReach(), "no way over the river");
                            helper.onEachTick(() ->
                                    helper.assertTrue(
                                            animal.getNavigation().getPath() == path,
                                            "it lost its path at "
                                                    + LandPathGameTests.relative(helper, animal)));
                        })
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenWaitUntil(() -> assertStandsNear(helper, animal, goal))
                .thenExecute(() -> {
                    animal.discard();
                    RIVER.close(helper);
                })
                .thenSucceed();
    }

    /** Its path leads over the bank, and the climb takes its narrow body up. */
    public static void aVelociraptorWithAPathOverTheBankClimbsOut(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        POND.dig(helper, WATER_Y);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur animal = LandPathGameTests.walker(helper, type, MIDDLE, 1);
        MoveMetrics.noStandingTurn(helper, animal);
        BlockPos goal = EAST_LEDGE.east(4);
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenExecute(() -> {
                    Path path = LandPathGameTests.findPath(helper, animal, goal);
                    helper.assertTrue(path.canReach(), "no way over the bank");
                })
                .thenWaitUntil(() -> assertStandsNear(helper, animal, goal))
                .thenExecute(() -> end(helper, animal))
                .thenSucceed();
    }

    // Banks that are not flat.

    /**
     * The water is 3 blocks deep and level with the bank. Round the whole pond it is 1 block deep:
     * the edge of that rim is 2 blocks over the feet, and the step of the animal is 1 block.
     */
    public static void aTyrannosaurusClimbsOutOverARimUnderWater(GameTestHelper helper) {
        int waterY = FLOOR_Y - 1;
        POND.dig(helper, waterY);
        for (int y = waterY - DEPTH + 1; y < waterY; y++) {
            POND.fill(helper, y, 0, Blocks.STONE);
            new Pit(9, 13, 9, 13).fill(helper, y, 0, Blocks.WATER);
        }
        climbsOut(helper, Climber.spawn(helper, MIDDLE.above()));
    }

    /**
     * The nearest ledge lies beside the high bank, where its body has no room. It lies beside the
     * way of the animal too.
     */
    public static void aSwimmerBesideAHighBankClimbsOutAtTheLowPlace(GameTestHelper helper) {
        WIDE_POND.dig(helper, WATER_Y);
        raiseBank(helper, WIDE_POND);
        EAST_LOW_PLACE.clear(helper);
        climbsOut(helper, Climber.spawn(helper, MIDDLE.north(2)));
    }

    /**
     * The wall stands in the water, and its end leaves 7 blocks free. The water is level with the
     * bank.
     */
    public static void aSwimmerGoesRoundAWallToTheNearestLedge(GameTestHelper helper) {
        WIDE_POND.dig(helper, FLOOR_Y - 1);
        raiseBank(helper, WIDE_POND);
        new Pit(15, 17, 8, 10).clear(helper);
        Pit wall = new Pit(8, 8, WIDE_POND.firstZ, 10);
        for (int y = WATER_Y - DEPTH + 1; y <= FLOOR_Y + 1; y++) {
            wall.fill(helper, y, 0, Blocks.STONE);
        }
        climbsOut(helper, Climber.spawn(helper, new BlockPos(5, FLOOR_Y - 2, 12)));
    }

    /** The west bank has 7 ledges under a roof. All of them are nearer than the good one. */
    public static void sixBadLedgesDoNotHideAGoodOne(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        raiseBank(helper);
        new Pit(7, 7, 8, 14).fill(helper, FLOOR_Y, 0, Blocks.AIR);
        EAST_LOW_PLACE.clear(helper);
        climbsOut(helper, Climber.spawn(helper, MIDDLE.west(2)));
    }

    /** A path goes over the nearest ledge, but a shulker on it leaves no room for the kick. */
    public static void aLedgeThatRefusesTheKickIsNotTakenAgain(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        raiseBank(helper);
        new Pit(15, 17, 11, 12).clear(helper);
        new Pit(5, 7, 9, 13).clear(helper);
        for (int z = 11; z <= 12; z++) {
            Shulker shulker =
                    helper.spawnWithNoFreeWill(EntityTypes.SHULKER, new BlockPos(15, FLOOR_Y, z));
            helper.runBeforeTestEnd(shulker::discard);
        }
        Climber animal = Climber.spawn(helper, MIDDLE.east());
        List<BlockPos> goals = noteGoals(helper, animal);
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenWaitUntil(() -> assertOnBank(helper, animal))
                .thenExecute(() -> {
                    int eastBank = helper.absolutePos(EAST_LEDGE).getX();
                    long tries = goals.stream().filter(goal -> goal.getX() >= eastBank).count();
                    helper.assertValueEqual(tries, 1L, "the walks to the shulkers");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /**
     * Something holds it in the middle of the pond, so its walk ends there. The three tries of that
     * walk are new paths to the same ledge.
     */
    public static void aWalkThatGetsNowhereLeadsToAnotherLedge(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        Climber animal = Climber.spawn(helper, MIDDLE);
        List<BlockPos> goals = noteGoals(helper, animal);
        Vec3 place = animal.position();
        helper.onEachTick(() -> animal.setPos(place.x, animal.getY(), place.z));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                goals.stream().distinct().count() >= 2, "goals: " + goals))
                .thenExecute(() -> {
                    helper.assertTrue(goals.size() <= 5, "the same ledge again: " + goals);
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /** The low place has 4 ledges, and a roof 2 blocks above them that goes later. */
    public static void ledgesThatAllFailedAreTriedAgain(GameTestHelper helper) {
        POND.dig(helper, LOW_WATER_Y);
        Pit lowPlace = new Pit(15, 15, 11, 14);
        lowPlace.fill(helper, FLOOR_Y - 1, 0, Blocks.AIR);
        lowPlace.fill(helper, FLOOR_Y + 1, 0, Blocks.STONE);
        Climber animal = Climber.spawn(helper, MIDDLE.below());
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(animal.searches >= 1, "it did not search yet"))
                .thenExecute(() -> {
                    assertNoOperation(helper, animal);
                    lowPlace.fill(helper, FLOOR_Y + 1, 0, Blocks.AIR);
                })
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                operation(animal), MoveOperation.CLIMB_OUT, "the operation"))
                .thenExecute(() -> {
                    lowPlace.fill(helper, FLOOR_Y - 1, 0, Blocks.STONE);
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /** The other one stands at the edge of the ledge, where an animal stops after its climb. */
    public static void anotherAnimalOnTheLedgeDoesNotKeepASwimmerInTheWater(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        POND.dig(helper, WATER_Y);
        raiseBank(helper);
        EAST_LOW_PLACE.clear(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur other = LandPathGameTests.walker(helper, type, EAST_LEDGE.south(), 1);
        other.setPos(other.position().subtract(1 - BANK_GAP, 0, 0));
        Dinosaur swimmer = GrowthGameTests.spawn(helper, type, MIDDLE.offset(-2, 0, 1), 1);
        swimmer.setNoAi(false);
        MoveMetrics.noStandingTurn(helper, swimmer);
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, swimmer))
                .thenWaitUntil(() -> assertOnBank(helper, swimmer))
                .thenExecute(() -> {
                    other.discard();
                    end(helper, swimmer);
                })
                .thenSucceed();
    }

    /** It asks twice at one place, 2.5 blocks from the only exit, as when others are in its way. */
    public static void aSwimmerThatWaitsBesideTheOnlyExitGetsThatWayAgain(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        raiseBank(helper);
        EAST_LOW_PLACE.clear(helper);
        Climber animal = Climber.spawn(helper, MIDDLE.offset(1, 0, 1));
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenExecute(() -> {
                    helper.assertTrue(findPathToLedge(animal) != null, "no way out");
                    helper.assertTrue(findPathToLedge(animal) != null, "its way out is shut");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /**
     * The adult stands on the edge of the nearer exit, half over the water, and never goes. The
     * water is level with the bank, so the young animal swims against it and gets no kick there.
     */
    public static void aHeavyAnimalOnTheNearExitLeavesTheOtherExit(GameTestHelper helper) {
        POND.dig(helper, FLOOR_Y - 1);
        raiseBank(helper);
        new Pit(15, 17, 11, 12).clear(helper);
        new Pit(5, 7, 11, 12).clear(helper);
        // The adult fills a channel before the near exit: the young animal cannot slip past it.
        for (int y = WATER_Y - DEPTH + 1; y <= FLOOR_Y + 1; y++) {
            new Pit(14, 14, 8, 10).fill(helper, y, 0, Blocks.STONE);
            new Pit(14, 14, 13, 14).fill(helper, y, 0, Blocks.STONE);
        }
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur adult = LandPathGameTests.walker(helper, type, EAST_LEDGE, 1);
        Vec3 edge = helper.absoluteVec(new Vec3(EAST_LEDGE.getX() - 0.55, FLOOR_Y, 12));
        adult.setPos(edge);
        Climber young = Climber.spawn(helper, new BlockPos(12, FLOOR_Y - 2, 11), 0.2);
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, young))
                .thenWaitUntil(() -> assertOnBank(helper, young))
                .thenExecute(() -> {
                    double x = LandPathGameTests.relative(helper, young).x;
                    helper.assertTrue(x < POND.firstX + 1, "it got out at x " + x);
                    adult.discard();
                    end(helper, young);
                })
                .thenSucceed();
    }

    /** They climb out one after the other, and each waits in the water for those before it. */
    public static void fourTriceratopsClimbOutAtOneLowPlace(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        POND.dig(helper, WATER_Y);
        raiseBank(helper);
        // An adult that the others push aside has no room to line up again: its circle is 8 blocks
        // wide, and the pond 7. So all start before the low place, and it is 5 blocks wide.
        new Pit(15, 17, 10, 14).clear(helper);
        List<Dinosaur> inWater = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            BlockPos pos = MIDDLE.offset(-2 + i % 2 * 2, 0, i / 2 * 2);
            Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), pos, 1);
            animal.setNoAi(false);
            MoveMetrics.noStandingTurn(helper, animal);
            helper.runBeforeTestEnd(animal::discard);
            inWater.add(animal);
        }
        helper.startSequence()
                .thenWaitUntil(() -> inWater.forEach(animal -> assertSwims(helper, animal)))
                .thenWaitUntil(() -> {
                    inWater.removeIf(animal ->
                            operation(animal) == MoveOperation.NONE
                                    && feet(helper, animal) >= FLOOR_Y - TOLERANCE);
                    helper.assertTrue(inWater.isEmpty(), "still in the water: " + inWater.size());
                })
                .thenExecute(() -> POND.close(helper))
                .thenSucceed();
    }

    /**
     * On its way along the high bank its body has room in the water. Its circle is 8 blocks wide
     * and the pond 7, so it swims backward for the turn to its exit.
     */
    public static void aTriceratopsOnAPathAlongAHighBankClimbsOut(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        POND.dig(helper, WATER_Y);
        raiseBank(helper);
        EAST_LOW_PLACE.clear(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur animal = LandPathGameTests.walker(helper, type, MIDDLE.north(2), 1);
        MoveMetrics.noStandingTurn(helper, animal);
        BlockPos goal = new BlockPos(20, FLOOR_Y, 12);
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenWaitUntil(() -> {
                    // Vanilla ends a walk that takes too long, and an animal with a brain plans
                    // again.
                    if (animal.getNavigation().isDone()) {
                        LandPathGameTests.findPath(helper, animal, goal);
                    }
                    assertStandsNear(helper, animal, goal);
                })
                .thenExecute(() -> end(helper, animal))
                .thenSucceed();
    }

    /** It swims at a slant to the bank, and its path leads on over it. */
    public static void aSwimmerClimbsOutWithNoTurnInTheClimb(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        POND.dig(helper, WATER_Y);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur animal = LandPathGameTests.walker(helper, type, MIDDLE.north(2), YOUNG_SIZE);
        MoveMetrics.noStandingTurn(helper, animal);
        BlockPos goal = new BlockPos(20, FLOOR_Y, 14);
        float[] climbYaw = {Float.NaN};
        helper.onEachTick(() -> {
            if (operation(animal) != MoveOperation.CLIMB_OUT) {
                return;
            }
            float yaw = animal.getYRot();
            climbYaw[0] = Float.isNaN(climbYaw[0]) ? yaw : climbYaw[0];
            helper.assertValueEqual(yaw, climbYaw[0], "the yaw in the climb");
        });
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenWaitUntil(() -> {
                    if (animal.getNavigation().isDone()) {
                        LandPathGameTests.findPath(helper, animal, goal);
                    }
                    assertStandsNear(helper, animal, goal);
                })
                .thenExecute(() -> {
                    helper.assertFalse(Float.isNaN(climbYaw[0]), "it made no climb");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /** It falls into the water near one bank, and it has nothing to do there. */
    public static void anAnimalThatClimbedOutStandsABodyLengthFromTheEdgeWithinOneHundredTicks(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake pond = SwimLake.pit(helper, 2, 7, RIVER.firstZ, RIVER.lastZ, DEPTH);
        Dinosaur animal =
                pond.dinosaur(EntityInit.GALLIMIMUS.get(), 1, 6, LandPathGameTests.MIDDLE_ROW);
        BabyGameTests.stopStrolls(animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> pond.assertMode(animal, Mode.SWIM))
                .thenWaitUntil(() -> pond.assertOnBank(animal))
                .thenExecuteAfter(
                        100,
                        () -> {
                            double inland = LandPathGameTests.relative(helper, animal).x - 8;
                            helper.assertTrue(
                                    inland >= GALLIMIMUS_LENGTH - 0.5,
                                    "it stands " + inland + " blocks from the edge");
                            pond.end(animal);
                        })
                .thenSucceed();
    }

    /** Notes the end of each new path of an animal, as a place in the world. */
    private static List<BlockPos> noteGoals(GameTestHelper helper, Dinosaur animal) {
        List<BlockPos> goals = new ArrayList<>();
        Path[] last = new Path[1];
        helper.onEachTick(() -> {
            Path path = animal.getNavigation().getPath();
            if (path != null && path != last[0]) {
                goals.add(path.getTarget());
            }
            last[0] = path;
        });
        return goals;
    }

    /** Waits until an animal in the pond stands on the bank. */
    private static void climbsOut(GameTestHelper helper, Climber animal) {
        helper.startSequence()
                .thenWaitUntil(() -> assertSwims(helper, animal))
                .thenWaitUntil(() -> assertOnBank(helper, animal))
                .thenExecute(() -> end(helper, animal))
                .thenSucceed();
    }

    public static void aSaveDuringAClimbLoadsWithNoOperation(GameTestHelper helper) {
        POND.dig(helper, WATER_Y);
        Climber animal = Climber.spawn(helper, MIDDLE);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                operation(animal), MoveOperation.CLIMB_OUT, "the operation"))
                .thenExecute(() -> {
                    CompoundTag saved = GrowthGameTests.save(helper, animal);
                    end(helper, animal);
                    Dinosaur loaded =
                            GrowthGameTests.load(helper, EntityInit.TYRANNOSAURUS_REX.get(), saved);
                    helper.assertValueEqual(
                            operation(loaded), MoveOperation.NONE, "the operation after a load");
                    loaded.discard();
                })
                .thenSucceed();
    }

    // Checks.

    private static void assertSwims(GameTestHelper helper, Dinosaur animal) {
        helper.assertValueEqual(animal.waterMode(), Mode.SWIM, "the water mode");
    }

    private static void assertOnBank(GameTestHelper helper, Dinosaur animal) {
        double feet = feet(helper, animal);
        boolean isOnBank =
                feet >= FLOOR_Y - TOLERANCE
                        && feet <= FLOOR_Y + STAND_REACH
                        && !helper.getLevel()
                                .noBlockCollision(
                                        animal,
                                        animal.getBoundingBox().move(0, -STAND_REACH * 2, 0));
        helper.assertTrue(isOnBank, "it does not stand on the bank, its feet are at " + feet);
    }

    private static void assertStandsNear(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        assertOnBank(helper, animal);
        Vec3 place = LandPathGameTests.relative(helper, animal);
        double away =
                Math.max(
                        Math.abs(place.x - goal.getX() - 0.5),
                        Math.abs(place.z - goal.getZ() - 0.5));
        helper.assertTrue(away < ARRIVAL_BLOCKS, "it is at " + place + " and not at " + goal);
    }

    private static void assertNoOperation(GameTestHelper helper, Dinosaur animal) {
        helper.assertValueEqual(operation(animal), MoveOperation.NONE, "the operation");
    }

    private static void assertSearches(GameTestHelper helper, Climber animal, boolean isExpected) {
        boolean isRunning = !animal.getBrain().getRunningBehaviors().isEmpty();
        helper.assertValueEqual(isRunning, isExpected, "the search runs");
    }

    private static @Nullable Path findPathToLedge(Dinosaur animal) {
        return ((LedgeSwimmer) animal.getMoveControl()).findPathToLedge();
    }

    private static MoveOperation operation(Dinosaur animal) {
        return animal.ownMoveControl().moveOperation();
    }

    private static double feet(GameTestHelper helper, Dinosaur animal) {
        return LandPathGameTests.relative(helper, animal).y;
    }

    /** Looks at an animal in each tick, from before its kick until it stands. */
    private static final class KickWatch {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final double mostRise;
        private double lastFeet;
        private long kickTick = -1;

        KickWatch(GameTestHelper helper, Dinosaur animal) {
            this(helper, animal, RISE_PER_TICK);
        }

        KickWatch(GameTestHelper helper, Dinosaur animal, double mostRise) {
            this.helper = helper;
            this.animal = animal;
            this.mostRise = mostRise;
            this.lastFeet = feet(helper, animal);
        }

        void look() {
            if (this.animal.isRemoved()) {
                return;
            }
            if (this.kickTick < 0 && operation(this.animal) == MoveOperation.CLIMB_OUT) {
                this.kickTick = this.helper.getTick();
            }
            double feet = feet(this.helper, this.animal);
            this.helper.assertTrue(
                    feet - this.lastFeet <= this.mostRise + TOLERANCE,
                    "it rose from " + this.lastFeet + " to " + feet + " in one tick");
            this.helper.assertTrue(
                    feet <= FLOOR_Y + STAND_REACH, "its feet are above the bank, at " + feet);
            this.helper.assertTrue(
                    this.helper
                            .getLevel()
                            .noBlockCollision(
                                    this.animal, this.animal.getBoundingBox().deflate(TOLERANCE)),
                    "its box is in a block, with its feet at " + feet);
            this.lastFeet = feet;
        }
    }

    // Blocks.

    /** A pit in the floor of the arena, from one column of blocks to another on both axes. */
    private record Pit(int firstX, int lastX, int firstZ, int lastZ) {
        /** Digs the pit and fills it with water up to a row. Stone lies round it. */
        void dig(GameTestHelper helper, int waterY) {
            dig(helper, waterY, DEPTH);
        }

        void dig(GameTestHelper helper, int waterY, int depth) {
            int lowest = waterY - depth + 1;
            for (int y = lowest - 1; y < FLOOR_Y - 1; y++) {
                fill(helper, y, 1, Blocks.STONE);
            }
            for (int y = lowest; y < FLOOR_Y; y++) {
                fill(helper, y, 0, y <= waterY ? Blocks.WATER : Blocks.AIR);
            }
            helper.runBeforeTestEnd(() -> close(helper));
        }

        /** Fills it with stone again: an animal of the next test sees water 20 blocks away. */
        void close(GameTestHelper helper) {
            for (int y = LOW_WATER_Y - DEPTH + 1; y < FLOOR_Y; y++) {
                fill(helper, y, 0, Blocks.STONE);
            }
            fill(helper, FLOOR_Y, 0, Blocks.AIR);
        }

        /**
         * Sets one layer of the pit, and as many blocks beside it on each side as the edge says.
         */
        void fill(GameTestHelper helper, int y, int edge, Block block) {
            // No drops and no neighbour updates: water beside a block that goes must not flow.
            int flags =
                    Block.UPDATE_CLIENTS
                            | Block.UPDATE_KNOWN_SHAPE
                            | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            this.firstX - edge,
                            y,
                            this.firstZ - edge,
                            this.lastX + edge,
                            y,
                            this.lastZ + edge)) {
                helper.getLevel()
                        .setBlock(helper.absolutePos(pos), block.defaultBlockState(), flags);
            }
        }

        /** Takes away a part of the raised bank ({@link #raiseBank}). */
        void clear(GameTestHelper helper) {
            this.fill(helper, FLOOR_Y, 0, Blocks.AIR);
            this.fill(helper, FLOOR_Y + 1, 0, Blocks.AIR);
        }

        boolean holds(int x, int z) {
            return x >= this.firstX && x <= this.lastX && z >= this.firstZ && z <= this.lastZ;
        }
    }

    private static void raiseBank(GameTestHelper helper) {
        raiseBank(helper, POND);
    }

    /** Makes the bank of a pond 2 blocks higher, 3 blocks wide on each side: no ledge is left. */
    private static void raiseBank(GameTestHelper helper, Pit pond) {
        for (int y = FLOOR_Y; y <= FLOOR_Y + 1; y++) {
            pond.fill(helper, y, 3, Blocks.STONE);
            pond.fill(helper, y, 0, Blocks.AIR);
        }
    }

    /** Lays one layer over the whole bank, not over the pond. */
    private static void fillRoof(GameTestHelper helper, Block block) {
        for (int x = 1; x <= 22; x++) {
            for (int z = 1; z <= 22; z++) {
                if (!POND.holds(x, z)) {
                    helper.setBlock(new BlockPos(x, ROOF_Y, z), block);
                }
            }
        }
    }

    /**
     * Puts a swimmer at its height beside the bank and gives it a path over the ledge, whatever the
     * path search says. It is so near that one tick takes it over the edge: then no kick here is
     * refused for its time.
     */
    private static void goOverEastLedge(GameTestHelper helper, Dinosaur animal) {
        assertSwims(helper, animal);
        BlockPos ledge = helper.absolutePos(EAST_LEDGE);
        double x = ledge.getX() - BANK_GAP - animal.getBbWidth() / 2.0;
        animal.setPos(x, animal.getY(), ledge.getZ() + 0.5);
        // The place of a body of 2 columns, with one of them over the water.
        Node place = new Node(ledge.getX() - 1, ledge.getY(), ledge.getZ());
        place.type = PathType.WALKABLE;
        animal.getNavigation().moveTo(new Path(List.of(place), ledge, true), 1);
    }

    private static void end(GameTestHelper helper, Dinosaur animal) {
        animal.discard();
        POND.close(helper);
    }

    // Animals.

    /**
     * An adult Tyrannosaurus that only climbs out: it runs the first of the idle behaviours that
     * every dinosaur has. It counts its path searches.
     */
    private static final class Climber extends CarnivoreDinosaur {
        private static final EntityDimensions BOX = EntityDimensions.scalable(1.56F, 4.0F);
        private static final int FLINCH_TICKS = 34;

        private int searches;

        Climber(Level level) {
            super(EntityInit.TYRANNOSAURUS_REX.get(), level, FLINCH_TICKS);
        }

        static Climber spawn(GameTestHelper helper, BlockPos pos) {
            return spawn(helper, pos, 1);
        }

        static Climber spawn(GameTestHelper helper, BlockPos pos, double fraction) {
            Climber animal = new Climber(helper.getLevel());
            EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
            GrowthGameTests.place(helper, animal, pos, DefaultBase.cleanGenome(type), fraction);
            animal.setNoAi(false);
            MoveMetrics.noStandingTurn(helper, animal);
            return animal;
        }

        @Override
        public void onPathfindingDone() {
            super.onPathfindingDone();
            this.searches++;
        }

        @Override
        public List<? extends ExtendedSensor<? extends Dinosaur>> getSensors(Dinosaur owner) {
            return List.of();
        }

        @Override
        public List<? extends BehaviorControl<?>> getAlwaysRunningBehaviours(Dinosaur owner) {
            return List.of();
        }

        @Override
        public List<? extends BehaviorControl<?>> getIdleBehaviours(Dinosaur owner) {
            var idle = (GroupBehaviour<?>) super.getIdleBehaviours(owner).getFirst();
            BehaviorControl<?> first = idle.getBehaviours().iterator().next();
            if (!first.debugString().equals("ClimbOutOfWater")) {
                throw new IllegalStateException("The first idle behaviour is " + first);
            }
            return List.of(first);
        }

        @Override
        public float adultScaleOffset() {
            return 1;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return BOX;
        }

        @Override
        public EntityDimensions modelBounds() {
            return BOX;
        }
    }
}
