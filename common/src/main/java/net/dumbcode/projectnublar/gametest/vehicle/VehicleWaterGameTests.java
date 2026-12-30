package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleTerrainGameTests.assertHeight;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleTerrainGameTests.assertNeverSetBack;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleTerrainGameTests.fill;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleTerrainGameTests.place;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleTerrainGameTests.vehicle;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLights;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMoveCheck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleNoise;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of a vehicle in deep water (F1.15 V11): in water two blocks deep it crawls, and in
 * water three blocks deep the engine stalls. {@link VehicleGuardGameTests} has the server's guard
 * over a stalled vehicle and {@link VehicleContactGameTests} who pushes one.
 *
 * <p>The pool is a trough from west to east between two walls. Its water ends one block below the
 * banks. The west bank ends in a wall, and in the east the bottom rises to the shore by one block
 * in two. The bottom of the pool is at height 1.
 */
public final class VehicleWaterGameTests {
    private static final float SOUTH = 0.0F;
    private static final float WEST = 90.0F;
    private static final float EAST = -90.0F;

    private static final int LAST_X = 62;

    /** The highest layer of the template, which has trees. */
    private static final int LAST_Y = 10;

    /** The first and the last column of the pool. */
    private static final int POOL_WEST = 14;

    private static final int POOL_EAST = 49;

    /** The first and the last row of the pool, and the line in its middle. */
    private static final int POOL_NORTH = 9;

    private static final int POOL_SOUTH = 16;
    private static final double MIDDLE = 13.0;

    private static final double BOTTOM = 1.0;

    /** The top of water that is no block lower than it can be, seen from the bottom of its cell. */
    private static final double SURFACE = 8.0 / 9.0;

    private static final double EXACT = 1.0E-4;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    /** After so many ticks in a stall the guard has nothing left for a vehicle. */
    private static final int STALLED_TICKS = 50;

    private static final String STALLED = "message.projectnublar.vehicle.stalled";

    private VehicleWaterGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Two blocks deep ----

