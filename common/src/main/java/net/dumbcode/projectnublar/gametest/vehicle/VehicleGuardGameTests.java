package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMoveCheck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The GameTests of the server's guard over a driven car (F4.3). An honest client drives as the real
 * one does ({@link VehicleTestRig.Connected#honestTicks}); a changed one sends any place that it
 * likes ({@link VehicleTestRig.Connected#move}). The server's guard sees the packets only.
 *
 * <p>With the start values the guard gives a Jeep 1.925 blocks of way and 13.27 degrees of turn per
 * server tick, and saves up 10 ticks of both: 19.25 blocks and 132 degrees.
 */
public final class VehicleGuardGameTests {
    private static final BlockPos ARENA_PLACE = new BlockPos(12, 1, 12);

    /** At the west end of the long track; a car drives to the east from here. */
    private static final BlockPos TRACK_PLACE = new BlockPos(5, 1, 12);

    private static final float SOUTH = 0.0F;
    private static final float WEST = 90.0F;
    private static final float EAST = -90.0F;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    /** After so many quiet ticks a driver has all of his allowance again. */
    private static final int QUIET_TICKS = 11;

    /** The guard speed of a Jeep, 38.5, is gone after 39 ticks in a stall. */
    private static final int STALLED_TICKS = 45;

    /** How high {@link Drive#flyUp} goes, in blocks. */
    private static final double FLOWN_UP = 2.9;

    private static final double EXACT = 1.0E-4;

    private VehicleGuardGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- An honest driver ----

    /** 30 ticks at 28 blocks per second are 42 blocks. */
    public static void anHonestJeepAtTopSpeedIsNeverSetBack(GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.driver.rollAt(28.0))
                .thenExecuteFor(30, () -> drive.driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    drive.assertWent(42.0, 0.0, 0.0, 0.05);
                    drive.assertLastSpeed(28.0);
                })
                .thenSucceed();
    }

    /**
     * A bad connection: nothing for three ticks, then four moves at once. A burnout start gives the
     * boost, and 16 ticks at 35 blocks per second are 28 blocks.
     */
    public static void anHonestBoostedJeepWithFourLatePacketsInOneTickIsNeverSetBack(
            GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        int[] tick = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.fireBurnoutBoost();
                            drive.driver.rollAt(35.0);
                        })
                .thenExecuteFor(
                        16,
                        () -> {
                            tick[0]++;
                            if (tick[0] % 4 == 0) {
                                drive.driver.honestTicks(CarInput.GAS, 4);
                            }
                        })
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    drive.assertWent(28.0, 0.0, 0.0, 0.1);
                })
                .thenSucceed();
    }

    /** The server or the connection stops for half a second: 10 ticks at 28 blocks per second. */
    public static void anHonestJeepWithTenLatePacketsInOneTickIsNeverSetBack(
            GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.driver.rollAt(28.0);
                            drive.driver.honestTicks(CarInput.GAS, 10);
                            drive.assertNeverSetBack();
                            drive.assertWent(14.0, 0.0, 0.0, 0.05);
                        })
                .thenSucceed();
    }

    /** The truck turns by about 65 degrees, and at the release its slide of 38 degrees goes. */
    public static void anHonestDriftAndItsReleaseOnTheTruckAreNeverSetBack(GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.TRUCK, new BlockPos(14, 1, 19), EAST);
        double[] speed = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.driver.rollAt(12.0))
                .thenExecuteFor(
                        22, () -> drive.driver.honestTicks(CarInput.HANDBRAKE | CarInput.LEFT, 1))
                .thenExecute(() -> speed[0] = VehicleMoveCheck.lastSpeed(drive.vehicle))
                .thenExecuteFor(7, () -> drive.driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    Vec3 way = drive.way();
                    helper.assertTrue(way.horizontalDistance() > 14.0, "it went " + way);
                    float turn = drive.vehicle.getYRot() - EAST;
                    helper.assertTrue(turn < -50.0F, "it turned by " + turn);
                    double after = VehicleMoveCheck.lastSpeed(drive.vehicle);
                    helper.assertTrue(
                            after > speed[0] + 1.0,
                            "no boost after the drift: " + speed[0] + ", then " + after);
                })
                .thenSucceed();
    }

    /** The road is 3 blocks up; one block of it is a ledge, and at its end is the cliff. */
    public static void anHonestJeepUpALedgeDownALedgeAndOffAThreeBlockCliffIsNeverSetBack(
            GameTestHelper helper) {
        fill(helper, new BlockPos(1, 1, 9), new BlockPos(34, 3, 15), Blocks.STONE);
        fill(helper, new BlockPos(18, 4, 9), new BlockPos(24, 4, 15), Blocks.STONE);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE.above(3), EAST);
        double[] highest = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.driver.rollAt(14.0))
                .thenWaitUntil(() -> {
                    drive.driver.honestTicks(CarInput.GAS, 1);
                    highest[0] = Math.max(highest[0], drive.way().y);
                    helper.assertTrue(
                            drive.vehicle.onGround() && drive.way().y < -2.0,
                            "it is not at the foot of the cliff yet");
                })
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    helper.assertTrue(highest[0] >= 1.0, "it did not climb the ledge");
                    helper.assertTrue(
                            Math.abs(drive.way().y + 3.0) < EXACT,
                            "it stands at a wrong height: " + drive.way());
                    helper.assertTrue(drive.way().x > 30.0, "it went " + drive.way());
                })
                .thenSucceed();
    }

    /**
     * On a road that makes a Jeep faster by a fifth its boost gives 42 blocks per second. Ten late
     * packets then have more way than the 19.25 blocks that a common road allows. All of it happens
     * in one tick, so no other test sees the changed config.
     */
    public static void withARoadSpeedFactorOfOnePointTwoAnHonestJeepIsNeverSetBack(
            GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            ModConfigSpec.ConfigValue<Double> road =
                                    configOfTheJeep("ground.road.speed");
                            double before = road.get();
                            try {
                                road.set(1.2);
                                VehicleKind.JEEP.dropHandlingCache();
                                drive.fireBurnoutBoost();
                                drive.driver.rollAt(42.0);
                                drive.driver.honestTicks(CarInput.GAS, 10);
                            } finally {
                                road.set(before);
                                VehicleKind.JEEP.dropHandlingCache();
                            }
                            drive.assertNeverSetBack();
                            helper.assertTrue(drive.way().x > 20.0, "it went " + drive.way());
                        })
                .thenSucceed();
    }

    /**
     * The server owner sets the top speed from 28 to 5 while a Jeep drives. It loses 0.4 per tick
     * then, and ten late packets go 12.9 blocks. A guard for 5 blocks per second saves up 3.4.
     */
    public static void aLowerTopSpeedInTheConfigSetsNoDrivingJeepBack(GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.driver.rollAt(28.0);
                            withConfigOfTheJeep(
                                    Map.of("top_speed", 5.0),
                                    () -> drive.driver.honestTicks(CarInput.GAS, 10));
                            drive.assertNeverSetBack();
                            helper.assertTrue(drive.way().x > 12.0, "it went " + drive.way());
                        })
                .thenSucceed();
    }

    /**
     * On a server where the road allows 5 blocks per second and water two blocks deep 20, the guard
     * takes a move of 8 blocks in the water, and sets the same one back on the road. All of it
     * happens in one tick, so no other test sees the changed config. The guard's own ticks run here
     * one after another, because its limit comes down slowly.
     */
    public static void onTheBottomOfFastDeepWaterTheGuardTakesMoreWayThanOnTheRoad(
            GameTestHelper helper) {
        fill(helper, new BlockPos(1, 1, 14), new BlockPos(40, 2, 22), Blocks.STONE);
        fill(helper, new BlockPos(2, 1, 15), new BlockPos(39, 2, 21), Blocks.WATER);
        Drive dry = new Drive(helper, VehicleKind.JEEP, new BlockPos(6, 1, 6), EAST);
        Drive wet = new Drive(helper, VehicleKind.JEEP, new BlockPos(6, 1, 18), EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () ->
                                withConfigOfTheJeep(
                                        Map.of("top_speed", 5.0, "deep_water_speed", 20.0),
                                        () -> {
                                            for (int tick = 0; tick < 220; tick++) {
                                                VehicleMoveCheck.serverTick(dry.vehicle);
                                                VehicleMoveCheck.serverTick(wet.vehicle);
                                            }
                                            dry.sendWay(8.0, 0.0, 0.0);
                                            wet.sendWay(8.0, 0.0, 0.0);
                                        }))
                .thenExecute(() -> {
                    dry.assertSetBackTimes(1);
                    dry.assertWent(0.0, 0.0, 0.0, EXACT);
                    wet.assertNeverSetBack();
                    wet.assertWent(8.0, 0.0, 0.0, EXACT);
                })
                .thenSucceed();
    }

    /**
     * The Jeep crosses a road that is one block high and leaves it over the side at a slant, with
     * two wheels beyond the edge for a while. It goes up once and down once.
     */
    public static void anHonestJeepOverTheSideOfARaisedRoadIsNeverSetBackAndDoesNotShake(
            GameTestHelper helper) {
        pave(helper);
        fill(helper, new BlockPos(11, 1, 9), new BlockPos(40, 1, 14), Blocks.STONE);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST + 12.0F);
        double[] height = new double[1];
        int[] ups = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.driver.rollAt(14.0))
                .thenExecuteFor(
                        30,
                        () -> {
                            drive.driver.honestTicks(CarInput.GAS, 1);
                            ups[0] += drive.way().y > height[0] + 0.3 ? 1 : 0;
                            height[0] = drive.way().y;
                        })
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    helper.assertTrue(
                            drive.way().x > 14.0 && Math.abs(drive.way().y) < EXACT,
                            "it did not cross the road: " + drive.way());
                    helper.assertValueEqual(ups[0], 1, "the ticks in which the Jeep went up");
                })
                .thenSucceed();
    }

    /** The water is 4 deep. The Jeep starts near its top and sinks by 0.1 per tick. */
    public static void aJeepThatSinksInWaterIsNeverSetBack(GameTestHelper helper) {
        fill(helper, new BlockPos(9, 1, 8), new BlockPos(15, 4, 16), Blocks.STONE);
        fill(helper, new BlockPos(10, 1, 9), new BlockPos(14, 4, 15), Blocks.WATER);
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE.above(3), SOUTH);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.sendWay(0.0, 0.0, 0.0))
                .thenExecuteFor(30, () -> drive.sendWay(0.0, -0.1, 0.0))
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    drive.assertWent(0.0, -3.0, 0.0, EXACT);
                    helper.assertTrue(drive.vehicle.onGround(), "it does not stand on the bottom");
                })
                .thenSucceed();
    }

    // ---- In a stall ----

    /**
     * 0.2 block in a tick are 4 blocks per second: the pace at which a Jeep crawls through 2 deep.
     */
    public static void aChangedClientThatDrivesInAStallIsSetBack(GameTestHelper helper) {
        threeDeep(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, new BlockPos(20, 1, 18), EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        STALLED_TICKS,
                        () -> {
                            helper.assertTrue(
                                    VehicleTerrain.isStalled(drive.vehicle), "it does not stall");
                            drive.sendWay(0.2, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                        })
                .thenExecuteFor(20, () -> drive.sendWay(0.2, 0.0, 0.0))
                .thenExecute(() -> drive.assertWent(0.0, 0.0, 0.0, EXACT))
                .thenSucceed();
    }

    /**
     * The Jeep has stood in its stall for so long that the guard has nothing left for it. Then its
     * cable pulls it over the bottom. When the hook comes off, his game hears of it eight ticks
     * later.
     */
    public static void anHonestStalledCarOnACableIsNeverSetBack(GameTestHelper helper) {
        threeDeep(helper);
        BlockPos stone = new BlockPos(40, 1, 18);
        helper.setBlock(stone, Blocks.STONE);
        Drive drive = new Drive(helper, VehicleKind.JEEP, new BlockPos(20, 1, 18), EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        STALLED_TICKS,
                        () -> VehicleHookGameTests.putOn(helper, drive.vehicle, stone))
                .thenExecuteAfter(START_TICKS, () -> drive.driver.honestTicks(CarInput.GAS, 1))
                .thenExecuteFor(60, () -> drive.driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertTrue(VehicleTerrain.isStalled(drive.vehicle), "it does not stall");
                    helper.assertTrue(drive.way().x > 7.0, "the cable moved it by " + drive.way());
                    VehicleWinchGameTests.press(drive.vehicle, VehicleActionPayload.WINCH);
                    helper.assertFalse(VehicleWinch.isHooked(drive.vehicle), "the hook is on");
                })
                .thenExecuteFor(8, () -> drive.sendWay(0.15, 0.0, 0.0))
                .thenExecute(drive::assertNeverSetBack)
                .thenSucceed();
    }

    /**
     * The ground goes from under a stalled Jeep, but for a ledge under its tail. It sinks onto that
     * ledge and slides off it with no engine.
     */
    public static void aStalledJeepThatSlidesOffALedgeUnderWaterIsNeverSetBack(
            GameTestHelper helper) {
        fill(helper, new BlockPos(12, 1, 7), new BlockPos(45, 8, 18), Blocks.STONE);
        fill(helper, new BlockPos(14, 6, 9), new BlockPos(43, 8, 16), Blocks.WATER);
        Drive drive = new Drive(helper, VehicleKind.JEEP, new BlockPos(24, 6, 12), EAST);
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(STALLED_TICKS, () -> drive.driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    helper.assertTrue(VehicleTerrain.isStalled(drive.vehicle), "it does not stall");
                    drive.assertWent(0.0, 0.0, 0.0, EXACT);
                    // The tail is at x 21.4 and the rear wheels end at 22.3.
                    fill(helper, new BlockPos(22, 1, 9), new BlockPos(43, 5, 16), Blocks.WATER);
                    fill(helper, new BlockPos(14, 4, 9), new BlockPos(21, 5, 16), Blocks.WATER);
                })
                .thenWaitUntil(() -> {
                    drive.driver.honestTicks(0, 1);
                    helper.assertTrue(
                            drive.vehicle.onGround() && drive.way().y < -4.9,
                            "it is not on the bottom: " + drive.way());
                })
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    helper.assertTrue(drive.way().x > 0.5, "it slid only by " + drive.way());
                })
                .thenSucceed();
    }

    /** Fills a basin on the south half of the track with water three blocks deep. */
    private static void threeDeep(GameTestHelper helper) {
        fill(helper, new BlockPos(14, 1, 13), new BlockPos(46, 3, 22), Blocks.STONE);
        fill(helper, new BlockPos(15, 1, 14), new BlockPos(45, 3, 21), Blocks.WATER);
    }

    // ---- Too fast ----

    public static void aMoveOfTwentyBlocksAfterStandingStillIsSetBack(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(20.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** 5 blocks per tick are 100 blocks per second; what was saved up is gone after 6 ticks. */
    public static void drivingAboveTheGuardSpeedIsSetBackWithinTwentyTicks(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        int[] ticks = new int[1];
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenWaitUntil(() -> {
                    ticks[0]++;
                    drive.sendWay(5.0, 0.0, 0.0);
                    helper.assertTrue(drive.setBacks() > 0, "not set back yet");
                })
                .thenExecute(() -> {
                    helper.assertTrue(ticks[0] <= 20, "it took " + ticks[0] + " ticks");
                    drive.assertWent(5.0 * (ticks[0] - 1), 0.0, 0.0, EXACT);
                })
                .thenSucceed();
    }

    /** The refused way is paid as well, so a changed client cannot try places for nothing. */
    public static void aRefusedPacketGivesNoAllowanceBack(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(20.0, 0.0, 0.0);
                            drive.sendWay(1.0, 0.0, 0.0);
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.sendWay(1.0, 0.0, 0.0);
                            drive.assertWent(1.0, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /**
     * One packet can hold the way of 10 ticks. The server's own car goes on with the speed that it
     * measured when the driver leaves the wheel, and that is no speed of 300 blocks per second.
     */
    public static void aDriverWhoLeavesTheWheelAfterABurstLeavesNoCarAboveTheGuardSpeed(
            GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.sendWay(0.0, 0.0, 0.0))
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.sendWay(15.0, 0.0, 0.0);
                            drive.assertWent(15.0, 0.0, 0.0, EXACT);
                            drive.assertLastSpeed(38.5);
                            drive.vehicle.setRider(1, drive.driver.player());
                            double speed = drive.vehicle.car().speed;
                            helper.assertTrue(
                                    speed > 20.0 && speed < 38.51,
                                    "the server's car rolls at " + speed);
                        })
                .thenSucceed();
    }

    /**
     * The way that is left belongs to the Jeep: 1.25 blocks, and some ticks later 5.3. For one tick
     * nobody is at the wheel, so the server sees a new driver.
     */
    public static void aChangeOfSeatsGivesNoNewAllowance(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        double[] rolledTo = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.sendWayAndLeaveTheWheel(18.0))
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.takeTheWheelAgain();
                            rolledTo[0] = drive.way().x;
                        })
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.sendWay(8.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(rolledTo[0], 0.0, 0.0, EXACT);
                        })
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(8.0, 0.0, 0.0);
                            drive.assertWent(rolledTo[0] + 8.0, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /**
     * With nobody at the wheel the Jeep rolls on, here for about 24 blocks in 14 ticks. That is
     * farther than all the way that the server saves up, 19.25 blocks, and still it is paid: about
     * 8 blocks are left.
     */
    public static void theWayThatAJeepRollsWithNobodyAtTheWheelIsPaid(GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        double[] rolledTo = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.sendWayAndLeaveTheWheel(18.0))
                .thenExecuteAfter(
                        14,
                        () -> {
                            drive.takeTheWheelAgain();
                            rolledTo[0] = drive.way().x;
                            helper.assertTrue(
                                    rolledTo[0] > 18.0 + 19.25, "it rolled to " + drive.way());
                        })
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.sendWay(14.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(rolledTo[0], 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** A command brings the Jeep 30 blocks on in one tick. The 15 blocks after that are driven. */
    public static void aTeleportIsNoWayThatAJeepPays(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            Vec3 at = drive.vehicle.position();
                            drive.vehicle.teleportTo(at.x + 30.0, at.y, at.z);
                        })
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.sendWay(15.0, 0.0, 0.0);
                            drive.assertNeverSetBack();
                            drive.assertWent(45.0, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** Each move costs the server a look at all blocks around the car, however short it is. */
    public static void afterTwentyMovesInOneTickTheRestIsLeftUnread(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            for (int move = 0; move < 30; move++) {
                                drive.sendWay(0.01, 0.0, 0.0);
                            }
                            drive.assertWent(0.2, 0.0, 0.0, EXACT);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.sendWay(0.01, 0.0, 0.0);
                            drive.assertWent(0.21, 0.0, 0.0, EXACT);
                            drive.assertNeverSetBack();
                        })
                .thenSucceed();
    }

    /** The connection of the driver is gone: his Jeep stands for everybody, and it stays. */
    public static void aDriverWhoWasSilentForASecondLeavesAJeepThatStays(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        Vec3[] place = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.driver.rollAt(20.0))
                .thenExecuteFor(5, () -> drive.driver.honestTicks(CarInput.GAS, 1))
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertTrue(drive.way().x > 4.0, "it went " + drive.way());
                            place[0] = drive.vehicle.position();
                            drive.assertLastSpeed(0.0);
                            drive.driver.player().stopRiding();
                            helper.assertTrue(drive.vehicle.driver() == null, "he drives on");
                        })
                .thenExecuteAfter(
                        20,
                        () ->
                                helper.assertTrue(
                                        drive.vehicle.position().closerThan(place[0], EXACT),
                                        "it rolled to " + drive.way()))
                .thenSucceed();
    }

    /** The Jeep turns about its rear axle, so the turn is no way. */
    public static void aTurnBeyondTheTurnAllowanceIsSetBack(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendTurn(140.0F);
                            drive.assertSetBackTimes(1);
                            helper.assertValueEqual(
                                    drive.vehicle.getYRot(), SOUTH, "the yaw after the refusal");
                        })
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendTurn(120.0F);
                            drive.assertSetBackTimes(1);
                            helper.assertValueEqual(
                                    drive.vehicle.getYRot(), 120.0F, "the yaw of a turn it takes");
                        })
                .thenSucceed();
    }

    // ---- Into and through things ----

    /**
     * The truck turns by 90 degrees about its rear point. A post stands where its front comes by at
     * 45 degrees, and touches it neither before nor after the turn. Without the post the same move
     * is taken.
     */
    public static void aTruckThatTurnsThroughAPostInOneMoveIsSetBack(GameTestHelper helper) {
        BlockPos foot = new BlockPos(7, 1, 17);
        fill(helper, foot, foot.above(2), Blocks.STONE);
        Drive drive = new Drive(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 19), SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendTurn(90.0F);
                            drive.assertSetBackTimes(1);
                            helper.assertValueEqual(
                                    drive.vehicle.getYRot(), SOUTH, "the yaw after the refusal");
                            fill(helper, foot, foot.above(2), Blocks.AIR);
                        })
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendTurn(90.0F);
                            drive.assertSetBackTimes(1);
                            helper.assertValueEqual(
                                    drive.vehicle.getYRot(), WEST, "the yaw with no post");
                        })
                .thenSucceed();
    }

    /**
     * Ten late moves of 1.9 blocks come in one tick. The plate is 16.5 blocks ahead, and the last
     * move ends beyond it.
     */
    public static void tenLateMovesInOneTickPressThePlateOnTheWay(GameTestHelper helper) {
        BlockPos plate = new BlockPos(22, 1, 12);
        helper.setBlock(plate, Blocks.OAK_PRESSURE_PLATE);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(QUIET_TICKS, drive::sendTenLateMoves)
                .thenExecuteAfter(
                        1,
                        () -> helper.assertBlockProperty(plate, PressurePlateBlock.POWERED, true))
                .thenSucceed();
    }

    /** As with the plate. The portal must not carry the Jeep away here, so it goes at once. */
    public static void tenLateMovesInOneTickEnterThePortalOnTheWay(GameTestHelper helper) {
        BlockPos portal = new BlockPos(22, 1, 12);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            helper.setBlock(portal, Blocks.NETHER_PORTAL);
                            drive.sendTenLateMoves();
                            boolean isEntered = drive.vehicle.portalProcess != null;
                            drive.vehicle.portalProcess = null;
                            helper.setBlock(portal, Blocks.AIR);
                            helper.assertTrue(isEntered, "the Jeep jumped over the portal");
                        })
                .thenSucceed();
    }

    /** The tail of the Jeep is 0.41 block before the wall. */
    public static void aPoseWithItsTailATenthOfABlockInAWallIsSetBack(GameTestHelper helper) {
        fill(helper, new BlockPos(10, 1, 8), new BlockPos(14, 2, 8), Blocks.STONE);
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(0.0, 0.0, -0.51);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                            drive.sendWay(0.0, 0.0, -0.40);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, -0.40, EXACT);
                        })
                .thenSucceed();
    }

    /**
     * All that the Jeep has saved up brings it from the front of the wall to its back. Without the
     * wall the same move is taken.
     */
    public static void aMoveThroughAWallIsSetBackAlthoughBothEndsAreFree(GameTestHelper helper) {
        BlockPos from = new BlockPos(9, 1, 8);
        BlockPos to = new BlockPos(9, 4, 16);
        fill(helper, from, to, Blocks.STONE);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(18.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                            fill(helper, from, to, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(18.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(18.0, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** The other Jeep reaches to x 6.9, and the driven one 1.4 to each side of its place. */
    public static void aPoseInsideAnotherVehicleIsSetBack(GameTestHelper helper) {
        VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 12), SOUTH);
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(-4.3, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                        })
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(-4.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(-4.0, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** Somebody has put a block into the hood. It must not hold the car for ever. */
    public static void aJeepThatABlockWasPutIntoDrivesOutOfIt(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.setBlock(ARENA_PLACE.south(2), Blocks.STONE);
        fill(helper, new BlockPos(9, 1, 17), new BlockPos(15, 2, 17), Blocks.STONE);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(0.0, 0.0, -1.0);
                            drive.assertSetBackTimes(0);
                            drive.assertWent(0.0, 0.0, -1.0, EXACT);
                            drive.sendWay(0.0, 0.0, 3.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, -1.0, EXACT);
                        })
                .thenSucceed();
    }

    /** The border is 8 blocks from the Jeep, whose nose is 2.8 ahead of its place. */
    public static void aMoveOverTheWorldBorderIsSetBack(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            WorldBorder border = helper.getLevel().getWorldBorder();
                            double x = border.getCenterX();
                            double z = border.getCenterZ();
                            double size = border.getSize();
                            // All in one tick, so no other test meets this border.
                            try {
                                border.setCenter(drive.vehicle.getX(), drive.vehicle.getZ());
                                border.setSize(16.0);
                                drive.sendWay(9.0, 0.0, 0.0);
                                drive.assertWent(0.0, 0.0, 0.0, EXACT);
                                drive.sendWay(6.0, 0.0, 0.0);
                                drive.assertWent(0.0, 0.0, 0.0, EXACT);
                                drive.sendWay(4.0, 0.0, 0.0);
                                drive.assertWent(4.0, 0.0, 0.0, EXACT);
                            } finally {
                                border.setSize(size);
                                border.setCenter(x, z);
                            }
                            drive.assertSetBackTimes(1);
                        })
                .thenSucceed();
    }

    // ---- Up in the air ----

    /**
     * A jump at full launch speed ends 6.48 blocks up, and one block is for a climbed ledge. Each
     * of these moves goes as high as the guard lets it.
     */
    public static void aClimbInTheAirNeverPassesSevenAndAHalfBlocksAboveTheLastStandingPlace(
            GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.sendWay(0.0, 0.0, 0.0);
                            drive.sendWay(0.0, 1.7, 0.0);
                            for (int move = 1; move < 18; move++) {
                                drive.sendWay(0.0, 0.7 - 0.04 * move, 0.0);
                            }
                            drive.assertNeverSetBack();
                            drive.assertWent(0.0, 7.48, 0.0, EXACT);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.sendWay(0.0, 0.05, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 7.48, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** After it was set back the car falls from rest, and that is taken all the way down. */
    public static void hoveringIsSetBackOnceTheCeilingHasFallenBelowIt(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        int[] ticks = new int[1];
        double[] fall = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.sendWay(0.0, 0.0, 0.0);
                            drive.sendWay(0.0, 1.0, 0.0);
                            drive.sendWay(0.0, 1.0, 0.0);
                            drive.assertWent(0.0, 2.0, 0.0, EXACT);
                        })
                .thenWaitUntil(() -> {
                    ticks[0]++;
                    drive.sendWay(0.0, 0.0, 0.0);
                    helper.assertTrue(drive.setBacks() > 0, "it still hovers");
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            ticks[0] > 20 && ticks[0] < 50,
                            "it hovered for " + ticks[0] + " ticks");
                    drive.driver.sent().clear();
                })
                .thenWaitUntil(() -> {
                    fall[0] += 0.04;
                    drive.sendWay(0.0, -Math.min(fall[0], drive.way().y), 0.0);
                    helper.assertTrue(drive.vehicle.onGround(), "it still falls");
                })
                .thenExecute(() -> {
                    drive.assertNeverSetBack();
                    drive.assertWent(0.0, 0.0, 0.0, EXACT);
                })
                .thenSucceed();
    }

    /** One move in 4 ticks: with a limit that only counts moves it would fly for 7 seconds. */
    public static void aDriverWhoSendsFewMovesFliesNoLongerThanAnother(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        int[] ticks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, drive::flyUp)
                .thenWaitUntil(() -> {
                    ticks[0]++;
                    if (ticks[0] % 4 == 0) {
                        drive.sendWay(0.0, 0.0, 0.0);
                    }
                    helper.assertTrue(drive.setBacks() > 0, "it still hovers");
                })
                .thenExecute(() ->
                        helper.assertTrue(
                                ticks[0] > 30 && ticks[0] <= 52,
                                "it hovered for " + ticks[0] + " ticks"))
                .thenSucceed();
    }

    /**
     * After 10 silent ticks the server lets the Jeep fall itself. A late move from up there is
     * refused, and tells the driver's client where the Jeep stands now.
     */
    public static void aJeepWhoseDriverGoesSilentInTheAirComesDown(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        int[] ticks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, drive::flyUp)
                .thenExecuteAfter(9, () -> drive.assertWent(0.0, FLOWN_UP, 0.0, EXACT))
                .thenWaitUntil(() -> {
                    ticks[0]++;
                    helper.assertTrue(drive.vehicle.onGround(), "it hangs at " + drive.way());
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            ticks[0] > 8 && ticks[0] < 30, "it fell for " + ticks[0] + " ticks");
                    drive.assertNeverSetBack();
                    drive.assertWent(0.0, 0.0, 0.0, EXACT);
                    drive.sendWay(0.0, FLOWN_UP, 0.0);
                    drive.assertSetBackTimes(1);
                    helper.assertValueEqual(
                            corrections(drive.driver).getFirst().y(), drive.start.y, "the answer");
                })
                .thenSucceed();
    }

    /**
     * A changed client sends one bad move in the air and then glides. It gets nowhere: the Jeep
     * comes down below the place of the refusal, and only there it drives on.
     */
    public static void afterARefusalInTheAirAJeepComesDownAndDoesNotGlide(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        int[] ticks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.flyUp();
                            drive.sendWay(30.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                        })
                .thenWaitUntil(() -> {
                    ticks[0]++;
                    drive.sendWay(1.4, -0.04, 0.0);
                    helper.assertTrue(drive.vehicle.onGround(), "it glides at " + drive.way());
                })
                .thenExecute(() -> {
                    helper.assertTrue(ticks[0] < 40, "it glided for " + ticks[0] + " ticks");
                    drive.assertWent(0.0, 0.0, 0.0, EXACT);
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            drive.sendWay(1.4, 0.0, 0.0);
                            drive.assertWent(1.4, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /**
     * A player hops off the wheel and back in the air, again and again, and says each time that the
     * Jeep is as high as before. Only the first hop lets it begin its fall anew.
     */
    public static void changesOfSeatsInTheAirHoldNoJeepUp(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        int[] ticks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, drive::flyUp)
                .thenWaitUntil(() -> {
                    int step = ticks[0] % 6;
                    ticks[0]++;
                    if (step == 0) {
                        drive.leaveTheWheel();
                    } else if (step == 1) {
                        drive.takeTheWheelAgain();
                    } else if (step > 2) {
                        drive.sendWay(0.0, 0.0, 0.0);
                    }
                    helper.assertTrue(drive.vehicle.onGround(), "it hangs at " + drive.way());
                })
                .thenExecute(() -> {
                    helper.assertTrue(ticks[0] < 100, "it hung for " + ticks[0] + " ticks");
                    drive.assertWent(0.0, 0.0, 0.0, EXACT);
                })
                .thenSucceed();
    }

    public static void aFalseOnGroundInThePacketChangesNothing(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            Vec3 at = drive.vehicle.position();
                            drive.driver.move(at.x, at.y, at.z + 0.5, SOUTH, 0.0F, false);
                            drive.assertWent(0.0, 0.0, 0.5, EXACT);
                            helper.assertTrue(drive.vehicle.onGround(), "it stands on the floor");
                            drive.driver.move(at.x, at.y + 1.0, at.z, SOUTH, 0.0F, true);
                            drive.assertWent(0.0, 1.0, 0.0, EXACT);
                            helper.assertFalse(drive.vehicle.onGround(), "it is in the air");
                        })
                .thenSucceed();
    }

    // ---- Packets that count for nothing ----

    public static void aPassengersMovePacketChangesNothing(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        VehicleTestRig.Connected passenger =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        jeep.setRider(1, passenger.player());
        helper.assertValueEqual(jeep.seatOf(passenger.player()), 1, "the seat of the passenger");
        Vec3 before = jeep.position();
        helper.startSequence()
                .thenExecuteFor(
                        5,
                        () -> passenger.move(before.x, before.y, before.z + 0.5, SOUTH, 0.0F, true))
                .thenExecute(() -> {
                    helper.assertValueEqual(jeep.position(), before, "the place");
                    assertCorrections(helper, passenger, 0);
                })
                .thenSucceed();
    }

    public static void theFirstPacketsAfterASeatChangeChangeNothing(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        VehicleTestRig.Connected player =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        Vec3 before = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            jeep.setRider(0, player.player());
                            helper.assertTrue(jeep.driver() == player.player(), "no driver");
                            player.move(before.x, before.y, before.z + 0.5, SOUTH, 0.0F, true);
                            helper.assertValueEqual(jeep.position(), before, "the place");
                            assertCorrections(helper, player, 0);
                        })
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            player.move(before.x, before.y, before.z + 0.5, SOUTH, 0.0F, true);
                            helper.assertTrue(
                                    Math.abs(jeep.getZ() - before.z - 0.5) < EXACT,
                                    "the server takes no move at all");
                        })
                .thenSucceed();
    }

    /** The guard is about the vehicles of this mod only. */
    public static void aBoatIsStillMovedByVanilla(GameTestHelper helper) {
        Boat boat = helper.spawn(EntityTypes.OAK_BOAT, ARENA_PLACE);
        VehicleTestRig.Connected rower =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        helper.assertTrue(rower.player().startRiding(boat), "he does not get into the boat");
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            Vec3 at = boat.position();
                            rower.move(at.x + 0.2, at.y, at.z, boat.getYRot(), 0.0F, true);
                            helper.assertTrue(
                                    boat.position().closerThan(at.add(0.2, 0.0, 0.0), EXACT),
                                    "the boat is at " + boat.position() + ", it was at " + at);
                            assertCorrections(helper, rower, 0);
                        })
                .thenSucceed();
    }

    /** Vanilla ends the connection of a client that sends no number for an angle. */
    public static void anInfiniteYawNeverReachesTheGuard(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            Vec3 at = drive.vehicle.position();
                            float infinite = Float.POSITIVE_INFINITY;
                            drive.driver.move(at.x, at.y, at.z + 0.5, infinite, 0.0F, true);
                            drive.assertNeverSetBack();
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                            helper.assertValueEqual(drive.vehicle.getYRot(), SOUTH, "the yaw");
                        })
                .thenSucceed();
    }

    /** Vanilla does not test a place for this, so the guard does. */
    public static void anInfinitePlaceIsRefused(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        double infinite = Double.POSITIVE_INFINITY;
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteAfter(1, () -> drive.sendWay(infinite, 0.0, 0.0))
                .thenExecuteAfter(1, () -> drive.sendWay(0.0, -infinite, 0.0))
                .thenExecuteAfter(1, () -> drive.sendWay(0.0, 0.0, infinite))
                .thenExecute(() -> {
                    drive.assertSetBackTimes(3);
                    drive.assertWent(0.0, 0.0, 0.0, EXACT);
                })
                .thenSucceed();
    }

    // ---- A new driver, and what the driver tells of the flight ----

    /**
     * An empty Jeep rolls at about 20 blocks per second, and a passenger takes the wheel. His game
     * saw it two blocks behind the place of the server, so his first move goes back. The Jeep is no
     * slower by that, and a cow behind it is not run over.
     */
    public static void aNewDriverOfARollingJeepKeepsItsSpeedAndHitsNobodyBehindIt(
            GameTestHelper helper) {
        pave(helper);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        Mob[] cow = new Mob[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.driver.rollAt(20.0))
                .thenExecuteFor(5, () -> drive.driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(drive::leaveTheWheel)
                .thenExecuteAfter(
                        3,
                        () -> {
                            drive.takeTheWheelAgain();
                            // The tail is 3.09 behind the place, and the cow is 0.9 wide.
                            double behind = TRACK_PLACE.getX() + 0.5 + drive.way().x - 4.2;
                            cow[0] =
                                    helper.spawnWithNoFreeWill(
                                            EntityTypes.COW, new Vec3(behind, 1.0, 12.5));
                        })
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            double before = VehicleMoveCheck.lastSpeed(drive.vehicle);
                            helper.assertTrue(
                                    before > 18.0, "nobody drives, and it rolls at " + before);
                            drive.sendWay(-2.0, 0.0, 0.0);
                            drive.assertNeverSetBack();
                            drive.assertLastSpeed(before);
                            helper.assertValueEqual(
                                    cow[0].getHealth(), cow[0].getMaxHealth(), "the cow's health");
                            drive.leaveTheWheel();
                            double speed = drive.vehicle.car().speed;
                            helper.assertTrue(speed > 18.0, "it rolls on at " + speed);
                        })
                .thenSucceed();
    }

    /** A changed client drives a truck that stands, and says that its nose points down by 43. */
    public static void aFalseFlightPoseOfAStandingTruckPutsNoRiderIntoTheRoad(
            GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 16), SOUTH);
        ServerPlayer passenger =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(3, 1, 3)).player();
        drive.vehicle.setRider(1, passenger);
        VehicleStatePayload flies = stateOf(drive.vehicle, CarModel.AIR, 0.0F);
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(
                        20,
                        () -> {
                            Vec3 at = drive.vehicle.position();
                            flies.handle(drive.driver.player());
                            drive.driver.move(at.x, at.y, at.z, SOUTH, 43.0F, true);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(drive.vehicle.flag(CarModel.AIR), "the state did not come");
                    helper.assertTrue(drive.vehicle.getXRot() > 42.0F, "nor did the pitch");
                    for (ServerPlayer rider : List.of(drive.driver.player(), passenger)) {
                        double eyes = rider.getEyeY() - drive.start.y;
                        helper.assertTrue(eyes > 2.5, "his eyes are " + eyes + " above the road");
                        helper.assertFalse(rider.isInWall(), "a rider is in the road");
                    }
                })
                .thenSucceed();
    }

    /** The Jeep falls over the side of a ramp. For the server it goes on as such a fall. */
    public static void aFallOverTheSideStaysOneWhenTheDriverLeavesTheWheel(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        int falls = CarModel.AIR | CarModel.SIDE_FALL;
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.flyUp();
                            stateOf(drive.vehicle, falls, 12.0F).handle(drive.driver.player());
                            drive.leaveTheWheel();
                            helper.assertTrue(drive.vehicle.car().sideFall, "it is a jump now");
                            helper.assertValueEqual(drive.vehicle.car().airRoll, 12.0, "its roll");
                        })
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertTrue(
                                        drive.vehicle.flag(CarModel.SIDE_FALL),
                                        "nobody else sees the fall any more"))
                .thenSucceed();
    }

    private static VehicleStatePayload stateOf(VehicleEntity vehicle, int bits, float roll) {
        return new VehicleStatePayload(vehicle.getId(), bits, roll, VehicleStatePayload.NO_LANDING);
    }

    // ---- After a refusal ----

    public static void aValidMoveAfterARefusedOneIsCommitted(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            // A real client sends its place in each tick; the speed counts from it.
                            drive.sendWay(0.0, 0.0, 0.0);
                            drive.sendWay(20.0, 0.0, 0.0);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.sendWay(0.5, 0.0, 0.0);
                            drive.assertWent(0.5, 0.0, 0.0, EXACT);
                            drive.assertSetBackTimes(1);
                            drive.assertLastSpeed(10.0);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.sendWay(-0.25, 0.0, 0.0);
                            drive.assertWent(0.25, 0.0, 0.0, EXACT);
                            drive.assertLastSpeed(-5.0);
                        })
                .thenSucceed();
    }

    /** The driver gets one answer per tick, however many bad moves he sends. */
    public static void aRefusalSendsTheServersPlaceAndYawToTheDriver(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            drive.sendWay(0.5, 0.0, 0.0);
                            drive.sendWay(20.0, 0.0, 0.0);
                            drive.sendWay(0.0, 3.0, 0.0);
                            drive.assertSetBackTimes(1);
                            VehicleCorrectionPayload answer = corrections(drive.driver).getFirst();
                            Vec3 place = drive.start.add(0.5, 0.0, 0.0);
                            helper.assertValueEqual(
                                    answer,
                                    new VehicleCorrectionPayload(
                                            drive.vehicle.getId(),
                                            place.x,
                                            place.y,
                                            place.z,
                                            EAST,
                                            0.0F),
                                    "the correction");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            drive.sendWay(20.0, 0.0, 0.0);
                            drive.assertSetBackTimes(2);
                        })
                .thenSucceed();
    }

    /** Each is 2.8 blocks long from its place to its nose, and 3.4 blocks are between the two. */
    public static void twoConnectedJeepsThatDriveAtEachOtherInOneTickEndApart(
            GameTestHelper helper) {
        Drive east = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        Drive west = new Drive(helper, VehicleKind.JEEP, new BlockPos(14, 1, 12), WEST);
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(
                        10,
                        () -> {
                            east.sendWay(0.5, 0.0, 0.0);
                            west.sendWay(-0.5, 0.0, 0.0);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            east.way().x >= 1.0 && west.way().x <= -1.0,
                            "they went " + east.way() + " and " + west.way());
                    helper.assertTrue(
                            east.setBacks() + west.setBacks() > 0, "nothing stopped them");
                    double apart = west.vehicle.getX() - east.vehicle.getX();
                    // An outline box may stand 0.031 block in another vehicle.
                    helper.assertTrue(apart > 5.6 - 0.032, "they are " + apart + " apart");
                })
                .thenSucceed();
    }

    // ---- Helpers ----

    /** A vehicle with a connected driver, and where it was built. */
    private static final class Drive {
        private final GameTestHelper helper;
        private final VehicleEntity vehicle;
        private final VehicleTestRig.Connected driver;
        private final Vec3 start;

        private Drive(GameTestHelper helper, VehicleKind kind, BlockPos at, float yaw) {
            this.helper = helper;
            vehicle = VehicleTestRig.built(helper, kind, at, yaw);
            driver = VehicleTestRig.connectedDriver(helper, vehicle);
            start = vehicle.position();
        }

        /** Sends a move by a way from where the server has the vehicle, with the same yaw. */
        private void sendWay(double x, double y, double z) {
            Vec3 to = vehicle.position().add(x, y, z);
            driver.move(to.x, to.y, to.z, vehicle.getYRot(), 0.0F, true);
        }

        /** Sends ten moves of 1.9 blocks to the east at once: most of what is saved up. */
        private void sendTenLateMoves() {
            for (int move = 0; move < 10; move++) {
                sendWay(1.9, 0.0, 0.0);
            }
            assertNeverSetBack();
            assertWent(19.0, 0.0, 0.0, EXACT);
        }

        /** Sends a turn about the rear point, which stays where it is. */
        private void sendTurn(float degrees) {
            double rear = vehicle.spec().rearPoint();
            float yaw = vehicle.getYRot();
            float turned = yaw + degrees;
            driver.move(
                    vehicle.getX()
                            + VehicleSpec.offsetX(rear, 0.0, yaw)
                            - VehicleSpec.offsetX(rear, 0.0, turned),
                    vehicle.getY(),
                    vehicle.getZ()
                            + VehicleSpec.offsetZ(rear, 0.0, yaw)
                            - VehicleSpec.offsetZ(rear, 0.0, turned),
                    turned,
                    0.0F,
                    true);
        }

        /** Sends one long move to the east, and leaves the Jeep to roll on at its top speed. */
        private void sendWayAndLeaveTheWheel(double way) {
            sendWay(way, 0.0, 0.0);
            assertWent(way, 0.0, 0.0, EXACT);
            leaveTheWheel();
        }

        private void leaveTheWheel() {
            vehicle.setRider(1, driver.player());
            helper.assertTrue(vehicle.driver() == null, "nobody is at the wheel");
        }

        private void takeTheWheelAgain() {
            vehicle.setRider(0, driver.player());
            helper.assertTrue(vehicle.driver() == driver.player(), "he is at the wheel again");
        }

        /** Goes up into the air in three moves, by {@link #FLOWN_UP}, as a changed client can. */
        private void flyUp() {
            // The guard learns with the first move that the vehicle stands.
            sendWay(0.0, 0.0, 0.0);
            sendWay(0.0, 1.5, 0.0);
            sendWay(0.0, 0.8, 0.0);
            sendWay(0.0, 0.6, 0.0);
            assertNeverSetBack();
            assertWent(0.0, FLOWN_UP, 0.0, EXACT);
        }

        /** Spins the wheels at rest and lets the brake go: 20 ticks of boost start. */
        private void fireBurnoutBoost() {
            driver.honestTicks(CarInput.GAS | CarInput.BRAKE, 3);
            driver.honestTicks(CarInput.GAS, 1);
        }

        private Vec3 way() {
            return vehicle.position().subtract(start);
        }

        private int setBacks() {
            return corrections(driver).size();
        }

        private void assertNeverSetBack() {
            assertSetBackTimes(0);
        }

        private void assertSetBackTimes(int expected) {
            assertCorrections(helper, driver, expected);
        }

        private void assertWent(double x, double y, double z, double tolerance) {
            Vec3 way = way();
            helper.assertTrue(
                    way.closerThan(new Vec3(x, y, z), tolerance),
                    "it went " + way + ", not " + new Vec3(x, y, z));
        }

        private void assertLastSpeed(double expected) {
            double speed = VehicleMoveCheck.lastSpeed(vehicle);
            helper.assertTrue(
                    Math.abs(speed - expected) < 0.01,
                    "the server measured " + speed + ", not " + expected);
        }
    }

    private static List<VehicleCorrectionPayload> corrections(VehicleTestRig.Connected driver) {
        return driver.sentPayloads(VehicleCorrectionPayload.class);
    }

    private static void assertCorrections(
            GameTestHelper helper, VehicleTestRig.Connected driver, int expected) {
        List<VehicleCorrectionPayload> corrections = corrections(driver);
        helper.assertTrue(
                corrections.size() == expected,
                "set back " + corrections.size() + " times, not " + expected + ": " + corrections);
    }

    /** Lays a stone road over the whole track, so the ground changes neither speed nor grip. */
    private static void pave(GameTestHelper helper) {
        fill(helper, new BlockPos(1, 0, 1), new BlockPos(62, 0, 22), Blocks.STONE);
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }

    /**
     * Does something with other numbers in the config of the Jeep, and puts the old ones back. It
     * is done in one tick, so no other test sees the change.
     *
     * @param values the new number for each key below {@code vehicles.jeep}
     */
    private static void withConfigOfTheJeep(Map<String, Double> values, Runnable action) {
        Map<String, Double> before = new HashMap<>();
        values.keySet().forEach(key -> before.put(key, configOfTheJeep(key).get()));
        try {
            values.forEach((key, value) -> configOfTheJeep(key).set(value));
            VehicleKind.JEEP.dropHandlingCache();
            action.run();
        } finally {
            before.forEach((key, value) -> configOfTheJeep(key).set(value));
            VehicleKind.JEEP.dropHandlingCache();
        }
    }

    /** Every speed is a decimal number, so the cast is safe; a wrong key fails here. */
    @SuppressWarnings("unchecked")
    private static ModConfigSpec.ConfigValue<Double> configOfTheJeep(String key) {
        String path = "vehicles.jeep." + key;
        Object entry = NublarConfig.SERVER_SPEC.getValues().get(path);
        if (!(entry instanceof ModConfigSpec.ConfigValue<?> value)
                || !(value.getDefault() instanceof Double)) {
            throw new IllegalStateException(
                    "The server config has no decimal number " + path + ", found " + entry);
        }
        return (ModConfigSpec.ConfigValue<Double>) value;
    }
}
