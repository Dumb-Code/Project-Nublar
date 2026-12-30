package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.VehicleContacts;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDeck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDriverLink;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of what a vehicle does where it touches others (F4.3): it is solid, two of them
 * bump, and animals push a parked one. {@link VehicleRunOverGameTests} has the hits.
 *
 * <p>The Jeep reaches from 2.80 ahead of its place to 3.09 behind it and 1.47 to each side, the
 * truck from 1.63 ahead to 10.04 behind and 1.82 to each side. The long arena is 64 blocks from
 * west to east; the road there is stone, the ground with no loss of speed.
 */
public final class VehicleContactGameTests {
    private static final int FLOOR = 1;
    private static final int TRACK_LENGTH = 64;
    private static final double LANE = 12.5;
    private static final double NORTH_LANE = 6.5;
    private static final double SOUTH_LANE = 17.5;

    private static final float SOUTH = 0.0F;
    private static final float WEST = 90.0F;
    private static final float EAST = -90.0F;

    private static final double JEEP_NOSE = 2.80;
    private static final double JEEP_TAIL = 3.09;
    private static final double JEEP_HALF_WIDTH = 1.47;
    private static final double TRUCK_TAIL = 10.04;
    private static final double HALF_PLAYER = 0.3;

    /** The variation of the Jeep whose roof is closed. */
    private static final int SOFT_TOP = 2;

    private static final double EXACT = 1.0E-4;
    private static final double NEAR = 0.05;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    private VehicleContactGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Solid ----

    public static void aPlayerCannotWalkThroughAParkedJeep(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        VehicleEntity jeep = jeep(helper, LANE, LANE, SOUTH);
        for (float yaw : new float[] {SOUTH, 45.0F}) {
            jeep.snapTo(jeep.position(), yaw, 0.0F);
            for (double side : new double[] {1.0, -1.0}) {
                putBeside(jeep, player, 0.3, 5.0 * side, 0.0);
                for (int step = 0; step < 60; step++) {
                    walk(player, yaw, 0.0, -0.2 * side);
                    helper.assertFalse(isInside(jeep, player), "he is in the Jeep at yaw " + yaw);
                }
                double left = side * leftOf(jeep, player);
                boolean stopped =
                        yaw == SOUTH
                                ? Math.abs(left - JEEP_HALF_WIDTH - HALF_PLAYER) < 0.01
                                : left > 1.2 && left < 2.6;
                helper.assertTrue(stopped, "at yaw " + yaw + " he stands " + left + " beside it");
            }
        }
        helper.succeed();
    }