    /**
     * The bank stands one block above the last step of the bottom. The driver has a client, so the
     * server's guard must take every move of a car that sinks slowly.
     */
    public static void inWaterTwoDeepTheJeepCrawlsAndDrivesOut(GameTestHelper helper) {
        int bank = pool(helper, 2);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, bank + 1.0, MIDDLE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double[] lowest = {100.0};
        double[] fastest = new double[1];
        boolean[] stalled = new boolean[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(10.0))
                .thenWaitUntil(() -> {
                    double before = place(helper, jeep).y;
                    // It rolls off the bank at about 6 blocks per second.
                    int keys = before > bank + 0.5 && lowest[0] > bank ? 0 : CarInput.GAS;
                    Vec3 way = driver.honestTicks(keys, 1);
                    double y = place(helper, jeep).y;
                    lowest[0] = Math.min(lowest[0], y);
                    stalled[0] |= VehicleTerrain.isStalled(jeep);
                    if (jeep.onGround() && y < BOTTOM + 0.5) {
                        fastest[0] = Math.max(fastest[0], way.horizontalDistance() * 20.0);
                    }
                    helper.assertTrue(
                            place(helper, jeep).x > 53.0 && jeep.onGround(),
                            "it is not on the shore yet: " + place(helper, jeep));
                })
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    assertHeight(helper, jeep, bank + 1.0);
                    helper.assertTrue(lowest[0] < 1.01, "it only sank to " + lowest[0]);
                    helper.assertFalse(stalled[0], "the engine stalled in water two deep");
                    helper.assertTrue(
                            fastest[0] < 4.31 && fastest[0] > 3.8,
                            "on the bottom it drove " + fastest[0]);
                })
                .thenSucceed();
    }

    /** Mud is lower than a block, so the same water stands a little higher above the Jeep. */
    public static void inWaterTwoDeepOverMudTheEngineRuns(GameTestHelper helper) {
        fill(helper, 1, 1, 1, 22, 1, 22, Blocks.MUD);
        fill(helper, 1, 2, 1, 22, 3, 22, Blocks.WATER);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 12.5, 1.875, 12.5, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertDepth(helper, jeep, 2.0 + SURFACE - 0.875);
                            helper.assertTrue(jeep.isEngineOn(), "the engine stalled");
                        })
                .thenSucceed();
    }

    // ---- Three blocks deep and deeper ----

    public static void inWaterThreeDeepTheJeepStalls(GameTestHelper helper) {
        pool(helper, 3);
        stalls(helper, VehicleKind.JEEP, 26.5, 3, BOTTOM);
    }

    /** The place of the truck is at its cab, so its deck lies ten blocks to the west. */
    public static void inWaterThreeDeepTheTruckStalls(GameTestHelper helper) {
        pool(helper, 3);
        stalls(helper, VehicleKind.TRUCK, 34.5, 3, BOTTOM);
    }

    public static void inWaterSixDeepTheJeepStalls(GameTestHelper helper) {
        pool(helper, 6);
        stalls(helper, VehicleKind.JEEP, 26.5, 6, BOTTOM);
    }

    /** The lowest of the three blocks of water is in the cell of the slabs. */
    public static void inThreeBlocksOfWaterOverSlabsTheJeepStalls(GameTestHelper helper) {
        pool(helper, 3);
        BlockState slab =
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true);
        fill(helper, POOL_WEST, 1, POOL_NORTH, 40, 1, POOL_SOUTH, slab);
        stalls(helper, VehicleKind.JEEP, 26.5, 3, BOTTOM + 0.5);
    }

    /**
     * Lets a vehicle sink from where the water is still two deep above it, with the gas held for
     * 100 ticks. The driver has switched the lights on.
     */
    private static void stalls(
            GameTestHelper helper, VehicleKind kind, double x, int depth, double bottom) {
        VehicleEntity vehicle = vehicle(helper, kind, x, bottom + depth - 2.0, MIDDLE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, vehicle);
        VehicleLights.toggle(vehicle);
        double[] fastestSinking = new double[1];
        helper.startSequence()
                // His client takes a new car for one that stands. With the gas it would pull away
                // for one tick, here in the middle of the water.
                .thenExecuteAfter(START_TICKS, () -> driver.honestTicks(0, 1))
                .thenIdle(1)
                .thenExecuteFor(
                        100,
                        () -> {
                            Vec3 way = driver.honestTicks(CarInput.GAS, 1);
                            fastestSinking[0] = Math.max(fastestSinking[0], -way.y);
                        })
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    // No more than four blocks of water are measured.
                    double measured = Math.min(depth, 4) - 1.0 + SURFACE + BOTTOM - bottom;
                    assertDepth(helper, vehicle, measured);
                    helper.assertTrue(VehicleTerrain.isStalled(vehicle), "it does not stall");
                    helper.assertFalse(vehicle.isEngineOn(), "the engine runs");
                    helper.assertTrue(vehicle.driver() != null, "nobody drives");
                    helper.assertTrue(vehicle.flag(VehicleEntity.LIGHTS), "the lights are off");
                    helper.assertTrue(vehicle.onGround(), "it is not on the bottom");
                    assertHeight(helper, vehicle, bottom);
                    double way = Math.abs(place(helper, vehicle).x - x);
                    helper.assertTrue(way < EXACT, "the gas moved it by " + way);
                    helper.assertTrue(
                            fastestSinking[0] > 0.09 && fastestSinking[0] < 0.11,
                            "it sank by " + fastestSinking[0] + " in one tick");
                    String text = kind == VehicleKind.TRUCK ? STALLED + ".no_winch" : STALLED;
                    helper.assertValueEqual(
                            VehicleHookGameTests.texts(driver, Component.translatable(text)),
                            1,
                            "the texts of the stall");
                })
                .thenSucceed();
    }

    /** It comes in from the air at 14 blocks per second with the gas held. */
    public static void aStalledJeepRollsOutAndStops(GameTestHelper helper) {
        int bank = pool(helper, 3);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 20.5, bank + 0.5, MIDDLE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double[] speedAtTheStall = {Double.NaN};
        int[] ticks = new int[1];
        int[] ticksWithNoLoss = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(14.0))
                .thenWaitUntil(() -> {
                    boolean isStalled = VehicleTerrain.isStalled(jeep);
                    double before = VehicleMoveCheck.lastSpeed(jeep);
                    driver.honestTicks(CarInput.GAS, 1);
                    double after = VehicleMoveCheck.lastSpeed(jeep);
                    if (isStalled) {
                        speedAtTheStall[0] = ticks[0] == 0 ? before : speedAtTheStall[0];
                        ticks[0]++;
                        ticksWithNoLoss[0] += after < before ? 0 : 1;
                    }
                    helper.assertTrue(isStalled && after == 0.0, "it still rolls at " + after);
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            speedAtTheStall[0] > 4.0, "it came in at " + speedAtTheStall[0]);
                    helper.assertTrue(ticks[0] <= 20, "it rolled for " + ticks[0] + " ticks");
                    helper.assertValueEqual(ticksWithNoLoss[0], 0, "the ticks with no loss");
                })
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    assertHeight(helper, jeep, BOTTOM);
                    assertNeverSetBack(helper, driver);
                })
                .thenSucceed();
    }

    /** The server runs this car: his client has nothing to tell of a car that does not move. */
    public static void aFloodedParkedJeepStallsWhenItsDriverGivesGas(GameTestHelper helper) {
        pool(helper, 3, Blocks.AIR);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 26.5, BOTTOM, MIDDLE, EAST);
        Vec3 start = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertFalse(VehicleTerrain.isStalled(jeep), "it stalls dry");
                            fillPool(helper, 3, Blocks.WATER);
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            VehicleTestRig.mockDriver(helper, jeep);
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertTrue(VehicleTerrain.isStalled(jeep), "it does not stall");
                            helper.assertFalse(jeep.isEngineOn(), "the engine runs");
                            helper.assertValueEqual(jeep.position(), start, "its place");
                        })
                .thenSucceed();
    }

    /** The highest block of the water is taken away. From rest the first ways are short. */
    public static void whenTheWaterGoesTheEngineRunsAgain(GameTestHelper helper) {
        int bank = pool(helper, 3);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 26.5, 2.0, MIDDLE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double[] start = new double[1];
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(STALLED_TICKS, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertFalse(jeep.isEngineOn(), "the engine runs");
                    start[0] = jeep.getX();
                    int highest = bank - 1;
                    fill(
                            helper,
                            POOL_WEST,
                            highest,
                            POOL_NORTH,
                            POOL_EAST - 2,
                            highest,
                            POOL_SOUTH,
                            Blocks.AIR);
                })
                .thenExecuteFor(5, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertTrue(jeep.isEngineOn(), "the engine is still off");
                    double way = jeep.getX() - start[0];
                    helper.assertTrue(way > 0.01, "in five ticks the gas moved it by " + way);
                    assertNeverSetBack(helper, driver);
                })
                .thenSucceed();
    }

    public static void theHornWorksInAStall(GameTestHelper helper) {
        pool(helper, 3);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 26.5, BOTTOM, MIDDLE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            helper.assertTrue(VehicleTerrain.isStalled(jeep), "it does not stall");
                            new VehicleActionPayload(jeep.getId(), VehicleActionPayload.HORN)
                                    .handle(driver.player());
                        })
                .thenExecuteAfter(
                        5,
                        () -> helper.assertTrue(jeep.flag(VehicleNoise.HORN), "the horn is silent"))
                .thenSucceed();
    }

    // ---- Where the depth is measured ----

    /**
     * Water one block deep reaches under one half of the box of the entity, on the ground on which
     * the Jeep stands. The number is that of the code before V11: half of the speed on stone.
     */
    public static void atAShoreAJeepWithItsBoxHalfOverTheBankWadesAsToday(GameTestHelper helper) {
        VehicleEntity jeep = besideWater(helper, 11, 1, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertDepth(helper, jeep, SURFACE);
                            assertSpeedFactor(helper, jeep, 0.5);
                            helper.assertFalse(VehicleTerrain.isStalled(jeep), "it stalls");
                        })
                .thenSucceed();
    }

    /** The box of the entity touches the deep water, so the Jeep crawls as before V11. */
    public static void aJeepWithItsPlaceOverTheBankAndItsSideOverWaterThreeDeepIsNotStalled(
            GameTestHelper helper) {
        VehicleEntity jeep = besideWater(helper, 11, 3, SOUTH);
        VehicleHandling handling = jeep.kind().handling();
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertDepth(helper, jeep, 0.0);
                            assertSpeedFactor(
                                    helper,
                                    jeep,
                                    handling.ground().deepWaterSpeed()
                                            / handling.engine().topSpeed());
                            helper.assertFalse(VehicleTerrain.isStalled(jeep), "it stalls");
                        })
                .thenSucceed();
    }

    public static void aJeepWithItsPlaceOverWaterThreeDeepAndItsNoseOnTheBankIsStalled(
            GameTestHelper helper) {
        VehicleEntity jeep = besideWater(helper, 12, 3, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertDepth(helper, jeep, 2.0 + SURFACE);
                            assertSpeedFactor(helper, jeep, 0.0);
                            helper.assertTrue(VehicleTerrain.isStalled(jeep), "it does not stall");
                        })
                .thenSucceed();
    }

    /** The water goes, and until the next tick of the Jeep no question finds that out. */
    public static void theDepthIsReadOncePerTickHoweverOftenItIsAsked(GameTestHelper helper) {
        VehicleEntity jeep = besideWater(helper, 12, 3, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            fill(helper, 1, 1, 1, 12, 3, 22, Blocks.AIR);
                            for (int question = 0; question < 100; question++) {
                                helper.assertTrue(
                                        VehicleTerrain.isStalled(jeep),
                                        "question " + question + " has read the blocks");
                            }
                        })
                .thenExecuteAfter(
                        2,
                        () -> helper.assertFalse(VehicleTerrain.isStalled(jeep), "it still stalls"))
                .thenSucceed();
    }

    /**
     * Puts a Jeep on a stone floor, with water beside its place that stands on the same floor. The
     * water begins to flow after five ticks, so a test must be over by then.
     *
     * @param lastWater the last column with water; the place of the Jeep is in column 12
     * @param depth how many blocks of water stand on each other
     */
    private static VehicleEntity besideWater(
            GameTestHelper helper, int lastWater, int depth, float yaw) {
        fill(helper, 1, 0, 1, 22, 0, 22, Blocks.STONE);
        fill(helper, 1, 1, 1, lastWater, depth, 22, Blocks.WATER);
        return vehicle(helper, VehicleKind.JEEP, 12.3, BOTTOM, 12.5, yaw);
    }

    // ---- The ways out, and a river at speed ----

    /**
     * The bank is five blocks above the bottom, and the hook is on the second log of a trunk that
     * stands on it.
     */
    public static void aJeepOnItsWinchComesOutOfWaterFourDeep(GameTestHelper helper) {
        int bank = pool(helper, 4);
        BlockPos hook = new BlockPos(6, bank + 2, 12);
        fill(helper, 6, bank + 1, 12, 6, bank + 2, 12, Blocks.OAK_LOG);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 24.5, 2.0, 12.5, WEST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(STALLED_TICKS, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    helper.assertTrue(VehicleTerrain.isStalled(jeep), "it does not stall");
                    assertHeight(helper, jeep, BOTTOM);
                    VehicleHookGameTests.putOn(helper, jeep, hook);
                })
                // A client hears of the hook at the end of the server's next tick.
                .thenIdle(1)
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    double left = VehicleWinch.cableLength(jeep);
                    helper.assertTrue(
                            jeep.onGround() && left < WinchRule.SHORTEST + 1.0,
                            "it is at " + place(helper, jeep));
                })
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    assertHeight(helper, jeep, bank + 1.0);
                    helper.assertTrue(jeep.isEngineOn(), "the engine is still off");
                })
                .thenSucceed();
    }

    /**
     * Five rivers, three blocks deep up to their banks, side by side. The log says which of them a
     * Jeep at top speed crosses. No rule is built on that number.
     */
    public static void aFastJeepAndADeepRiver(GameTestHelper helper) {
        int[] widths = {4, 8, 12, 16, 20};
        int west = 20;
        VehicleEntity[] jeeps = new VehicleEntity[widths.length];
        fill(helper, 1, 1, 1, LAST_X, 3, 22, Blocks.STONE);
        fill(helper, 1, 4, 1, LAST_X, LAST_Y, 22, Blocks.AIR);
        // Nobody drives on over the end of the test.
        fill(helper, 60, 4, 1, 61, 7, 22, Blocks.STONE);
        for (int i = 0; i < widths.length; i++) {
            int north = 2 + 4 * i;
            fill(helper, west, 1, north, west + widths[i] - 1, 3, north + 3, Blocks.WATER);
            jeeps[i] = vehicle(helper, VehicleKind.JEEP, 8.5, 4.0, north + 2.0, EAST);
            jeeps[i].car().speed = 28.0;
            VehicleTestRig.mockDriver(helper, jeeps[i]);
            VehicleTestRig.hold(jeeps[i], CarInput.GAS);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        160,
                        () -> {
                            for (int i = 0; i < widths.length; i++) {
                                Constants.LOG.info(
                                        "V11: a Jeep at 28 blocks/s {} a river 3 deep and {} wide",
                                        VehicleTerrain.isStalled(jeeps[i])
                                                ? "stalls in"
                                                : "crosses",
                                        widths[i]);
                            }
                            VehicleEntity last = jeeps[widths.length - 1];
                            helper.assertTrue(
                                    VehicleTerrain.isStalled(last),
                                    "it is at " + place(helper, last));
                            helper.assertValueEqual(last.car().speed, 0.0, "its speed");
                        })
                .thenSucceed();
    }

    // ---- Helpers ----

    /**
     * Makes the pool and fills it with water.
     *
     * @param depth the blocks of water on the bottom
     * @return the height of the highest block of the banks
     */
    private static int pool(GameTestHelper helper, int depth) {
        return pool(helper, depth, Blocks.WATER);
    }

    private static int pool(GameTestHelper helper, int depth, Block filling) {
        int bank = depth + 1;
        fill(helper, 1, 1, POOL_NORTH - 1, LAST_X, bank, POOL_SOUTH + 1, Blocks.STONE);
        fill(helper, 1, bank + 1, POOL_NORTH - 1, LAST_X, LAST_Y, POOL_SOUTH + 1, Blocks.AIR);
        for (int x = POOL_WEST; x <= POOL_EAST; x++) {
            fill(helper, x, bank, POOL_NORTH, x, bank, POOL_SOUTH, Blocks.AIR);
        }
        fillPool(helper, depth, filling);
        return bank;
    }

    /** Fills the pool up to one block below its banks. */
    private static void fillPool(GameTestHelper helper, int depth, Block filling) {
        for (int x = POOL_WEST; x <= POOL_EAST; x++) {
            int bottom = Math.max(0, depth - (POOL_EAST - x) / 2);
            if (bottom < depth) {
                fill(helper, x, bottom + 1, POOL_NORTH, x, depth, POOL_SOUTH, filling);
            }
        }
    }

    private static void assertDepth(GameTestHelper helper, VehicleEntity vehicle, double expected) {
        double depth = VehicleTerrain.waterDepth(vehicle);
        helper.assertTrue(
                Math.abs(depth - expected) < EXACT, "the water is " + depth + ", not " + expected);
    }

    private static void assertSpeedFactor(
            GameTestHelper helper, VehicleEntity vehicle, double expected) {
        GroundKind.Factors factors = new GroundKind.Factors();
        VehicleTerrain.ground(vehicle, factors);
        helper.assertTrue(
                Math.abs(factors.speed - expected) < EXACT,
                "the ground leaves " + factors.speed + " of the speed, not " + expected);
    }
}
