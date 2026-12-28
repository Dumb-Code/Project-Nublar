package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleExtras;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of the winch (F4.3): how long the hook holds, the pull, the lift and the server's
 * guard. A player on foot puts each hook on ({@link VehicleHookGameTests}).
 *
 * <p>A Jeep at yaw 0 looks to the south (+z). Its winch is 2.8 blocks ahead of its place and 0.8
 * above the ground. A hole has its bank at z 12, so row 1 behind the edge is z 12.
 */
public final class VehicleWinchGameTests {
    static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    static final BlockPos NORTH_SIDE = new BlockPos(12, 1, 5);

    static final BlockPos LOG = new BlockPos(12, 1, 17);

    /** In a post or a trunk on a bank of 2 blocks, 5 blocks behind its edge. */
    private static final BlockPos ON_THE_BANK = new BlockPos(12, 4, 17);

    static final float SOUTH = 0.0F;

    /** The depth of a hole that is deeper than the 3 blocks of a low hook. */
    private static final int DEEP = 5;

    /** The cable lifts a Jeep by 1 block per second. */
    private static final int TICKS_PER_BLOCK = 20;

    static final int SOFT_TOP = 2;

    /** Two keys in one tick are one: the server listens again after two ticks. */
    static final int BETWEEN_KEYS = 3;

    private VehicleWinchGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The hook ----