    /** The hood and the open body are 1.75 high, the deck 1.94, and the cab stands before it. */
    public static void aPlayerWalksOverTheHoodAndStandsOnTheTruckDeck(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, 5.5, LANE, SOUTH);
        VehicleEntity truck = truck(helper, 15.5, 16.5, SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        putBeside(jeep, player, 2.3, 0.4, 2.3);
        for (int step = 0; step < 25; step++) {
            player.move(MoverType.SELF, new Vec3(0.0, -0.1, -0.2));
        }
        assertNear(helper, player.getY() - jeep.getY(), 1.75, NEAR, "his height on the Jeep");
        assertNear(helper, forwardOf(jeep, player), -2.7, NEAR, "his way over the Jeep");

        putBeside(truck, player, -8.5, 0.4, 2.5);
        for (int step = 0; step < 40; step++) {
            player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.2));
        }
        assertNear(helper, player.getY() - truck.getY(), 1.94, NEAR, "his height on the deck");
        assertNear(helper, forwardOf(truck, player), -2.62, NEAR, "his place behind the cab");
        helper.succeed();
    }

    /** What is higher than the gap stays outside. */
    public static void aChickenWalksUnderTheTruckDeck(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 15.5, 16.5, SOUTH);
        Mob chicken = noAi(helper, EntityTypes.CHICKEN);
        Mob cow = noAi(helper, EntityTypes.COW);
        for (Mob animal : List.of(chicken, cow)) {
            putBeside(truck, animal, -4.2, 3.0, 0.0);
            for (int step = 0; step < 30; step++) {
                walk(animal, SOUTH, 0.0, -0.2);
            }
        }
        assertNear(helper, leftOf(truck, chicken), -3.0, NEAR, "the way of the chicken");
        helper.assertTrue(leftOf(truck, cow) > 1.8, "the cow is under the deck");
        helper.succeed();
    }

    /** The deck comes down over the chicken. It gets out, and then it cannot get in again. */
    public static void aChickenUnderTheDeckWalksOutWhenTheTruckLosesAWheel(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 15.5, 16.5, SOUTH);
        Mob chicken = noAi(helper, EntityTypes.CHICKEN);
        putBeside(truck, chicken, -4.2, 0.3, 0.0);
        helper.assertFalse(isInside(truck, chicken), "it has no room under a finished truck");
        int lastWheel = truck.spec().wheelBit(truck.spec().wheelCount() - 1);
        while (truck.hasPart(lastWheel)) {
            truck.removeLastPart();
        }
        truck.placeSections();
        helper.assertTrue(isInside(truck, chicken), "the deck did not come down");

        for (int step = 0; step < 20; step++) {
            walk(chicken, SOUTH, 0.0, 0.2);
        }
        assertNear(helper, leftOf(truck, chicken), 4.3, NEAR, "the way of the chicken");
        for (int step = 0; step < 20; step++) {
            walk(chicken, SOUTH, 0.0, -0.2);
        }
        helper.assertTrue(leftOf(truck, chicken) > 1.8, "it walked back into the truck");
        helper.succeed();
    }

    /** Two spots at which each way out runs into a part of the body that he is not in yet. */
    public static void aPlayerWhoPlacesAChassisWalksOutOfIt(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 12), 45.0F);
        while (truck.lastPart() != VehicleSpec.BODY) {
            truck.removeLastPart();
        }
        truck.placeSections();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (double behind : new double[] {1.125, 2.675}) {
            putBeside(truck, player, -behind, 0.0, 0.0);
            helper.assertTrue(isInside(truck, player), "he does not stand in the chassis");
            for (int step = 0; step < 20; step++) {
                walk(player, 45.0F, 0.0, 0.2);
            }
            helper.assertFalse(
                    isInside(truck, player), "he is caught " + behind + " blocks behind the seats");
        }
        helper.succeed();
    }

    /**
     * The truck reverses with the wheels at full lock, so a corner of the cab comes into who stands
     * against its back. He keeps his place all the same: his feet are on the deck.
     */
    public static void aPlayerBehindTheCabStaysOnTheDeckWhenTheTruckReversesInATurn(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity truck = truck(helper, 40.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, truck);
        Player guest = helper.makeMockPlayer(GameType.SURVIVAL);
        putBeside(truck, guest, -2.63, 0.0, 1.94);
        guest.setOnGround(true);
        VehicleTestRig.hold(truck, CarInput.BRAKE | CarInput.LEFT);
        boolean[] isOn = new boolean[1];
        helper.startSequence()
                .thenExecuteFor(
                        40,
                        () -> {
                            isOn[0] = ride(guest, truck, isOn[0]);
                            assertNear(
                                    helper,
                                    guest.getY() - truck.getY(),
                                    1.94,
                                    NEAR,
                                    "his height above the ground");
                        })
                .thenExecute(() -> {
                    // The truck has ticked once more, and he has not yet.
                    ride(guest, truck, isOn[0]);
                    float turn = truck.getYRot() - EAST;
                    helper.assertTrue(turn > 30.0F, "the truck turned by " + turn);
                    assertNear(helper, forwardOf(truck, guest), -2.63, NEAR, "his place");
                })
                .thenSucceed();
    }

    /** Moves a guest as his client does after the vehicle has ticked: he falls, then he rides. */
    private static boolean ride(Player guest, VehicleEntity vehicle, boolean wasOn) {
        double own = guest.getDeltaMovement().y;
        guest.move(MoverType.SELF, new Vec3(0.0, own, 0.0));
        double up = guest.onGround() ? 0.0 : own;
        guest.setDeltaMovement(0.0, (up - 0.08) * 0.98, 0.0);
        return VehicleDeck.carry(guest, vehicle, wasOn);
    }

    /** On foot such a player is a wall. In his own seat he would hold his own car for ever. */
    public static void aJeepWithARiderOfFullResistanceStillTurnsAndDrives(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 8.5, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        driver.player().getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        Vec3 start = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () ->
                                helper.assertFalse(
                                        VehicleContacts.stopsAt(jeep, driver.player()),
                                        "the rider is a wall to his own Jeep"))
                .thenExecuteFor(20, () -> driver.honestTicks(CarInput.GAS | CarInput.LEFT, 1))
                .thenExecute(() -> {
                    double way = jeep.position().distanceTo(start);
                    helper.assertTrue(way > 3.0, "it drove " + way + " blocks");
                    float turn = EAST - jeep.getYRot();
                    helper.assertTrue(turn > 20.0F, "it turned by " + turn);
                    assertSetBacks(helper, driver, 0);
                    jeep.setRider(0, null);
                    helper.assertTrue(
                            VehicleContacts.stopsAt(jeep, driver.player()),
                            "on foot he does not stop the Jeep");
                })
                .thenSucceed();
    }

    // ---- Vehicle against vehicle ----

    /** Each reaches 2.80 ahead of its place, so 5.60 is between the two places. */
    public static void twoJeepsThatMeetStopAndStayApart(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity first = jeep(helper, 14.5, LANE, EAST);
        VehicleEntity second = jeep(helper, 30.5, LANE, WEST);
        for (VehicleEntity jeep : List.of(first, second)) {
            VehicleTestRig.mockDriver(helper, jeep);
            VehicleTestRig.hold(jeep, CarInput.GAS);
            jeep.car().speed = 14.0;
        }
        Vec3[] met = new Vec3[2];
        helper.startSequence()
                .thenExecuteAfter(
                        50,
                        () -> {
                            assertNear(helper, distance(first, second), 5.60, NEAR, "the gap");
                            met[0] = first.position();
                            met[1] = second.position();
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertStays(helper, first, met[0]);
                            assertStays(helper, second, met[1]);
                        })
                .thenSucceed();
    }

    /** The own client of each driver stops his car, so the server has nothing to set back. */
    public static void twoConnectedDriversWhoMeetStopWithNoSetBack(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity first = jeep(helper, 14.5, LANE, EAST);
        VehicleEntity second = jeep(helper, 30.5, LANE, WEST);
        VehicleTestRig.Connected firstDriver = VehicleTestRig.connectedDriver(helper, first);
        VehicleTestRig.Connected secondDriver = VehicleTestRig.connectedDriver(helper, second);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            firstDriver.rollAt(28.0);
                            secondDriver.rollAt(20.0);
                        })
                .thenExecuteFor(
                        40,
                        () -> {
                            firstDriver.honestTicks(CarInput.GAS, 1);
                            secondDriver.honestTicks(CarInput.GAS, 1);
                        })
                .thenExecute(() -> {
                    assertNear(helper, distance(first, second), 5.60, NEAR, "the gap");
                    assertSetBacks(helper, firstDriver, 0);
                    assertSetBacks(helper, secondDriver, 0);
                })
                .thenSucceed();
    }

    /**
     * Neither of two cars at a slant may count the other one as something that it stands in
     * already: it would drive on through it. The corners of their models may stand 0.32 block in
     * each other. Here it is 0.08; if they stopped each other by their sections it would be 1.15.
     */
    public static void twoConnectedDriversWhoMeetAtASlantDoNotDriveIntoEachOther(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity first = jeep(helper, 12.5, LANE, EAST);
        VehicleEntity second = jeep(helper, 21.0, 6.5, 30.0F);
        VehicleTestRig.Connected firstDriver = VehicleTestRig.connectedDriver(helper, first);
        VehicleTestRig.Connected secondDriver = VehicleTestRig.connectedDriver(helper, second);
        double[] deepest = {overlap(first, second)};
        helper.assertTrue(deepest[0] < -1.0, "they are too near at the start: " + deepest[0]);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            firstDriver.rollAt(8.0);
                            secondDriver.rollAt(8.0);
                        })
                .thenExecuteFor(
                        60,
                        () -> {
                            firstDriver.honestTicks(CarInput.GAS, 1);
                            secondDriver.honestTicks(CarInput.GAS, 1);
                            deepest[0] = Math.max(deepest[0], overlap(first, second));
                            helper.assertTrue(
                                    deepest[0] < 0.35, "they are " + deepest[0] + " deep");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            deepest[0] > -0.1, "they did not touch, the gap is " + -deepest[0]);
                    assertSetBacks(helper, firstDriver, 0);
                    assertSetBacks(helper, secondDriver, 0);
                })
                .thenSucceed();
    }

    /** At 2 blocks per second the 3.7 blocks to the wall take 37 ticks. */
    public static void aDrivenJeepPushesAParkedOneSlowlyAndAWallStopsBoth(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        for (int z = 8; z <= 16; z++) {
            helper.setBlock(new BlockPos(20, FLOOR, z), Blocks.STONE);
            helper.setBlock(new BlockPos(20, FLOOR + 1, z), Blocks.STONE);
        }
        VehicleEntity driven = jeep(helper, 5.5, LANE, EAST);
        VehicleEntity parked = jeep(helper, 13.5, LANE, EAST);
        Player driver = VehicleTestRig.mockDriver(helper, driven);
        float health = driver.getHealth();
        VehicleTestRig.hold(driven, CarInput.GAS);
        Track track = new Track(helper, parked);
        helper.startSequence()
                .thenWaitUntil(() ->
                        assertNear(helper, track.x() + JEEP_NOSE, 20.0, 0.01, "the parked nose"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            track.ticksOnTheWay >= 36 && track.ticksOnTheWay <= 80,
                            "it took " + track.ticksOnTheWay + " ticks to the wall");
                    helper.assertTrue(
                            track.longestStep < 0.1 + EXACT,
                            "it went " + track.longestStep + " blocks in one tick");
                })
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertNear(helper, track.x() + JEEP_NOSE, 20.0, 0.01, "the parked one");
                            assertNear(
                                    helper,
                                    parked.getX() - driven.getX(),
                                    JEEP_NOSE + JEEP_TAIL,
                                    NEAR,
                                    "the way between the two");
                            helper.assertValueEqual(driver.getHealth(), health, "his health");
                        })
                .thenSucceed();
    }

    /**
     * The moves of the driver come five at a time, so he is up to half a block behind. The push
     * goes on all the same: 2 blocks per second are 4 blocks in 40 ticks. When he brakes it ends,
     * also with the gas still held.
     */
    public static void aDriverWhoseMovesComeLatePushesWithNoStopUntilHeBrakes(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity driven = jeep(helper, 5.5, LANE, EAST);
        Track parked = new Track(helper, jeep(helper, 12.5, LANE, EAST));
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, driven);
        double[] before = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> tell(driven, driver, CarModel.GAS))
                .thenWaitUntil(() -> {
                    driveLate(helper, driver);
                    helper.assertTrue(parked.way() > 0.0, "he does not push yet");
                })
                .thenExecute(() -> before[0] = parked.way())
                .thenExecuteFor(40, () -> driveLate(helper, driver))
                .thenExecute(() -> {
                    double way = parked.way() - before[0];
                    helper.assertTrue(way > 3.5 && way < 4.2, "it went " + way);
                    tell(driven, driver, CarModel.GAS | CarModel.BRAKING);
                    before[0] = parked.way();
                })
                .thenExecuteAfter(
                        10,
                        () ->
                                helper.assertValueEqual(
                                        parked.way(), before[0], "the way after he brakes"))
                .thenSucceed();
    }

    /** Only a push that has begun goes on over a gap. */
    public static void aParkedJeepHalfABlockAheadIsNotPushed(GameTestHelper helper) {
        VehicleEntity driven = jeep(helper, 4.5, LANE, EAST);
        Track parked = new Track(helper, jeep(helper, 5.0 + JEEP_NOSE + JEEP_TAIL, LANE, EAST));
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, driven);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> tell(driven, driver, CarModel.GAS))
                .thenExecuteAfter(
                        20, () -> helper.assertValueEqual(parked.way(), 0.0, "the way of the Jeep"))
                .thenSucceed();
    }

    private static void driveLate(GameTestHelper helper, VehicleTestRig.Connected driver) {
        if (helper.getTick() % 5 == 0) {
            driver.honestTicks(CarInput.GAS, 5);
        }
    }

    /** The driver's client tells the server what he does. */
    private static void tell(VehicleEntity vehicle, VehicleTestRig.Connected driver, int bits) {
        VehicleDriverLink.state(
                vehicle, driver.player(), bits, 0.0F, VehicleStatePayload.NO_LANDING);
    }

    /** The cow stands ahead of the parked Jeep and goes along with it, unhurt, to the side. */
    public static void aPushedJeepTakesACowAlongAndDoesNotRunItOver(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity driven = jeep(helper, 5.5, LANE, EAST);
        Track parked = new Track(helper, jeep(helper, 12.5, LANE, EAST));
        VehicleTestRig.mockDriver(helper, driven);
        VehicleTestRig.hold(driven, CarInput.GAS);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(16.5, FLOOR, LANE + 0.3));
        double start = cow.getX();
        helper.onEachTick(() ->
                helper.assertFalse(isInside(parked.vehicle, cow), "the Jeep stands over the cow"));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(parked.way() > 7.0, "the Jeep went " + parked.way()))
                .thenExecute(() -> {
                    double way = cow.getX() - start;
                    helper.assertTrue(way > 1.0, "the cow went along for " + way);
                    helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "its health");
                })
                .thenSucceed();
    }

    // ---- Animals and a parked vehicle ----

    /** Both walk east. The Jeep stands across the way, the truck with its tail to the animal. */
    public static void anAdultTriceratopsPushesAParkedJeepAndNotTheTruck(GameTestHelper helper) {
        PushScene scene = new PushScene(helper, EntityInit.TRICERATOPS.get());
        // The truck is a wall for its path, so it goes straight on with none.
        Vec3 goal = helper.absoluteVec(new Vec3(55.5, FLOOR, SOUTH_LANE));
        helper.onEachTick(() ->
                scene.atTheTruck.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 1.0));
        Vec3 truckStart = scene.truck.vehicle.position();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(scene.jeep.way() > 1.5, "the Jeep went " + scene.jeep.way());
                    helper.assertTrue(
                            gapBetween(scene.truck.vehicle, scene.atTheTruck) < 0.1,
                            "it does not stand at the truck yet");
                })
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertStays(helper, scene.truck.vehicle, truckStart);
                            helper.assertValueEqual(
                                    scene.jeep.vehicle.getYRot(), SOUTH, "the yaw of the Jeep");
                        })
                .thenSucceed();
    }

    /** Its step is 3.5 blocks, so it could climb onto both. It must stay on the ground. */
    public static void anAdultBrachiosaurusPushesBoth(GameTestHelper helper) {
        PushScene scene = new PushScene(helper, EntityInit.BRACHIOSAURUS.get());
        sendEast(helper, scene.atTheTruck, SOUTH_LANE);
        double ground = scene.atTheJeep.getY();
        helper.onEachTick(() -> {
            for (Dinosaur animal : List.of(scene.atTheJeep, scene.atTheTruck)) {
                double height = animal.getY() - ground;
                helper.assertTrue(height < 0.1, "it stands " + height + " blocks up");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(scene.jeep.way() > 1.0, "the Jeep went " + scene.jeep.way());
            helper.assertTrue(scene.truck.way() > 0.4, "the truck went " + scene.truck.way());
        });
    }

    /** 1 block per second for the Jeep and half of that for the truck. */
    public static void anAdultTyrannosaurusPushesTheTruckSlower(GameTestHelper helper) {
        PushScene scene = new PushScene(helper, EntityInit.TYRANNOSAURUS_REX.get());
        sendEast(helper, scene.atTheTruck, SOUTH_LANE);
        double[] before = new double[2];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                scene.jeep.way() > 0.0 && scene.truck.way() > 0.0,
                                "it does not push both yet"))
                .thenExecuteAfter(
                        10,
                        () -> {
                            before[0] = scene.jeep.way();
                            before[1] = scene.truck.way();
                        })
                .thenExecuteAfter(
                        60,
                        () -> {
                            double jeep = scene.jeep.way() - before[0];
                            double truck = scene.truck.way() - before[1];
                            assertNear(helper, jeep, 3.0, 0.4, "the way of the Jeep");
                            assertNear(helper, truck, 1.5, 0.3, "the way of the truck");
                        })
                .thenSucceed();
    }

    /** A quarter of a block per second. */
    public static void aCowThatWalksAgainstAParkedJeepShovesItALittle(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        Track jeep = new Track(helper, jeep(helper, 14.5, LANE, SOUTH));
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(10.5, FLOOR, LANE));
        sendEast(helper, cow, LANE);
        double[] before = new double[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(jeep.way() > 0.0, "it does not push yet"))
                .thenExecute(() -> before[0] = jeep.way())
                .thenExecuteAfter(
                        40,
                        () ->
                                assertNear(
                                        helper,
                                        jeep.way() - before[0],
                                        0.5,
                                        0.15,
                                        "the way of the Jeep"))
                .thenSucceed();
    }

    /**
     * All three stand still, but their motion says that they walk. The head of the first one is at
     * the Jeep, until that is 1.2 blocks away from its box. The second one looks the other way.
     */
    public static void aHeavyAnimalPushesWithItsHeadAndACowOnlyWithItsBody(GameTestHelper helper) {
        Track pushed = new Track(helper, jeep(helper, 14.5, 5.5, SOUTH));
        Track behind = new Track(helper, jeep(helper, 14.5, LANE, SOUTH));
        Track shoved = new Track(helper, jeep(helper, 14.5, 19.5, SOUTH));
        Mob ahead = adult(helper, EntityInit.TRICERATOPS.get(), 5.5, 5.5);
        Mob away = adult(helper, EntityInit.TRICERATOPS.get(), 5.5, LANE);
        away.setYRot(WEST);
        Mob cow = noAi(helper, EntityTypes.COW);
        cow.setYRot(EAST);
        standBefore(pushed.vehicle, ahead, 1.0);
        standBefore(behind.vehicle, away, 1.0);
        standBefore(shoved.vehicle, cow, 0.5);
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertNear(helper, pushed.way(), 0.2, 0.12, "the way with the head");
                            helper.assertValueEqual(behind.way(), 0.0, "the way of the second");
                            helper.assertValueEqual(shoved.way(), 0.0, "the way for the cow");
                            standBefore(shoved.vehicle, cow, 0.01);
                        })
                .thenExecuteAfter(
                        20, () -> helper.assertTrue(shoved.way() > 0.02, "the cow shoves nothing"))
                .thenSucceed();
    }

    /**
     * As above, but there is 1 block between the head and each Jeep, and in that block a fence, a
     * closed gate and an open one. Only through the open one the animal reaches its Jeep.
     */
    public static void aHeavyAnimalDoesNotPushAParkedJeepThroughAFence(GameTestHelper helper) {
        BlockState gate =
                Blocks.OAK_FENCE_GATE
                        .defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        List<BlockState> rows =
                List.of(
                        Blocks.OAK_FENCE.defaultBlockState(),
                        gate,
                        gate.setValue(BlockStateProperties.OPEN, true));
        double[] lanes = {5.5, LANE, 19.5};
        List<Track> jeeps = new ArrayList<>();
        for (int row = 0; row < rows.size(); row++) {
            for (int z = -3; z <= 2; z++) {
                helper.setBlock(BlockPos.containing(12, FLOOR, lanes[row] + z), rows.get(row));
            }
            VehicleEntity jeep = jeep(helper, 13.0 + JEEP_HALF_WIDTH, lanes[row], SOUTH);
            jeeps.add(new Track(helper, jeep));
            Mob animal = adult(helper, EntityInit.TRICERATOPS.get(), 5.5, lanes[row]);
            standBefore(jeep, animal, 1.0);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertValueEqual(jeeps.get(0).way(), 0.0, "behind the fence");
                            helper.assertValueEqual(jeeps.get(1).way(), 0.0, "behind the gate");
                            helper.assertTrue(
                                    jeeps.get(2).way() > 0.08,
                                    "through the open gate it went " + jeeps.get(2).way());
                        })
                .thenSucceed();
    }

    /** The way out to the east is only one block higher, so a push would bring both Jeeps to it. */
    public static void aStalledEmptyJeepIsNotPushedByAJeepOrABrachiosaurus(GameTestHelper helper) {
        WaterScene scene = new WaterScene(helper, true);
        helper.startSequence()
                .thenExecuteAfter(
                        200,
                        () -> {
                            helper.assertTrue(
                                    VehicleTerrain.isStalled(scene.beforeTheJeep.vehicle)
                                            && VehicleTerrain.isStalled(
                                                    scene.beforeTheAnimal.vehicle),
                                    "they do not stall");
                            helper.assertTrue(scene.pusher.isEngineOn(), "the pusher stalled");
                            assertNear(
                                    helper,
                                    scene.beforeTheJeep.vehicle.getX() - scene.pusher.getX(),
                                    JEEP_NOSE + JEEP_TAIL,
                                    0.1,
                                    "the way between the two Jeeps");
                            assertStays(
                                    helper,
                                    scene.beforeTheJeep.vehicle,
                                    scene.beforeTheJeep.startPlace);
                            assertStays(
                                    helper,
                                    scene.beforeTheAnimal.vehicle,
                                    scene.beforeTheAnimal.startPlace);
                        })
                .thenSucceed();
    }

    /** The same two pushes with the same water, but on a bottom that is one block higher. */
    public static void anEmptyJeepInWaterTwoDeepIsPushedAsBefore(GameTestHelper helper) {
        WaterScene scene = new WaterScene(helper, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(
                    scene.beforeTheJeep.way() > 3.0,
                    "before the other Jeep it went " + scene.beforeTheJeep.way());
            helper.assertTrue(
                    scene.beforeTheAnimal.way() > 3.0,
                    "before the animal it went " + scene.beforeTheAnimal.way());
        });
    }

    /** Puts an animal with no AI to the west of a vehicle, with the motion of a walk. */
    private static void standBefore(VehicleEntity vehicle, Mob animal, double gap) {
        animal.setPos(
                vehicle.getX() - JEEP_HALF_WIDTH - gap - animal.getBbWidth() / 2.0,
                vehicle.getY(),
                vehicle.getZ());
        animal.setDeltaMovement(0.05, 0.0, 0.0);
    }

    // ---- Scenes ----

    /**
     * Two adults of one species walk east: one at a parked Jeep, one at a parked truck. Each has a
     * lane between two walls, in which the vehicle leaves no way round it.
     */
    private static final class PushScene {
        private final Track jeep;
        private final Track truck;
        private final Dinosaur atTheJeep;
        private final Dinosaur atTheTruck;

        private PushScene(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
            VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
            for (int z : new int[] {2, 10, 14, 20}) {
                for (BlockPos pos :
                        BlockPos.betweenClosed(0, FLOOR, z, TRACK_LENGTH - 1, FLOOR + 3, z)) {
                    helper.setBlock(pos, Blocks.STONE);
                }
            }
            jeep = new Track(helper, jeep(helper, 16.5, NORTH_LANE, SOUTH));
            truck = new Track(helper, truck(helper, 25.5, SOUTH_LANE, EAST));
            atTheJeep = walker(helper, type, 16.5 - JEEP_HALF_WIDTH, NORTH_LANE);
            atTheTruck = walker(helper, type, 25.5 - TRUCK_TAIL, SOUTH_LANE);
            sendEast(helper, atTheJeep, NORTH_LANE);
        }

        /** An adult that stands 2 blocks before a place. */
        private static Dinosaur walker(
                GameTestHelper helper, EntityType<? extends Dinosaur> type, double x, double z) {
            Dinosaur animal = adult(helper, type, x, z);
            animal.setPos(
                    animal.getX() - 2.0 - animal.getBbWidth() / 2.0, animal.getY(), animal.getZ());
            animal.setNoAi(false);
            animal.removeFreeWill();
            return animal;
        }
    }

    /**
     * Two troughs from west to east with water two blocks deep. In each an empty Jeep stands: one
     * with another Jeep behind it that holds its gas, the other with its side to a Brachiosaurus
     * that keeps walking against it.
     */
    private static final class WaterScene {
        private static final double LEDGE = 2.0;

        private final VehicleEntity pusher;
        private final Track beforeTheJeep;
        private final Track beforeTheAnimal;

        /**
         * @param isDeep whether the two empty Jeeps stand in a pit that is one block deeper
         */
        private WaterScene(GameTestHelper helper, boolean isDeep) {
            VehicleTerrainGameTests.fill(helper, 8, 1, 2, 54, 3, 22, Blocks.STONE);
            for (int[] rows : new int[][] {{4, 10}, {13, 20}}) {
                VehicleTerrainGameTests.fill(helper, 10, 2, rows[0], 52, 3, rows[1], Blocks.WATER);
                if (isDeep) {
                    VehicleTerrainGameTests.fill(
                            helper, 21, 1, rows[0], 28, 1, rows[1], Blocks.WATER);
                }
            }
            double bottom = isDeep ? LEDGE - 1.0 : LEDGE;
            VehicleEntity north = jeepAt(helper, 24.5, bottom, 7.5, EAST);
            // The open body would be a step of less than a block for the Jeep on the ledge.
            north.setVariation(SOFT_TOP);
            beforeTheJeep = new Track(helper, north);
            pusher = jeepAt(helper, 16.5, LEDGE, 7.5, EAST);
            VehicleTestRig.mockDriver(helper, pusher);
            VehicleTestRig.hold(pusher, CarInput.GAS);

            VehicleEntity south = jeepAt(helper, 24.5, bottom, 17.0, SOUTH);
            beforeTheAnimal = new Track(helper, south);
            Mob animal = adult(helper, EntityInit.BRACHIOSAURUS.get(), 5.5, 17.0);
            helper.onEachTick(() -> standBefore(south, animal, 0.5));
        }

        private static VehicleEntity jeepAt(
                GameTestHelper helper, double x, double y, double z, float yaw) {
            return VehicleTerrainGameTests.vehicle(helper, VehicleKind.JEEP, x, y, z, yaw);
        }
    }

    /** Follows a vehicle to the east from the time at which it was built. */
    private static final class Track {
        private final GameTestHelper helper;
        private final VehicleEntity vehicle;
        private final Vec3 startPlace;
        private final double start;
        private double last;
        private double longestStep;
        private int ticksOnTheWay;

        private Track(GameTestHelper helper, VehicleEntity vehicle) {
            this.helper = helper;
            this.vehicle = vehicle;
            startPlace = vehicle.position();
            start = vehicle.getX();
            last = start;
            helper.onEachTick(this::watch);
        }

        private void watch() {
            longestStep = Math.max(longestStep, vehicle.getX() - last);
            last = vehicle.getX();
            ticksOnTheWay += way() > 0.0 ? 1 : 0;
        }

        private double way() {
            return vehicle.getX() - start;
        }

        /** Returns its place inside the test. */
        private double x() {
            return vehicle.getX() - helper.absoluteVec(Vec3.ZERO).x;
        }
    }

    // ---- Helpers ----

    static VehicleEntity jeep(GameTestHelper helper, double x, double z, float yaw) {
        return VehicleDriveGameTests.onRoad(helper, VehicleKind.JEEP, x, z, yaw, 0.0);
    }

    static VehicleEntity truck(GameTestHelper helper, double x, double z, float yaw) {
        return VehicleDriveGameTests.onRoad(helper, VehicleKind.TRUCK, x, z, yaw, 0.0);
    }

    /** An adult with no AI, which looks to the east. */
    static Dinosaur adult(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double x, double z) {
        Dinosaur animal = type.create(helper.getLevel(), EntitySpawnReason.EVENT);
        helper.assertTrue(animal != null, "no animal of " + type);
        Vec3 at = helper.absoluteVec(new Vec3(x, FLOOR, z));
        animal.snapTo(at.x, at.y, at.z, EAST, 0.0F);
        animal.setNoAi(true);
        animal.prepareSpawn(DefaultBase.cleanGenome(type), 1.0);
        helper.getLevel().addFreshEntity(animal);
        return animal;
    }

    static Mob noAi(GameTestHelper helper, EntityType<? extends Mob> type) {
        Mob animal = helper.spawn(type, new BlockPos(2, FLOOR, 2));
        animal.setNoAi(true);
        return animal;
    }

    /** Sends an animal along its lane to the far end, as soon as it stands. */
    private static void sendEast(GameTestHelper helper, Mob animal, double z) {
        Vec3 goal = helper.absoluteVec(new Vec3(55.5, FLOOR, z));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animal.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0),
                                "the animal finds no way"));
    }

    /** Puts an entity at a place in the frame of a vehicle. */
    static void putBeside(
            VehicleEntity vehicle, Entity entity, double forward, double left, double up) {
        entity.setPos(
                vehicle.getX() + VehicleSpec.offsetX(forward, left, vehicle.getYRot()),
                vehicle.getY() + up,
                vehicle.getZ() + VehicleSpec.offsetZ(forward, left, vehicle.getYRot()));
    }

    /** Moves an entity as on foot, by a way in the frame of a vehicle with this yaw. */
    static void walk(Entity entity, float yaw, double forward, double left) {
        entity.move(
                MoverType.SELF,
                new Vec3(
                        VehicleSpec.offsetX(forward, left, yaw),
                        0.0,
                        VehicleSpec.offsetZ(forward, left, yaw)));
    }

    private static double forwardOf(VehicleEntity vehicle, Entity entity) {
        return VehicleSpec.forwardOf(
                entity.getX() - vehicle.getX(), entity.getZ() - vehicle.getZ(), vehicle.getYRot());
    }

    private static double leftOf(VehicleEntity vehicle, Entity entity) {
        return VehicleSpec.leftOf(
                entity.getX() - vehicle.getX(), entity.getZ() - vehicle.getZ(), vehicle.getYRot());
    }

    private static double distance(Entity first, Entity second) {
        return first.position().distanceTo(second.position());
    }

    /**
     * Returns how deep the models of two vehicles stand in each other, seen from above; below 0 it
     * is the gap between them. Two boxes overlap when they do along each side of both.
     */
    private static double overlap(VehicleEntity first, VehicleEntity second) {
        double least = Double.POSITIVE_INFINITY;
        for (float yaw : new float[] {first.getYRot(), second.getYRot()}) {
            for (float side : new float[] {yaw, yaw + 90.0F}) {
                double[] one = reach(first, first, side);
                double[] other = reach(second, first, side);
                least = Math.min(least, Math.min(one[1], other[1]) - Math.max(one[0], other[0]));
            }
        }
        return least;
    }

    /** Returns from where to where a vehicle reaches along a direction, seen from another one. */
    private static double[] reach(VehicleEntity vehicle, VehicleEntity from, float direction) {
        VehicleSpec spec = vehicle.spec();
        double x = vehicle.getX() - from.getX();
        double z = vehicle.getZ() - from.getZ();
        double least = Double.POSITIVE_INFINITY;
        double most = Double.NEGATIVE_INFINITY;
        for (double forward : new double[] {spec.nose(), spec.tail()}) {
            for (double left : new double[] {-spec.bodyWidth() / 2.0, spec.bodyWidth() / 2.0}) {
                double along =
                        VehicleSpec.forwardOf(
                                x + VehicleSpec.offsetX(forward, left, vehicle.getYRot()),
                                z + VehicleSpec.offsetZ(forward, left, vehicle.getYRot()),
                                direction);
                least = Math.min(least, along);
                most = Math.max(most, along);
            }
        }
        return new double[] {least, most};
    }

    static boolean isInside(VehicleEntity vehicle, Entity entity) {
        AABB box = entity.getBoundingBox().deflate(EXACT);
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            if (vehicle.section(index).getBoundingBox().intersects(box)) {
                return true;
            }
        }
        return false;
    }

    /** Returns the way from an entity to the nearest part of the body, in blocks. */
    private static double gapBetween(VehicleEntity vehicle, Entity entity) {
        double nearest = Double.POSITIVE_INFINITY;
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            double squared =
                    vehicle.section(index).getBoundingBox().distanceToSqr(entity.getBoundingBox());
            nearest = Math.min(nearest, Math.sqrt(squared));
        }
        return nearest;
    }

    static void assertSetBacks(
            GameTestHelper helper, VehicleTestRig.Connected driver, int expected) {
        int found = driver.sentPayloads(VehicleCorrectionPayload.class).size();
        helper.assertValueEqual(found, expected, "the times that the server set him back");
    }

    private static void assertStays(GameTestHelper helper, VehicleEntity vehicle, Vec3 place) {
        double moved = vehicle.position().distanceTo(place);
        helper.assertTrue(moved < 0.01, vehicle.kind() + " moved by " + moved);
    }

    static void assertNear(
            GameTestHelper helper, double found, double expected, double tolerance, String what) {
        helper.assertTrue(
                Math.abs(found - expected) <= tolerance,
                what + " is " + found + ", not " + expected);
    }
}
