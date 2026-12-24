package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.vehicle.TruckEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMover;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of a vehicle that goes through a portal (F4.3, Task 20).
 *
 * <p>Three of them use lit Nether portals on both sides. The others stand their vehicle in a {@link
 * PortalExit.PortalTo}, which leads to the place that the test wants, and let it out in the End,
 * where the world is empty. Each exit is far above the ground at the coordinates of its test, so
 * each test needs an environment of its own.
 */
public final class VehiclePortalGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    /** The truck's place: its tail is 10 blocks to the north of it. */
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);

    private static final Component NO_ROOM =
            Component.translatable("message.projectnublar.vehicle.no_room");

    /** Longer than a trip takes once the world at its end is loaded. */
    private static final int TRIP_TICKS = 30;

    private static final double SAME_PLACE = 0.01;

    private VehiclePortalGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- What goes along ----

    public static void aJeepThatChangesLevelKeepsItsPartsDyeDiscAndSeats(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setVariation(2);
        MachineDye dye = new MachineDye(DyeColor.RED, DyeColor.WHITE);
        jeep.setDye(dye);
        VehicleBuildGameTests.putDiscIn(helper, jeep);
        Player driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        Player passenger = passengerOf(helper, jeep, 2);
        CompoundTag[] before = new CompoundTag[1];
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            before[0] = saved(jeep);
                            exit.send(jeep);
                        })
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(jeep)))
                .thenExecute(() -> {
                    VehicleEntity there = exit.arrived(jeep);
                    helper.assertTrue(there.isComplete(), "a part is gone");
                    helper.assertValueEqual(there.variation(), 2, "variation");
                    helper.assertValueEqual(there.dye(), dye, "dye");
                    helper.assertTrue(there.disc().is(Items.MUSIC_DISC_CAT), "the disc is gone");
                    helper.assertValueEqual(saved(there), before[0], "all that is saved");
                    assertSeats(helper, there, driver, null, passenger);
                    helper.assertTrue(
                            there.getControllingPassenger() == driver,
                            "the driver's client does not own the Jeep");
                    exit.clear();
                })
                .thenSucceed();
    }

    /** Every slot is full, so one that is lost or doubled shows. */
    public static void aTruckThatChangesLevelKeepsItsGoodsAndDropsNothing(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        TruckEntity truck =
                (TruckEntity) VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        helper.assertValueEqual(truck.getContainerSize(), 27, "slots");
        for (int slot = 0; slot < 27; slot++) {
            truck.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
        }
        Player driver = VehicleTestRig.connectedDriver(helper, truck).player();
        helper.startSequence()
                .thenExecuteAfter(3, () -> exit.send(truck))
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(truck)))
                .thenExecute(() -> {
                    TruckEntity there = (TruckEntity) exit.arrived(truck);
                    for (int slot = 0; slot < 27; slot++) {
                        ItemStack goods = there.getItem(slot);
                        helper.assertTrue(goods.is(Items.DIAMOND), "slot " + slot + ": " + goods);
                        helper.assertValueEqual(goods.getCount(), slot + 1, "slot " + slot);
                    }
                    helper.assertValueEqual(
                            count(helper.getLevel(), ItemEntity.class, helper.getBounds()),
                            0,
                            "items on the ground before the portal");
                    helper.assertValueEqual(
                            count(exit.level, ItemEntity.class, exit.area()),
                            0,
                            "items on the ground behind it");
                    helper.assertFalse(
                            truck.stillValid(driver), "the old truck still gives its goods");
                    exit.clear();
                })
                .thenSucceed();
    }

    /** All in the tick in which it comes out: no player walks through a truck that has no body. */
    public static void afterTheTripThereIsOneVehicleWithItsSections(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        List<VehicleSectionEntity> before = sectionsOf(helper, truck, 14);
        VehicleTestRig.connectedDriver(helper, truck);
        helper.startSequence()
                .thenExecuteAfter(3, () -> exit.send(truck))
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(truck)))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            count(helper.getLevel(), VehicleEntity.class, helper.getBounds()),
                            0,
                            "vehicles before the portal");
                    helper.assertTrue(
                            before.stream().allMatch(Entity::isRemoved), "an old section stayed");
                    helper.assertValueEqual(
                            count(exit.level, VehicleEntity.class, exit.area()),
                            1,
                            "vehicles behind the portal");
                    helper.assertValueEqual(
                            count(exit.level, VehicleSectionEntity.class, exit.area()),
                            14,
                            "sections behind the portal");
                    assertBody(helper, exit.arrived(truck), 14);
                    exit.clear();
                })
                .thenSucceed();
    }

    // ---- Where it comes out ----

    /** The truck reaches 1.815 blocks to each side of its place. The wall stands 0.5 from it. */
    public static void theExitPlaceIsFreeForTheWholeTruckBesideAWall(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        exit.fill(1, 0, -24, 1, 5, 23, Blocks.STONE);
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        assertComesOutAt(helper, exit, truck, new Vec3(-1.5, 0.0, 0.0), 0.0F);
    }

    /**
     * Vanilla's place is on a wall 1 block wide over nothing: the Jeep would stand there and fall
     * at the first metre. The floor starts 6 blocks beside it, and its wheels are 1.08 blocks to
     * the side.
     */
    public static void aJeepComesOutWithGroundUnderEachWheel(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.fill(0, -1, -24, 0, -1, 23, Blocks.STONE);
        exit.fill(6, -1, -24, 23, -1, 23, Blocks.STONE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        assertComesOutAt(helper, exit, jeep, new Vec3(7.0, 0.0, 0.0), 0.0F);
    }

    /** Lava has no collision, so it looks like air to the mover. The dry ground is 1 higher. */
    public static void aJeepDoesNotComeOutInLava(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        exit.fill(6, 0, -24, 23, 0, 23, Blocks.STONE);
        exit.fill(-24, 0, -24, 5, 0, 23, Blocks.LAVA);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        assertComesOutAt(helper, exit, jeep, new Vec3(7.0, 1.0, 0.0), 0.0F);
    }

    /**
     * The lake is 3 blocks deep, and a pier would carry the Jeep by its nose. The shore is under 1
     * block of water, and there it may stand.
     */
    public static void aJeepComesOutInShallowWaterAndNotOverALake(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.fill(-24, -4, -24, 23, -4, 23, Blocks.STONE);
        exit.fill(-24, -3, -24, 5, -1, 23, Blocks.WATER);
        exit.fill(0, -1, 3, 0, -1, 3, Blocks.STONE);
        exit.fill(6, -3, -24, 23, -1, 23, Blocks.STONE);
        exit.fill(6, 0, -24, 23, 0, 23, Blocks.WATER);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        assertComesOutAt(helper, exit, jeep, new Vec3(7.0, 0.0, 0.0), 0.0F);
    }

    /**
     * Under the ceiling are 2 blocks of air: enough for the hood of the open Jeep, not for a head.
     * It comes out with its seats beside the ceiling and its hood under it, turned to the west.
     */
    public static void aJeepComesOutWithRoomForTheHeadOnEachSeat(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        // So high that the Jeep cannot come out on top of it.
        exit.fill(-24, 2, -24, 5, 9, 23, Blocks.STONE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        helper.assertValueEqual(jeep.variation(), 1, "the variation with a roll bar");
        assertComesOutAt(helper, exit, jeep, new Vec3(5.5, 0.0, 0.0), 90.0F);
    }

    /**
     * The truck looks to the west, and the only free place is a trench from north to south. It
     * comes out turned, and its driver still looks 10 degrees beside its nose.
     */
    public static void aTruckComesOutTurnedWhereOnlyATurnedPlaceIsFree(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        exit.fill(-24, 0, -24, -3, 5, 23, Blocks.STONE);
        exit.fill(3, 0, -24, 23, 5, 23, Blocks.STONE);
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(7, 1, 12), 90.0F);
        assertComesOutAt(helper, exit, truck, Vec3.ZERO, 180.0F);
    }

    /**
     * The exit is in the rock under the roof of the Nether, and the top of the roof is 4 blocks
     * above it. There is room up there, but no way down. The netherrack stays there after the test:
     * nothing else looks at that place, and air would leave a hole in the roof.
     */
    public static void aJeepDoesNotComeOutOnTheRoofOfTheNether(GameTestHelper helper) {
        ChunkPos chunk = ChunkPos.containing(helper.absolutePos(MIDDLE));
        PortalExit exit = new PortalExit(helper, Level.NETHER, chunk.getBlockAt(8, 124, 8));
        exit.fill(-24, -12, -24, 23, 3, 23, Blocks.NETHERRACK);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(3, () -> exit.send(jeep))
                .thenWaitUntil(
                        () -> VehicleTestRig.patiently(() -> assertNoRoomTexts(helper, driver, 1)))
                .thenExecute(() -> {
                    helper.assertFalse(jeep.isRemoved(), "the Jeep went");
                    helper.assertTrue(
                            VehicleMover.fits(
                                    exit.level,
                                    VehicleKind.JEEP,
                                    1,
                                    null,
                                    exit.place.x,
                                    128.0,
                                    exit.place.z,
                                    0.0F),
                            "the roof has no room, so this test shows nothing");
                })
                .thenSucceed();
    }

    /** The second one must see the first, which came out some moments before in the same tick. */
    public static void twoJeepsThatGoInOneTickComeOutSideBySide(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        VehicleEntity one =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(6, 1, 12), 0.0F);
        VehicleEntity other =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(18, 1, 12), 0.0F);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            exit.send(one);
                            exit.send(other);
                        })
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(one)))
                .thenExecute(() -> {
                    VehicleEntity first = exit.arrived(one);
                    VehicleEntity second = exit.arrived(other);
                    assertApart(helper, first, second);
                    double way = first.position().distanceTo(second.position());
                    helper.assertTrue(
                            Math.abs(way - 3.0) < SAME_PLACE, "they are " + way + " apart");
                    exit.clear();
                })
                .thenSucceed();
    }

    /**
     * The posts leave 2 blocks between them and the Jeep is 2.8 wide; their tops are 9 blocks up,
     * and it looks 8 blocks up. It tries once, and again only after it has left the portal.
     */
    public static void withNoFreePlaceTheJeepStaysWithItsRiders(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        for (int x = -24; x < 24; x += 3) {
            for (int z = -24; z < 24; z += 3) {
                exit.fill(x, 0, z, x, 8, z, Blocks.STONE);
            }
        }
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Vec3 place = jeep.position();
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected passenger =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        jeep.setRider(1, passenger.player());
        helper.startSequence()
                .thenIdle(3)
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() -> {
                            exit.send(jeep);
                            assertNoRoomTexts(helper, driver, 1);
                        }))
                .thenExecuteFor(TRIP_TICKS, () -> exit.send(jeep))
                .thenExecute(() -> {
                    helper.assertFalse(jeep.isRemoved(), "the Jeep went");
                    helper.assertTrue(
                            jeep.position().closerThan(place, SAME_PLACE), "the Jeep moved");
                    assertSeats(helper, jeep, driver.player(), passenger.player(), null);
                    assertNoRoomTexts(helper, driver, 1);
                    assertNoRoomTexts(helper, passenger, 1);
                    helper.assertValueEqual(
                            count(exit.level, VehicleEntity.class, exit.area()),
                            0,
                            "vehicles behind the portal");
                })
                // It has left the portal for the 10 ticks of vanilla's cooldown.
                .thenExecuteAfter(12, () -> exit.send(jeep))
                .thenWaitUntil(
                        () -> VehicleTestRig.patiently(() -> assertNoRoomTexts(helper, driver, 2)))
                .thenExecute(() -> {
                    helper.assertFalse(jeep.isRemoved(), "the Jeep went at the second try");
                    exit.clear();
                })
                .thenSucceed();
    }

    /**
     * The other Jeep is parked at the exit and its chunk is not loaded. Its blocks come back at
     * once and the Jeep some ticks later, so the trip must wait for it.
     */
    public static void aJeepParkedAtAnUnloadedExitIsNotDrivenInto(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        exit.force(true);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleEntity[] parked = new VehicleEntity[1];
        helper.startSequence()
                .thenWaitUntil(() -> VehicleTestRig.patiently(exit::assertTicks))
                .thenExecute(() -> parked[0] = exit.park(VehicleKind.JEEP, UUID.randomUUID()))
                .thenExecuteAfter(3, () -> exit.force(false))
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() ->
                                helper.assertTrue(
                                        parked[0].isRemoved(), "the parked Jeep is loaded")))
                .thenExecute(() -> exit.send(jeep))
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(jeep)))
                .thenExecute(() -> {
                    VehicleEntity there = exit.arrived(jeep);
                    VehicleEntity back = exit.arrived(parked[0]);
                    // Both are 2.8 blocks wide. The sides are equally near, so either will do.
                    double side = there.getX() > back.getX() ? 3.0 : -3.0;
                    exit.assertAt(there, new Vec3(side, 0.0, 0.0));
                    assertApart(helper, there, back);
                    exit.clear();
                })
                .thenSucceed();
    }

    // ---- After the trip ----

    /**
     * The client loads the new world for a while and sends nothing: the Jeep stands still. Then the
     * client drives it, and the server's guard takes every move from the new place on.
     */
    public static void theDriversClientDrivesOnAfterTheTrip(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3[] way = {Vec3.ZERO};
        helper.startSequence()
                .thenExecuteAfter(3, () -> exit.send(jeep))
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrivedFor(jeep, 40)))
                .thenExecute(() -> exit.assertAt(exit.arrived(jeep), Vec3.ZERO))
                .thenExecuteFor(20, () -> way[0] = way[0].add(driver.honestTicks(CarInput.GAS, 1)))
                .thenExecute(() -> {
                    helper.assertTrue(way[0].z > 4.0, "the Jeep only drove " + way[0]);
                    helper.assertValueEqual(
                            driver.sentPayloads(VehicleCorrectionPayload.class).size(),
                            0,
                            "moves that the server set back");
                    exit.clear();
                })
                .thenSucceed();
    }

    /** As an End gateway: the vehicle stays the same one, and its speed must not go along. */
    public static void aTripInsideOneLevelStopsTheCarAndKeepsTheRider(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(6, 1, 5), 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Vec3 to = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(17, 1, 12)));
        helper.startSequence()
                .thenExecuteAfter(2, () -> VehicleTestRig.hold(jeep, CarInput.GAS))
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertTrue(jeep.car().speed > 3.0, "the Jeep does not drive");
                            VehicleTestRig.hold(jeep, 0);
                            jeep.setAsInsidePortal(
                                    new PortalExit.PortalTo(helper.getLevel(), to),
                                    jeep.blockPosition());
                        })
                .thenWaitUntil(() -> assertPlace(helper, jeep, to))
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertPlace(helper, jeep, to);
                            helper.assertValueEqual(jeep.car().speed, 0.0, "speed after the trip");
                            helper.assertTrue(jeep.driver() == driver, "the driver is out");
                            for (VehicleSectionEntity section : sectionsOf(helper, jeep, 8)) {
                                helper.assertTrue(
                                        section.position().closerThan(to, 3.5),
                                        "section " + section.index() + " stayed behind");
                            }
                        })
                .thenSucceed();
    }

    /** A command means the place that it names, also in the air; the seats still go along. */
    public static void aCommandToAnotherLevelTakesItsOwnPlaceAndKeepsTheSeats(
            GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.force(true);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        Player passenger = passengerOf(helper, jeep, 2);
        Vec3 to = exit.place.add(0.0, 7.0, 0.0);
        helper.startSequence()
                .thenWaitUntil(() -> VehicleTestRig.patiently(exit::assertTicks))
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertTrue(
                                    jeep.teleportTo(
                                            exit.level,
                                            to.x,
                                            to.y,
                                            to.z,
                                            Set.of(),
                                            0.0F,
                                            0.0F,
                                            false),
                                    "the Jeep did not go");
                            VehicleEntity there = exit.arrived(jeep);
                            assertPlace(helper, there, to);
                            assertSeats(helper, there, driver, null, passenger);
                            sectionsOf(helper, there, 8);
                            exit.clear();
                        })
                .thenSucceed();
    }

    // ---- When something goes wrong ----

    /**
     * Another mod can keep a rider from the trip. A player with no client cannot change the level,
     * so he stays behind in the same way.
     */
    public static void aRiderWhoIsLeftBehindHasHisOwnViewAndNoSeat(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        Player left = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(1, left);
        double ownView = left.getAttributeBaseValue(Attributes.CAMERA_DISTANCE);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertTrue(
                                    left.getAttributeValue(Attributes.CAMERA_DISTANCE) > ownView,
                                    "he has no outside view, so this test shows nothing");
                            exit.send(jeep);
                        })
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(jeep)))
                .thenExecute(() -> {
                    VehicleEntity there = exit.arrived(jeep);
                    assertSeats(helper, there, driver, null, null);
                    helper.assertTrue(left.getVehicle() == null, "he still rides something");
                    helper.assertValueEqual(
                            left.getAttributeValue(Attributes.CAMERA_DISTANCE),
                            ownView,
                            "how far away his outside view is");
                    String save = saved(there).toString();
                    helper.assertTrue(save.contains(driver.getStringUUID()), "no driver: " + save);
                    helper.assertFalse(save.contains(left.getStringUUID()), "his seat: " + save);
                    exit.clear();
                })
                .thenSucceed();
    }

    /** A command catches what a teleport throws, and the game goes on with the vehicle. */
    public static void aTeleportThatFailsLeavesTheSeatsWorking(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        boolean failed = false;
        try {
            jeep.teleport(
                    new TeleportTransition(
                            helper.getLevel(),
                            jeep.position(),
                            Vec3.ZERO,
                            0.0F,
                            0.0F,
                            entity -> {
                                throw new IllegalStateException("made by the test");
                            }));
        } catch (IllegalStateException expected) {
            failed = true;
        }
        helper.assertTrue(failed, "the teleport did not fail, so this test shows nothing");
        driver.stopRiding();
        helper.assertValueEqual(jeep.seatOf(driver), -1, "the seat of the driver who got out");
        VehicleTestRig.mockDriver(helper, jeep);
        helper.succeed();
    }

    /** The level would refuse a second vehicle with the same id, so the trip must not begin. */
    public static void aCopyBehindThePortalStopsTheTripWithNoText(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        exit.force(true);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenWaitUntil(() -> VehicleTestRig.patiently(exit::assertTicks))
                .thenExecute(() -> exit.park(VehicleKind.JEEP, jeep.getUUID()))
                .thenExecuteFor(TRIP_TICKS, () -> exit.send(jeep))
                .thenExecute(() -> {
                    helper.assertTrue(jeep.isOnPortalCooldown(), "the Jeep did not try");
                    helper.assertFalse(jeep.isRemoved(), "the Jeep went");
                    assertSeats(helper, jeep, driver.player(), null, null);
                    assertNoRoomTexts(helper, driver, 0);
                    exit.clear();
                })
                .thenSucceed();
    }

    /** As vanilla, the Jeep is lost then, but its solid body must not stay without it. */
    public static void aVehicleThatTheNewLevelRefusesLeavesNoBody(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        exit.force(true);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        helper.startSequence()
                .thenWaitUntil(() -> VehicleTestRig.patiently(exit::assertTicks))
                .thenExecute(() -> exit.park(VehicleKind.JEEP, jeep.getUUID()))
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertValueEqual(
                                    count(exit.level, VehicleSectionEntity.class, exit.area()),
                                    8,
                                    "sections of the parked Jeep before the teleport");
                            Vec3 to = exit.place.add(8.0, 0.0, 0.0);
                            jeep.teleportTo(
                                    exit.level, to.x, to.y, to.z, Set.of(), 0.0F, 0.0F, false);
                            helper.assertTrue(jeep.isRemoved(), "the Jeep did not go");
                            helper.assertValueEqual(
                                    count(exit.level, VehicleEntity.class, exit.area()),
                                    1,
                                    "vehicles");
                            helper.assertValueEqual(
                                    count(exit.level, VehicleSectionEntity.class, exit.area()),
                                    8,
                                    "sections");
                            exit.clear();
                        })
                .thenSucceed();
    }

    // ---- Lit portals ----

    /** The nose is 2.8 blocks ahead of the seats: it is through the portal, and nothing happens. */
    public static void aPortalInFrontOfTheNoseDoesNothingUntilTheSeatsReachIt(
            GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheNether(helper);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 10), 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(5, () -> drive(jeep, driver, 0.5))
                .thenExecuteAfter(
                        15,
                        () -> {
                            assertPlace(
                                    helper, jeep, helper.absoluteVec(new Vec3(12.5, 1.0, 13.0)));
                            helper.assertFalse(jeep.isRemoved(), "the nose took the Jeep along");
                            helper.assertTrue(
                                    jeep.portalProcess == null, "the nose is in the portal");
                        })
                .thenExecuteFor(2, () -> drive(jeep, driver, 0.5))
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(jeep)))
                .thenExecute(() -> {
                    exit.assertAt(exit.arrived(jeep), Vec3.ZERO);
                    exit.putOut();
                })
                .thenSucceed();
    }

    /** There, a rest in the other portal, out of it, back into it and home. */
    public static void aJeepThatGoesThroughAndBackIsHomeWithBothRiders(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheNether(helper);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 12), 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Player passenger = passengerOf(helper, jeep, 2);
        CompoundTag before = saved(jeep);
        VehicleEntity[] there = new VehicleEntity[1];
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(3, () -> drive(jeep, driver, 0.5))
                // It stands in the portal in which it came out, and stays there.
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrivedFor(jeep, 40)))
                .thenExecute(() -> {
                    there[0] = exit.arrived(jeep);
                    exit.assertAt(there[0], Vec3.ZERO);
                    assertSeats(helper, there[0], driver.player(), null, passenger);
                })
                .thenExecuteFor(5, () -> drive(there[0], driver, 0.5))
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() ->
                                helper.assertFalse(
                                        there[0].isOnPortalCooldown(), "it still has to wait")))
                .thenExecuteFor(
                        5,
                        () -> {
                            if (!there[0].isRemoved()) {
                                drive(there[0], driver, -0.5);
                            }
                        })
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(
                                () -> helper.assertTrue(there[0].isRemoved(), "still there")))
                .thenExecute(() -> {
                    Entity home = helper.getLevel().getEntity(jeep.getUUID());
                    if (!(home instanceof VehicleEntity back)) {
                        throw helper.assertionException(Component.literal("home came " + home));
                    }
                    assertPlace(
                            helper,
                            back,
                            helper.absoluteVec(Vec3.atBottomCenterOf(PortalExit.GATE)));
                    assertSeats(helper, back, driver.player(), null, passenger);
                    sectionsOf(helper, back, 8);
                    helper.assertValueEqual(saved(back), before, "all that is saved");
                    helper.assertValueEqual(
                            count(exit.level, VehicleEntity.class, exit.area()),
                            0,
                            "vehicles left in the Nether");
                    exit.putOut();
                })
                .thenSucceed();
    }

    /** As an empty boat. The owner of its dot on the locator bar goes along too. */
    public static void anEmptyJeepThatRollsIntoAPortalGoesThroughAndStandsThere(
            GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheNether(helper);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 10), 0.0F);
        UUID owner = UUID.randomUUID();
        setDotOwner(jeep, owner);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            jeep.car().speed = 8.0;
                            jeep.car().oldSpeed = 8.0;
                        })
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrivedFor(jeep, 40)))
                .thenExecute(() -> {
                    VehicleEntity there = exit.arrived(jeep);
                    exit.assertAt(there, Vec3.ZERO);
                    helper.assertValueEqual(
                            saved(there).read("DotOwner", UUIDUtil.CODEC).orElse(null),
                            owner,
                            "the owner of the dot");
                    exit.putOut();
                })
                .thenSucceed();
    }

    // ---- Helpers ----

    /**
     * Lets a vehicle out with a driver who looks 10 degrees beside its nose, and checks how it
     * stands there.
     *
     * @param expected its place, seen from vanilla's place
     * @param yaw its yaw
     */
    private static void assertComesOutAt(
            GameTestHelper helper,
            PortalExit exit,
            VehicleEntity vehicle,
            Vec3 expected,
            float yaw) {
        Player driver = VehicleTestRig.connectedDriver(helper, vehicle).player();
        driver.setYRot(vehicle.getYRot() + 10.0F);
        helper.startSequence()
                .thenExecuteAfter(3, () -> exit.send(vehicle))
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(vehicle)))
                .thenExecute(() -> {
                    VehicleEntity there = exit.arrived(vehicle);
                    exit.assertAt(there, expected);
                    assertAngle(helper, there.getYRot(), yaw, "the yaw of the vehicle");
                    assertAngle(helper, driver.getYRot(), yaw + 10.0F, "the driver's view");
                    assertBody(helper, there, there.spec().sections().size());
                    helper.assertFalse(driver.isInWall(), "the driver's head is in a block");
                    exit.clear();
                })
                .thenSucceed();
    }

    private static void assertAngle(
            GameTestHelper helper, float angle, float expected, String what) {
        helper.assertTrue(
                Math.abs(Mth.wrapDegrees(angle - expected)) < SAME_PLACE,
                what + " is " + angle + ", not " + expected);
    }

    /** Sends the next move of a driver's client, straight along the way to the south. */
    private static void drive(VehicleEntity vehicle, VehicleTestRig.Connected driver, double way) {
        driver.move(vehicle.getX(), vehicle.getY(), vehicle.getZ() + way, 0.0F, 0.0F, true);
    }

    private static Player passengerOf(GameTestHelper helper, VehicleEntity vehicle, int seat) {
        Player passenger = VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4)).player();
        vehicle.setRider(seat, passenger);
        helper.assertValueEqual(vehicle.seatOf(passenger), seat, "the seat of the passenger");
        return passenger;
    }

    private static void assertSeats(GameTestHelper helper, VehicleEntity vehicle, Player... seats) {
        int riders = 0;
        for (int seat = 0; seat < seats.length; seat++) {
            helper.assertTrue(
                    vehicle.rider(seat) == seats[seat],
                    "on seat " + seat + " is " + vehicle.rider(seat));
            if (seats[seat] != null) {
                riders++;
                helper.assertTrue(
                        seats[seat].level() == vehicle.level()
                                && seats[seat].position().closerThan(vehicle.position(), 3.0),
                        "the rider of seat " + seat + " is at " + seats[seat].position());
            }
        }
        helper.assertValueEqual(vehicle.getPassengers().size(), riders, "riders");
    }

    private static void assertNoRoomTexts(
            GameTestHelper helper, VehicleTestRig.Connected player, int expected) {
        long texts =
                player.sent().stream()
                        .filter(packet ->
                                packet instanceof ClientboundSystemChatPacket text
                                        && text.overlay()
                                        && text.content().equals(NO_ROOM))
                        .count();
        helper.assertValueEqual(texts, (long) expected, "texts that there is no room");
    }

    static void assertPlace(GameTestHelper helper, VehicleEntity vehicle, Vec3 expected) {
        helper.assertTrue(
                vehicle.position().closerThan(expected, SAME_PLACE),
                "the vehicle is at " + vehicle.position() + ", not at " + expected);
    }

    private static int count(ServerLevel level, Class<? extends Entity> type, AABB area) {
        return level.getEntitiesOfClass(type, area, Entity::isAlive).size();
    }

    /** Returns every section of a vehicle and checks that none is missing. */
    private static List<VehicleSectionEntity> sectionsOf(
            GameTestHelper helper, VehicleEntity vehicle, int expected) {
        List<VehicleSectionEntity> sections = new ArrayList<>();
        for (int index = 0; index < expected; index++) {
            VehicleSectionEntity section = vehicle.section(index);
            helper.assertTrue(
                    section != null && section.level() == vehicle.level(),
                    "section " + index + " is missing");
            sections.add(section);
        }
        return sections;
    }

    /** Checks that every section is there and stands where the yaw of the vehicle puts it. */
    private static void assertBody(GameTestHelper helper, VehicleEntity vehicle, int expected) {
        for (VehicleSectionEntity section : sectionsOf(helper, vehicle, expected)) {
            VehicleSpec.Section shape = vehicle.spec().sections().get(section.index());
            float yaw = vehicle.getYRot();
            double x = VehicleSpec.offsetX(shape.forward(), shape.left(), yaw);
            double z = VehicleSpec.offsetZ(shape.forward(), shape.left(), yaw);
            Vec3 way = section.position().subtract(vehicle.position());
            helper.assertTrue(
                    Math.abs(way.x - x) < SAME_PLACE && Math.abs(way.z - z) < SAME_PLACE,
                    "section " + section.index() + " is " + way + " from the vehicle");
        }
    }

    private static void assertApart(GameTestHelper helper, VehicleEntity one, VehicleEntity other) {
        for (VehicleSectionEntity mine : sectionsOf(helper, one, 8)) {
            for (VehicleSectionEntity its : sectionsOf(helper, other, 8)) {
                helper.assertFalse(
                        mine.getBoundingBox().intersects(its.getBoundingBox()),
                        "section " + mine.index() + " is in section " + its.index());
            }
        }
    }

    /**
     * Returns what a vehicle saves, without its place, its motion and the time to the next trip.
     */
    private static CompoundTag saved(VehicleEntity vehicle) {
        CompoundTag tag = save(vehicle).buildResult();
        for (String key :
                List.of(
                        Entity.TAG_POS,
                        Entity.TAG_ROTATION,
                        Entity.TAG_MOTION,
                        Entity.TAG_ON_GROUND,
                        Entity.TAG_FALL_DISTANCE,
                        Entity.TAG_PORTAL_COOLDOWN)) {
            tag.remove(key);
        }
        return tag;
    }

    private static TagValueOutput save(VehicleEntity vehicle) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, vehicle.registryAccess());
        vehicle.saveWithoutId(output);
        return output;
    }

    private static void setDotOwner(VehicleEntity vehicle, UUID owner) {
        TagValueOutput saved = save(vehicle);
        saved.store("DotOwner", UUIDUtil.CODEC, owner);
        vehicle.load(
                TagValueInput.create(
                        ProblemReporter.DISCARDING, vehicle.registryAccess(), saved.buildResult()));
    }
}
