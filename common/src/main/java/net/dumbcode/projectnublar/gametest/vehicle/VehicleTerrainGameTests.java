package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleFoliage;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMoveCheck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of the ground under a vehicle (F4.3): kinds of ground, water, leaves, ramps, falls
 * and landings. {@link VehicleEdgeGameTests} drives over the side edges of ramps.
 *
 * <p>The long arena is 64 blocks from west to east and 24 wide, with a wall round it and a floor at
 * height 1. A car starts with a set speed, because the arena is too short to get fast in it. The
 * Jeep drives 28 blocks per second and the truck 20; in an environment with slow vehicles 12 and
 * 10.
 */
public final class VehicleTerrainGameTests {
    private static final float EAST = -90.0F;
    private static final int LAST_X = 62;
    private static final double LANE = 12.5;

    /** The top of the floor. */
    private static final double FLOOR = 1.0;

    private static final double EXACT = 1.0E-6;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    private VehicleTerrainGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Kinds of ground ----

    /** Slow vehicles. The same Jeep on two lanes, at 12 blocks per second from the start. */
    public static void sandIsSlowerThanStone(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 13, LAST_X, 1, 22, Blocks.SAND);
        VehicleEntity onStone = driven(helper, VehicleKind.JEEP, 6.5, FLOOR, 6.5, EAST, 12.0);
        VehicleEntity onSand = driven(helper, VehicleKind.JEEP, 6.5, FLOOR + 1, 18.0, EAST, 12.0);
        VehicleTestRig.hold(onStone, CarInput.GAS);
        VehicleTestRig.hold(onSand, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertSpeed(helper, onStone, 12.0, EXACT);
                            // Sand allows 70 percent.
                            assertSpeed(helper, onSand, 8.4, EXACT);
                        })
                .thenSucceed();
    }

    /**
     * Slow vehicles. Ice has a quarter of the grip, so the curve is four times as wide. The tail is
     * out there: the nose points further into the turn by half of a drift's slide.
     */
    public static void iceKeepsTheSpeedAndTurnsWide(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 0, 1, 40, 0, 22, Blocks.PACKED_ICE);
        VehicleEntity onIce = driven(helper, VehicleKind.JEEP, 6.5, FLOOR, 18.5, EAST, 12.0);
        VehicleEntity onStone = driven(helper, VehicleKind.JEEP, 46.5, FLOOR, 19.5, EAST, 12.0);
        VehicleTestRig.hold(onIce, CarInput.GAS | CarInput.LEFT);
        VehicleTestRig.hold(onStone, CarInput.GAS | CarInput.LEFT);
        helper.startSequence()
                .thenExecuteAfter(
                        16,
                        () -> {
                            assertSpeed(helper, onIce, 12.0, EXACT);
                            double slide = Math.toDegrees(onIce.car().slip);
                            helper.assertTrue(
                                    Math.abs(slide - 19.0) < 1.0E-3, "on ice it slides " + slide);
                            helper.assertValueEqual(onIce.car().drift, 0, "the drift on ice");
                            helper.assertValueEqual(onStone.car().slip, 0.0, "the slide on stone");
                            double wide = EAST - onIce.getYRot() - slide;
                            float sharp = EAST - onStone.getYRot();
                            helper.assertTrue(
                                    wide > 12.0 && wide < 20.0, "on ice it turned by " + wide);
                            helper.assertTrue(
                                    sharp > 50.0F && sharp < 80.0F,
                                    "on stone it turned by " + sharp);
                        })
                .thenSucceed();
    }

    /** Slow vehicles. One block of water over a stone road: half of 12 blocks per second. */
    public static void shallowWaterHalvesTheSpeed(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 9, LAST_X, 1, 16, Blocks.STONE);
        fill(helper, 2, 1, 10, LAST_X - 1, 1, 15, Blocks.WATER);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 7.5, FLOOR, 13.0, EAST, 12.0);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertSpeed(helper, jeep, 6.0, EXACT);
                            assertHeight(helper, jeep, FLOOR);
                        })
                .thenSucceed();
    }

    /**
     * What counts is the block that the rear point of the Jeep stands on. A slab and a path are
     * lower than a block, a layer of snow lies on one, and a carpet does not count.
     */
    public static void theKindOfGroundIsThatOfTheBlockUnderTheRearPoint(GameTestHelper helper) {
        assertKind(helper, Blocks.AIR, Blocks.STONE_SLAB, 0.5, GroundKind.ROAD);
        assertKind(helper, Blocks.AIR, Blocks.DIRT_PATH, 0.9375, GroundKind.ROAD);
        assertKind(helper, Blocks.SNOW, Blocks.STONE, 1.0, GroundKind.SAND);
        Block carpet = Blocks.CARPET.pick(DyeColor.RED);
        assertKind(helper, carpet, Blocks.PACKED_ICE, 1.0625, GroundKind.ICE);
        assertKind(helper, Blocks.SHORT_GRASS, Blocks.GRASS_BLOCK, 1.0, GroundKind.GRASS);
        assertKind(helper, Blocks.AIR, Blocks.MUD, 0.875, GroundKind.MUD);
        assertKind(helper, Blocks.AIR, Blocks.GRAVEL, 1.0, GroundKind.DIRT);
        assertKind(helper, Blocks.AIR, Blocks.GLOWSTONE, 1.0, GroundKind.GRASS);
        helper.succeed();
    }

    /** The ground is one kind of block under the whole Jeep, and it stands so high on it. */
    private static void assertKind(
            GameTestHelper helper, Block cover, Block ground, double top, GroundKind expected) {
        fill(helper, 5, 1, 5, 18, 1, 18, ground);
        fill(helper, 5, 2, 5, 18, 2, 18, cover);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 12.0, FLOOR + top, 12.0, EAST);
        helper.assertValueEqual(VehicleTerrain.kind(jeep), expected, "the kind of " + ground);
        jeep.discard();
    }

    /**
     * Ice lies in one row only: the one under the rear point. The Jeep has it 1.69 blocks behind
     * its place, and the truck 6.91. Under the place is stone, ahead of it sand, and grass behind
     * the ice. Both stand on it with their nose to the east, to the west and to the south.
     */
    public static void onMixedGroundTheRowUnderTheRearPointOfEachVehicleCounts(
            GameTestHelper helper) {
        for (Direction nose : List.of(Direction.EAST, Direction.WEST, Direction.SOUTH)) {
            assertIceUnderTheRearPoint(helper, VehicleKind.JEEP, nose, 2);
            assertIceUnderTheRearPoint(helper, VehicleKind.TRUCK, nose, 7);
        }
        helper.succeed();
    }

    /**
     * Puts a vehicle on rows of ground across its way.
     *
     * @param behind how many rows the ice is behind the one under the place of the vehicle
     */
    private static void assertIceUnderTheRearPoint(
            GameTestHelper helper, VehicleKind kind, Direction nose, int behind) {
        BlockPos place = new BlockPos(12, 1, 12).relative(nose, 3);
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 21, 1, 21)) {
            int row =
                    (pos.getX() - place.getX()) * nose.getStepX()
                            + (pos.getZ() - place.getZ()) * nose.getStepZ();
            Block ground = row > 0 ? Blocks.SAND : Blocks.STONE;
            if (row <= -behind) {
                ground = row == -behind ? Blocks.PACKED_ICE : Blocks.GRASS_BLOCK;
            }
            helper.setBlock(pos, ground);
        }
        VehicleEntity vehicle =
                vehicle(
                        helper,
                        kind,
                        place.getX() + 0.5,
                        FLOOR + 1.0,
                        place.getZ() + 0.5,
                        nose.toYRot());
        String who = kind + " with its nose to the " + nose;
        helper.assertValueEqual(
                VehicleTerrain.kind(vehicle), GroundKind.ICE, "the ground of " + who);
        GroundKind.Factors factors = new GroundKind.Factors();
        VehicleTerrain.ground(vehicle, factors);
        helper.assertValueEqual(factors.speed, 1.0, "the speed on the ice of " + who);
        helper.assertValueEqual(factors.grip, 0.25, "the grip on the ice of " + who);
        helper.assertValueEqual(factors.brake, 0.25, "the brake on the ice of " + who);
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 21, 1, 21)) {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
        }
        VehicleTerrain.ground(vehicle, factors);
        helper.assertValueEqual(factors.brake, 1.0, "the brake on the grass of " + who);
        vehicle.discard();
    }

    // ---- Deep water ----

    /**
     * A pool of 7 blocks. Its bottom rises to the shore by one block in two, and the bank stands
     * one block above the last step. The driver has a client, so the server's guard must take every
     * move of a car that sinks slowly.
     */
    public static void inDeepWaterTheJeepSinksCrawlsAndReachesTheShoreOverAOneBlockBank(
            GameTestHelper helper) {
        int bank = 8;
        // A trough from north to south between two walls, filled to one block below the bank.
        fill(helper, 1, 1, 8, LAST_X, bank, 17, Blocks.STONE);
        for (int x = 14; x < 50; x++) {
            int bottom = Math.max(0, bank - 1 - (49 - x) / 2);
            fill(helper, x, bottom + 1, 9, x, bank, 16, Blocks.AIR);
            fill(helper, x, bottom + 1, 9, x, bank - 1, 16, Blocks.WATER);
        }
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, bank + 1.0, 13.0, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double[] lowest = {100.0};
        double[] deepest = new double[1];
        double[] fastest = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(10.0))
                .thenWaitUntil(() -> {
                    double before = place(helper, jeep).y;
                    // It rolls off the bank at about 6 blocks per second, so the pool is long
                    // enough to sink to its bottom.
                    int keys = before > bank + 0.5 && lowest[0] > bank ? 0 : CarInput.GAS;
                    Vec3 way = driver.honestTicks(keys, 1);
                    double y = place(helper, jeep).y;
                    lowest[0] = Math.min(lowest[0], y);
                    if (y < bank - 3.0 && !jeep.onGround()) {
                        deepest[0] = Math.max(deepest[0], before - y);
                    }
                    if (jeep.onGround() && y < bank - 1.5) {
                        fastest[0] = Math.max(fastest[0], way.horizontalDistance() * 20.0);
                    }
                    helper.assertTrue(
                            place(helper, jeep).x > 53.0 && jeep.onGround(),
                            "it is not on the shore yet: " + place(helper, jeep));
                })
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    assertHeight(helper, jeep, bank + 1.0);
                    helper.assertTrue(lowest[0] < 2.01, "it only sank to " + lowest[0]);
                    // It sinks by a tenth of a block per tick; the last step of a fall is less.
                    helper.assertTrue(
                            deepest[0] < 0.2 && deepest[0] > 0.09,
                            "it sank by " + deepest[0] + " in one tick");
                    helper.assertTrue(
                            fastest[0] < 4.31 && fastest[0] > 3.8,
                            "on the bottom it drove " + fastest[0]);
                })
                .thenSucceed();
    }

    // ---- Leaves and vines ----

    /** Natural leaves from x 18 to 32, and at x 40 a wall of logs with vines on it. */
    public static void aConnectedJeepAtSpeedBreaksNaturalLeavesAndVinesAndStopsAtTheLog(
            GameTestHelper helper) {
        pave(helper);
        tree(helper, 18, 3, 32, 21, 4);
        fill(helper, 40, 1, 3, 40, 4, 21, Blocks.OAK_LOG);
        BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.EAST, true);
        fill(helper, 39, 1, 3, 39, 4, 21, vine);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(20.0))
                .thenExecuteFor(60, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    // Its nose is 2.8 blocks ahead of its place, and it stands at the log.
                    double x = place(helper, jeep).x;
                    helper.assertTrue(Math.abs(x - 37.2) < 1.0E-3, "it stands at x " + x);
                    for (int z = 11; z <= 13; z++) {
                        for (int y = 1; y <= 2; y++) {
                            assertAir(helper, new BlockPos(25, y, z));
                            assertAir(helper, new BlockPos(39, y, z));
                        }
                    }
                    // Beside the car and over it nothing breaks.
                    assertBlock(helper, new BlockPos(25, 1, 4), Blocks.OAK_LEAVES);
                    assertBlock(helper, new BlockPos(25, 4, 12), Blocks.OAK_LEAVES);
                    assertBlock(helper, new BlockPos(40, 1, 12), Blocks.OAK_LOG);
                })
                .thenSucceed();
    }

    /**
     * A wall of logs across the whole way, four blocks high, with leaves right before it and right
     * behind it. The Jeep never comes behind it, so the leaves there stay and drop nothing.
     */
    public static void aConnectedJeepBreaksNoLeavesBehindAWallOfLogs(GameTestHelper helper) {
        pave(helper);
        fill(helper, 40, 1, 1, 40, 4, 22, Blocks.OAK_LOG);
        tree(helper, 38, 3, 39, 21, 4);
        tree(helper, 41, 3, 46, 21, 4);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(20.0))
                .thenExecuteFor(60, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    // Its nose is 2.8 blocks ahead of its place, and it stands at the log.
                    double x = place(helper, jeep).x;
                    helper.assertTrue(Math.abs(x - 37.2) < 1.0E-3, "it stands at x " + x);
                    assertAir(helper, new BlockPos(39, 1, 12));
                    for (BlockPos pos : BlockPos.betweenClosed(41, 1, 3, 46, 4, 21)) {
                        assertBlock(helper, pos, Blocks.OAK_LEAVES);
                    }
                })
                .thenSucceed();
    }

    /**
     * The only leaves are behind the wall. With no key held a Jeep rolls 9.59 blocks in ten ticks,
     * and less when leaves slow it. It looks 12 blocks ahead, and at the end the leaves are 6
     * blocks ahead of its nose.
     */
    public static void leavesBehindAWallDoNotSlowAConnectedJeep(GameTestHelper helper) {
        pave(helper);
        fill(helper, 25, 1, 1, 25, 4, 22, Blocks.OAK_LOG);
        tree(helper, 26, 3, 30, 21, 4);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(20.0))
                .thenExecuteFor(10, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    double way = jeep.position().subtract(start).horizontalDistance();
                    helper.assertTrue(Math.abs(way - 9.5875) < 1.0E-3, "it rolled " + way);
                })
                .thenSucceed();
    }

    /**
     * With no key held it rolls 9.59 blocks in ten ticks on an open road, and 8.76 in leaves that
     * take 6 blocks per second each second.
     */
    public static void leavesCostAConnectedJeepSomeSpeed(GameTestHelper helper) {
        pave(helper);
        tree(helper, 14, 9, 45, 16, 3);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(20.0))
                .thenExecuteFor(10, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    double way = jeep.position().subtract(start).horizontalDistance();
                    helper.assertTrue(way > 8.6 && way < 9.0, "it rolled " + way + " blocks");
                })
                .thenSucceed();
    }

    public static void aConnectedJeepLeavesPlayerPlacedLeaves(GameTestHelper helper) {
        pave(helper);
        BlockState placed = natural().setValue(LeavesBlock.PERSISTENT, true);
        fill(helper, 24, 1, 9, 25, 3, 16, placed);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(20.0))
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    double x = place(helper, jeep).x;
                    helper.assertTrue(Math.abs(x - 21.2) < 1.0E-3, "it stands at x " + x);
                    for (BlockPos pos : BlockPos.betweenClosed(24, 1, 9, 25, 3, 16)) {
                        assertBlock(helper, pos, Blocks.OAK_LEAVES);
                    }
                })
                .thenSucceed();
    }

    /**
     * A place that the driver may not change: beyond the world border, which vanilla asks in the
     * same method as the spawn protection, and in adventure mode. Each time the same leaves break
     * once he may. All of it happens in one tick, so no other test sees the small border.
     */
    public static void aConnectedJeepBreaksNothingWhereItsDriverMayNotBuild(GameTestHelper helper) {
        pave(helper);
        tree(helper, 14, 9, 16, 16, 3);
        BlockPos leaf = new BlockPos(14, 1, 12);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            driver.rollAt(20.0);
                            driver.honestTicks(CarInput.GAS, 1);
                            WorldBorder border = helper.getLevel().getWorldBorder();
                            double x = border.getCenterX();
                            double z = border.getCenterZ();
                            double size = border.getSize();
                            try {
                                border.setCenter(jeep.getX(), jeep.getZ());
                                border.setSize(8.0);
                                VehicleFoliage.tick(jeep);
                            } finally {
                                border.setSize(size);
                                border.setCenter(x, z);
                            }
                            assertBlock(helper, leaf, Blocks.OAK_LEAVES);

                            driver.player().setGameMode(GameType.ADVENTURE);
                            VehicleFoliage.tick(jeep);
                            assertBlock(helper, leaf, Blocks.OAK_LEAVES);

                            driver.player().setGameMode(GameType.SURVIVAL);
                            VehicleFoliage.tick(jeep);
                            assertAir(helper, leaf);
                        })
                .thenSucceed();
    }

    /**
     * The loader's event that asks before a player breaks a block. Another mod uses it to protect a
     * place. Each loader has an event of its own, so its entry point hands this in.
     */
    @FunctionalInterface
    public interface BreakEvent {
        /**
         * Listens to the event until the returned action runs.
         *
         * @param refuses gets the player and the place of each break, and says whether to cancel it
         * @return takes the listener away again
         */
        Runnable listen(BiPredicate<Player, BlockPos> refuses);
    }

    /**
     * Another mod refuses the first try, so the leaves stay whole. The driver may build there, and
     * the same leaves break once nobody refuses. All of it happens in one tick.
     *
     * @param event the event of the loader
     */
    public static void aBreakThatAnotherModCancelsKeepsTheLeaf(
            GameTestHelper helper, BreakEvent event) {
        pave(helper);
        tree(helper, 14, 9, 16, 16, 3);
        BlockPos leaf = new BlockPos(14, 1, 12);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            driver.rollAt(20.0);
                            driver.honestTicks(CarInput.GAS, 1);
                            List<BlockPos> asked = new ArrayList<>();
                            Runnable stopListening =
                                    event.listen((player, pos) ->
                                            player == driver.player()
                                                    && asked.add(pos.immutable()));
                            try {
                                VehicleFoliage.tick(jeep);
                            } finally {
                                stopListening.run();
                            }
                            helper.assertTrue(
                                    asked.contains(helper.absolutePos(leaf)),
                                    "nobody was asked about the leaf, only about " + asked);
                            for (BlockPos pos : BlockPos.betweenClosed(14, 1, 9, 16, 3, 16)) {
                                assertBlock(helper, pos, Blocks.OAK_LEAVES);
                            }
                            int drops =
                                    helper.getLevel()
                                            .getEntitiesOfClass(
                                                    ItemEntity.class, helper.getBounds())
                                            .size();
                            helper.assertValueEqual(drops, 0, "items on the ground");

                            VehicleFoliage.tick(jeep);
                            assertAir(helper, leaf);
                        })
                .thenSucceed();
    }

    /** At 3.5 blocks per second it stops at the leaves; from 4 on it would go through. */
    public static void aSlowConnectedJeepBreaksNoLeaf(GameTestHelper helper) {
        pave(helper);
        tree(helper, 11, 9, 13, 16, 3);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 7.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(3.5))
                .thenExecuteFor(20, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    double x = place(helper, jeep).x;
                    helper.assertTrue(Math.abs(x - 8.2) < 1.0E-3, "it stands at x " + x);
                    for (BlockPos pos : BlockPos.betweenClosed(11, 1, 9, 13, 3, 16)) {
                        assertBlock(helper, pos, Blocks.OAK_LEAVES);
                    }
                })
                .thenSucceed();
    }

    // ---- Ramps and hills ----

    /** Four slabs up, then nothing. With the gas held it lands 21 degrees nose down: no harm. */
    public static void atFullTopSpeedOverATwoBlockRampTheJeepIsInTheAirForTenTicksOrMore(
            GameTestHelper helper) {
        pave(helper);
        slabRamp(helper, 12, 2);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 6.1, FLOOR, LANE, EAST, 28.0);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        Watch watch = new Watch(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        36,
                        () -> {
                            helper.assertValueEqual(watch.flights, 1, "flights");
                            helper.assertTrue(
                                    watch.airTicks >= 10 && watch.airTicks <= 26,
                                    "it was in the air for " + watch.airTicks + " ticks");
                            helper.assertTrue(
                                    watch.highest > FLOOR + 2.8 && watch.highest < FLOOR + 4.5,
                                    "it flew up to " + watch.highest);
                            assertHeight(helper, jeep, FLOOR);
                            assertSpeed(helper, jeep, 28.0, EXACT);
                            helper.assertValueEqual(jeep.getXRot(), 0.0F, "the pitch");
                        })
                .thenSucceed();
    }

    /** Up four slabs and down four slabs at 28 blocks per second. */
    public static void overTheTopOfAHillItDoesNotJump(GameTestHelper helper) {
        pave(helper);
        slabRamp(helper, 12, 2);
        for (int step = 0; step < 4; step++) {
            layer(helper, 16 + step, 4 - step);
        }
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 5.5, FLOOR, LANE, EAST, 28.0);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        Watch watch = new Watch(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            helper.assertValueEqual(watch.flights, 0, "flights");
                            helper.assertTrue(
                                    watch.highest == FLOOR + 2.0,
                                    "it was as high as " + watch.highest);
                            assertHeight(helper, jeep, FLOOR);
                            assertSpeed(helper, jeep, 28.0, EXACT);
                        })
                .thenSucceed();
    }

    /** Six blocks down over twelve blocks of slabs, in a drift from the first tick on. */
    public static void atFullTopSpeedDownASlopeOfOneInTwoItIsNeverInTheAirAndCanDrift(
            GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 1, 13, 6, 22, Blocks.STONE);
        for (int step = 0; step < 11; step++) {
            layer(helper, 14 + step, 11 - step);
        }
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 5.5, FLOOR + 6, 14.5, EAST, 28.0);
        VehicleTestRig.hold(jeep, CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE);
        Watch watch = new Watch(helper, jeep);
        int[] driftsDown = new int[1];
        helper.onEachTick(() -> {
            double y = place(helper, jeep).y;
            if (y < FLOOR + 5.9 && y > FLOOR + 0.1 && jeep.flag(CarModel.DRIFT_LEFT)) {
                driftsDown[0]++;
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        22,
                        () -> {
                            helper.assertValueEqual(watch.flights, 0, "flights");
                            assertHeight(helper, jeep, FLOOR);
                            helper.assertTrue(
                                    driftsDown[0] >= 5,
                                    "it drifted for " + driftsDown[0] + " ticks on the slope");
                        })
                .thenSucceed();
    }

    public static void aOneBlockStepDownAtTopSpeedIsNoFlight(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 1, 18, 1, 22, Blocks.STONE);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 5.5, FLOOR + 1, LANE, EAST, 28.0);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        Watch watch = new Watch(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        25,
                        () -> {
                            helper.assertValueEqual(watch.flights, 0, "flights");
                            helper.assertValueEqual(watch.unheldTicks, 0, "ticks off the ground");
                            assertHeight(helper, jeep, FLOOR);
                            assertSpeed(helper, jeep, 28.0, EXACT);
                        })
                .thenSucceed();
    }

    // ---- Cliffs, flight and landing ----

    /** The level edge does not throw it up. A fall of three blocks takes 12 ticks. */
    public static void overACliffOfThreeBlocksItIsInTheAir(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 1, 14, 3, 22, Blocks.STONE);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 5.5, FLOOR + 3, LANE, EAST, 28.0);
        Watch watch = new Watch(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            helper.assertValueEqual(watch.flights, 1, "flights");
                            helper.assertValueEqual(watch.airTicks, 12, "ticks in the air");
                            helper.assertTrue(
                                    watch.highest == FLOOR + 3.0, "it rose to " + watch.highest);
                            assertHeight(helper, jeep, FLOOR);
                        })
                .thenSucceed();
    }

    /** From five blocks up it flies for about 15 ticks, with every key held but the brake. */
    public static void noKeySpinsOrRollsTheVehicleInTheAir(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 1, 12, 5, 22, Blocks.STONE);
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 5.5, FLOOR + 5, LANE, EAST, 20.0);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        int[] checked = new int[1];
        helper.onEachTick(() -> {
            if (!jeep.flag(CarModel.AIR)) {
                return;
            }
            int keys = checked[0] % 2 == 0 ? CarInput.LEFT : CarInput.RIGHT;
            VehicleTestRig.hold(jeep, CarInput.GAS | CarInput.HANDBRAKE | keys);
            checked[0]++;
            helper.assertTrue(
                    Math.abs(jeep.getYRot() - EAST) < 1.0E-4F, "it turned to " + jeep.getYRot());
            helper.assertValueEqual(jeep.roll(), 0.0F, "the roll");
            helper.assertTrue(
                    jeep.getXRot() >= -47.0F && jeep.getXRot() <= 43.0F,
                    "its pitch is " + jeep.getXRot());
        });
        helper.startSequence()
                .thenExecuteAfter(
                        22,
                        () ->
                                helper.assertTrue(
                                        checked[0] >= 12, "it flew for " + checked[0] + " ticks"))
                .thenSucceed();
    }

    /** With the gas held off a cliff of three blocks the nose comes down 33 degrees. */
    public static void aNoseFirstLandingHalvesTheSpeedAndHurtsNobody(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 1, 14, 3, 22, Blocks.STONE);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 5.5, FLOOR + 3, LANE, EAST);
        jeep.car().speed = 28.0;
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        double[] afterLanding = new double[1];
        boolean[] flew = new boolean[1];
        helper.onEachTick(() -> {
            boolean flies = jeep.flag(CarModel.AIR);
            if (flew[0] && !flies) {
                afterLanding[0] = jeep.car().speed;
                helper.assertValueEqual(driver.getHealth(), 20.0F, "the health of the driver");
            }
            flew[0] = flies;
        });
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () ->
                                helper.assertTrue(
                                        Math.abs(afterLanding[0] - 14.0) < EXACT,
                                        "after the landing it drives " + afterLanding[0]))
                .thenSucceed();
    }

    /** The Jeep first, then the truck: ten degrees off the line of the edge, with the gas held. */
    public static void
            aJeepAndATruckThatLeaveARampOverTheSideStandOnTheirWheelsAndStopWhenTheDriverBrakes(
                    GameTestHelper helper) {
        pave(helper);
        fill(helper, 6, 1, 1, LAST_X, 2, 8, Blocks.STONE);
        VehicleEntity jeep = drivenOverTheSide(helper, VehicleKind.JEEP);
        VehicleEntity[] truck = new VehicleEntity[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertLandedAndBrake(helper, jeep))
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertStandsStill(helper, jeep);
                            jeep.discard();
                            truck[0] = drivenOverTheSide(helper, VehicleKind.TRUCK);
                        })
                .thenWaitUntil(() -> assertLandedAndBrake(helper, truck[0]))
                .thenExecuteAfter(40, () -> assertStandsStill(helper, truck[0]))
                .thenSucceed();
    }

    /**
     * The driver changes from the gas to the foot brake in the tick of the landing. From the next
     * tick on the Jeep loses 1 block per second in each tick, and the truck 0.65.
     */
    public static void theFootBrakeWorksFromTheFirstTickAfterALandingBesideTheRamp(
            GameTestHelper helper) {
        pave(helper);
        fill(helper, 6, 1, 1, LAST_X, 2, 8, Blocks.STONE);
        VehicleEntity jeep = drivenOverTheSide(helper, VehicleKind.JEEP);
        VehicleEntity[] truck = new VehicleEntity[1];
        GameTestSequence sequence = helper.startSequence();
        brakeAfterTheLanding(helper, sequence, () -> jeep, 1.0);
        sequence.thenExecute(() -> {
            jeep.discard();
            // A narrower ramp: the truck leaves it earlier and has room to brake in the arena.
            fill(helper, 6, 1, 8, LAST_X, 2, 8, Blocks.AIR);
            truck[0] = drivenOverTheSide(helper, VehicleKind.TRUCK);
        });
        brakeAfterTheLanding(helper, sequence, () -> truck[0], 0.65);
        sequence.thenSucceed();
    }

    /** Waits for the landing of a vehicle, brakes, and checks each of the five ticks after it. */
    private static void brakeAfterTheLanding(
            GameTestHelper helper,
            GameTestSequence sequence,
            Supplier<VehicleEntity> which,
            double lossPerTick) {
        boolean[] flew = new boolean[1];
        double[] speed = new double[1];
        sequence.thenWaitUntil(() -> {
            VehicleEntity vehicle = which.get();
            flew[0] |= vehicle.flag(CarModel.AIR);
            helper.assertTrue(
                    flew[0]
                            && !vehicle.flag(CarModel.AIR)
                            && place(helper, vehicle).y < FLOOR + 0.1,
                    "it has not landed beside the ramp yet: " + place(helper, vehicle));
            speed[0] = vehicle.car().speed;
            VehicleTestRig.hold(vehicle, CarInput.BRAKE);
        });
        for (int tick = 1; tick <= 5; tick++) {
            int ticks = tick;
            sequence.thenExecuteAfter(
                    1,
                    () -> {
                        VehicleEntity vehicle = which.get();
                        helper.assertTrue(
                                speed[0] > 5 * lossPerTick, "it landed with only " + speed[0]);
                        assertSpeed(helper, vehicle, speed[0] - ticks * lossPerTick, EXACT);
                        helper.assertTrue(
                                vehicle.onGround() && !vehicle.flag(CarModel.AIR),
                                "it left the ground again, " + ticks + " ticks after the landing");
                    });
        }
    }

    /** Lets a vehicle drive at a slant over the side of a ramp two blocks high, with the gas on. */
    private static VehicleEntity drivenOverTheSide(GameTestHelper helper, VehicleKind kind) {
        boolean truck = kind == VehicleKind.TRUCK;
        VehicleEntity vehicle =
                driven(
                        helper,
                        kind,
                        truck ? 18.5 : 11.5,
                        FLOOR + 2,
                        truck ? 6.5 : 7.0,
                        EAST + 10.0F,
                        truck ? 10.0 : 14.0);
        VehicleTestRig.hold(vehicle, CarInput.GAS);
        return vehicle;
    }

    private static void assertLandedAndBrake(GameTestHelper helper, VehicleEntity vehicle) {
        helper.assertTrue(
                vehicle.onGround() && place(helper, vehicle).y < FLOOR + 0.1,
                "it is not beside the ramp yet: " + place(helper, vehicle));
        VehicleTestRig.hold(vehicle, CarInput.HANDBRAKE);
    }

    private static void assertStandsStill(GameTestHelper helper, VehicleEntity vehicle) {
        assertHeight(helper, vehicle, FLOOR);
        assertSpeed(helper, vehicle, 0.0, 0.0);
        helper.assertValueEqual(vehicle.getXRot(), 0.0F, "the pitch");
        helper.assertValueEqual(vehicle.roll(), 0.0F, "the roll");
        helper.assertFalse(vehicle.flag(CarModel.AIR), "it counts as in the air");
    }

    // ---- With a client at the wheel ----

    public static void aConnectedHonestJeepOverTheRampAndBackToTheGroundIsNeverSetBack(
            GameTestHelper helper) {
        pave(helper);
        slabRamp(helper, 12, 2);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 6.1, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Watch watch = new Watch(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(28.0))
                .thenExecuteFor(36, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    helper.assertTrue(
                            watch.highest > FLOOR + 2.8, "it only rose to " + watch.highest);
                    assertHeight(helper, jeep, FLOOR);
                    double x = place(helper, jeep).x;
                    helper.assertTrue(x > 6.1 + 48.0, "it only came to x " + x);
                })
                .thenSucceed();
    }

    /** Up eight slabs, along the top and down eight slabs. */
    public static void aConnectedHonestJeepUpAndDownAOneInTwoSlopeIsNeverSetBack(
            GameTestHelper helper) {
        pave(helper);
        slabRamp(helper, 12, 4);
        fill(helper, 20, 1, 1, 27, 4, 22, Blocks.STONE);
        for (int step = 0; step < 7; step++) {
            layer(helper, 28 + step, 7 - step);
        }
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 5.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Watch watch = new Watch(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(28.0))
                .thenExecuteFor(30, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    helper.assertTrue(watch.highest == FLOOR + 4.0, "it rose to " + watch.highest);
                    assertHeight(helper, jeep, FLOOR);
                    double way = place(helper, jeep).x - 5.5;
                    helper.assertTrue(Math.abs(way - 42.0) < 0.1, "it went " + way + " blocks");
                })
                .thenSucceed();
    }

    /**
     * Two drivers jump side by side off a cliff of five blocks. Both hold the gas for the same four
     * ticks in the air. Then the first one brakes until he lands, and the other one holds no key:
     * his nose comes up a little too, but drops again. Their clients tell the bit of a car in the
     * air and the landing.
     */
    public static void
            anObserverOfAConnectedJumpGetsTheAirBitThePitchDownUpAndBackToZeroAndTheLandingEvent(
                    GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 1, 14, 5, 22, Blocks.STONE);
        VehicleEntity braking = vehicle(helper, VehicleKind.JEEP, 5.5, FLOOR + 5, LANE, EAST);
        VehicleEntity gliding = vehicle(helper, VehicleKind.JEEP, 5.5, FLOOR + 5, 18.5, EAST);
        VehicleTestRig.Connected brakingDriver = VehicleTestRig.connectedDriver(helper, braking);
        VehicleTestRig.Connected glidingDriver = VehicleTestRig.connectedDriver(helper, gliding);
        VehicleTestRig.Connected observer =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(30, 1, 3));
        int[] brakingAirTicks = new int[1];
        int[] glidingAirTicks = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertSees(helper, observer, braking);
                    assertSees(helper, observer, gliding);
                })
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            observer.sent().clear();
                            brakingDriver.rollAt(20.0);
                            glidingDriver.rollAt(20.0);
                        })
                .thenExecuteFor(
                        36,
                        () -> {
                            jumpOn(brakingDriver, braking, brakingAirTicks, CarInput.BRAKE);
                            jumpOn(glidingDriver, gliding, glidingAirTicks, 0);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            List<Float> braked = pitchesOfTheJump(helper, observer, braking);
                            List<Float> glided = pitchesOfTheJump(helper, observer, gliding);
                            // Above 0 the nose is down.
                            float lowest = Collections.max(braked);
                            helper.assertTrue(lowest > 12.0F, "the nose was never down: " + braked);
                            float last = braked.getLast();
                            helper.assertTrue(
                                    last < lowest - 3.0F, "the nose did not come up: " + braked);
                            helper.assertTrue(
                                    last < glided.getLast() - 8.0F,
                                    "the brake did not lift the nose: "
                                            + braked
                                            + ", and without it "
                                            + glided);
                        })
                .thenSucceed();
    }

    /**
     * Drives for one tick: no key on the ground, then the gas for four ticks in the air, then other
     * keys until the landing.
     *
     * @param airTicks counts the ticks in which the car was tilted in the air
     */
    private static void jumpOn(
            VehicleTestRig.Connected driver, VehicleEntity jeep, int[] airTicks, int lastKeys) {
        int keys = 0;
        if (airTicks[0] > 0) {
            keys = airTicks[0] <= 4 ? CarInput.GAS : lastKeys;
        }
        driver.honestTicks(keys, 1);
        airTicks[0] = jeep.getXRot() != 0.0F ? airTicks[0] + 1 : 0;
    }

    /**
     * Checks that a client saw the flight of a Jeep and one good landing, after which it is level.
     *
     * @return the pitches of the flight that the client got, the oldest first
     */
    private static List<Float> pitchesOfTheJump(
            GameTestHelper helper, VehicleTestRig.Connected observer, VehicleEntity jeep) {
        List<Float> pitches = new ArrayList<>();
        List<Byte> events = new ArrayList<>();
        boolean sawAirBit = false;
        for (Packet<?> packet : observer.sent()) {
            switch (packet) {
                case ClientboundMoveEntityPacket move
                        when move.hasRotation() && move.getEntity(helper.getLevel()) == jeep ->
                        pitches.add(move.getXRot());
                case ClientboundEntityPositionSyncPacket sync when sync.id() == jeep.getId() ->
                        pitches.add(sync.values().xRot());
                case ClientboundEntityEventPacket event
                        when event.getEntity(helper.getLevel()) == jeep ->
                        events.add(event.getEventId());
                case ClientboundSetEntityDataPacket data when data.id() == jeep.getId() ->
                        sawAirBit |=
                                data.packedItems().stream()
                                        .anyMatch(item ->
                                                item.value() instanceof Integer bits
                                                        && (bits & CarModel.AIR) != 0);
                default -> {
                    // Of other entities and of the world.
                }
            }
        }
        helper.assertTrue(sawAirBit, "he never got the bit of a car in the air");
        helper.assertValueEqual(events, List.of((byte) 66), "the events of the Jeep");
        helper.assertTrue(!pitches.isEmpty(), "he never got a pitch");
        helper.assertValueEqual(pitches.getLast(), 0.0F, "the pitch at the end");
        helper.assertValueEqual(jeep.getXRot(), 0.0F, "the pitch of the Jeep");
        pitches.removeIf(pitch -> pitch == 0.0F);
        helper.assertTrue(!pitches.isEmpty(), "the Jeep was level for its whole flight");
        return pitches;
    }

    /** The server runs this car, so it tells the landing itself. */
    public static void aBadLandingOfAMockDrivenJeepSendsTheBadLandingEvent(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 1, 14, 3, 22, Blocks.STONE);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 5.5, FLOOR + 3, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.Connected observer =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(30, 1, 3));
        helper.startSequence()
                .thenWaitUntil(() -> assertSees(helper, observer, jeep))
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            observer.sent().clear();
                            jeep.car().speed = 28.0;
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(
                        35,
                        () -> {
                            List<Byte> events = new ArrayList<>();
                            for (Packet<?> packet : observer.sent()) {
                                if (packet instanceof ClientboundEntityEventPacket event
                                        && event.getEntity(helper.getLevel()) == jeep) {
                                    events.add(event.getEventId());
                                }
                            }
                            helper.assertValueEqual(
                                    events, List.of((byte) 67), "the events of the Jeep");
                        })
                .thenSucceed();
    }

    // ---- Who runs the car ----

    /**
     * A changed client moves the Jeep by 5 blocks in one tick, which its saved allowance pays, and
     * the driver gets out at once. The server measured 38.5 blocks per second, the most that it
     * believes.
     */
    public static void aJeepWithAClaimedSpeedRollsOnWithNoMoreThanItsTopSpeed(
            GameTestHelper helper) {
        pave(helper);
        VehicleEntity jeep = vehicle(helper, VehicleKind.JEEP, 20.5, FLOOR, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            driver.honestTicks(0, 1);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Vec3 at = jeep.position();
                            driver.move(at.x + 5.0, at.y, at.z, EAST, 0.0F, true);
                            helper.assertTrue(
                                    VehicleMoveCheck.lastSpeed(jeep) > 35.0,
                                    "the server measured " + VehicleMoveCheck.lastSpeed(jeep));
                            driver.player().stopRiding();
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            double speed = jeep.car().speed;
                            helper.assertTrue(
                                    speed > 30.0 && speed <= 35.0, "it rolls on at " + speed);
                        })
                .thenSucceed();
    }

    /**
     * With its left side at a wall, the wheels turned away from it and the gas held. Its tail would
     * swing into the wall, so it creeps away from it until it has room to turn.
     */
    public static void aTruckComesFreeOfAWallAndNeverJumpsToTheSide(GameTestHelper helper) {
        pave(helper);
        fill(helper, 1, 1, 6, LAST_X, 3, 6, Blocks.STONE);
        for (VehicleKind kind : VehicleKind.values()) {
            double half = kind.spec().bodyWidth() / 2.0;
            for (double speed : new double[] {0.0, 3.0, 10.0}) {
                VehicleEntity vehicle =
                        vehicle(helper, kind, 14.5, FLOOR, 7.0 + half + 0.005, EAST);
                vehicle.car().speed = speed;
                int ticks = 0;
                while (place(helper, vehicle).z < 9.0 + half) {
                    double before = vehicle.getZ();
                    float yaw = vehicle.getYRot();
                    VehicleDrive.moveCar(
                            vehicle, vehicle.car(), CarInput.ofBits(CarInput.GAS | CarInput.RIGHT));
                    vehicle.removeLatestMovementRecording();
                    if (vehicle.getYRot() == yaw) {
                        double aside = Math.abs(vehicle.getZ() - before);
                        helper.assertTrue(aside < 0.3, kind + " jumped to the side by " + aside);
                    }
                    ticks++;
                    helper.assertTrue(ticks < 40, kind + " does not come free of the wall");
                }
                vehicle.discard();
            }
        }
        helper.succeed();
    }

    // ---- Helpers ----

    /** Counts what a vehicle does in each tick of the test. */
    private static final class Watch {
        private int flights;
        private int airTicks;
        private int unheldTicks;
        private double highest;
        private boolean flew;

        Watch(GameTestHelper helper, VehicleEntity vehicle) {
            helper.onEachTick(() -> {
                boolean flies = vehicle.flag(CarModel.AIR);
                flights += flies && !flew ? 1 : 0;
                airTicks += flies ? 1 : 0;
                unheldTicks += vehicle.onGround() || vehicle.tickCount < 3 ? 0 : 1;
                highest = Math.max(highest, place(helper, vehicle).y);
                flew = flies;
            });
        }
    }

    /** Makes the floor a stone road. */
    static void pave(GameTestHelper helper) {
        fill(helper, 1, 0, 1, LAST_X, 0, 22, Blocks.STONE);
    }

    static void fill(
            GameTestHelper helper, int x, int y, int z, int toX, int toY, int toZ, Block block) {
        fill(helper, x, y, z, toX, toY, toZ, block.defaultBlockState());
    }

    static void fill(
            GameTestHelper helper,
            int x,
            int y,
            int z,
            int toX,
            int toY,
            int toZ,
            BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(x, y, z, toX, toY, toZ)) {
            helper.setBlock(pos, state);
        }
    }

    /** Lays two slabs per block of height across the arena; they climb to the east. */
    private static void slabRamp(GameTestHelper helper, int x, int height) {
        for (int step = 0; step < 2 * height; step++) {
            layer(helper, x + step, step + 1);
        }
    }

    /** Makes one row across the arena so many half blocks high. */
    private static void layer(GameTestHelper helper, int x, int halfBlocks) {
        if (halfBlocks > 1) {
            fill(helper, x, 1, 1, x, halfBlocks / 2, 22, Blocks.STONE);
        }
        if (halfBlocks % 2 == 1) {
            int y = halfBlocks / 2 + 1;
            fill(helper, x, y, 1, x, y, 22, Blocks.STONE_SLAB);
        }
    }

    /**
     * Fills a place with natural leaves from the floor up to a height, and lays logs over them.
     * Leaves with no log near them wither while the test runs.
     */
    static void tree(GameTestHelper helper, int x, int z, int toX, int toZ, int height) {
        fill(helper, x, height + 1, z, toX, height + 1, toZ, Blocks.OAK_LOG);
        fill(helper, x, 1, z, toX, height, toZ, natural());
    }

    /** Leaves that nobody has placed. */
    static BlockState natural() {
        return Blocks.OAK_LEAVES
                .defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, false)
                .setValue(LeavesBlock.DISTANCE, 1);
    }

    /** Puts a vehicle at a place inside the test. */
    static VehicleEntity vehicle(
            GameTestHelper helper, VehicleKind kind, double x, double y, double z, float yaw) {
        return VehicleTestRig.builtAt(helper, kind, helper.absoluteVec(new Vec3(x, y, z)), yaw);
    }

    /** The same with a mock driver and a speed, so the server runs the car. */
    private static VehicleEntity driven(
            GameTestHelper helper,
            VehicleKind kind,
            double x,
            double y,
            double z,
            float yaw,
            double speed) {
        VehicleEntity vehicle = vehicle(helper, kind, x, y, z, yaw);
        vehicle.car().speed = speed;
        VehicleTestRig.mockDriver(helper, vehicle);
        return vehicle;
    }

    /** Returns the place of a vehicle inside the test. */
    static Vec3 place(GameTestHelper helper, VehicleEntity vehicle) {
        return vehicle.position().subtract(helper.absoluteVec(Vec3.ZERO));
    }

    private static void assertSpeed(
            GameTestHelper helper, VehicleEntity vehicle, double expected, double tolerance) {
        double speed = vehicle.car().speed;
        helper.assertTrue(
                Math.abs(speed - expected) <= tolerance,
                "it drives " + speed + " and not " + expected);
    }

    static void assertHeight(GameTestHelper helper, VehicleEntity vehicle, double expected) {
        double y = place(helper, vehicle).y;
        helper.assertTrue(Math.abs(y - expected) < 1.0E-4, "it is at y " + y + ", not " + expected);
    }

    static void assertBlock(GameTestHelper helper, BlockPos pos, Block expected) {
        BlockState found = helper.getBlockState(pos);
        helper.assertTrue(found.is(expected), "at " + pos + " is " + found);
    }

    static void assertAir(GameTestHelper helper, BlockPos pos) {
        helper.assertTrue(
                helper.getBlockState(pos).isAir(),
                "at " + pos + " is still " + helper.getBlockState(pos));
    }

    static void assertNeverSetBack(GameTestHelper helper, VehicleTestRig.Connected driver) {
        int setBack = driver.sentPayloads(VehicleCorrectionPayload.class).size();
        helper.assertValueEqual(setBack, 0, "corrections by the server");
    }

    private static void assertSees(
            GameTestHelper helper, VehicleTestRig.Connected observer, VehicleEntity vehicle) {
        helper.assertTrue(
                observer.sent().stream()
                        .anyMatch(packet ->
                                packet instanceof ClientboundAddEntityPacket add
                                        && add.getId() == vehicle.getId()),
                "the observer does not see the vehicle yet");
    }
}
