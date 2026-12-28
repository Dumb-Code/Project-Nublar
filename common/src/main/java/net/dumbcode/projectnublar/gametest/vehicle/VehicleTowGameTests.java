package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleExtras;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of a Jeep that drags another vehicle on its winch cable (F1.15 V9). They run on the
 * long track, and those with a drop on the large field. The Jeep drives to the east, and the other
 * vehicle stands west of it.
 */
public final class VehicleTowGameTests {
    private static final float EAST = -90.0F;
    private static final float WEST = 90.0F;

    /** Here the other vehicle starts, so that a truck has its tail inside the track. */
    private static final int BEHIND = 14;

    /** Here the Jeep starts; its cable is 9 blocks long then. */
    private static final int AHEAD = 22;

    /** Here it brakes, some blocks before the east end of the track. */
    private static final double ROAD_END = 55.0;

    private static final int TO_ROLL_OUT = 80;
    private static final double RANGE = 24.0;

    /** 30 % of the top speed of the Jeep, in blocks per second. */
    private static final double TOW_SPEED = 8.4;

    private static final BlockPos BESIDE = new BlockPos(16, 1, 5);
    private static final BlockPos BESIDE_TOO = new BlockPos(20, 1, 5);

    private VehicleTowGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The drag ----

    public static void aJeepDragsAnEmptyTruckTwentyBlocks(GameTestHelper helper) {
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleEntity jeep = hookedTo(helper, truck, truck.spec().nose());
        double start = truck.getX();
        driveOff(helper, jeep);
        helper.startSequence()
                .thenWaitUntil(() -> brakeAtTheEnd(helper, jeep))
                .thenExecuteAfter(TO_ROLL_OUT, () -> assertDragged(helper, jeep, truck, start))
                .thenSucceed();
    }

