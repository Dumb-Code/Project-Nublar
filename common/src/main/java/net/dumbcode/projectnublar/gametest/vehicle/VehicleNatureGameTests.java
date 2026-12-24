package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleFoliage;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * The GameTests of leaves, lily pads and water in the way of a vehicle (F4.3). {@link
 * VehicleTerrainGameTests} has the first ones of them, with the same arena.
 */
public final class VehicleNatureGameTests {
    private static final float EAST = -90.0F;

    /** The top of the floor. */
    private static final double FLOOR = 1.0;

    private static final float FULL_HEALTH = 20.0F;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    private VehicleNatureGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Leaves ----

    /**
     * Its engine is weaker than the leaves are, so it creeps at half a block per second above the
     * speed at which it breaks them. It must not stop in there.
     */
    public static void aConnectedTruckAtSixBlocksPerSecondOnGrassGetsThroughThirtyBlocksOfLeaves(
            GameTestHelper helper) {
        VehicleTerrainGameTests.fill(helper, 1, 0, 1, 62, 0, 22, Blocks.GRASS_BLOCK);
        VehicleTerrainGameTests.tree(helper, 16, 3, 45, 20, 4);
        VehicleEntity truck =
                VehicleTerrainGameTests.vehicle(helper, VehicleKind.TRUCK, 12.5, FLOOR, 12.0, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(6.0))
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    double x = VehicleTerrainGameTests.place(helper, truck).x;
                    helper.assertTrue(x > 46.0, "it is only at x " + x);
                })
                .thenExecute(() -> VehicleTerrainGameTests.assertNeverSetBack(helper, driver))
                .thenSucceed();
    }

    /**
     * At 28 blocks per second the way of ten ticks is 14 blocks, with more than a hundred leaves in
     * it. Of 320 leaves with one item in fourteen, some drop something.
     */
    public static void aConnectedJeepBreaksThirtyTwoLeavesInATickAndTheyDropWhatLeavesDrop(
            GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleEntity jeep =
                VehicleTerrainGameTests.vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, 12.5, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            driver.rollAt(28.0);
                            // The server spreads his first move over the two ticks before it. So
                            // only the second one is a move at 28 for it.
                            driver.honestTicks(CarInput.GAS, 2);
                            for (int time = 0; time < 10; time++) {
                                VehicleTerrainGameTests.tree(helper, 14, 9, 28, 16, 3);
                                int before = countLeaves(helper);
                                VehicleFoliage.tick(jeep);
                                helper.assertValueEqual(
                                        before - countLeaves(helper), 32, "broken leaves");
                            }
                            helper.assertTrue(countItems(helper, null) > 0, "nothing dropped");
                        })
                .thenSucceed();
    }

    // ---- Lily pads ----

    /** A pond three blocks deep with a lily pad on every block of it. */
    public static void aConnectedJeepSinksThroughLilyPadsAndBreaksThoseThatItGoesThrough(
            GameTestHelper helper) {
        sinkInThePond(
                helper,
                GameType.SURVIVAL,
                () -> {
                    VehicleTerrainGameTests.assertAir(helper, new BlockPos(16, 4, 12));
                    helper.assertTrue(
                            countItems(helper, Items.LILY_PAD) > 0, "no lily pad has dropped");
                });
    }

    /** In adventure mode he breaks nothing, and a pad does not hold a car all the same. */
    public static void aConnectedJeepSinksThroughLilyPadsThatItsDriverMayNotBreak(
            GameTestHelper helper) {
        sinkInThePond(
                helper,
                GameType.ADVENTURE,
                () -> {
                    VehicleTerrainGameTests.assertBlock(
                            helper, new BlockPos(16, 4, 12), Blocks.LILY_PAD);
                    helper.assertValueEqual(countItems(helper, Items.LILY_PAD), 0, "dropped pads");
                });
    }

    private static void sinkInThePond(GameTestHelper helper, GameType mode, Runnable check) {
        VehicleTerrainGameTests.fill(helper, 1, 1, 1, 62, 3, 22, Blocks.STONE);
        VehicleTerrainGameTests.fill(helper, 14, 1, 8, 50, 3, 16, Blocks.WATER);
        VehicleTerrainGameTests.fill(helper, 14, 4, 8, 50, 4, 16, Blocks.LILY_PAD);
        VehicleEntity jeep =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.JEEP, 7.5, FLOOR + 3.0, 12.5, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        driver.player().setGameMode(mode);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(8.0))
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    double y = VehicleTerrainGameTests.place(helper, jeep).y;
                    helper.assertTrue(y < FLOOR + 1.0E-3, "it is still at y " + y);
                })
                .thenExecute(() -> {
                    VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
                    // Far beside the car nothing breaks.
                    VehicleTerrainGameTests.assertBlock(
                            helper, new BlockPos(16, 4, 8), Blocks.LILY_PAD);
                    check.run();
                })
                .thenSucceed();
    }

    // ---- Water and falls ----

    /**
     * Fourteen blocks down into two blocks of water: one Jeep that a player's client drives, and
     * one that the server runs. Without the water it is two hearts for each driver.
     */
    public static void waterBreaksTheFallOfBothKindsOfDrivers(GameTestHelper helper) {
        VehicleTerrainGameTests.fill(helper, 1, 1, 1, 22, 2, 22, Blocks.STONE);
        VehicleTerrainGameTests.fill(helper, 2, 1, 2, 21, 2, 21, Blocks.WATER);
        VehicleEntity first =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.JEEP, 6.5, FLOOR + 14.0, 12.0, 0.0F);
        VehicleEntity second =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.JEEP, 17.5, FLOOR + 14.0, 12.0, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, first);
        Player mock = VehicleTestRig.mockDriver(helper, second);
        float[] lowest = {FULL_HEALTH, FULL_HEALTH};
        helper.onEachTick(() -> {
            lowest[0] = Math.min(lowest[0], driver.player().getHealth());
            lowest[1] = Math.min(lowest[1], mock.getHealth());
        });
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenWaitUntil(() -> {
                    driver.honestTicks(0, 1);
                    assertDown(helper, first);
                    assertDown(helper, second);
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
                            helper.assertValueEqual(lowest[0], FULL_HEALTH, "the player's health");
                            helper.assertValueEqual(lowest[1], FULL_HEALTH, "the other's health");
                        })
                .thenSucceed();
    }

    /**
     * He falls 20 blocks and moves to the other seat on the way. It is the same as for a driver who
     * stays: 17 half hearts on foot, and half of it in a car.
     */
    public static void aChangeOfSeatsInAFallDoesNotSaveTheDriver(GameTestHelper helper) {
        VehicleTerrainGameTests.fill(helper, 1, 0, 1, 22, 0, 22, Blocks.STONE);
        VehicleEntity jeep =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.JEEP, 12.0, FLOOR + 20.0, 12.0, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        float[] lowest = {FULL_HEALTH};
        helper.onEachTick(() -> lowest[0] = Math.min(lowest[0], driver.player().getHealth()));
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenWaitUntil(() -> {
                    driver.honestTicks(0, 1);
                    double y = VehicleTerrainGameTests.place(helper, jeep).y;
                    helper.assertTrue(y < FLOOR + 10.0, "it is still at y " + y);
                })
                .thenExecute(() -> {
                    jeep.setRider(1, driver.player());
                    helper.assertTrue(jeep.driver() == null, "he is still behind the wheel");
                })
                .thenWaitUntil(() -> assertDown(helper, jeep))
                .thenExecuteAfter(
                        2, () -> helper.assertValueEqual(lowest[0], 12.0F, "his lowest health"))
                .thenSucceed();
    }

    // ---- Helpers ----

    private static void assertDown(GameTestHelper helper, VehicleEntity vehicle) {
        double y = VehicleTerrainGameTests.place(helper, vehicle).y;
        helper.assertTrue(vehicle.onGround() && y < FLOOR + 1.0E-3, "it is still at y " + y);
    }

    private static int countLeaves(GameTestHelper helper) {
        int leaves = 0;
        for (BlockPos pos : BlockPos.betweenClosed(14, 1, 9, 28, 3, 16)) {
            leaves += helper.getBlockState(pos).is(Blocks.OAK_LEAVES) ? 1 : 0;
        }
        return leaves;
    }

    /** Counts the dropped items of one kind, or all of them. */
    private static int countItems(GameTestHelper helper, @Nullable Item kind) {
        int items = 0;
        for (ItemEntity item : helper.getEntities(EntityTypes.ITEM)) {
            items += kind == null || item.getItem().is(kind) ? item.getItem().getCount() : 0;
        }
        return items;
    }
}
