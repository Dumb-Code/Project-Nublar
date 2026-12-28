package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of a winch that reels its Jeep in (F1.15 V7): with the gas in the seat, and with
 * its motor, which a player on foot starts and stops with a click on the bumper.
 *
 * <p>The Jeeps look to the south (+z) and start with the winch at z 8.3; on the long track they
 * look to the east.
 */
public final class VehicleReelGameTests {
    private static final BlockPos PLACE = new BlockPos(12, 1, 5);
    private static final BlockPos AHEAD = new BlockPos(12, 1, 17);
    private static final BlockPos BESIDE = new BlockPos(16, 1, 9);
    private static final double NOSE = 2.8;

    /** The winch pulls with 3 blocks per second, so a Jeep needs about 4 seconds to its hook. */
    private static final int TO_THE_HOOK = 160;

    private static final float EAST = -90.0F;

    private VehicleReelGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The gas and the motor ----

    /** Three Jeeps side by side. None of these blocks held a hook before F1.15. */
    public static void gasInTheSeatPullsTheJeepToAHookOnAnyBlock(GameTestHelper helper) {
        Block[] blocks = {Blocks.STONE, Blocks.GLASS, Blocks.DIRT};
        VehicleEntity[] jeeps = new VehicleEntity[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            int x = 4 + 7 * i;
            jeeps[i] = VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(x, 1, 5), 0.0F);
            BlockPos block = new BlockPos(x, 1, 17);
            helper.setBlock(block, blocks[i]);
            VehicleHookGameTests.putOn(helper, jeeps[i], block);
            VehicleTestRig.mockDriver(helper, jeeps[i]);
            VehicleTestRig.hold(jeeps[i], CarInput.GAS);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        TO_THE_HOOK,
                        () -> {
                            for (VehicleEntity jeep : jeeps) {
                                assertStandsAtItsHook(helper, jeep);
                            }
                        })
                .thenSucceed();
    }

    public static void aClickOnTheBumperPullsTheEmptyJeepAndASecondClickStopsIt(
            GameTestHelper helper) {
        VehicleEntity jeep = hooked(helper);
        double start = jeep.getZ();
        double[] stoodAt = new double[1];
        clickBumper(helper, jeep);
        helper.assertTrue(jeep.flag(VehicleEntity.WINCH_MOTOR), "the motor is off");
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            double way = jeep.getZ() - start;
                            helper.assertTrue(way > 4.0, "it came only " + way);
                            helper.assertTrue(jeep.driver() == null, "somebody drives it");
                            clickBumper(helper, jeep);
                            helper.assertFalse(
                                    jeep.flag(VehicleEntity.WINCH_MOTOR), "the motor is on");
                        })
                .thenExecuteAfter(30, () -> stoodAt[0] = jeep.getZ())
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertValueEqual(jeep.getZ(), stoodAt[0], "its place");
                            helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
                            double left = VehicleWinch.hook(jeep).z - jeep.getZ() - NOSE;
                            helper.assertTrue(
                                    left > WinchRule.SHORTEST, "it came to its hook: " + left);
                        })
                .thenSucceed();
    }

    public static void theMotorStopsTwoBlocksFromTheHook(GameTestHelper helper) {
        VehicleEntity jeep = hooked(helper);
        clickBumper(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        TO_THE_HOOK,
                        () -> {
                            assertStandsAtItsHook(helper, jeep);
                            helper.assertFalse(
                                    jeep.flag(VehicleEntity.WINCH_MOTOR), "the motor runs on");
                            helper.assertFalse(
                                    jeep.flag(VehicleEntity.WINCH_PULL), "the cable pulls on");
                        })
                .thenSucceed();
    }

    /** The click only gives a text. The gas is that of the engine, with no pull of the cable. */
    public static void theMotorDoesNotReelAVehicleIn(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, PLACE, 0.0F);
        VehicleEntity other =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 18), 0.0F);
        VehicleHookGameTests.putOnVehicle(helper, jeep, other, other.spec().tail());
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleHookGameTests.click(helper, jeep, player.player(), NOSE, 0.0);
        Component text = Component.translatable("message.projectnublar.vehicle.winch.no_reel");
        helper.assertValueEqual(VehicleHookGameTests.texts(player, text), 1, "texts");
        helper.assertValueEqual(jeep.seatOf(player.player()), -1, "his seat");
        double start = jeep.getZ();
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertValueEqual(jeep.getZ(), start, "its place");
                            VehicleTestRig.mockDriver(helper, jeep);
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertFalse(
                                    jeep.flag(VehicleEntity.WINCH_PULL), "the cable pulls");
                            helper.assertTrue(jeep.car().speed > 0.0, "it does not drive");
                        })
                .thenSucceed();
    }

    // ---- The end of the cable ----

    /** His client drives in reverse with the hook ahead of him, and the server takes each move. */
    public static void theJeepCannotDriveFartherThanItsCable(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(34, 1, 12), EAST);
        BlockPos stone = new BlockPos(42, 1, 12);
        helper.setBlock(stone, Blocks.STONE);
        VehicleHookGameTests.putOn(helper, jeep, stone);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double range = VehicleKind.JEEP.handling().extras().winchRange();
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(
                        200,
                        () -> {
                            driver.honestTicks(CarInput.BRAKE, 1);
                            double length = VehicleWinch.cableLength(jeep);
                            helper.assertTrue(
                                    length <= range + 1.0E-3, "the cable is " + length + " long");
                        })
                .thenExecute(() -> {
                    double length = VehicleWinch.cableLength(jeep);
                    helper.assertTrue(length > range - 0.1, "it came only " + length + " far");
                    helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
                    helper.assertValueEqual(
                            driver.sentPayloads(VehicleCorrectionPayload.class).size(),
                            0,
                            "the times it was set back");
                })
                .thenSucceed();
    }

    /** It drives on, and the other Jeep comes after it. */
    public static void aHookOnAVehicleDoesNotHoldTheJeepAt24Blocks(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(34, 1, 12), EAST);
        VehicleEntity other =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(43, 1, 12), EAST);
        VehicleHookGameTests.putOnVehicle(helper, jeep, other, other.spec().tail());
        double hook = VehicleWinch.hook(jeep).x;
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.BRAKE);
        double range = VehicleKind.JEEP.handling().extras().winchRange();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double way = hook - VehicleWinch.outlet(jeep).x;
                    helper.assertTrue(way > range + 5.0, "it is " + way + " from the first place");
                })
                .thenExecute(
                        () -> helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off"))
                .thenSucceed();
    }

    /** Pushes of a quarter of a block, as from an animal, away from the hook. */
    public static void aPushTakesNoJeepPastTheEndOfItsCable(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(34, 1, 12), EAST);
        BlockPos stone = new BlockPos(42, 1, 12);
        helper.setBlock(stone, Blocks.STONE);
        VehicleHookGameTests.putOn(helper, jeep, stone);
        for (int push = 0; push < 100; push++) {
            jeep.jolt(new Vec3(-0.25, 0.0, 0.0));
        }
        double length = VehicleWinch.cableLength(jeep);
        double range = VehicleKind.JEEP.handling().extras().winchRange();
        helper.assertTrue(
                length > range - 0.3 && length <= range + 1.0E-3,
                "the cable is " + length + " long");
        helper.succeed();
    }

    // ---- The lift with nobody in it ----

    /** The motor lifts it out of a hole 7 deep, and for a while a player sits at the wheel. */
    public static void theLiftGoesOnWhenADriverGetsInAndOut(GameTestHelper helper) {
        BlockPos.betweenClosed(new BlockPos(8, 1, 12), new BlockPos(16, 7, 22))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), 0.0F);
        BlockPos top = new BlockPos(12, 7, 15);
        Vec3 point = Vec3.atBottomCenterOf(helper.absolutePos(top)).add(0.0, 1.0, 0.5);
        VehicleHookGameTests.putOn(helper, jeep, top, point);
        clickBumper(helper, jeep);
        double floor = jeep.getY();
        VehicleTestRig.Connected[] driver = new VehicleTestRig.Connected[1];
        double[] highest = {floor};
        Runnable neverFalls =
                () -> {
                    highest[0] = Math.max(highest[0], jeep.getY());
                    double fall = highest[0] - jeep.getY();
                    helper.assertTrue(fall < 1.0, "it fell by " + fall);
                };
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(jeep.getY() - floor > 2.0, "it does not hang yet"))
                .thenExecute(() -> driver[0] = VehicleTestRig.connectedDriver(helper, jeep))
                .thenExecuteAfter(2, neverFalls)
                .thenExecuteFor(
                        40,
                        () -> {
                            driver[0].honestTicks(0, 1);
                            neverFalls.run();
                        })
                .thenExecute(() -> {
                    double up = jeep.getY() - floor;
                    helper.assertTrue(up > 3.0 && up < 6.5, "with its driver it is at " + up);
                    driver[0].player().stopRiding();
                    helper.assertTrue(jeep.driver() == null, "he is still at the wheel");
                })
                .thenExecuteFor(240, neverFalls)
                .thenExecute(() -> {
                    helper.assertTrue(jeep.onGround(), "it hangs in the air");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor - 7.0) < 1.0E-4,
                            "it is " + (jeep.getY() - floor) + " above the floor of the hole");
                })
                .thenSucceed();
    }

    /** The deck is wide enough for a Jeep, but nothing is under it, so it is no bank. */
    public static void theMotorStopsBeforeAHookOnABridge(GameTestHelper helper) {
        BlockPos.betweenClosed(new BlockPos(8, 5, 14), new BlockPos(16, 5, 22))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, PLACE, 0.0F);
        VehicleHookGameTests.putOn(helper, jeep, new BlockPos(12, 5, 17));
        clickBumper(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(
                        TO_THE_HOOK,
                        () -> {
                            assertStandsAtItsHook(helper, jeep);
                            helper.assertFalse(
                                    jeep.flag(VehicleEntity.WINCH_MOTOR), "the motor runs on");
                            helper.assertValueEqual(jeep.getY(), floor, "its height");
                        })
                .thenSucceed();
    }

    // ---- Helpers ----

    /** Returns an empty Jeep whose hook is on a stone ahead of it. */
    private static VehicleEntity hooked(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, PLACE, 0.0F);
        helper.setBlock(AHEAD, Blocks.STONE);
        VehicleHookGameTests.putOn(helper, jeep, AHEAD);
        return jeep;
    }

    /** Lets a player on foot click on the bumper with an empty hand; then he goes away. */
    static void clickBumper(GameTestHelper helper, VehicleEntity jeep) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        VehicleHookGameTests.click(helper, jeep, player, NOSE, 0.0);
        player.discard();
    }

    /** The hook is in the middle of its block, half a block behind the side that it comes to. */
    private static void assertStandsAtItsHook(GameTestHelper helper, VehicleEntity jeep) {
        helper.assertTrue(VehicleWinch.isHooked(jeep), "the hook came off");
        helper.assertValueEqual(jeep.car().speed, 0.0, "the speed");
        double left = VehicleWinch.hook(jeep).z - jeep.getZ() - NOSE;
        helper.assertTrue(
                left > 0.8 && left <= WinchRule.SHORTEST, "it stands " + left + " before its hook");
    }
}
