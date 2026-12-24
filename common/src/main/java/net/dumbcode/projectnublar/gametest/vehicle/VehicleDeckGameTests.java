package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.entity.vehicle.TruckEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDeck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of what is on a vehicle (F4.3): players on the truck's deck and on a roof, the
 * goods, and the items that a rider picks up.
 *
 * <p>No GameTest has a client. {@link VehicleTestWalker} moves a mock player as his client would,
 * with the same {@link VehicleDeck#carry} that {@code DeckRide} calls; a {@link VehicleTestGuest}
 * on the deck sends the moves of a client that sees the truck some ticks late.
 */
public final class VehicleDeckGameTests {
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);
    private static final BlockPos BESIDE = new BlockPos(4, 1, 4);
    private static final int TRACK_LENGTH = 64;
    private static final float EAST = -90.0F;
    private static final double LANE = 12.5;
    private static final double EXACT = 1.0E-3;

    /** Whoever rides along is right within this, in blocks. */
    private static final double NEAR = 0.02;

    /** A place for a truck that a test moves by hand: above every block, on the circle. */
    private static final Vec3 HIGH_UP = new Vec3(12.0, 20.0, 18.0);

    /** The radius of the circle on which such a truck stays over its arena, in blocks. */
    private static final double CIRCLE = 6.0;

    /** The climb of a ramp of 16 degrees in one block. */
    private static final double RAMP = 0.2867;

    /** The length of a jump on a level road. */
    private static final int JUMP_TICKS = 12;

    /** The tops of the solid body above the ground: the deck, the cab and the closed soft top. */
    private static final double DECK = 1.94;

    private static final double CAB = 3.81;
    private static final double SOFT_TOP = 2.66;

    /** How late a client sees the truck and the server gets his answer, in ticks. */
    private static final int LATE_TICKS = 5;

    private VehicleDeckGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Riding along on the deck and on a roof ----

    /** The truck drives at 10 blocks per second; one stands behind the cab, one at the tail. */
    public static void twoConnectedPlayersStayOnTheDeckOfAMovingTruckAndAreNotCountedAsFlying(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        rideLate(helper, 84, 39.0);
    }

    /** The truck climbs one block in one tick, while they are still some blocks behind it. */
    public static void deckRidersWhoSeeTheTruckLateAreNotSetBackWhenItClimbs(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        for (BlockPos pos :
                BlockPos.betweenClosed(new BlockPos(28, 1, 6), new BlockPos(62, 1, 18))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        rideLate(helper, 60, 20.0);
    }

    private static void rideLate(GameTestHelper helper, int ticks, double leastWay) {
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.TRUCK, 14.5, LANE, EAST, 0.0);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        List<Vec3> places = List.of(new Vec3(-4.2, DECK, 0.8), new Vec3(-9.0, DECK, -0.6));
        List<VehicleTestGuest> riders = new ArrayList<>();
        for (Vec3 place : places) {
            riders.add(VehicleTestGuest.join(helper, on(truck, place)));
        }
        Deque<List<Vec3>> late = new ArrayDeque<>();
        double startX = truck.getX();
        int[] resets = new int[riders.size()];
        helper.startSequence()
                .thenExecuteAfter(
                        4,
                        () -> {
                            driver.rollAt(10.0);
                            for (int i = 0; i < riders.size(); i++) {
                                resets[i] = riders.get(i).flightResets();
                                riders.get(i).sent().clear();
                            }
                        })
                .thenExecuteFor(
                        ticks,
                        () -> {
                            driver.honestTicks(CarInput.GAS, 1);
                            late.addLast(places.stream().map(place -> on(truck, place)).toList());
                            if (late.size() > LATE_TICKS) {
                                sendMoves(helper, riders, late.removeFirst());
                            }
                        })
                .thenExecute(() -> {
                    double way = truck.getX() - startX;
                    helper.assertTrue(way > leastWay, "the truck drove only " + way + " blocks");
                    for (int i = 0; i < riders.size(); i++) {
                        int told = riders.get(i).flightResets() - resets[i];
                        helper.assertTrue(
                                told >= ticks - 2,
                                "rider " + i + " counted as flying: " + told + " of " + ticks);
                        helper.assertTrue(
                                VehicleDeck.immune(truck, riders.get(i)),
                                "the truck hits rider " + i + " on its deck");
                        helper.assertValueEqual(
                                riders.get(i).getHealth(), 20.0F, "the health of rider " + i);
                    }
                })
                .thenSucceed();
    }

    private static void sendMoves(
            GameTestHelper helper, List<VehicleTestGuest> riders, List<Vec3> places) {
        for (int i = 0; i < riders.size(); i++) {
            VehicleTestGuest rider = riders.get(i);
            rider.walk(places.get(i));
            helper.assertTrue(
                    rider.position().closerThan(places.get(i), EXACT),
                    "the server did not take the move of rider " + i + " to " + places.get(i));
            helper.assertFalse(
                    got(rider.sent(), ClientboundPlayerPositionPacket.class),
                    "the server set rider " + i + " back");
        }
    }

    /** He stands, jumps and stands again, through a curve; his view turns with the Jeep. */
    public static void aPlayerRidesOnTheSoftTopOfAMovingJeep(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.JEEP, 12.5, 19.5, EAST, 8.0);
        jeep.setVariation(2);
        jeep.placeSections();
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        List<VehicleTestWalker> walkers = inBothOrders(helper, jeep, new Vec3(-1.5, SOFT_TOP, 0.2));
        Vec3 startOfJeep = jeep.position();
        helper.onEachTick(() -> walkers.forEach(VehicleTestWalker::tick));
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            walkers.forEach(walker -> walker.assertStandsAt(-1.5, SOFT_TOP, 0.2));
                            VehicleTestRig.hold(jeep, CarInput.GAS | CarInput.LEFT);
                        })
                .thenExecuteAfter(
                        15,
                        () -> {
                            float turned = Mth.wrapDegrees(jeep.getYRot() - EAST);
                            helper.assertTrue(turned < -10.0F, "the Jeep turned by " + turned);
                            for (VehicleTestWalker walker : walkers) {
                                walker.assertStandsAt(-1.5, SOFT_TOP, 0.2);
                                float himself = walker.turned();
                                helper.assertTrue(
                                        Math.abs(himself - turned) < 0.1F,
                                        "his view turned by "
                                                + himself
                                                + ", the Jeep by "
                                                + turned);
                                walker.jump();
                            }
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            for (VehicleTestWalker walker : walkers) {
                                walker.assertStandsAt(-1.5, SOFT_TOP, 0.2);
                                helper.assertTrue(
                                        walker.highest() > SOFT_TOP + 1.2,
                                        "he jumped only to " + walker.highest());
                            }
                            double way = jeep.position().distanceTo(startOfJeep);
                            helper.assertTrue(way > 10.0, "the Jeep went only " + way);
                        })
                .thenSucceed();
    }

    /** The beam hangs 4 blocks over the road: over the cab, and in the way of one on its roof. */
    public static void aLowGateStopsADeckRiderAndTheTruckDrivesOn(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        for (BlockPos pos :
                BlockPos.betweenClosed(new BlockPos(34, 5, 8), new BlockPos(34, 7, 16))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.TRUCK, 24.5, LANE, EAST, 10.0);
        VehicleTestRig.mockDriver(helper, truck);
        VehicleTestRig.hold(truck, CarInput.GAS);
        List<VehicleTestWalker> walkers = inBothOrders(helper, truck, new Vec3(0.0, CAB, 0.0));
        helper.onEachTick(() -> walkers.forEach(VehicleTestWalker::tick));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                VehicleDriveGameTests.place(helper, truck).x > 35.5,
                                "the truck is not through the gate yet"))
                .thenExecute(() -> {
                    for (VehicleTestWalker walker : walkers) {
                        double x = helper.relativeVec(walker.player().position()).x;
                        helper.assertTrue(
                                Math.abs(x - 33.7) < EXACT,
                                "he stands at x " + x + ", not at the beam");
                        helper.assertTrue(
                                Math.abs(walker.up() - CAB) < NEAR, "he fell to " + walker.up());
                    }
                    double speed = truck.car().speed;
                    helper.assertTrue(speed > 9.5, "the truck drives on at " + speed);
                })
                .thenSucceed();
    }

    /**
     * The truck has driven on, and he comes down where its deck was some ticks ago. He falls to the
     * road: the server counts his fall and his time in the air, and the truck can hit him. Whoever
     * stands at the same place sees the truck late.
     */
    public static void whoFallsBehindADrivingTruckIsNotOnItsDeck(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.TRUCK, 14.5, LANE, EAST, 10.0);
        VehicleTestRig.mockDriver(helper, truck);
        Vec3 beside = helper.absoluteVec(Vec3.atBottomCenterOf(BESIDE));
        VehicleTestGuest falls = VehicleTestGuest.join(helper, beside);
        VehicleTestGuest stands = VehicleTestGuest.join(helper, beside);
        int[] resets = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            falls.setPos(on(truck, new Vec3(-12.0, DECK, 0.6)));
                            falls.setOnGround(false);
                            falls.fallDistance = 4.0;
                            resets[0] = falls.flightResets();
                            stands.setPos(on(truck, new Vec3(-12.0, DECK, -0.6)));
                            stands.setOnGround(true);
                            helper.assertFalse(
                                    VehicleDeck.standsOn(falls, truck), "the server has him on it");
                            helper.assertTrue(
                                    VehicleDeck.standsOn(stands, truck),
                                    "the deck was never where the two are");
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertFalse(
                                    VehicleDeck.immune(truck, falls), "the truck spares him");
                            helper.assertValueEqual(
                                    falls.flightResets(), resets[0], "words that he does not fly");
                            helper.assertTrue(
                                    falls.fallDistance >= 4.0,
                                    "his fall is only " + falls.fallDistance);
                        })
                .thenSucceed();
    }

    private static List<VehicleTestWalker> inBothOrders(
            GameTestHelper helper, VehicleEntity vehicle, Vec3 point) {
        return Stream.of(VehicleTestWalker.Order.values())
                .map(order -> new VehicleTestWalker(helper, vehicle, order, point))
                .toList();
    }

    /**
     * The truck climbs and comes down 16 degrees, and climbs a kerb of one block as a client draws
     * it, in small steps. One stands and one jumps again and again, each in both orders of ticks
     * and from each phase of a jump. The test moves the truck, high over its arena, so no engine
     * and no block has a part in it.
     */
    public static void aDeckRiderStaysOnTheDeckUpAndDownARampAndOverAKerb(GameTestHelper helper) {
        VehicleEntity truck = highUp(helper);
        double[] kerb = {0.0, 0.0, 0.0, 0.3333, 0.2222, 0.1481, 0.0988, 0.0658, 0.0439, 0.0};
        for (VehicleTestWalker.Order order : VehicleTestWalker.Order.values()) {
            for (int phase = 0; phase < JUMP_TICKS; phase++) {
                rideByHand(helper, truck, order, phase, 0.7, tick -> 0.7 * RAMP);
                rideByHand(helper, truck, order, phase, 0.7, tick -> -0.7 * RAMP);
                rideByHand(helper, truck, order, phase, 0.7, tick -> kerb[Math.min(tick, 9)]);
            }
            VehicleTestWalker flat = rideByHand(helper, truck, order, 2, 0.7, tick -> 0.0);
            helper.assertTrue(
                    Math.abs(flat.highest() - DECK - 1.252) < 0.002,
                    order + ": a jump on a level road went up to " + flat.highest());
        }
        helper.succeed();
    }

    /** At 20 blocks per second the truck goes a whole block ahead before he makes his step. */
    public static void aDeckRiderStaysOnTheTailEdgeAtFullSpeed(GameTestHelper helper) {
        VehicleEntity truck = highUp(helper);
        for (VehicleTestWalker.Order order : VehicleTestWalker.Order.values()) {
            putBack(helper, truck);
            VehicleTestWalker walker =
                    new VehicleTestWalker(helper, truck, order, new Vec3(-9.9, DECK, 0.6));
            for (int tick = 0; tick < 12; tick++) {
                walker.tick(() -> moveByHand(truck, 1.0, 0.0));
                walker.assertStandsAt(-9.9, DECK, 0.6);
            }
        }
        helper.succeed();
    }

    private static VehicleEntity highUp(GameTestHelper helper) {
        return VehicleTestRig.builtAt(helper, VehicleKind.TRUCK, helper.absoluteVec(HIGH_UP), EAST);
    }

    private static void putBack(GameTestHelper helper, VehicleEntity truck) {
        Vec3 start = helper.absoluteVec(HIGH_UP);
        truck.snapTo(start.x, start.y, start.z, EAST, 0.0F);
    }

    /** Rides once: one who stands and one who begins to jump after so many ticks. */
    private static VehicleTestWalker rideByHand(
            GameTestHelper helper,
            VehicleEntity truck,
            VehicleTestWalker.Order order,
            int phase,
            double speed,
            IntToDoubleFunction climbs) {
        VehicleTestWalker jumper = null;
        for (boolean jumps : new boolean[] {false, true}) {
            putBack(helper, truck);
            VehicleTestWalker walker =
                    new VehicleTestWalker(helper, truck, order, new Vec3(-5.0, DECK, 0.6));
            if (jumps) {
                walker.hopAfter(1 + phase);
                jumper = walker;
            }
            for (int tick = 0; tick < 1 + phase + 2 * JUMP_TICKS; tick++) {
                double climb = climbs.applyAsDouble(tick);
                walker.tick(() -> moveByHand(truck, speed, climb));
                String when = order + ", jump after " + phase + ", tick " + tick + ": ";
                helper.assertTrue(walker.isOn(), when + "the truck has left him");
                helper.assertTrue(
                        walker.up() > DECK - NEAR, when + "he is in the deck at " + walker.up());
                if (!jumps) {
                    walker.assertStandsAt(-5.0, DECK, 0.6);
                }
            }
        }
        helper.assertTrue(jumper.jumps() >= 2, "he jumped only " + jumper.jumps() + " times");
        return jumper;
    }

    /**
     * Moves a truck as the client of somebody else does in one tick. It goes round in a circle, so
     * that it stays over its arena.
     */
    private static void moveByHand(VehicleEntity truck, double way, double climb) {
        truck.setOldPosAndRot();
        float yaw = truck.getYRot() - (float) Math.toDegrees(way / CIRCLE);
        truck.setPos(
                truck.getX() + VehicleSpec.offsetX(way, 0.0, yaw),
                truck.getY() + climb,
                truck.getZ() + VehicleSpec.offsetZ(way, 0.0, yaw));
        truck.setYRot(yaw);
        truck.placeSections();
    }

    /**
     * The truck falls 11 blocks with him on its deck. His client says "in the air" all the way
     * down, as that of somebody does who ticks after the truck, and "on the ground" at the end.
     */
    public static void aDeckRiderIsNotHurtByTheWayDownOfTheTruck(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 12, 14), 0.0F);
        Vec3 place = new Vec3(-5.0, DECK, 0.8);
        VehicleTestGuest rider = VehicleTestGuest.join(helper, on(truck, place));
        double startY = truck.getY();
        double[] mostFallen = new double[1];
        helper.onEachTick(() -> {
            rider.walk(on(truck, place), false);
            mostFallen[0] = Math.max(mostFallen[0], rider.fallDistance);
        });
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                truck.onGround() && truck.getY() < startY - 10.9,
                                "the truck is still in the air"))
                .thenExecuteAfter(
                        3,
                        () -> {
                            rider.walk(on(truck, place), true);
                            helper.assertTrue(
                                    mostFallen[0] > 0.0 && mostFallen[0] < 2.0,
                                    "his fall counted " + mostFallen[0] + " blocks");
                            helper.assertValueEqual(rider.getHealth(), 20.0F, "his health");
                        })
                .thenSucceed();
    }

    /** A driver's client tells the pitch of his jump; 25 degrees are not enough. */
    public static void aTiltOfThirtyFiveDegreesThrowsADeckRiderOff(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        VehicleTestGuest rider =
                VehicleTestGuest.join(helper, on(truck, new Vec3(-5.0, DECK, 1.0)));
        helper.startSequence()
                .thenExecuteAfter(4, () -> rider.sent().clear())
                .thenExecuteFor(3, () -> flyOn(truck, driver, 25.0F))
                .thenExecute(() ->
                        helper.assertTrue(
                                newMotions(rider).isEmpty(), "a tilt of 25 degrees threw him off"))
                .thenExecuteFor(2, () -> flyOn(truck, driver, 35.0F))
                .thenExecuteAfter(
                        2,
                        () -> {
                            // The truck looks to the south and flies 6 blocks per second. He stood
                            // on its left half, which is the east. Nobody is thrown twice.
                            List<Vec3> motions = newMotions(rider);
                            helper.assertValueEqual(motions.size(), 1, "motions for his client");
                            helper.assertTrue(
                                    motions.getFirst().closerThan(new Vec3(0.45, 0.3, 0.3), EXACT),
                                    "his motion is " + motions.getFirst());
                            helper.assertTrue(
                                    VehicleDeck.immune(truck, rider), "the truck can hit him");
                        })
                .thenSucceed();
    }

    /** Returns each motion that the server has given to the client of a player. */
    private static List<Vec3> newMotions(VehicleTestGuest player) {
        List<Vec3> motions = new ArrayList<>();
        for (Packet<?> packet : player.sent()) {
            if (packet instanceof ClientboundSetEntityMotionPacket motion
                    && motion.id() == player.getId()) {
                motions.add(motion.movement());
            }
        }
        return motions;
    }

    /** Sends one tick of a slow flight: ahead, a little up, with the nose at an angle. */
    private static void flyOn(VehicleEntity truck, VehicleTestRig.Connected driver, float pitch) {
        driver.move(truck.getX(), truck.getY() + 0.1, truck.getZ() + 0.3, 0.0F, pitch, false);
    }

    // ---- Goods ----

    public static void twentySevenStacksAreThereAfterAReload(GameTestHelper helper) {
        TruckEntity truck =
                (TruckEntity) VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        for (int slot = 0; slot < 27; slot++) {
            truck.setItem(slot, new ItemStack(Items.STONE, slot + 1));
        }
        var saved = VehicleRiderGameTests.save(helper, truck);
        truck.clearContent();
        truck.discard();
        TruckEntity loaded =
                (TruckEntity) VehicleRiderGameTests.load(helper, VehicleKind.TRUCK, saved);
        helper.assertValueEqual(loaded.getContainerSize(), 27, "slots");
        for (int slot = 0; slot < 27; slot++) {
            ItemStack stack = loaded.getItem(slot);
            helper.assertTrue(
                    stack.is(Items.STONE) && stack.getCount() == slot + 1,
                    "slot " + slot + " has " + stack);
        }
        helper.succeed();
    }

    /** At the cab, at the middle and at the rear of the deck, 9 blocks behind the truck's place. */
    public static void aSneakClickAlongTheTruckOpensItsGoodsOnce(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        VehicleTestGuest player = VehicleTestGuest.join(helper, at(helper, BESIDE));
        var sequence = helper.startSequence();
        for (int section : new int[] {0, 6, 12}) {
            sequence.thenExecuteAfter(2, () -> openAt(helper, truck, player, section))
                    .thenExecuteAfter(
                            5,
                            () -> {
                                assertHasGoodsOpen(helper, player, truck);
                                player.closeContainer();
                            });
        }
        sequence.thenExecuteAfter(
                        2,
                        () -> {
                            openAt(helper, truck, player, 12);
                            player.setPos(truck.position().add(0.0, 0.0, -20.0));
                        })
                .thenExecuteAfter(
                        3,
                        () ->
                                helper.assertTrue(
                                        player.containerMenu == player.inventoryMenu,
                                        "the goods stay open ten blocks away"))
                .thenSucceed();
    }

    private static void openAt(
            GameTestHelper helper, VehicleEntity truck, VehicleTestGuest player, int index) {
        VehicleSectionEntity section = truck.section(index);
        double forward = truck.spec().sections().get(index).forward();
        player.setPos(on(truck, new Vec3(forward, 0.0, 2.6)));
        player.sent().clear();
        player.connection.handleInteract(
                new ServerboundInteractPacket(
                        section.getId(), InteractionHand.MAIN_HAND, new Vec3(1.2, 0.5, 0.0), true));
        player.setShiftKeyDown(false);
        assertHasGoodsOpen(helper, player, truck);
        long screens =
                player.sent().stream()
                        .filter(ClientboundOpenScreenPacket.class::isInstance)
                        .count();
        helper.assertValueEqual(screens, 1L, "screens after a click on section " + index);
        helper.assertFalse(player.isPassenger(), "the click has seated him");
    }

    public static void bothCabSeatsOpenTheGoods(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        for (int seat = 0; seat < 2; seat++) {
            VehicleTestGuest rider = VehicleTestGuest.join(helper, at(helper, BESIDE));
            truck.setRider(seat, rider);
            pressInventoryKey(rider);
            assertHasGoodsOpen(helper, rider, truck);
        }
        helper.succeed();
    }

    public static void aJeepIsNoCustomInventoryScreen(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, TRUCK_PLACE, 0.0F);
        helper.assertFalse(
                jeep instanceof HasCustomInventoryScreen,
                "the inventory key of a Jeep's rider asks the Jeep");
        VehicleTestGuest rider = VehicleTestGuest.join(helper, at(helper, BESIDE));
        jeep.setRider(0, rider);
        pressInventoryKey(rider);
        helper.assertTrue(
                rider.containerMenu == rider.inventoryMenu, "a screen of the Jeep opened");
        helper.succeed();
    }

    /** The hopper is the block under the seats, where the truck's own box stands. */
    public static void aHopperUnderTheCabTakesTheGoods(GameTestHelper helper) {
        BlockPos hopper = TRUCK_PLACE.below();
        helper.setBlock(hopper, Blocks.HOPPER);
        TruckEntity truck =
                (TruckEntity) VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        truck.setItem(26, new ItemStack(Items.DIAMOND));
        helper.succeedWhen(() -> {
            helper.assertContainerContainsSingle(hopper, Items.DIAMOND);
            helper.assertTrue(truck.isEmpty(), "the diamond is in both");
        });
    }

    // ---- Items ----

    /** At a slant vanilla's own reach of a rider goes as far as the nose of the truck. */
    public static void
            theDriverPicksUpAnItemAtTheSeatAndNoneAtTheExactNoseOrTailAtZeroAndAtFortyFiveDegrees(
                    GameTestHelper helper) {
        VehicleEntity straight =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(4, 1, 14), 0.0F);
        VehicleEntity slanted =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 17), 45.0F);
        List<VehicleEntity> trucks = List.of(straight, slanted);
        List<List<ItemEntity>> items = new ArrayList<>();
        for (VehicleEntity truck : trucks) {
            VehicleTestRig.connectedDriver(helper, truck);
            items.add(
                    List.of(
                            itemAt(helper, truck, 0.0, 0.69),
                            itemAt(helper, truck, 1.63, 0.0),
                            itemAt(helper, truck, -10.04, 0.0)));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            for (int i = 0; i < trucks.size(); i++) {
                                String which = " of the truck at yaw " + trucks.get(i).getYRot();
                                helper.assertTrue(
                                        items.get(i).get(0).isRemoved(),
                                        "he left the item at the seat" + which);
                                helper.assertFalse(
                                        items.get(i).get(1).isRemoved(),
                                        "he picked up the item at the nose" + which);
                                helper.assertFalse(
                                        items.get(i).get(2).isRemoved(),
                                        "he picked up the item at the tail" + which);
                            }
                        })
                .thenSucceed();
    }

    private static ItemEntity itemAt(
            GameTestHelper helper, VehicleEntity vehicle, double forward, double left) {
        Vec3 place = on(vehicle, new Vec3(forward, 0.0, left));
        ItemEntity item =
                new ItemEntity(
                        helper.getLevel(),
                        place.x,
                        place.y,
                        place.z,
                        new ItemStack(Items.DIAMOND),
                        0.0,
                        0.0,
                        0.0);
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    // ---- Helpers ----

    private static Vec3 at(GameTestHelper helper, BlockPos relative) {
        return helper.absoluteVec(Vec3.atBottomCenterOf(relative));
    }

    /**
     * Returns the place in the level of a point on a vehicle.
     *
     * @param point blocks ahead of the vehicle's place (x), above it (y) and to the left (z)
     */
    static Vec3 on(VehicleEntity vehicle, Vec3 point) {
        float yaw = vehicle.getYRot();
        return vehicle.position()
                .add(
                        VehicleSpec.offsetX(point.x, point.z, yaw),
                        point.y,
                        VehicleSpec.offsetZ(point.x, point.z, yaw));
    }

    private static boolean got(List<Packet<?>> sent, Class<?> type) {
        return sent.stream().anyMatch(type::isInstance);
    }

    private static void pressInventoryKey(ServerPlayer rider) {
        rider.connection.handlePlayerCommand(
                new ServerboundPlayerCommandPacket(
                        rider, ServerboundPlayerCommandPacket.Action.OPEN_INVENTORY));
    }

    private static void assertHasGoodsOpen(
            GameTestHelper helper, ServerPlayer player, VehicleEntity truck) {
        helper.assertTrue(
                player.containerMenu instanceof ChestMenu menu && menu.getContainer() == truck,
                "he does not see the goods, but " + player.containerMenu);
    }
}
