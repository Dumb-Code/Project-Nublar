package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMoveCheck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The GameTests of the server's guard over a driven car (F4.3). An honest client drives as the real
 * one does ({@link VehicleTestRig.Connected#honestTicks}); a changed one sends any place that it
 * likes ({@link VehicleTestRig.Connected#move}). The server's guard sees the packets only.
 *
 * <p>With the start values the guard gives a Jeep 1.925 blocks of way and 13.27 degrees of turn per
 * server tick, and saves up 4 ticks of both: 7.7 blocks and 53 degrees.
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
    private static final int QUIET_TICKS = 5;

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
     * On a road that makes a Jeep faster by a fifth its boost gives 42 blocks per second. Four late
     * packets then have more way than the 7.7 blocks that a common road allows. All of it happens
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
                            ModConfigSpec.ConfigValue<Double> road = roadSpeedOfTheJeep();
                            double before = road.get();
                            try {
                                road.set(1.2);
                                VehicleKind.JEEP.dropHandlingCache();
                                drive.fireBurnoutBoost();
                                drive.driver.rollAt(42.0);
                                drive.driver.honestTicks(CarInput.GAS, 4);
                            } finally {
                                road.set(before);
                                VehicleKind.JEEP.dropHandlingCache();
                            }
                            drive.assertNeverSetBack();
                            helper.assertTrue(drive.way().x > 8.0, "it went " + drive.way());
                        })
                .thenSucceed();
    }

    // ---- Too fast ----

    public static void aMoveOfTwelveBlocksAfterStandingStillIsSetBack(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(12.0, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** 2.5 blocks per tick are 50 blocks per second; what was saved up is gone after 9 ticks. */
    public static void drivingAboveTheGuardSpeedIsSetBackWithinTwentyTicks(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        int[] ticks = new int[1];
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenWaitUntil(() -> {
                    ticks[0]++;
                    drive.sendWay(2.5, 0.0, 0.0);
                    helper.assertTrue(drive.setBacks() > 0, "not set back yet");
                })
                .thenExecute(() -> {
                    helper.assertTrue(ticks[0] <= 20, "it took " + ticks[0] + " ticks");
                    drive.assertWent(2.5 * (ticks[0] - 1), 0.0, 0.0, EXACT);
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
                            drive.sendWay(12.0, 0.0, 0.0);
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

    /** The Jeep turns about its rear axle, so the turn is no way. */
    public static void aTurnBeyondTheTurnAllowanceIsSetBack(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendTurn(60.0F);
                            drive.assertSetBackTimes(1);
                            helper.assertValueEqual(
                                    drive.vehicle.getYRot(), SOUTH, "the yaw after the refusal");
                        })
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendTurn(45.0F);
                            drive.assertSetBackTimes(1);
                            helper.assertValueEqual(
                                    drive.vehicle.getYRot(), 45.0F, "the yaw of a turn it takes");
                        })
                .thenSucceed();
    }

    // ---- Into and through things ----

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

    /** The Jeep would stand right behind the wall. Without the wall the same move is taken. */
    public static void aMoveThroughAWallIsSetBackAlthoughBothEndsAreFree(GameTestHelper helper) {
        BlockPos from = new BlockPos(9, 1, 8);
        BlockPos to = new BlockPos(9, 4, 16);
        fill(helper, from, to, Blocks.STONE);
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(7.65, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(0.0, 0.0, 0.0, EXACT);
                            fill(helper, from, to, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            drive.sendWay(7.65, 0.0, 0.0);
                            drive.assertSetBackTimes(1);
                            drive.assertWent(7.65, 0.0, 0.0, EXACT);
                        })
                .thenSucceed();
    }

    /** The other Jeep reaches to x 6.97, and the driven one 1.4 to each side of its place. */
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

    // ---- Up in the air ----

    /** A jump at full launch speed ends 6.48 blocks up, and one block is for a climbed ledge. */
    public static void aClimbInTheAirNeverPassesSevenAndAHalfBlocksAboveTheLastStandingPlace(
            GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, ARENA_PLACE, SOUTH);
        double[] highest = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.sendWay(0.0, 0.0, 0.0))
                .thenExecuteFor(
                        100,
                        () -> {
                            for (double rise = 1.0; rise > 0.01; rise /= 2.0) {
                                drive.sendWay(0.0, rise, 0.0);
                            }
                            highest[0] = Math.max(highest[0], drive.way().y);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            highest[0] > 6.0 && highest[0] < 7.5,
                            "it came " + highest[0] + " blocks up");
                    helper.assertTrue(drive.setBacks() > 0, "it was never set back");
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

    // ---- After a refusal ----

    public static void aValidMoveAfterARefusedOneIsCommitted(GameTestHelper helper) {
        Drive drive = new Drive(helper, VehicleKind.JEEP, TRACK_PLACE, EAST);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> drive.sendWay(12.0, 0.0, 0.0))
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
                            drive.sendWay(12.0, 0.0, 0.0);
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
                            drive.sendWay(12.0, 0.0, 0.0);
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
                    // An outline box may stand 0.05 block in another vehicle.
                    helper.assertTrue(apart > 5.6 - 0.06, "they are " + apart + " apart");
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

    /** Every speed factor is a decimal number, so the cast is safe; a wrong path fails here. */
    @SuppressWarnings("unchecked")
    private static ModConfigSpec.ConfigValue<Double> roadSpeedOfTheJeep() {
        String path = "vehicles.jeep.ground.road.speed";
        Object entry = NublarConfig.SERVER_SPEC.getValues().get(path);
        if (!(entry instanceof ModConfigSpec.ConfigValue<?> value)
                || !(value.getDefault() instanceof Double)) {
            throw new IllegalStateException(
                    "The server config has no decimal number " + path + ", found " + entry);
        }
        return (ModConfigSpec.ConfigValue<Double>) value;
    }
}