    /** His client drives the truck, with no key held, and the server takes each move. */
    public static void aJeepDragsATruckWithItsDriverAndHeIsNeverSetBack(GameTestHelper helper) {
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleEntity jeep = hookedTo(helper, truck, truck.spec().nose());
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        double start = truck.getX();
        helper.startSequence()
                .thenExecuteAfter(2, () -> driveOff(helper, jeep))
                .thenWaitUntil(() -> {
                    driver.honestTicks(0, 1);
                    brakeAtTheEnd(helper, jeep);
                })
                .thenExecuteFor(TO_ROLL_OUT, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    assertDragged(helper, jeep, truck, start);
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                })
                .thenSucceed();
    }

    /** The other Jeep looks to the west, away from the one that drags it. */
    public static void aDraggedJeepComesTailFirst(GameTestHelper helper) {
        VehicleEntity other = vehicle(helper, VehicleKind.JEEP, BEHIND, WEST);
        VehicleEntity jeep = hookedTo(helper, other, other.spec().tail());
        double start = other.getX();
        double[] slowest = new double[1];
        driveOff(helper, jeep);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    slowest[0] = Math.min(slowest[0], other.car().speed);
                    brakeAtTheEnd(helper, jeep);
                })
                .thenExecuteAfter(
                        TO_ROLL_OUT,
                        () -> {
                            assertDragged(helper, jeep, other, start);
                            helper.assertTrue(slowest[0] < -6.0, "backward at " + slowest[0]);
                            float turn = Math.abs(other.getYRot() - WEST);
                            helper.assertTrue(turn < 2.0F, "it turned by " + turn + " degrees");
                        })
                .thenSucceed();
    }

    /** The cable goes over the wall. The Jeep stands 4 blocks beyond its range, on full gas. */
    public static void aTruckAgainstAWallHoldsTheJeepAtTheEndOfTheCable(GameTestHelper helper) {
        fill(helper, new BlockPos(18, 1, 8), new BlockPos(18, 5, 16), Blocks.STONE);
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleEntity jeep = hookedTo(helper, truck, truck.spec().nose());
        driveOff(helper, jeep);
        double[] at = new double[1];
        helper.startSequence()
                .thenExecuteAfter(260, () -> at[0] = jeep.getX())
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
                            double length = VehicleWinch.cableLength(jeep);
                            helper.assertTrue(
                                    length > RANGE + 3.5 && length < RANGE + 4.01,
                                    "the cable is " + length + " long");
                            helper.assertTrue(
                                    Math.abs(jeep.getX() - at[0]) < 0.01, "it still drives on");
                            double nose = fromWest(helper, truck) + truck.spec().nose();
                            helper.assertTrue(nose < 18.05, "the truck is in the wall: " + nose);
                        })
                .thenSucceed();
    }

    public static void theJeepIsSlowWhileTheCableIsTight(GameTestHelper helper) {
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleEntity jeep = hookedTo(helper, truck, truck.spec().nose());
        double[] fastest = new double[2];
        driveOff(helper, jeep);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    int phase = VehicleWinch.isDragged(truck) ? 1 : 0;
                    fastest[phase] = Math.max(fastest[phase], jeep.car().speed);
                    brakeAtTheEnd(helper, jeep);
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            fastest[0] > TOW_SPEED * 1.1, "slow with a loose cable: " + fastest[0]);
                    helper.assertTrue(
                            fastest[1] > TOW_SPEED * 0.9 && fastest[1] <= TOW_SPEED * 1.1,
                            "with a tight cable it drives at " + fastest[1]);
                })
                .thenSucceed();
    }

    // ---- Over an edge ----

    /**
     * The Jeep is on the bank. It waits at the end of its cable while the truck rises. The driver's
     * client moves the truck, and only the cable lets the server take a rise of three blocks.
     */
    public static void aDraggedTruckComesOutOfAHoleThreeDeep(GameTestHelper helper) {
        fill(helper, new BlockPos(20, 1, 8), new BlockPos(62, 3, 16), Blocks.STONE);
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(26, 4, 12), EAST);
        VehicleHookGameTests.putOnVehicle(helper, jeep, truck, truck.spec().nose());
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        double floor = truck.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> driveOff(helper, jeep))
                .thenWaitUntil(() -> {
                    driver.honestTicks(0, 1);
                    brakeAtTheEnd(helper, jeep);
                })
                .thenExecuteFor(TO_ROLL_OUT, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    double up = truck.getY() - floor;
                    helper.assertTrue(
                            Math.abs(up - 3.0) < 1.0E-4 && truck.onGround(),
                            "the truck is " + up + " above the floor of the hole");
                    double tail = fromWest(helper, truck) + truck.spec().tail();
                    helper.assertTrue(tail > 18.0, "its tail is still at " + tail);
                    helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
                })
                .thenSucceed();
    }

    /**
     * Two basins side by side, each with a stalled truck: an empty one, and one that its driver's
     * client drives with no key held. Each has a Jeep of its own on the bank. Before the drag the
     * guard has taken no way from the trucks for so long that nothing is saved up.
     */
    public static void aDraggedTruckComesOutOfWaterThreeDeepWithAndWithoutItsDriver(
            GameTestHelper helper) {
        fill(helper, new BlockPos(1, 1, 1), new BlockPos(62, 3, 22), Blocks.STONE);
        int[] middles = {6, 17};
        VehicleEntity[] trucks = new VehicleEntity[middles.length];
        VehicleEntity[] jeeps = new VehicleEntity[middles.length];
        for (int i = 0; i < middles.length; i++) {
            int z = middles[i];
            fill(helper, new BlockPos(2, 1, z - 3), new BlockPos(19, 3, z + 3), Blocks.WATER);
            trucks[i] =
                    VehicleTestRig.built(
                            helper, VehicleKind.TRUCK, new BlockPos(BEHIND, 1, z), EAST);
            jeeps[i] = VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(26, 4, z), EAST);
            VehicleHookGameTests.putOnVehicle(helper, jeeps[i], trucks[i], trucks[i].spec().nose());
        }
        double floor = trucks[0].getY();
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, trucks[1]);
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(50, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    for (int i = 0; i < middles.length; i++) {
                        helper.assertTrue(
                                VehicleTerrain.isStalled(trucks[i]),
                                "truck " + i + " does not stall");
                        driveOff(helper, jeeps[i]);
                    }
                })
                .thenWaitUntil(() -> {
                    driver.honestTicks(0, 1);
                    boolean areThere = true;
                    for (VehicleEntity jeep : jeeps) {
                        if (fromWest(helper, jeep) > ROAD_END) {
                            VehicleTestRig.hold(jeep, CarInput.HANDBRAKE);
                        } else {
                            areThere = false;
                        }
                    }
                    helper.assertTrue(areThere, "a Jeep still drives");
                })
                .thenExecuteFor(TO_ROLL_OUT, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    for (int i = 0; i < middles.length; i++) {
                        assertOutOfTheWater(helper, jeeps[i], trucks[i], floor);
                    }
                    helper.assertTrue(trucks[1].isEngineOn(), "the engine is still off");
                })
                .thenSucceed();
    }

    private static void assertOutOfTheWater(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity truck, double floor) {
        double up = truck.getY() - floor;
        helper.assertTrue(
                Math.abs(up - 3.0) < 1.0E-4 && truck.onGround(),
                "the truck is " + up + " above the bottom");
        double tail = fromWest(helper, truck) + truck.spec().tail();
        helper.assertTrue(tail > 18.0, "its tail is still at " + tail);
        helper.assertFalse(VehicleTerrain.isStalled(truck), "it still stalls");
        helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
    }

    /** From a road 3 blocks high: 100 ticks at the tow speed, over its end and on. */
    public static void aTruckWithItsDriverIsDraggedOverADropOfThreeBlocksAndIsNeverSetBack(
            GameTestHelper helper) {
        VehicleEntity truck = truckOnTheRoad(helper);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        VehicleEntity jeep = belowTheRoad(helper, truck);
        double start = truck.getX();
        double road = truck.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> driveOff(helper, jeep))
                .thenWaitUntil(() -> {
                    driver.honestTicks(0, 1);
                    helper.assertTrue(VehicleWinch.isDragged(truck), "the cable is loose");
                })
                .thenExecuteFor(100, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    double way = truck.getX() - start;
                    helper.assertTrue(way > 35.0, "it was dragged only " + way + " blocks");
                    double down = road - truck.getY();
                    helper.assertTrue(
                            Math.abs(down - 3.0) < 1.0E-4 && truck.onGround(),
                            "it is " + down + " below the road");
                })
                .thenSucceed();
    }

    /**
     * A changed client rises 2.4 blocks and goes on to the end of the road at the tow speed. No
     * jump lasts so long, but the cable could hold the truck there, so the server takes it. Then it
     * goes to and fro at 16.8 blocks per second. That is less than the truck may drive on the
     * ground, but no cable moves it so fast.
     */
    public static void theSameDropAtTwiceTheTowSpeedIsSetBack(GameTestHelper helper) {
        VehicleEntity truck = truckOnTheRoad(helper);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        VehicleEntity jeep = belowTheRoad(helper, truck);
        double road = truck.getY();
        double[] way = {-2.0 * TOW_SPEED};
        helper.startSequence()
                .thenExecuteAfter(2, () -> driveOff(helper, jeep))
                .thenWaitUntil(() -> {
                    driver.honestTicks(0, 1);
                    helper.assertTrue(VehicleWinch.isDragged(truck), "the cable is loose");
                })
                .thenExecuteFor(12, () -> glide(driver, truck, 0.0, 0.2))
                .thenExecuteFor(24, () -> glide(driver, truck, TOW_SPEED, 0.0))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "set back at the tow speed");
                    double up = truck.getY() - road;
                    helper.assertTrue(up > 2.3, "it is only " + up + " above the road");
                })
                .thenExecuteFor(50, () -> glide(driver, truck, way[0] = -way[0], 0.0))
                .thenExecute(() -> helper.assertTrue(setBacks(driver) > 0, "it was never set back"))
                .thenSucceed();
    }

    /** Sends one move of a truck in the air, to the east. It goes up by some blocks. */
    private static void glide(
            VehicleTestRig.Connected driver, VehicleEntity truck, double speed, double up) {
        Vec3 to = truck.position().add(speed / 20.0, up, 0.0);
        driver.move(to.x, to.y, to.z, truck.getYRot(), 0.0F, false);
    }

    /** Returns a truck on a road that is 3 blocks high and ends 25 blocks from the west end. */
    private static VehicleEntity truckOnTheRoad(GameTestHelper helper) {
        fill(helper, new BlockPos(1, 1, 8), new BlockPos(24, 3, 16), Blocks.STONE);
        return VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(BEHIND, 4, 12), EAST);
    }

    /** Returns a Jeep on the ground ahead of that road, with its hook on the nose of the truck. */
    private static VehicleEntity belowTheRoad(GameTestHelper helper, VehicleEntity truck) {
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 34, EAST);
        VehicleHookGameTests.putOnVehicle(helper, jeep, truck, truck.spec().nose());
        return jeep;
    }

    // ---- The link ----

    public static void aSecondJeepCannotHookATowedTruck(GameTestHelper helper) {
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleEntity jeep = hookedTo(helper, truck, truck.spec().nose());
        VehicleEntity second =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(AHEAD, 1, 18), EAST);
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleHookGameTests.take(helper, second, player.player());
        VehicleHookGameTests.click(helper, truck, player.player(), truck.spec().tail(), 0.0);
        assertRefused(helper, player);
        helper.assertValueEqual(
                second.winchHolderId(), player.player().getId(), "who has the second hook");
        helper.assertValueEqual(truck.towedById(), jeep.getId(), "who tows the truck");
        helper.succeed();
    }

    /** Neither gives its hook to a player who could then put it on the first one. */
    public static void twoJeepsCannotTowEachOther(GameTestHelper helper) {
        VehicleEntity other = vehicle(helper, VehicleKind.JEEP, BEHIND, WEST);
        VehicleEntity jeep = hookedTo(helper, other, other.spec().tail());
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        double bumper = other.spec().nose();
        VehicleHookGameTests.click(helper, other, player.player(), bumper, 0.0);
        assertRefused(helper, player);
        helper.assertTrue(VehicleWinch.isOnBumper(other), "the towed Jeep has given its hook");

        // The other order: his hook is out already when the first one wants to hook him.
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleExtras.action(jeep, jeep.driver(), VehicleActionPayload.WINCH);
        helper.assertValueEqual(other.towedById(), 0, "who tows it after the key");
        VehicleHookGameTests.take(helper, other, player.player());
        VehicleTestRig.Connected second = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO);
        VehicleHookGameTests.take(helper, jeep, second.player());
        VehicleHookGameTests.click(helper, other, second.player(), other.spec().tail(), 0.0);
        assertRefused(helper, second);
        helper.assertValueEqual(other.towedById(), 0, "who tows it");
        helper.succeed();
    }

    public static void takingTheHookOffClearsBothEnds(GameTestHelper helper) {
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        double nose = truck.spec().nose();
        VehicleEntity jeep = hookedTo(helper, truck, nose);
        helper.assertValueEqual(truck.towedById(), jeep.getId(), "who tows the truck");
        helper.assertTrue(VehicleWinch.puller(truck) == jeep, "the truck does not know its Jeep");
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleHookGameTests.click(helper, truck, player.player(), nose, 0.0);
        helper.assertTrue(VehicleWinch.isOnBumper(jeep), "the hook is still out");
        helper.assertValueEqual(truck.towedById(), 0, "who tows the truck after that");
        helper.succeed();
    }

    /** And a Jeep that goes away leaves no truck that waits for it. */
    public static void removingTheTruckBringsTheHookBack(GameTestHelper helper) {
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleEntity jeep = hookedTo(helper, truck, truck.spec().nose());
        truck.discard();
        helper.assertTrue(VehicleWinch.isOnBumper(jeep), "the hook is still out");

        VehicleEntity next = vehicle(helper, VehicleKind.TRUCK, BEHIND, EAST);
        VehicleHookGameTests.putOnVehicle(helper, jeep, next, next.spec().nose());
        jeep.discard();
        helper.assertValueEqual(next.towedById(), 0, "who tows the next truck");
        helper.succeed();
    }

    // ---- The guard ----

    /**
     * 20 blocks per second, away from the Jeep, on the bottom of water 2 deep. In deeper water the
     * engine stalls, and the guard would stop the truck before the end of the cable.
     */
    public static void aChangedClientInADraggedTruckThatDrivesAwayIsSetBack(GameTestHelper helper) {
        fill(helper, new BlockPos(1, 1, 8), new BlockPos(38, 2, 16), Blocks.STONE);
        fill(helper, new BlockPos(2, 1, 9), new BlockPos(37, 2, 15), Blocks.WATER);
        VehicleEntity truck = vehicle(helper, VehicleKind.TRUCK, 34, EAST);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 50, EAST);
        VehicleHookGameTests.putOnVehicle(helper, jeep, truck, truck.spec().nose());
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(
                        20,
                        () -> {
                            Vec3 to = truck.position().add(-1.0, 0.0, 0.0);
                            driver.move(to.x, to.y, to.z, truck.getYRot(), 0.0F, true);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(setBacks(driver) > 0, "it was never set back");
                    helper.assertTrue(VehicleWinch.isHooked(jeep), "the cable is torn");
                    double length = VehicleWinch.cableLength(jeep);
                    double most = WinchRule.heldAt(RANGE, false) + 4.0;
                    helper.assertTrue(length <= most, "the cable is " + length + " long");
                })
                .thenSucceed();
    }

    // ---- Helpers ----

    private static VehicleEntity vehicle(
            GameTestHelper helper, VehicleKind kind, int fromWest, float yaw) {
        return VehicleTestRig.built(helper, kind, new BlockPos(fromWest, 1, 12), yaw);
    }

    /** Returns a Jeep that looks to the east, with its hook on one end of another vehicle. */
    private static VehicleEntity hookedTo(GameTestHelper helper, VehicleEntity other, double end) {
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, AHEAD, EAST);
        VehicleHookGameTests.putOnVehicle(helper, jeep, other, end);
        return jeep;
    }

    private static void driveOff(GameTestHelper helper, VehicleEntity jeep) {
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
    }

    /** Fails until the Jeep is at the end of its road; there it brakes. */
    private static void brakeAtTheEnd(GameTestHelper helper, VehicleEntity jeep) {
        double at = fromWest(helper, jeep);
        helper.assertTrue(at > ROAD_END, "the Jeep is only at " + at);
        VehicleTestRig.hold(jeep, CarInput.HANDBRAKE);
    }

    /** Returns how far a vehicle is from the west end of the track. */
    private static double fromWest(GameTestHelper helper, VehicleEntity vehicle) {
        return vehicle.getX() - helper.absoluteVec(Vec3.ZERO).x;
    }

    private static void assertDragged(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity other, double start) {
        helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
        double length = VehicleWinch.cableLength(jeep);
        helper.assertTrue(length <= RANGE + 0.5, "the cable is " + length + " long");
        double way = other.getX() - start;
        helper.assertTrue(way >= 15.0, "it was dragged only " + way + " blocks");
    }

    private static void assertRefused(GameTestHelper helper, VehicleTestRig.Connected player) {
        Component text =
                Component.translatable("message.projectnublar.vehicle.winch.on_another_cable");
        helper.assertValueEqual(VehicleHookGameTests.texts(player, text), 1, "texts");
    }

    private static int setBacks(VehicleTestRig.Connected driver) {
        return driver.sentPayloads(VehicleCorrectionPayload.class).size();
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }
}