    /** An empty hand on the front of a truck gets in, as anywhere on it. */
    public static void theTruckHasNoWinch(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, MIDDLE, SOUTH);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, NORTH_SIDE).player();
        VehicleHookGameTests.click(helper, truck, player, truck.spec().nose(), 0.0);
        helper.assertTrue(VehicleWinch.isOnBumper(truck), "a truck has a winch");
        helper.assertValueEqual(truck.seatOf(player), 0, "his seat");
        helper.succeed();
    }

    /** The key of the driver and a broken log: each takes the hook off. */
    public static void theCableLetsGoWhenTheLogIsBroken(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        helper.startSequence()
                .thenExecute(() -> putOn(helper, jeep, LOG))
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            assertHookedOn(helper, jeep, LOG);
                            press(jeep, VehicleActionPayload.WINCH);
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "after the key");
                            putOn(helper, jeep, LOG);
                        })
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            assertHookedOn(helper, jeep, LOG);
                            helper.setBlock(LOG, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        2,
                        () -> helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on to air"))
                .thenSucceed();
    }

    /** The range is 24 blocks, and a cable that is 4 blocks longer lets go. The Jeep looks east. */
    public static void aCableThatIsTooLongLetsGo(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(30, 1, 12), -90.0F);
        VehicleTestRig.mockDriver(helper, jeep);
        BlockPos log = new BlockPos(42, 1, 12);
        helper.setBlock(log, Blocks.OAK_LOG);
        helper.startSequence()
                .thenExecute(() -> {
                    putOn(helper, jeep, log);
                    moveBack(jeep, 18.0);
                })
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertTrue(VehicleWinch.isHooked(jeep), "27 blocks are enough");
                            moveBack(jeep, 2.0);
                        })
                .thenExecuteAfter(
                        3,
                        () -> helper.assertFalse(VehicleWinch.isHooked(jeep), "29 blocks of cable"))
                .thenSucceed();
    }

    private static void moveBack(VehicleEntity jeep, double blocks) {
        jeep.snapTo(jeep.getX() - blocks, jeep.getY(), jeep.getZ(), jeep.getYRot(), 0.0F);
    }

    /** Both keys come in one tick, and the passenger's comes first. */
    public static void aPassengerWithTheRoofKeyDoesNotKeepTheWinchFromTheDriver(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, NORTH_SIDE, SOUTH);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected passenger = VehicleTestRig.connectedPlayer(helper, MIDDLE);
        jeep.setRider(1, passenger.player());
        putOn(helper, jeep, LOG);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            VehicleExtras.action(
                                    jeep, passenger.player(), VehicleActionPayload.ROOF);
                            helper.assertValueEqual(jeep.variation(), SOFT_TOP, "the roof");
                            assertHookedOn(helper, jeep, LOG);
                            VehicleExtras.action(jeep, driver.player(), VehicleActionPayload.WINCH);
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "after his key");
                        })
                .thenSucceed();
    }

    /** The other Jeep is moved to the side by hand and then taken away. */
    public static void aCableOnAMovingVehicleFollowsItAndLetsGoWhenItIsRemoved(
            GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        VehicleEntity ahead =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 17), SOUTH);
        Vec3 tail = helper.absoluteVec(new Vec3(12.5, 1.8, 14.41));
        helper.startSequence()
                .thenExecute(() -> {
                    putOnTheTail(helper, jeep, ahead);
                    assertHookAt(helper, jeep, tail);
                    Vec3 place = ahead.position();
                    ahead.snapTo(place.x + 1.5, place.y, place.z + 0.5, SOUTH, 0.0F);
                    assertHookAt(helper, jeep, tail.add(1.5, 0.0, 0.5));
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(VehicleWinch.isHooked(jeep), "it let go");
                            ahead.discard();
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on to air");
                            helper.assertValueEqual(jeep.winchEntityId(), 0, "the anchor");
                        })
                .thenSucceed();
    }

    // ---- The pull ----

    /** With a cable on a block: the gas, the motor, and neither of them. */
    public static void theWinchPullBitIsOnOnlyWhileTheCarReels(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        helper.startSequence()
                .thenExecute(() -> VehicleTestRig.hold(jeep, CarInput.GAS))
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertPulls(helper, jeep, false, "with no cable");
                            VehicleTestRig.hold(jeep, CarInput.HANDBRAKE);
                        })
                // A Jeep that rolls gives no hook.
                .thenWaitUntil(() -> helper.assertValueEqual(jeep.car().speed, 0.0, "the speed"))
                .thenExecuteAfter(2, () -> putOn(helper, jeep, LOG))
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertPulls(helper, jeep, false, "with no gas");
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertPulls(helper, jeep, true, "with gas");
                            VehicleTestRig.hold(jeep, 0);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertPulls(helper, jeep, false, "after the gas");
                            VehicleReelGameTests.clickBumper(helper, jeep);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertPulls(helper, jeep, true, "with the motor");
                            VehicleReelGameTests.clickBumper(helper, jeep);
                        })
                .thenExecuteAfter(3, () -> assertPulls(helper, jeep, false, "after the motor"))
                .thenSucceed();
    }

    /** On flat ground: 3 blocks per second, and it stands before the log with the gas held. */
    public static void theWinchPullsAJeepToALogAndStopsBeforeIt(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        double[] at = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            putOn(helper, jeep, LOG);
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(20, () -> at[0] = jeep.getZ())
                .thenExecuteAfter(
                        20,
                        () -> {
                            double way = jeep.getZ() - at[0];
                            helper.assertTrue(
                                    Math.abs(way - 3.0) < 0.05, "it went " + way + " in a second");
                        })
                .thenExecuteAfter(
                        140,
                        () -> {
                            helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
                            helper.assertValueEqual(jeep.car().speed, 0.0, "the speed");
                            double left = helper.absoluteVec(Vec3.ZERO).z + 17.0 - nose(jeep);
                            helper.assertTrue(
                                    left > 0.3 && left < 1.6, "the log is " + left + " ahead");
                        })
                .thenSucceed();
    }

    /** The post is 4 fences high and 4 blocks behind the edge of the hole. */
    public static void theWinchPullsAJeepOutOfATwoBlockHoleToAPost(GameTestHelper helper) {
        pullsOut(helper, 4, Blocks.OAK_FENCE);
    }

    /** The trunk is 2 logs high, and the hook is on its upper one. */
    public static void theWinchPullsAJeepOutOfATwoBlockHoleToALowTreeTrunk(GameTestHelper helper) {
        pullsOut(helper, 2, Blocks.OAK_LOG);
    }

    private static void pullsOut(GameTestHelper helper, int height, Block anchor) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 2 + height, 17), anchor);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        double floor = jeep.getY();
        double[] rise = new double[] {floor, 0.0};
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            putOn(helper, jeep, ON_THE_BANK);
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteFor(
                        240,
                        () -> {
                            double step = jeep.getY() - rise[0];
                            helper.assertTrue(
                                    step <= 0.05 + 1.0E-6 && step >= -0.0501,
                                    "it jumped by " + step + " at " + jeep.position());
                            rise[0] = jeep.getY();
                            rise[1] = Math.max(rise[1], step);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(rise[1] > 0.049, "it never rose: " + rise[1]);
                    helper.assertTrue(jeep.onGround(), "it hangs in the air");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor - 2.0) < 1.0E-4,
                            "it is " + (jeep.getY() - floor) + " above the floor of the hole");
                    double out = nose(jeep) - helper.absoluteVec(Vec3.ZERO).z - 12.0;
                    helper.assertTrue(out > 3.0, "its nose is " + out + " blocks out of the hole");
                })
                .thenSucceed();
    }

    /** The Jeep comes up to the trunk before its rear wheels are on the bank. */
    public static void aTrunkInTheThirdRowBehindTheEdgeBringsTheJeepOut(GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 14), new BlockPos(12, 7, 14), Blocks.OAK_LOG);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        comesOut(helper, jeep, 2, () -> putOn(helper, jeep, new BlockPos(12, 4, 14)));
    }

    /** The trunk stands in the third row behind the edge, and the hook is on its second log. */
    public static void theWinchPullsAJeepOutOfAHoleFiveDeepToAHookAtTheEdge(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        comesOut(helper, jeep, DEEP, () -> putOn(helper, jeep, trunkAtTheDeepHole(helper)));
    }

    /** The usual case of a deep hole: the hook lies on the ground of the bank. */
    public static void aHookOnTheGroundBringsAJeepOutOfAHoleFourDeep(GameTestHelper helper) {
        bank(helper, 4);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        BlockPos top = new BlockPos(12, 4, 15);
        Vec3 point = Vec3.atBottomCenterOf(helper.absolutePos(top)).add(0.0, 1.0, 0.5);
        comesOut(helper, jeep, 4, () -> VehicleHookGameTests.putOn(helper, jeep, top, point));
    }

    /** The hook is less than 2 blocks behind the edge: near enough for the end of the pull. */
    public static void aHookOnTheTopFaceOfTheBankBringsTheJeepOnToIt(GameTestHelper helper) {
        bank(helper, 2);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        BlockPos top = new BlockPos(12, 2, 13);
        Vec3 point = Vec3.atBottomCenterOf(helper.absolutePos(top)).add(0.0, 1.0, 0.4);
        comesOut(helper, jeep, 2, () -> VehicleHookGameTests.putOn(helper, jeep, top, point));
    }

    /** The hook is more than 3 blocks above the bank. The Jeep must not climb to it. */
    public static void aJeepThatIsOutDoesNotClimbTheTreeToItsHook(GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 8, 17), Blocks.OAK_LOG);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 6));
        double edge = helper.absoluteVec(Vec3.ZERO).z + 12.0;
        moveSouth(jeep, edge - 2.5 - nose(jeep));
        comesOut(
                helper,
                jeep,
                2,
                () -> {
                    putOn(helper, jeep, new BlockPos(12, 7, 17));
                    double up = VehicleWinch.hook(jeep).y - jeep.getY() - 2.0;
                    helper.assertTrue(up > 3.0, "the hook is only " + up + " above the bank");
                });
    }

    /** The Jeep cannot stand on the pillar, so it stops before it as before a log on the ground. */
    public static void aLogOnAPillarIsNoBankToClimb(GameTestHelper helper) {
        fill(helper, new BlockPos(12, 1, 14), new BlockPos(12, 2, 14), Blocks.STONE);
        helper.setBlock(new BlockPos(12, 3, 14), Blocks.OAK_LOG);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            putOn(helper, jeep, new BlockPos(12, 3, 14));
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteFor(
                        240,
                        () ->
                                helper.assertTrue(
                                        Math.abs(jeep.getY() - floor) < 1.0E-4,
                                        "it is " + (jeep.getY() - floor) + " above the floor"))
                .thenExecute(() -> {
                    helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
                    double left = helper.absoluteVec(Vec3.ZERO).z + 14.0 - nose(jeep);
                    helper.assertTrue(left > -0.01 && left < 1.6, "it is " + left + " before it");
                })
                .thenSucceed();
    }

    /** Puts the hook on and holds the gas for 12 seconds, and longer at a bank above 2 blocks. */
    private static void comesOut(
            GameTestHelper helper, VehicleEntity jeep, int height, Runnable putOn) {
        double floor = jeep.getY();
        double[] hookAt = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            putOn.run();
                            hookAt[0] = VehicleWinch.hook(jeep).z;
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenIdle(240 + TICKS_PER_BLOCK * (height - 2))
                .thenExecute(() -> {
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor - height) < 1.0E-4,
                            "it is " + (jeep.getY() - floor) + " above the floor");
                    helper.assertTrue(jeep.onGround(), "it hangs in the air");
                    helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
                    double left = hookAt[0] - nose(jeep);
                    helper.assertTrue(left <= WinchRule.SHORTEST, "it is " + left + " before it");
                    helper.assertTrue(left > 0.0, "it is " + -left + " past its hook");
                })
                .thenSucceed();
    }

    /**
     * It cannot get past the fence, so it hangs there. It must not drop back again and again. The
     * driver's client says that the Jeep is in the air; else the server takes a Jeep near the
     * height of the bank for one that stands on it, and the hook lets go.
     */
    public static void aFenceAtTheEdgeAloneHoldsTheJeepUntilTheGasGoes(GameTestHelper helper) {
        bank(helper, 2);
        helper.setBlock(new BlockPos(12, 3, 12), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> putOn(helper, jeep, new BlockPos(12, 3, 12)))
                .thenExecuteFor(140, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecuteFor(
                        100,
                        () -> {
                            driver.honestTicks(CarInput.GAS, 1);
                            helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook let go");
                            double up = jeep.getY() - floor;
                            helper.assertTrue(up > 2.0 && up < 3.1, "it hangs " + up + " up");
                        })
                .thenExecuteFor(40, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor) < 1.0E-4 && jeep.onGround(),
                            "it is " + (jeep.getY() - floor) + " above the floor");
                })
                .thenSucceed();
    }

    /** Another Jeep stands with its tail at the edge, and the hook is on a post behind it. */
    public static void aJeepOnItsCableDoesNotRiseOverAVehicleAtTheEdge(GameTestHelper helper) {
        bank(helper, 2);
        BlockPos post = new BlockPos(12, 4, 20);
        fill(helper, new BlockPos(12, 3, 20), post, Blocks.OAK_FENCE);
        VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 3, 15), SOUTH);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        double floor = jeep.getY();
        double[] highest = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            putOn(helper, jeep, post);
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteFor(200, () -> highest[0] = Math.max(highest[0], jeep.getY() - floor))
                .thenExecute(() ->
                        helper.assertTrue(
                                highest[0] > 1.9 && highest[0] < 2.1, "it rose by " + highest[0]))
                .thenSucceed();
    }

    /** The same cable for a player's own client: the server takes each of its moves. */
    public static void aConnectedHonestWinchLiftIsNeverSetBackAndARiseWithNoWinchIs(
            GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> putOn(helper, jeep, ON_THE_BANK))
                .thenExecuteFor(240, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor - 2.0) < 1.0E-4,
                            "it is " + (jeep.getY() - floor) + " above the floor of the hole");
                    double left = VehicleWinch.hook(jeep).z - nose(jeep);
                    helper.assertTrue(left <= WinchRule.SHORTEST, "its post is " + left + " away");
                    press(jeep, VehicleActionPayload.WINCH);
                    tellGas(driver, jeep, false);
                })
                .thenIdle(60)
                // The same rise with no cable: 0.05 block per tick, up to 3 blocks.
                .thenExecuteFor(60, () -> rise(driver, jeep))
                .thenExecute(() -> {
                    helper.assertTrue(setBacks(driver) > 0, "it rises with no winch");
                    helper.assertTrue(
                            jeep.getY() - floor < 4.5, "it got " + (jeep.getY() - floor) + " up");
                })
                .thenSucceed();
    }

    public static void anHonestDriverInALiftOfFiveBlocksIsNeverSetBack(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> putOn(helper, jeep, trunkAtTheDeepHole(helper)))
                .thenExecuteFor(300, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor - DEEP) < 1.0E-4 && jeep.onGround(),
                            "it is " + (jeep.getY() - floor) + " above the floor of the hole");
                })
                .thenSucceed();
    }

    /**
     * His hook is 4.5 blocks above the floor. He rises on the spot, so his tail must be clear of
     * the barriers around the arena.
     */
    public static void aChangedClientThatRisesAboveItsHookIsSetBack(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, NORTH_SIDE, SOUTH);
        BlockPos high = new BlockPos(12, 5, 17);
        fill(helper, new BlockPos(12, 1, 17), high, Blocks.OAK_LOG);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        int[] backs = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            driver.honestTicks(0, 1);
                            putOn(helper, jeep, high);
                            tellGas(driver, jeep, true);
                        })
                .thenIdle(3)
                .thenExecuteFor(88, () -> rise(driver, jeep))
                .thenExecute(() -> {
                    double up = jeep.getY() - floor;
                    helper.assertTrue(up > 4.3, "the server holds it at " + up);
                    backs[0] = setBacks(driver);
                    helper.assertValueEqual(backs[0], 0, "set back below its hook");
                })
                .thenExecuteFor(40, () -> rise(driver, jeep))
                .thenExecute(() -> {
                    double up = jeep.getY() - floor;
                    helper.assertTrue(up < 4.85, "it got " + up + " up");
                    helper.assertTrue(setBacks(driver) > backs[0], "it was never set back");
                })
                .thenSucceed();
    }

    /** The log goes while the Jeep hangs at the bank. Its client knows it 10 ticks later. */
    public static void anHonestDriverWhoseAnchorBreaksInTheLiftIsNotSetBack(GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> putOn(helper, jeep, ON_THE_BANK))
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    helper.assertTrue(jeep.getY() - floor > 1.0, "it does not hang yet");
                })
                .thenExecute(() ->
                        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.AIR))
                // What his client still sends: it rises on, until the news is there.
                .thenExecuteFor(10, () -> rise(driver, jeep))
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor) < 1.0E-4 && jeep.onGround(),
                            "it is " + (jeep.getY() - floor) + " above the floor");
                })
                .thenSucceed();
    }

    /**
     * The log goes while the Jeep hangs. The news is 5 ticks on its way, then the game of its
     * driver stands still for a second and makes up for ten ticks at once.
     */
    public static void anHonestDriverWhoseGameStandsStillThenIsNotSetBack(GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> putOn(helper, jeep, ON_THE_BANK))
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    helper.assertTrue(jeep.getY() - floor > 1.2, "it does not hang yet");
                })
                .thenExecute(() ->
                        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.AIR))
                .thenExecuteFor(5, () -> rise(driver, jeep))
                .thenIdle(25)
                .thenExecute(() -> {
                    helper.assertTrue(jeep.getY() - floor > 1.4, "the server let it fall");
                    driver.honestTicks(CarInput.GAS, 10);
                })
                .thenExecuteFor(30, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor) < 1.0E-4 && jeep.onGround(),
                            "it is " + (jeep.getY() - floor) + " above the floor");
                })
                .thenSucceed();
    }

    /** A jump from a ramp has the same two bits as a Jeep that hangs at a bank. */
    public static void aFastJeepWithALooseCableDoesNotCountAsHanging(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, NORTH_SIDE, SOUTH);
        helper.setBlock(new BlockPos(12, 1, 20), Blocks.OAK_LOG);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleStatePayload inTheAir =
                new VehicleStatePayload(
                        jeep.getId(),
                        CarModel.GAS | CarModel.AIR,
                        0.0F,
                        VehicleStatePayload.NO_LANDING);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            driver.honestTicks(0, 1);
                            putOn(helper, jeep, new BlockPos(12, 1, 20));
                            inTheAir.handle(driver.player());
                        })
                .thenExecuteFor(4, () -> send(driver, jeep, 0.0, 0.0, 0.5))
                .thenExecute(() -> {
                    assertPulls(helper, jeep, true, "with gas");
                    helper.assertFalse(VehicleDrive.isOnItsCable(jeep), "it hangs at 10 blocks/s");
                })
                .thenExecuteFor(3, () -> send(driver, jeep, 0.0, 0.0, 0.05))
                .thenExecute(() ->
                        helper.assertTrue(
                                VehicleDrive.isOnItsCable(jeep), "it is as slow as a cable"))
                .thenSucceed();
    }

    /** He lets the gas go at four heights, and each time the Jeep comes down into the hole. */
    public static void anHonestDriverWhoLetsTheGasGoInTheLiftIsNotSetBack(GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        double[] highest = new double[1];
        // The Jeep first comes to the bank.
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(2, () -> putOn(helper, jeep, ON_THE_BANK))
                        .thenExecuteFor(60, () -> driver.honestTicks(CarInput.GAS, 1))
                        .thenExecuteFor(30, () -> driver.honestTicks(0, 1));
        for (int ticks = 34; ticks <= 40; ticks += 2) {
            sequence.thenExecuteFor(ticks, () -> driver.honestTicks(CarInput.GAS, 1))
                    .thenExecute(() -> highest[0] = Math.max(highest[0], jeep.getY() - floor))
                    .thenExecuteFor(30, () -> driver.honestTicks(0, 1));
        }
        sequence.thenExecute(
                        () -> {
                            helper.assertTrue(highest[0] > 1.0, "it never hung: " + highest[0]);
                            helper.assertValueEqual(
                                    setBacks(driver), 0, "the times it was set back");
                            helper.assertTrue(
                                    Math.abs(jeep.getY() - floor) < 1.0E-4 && jeep.onGround(),
                                    "it is " + (jeep.getY() - floor) + " above the floor");
                        })
                .thenSucceed();
    }

    /** His hook is low: he hangs 3 blocks up at most, and goes no faster than the cable. */
    public static void aChangedClientOnACableNeitherFliesNorHoversAway(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, NORTH_SIDE, SOUTH);
        helper.setBlock(new BlockPos(12, 1, 20), Blocks.OAK_LOG);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        double[] at = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            driver.honestTicks(0, 1);
                            putOn(helper, jeep, new BlockPos(12, 1, 20));
                            tellGas(driver, jeep, true);
                        })
                .thenIdle(3)
                .thenExecuteFor(100, () -> rise(driver, jeep))
                .thenExecute(() -> {
                    double up = jeep.getY() - start.y;
                    helper.assertTrue(up > 2.9 && up < 3.4, "it hangs " + up + " blocks up");
                    at[0] = jeep.getZ();
                })
                .thenExecuteFor(20, () -> send(driver, jeep, 0.0, 0.0, 0.5))
                .thenExecute(() -> {
                    double way = jeep.getZ() - at[0];
                    helper.assertTrue(way < 5.5, "it flew " + way + " blocks in a second");
                })
                .thenSucceed();
    }

    // ---- Helpers ----

    static VehicleEntity jeepWithDriver(GameTestHelper helper, BlockPos at) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, at, SOUTH);
        VehicleTestRig.mockDriver(helper, jeep);
        return jeep;
    }

    /** Puts the hook of a Jeep on a block by the hand of a player on foot. */
    private static void putOn(GameTestHelper helper, VehicleEntity jeep, BlockPos block) {
        VehicleHookGameTests.putOn(helper, jeep, block);
    }

    private static void putOnTheTail(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity ahead) {
        VehicleHookGameTests.putOnVehicle(helper, jeep, ahead, ahead.spec().tail());
    }

    /** Presses a key of the driver, as the server hears it. */
    static void press(VehicleEntity vehicle, byte action) {
        VehicleExtras.action(vehicle, vehicle.driver(), action);
    }

    /** Fills the south half of the arena, so that its north half is a hole. */
    private static void bank(GameTestHelper helper, int height) {
        fill(helper, new BlockPos(8, 1, 12), new BlockPos(16, height, 22), Blocks.STONE);
    }

    /**
     * Makes a hole {@link #DEEP} blocks deep, and returns the second log of a trunk at its edge.
     */
    private static BlockPos trunkAtTheDeepHole(GameTestHelper helper) {
        bank(helper, DEEP);
        BlockPos second = new BlockPos(12, DEEP + 2, 14);
        fill(helper, second.below(), second, Blocks.OAK_LOG);
        return second;
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }

    private static void moveSouth(VehicleEntity jeep, double blocks) {
        jeep.snapTo(jeep.getX(), jeep.getY(), jeep.getZ() + blocks, jeep.getYRot(), 0.0F);
    }

    private static double nose(VehicleEntity jeep) {
        return jeep.getZ() + 2.8;
    }

    /** Tells the server the gas for a client that then sends its own moves. */
    private static void tellGas(
            VehicleTestRig.Connected driver, VehicleEntity vehicle, boolean gas) {
        int bits = gas ? CarModel.GAS : 0;
        new VehicleStatePayload(vehicle.getId(), bits, 0.0F, VehicleStatePayload.NO_LANDING)
                .handle(driver.player());
    }

    /** Sends a move that rises as a car on its cable does. */
    private static void rise(VehicleTestRig.Connected driver, VehicleEntity vehicle) {
        send(driver, vehicle, 0.0, 0.05, 0.0);
    }

    private static void send(
            VehicleTestRig.Connected driver, VehicleEntity vehicle, double x, double y, double z) {
        Vec3 to = vehicle.position().add(x, y, z);
        driver.move(to.x, to.y, to.z, vehicle.getYRot(), 0.0F, false);
    }

    private static int setBacks(VehicleTestRig.Connected driver) {
        return driver.sentPayloads(VehicleCorrectionPayload.class).size();
    }

    static void assertHookedOn(GameTestHelper helper, VehicleEntity jeep, BlockPos block) {
        helper.assertValueEqual(
                jeep.winchBlock(), helper.absolutePos(block), "the block that holds the hook");
    }

    private static void assertHookAt(GameTestHelper helper, VehicleEntity jeep, Vec3 place) {
        Vec3 hook = VehicleWinch.hook(jeep);
        helper.assertTrue(
                hook != null && hook.closerThan(place, 0.02),
                "the hook is at " + hook + ", not at " + place);
    }

    private static void assertPulls(
            GameTestHelper helper, VehicleEntity jeep, boolean expected, String when) {
        helper.assertTrue(
                jeep.flag(VehicleEntity.WINCH_PULL) == expected,
                "the winch " + (expected ? "does not pull " : "pulls ") + when);
    }
}
