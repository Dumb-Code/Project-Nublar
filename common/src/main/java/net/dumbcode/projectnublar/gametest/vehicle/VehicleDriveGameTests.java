package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import java.util.function.IntConsumer;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSeats;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The GameTests of driving and of the seats (F4.3). The driver has no client here, so the server
 * runs the car with the same code that a client runs. Every road is stone, the ground with no loss
 * of speed or grip.
 *
 * <p>The long arena is 64 blocks from west to east and 24 wide, with a wall round it. There the
 * Jeep drives at most 12 blocks per second and the truck 10 ({@link SlowVehiclesEnvironment}); most
 * runs start at that speed, set into the car state.
 */
public final class VehicleDriveGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final int ARENA_LENGTH = 24;
    private static final int TRACK_LENGTH = 64;
    private static final int WIDTH = 24;

    /** The first block layer above the floor. */
    private static final int FLOOR = 1;

    /** The yaw of a vehicle that looks along the long arena. */
    private static final float EAST = -90.0F;

    private static final double LANE = 12.5;
    private static final double JEEP_TOP = SlowVehiclesEnvironment.JEEP_TOP_SPEED;
    private static final double TRUCK_TOP = SlowVehiclesEnvironment.TRUCK_TOP_SPEED;
    private static final double EXACT = 1.0E-6;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    /** The light of the top block of a Low Security post that has power; without power it is 0. */
    private static final int POWERED_POST_LIGHT = 10;

    private static final int FENCE_X = 30;
    private static final int POWER_SETTLE_TICKS = 20;

    private VehicleDriveGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The car on an open road ----

    public static void aJeepWithNoGasDoesNotTurnOnTheSpot(GameTestHelper helper) {
        layRoad(helper, ARENA_LENGTH);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 30.0F);
        VehicleTestRig.mockDriver(helper, jeep);
        Vec3 before = jeep.position();
        VehicleTestRig.hold(jeep, CarInput.LEFT);
        helper.startSequence()
                .thenExecuteAfter(
                        60,
                        () -> {
                            helper.assertValueEqual(jeep.car().lock, 1.0, "the steering lock");
                            helper.assertValueEqual(jeep.getYRot(), 30.0F, "the yaw");
                            assertAt(helper, jeep, before);
                        })
                .thenSucceed();
    }

    /**
     * From rest to 95 % in 8 seconds. The track is shorter than the way for that, so it goes twice
     * round from the middle of it on, and the turn takes no speed. The driver's view turns with the
     * car.
     */
    public static void aJeepReachesItsTopSpeedAndKeepsItInAFullTurn(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = onRoad(helper, VehicleKind.JEEP, 6.5, 16.5, EAST, 0.0);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        driver.setYRot(EAST);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        float[] lastYaw = {EAST};
        double[] turned = new double[1];
        double[] lastSpeed = new double[1];
        helper.onEachTick(() -> {
            turned[0] += Mth.wrapDegrees(lastYaw[0] - jeep.getYRot());
            lastYaw[0] = jeep.getYRot();
            assertSpeed(helper, jeep, lastSpeed[0], JEEP_TOP);
            lastSpeed[0] = jeep.car().speed;
        });
        helper.startSequence()
                .thenExecuteAfter(
                        90,
                        () -> {
                            assertSpeed(helper, jeep, 9.1, 9.6);
                            double way = place(helper, jeep).x - 6.5;
                            helper.assertTrue(
                                    way > 22.5 && way < 25.5, "it drove " + way + " blocks");
                            VehicleTestRig.hold(jeep, CarInput.GAS | CarInput.LEFT);
                        })
                .thenExecuteAfter(72, () -> assertSpeed(helper, jeep, 0.95 * JEEP_TOP, 11.6))
                .thenWaitUntil(() ->
                        helper.assertTrue(turned[0] >= 720.0, "it has turned by " + turned[0]))
                .thenExecute(() -> {
                    assertSpeed(helper, jeep, JEEP_TOP - EXACT, JEEP_TOP + EXACT);
                    float aside = Mth.wrapDegrees(driver.getYRot() - jeep.getYRot());
                    helper.assertTrue(Math.abs(aside) < 1.0F, "the driver looks aside by " + aside);
                })
                .thenSucceed();
    }

    /** 12 blocks per second and 20 blocks/s² make 3.6 blocks; reverse is a third of top speed. */
    public static void brakingStopsTheJeepAndThenItReverses(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 20.5, LANE, EAST, JEEP_TOP);
        VehicleTestRig.hold(jeep, CarInput.BRAKE);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                jeep.car().speed == 0.0, "it still drives: " + jeep.car().speed))
                .thenExecute(() -> {
                    double way = place(helper, jeep).x - 20.5;
                    helper.assertTrue(
                            Math.abs(way - 3.6) < 0.05, "it stopped after " + way + " blocks");
                })
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertSpeed(helper, jeep, -4.0 - EXACT, -4.0 + EXACT);
                            double x = place(helper, jeep).x;
                            helper.assertTrue(x < 20.5, "it did not drive back: x " + x);
                        })
                .thenSucceed();
    }

    /** The gas pulls again after the config file was changed and read again. */
    public static void afterAChangedTopSpeedAndAReloadTheJeepReachesTheNewSpeed(
            GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 8.5, LANE, EAST, 7.8);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        // The environment of this test puts the old value back when its batch ends.
        setJeepTopSpeed(8.0);
        RuleReloads.changed();
        helper.startSequence()
                .thenExecuteAfter(30, () -> assertSpeed(helper, jeep, 8.0 - EXACT, 8.0 + EXACT))
                .thenExecute(() -> {
                    setJeepTopSpeed(10.0);
                    RuleReloads.changed();
                })
                .thenExecuteAfter(70, () -> assertSpeed(helper, jeep, 9.5, 10.0 + EXACT))
                .thenSucceed();
    }

    // ---- With a client at the wheel ----

    /** Space holds a stopped car against the gas in a turn. Without it the same car drives off. */
    public static void aStoppedJeepStaysWhileSpaceGasAndSteeringAreHeld(GameTestHelper helper) {
        layRoad(helper, ARENA_LENGTH);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        int held = CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE;
        Vec3 before = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.honestTicks(held, 1))
                .thenExecuteFor(
                        99,
                        () -> {
                            driver.honestTicks(held, 1);
                            helper.assertTrue(
                                    jeep.position().closerThan(before, 0.01),
                                    "it went " + jeep.position().subtract(before));
                        })
                .thenExecuteFor(20, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    double way = jeep.position().distanceTo(before);
                    helper.assertTrue(way > 2.0, "with no Space it went only " + way);
                    VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
                })
                .thenSucceed();
    }

    /**
     * Slow vehicles, on ice from wall to wall. He turns to the left and to the right at top speed,
     * and then he brakes in a curve. The tail is out: the car goes less far to the left than it
     * points.
     */
    public static void anHonestDriverOnIceIsNeverSetBack(GameTestHelper helper) {
        for (BlockPos pos :
                BlockPos.betweenClosed(0, 0, 0, TRACK_LENGTH - 1, 0, WIDTH - 1)) {
            helper.setBlock(pos, Blocks.PACKED_ICE);
        }
        VehicleEntity jeep = onRoad(helper, VehicleKind.JEEP, 5.5, 14.5, EAST, 0.0);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 before = jeep.position();
        Vec3[] lastWay = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(JEEP_TOP))
                .thenExecuteFor(
                        15,
                        () -> lastWay[0] = driver.honestTicks(CarInput.GAS | CarInput.LEFT, 1))
                .thenExecute(() -> {
                    double way = Math.toDegrees(Math.atan2(-lastWay[0].x, lastWay[0].z));
                    double aside = Mth.wrapDegrees(way - jeep.getYRot());
                    helper.assertTrue(
                            aside > 12.0 && aside < 20.0, "it slides by " + aside + " degrees");
                })
                .thenExecuteFor(30, () -> driver.honestTicks(CarInput.GAS | CarInput.RIGHT, 1))
                .thenExecuteFor(
                        55,
                        () -> lastWay[0] = driver.honestTicks(CarInput.BRAKE | CarInput.LEFT, 1))
                .thenExecute(() -> {
                    VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
                    // 45 ticks at 12 blocks per second, and 14.4 blocks to brake.
                    double way = jeep.position().distanceTo(before);
                    helper.assertTrue(way > 35.0 && way < 42.0, "it went " + way + " blocks");
                    helper.assertTrue(
                            lastWay[0].length() < 0.05, "it does not stand: " + lastWay[0]);
                })
                .thenSucceed();
    }

    // ---- Walls and ledges ----

    /** A step of one block, then a wall that is two blocks higher than the step. */
    public static void aJeepClimbsAOneBlockLedgeAndNotATwoBlockWall(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        fill(helper, new BlockPos(30, FLOOR, 1), new BlockPos(40, FLOOR, 22));
        fill(helper, new BlockPos(41, FLOOR, 1), new BlockPos(41, FLOOR + 2, 22));
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 20.5, LANE, EAST, JEEP_TOP);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        60,
                        () -> {
                            // Its nose is 2.8 blocks ahead of its place.
                            assertAt(helper, jeep, helper.absoluteVec(new Vec3(38.2, 2.0, LANE)));
                            assertSpeed(helper, jeep, 0.0, 0.0);
                        })
                .thenSucceed();
    }

    /** The truck is 3.63 blocks wide; it never touches the opening and keeps its speed. */
    public static void theTruckPassesAFiveBlockOpening(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        fill(helper, new BlockPos(36, FLOOR, 1), new BlockPos(36, FLOOR + 3, 9));
        fill(helper, new BlockPos(36, FLOOR, 15), new BlockPos(36, FLOOR + 3, 22));
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 16.5, LANE, EAST, TRUCK_TOP);
        VehicleTestRig.hold(truck, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        65,
                        () -> {
                            double tail = place(helper, truck).x + truck.spec().tail();
                            helper.assertTrue(tail > 37.0, "its tail is at x " + tail);
                            assertSpeed(helper, truck, TRUCK_TOP - EXACT, TRUCK_TOP + EXACT);
                        })
                .thenSucceed();
    }

    /** It meets the wall at 15 degrees and does not steer. */
    public static void aJeepSlidesAlongAWallAndKeepsSpeed(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        fill(helper, new BlockPos(1, FLOOR, 8), new BlockPos(62, FLOOR + 2, 8));
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 14.5, LANE, EAST - 15.0F, JEEP_TOP);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        Vec3[] atTheWall = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(20, () -> atTheWall[0] = place(helper, jeep))
                .thenExecuteAfter(
                        30,
                        () -> {
                            Vec3 way = place(helper, jeep).subtract(atTheWall[0]);
                            helper.assertTrue(
                                    Math.abs(way.z) < 1.0E-3, "it left the wall by " + way.z);
                            helper.assertTrue(
                                    way.x > 30 * 0.05 * 0.9 * JEEP_TOP,
                                    "it slid only " + way.x + " blocks in 30 ticks");
                            helper.assertTrue(
                                    atTheWall[0].z > 10.5 && atTheWall[0].z < 11.5,
                                    "it is not at the wall: z " + atTheWall[0].z);
                            assertSpeed(helper, jeep, 0.9 * JEEP_TOP, JEEP_TOP);
                        })
                .thenSucceed();
    }

    /**
     * Three blocks down, at full speed. The driver lets the gas go in the air: held, it brings the
     * nose down more than 30 degrees, and such a landing halves the speed.
     */
    public static void aJeepDrivenOffALedgeFallsAndLands(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        fill(helper, new BlockPos(1, FLOOR, 1), new BlockPos(25, FLOOR + 2, 22));
        VehicleEntity jeep =
                VehicleTestRig.builtAt(
                        helper,
                        VehicleKind.JEEP,
                        helper.absoluteVec(new Vec3(12.5, FLOOR + 3.0, LANE)),
                        EAST);
        jeep.car().speed = JEEP_TOP;
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        int[] ticksInTheAir = new int[1];
        helper.onEachTick(() -> {
            boolean falls = !jeep.onGround() && jeep.tickCount > 5;
            VehicleTestRig.hold(jeep, falls ? 0 : CarInput.GAS);
            ticksInTheAir[0] += falls ? 1 : 0;
        });
        helper.startSequence()
                .thenExecuteAfter(
                        60,
                        () -> {
                            helper.assertTrue(
                                    ticksInTheAir[0] >= 8,
                                    "it was in the air for " + ticksInTheAir[0] + " ticks");
                            double y = place(helper, jeep).y;
                            helper.assertTrue(Math.abs(y - FLOOR) < EXACT, "it is at y " + y);
                            helper.assertTrue(jeep.onGround(), "it does not stand");
                            assertSpeed(helper, jeep, 0.9 * JEEP_TOP, JEEP_TOP);
                        })
                .thenSucceed();
    }

    /** A car at rest asks for no way at all, and it still feels that its ground is gone. */
    public static void aParkedJeepFallsWhenItsGroundIsDugAway(GameTestHelper helper) {
        layRoad(helper, ARENA_LENGTH);
        BlockPos low = new BlockPos(8, FLOOR, 8);
        BlockPos high = new BlockPos(16, FLOOR + 1, 16);
        fill(helper, low, high);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 3, 12), 0.0F);
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertAt(helper, jeep, helper.absoluteVec(new Vec3(12.5, 3.0, 12.5)));
                            BlockPos.betweenClosed(low, high)
                                    .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
                        })
                .thenExecuteAfter(
                        30,
                        () -> assertAt(helper, jeep, helper.absoluteVec(new Vec3(12.5, 1.0, 12.5))))
                .thenSucceed();
    }

    // ---- Drift and slipstream ----

    /**
     * The boost is on for exactly 40 ticks. The drift has cost some speed, so the Jeep is above its
     * top speed from the tenth of them on.
     */
    public static void afterADriftOfFortyTicksTheBoostLastsFortyTicksAndPassesTopSpeed(
            GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 40.5, 18.5, EAST, JEEP_TOP);
        VehicleTestRig.hold(jeep, CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE);
        int[] boosted = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        41,
                        () -> {
                            helper.assertTrue(
                                    jeep.flag(CarModel.CHARGE_FULL), "the charge is not full");
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteFor(
                        46,
                        () -> {
                            if (jeep.flag(CarModel.BOOST)) {
                                boosted[0]++;
                                helper.assertTrue(
                                        boosted[0] < 10 || jeep.car().speed > JEEP_TOP,
                                        "boosted, but at " + jeep.car().speed);
                            }
                        })
                .thenExecute(() -> helper.assertValueEqual(boosted[0], 40, "ticks of the boost"))
                .thenSucceed();
    }

    /** The drift has charged a boost when it meets the wall nearly straight on. */
    public static void aDriftThatHitsABlockHeadOnEndsWithNoBoost(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        fill(helper, new BlockPos(1, FLOOR, 3), new BlockPos(62, FLOOR + 2, 3));
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 38.5, 16.25, EAST + 15.0F, JEEP_TOP);
        VehicleTestRig.hold(jeep, CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE);
        boolean[] charged = new boolean[1];
        helper.startSequence()
                .thenExecuteFor(35, () -> charged[0] |= jeep.flag(CarModel.CHARGE_SMALL))
                .thenExecute(() -> {
                    helper.assertTrue(charged[0], "the drift charged nothing");
                    helper.assertValueEqual(jeep.car().drift, 0, "the drift");
                    helper.assertValueEqual(jeep.car().charge, 0, "the charge");
                    VehicleTestRig.hold(jeep, CarInput.GAS);
                })
                .thenExecuteFor(
                        15,
                        () -> {
                            helper.assertFalse(jeep.flag(CarModel.BOOST), "a boost was fired");
                            helper.assertTrue(
                                    jeep.car().speed < JEEP_TOP,
                                    "it is as fast as " + jeep.car().speed);
                        })
                .thenSucceed();
    }

    public static void aJeepThirtyTicksBehindAnotherIsFasterThanTopSpeedAndTwentyNineTicksIsNot(
            GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        // The tail of the leader is 3 blocks ahead of the follower's nose.
        VehicleEntity follower = driven(helper, VehicleKind.JEEP, 6.5, LANE, EAST, JEEP_TOP);
        VehicleEntity leader = driven(helper, VehicleKind.JEEP, 15.39, LANE, EAST, JEEP_TOP);
        VehicleTestRig.hold(follower, CarInput.GAS);
        VehicleTestRig.hold(leader, CarInput.GAS);
        atCarTick(
                helper,
                follower,
                30,
                tick -> {
                    if (tick < 30) {
                        helper.assertTrue(
                                follower.car().speed <= JEEP_TOP,
                                "at tick " + tick + " it drives " + follower.car().speed);
                        return;
                    }
                    helper.assertTrue(
                            follower.car().speed > JEEP_TOP + 0.03,
                            "at tick 30 it drives " + follower.car().speed);
                    helper.assertTrue(leader.car().speed <= JEEP_TOP, "the leader has a boost too");
                    helper.succeed();
                });
    }

    /** The leader is gone from one tick to the next, as when the follower pulls out. */
    public static void fortyOneTicksAfterItPullsOutTheSlipstreamIsGone(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity follower = driven(helper, VehicleKind.JEEP, 4.5, LANE, EAST, JEEP_TOP);
        VehicleEntity leader = driven(helper, VehicleKind.JEEP, 13.39, LANE, EAST, JEEP_TOP);
        VehicleTestRig.hold(follower, CarInput.GAS);
        VehicleTestRig.hold(leader, CarInput.GAS);
        double[] fastest = new double[1];
        atCarTick(
                helper,
                follower,
                30 + 41,
                tick -> {
                    if (tick == 30) {
                        leader.discard();
                    }
                    if (tick > 30 && tick <= 30 + 40) {
                        helper.assertTrue(
                                follower.car().speed > JEEP_TOP,
                                (tick - 30) + " ticks later it drives " + follower.car().speed);
                        fastest[0] = follower.car().speed;
                    }
                    if (tick == 30 + 41) {
                        helper.assertTrue(
                                follower.car().speed < fastest[0] - 0.3,
                                "41 ticks later it still pulls: " + follower.car().speed);
                        helper.succeed();
                    }
                });
    }

    /** The tail of the truck is 10.04 blocks behind its place, that of the Jeep 3.09. */
    public static void aJeepSixBlocksBehindATruckAndATruckBehindAJeepGetTheSlipstream(
            GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        double north = 6.5;
        double south = 17.5;
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 5.5, north, EAST, JEEP_TOP);
        VehicleEntity truckAhead =
                driven(
                        helper,
                        VehicleKind.TRUCK,
                        5.5 + 2.80 + 5.95 + 10.04,
                        north,
                        EAST,
                        TRUCK_TOP);
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 12.5, south, EAST, TRUCK_TOP);
        VehicleEntity jeepAhead =
                driven(helper, VehicleKind.JEEP, 12.5 + 1.63 + 1.0 + 3.09, south, EAST, JEEP_TOP);
        for (VehicleEntity vehicle : List.of(jeep, truckAhead, truck, jeepAhead)) {
            VehicleTestRig.hold(vehicle, CarInput.GAS);
        }
        atCarTick(
                helper,
                jeep,
                32,
                tick -> {
                    if (tick < 32) {
                        return;
                    }
                    helper.assertTrue(jeep.flag(CarModel.SLIPSTREAM), "the Jeep has no slipstream");
                    helper.assertTrue(
                            truck.flag(CarModel.SLIPSTREAM), "the truck has no slipstream");
                    helper.assertTrue(
                            jeep.car().speed > JEEP_TOP, "the Jeep drives " + jeep.car().speed);
                    helper.assertTrue(
                            truck.car().speed > TRUCK_TOP, "the truck drives " + truck.car().speed);
                    helper.assertFalse(
                            truckAhead.flag(CarModel.SLIPSTREAM)
                                    || jeepAhead.flag(CarModel.SLIPSTREAM),
                            "a leader has a slipstream");
                    helper.succeed();
                });
    }

    /**
     * The same distance and time as behind a leader on the road, but this one drives 4 blocks
     * higher, on a bridge that lies over the lane.
     */
    public static void aLeaderOnABridgeAboveGivesNoSlipstream(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        fill(helper, new BlockPos(11, 4, 10), new BlockPos(46, 4, 14));
        VehicleEntity follower = driven(helper, VehicleKind.JEEP, 6.5, LANE, EAST, JEEP_TOP);
        VehicleEntity leader =
                VehicleTestRig.builtAt(
                        helper,
                        VehicleKind.JEEP,
                        helper.absoluteVec(new Vec3(15.39, 5.0, LANE)),
                        EAST);
        leader.car().speed = JEEP_TOP;
        VehicleTestRig.mockDriver(helper, leader);
        VehicleTestRig.hold(follower, CarInput.GAS);
        VehicleTestRig.hold(leader, CarInput.GAS);
        atCarTick(
                helper,
                follower,
                36,
                tick -> {
                    helper.assertFalse(
                            follower.flag(CarModel.SLIPSTREAM), "at tick " + tick + " it follows");
                    helper.assertTrue(
                            follower.car().speed <= JEEP_TOP,
                            "at tick " + tick + " it drives " + follower.car().speed);
                    if (tick < 36) {
                        return;
                    }
                    double ahead = leader.getX() - follower.getX();
                    helper.assertTrue(
                            Math.abs(ahead - 8.89) < 0.5
                                    && Math.abs(place(helper, leader).y - 5.0) < EXACT,
                            "the leader is " + ahead + " ahead at " + place(helper, leader));
                    helper.succeed();
                });
    }

    // ---- Fences ----

    /** The nose touches the wires of a powered fence for two seconds, with the gas held. */
    public static void aJeepStopsAtALiveFenceIsNotThrownBackAndStaysWhole(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        stringFence(helper);
        helper.setBlock(new BlockPos(FENCE_X, FLOOR, 7), BlockInit.CREATIVE_GENERATOR.get());
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 16.5, LANE, EAST, 0.0);
        double[] farthest = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        POWER_SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    helper.getBlockState(new BlockPos(FENCE_X, FLOOR + 2, 16))
                                            .getLightEmission(),
                                    POWERED_POST_LIGHT,
                                    "the light of the far post, which only a live fence gives");
                            jeep.car().speed = JEEP_TOP;
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteFor(
                        65,
                        () -> {
                            double x = place(helper, jeep).x;
                            helper.assertTrue(
                                    x > farthest[0] - EXACT, "it was thrown back to x " + x);
                            farthest[0] = Math.max(farthest[0], x);
                        })
                .thenExecute(() -> {
                    assertStoppedAtTheFence(helper, jeep);
                    helper.assertFalse(jeep.isRemoved(), "the fence destroyed the Jeep");
                    helper.assertTrue(jeep.isComplete(), "the Jeep lost a part");
                    helper.assertTrue(jeep.driver() != null, "the driver is out");
                })
                .thenSucceed();
    }

    /** Six wires, one each half block: a step up onto the lower ones needs room at the upper. */
    public static void aJeepDoesNotClimbTheWiresOfASixWireFence(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        stringFence(helper);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 16.5, LANE, EAST, JEEP_TOP);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenExecuteFor(
                        60,
                        () -> {
                            double y = place(helper, jeep).y;
                            helper.assertTrue(Math.abs(y - FLOOR) < EXACT, "it climbs: y " + y);
                        })
                .thenExecute(() -> assertStoppedAtTheFence(helper, jeep))
                .thenSucceed();
    }

    // ---- Seats ----

    /** Each sits on his cushion: the feet of a sitting player are 0.6 block below it. */
    public static void fourPlayersSitOnFourSeatsAndTheFifthStaysOutside(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player[] players = board(helper, jeep, 5);
        // The Jeep looks to the south, so its left side is in the east.
        assertSits(helper, jeep, players[0], 0, new Vec3(0.57, 0.54, -0.43));
        assertSits(helper, jeep, players[1], 1, new Vec3(-0.57, 0.54, -0.43));
        assertSits(helper, jeep, players[2], 2, new Vec3(0.47, 0.78, -1.67));
        assertSits(helper, jeep, players[3], 3, new Vec3(-0.47, 0.78, -1.67));
        assertOutside(helper, jeep, players[4]);
        helper.succeed();
    }

    /** By the packet of his key: past the driver's seat and back, and over a seat that is taken. */
    public static void theSeatKeyGoesRoundAllFourSeats(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected rider = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleActionPayload key =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.SEAT);
        for (int seat : new int[] {1, 2, 3, 0, 1, 2}) {
            key.handle(rider.player());
            helper.assertValueEqual(jeep.seatOf(rider.player()), seat, "the seat after a press");
        }
        passenger(helper, jeep, 3);
        key.handle(rider.player());
        helper.assertValueEqual(jeep.seatOf(rider.player()), 0, "the seat after the taken one");
        helper.succeed();
    }

    /** Seat 2 was the one in the middle of the rear when a Jeep had three seats. */
    public static void aJeepSavedWithARiderOnSeatTwoSeatsHimRearLeft(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
        CompoundTag seats = new CompoundTag();
        seats.putInt(rider.getStringUUID(), 2);
        CompoundTag save = new CompoundTag();
        save.put("Seats", seats);

        VehicleEntity jeep = VehicleInit.JEEP.get().create(level, EntitySpawnReason.LOAD);
        jeep.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save));
        jeep.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
        rider.startRiding(jeep, true, false);
        assertSits(helper, jeep, rider, 2, new Vec3(0.47, 0.78, -1.67));
        helper.succeed();
    }

    public static void theTruckSeatsTwo(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 14), 90.0F);
        Player[] players = board(helper, truck, 3);
        // The truck looks to the west, so its left side is in the south.
        assertSits(helper, truck, players[0], 0, new Vec3(0.0, 1.46, 0.69));
        assertSits(helper, truck, players[1], 1, new Vec3(0.0, 1.46, -0.69));
        assertOutside(helper, truck, players[2]);
        helper.succeed();
    }

    /** Both ask in one tick. The first gets the wheel, and the second the seat that he left. */
    public static void twoRidersWhoAskForOneSeatAtOnceGetOneSeat(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player first = passenger(helper, jeep, 3);
        Player second = passenger(helper, jeep, 2);
        VehicleSeats.next(jeep, first);
        VehicleSeats.next(jeep, second);
        helper.assertValueEqual(jeep.seatOf(first), 0, "the seat of the one who asked first");
        helper.assertValueEqual(jeep.seatOf(second), 3, "the seat of the other one");
        helper.assertValueEqual(jeep.riderId(1), 0, "the rider of the front seat");
        helper.assertValueEqual(jeep.riderId(2), 0, "the rider of the seat that he left");
        helper.assertTrue(
                first.getVehicle() == jeep && second.getVehicle() == jeep, "somebody got out");
        helper.succeed();
    }

    /** By the packet of his seat key: from the front passenger's seat over the two rear ones. */
    public static void aPassengerInAJeepWithNoDriverMovesBehindTheWheel(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected passenger =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        jeep.setRider(1, passenger.player());
        VehicleActionPayload seatKey =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.SEAT);

        seatKey.handle(passenger.player());
        helper.assertValueEqual(jeep.seatOf(passenger.player()), 2, "the seat after one press");
        seatKey.handle(passenger.player());
        helper.assertValueEqual(jeep.seatOf(passenger.player()), 3, "the seat after two presses");
        seatKey.handle(passenger.player());
        helper.assertValueEqual(jeep.seatOf(passenger.player()), 0, "the seat after three presses");
        helper.assertTrue(
                jeep.getControllingPassenger() == passenger.player(), "he does not drive");
        helper.succeed();
    }

    public static void withAllSeatsTakenNothingChanges(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player[] players = board(helper, jeep, 4);
        for (Player player : players) {
            VehicleSeats.next(jeep, player);
        }
        for (int seat = 0; seat < players.length; seat++) {
            helper.assertValueEqual(jeep.seatOf(players[seat]), seat, "the seat of player " + seat);
        }
        helper.succeed();
    }

    /** A sneaking player cannot get in, so nobody makes room for him. */
    public static void theOldDriverStaysUntilTheNewOneIsIn(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player[] players = board(helper, jeep, 4);
        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        other.setShiftKeyDown(true);
        jeep.setRider(0, other);
        helper.assertTrue(jeep.driver() == players[0], "the old driver lost his seat");
        assertOutside(helper, jeep, other);

        other.setShiftKeyDown(false);
        jeep.setRider(0, other);
        helper.assertTrue(jeep.driver() == other, "the new driver did not get the full Jeep");
        assertOutside(helper, jeep, players[0]);
        helper.assertValueEqual(jeep.getPassengers().size(), 4, "riders");
        helper.succeed();
    }

    /**
     * The driver has no client, so the server turns his view with the car. The passenger's own
     * client does that and sends his view; the server must not cut it. In a boat both would look at
     * most 105 degrees aside.
     */
    public static void ridersLookStraightBackAlsoInATurnAndSitForward(GameTestHelper helper) {
        layRoad(helper, ARENA_LENGTH);
        VehicleEntity jeep = onRoad(helper, VehicleKind.JEEP, 8.5, 16.5, EAST, 0.0);
        ServerPlayer passenger =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4)).player();
        jeep.setRider(1, passenger);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        driver.setYRot(EAST + 180.0F);
        passenger.connection.handleMovePlayer(
                new ServerboundMovePlayerPacket.Rot(EAST + 180.0F, 0.0F, false, false));
        VehicleTestRig.hold(jeep, CarInput.GAS | CarInput.LEFT);
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(
                        40,
                        () -> {
                            float aside = Mth.wrapDegrees(driver.getYRot() - jeep.getYRot());
                            helper.assertTrue(
                                    Math.abs(aside) > 179.0F, "the driver looks aside by " + aside);
                            helper.assertValueEqual(
                                    passenger.getYRot(), EAST + 180.0F, "the passenger's view");
                            helper.assertValueEqual(
                                    driver.yHeadRot, driver.getYRot(), "the yaw of his head");
                            helper.assertValueEqual(
                                    driver.yBodyRot, jeep.getYRot(), "the yaw of his body");
                        })
                .thenExecute(() -> {
                    float turned = Mth.wrapDegrees(EAST - jeep.getYRot());
                    helper.assertTrue(turned > 45.0F, "the Jeep has only turned by " + turned);
                })
                .thenSucceed();
    }

    // ---- Who runs the car ----

    /**
     * A piston pushes his Jeep over a tripwire, and he drives on. When he gets out, the server runs
     * the Jeep again. It must not play the way of the push once more, far away from the wire.
     */
    public static void aDriverWhoGetsOutDoesNotTripAWireFarBehindHim(GameTestHelper helper) {
        BlockPos wire = new BlockPos(12, 1, 7);
        helper.setBlock(wire, Blocks.TRIPWIRE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, wire.north(), 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        double[] way = {0.5};
        helper.startSequence()
                .thenExecuteAfter(2, () -> jeep.move(MoverType.PISTON, new Vec3(0.0, 0.0, way[0])))
                .thenWaitUntil(
                        () -> helper.assertBlockProperty(wire, BlockStateProperties.POWERED, true))
                .thenExecuteFor(
                        25,
                        () -> {
                            way[0] += 0.2;
                            driver.move(start.x, start.y, start.z + way[0], 0.0F, 0.0F, true);
                        })
                .thenWaitUntil(
                        () -> helper.assertBlockProperty(wire, BlockStateProperties.POWERED, false))
                .thenExecute(() -> {
                    assertAt(helper, jeep, start.add(0.0, 0.0, 5.5));
                    driver.player().stopRiding();
                })
                .thenExecuteFor(
                        10,
                        () -> helper.assertBlockProperty(wire, BlockStateProperties.POWERED, false))
                .thenSucceed();
    }

    /** 12 blocks per second and 3 blocks/s² make 24 blocks in 4 seconds. */
    public static void anEmptyJeepRollsOnAndStopsAfterTheDriverGetsOut(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = onRoad(helper, VehicleKind.JEEP, 8.5, LANE, EAST, JEEP_TOP);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        Vec3[] leftAt = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            driver.stopRiding();
                            leftAt[0] = place(helper, jeep);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(jeep.driver() == null, "the driver is still in");
                            assertSpeed(helper, jeep, JEEP_TOP - 0.5, JEEP_TOP - 0.1);
                            helper.assertFalse(jeep.flag(CarModel.GAS), "the gas is still on");
                        })
                .thenExecuteAfter(
                        90,
                        () -> {
                            assertSpeed(helper, jeep, 0.0, 0.0);
                            Vec3 way = place(helper, jeep).subtract(leftAt[0]);
                            helper.assertTrue(
                                    way.x > 23.0 && way.x < 24.5 && Math.abs(way.z) < EXACT,
                                    "it rolled on by " + way);
                        })
                .thenSucceed();
    }

    /** The Jeep rolls with nobody at the wheel until he takes it. */
    public static void aPassengerWhoMovesBehindTheWheelAtSpeedKeepsTheSpeed(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = onRoad(helper, VehicleKind.JEEP, 8.5, LANE, EAST, JEEP_TOP);
        Player passenger = passenger(helper, jeep, 3);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        4,
                        () -> {
                            helper.assertFalse(jeep.flag(CarModel.GAS), "a passenger gives gas");
                            VehicleSeats.next(jeep, passenger);
                            helper.assertTrue(jeep.driver() == passenger, "he does not drive");
                        })
                .thenExecuteAfter(
                        1, () -> assertSpeed(helper, jeep, JEEP_TOP - 1.0, JEEP_TOP - 0.3))
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertSpeed(helper, jeep, 0.95 * JEEP_TOP, JEEP_TOP);
                            helper.assertTrue(jeep.flag(CarModel.GAS), "the gas does not show");
                        })
                .thenSucceed();
    }

    /** One Jeep spins its wheels on the spot, and one drifts round. */
    public static void aMockDrivenJeepPublishesGasDriftChargeAndBurnoutBits(GameTestHelper helper) {
        layRoad(helper, TRACK_LENGTH);
        VehicleEntity burning = driven(helper, VehicleKind.JEEP, 57.5, LANE, 0.0F, 0.0);
        VehicleTestRig.hold(burning, CarInput.GAS | CarInput.BRAKE);
        VehicleEntity drifting = driven(helper, VehicleKind.JEEP, 40.5, 18.5, EAST, JEEP_TOP);
        VehicleTestRig.hold(drifting, CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE);
        int drift = CarModel.GAS | CarModel.STEER_LEFT | CarModel.DRIFT_LEFT;
        atCarTick(
                helper,
                drifting,
                40,
                tick -> {
                    switch (tick) {
                        case 10 -> {
                            assertBits(helper, burning, CarModel.GAS | CarModel.BURNOUT);
                            assertBits(helper, drifting, drift);
                        }
                        case 25 -> assertBits(helper, drifting, drift | CarModel.CHARGE_SMALL);
                        case 40 -> {
                            assertBits(
                                    helper,
                                    drifting,
                                    drift | CarModel.CHARGE_SMALL | CarModel.CHARGE_FULL);
                            helper.succeed();
                        }
                        default -> {
                            // Nothing new in this tick.
                        }
                    }
                });
    }

    // ---- Helpers ----

    /** Makes the floor of a test a stone road. */
    static void layRoad(GameTestHelper helper, int length) {
        fill(helper, BlockPos.ZERO, new BlockPos(length - 1, 0, WIDTH - 1));
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    /** Puts a vehicle with nobody in it on the floor, already at a speed. */
    static VehicleEntity onRoad(
            GameTestHelper helper, VehicleKind kind, double x, double z, float yaw, double speed) {
        VehicleEntity vehicle =
                VehicleTestRig.builtAt(
                        helper, kind, helper.absoluteVec(new Vec3(x, FLOOR, z)), yaw);
        vehicle.car().speed = speed;
        return vehicle;
    }

    /** The same with a mock driver, so the server runs the car by the keys of the test. */
    private static VehicleEntity driven(
            GameTestHelper helper, VehicleKind kind, double x, double z, float yaw, double speed) {
        VehicleEntity vehicle = onRoad(helper, kind, x, z, yaw, speed);
        VehicleTestRig.mockDriver(helper, vehicle);
        return vehicle;
    }

    /**
     * Runs a check once after each tick of a car, with the number of ticks that this car has had,
     * so that a test can count in ticks of the car.
     */
    private static void atCarTick(
            GameTestHelper helper, VehicleEntity vehicle, int last, IntConsumer check) {
        int[] seen = new int[1];
        helper.onEachTick(() -> {
            int tick = vehicle.tickCount;
            if (tick == seen[0] || tick > last) {
                return;
            }
            helper.assertTrue(tick == seen[0] + 1, "the test missed a tick of the car");
            seen[0] = tick;
            check.accept(tick);
        });
    }

    /** Strings a Low Security fence across the lane, with a post at both ends. */
    private static void stringFence(GameTestHelper helper) {
        BlockPos first = new BlockPos(FENCE_X, FLOOR, 8);
        BlockPos last = new BlockPos(FENCE_X, FLOOR, 16);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        for (BlockPos post : List.of(first, last)) {
            helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        }
        for (BlockPos post : List.of(first, last)) {
            BlockPos place = helper.absolutePos(post);
            helper.getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            new BlockHitResult(
                                    Vec3.atCenterOf(place), Direction.NORTH, place, false));
        }
        for (int row = 0; row < 3; row++) {
            BlockPos wire = new BlockPos(FENCE_X, FLOOR + row, (int) LANE);
            helper.assertTrue(
                    helper.getBlockState(wire).is(BlockInit.ELECTRIC_FENCE.get()),
                    "no wire at " + wire);
        }
    }

    /** The wires hang over the middle of their blocks; the nose is 2.8 blocks ahead. */
    private static void assertStoppedAtTheFence(GameTestHelper helper, VehicleEntity jeep) {
        double nose = place(helper, jeep).x + 2.80;
        helper.assertTrue(nose > FENCE_X && nose < FENCE_X + 0.55, "its nose stands at x " + nose);
        assertSpeed(helper, jeep, 0.0, 0.0);
    }

    private static Player[] board(GameTestHelper helper, VehicleEntity vehicle, int count) {
        Player[] players = new Player[count];
        for (int i = 0; i < count; i++) {
            players[i] = helper.makeMockPlayer(GameType.SURVIVAL);
            VehicleSeats.board(vehicle, players[i]);
        }
        return players;
    }

    private static Player passenger(GameTestHelper helper, VehicleEntity vehicle, int seat) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        vehicle.setRider(seat, player);
        helper.assertValueEqual(vehicle.seatOf(player), seat, "the seat of the passenger");
        return player;
    }

    private static void assertSits(
            GameTestHelper helper, VehicleEntity vehicle, Player player, int seat, Vec3 feet) {
        helper.assertValueEqual(vehicle.seatOf(player), seat, "the seat");
        helper.assertTrue(player.getVehicle() == vehicle, "the player of seat " + seat + " is out");
        vehicle.positionRider(player);
        Vec3 found = player.position().subtract(vehicle.position());
        helper.assertTrue(
                found.closerThan(feet, 1.0E-4), "on seat " + seat + " the feet are at " + found);
    }

    private static void assertOutside(GameTestHelper helper, VehicleEntity vehicle, Entity player) {
        helper.assertValueEqual(vehicle.seatOf(player), -1, "the seat of the one outside");
        helper.assertTrue(player.getVehicle() == null, "he got in");
    }

    private static void assertBits(GameTestHelper helper, VehicleEntity vehicle, int expected) {
        helper.assertValueEqual(
                Integer.toBinaryString(vehicle.flags() & VehicleEntity.DRIVER_BITS),
                Integer.toBinaryString(expected),
                "the driver bits");
    }

    private static void assertSpeed(
            GameTestHelper helper, VehicleEntity vehicle, double least, double most) {
        double speed = vehicle.car().speed;
        helper.assertTrue(
                speed >= least && speed <= most,
                "the speed is " + speed + ", not " + least + " to " + most);
    }

    private static void assertAt(GameTestHelper helper, VehicleEntity vehicle, Vec3 expected) {
        helper.assertTrue(
                vehicle.position().closerThan(expected, 1.0E-4),
                "the vehicle is " + vehicle.position().subtract(expected) + " from its place");
    }

    /** Returns the place of a vehicle inside the test. */
    static Vec3 place(GameTestHelper helper, VehicleEntity vehicle) {
        return vehicle.position().subtract(helper.absoluteVec(Vec3.ZERO));
    }

    /** Writes the value in memory only, as a changed file would after its reload. */
    @SuppressWarnings("unchecked")
    private static void setJeepTopSpeed(double speed) {
        Object entry = NublarConfig.SERVER_SPEC.getValues().get("vehicles.jeep.top_speed");
        if (!(entry instanceof ModConfigSpec.ConfigValue<?> value)
                || !(value.getDefault() instanceof Double)) {
            throw new IllegalStateException("no top speed of the Jeep in the config: " + entry);
        }
        ((ModConfigSpec.ConfigValue<Double>) value).set(speed);
    }
}
