package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.TrackedWaypointManager;

/**
 * The GameTests of the riders (F4.3): where they get out, how they leave the game and come back,
 * what a closed roof stops, falls, the outside view and the dot of the parked car. {@link
 * VehicleDeckGameTests} has the players on top, the goods and the items.
 */
public final class VehicleRiderGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);
    private static final BlockPos BESIDE = new BlockPos(4, 1, 4);
    private static final int TRACK_LENGTH = 64;
    private static final float EAST = -90.0F;

    /** Chunks west of the test to the Jeep that unloads; other tests use 640 to 960. */
    private static final int FAR_CHUNKS_WEST = 1024;

    private static final double EXACT = 1.0E-3;
    private static final float FULL_HEALTH = 20.0F;

    /** The camera distance of a player with nothing that changes it. */
    private static final double OWN_VIEW = 4.0;

    private static final Identifier VIEW = Constants.modLoc("vehicle_view");

    private VehicleRiderGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Getting out ----

    /** At yaw 0 the left is the east; on the way to the east it is the north. */
    public static void theDriverGetsOutLeftAndThePassengerRightAlsoAtFullSpeed(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity parked =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 19), 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, parked);
        Player passenger = helper.makeMockPlayer(GameType.SURVIVAL);
        parked.setRider(1, passenger);
        driver.stopRiding();
        passenger.stopRiding();
        assertStandsAt(helper, driver, parked, 1.985, 0.0, -0.43);
        assertStandsAt(helper, passenger, parked, -1.985, 0.0, -0.43);

        VehicleEntity jeep =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.JEEP, 6.5, 8.5, EAST, 0.0);
        VehicleTestRig.Connected fastDriver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected fastPassenger = VehicleTestRig.connectedPlayer(helper, BESIDE);
        jeep.setRider(1, fastPassenger.player());
        helper.startSequence()
                .thenIdle(4)
                .thenExecute(() -> fastDriver.rollAt(28.0))
                .thenExecuteFor(8, () -> fastDriver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    fastDriver.player().stopRiding();
                    assertStandsAt(helper, fastDriver.player(), jeep, -0.43, 0.0, -1.985);
                })
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertTrue(
                                    jeep.car().speed > 25.0, "it rolls at " + jeep.car().speed);
                            fastPassenger.player().stopRiding();
                            assertStandsAt(helper, fastPassenger.player(), jeep, -0.43, 0.0, 1.985);
                        })
                .thenExecuteAfter(
                        8,
                        () -> {
                            // The car that rolls on past them does not hit them.
                            assertHealth(helper, fastDriver.player(), FULL_HEALTH);
                            assertHealth(helper, fastPassenger.player(), FULL_HEALTH);
                        })
                .thenSucceed();
    }

    public static void atEachYawARiderStandsClearOfTheTruck(GameTestHelper helper) {
        getOutAtEachYaw(helper, VehicleKind.TRUCK);
    }

    public static void atEachYawARiderStandsClearOfTheJeep(GameTestHelper helper) {
        getOutAtEachYaw(helper, VehicleKind.JEEP);
    }

    /** At a slant the corners of the solid boxes stand out of the model. */
    private static void getOutAtEachYaw(GameTestHelper helper, VehicleKind kind) {
        VehicleEntity vehicle = VehicleTestRig.built(helper, kind, MIDDLE, 0.0F);
        for (int yaw = 0; yaw < 360; yaw += 15) {
            vehicle.setYRot(yaw);
            vehicle.placeSections();
            for (int seat = 0; seat < vehicle.seatCount(); seat++) {
                Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
                vehicle.setRider(seat, rider);
                rider.stopRiding();
                String who = "at yaw " + yaw + " the rider of seat " + seat;
                assertClearOf(helper, rider, vehicle, who);
                helper.assertTrue(
                        rider.position().distanceTo(vehicle.position()) < 3.1,
                        who + " stands far away: " + rider.position());
            }
        }
        helper.succeed();
    }

    /** The Jeep looks to the south between two walls, so the free place is to the north. */
    public static void betweenTwoWallsARiderGetsOutBehindTheTail(GameTestHelper helper) {
        for (int z = 8; z <= 16; z++) {
            for (int y = 1; y <= 2; y++) {
                helper.setBlock(new BlockPos(10, y, z), Blocks.STONE);
                helper.setBlock(new BlockPos(14, y, z), Blocks.STONE);
            }
        }
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        driver.stopRiding();
        assertStandsAt(helper, driver, jeep, 0.0, 0.0, -3.59);
        helper.succeed();
    }

    /** The bridge is 8 blocks high and has no rail. On its left there is nothing under a rider. */
    public static void onABridgeTheDriverGetsOutOnTheSideWithGround(GameTestHelper helper) {
        fill(helper, new BlockPos(9, 8, 5), new BlockPos(12, 8, 18), Blocks.STONE);
        getsOutOnTheRight(helper, new Vec3(12.0, 9.0, 12.5));
    }

    /** The lava lies level with the ground, so nothing stands in the way of a rider. */
    public static void theDriverDoesNotGetOutIntoLava(GameTestHelper helper) {
        fill(helper, new BlockPos(3, 1, 3), new BlockPos(20, 2, 20), Blocks.STONE);
        fill(helper, new BlockPos(13, 2, 8), new BlockPos(14, 2, 16), Blocks.LAVA);
        getsOutOnTheRight(helper, new Vec3(11.5, 3.0, 12.5));
    }

    /** The bars stand in the gap between the Jeep and the place beside it. */
    public static void theDriverDoesNotGetOutThroughARowOfBars(GameTestHelper helper) {
        BlockState bars =
                Blocks.IRON_BARS
                        .defaultBlockState()
                        .setValue(BlockStateProperties.NORTH, true)
                        .setValue(BlockStateProperties.SOUTH, true);
        for (BlockPos pos :
                BlockPos.betweenClosed(new BlockPos(13, 1, 6), new BlockPos(13, 2, 18))) {
            helper.setBlock(pos, bars);
        }
        getsOutOnTheRight(helper, new Vec3(12.0, 1.0, 12.5));
    }

    /** The left of the Jeep, which is the east, is free but no good place. */
    private static void getsOutOnTheRight(GameTestHelper helper, Vec3 place) {
        VehicleEntity jeep =
                VehicleTestRig.builtAt(helper, VehicleKind.JEEP, helper.absoluteVec(place), 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertTrue(jeep.onGround(), "the Jeep does not stand");
                            driver.stopRiding();
                            assertStandsAt(helper, driver, jeep, -1.985, 0.0, -0.43);
                        })
                .thenSucceed();
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            helper.setBlock(pos, block);
        }
    }

    // ---- Leaving the game and coming back ----

    /** A real unload: the empty Jeep goes to the disk with its chunk and comes back from there. */
    public static void
            aPlayerWhoLeavesAloneLeavesOneJeepInTheSavedChunkAndNoVehicleInHisSavedPlayerData(
                    GameTestHelper helper) {
        VehicleBaseGameTests.FarVehicle far =
                new VehicleBaseGameTests.FarVehicle(helper, VehicleKind.JEEP, FAR_CHUNKS_WEST);
        ServerPlayer[] driver = new ServerPlayer[1];
        far.force(far.chunks, true);
        helper.startSequence()
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(
                                () -> VehicleBaseGameTests.assertTicking(helper, far.chunks)))
                .thenExecute(() -> {
                    far.build();
                    VehicleEntity jeep = far.vehicle();
                    driver[0] = VehicleTestRig.connectedDriver(helper, jeep).player();
                    VehicleTestGuest.leave(helper, driver[0]);
                    helper.assertFalse(
                            VehicleTestGuest.saved(helper, driver[0]).contains("RootVehicle"),
                            "a vehicle is in the player's file");
                    helper.assertFalse(jeep.isRemoved(), "the Jeep went with him");
                    helper.assertTrue(
                            jeep.getPassengers().isEmpty(), "somebody still sits in the Jeep");
                    far.force(far.chunks, false);
                })
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() ->
                                helper.assertTrue(
                                        far.vehicle().isRemoved(), "the Jeep is still loaded")))
                .thenExecute(() -> far.force(far.chunks, true))
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() -> {
                            VehicleBaseGameTests.assertTicking(helper, far.chunks);
                            helper.assertTrue(far.isBack(), "the Jeep did not come back");
                        }))
                .thenExecute(() -> {
                    try {
                        assertCameBackOnceWithTheSeatOf(helper, far.vehicle(), driver[0]);
                    } finally {
                        far.clear();
                    }
                })
                .thenSucceed();
    }

    /** Checks a Jeep that came from the disk, and lets its driver come back into it. */
    private static void assertCameBackOnceWithTheSeatOf(
            GameTestHelper helper, VehicleEntity jeep, ServerPlayer driver) {
        ServerLevel level = helper.getLevel();
        AABB room = jeep.getBoundingBox().inflate(16.0);
        helper.assertValueEqual(
                level.getEntitiesOfClass(VehicleEntity.class, room, Entity::isAlive).size(),
                1,
                "vehicles after the reload");
        helper.assertValueEqual(
                level.getEntitiesOfClass(VehicleSectionEntity.class, room, Entity::isAlive).size(),
                8,
                "sections after the reload");
        helper.assertTrue(jeep.getPassengers().isEmpty(), "somebody came back with the Jeep");
        helper.assertValueEqual(
                save(helper, jeep).getCompoundOrEmpty("Seats").getIntOr(driver.getStringUUID(), -1),
                0,
                "his seat in the Jeep from the disk");

        VehicleTestGuest back = VehicleTestGuest.comeBack(helper, driver);
        helper.assertTrue(back.getVehicle() == jeep, "he is not in the Jeep");
        helper.assertValueEqual(jeep.seatOf(back), 0, "his seat");
        VehicleTestGuest.leave(helper, back);
    }

    public static void oneOfTwoRidersLeavesAndTheJeepKeepsTheOther(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        ServerPlayer passenger = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        jeep.setRider(1, passenger);
        VehicleTestGuest.leave(helper, passenger);

        helper.assertTrue(jeep.driver() == driver, "the driver is out");
        helper.assertValueEqual(jeep.riderId(1), 0, "the rider of the empty seat");
        helper.assertFalse(jeep.isRemoved(), "the Jeep is gone");
        helper.succeed();
    }

    /** Each of them is back on his own seat, also when they come in the other order. */
    public static void twoRidersWhoLeaveInOneTickBothComeBackToTheirSeats(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        ServerPlayer passenger = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        jeep.setRider(1, passenger);
        VehicleTestGuest.leave(helper, driver);
        VehicleTestGuest.leave(helper, passenger);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            VehicleTestGuest second = VehicleTestGuest.comeBack(helper, passenger);
                            VehicleTestGuest first = VehicleTestGuest.comeBack(helper, driver);
                            helper.assertValueEqual(jeep.seatOf(first), 0, "the driver's seat");
                            helper.assertValueEqual(jeep.seatOf(second), 1, "the passenger's seat");
                        })
                .thenSucceed();
    }

    public static void aPlayerWhoComesBackSitsInHisSeat(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 30.0F);
        VehicleTestGuest passenger = VehicleTestGuest.join(helper, at(helper, BESIDE));
        jeep.setRider(1, passenger);
        VehicleTestGuest.leave(helper, passenger);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertValueEqual(jeep.riderId(1), 0, "the seat while he is out");
                            VehicleTestGuest back = VehicleTestGuest.comeBack(helper, passenger);
                            helper.assertTrue(back.getVehicle() == jeep, "he is not in the Jeep");
                            helper.assertValueEqual(jeep.seatOf(back), 1, "his seat");
                        })
                .thenSucceed();
    }

    /**
     * The Jeep of the first player loads 10 ticks after he has joined, so it finds him; that of the
     * second one after 60 ticks, so he has lost his seat and stays where he is.
     */
    public static void aJeepThatLoadsLaterSeatsHimWithinFortyTicksAndNotAfterThat(
            GameTestHelper helper) {
        VehicleEntity early =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 12), 0.0F);
        VehicleEntity late =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(18, 1, 12), 0.0F);
        ServerPlayer first = VehicleTestRig.connectedDriver(helper, early).player();
        ServerPlayer second = VehicleTestRig.connectedDriver(helper, late).player();
        VehicleTestGuest.leave(helper, first);
        VehicleTestGuest.leave(helper, second);
        CompoundTag savedEarly = save(helper, early);
        CompoundTag savedLate = save(helper, late);
        early.discard();
        late.discard();
        VehicleTestGuest[] back = new VehicleTestGuest[2];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            back[0] = VehicleTestGuest.comeBack(helper, first);
                            back[1] = VehicleTestGuest.comeBack(helper, second);
                        })
                .thenExecuteAfter(10, () -> load(helper, VehicleKind.JEEP, savedEarly))
                .thenExecuteAfter(
                        3,
                        () ->
                                helper.assertTrue(
                                        back[0].getVehicle() instanceof VehicleEntity jeep
                                                && jeep.seatOf(back[0]) == 0,
                                        "the Jeep did not find its driver"))
                .thenExecuteAfter(47, () -> load(helper, VehicleKind.JEEP, savedLate))
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertFalse(back[1].isPassenger(), "he sits in the late Jeep");
                            for (VehicleEntity jeep : vehicles(helper)) {
                                helper.assertFalse(
                                        save(helper, jeep)
                                                .getCompoundOrEmpty("Seats")
                                                .contains(second.getStringUUID()),
                                        "his old seat is still saved");
                            }
                        })
                .thenSucceed();
    }

    public static void withHisSeatTakenHeStaysBesideTheJeep(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        ServerPlayer gone = VehicleTestRig.connectedDriver(helper, jeep).player();
        VehicleTestGuest.leave(helper, gone);
        Player other = VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestGuest[] back = {VehicleTestGuest.comeBack(helper, gone)};
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertTrue(jeep.driver() == other, "the new driver is out");
                            helper.assertFalse(back[0].isPassenger(), "he sits somewhere");
                            assertStandsAt(helper, back[0], jeep, 1.985, 0.0, -0.43);
                            other.stopRiding();
                        })
                .thenExecuteAfter(
                        5,
                        () ->
                                helper.assertFalse(
                                        back[0].isPassenger(), "he got the seat after all"))
                .thenSucceed();
    }

    /**
     * A crash runs no leave event. The last save has the player in his seat, and vanilla writes the
     * place of the vehicle as his own. The second time somebody else has the seat already.
     */
    public static void aPlayerWhomACrashSavedInHisSeatSitsThereAgainOrStandsBesideTheTruck(
            GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, truck).player();
        CompoundTag savedDriver = save(helper, driver);
        CompoundTag savedTruck = save(helper, truck);
        truck.discard();
        helper.getLevel().removePlayerImmediately(driver, Entity.RemovalReason.DISCARDED);

        VehicleEntity again = load(helper, VehicleKind.TRUCK, savedTruck);
        UUID id = driver.getUUID();
        VehicleTestGuest seated = VehicleTestGuest.comeBack(helper, id, savedDriver);
        helper.assertValueEqual(again.seatOf(seated), 0, "his seat after the crash");
        again.discard();
        helper.getLevel().removePlayerImmediately(seated, Entity.RemovalReason.DISCARDED);

        VehicleEntity taken = load(helper, VehicleKind.TRUCK, savedTruck);
        VehicleTestRig.mockDriver(helper, taken);
        VehicleTestGuest outside = VehicleTestGuest.comeBack(helper, id, savedDriver);
        helper.assertFalse(outside.isPassenger(), "he sits on a seat that is taken");
        assertClearOf(helper, outside, taken, "he");
        helper.assertTrue(
                outside.position().distanceTo(taken.position()) < 3.1,
                "he stands far away: " + outside.position());
        helper.succeed();
    }

    public static void aPlayerWhoLeavesOnTheRoofStandsOnTheGround(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setVariation(2);
        jeep.placeSections();
        Vec3 onTheRoof = jeep.position().add(0.3, 2.66, -1.5);
        VehicleTestGuest guest = VehicleTestGuest.join(helper, onTheRoof);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            VehicleTestGuest.leave(helper, guest);
                            VehicleTestGuest back = VehicleTestGuest.comeBack(helper, guest);
                            assertStandsAt(helper, back, jeep, 1.985, 0.0, -1.5);
                        })
                .thenSucceed();
    }

    public static void aPlayerWhoLeavesInAJumpOnTheRoofStandsOnTheGround(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setVariation(2);
        jeep.placeSections();
        Vec3 onTheRoof = jeep.position().add(0.3, 2.66, -1.5);
        VehicleTestGuest guest = VehicleTestGuest.join(helper, onTheRoof);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            guest.walk(onTheRoof.add(0.0, 1.2, 0.0), false);
                            VehicleTestGuest.leave(helper, guest);
                            VehicleTestGuest back = VehicleTestGuest.comeBack(helper, guest);
                            assertStandsAt(helper, back, jeep, 1.985, 0.0, -1.5);
                        })
                .thenSucceed();
    }

    /** The slow Jeep drives 12 blocks per second. It waits for him, with his passenger in it. */
    public static void
            aConnectedDriverWhoLeavesTheGameAtSpeedLeavesAJeepThatStopsAtOnceAndSeatsHimAgain(
                    GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.JEEP, 8.5, 12.5, EAST, 0.0);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Player passenger = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(1, passenger);
        Vec3 start = jeep.position();
        Vec3[] stopped = new Vec3[1];
        VehicleTestGuest[] back = new VehicleTestGuest[1];
        helper.startSequence()
                .thenIdle(4)
                .thenExecute(() -> driver.rollAt(12.0))
                .thenExecuteFor(10, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    double way = jeep.position().distanceTo(start);
                    helper.assertTrue(way > 5.0, "the Jeep drove only " + way + " blocks");
                    VehicleTestGuest.leave(helper, driver.player());
                    helper.assertFalse(jeep.isRemoved(), "the Jeep went with him");
                    stopped[0] = jeep.position();
                })
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertValueEqual(jeep.car().speed, 0.0, "the speed");
                            helper.assertTrue(
                                    jeep.position().closerThan(stopped[0], EXACT),
                                    "it rolled on by " + jeep.position().subtract(stopped[0]));
                            helper.assertValueEqual(jeep.seatOf(passenger), 1, "the other seat");
                            assertHealth(helper, passenger, FULL_HEALTH);
                            back[0] = VehicleTestGuest.comeBack(helper, driver.player());
                        })
                .thenExecuteAfter(
                        5, () -> helper.assertValueEqual(jeep.seatOf(back[0]), 0, "his seat"))
                .thenSucceed();
    }

    /**
     * He dies after a second of gas, at about 12 blocks per second. From then on the server takes
     * none of his moves, and he stays on his seat for one more second. The Jeep rolls all the time
     * and does not start again when he is gone.
     */
    public static void aDriverWhoDiesAtSpeedLeavesAJeepThatRollsOnAtOnceAndComesToRest(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.JEEP, 8.5, 12.5, EAST, 0.0);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double[] at = new double[2];
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    driver.player().kill(helper.getLevel());
                    helper.assertFalse(driver.player().isAlive(), "he lives");
                    at[0] = jeep.getX();
                    at[1] = jeep.getX();
                })
                .thenIdle(1)
                .thenExecuteFor(
                        30,
                        () -> {
                            double way = jeep.getX() - at[1];
                            helper.assertTrue(
                                    way > 0.3 && way < 0.62, "it went " + way + " in one tick");
                            at[1] = jeep.getX();
                        })
                .thenExecuteAfter(
                        80,
                        () -> {
                            helper.assertTrue(jeep.driver() == null, "he is still in");
                            helper.assertValueEqual(jeep.car().speed, 0.0, "the speed at the end");
                            double way = jeep.getX() - at[0];
                            helper.assertTrue(way > 19.0 && way < 26.0, "it rolled on for " + way);
                            at[1] = jeep.getX();
                        })
                .thenExecuteAfter(
                        30, () -> helper.assertValueEqual(jeep.getX(), at[1], "its place later"))
                .thenSucceed();
    }

    // ---- The closed roof ----

    public static void aTyrannosaurusHurtsTheDriverOfBothOpenJeeps(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Mob rex = tyrannosaurus(helper);
        for (int variation : new int[] {1, 3}) {
            jeep.setVariation(variation);
            Player driver = VehicleTestRig.mockDriver(helper, jeep);
            rex.doHurtTarget(helper.getLevel(), driver);
            helper.assertTrue(
                    driver.getHealth() < FULL_HEALTH,
                    "the bite did nothing in variation " + variation);
            driver.stopRiding();
        }
        helper.succeed();
    }

    public static void aTyrannosaurusDoesNotHurtTheDriverUnderTheSoftTopOrInTheTruck(
            GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 14), 0.0F);
        jeep.setVariation(2);
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        Mob rex = tyrannosaurus(helper);
        for (VehicleEntity vehicle : List.of(jeep, truck)) {
            Player driver = VehicleTestRig.mockDriver(helper, vehicle);
            rex.doHurtTarget(helper.getLevel(), driver);
            assertHealth(helper, driver, FULL_HEALTH);
        }
        helper.succeed();
    }

    /** The same stab hurts the rider when the roof is open. */
    public static void aZombieWithASpearDoesNotHurtARiderUnderTheSoftTop(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, BESIDE);
        zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SPEAR));
        jeep.setVariation(2);
        zombie.doHurtTarget(helper.getLevel(), driver);
        assertHealth(helper, driver, FULL_HEALTH);

        jeep.setVariation(3);
        zombie.doHurtTarget(helper.getLevel(), driver);
        helper.assertTrue(driver.getHealth() < FULL_HEALTH, "the spear hurts nobody");
        helper.succeed();
    }

    public static void aRiderIsPunchedFromTheNextSeatAndNotFromOutsideTheSoftTop(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setVariation(2);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Player passenger = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(1, passenger);
        Player outside = helper.makeMockPlayer(GameType.SURVIVAL);
        ServerLevel level = helper.getLevel();
        driver.hurtServer(level, level.damageSources().playerAttack(outside), 2.0F);
        assertHealth(helper, driver, FULL_HEALTH);
        driver.hurtServer(level, level.damageSources().playerAttack(passenger), 2.0F);
        assertHealth(helper, driver, 18.0F);
        helper.succeed();
    }

    /** The arrow comes from the side, where the door is. */
    public static void aShotArrowFliesThroughTheCabAndHurtsTheRider(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, truck).player();
        ServerLevel level = helper.getLevel();
        Vec3 chest = driver.position().add(0.0, 1.0, 0.0);
        Arrow arrow =
                new Arrow(level, chest.x + 5.0, chest.y, chest.z, new ItemStack(Items.ARROW), null);
        arrow.shoot(-1.0, 0.0, 0.0, 2.0F, 0.0F);
        level.addFreshEntity(arrow);
        helper.startSequence().thenWaitUntil(() -> assertHurt(helper, driver)).thenSucceed();
    }

    /** Each of them draws a bow for a second and shoots to his own side, past his own vehicle. */
    public static void aSeatedDriverAndPassengerShootATargetOutside(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setVariation(2);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        ServerPlayer passenger = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        jeep.setRider(1, passenger);
        Mob left = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(17.5, 1.0, 12.07));
        Mob right = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(7.5, 1.0, 12.07));
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            shootAt(driver, left);
                            shootAt(passenger, right);
                        })
                .thenWaitUntil(() -> {
                    assertHurt(helper, left);
                    assertHurt(helper, right);
                })
                .thenExecute(() -> {
                    assertHealth(helper, driver, FULL_HEALTH);
                    assertHealth(helper, passenger, FULL_HEALTH);
                    helper.assertTrue(driver.getVehicle() == jeep, "the driver is out");
                })
                .thenSucceed();
    }

    public static void aRealCreeperExplosionHurtsARiderUnderTheSoftTop(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setVariation(2);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        Creeper creeper =
                helper.spawnWithNoFreeWill(EntityTypes.CREEPER, new Vec3(16.5, 1.0, 12.5));
        creeper.ignite();
        helper.startSequence()
                .thenWaitUntil(() -> assertHurt(helper, driver))
                .thenExecute(() -> helper.assertFalse(jeep.isRemoved(), "the Jeep is gone"))
                .thenSucceed();
    }

    // ---- Falls ----

    /**
     * Two Jeeps that the server runs fall down. A fall of 20 blocks on foot takes 17 half hearts,
     * three less than its blocks; the share of a half makes 8 of it.
     */
    public static void aFallOfNineBlocksHurtsNobodyAndOneOfTwentyGivesHalf(GameTestHelper helper) {
        VehicleEntity low = dropped(helper, 5.5, 9.0);
        VehicleEntity high = dropped(helper, 17.5, 20.0);
        Player lowDriver = VehicleTestRig.mockDriver(helper, low);
        Player highDriver = VehicleTestRig.mockDriver(helper, high);
        Player highPassenger = helper.makeMockPlayer(GameType.SURVIVAL);
        high.setRider(1, highPassenger);
        // A hurt player heals within 10 ticks, so each tick is looked at.
        float[] lowest = {FULL_HEALTH, FULL_HEALTH, FULL_HEALTH};
        helper.onEachTick(() -> {
            lowest[0] = Math.min(lowest[0], lowDriver.getHealth());
            lowest[1] = Math.min(lowest[1], highDriver.getHealth());
            lowest[2] = Math.min(lowest[2], highPassenger.getHealth());
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertLanded(helper, low);
                    assertLanded(helper, high);
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(lowest[0], 20.0F, "health after 9 blocks");
                            helper.assertValueEqual(lowest[1], 12.0F, "health after 20 blocks");
                            helper.assertValueEqual(lowest[2], 12.0F, "the passenger's health");
                        })
                .thenSucceed();
    }

    // ---- The outside view ----

    public static void theCameraModifierGoesWhenHeGetsOutDiesOrLogsInAgainAndAnotherModifierStays(
            GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 14), 0.0F);
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        VehicleTestGuest player = VehicleTestGuest.join(helper, at(helper, BESIDE));
        AttributeInstance distance = player.getAttribute(Attributes.CAMERA_DISTANCE);
        distance.addTransientModifier(
                new AttributeModifier(
                        Constants.modLoc("test_view"), 1.0, AttributeModifier.Operation.ADD_VALUE));

        jeep.setRider(0, player);
        assertView(helper, player, 6.8 + 1.0);
        player.stopRiding();
        assertView(helper, player, OWN_VIEW + 1.0);

        truck.setRider(0, player);
        assertView(helper, player, 13.4 + 1.0);
        VehicleTestGuest.leave(helper, player);
        assertView(helper, player, OWN_VIEW + 1.0);
        VehicleTestGuest[] back = new VehicleTestGuest[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            CompoundTag saved = VehicleTestGuest.saved(helper, player);
                            helper.assertFalse(
                                    saved.toString().contains(VIEW.toString()),
                                    "his view is in his file");
                            back[0] = VehicleTestGuest.comeBack(helper, player);
                            assertView(helper, back[0], 13.4);
                            back[0].setHealth(0.0F);
                        })
                .thenExecuteAfter(3, () -> assertView(helper, back[0], OWN_VIEW))
                .thenSucceed();
    }

    // ---- The dot of the parked car ----

    public static void gettingOutSendsOneWaypointToThatPlayerOnly(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setDye(new MachineDye(DyeColor.RED, null));
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected other = VehicleTestRig.connectedPlayer(helper, BESIDE);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertValueEqual(
                                    bar(driver.sent()).added(jeep), 0, "dots while he drives");
                            driver.player().stopRiding();
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            Bar bar = bar(driver.sent());
                            helper.assertValueEqual(bar.added(jeep), 1, "dots for him");
                            helper.assertValueEqual(
                                    bar.shown(jeep).map(dot -> dot.icon().color),
                                    Optional.of(Optional.of(0xB0_2E26)),
                                    "the colour of the dot, that of the red dye");
                            helper.assertValueEqual(
                                    bar(other.sent()).added(jeep), 0, "dots for another player");
                            jeep.snapTo(jeep.getX() + 3.0, jeep.getY(), jeep.getZ(), 0.0F, 0.0F);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            Bar bar = bar(driver.sent());
                            helper.assertValueEqual(bar.moved(jeep), 1, "moves of the dot");
                            helper.assertValueEqual(bar.added(jeep), 1, "dots for him at the end");
                        })
                .thenSucceed();
    }

    public static void gettingInRemovesTheWaypoint(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected owner = VehicleTestRig.connectedDriver(helper, jeep);
        owner.player().stopRiding();
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertDot(helper, owner.sent(), jeep, true);
                            VehicleTestRig.mockDriver(helper, jeep);
                        })
                .thenExecuteAfter(3, () -> assertDot(helper, owner.sent(), jeep, false))
                .thenSucceed();
    }

    /** It is saved with the Jeep whose dot it is, so it is there again after a login. */
    public static void theDotComesBackWithItsOwnerAndGoesWithAPartOrTheJeep(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestGuest owner = VehicleTestGuest.join(helper, at(helper, BESIDE));
        jeep.setRider(0, owner);
        owner.stopRiding();
        VehicleTestGuest[] back = new VehicleTestGuest[1];
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertDot(helper, owner.sent(), jeep, true);
                            VehicleTestGuest.leave(helper, owner);
                        })
                .thenExecuteAfter(3, () -> back[0] = VehicleTestGuest.comeBack(helper, owner))
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertFalse(back[0].isPassenger(), "he sits in the Jeep");
                            assertDot(helper, back[0].sent(), jeep, true);
                            VehicleBuildGameTests.takeDoorsOff(jeep);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            // A Jeep with no doors still drives, so its dot stays.
                            assertDot(helper, back[0].sent(), jeep, true);
                            jeep.removeLastPart();
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertDot(helper, back[0].sent(), jeep, false);
                            jeep.completeParts();
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertDot(helper, back[0].sent(), jeep, true);
                            jeep.discard();
                            assertDot(helper, back[0].sent(), jeep, false);
                        })
                .thenSucceed();
    }

    // ---- Helpers ----

    private static Vec3 at(GameTestHelper helper, BlockPos relative) {
        return helper.absoluteVec(Vec3.atBottomCenterOf(relative));
    }

    /** Checks where somebody stands, seen from the place of the vehicle. */
    static void assertStandsAt(
            GameTestHelper helper,
            Entity who,
            VehicleEntity vehicle,
            double x,
            double y,
            double z) {
        Vec3 found = who.position().subtract(vehicle.position());
        helper.assertTrue(
                found.closerThan(new Vec3(x, y, z), EXACT),
                "he stands at " + found + " from the vehicle, not at " + new Vec3(x, y, z));
        helper.assertTrue(helper.getLevel().noCollision(who), "he stands in something");
        assertClearOf(helper, who, vehicle, "he");
    }

    /**
     * Checks that no part of the solid body is where somebody stands. {@code noCollision} cannot
     * tell that: the body is not solid to whoever is in it already.
     */
    static void assertClearOf(
            GameTestHelper helper, Entity who, VehicleEntity vehicle, String name) {
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            VehicleSectionEntity section = vehicle.section(index);
            helper.assertTrue(section != null, "the section " + index + " is missing");
            helper.assertFalse(
                    who.getBoundingBox().intersects(section.getBoundingBox()),
                    name + " stands in the section " + index);
        }
    }

    static void assertHealth(GameTestHelper helper, LivingEntity who, float expected) {
        helper.assertValueEqual(
                who.getHealth(), expected, "the health of " + who.getPlainTextName());
    }

    private static void assertHurt(GameTestHelper helper, LivingEntity who) {
        helper.assertTrue(
                who.getHealth() < who.getMaxHealth(), who.getPlainTextName() + " is not hurt");
    }

    private static void assertView(GameTestHelper helper, Player player, double expected) {
        double found = player.getAttributeValue(Attributes.CAMERA_DISTANCE);
        helper.assertTrue(
                Math.abs(found - expected) < EXACT,
                "the outside view is " + found + " blocks away, not " + expected);
    }

    /** An adult with no will of its own. */
    private static Mob tyrannosaurus(GameTestHelper helper) {
        Mob rex =
                helper.spawn(
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(12, 1, 20),
                        EntitySpawnReason.COMMAND);
        rex.setNoAi(true);
        return rex;
    }

    private static void shootAt(ServerPlayer shooter, Entity target) {
        ItemStack bow = new ItemStack(Items.BOW);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW));
        Vec3 aim = target.position().add(0.0, 0.9, 0.0).subtract(shooter.getEyePosition());
        shooter.setYRot((float) Math.toDegrees(Math.atan2(-aim.x, aim.z)));
        shooter.setXRot((float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance())));
        shooter.startUsingItem(InteractionHand.MAIN_HAND);
        int fullyDrawn = bow.getUseDuration(shooter) - 20;
        bow.releaseUsing(shooter.level(), shooter, fullyDrawn);
        shooter.stopUsingItem();
    }

    private static VehicleEntity dropped(GameTestHelper helper, double x, double blocks) {
        return VehicleTestRig.builtAt(
                helper,
                VehicleKind.JEEP,
                helper.absoluteVec(new Vec3(x, 1.0 + blocks, 12.5)),
                0.0F);
    }

    private static void assertLanded(GameTestHelper helper, VehicleEntity jeep) {
        double height = helper.relativeVec(jeep.position()).y - 1.0;
        helper.assertTrue(jeep.onGround() && height < EXACT, "it is still at " + height);
    }

    private static List<VehicleEntity> vehicles(GameTestHelper helper) {
        return helper.getLevel()
                .getEntitiesOfClass(VehicleEntity.class, helper.getBounds(), Entity::isAlive);
    }

    static CompoundTag save(GameTestHelper helper, Entity entity) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
    }

    /** Puts a saved vehicle into the level at its saved place, as the load of its chunk does. */
    static VehicleEntity load(GameTestHelper helper, VehicleKind kind, CompoundTag saved) {
        ServerLevel level = helper.getLevel();
        VehicleEntity vehicle = kind.entityType().create(level, EntitySpawnReason.LOAD);
        helper.assertTrue(vehicle != null, "no vehicle was made");
        vehicle.load(
                TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertTrue(level.addFreshEntity(vehicle), "it did not come into the level");
        vehicle.ensureSections();
        return vehicle;
    }

    static void assertDot(
            GameTestHelper helper, List<Packet<?>> sent, VehicleEntity vehicle, boolean expected) {
        helper.assertValueEqual(
                bar(sent).shown(vehicle).isPresent(), expected, "whether he has the dot");
    }

    /** Returns the locator bar of a client that got these packets. */
    private static Bar bar(List<Packet<?>> sent) {
        Bar bar = new Bar();
        for (Packet<?> packet : List.copyOf(sent)) {
            if (packet instanceof ClientboundTrackedWaypointPacket waypoint) {
                waypoint.apply(bar);
            }
        }
        return bar;
    }

    /** The dots of one client. Vanilla sends dots too, for the other players near him. */
    private static final class Bar implements TrackedWaypointManager {
        private final Map<UUID, TrackedWaypoint> shown = new HashMap<>();
        private final Map<UUID, Integer> added = new HashMap<>();
        private final Map<UUID, Integer> moved = new HashMap<>();

        @Override
        public void trackWaypoint(TrackedWaypoint waypoint) {
            waypoint.id()
                    .ifLeft(id -> {
                        shown.put(id, waypoint);
                        added.merge(id, 1, Integer::sum);
                    });
        }

        @Override
        public void updateWaypoint(TrackedWaypoint waypoint) {
            waypoint.id().ifLeft(id -> moved.merge(id, 1, Integer::sum));
        }

        @Override
        public void untrackWaypoint(TrackedWaypoint waypoint) {
            waypoint.id().ifLeft(shown::remove);
        }

        Optional<TrackedWaypoint> shown(VehicleEntity vehicle) {
            return Optional.ofNullable(shown.get(vehicle.getUUID()));
        }

        int added(VehicleEntity vehicle) {
            return added.getOrDefault(vehicle.getUUID(), 0);
        }

        int moved(VehicleEntity vehicle) {
            return moved.getOrDefault(vehicle.getUUID(), 0);
        }
    }
}
