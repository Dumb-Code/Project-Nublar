package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDeck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of the animals and the dinosaurs that ride along on a vehicle (F1.15 V19): on the
 * truck's deck, on a hood and on a roof. Nobody else rides along but the players, who have {@link
 * VehicleDeckGameTests}.
 */
public final class VehicleDeckAnimalGameTests {
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);
    private static final BlockPos BESIDE = new BlockPos(4, 1, 4);
    private static final int TRACK_LENGTH = 64;
    private static final float EAST = -90.0F;
    private static final double LANE = 12.5;
    private static final double EXACT = 1.0E-3;
    private static final double NEAR = 0.02;

    /** An animal that rides along stays within this of its place on the vehicle, in blocks. */
    private static final double RIDES_WITHIN = 0.1;

    /** The tops of the solid body above the ground: the deck, the cab and the hood of a Jeep. */
    private static final double DECK = 1.94;

    private static final double CAB = 3.81;
    private static final double HOOD = 1.75;

    private VehicleDeckAnimalGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Who rides along ----

    /**
     * A driver's client moves the truck through a turn of 90 degrees. One cow is there before the
     * truck and one after it, so one ticks before it and one after it.
     */
    public static void aCowOnTheDeckRidesAlong(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        Mob before = helper.spawnWithNoFreeWill(EntityTypes.COW, BESIDE);
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.TRUCK, 12.5, 21.0, EAST, 0.0);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        Vec3 behindTheCab = new Vec3(-4.0, DECK, 0.8);
        Vec3 atTheTail = new Vec3(-9.0, DECK, -0.6);
        stand(before, truck, behindTheCab);
        Mob after = onTop(helper, EntityTypes.COW, truck, atTheTail);
        float looks = Mth.wrapDegrees(before.getYRot() - truck.getYRot());
        helper.startSequence()
                .thenIdle(4)
                .thenExecuteFor(
                        100,
                        () -> {
                            assertRides(helper, truck, before, behindTheCab);
                            assertRides(helper, truck, after, atTheTail);
                            driver.rollAt(3.3);
                            driver.honestTicks(CarInput.LEFT, 1);
                        })
                .thenExecute(() -> {
                    float turned = Mth.wrapDegrees(truck.getYRot() - EAST);
                    helper.assertTrue(turned < -85.0F, "the truck turned by only " + turned);
                    float off = Mth.wrapDegrees(before.getYRot() - truck.getYRot() - looks);
                    helper.assertTrue(
                            Math.abs(off) < 1.0F, "the cow turned " + off + " more than the truck");
                })
                .thenSucceed();
    }

    public static void aChickenOnTheHoodOfAJeepRidesAlong(GameTestHelper helper) {
        VehicleEntity jeep = driven(helper, VehicleKind.JEEP, 12.5, LANE);
        Vec3 place = new Vec3(1.9, HOOD, 0.3);
        Mob chicken = onTop(helper, EntityTypes.CHICKEN, jeep, place);
        double start = jeep.getX();
        helper.startSequence()
                .thenExecuteFor(40, () -> assertRides(helper, jeep, chicken, place))
                .thenExecute(() -> assertWent(helper, jeep, start, 14.0))
                .thenSucceed();
    }

    /** Its yaw goes with the truck at once, faster than its own legs turn it. */
    public static void aGallimimusOnTheDeckRidesAlong(GameTestHelper helper) {
        aGallimimusTurnsWithTheTruck(helper, false);
    }

    /** It never turns its body by itself. A client works that turn out from the truck. */
    public static void aSleepingGallimimusTurnsWithTheTruck(GameTestHelper helper) {
        aGallimimusTurnsWithTheTruck(helper, true);
    }

    private static void aGallimimusTurnsWithTheTruck(GameTestHelper helper, boolean sleeps) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, 19.5);
        Vec3 place = new Vec3(-5.0, DECK, 0.0);
        Dinosaur animal = dinosaurOnTop(helper, EntityInit.GALLIMIMUS.get(), truck, place);
        animal.getEntityData().set(Dinosaur.IS_RESTING_STATE, sleeps);
        helper.startSequence()
                .thenExecuteFor(20, () -> assertRides(helper, truck, animal, place))
                .thenExecute(() -> VehicleTestRig.hold(truck, CarInput.GAS | CarInput.LEFT))
                .thenExecuteFor(20, () -> assertRides(helper, truck, animal, place))
                .thenExecute(() -> {
                    float turned = Mth.wrapDegrees(truck.getYRot() - EAST);
                    helper.assertTrue(turned < -20.0F, "the truck turned by only " + turned);
                    float yaw = sleeps ? animal.yBodyRot : animal.getYRot();
                    float off = Mth.wrapDegrees(yaw - truck.getYRot());
                    helper.assertTrue(
                            Math.abs(off) < 2.0F, "it looks " + off + " degrees off its way");
                    helper.assertValueEqual(animal.isResting(), sleeps, "whether it sleeps");
                })
                .thenSucceed();
    }

    /** It is a wall to every other vehicle. The truck climbs a block with it on its deck. */
    public static void aTriceratopsOnTheDeckDoesNotStopItsTruckAtAStep(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, LANE);
        for (BlockPos pos :
                BlockPos.betweenClosed(new BlockPos(24, 1, 6), new BlockPos(62, 1, 18))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        Vec3 place = new Vec3(-5.5, DECK, 0.0);
        Dinosaur animal = dinosaurOnTop(helper, EntityInit.TRICERATOPS.get(), truck, place);
        double startX = truck.getX();
        double startY = truck.getY();
        helper.startSequence()
                .thenExecuteFor(60, () -> assertRides(helper, truck, animal, place))
                .thenExecute(() -> {
                    assertWent(helper, truck, startX, 20.0);
                    double climb = truck.getY() - startY;
                    helper.assertTrue(
                            Math.abs(climb - 1.0) < NEAR, "the truck climbed only " + climb);
                })
                .thenSucceed();
    }

    // ---- The rules of a player on the deck hold for them ----

    /** It comes down where it has jumped off, 6 blocks further along the road. */
    public static void aCowThatJumpsOnTheDeckComesDownOnIt(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, LANE);
        Vec3 place = new Vec3(-5.0, DECK, 0.0);
        Mob cow = onTop(helper, EntityTypes.COW, truck, place);
        helper.startSequence()
                .thenExecuteAfter(5, cow::jumpFromGround)
                .thenExecuteAfter(
                        5,
                        () -> {
                            double up = cow.getY() - truck.getY();
                            helper.assertTrue(up > DECK + 0.5, "it jumped only to " + up);
                        })
                .thenExecuteAfter(15, () -> assertRides(helper, truck, cow, place))
                .thenSucceed();
    }

    /** The beam hangs 4 blocks over the road: over the cab, and in the way of a cow on its roof. */
    public static void aLowGateStopsTheCowAndTheTruckDrivesOn(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 24.5, LANE);
        for (BlockPos pos :
                BlockPos.betweenClosed(new BlockPos(34, 5, 8), new BlockPos(34, 7, 16))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        Mob cow = onTop(helper, EntityTypes.COW, truck, new Vec3(0.0, CAB, 0.0));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                VehicleDriveGameTests.place(helper, truck).x > 35.3,
                                "the truck is not through the gate yet"))
                .thenExecute(() -> {
                    double nose = helper.relativeVec(cow.position()).x + cow.getBbWidth() / 2.0;
                    helper.assertTrue(
                            Math.abs(nose - 34.0) < NEAR,
                            "its box ends at x " + nose + ", not at the beam");
                    double up = cow.getY() - truck.getY();
                    helper.assertTrue(Math.abs(up - CAB) < NEAR, "it fell to " + up);
                    double speed = truck.car().speed;
                    helper.assertTrue(speed > 7.5, "the truck drives on at " + speed);
                })
                .thenSucceed();
    }

    /** It lands beside the truck, on the side on which it stood; 25 degrees are not enough. */
    public static void aTiltOfThirtyFiveDegreesThrowsTheCowOff(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        Vec3 place = new Vec3(-5.0, DECK, 1.0);
        Mob cow = onTop(helper, EntityTypes.COW, truck, place);
        helper.startSequence()
                .thenIdle(4)
                .thenExecuteFor(3, () -> VehicleDeckGameTests.flyOn(truck, driver, 25.0F))
                .thenExecute(() -> {
                    assertRides(helper, truck, cow, place);
                    VehicleDeckGameTests.flyOn(truck, driver, 35.0F);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    cow.getDeltaMovement().y > 0.0,
                                    "its motion is " + cow.getDeltaMovement());
                            helper.assertTrue(
                                    VehicleDeck.immune(truck, cow), "the truck can hit it");
                        })
                .thenExecuteAfter(
                        15,
                        () -> {
                            double left =
                                    VehicleSpec.leftOf(
                                            cow.getX() - truck.getX(),
                                            cow.getZ() - truck.getZ(),
                                            truck.getYRot());
                            helper.assertTrue(left > 2.3, "it is only " + left + " to the left");
                        })
                .thenSucceed();
    }

    /** Two trucks side by side at the same speed. With both ways it would go twice as fast. */
    public static void aCowOverTwoTrucksGoesWithTheFirst(GameTestHelper helper) {
        VehicleEntity first = driven(helper, VehicleKind.TRUCK, 14.5, 8.0);
        VehicleEntity second = driven(helper, VehicleKind.TRUCK, 14.5, 12.0);
        // To the right of the first one, over the gap between the two.
        Vec3 place = new Vec3(-5.0, DECK, -2.0);
        Mob cow = onTop(helper, EntityTypes.COW, first, place);
        double start = first.getX();
        helper.startSequence()
                .thenExecuteFor(30, () -> assertRides(helper, first, cow, place))
                .thenExecute(() -> {
                    assertWent(helper, first, start, 10.0);
                    assertWent(helper, second, start, 10.0);
                })
                .thenSucceed();
    }

    // ---- Who stays behind ----

    /** It rides along first, and then it steps off onto the dock beside the driving truck. */
    public static void aCowThatStepsOffOntoADockStaysThere(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, 12.9);
        layDock(helper);
        Vec3 place = new Vec3(-5.0, DECK, 0.0);
        Mob cow = onTop(helper, EntityTypes.COW, truck, place);
        Vec3 onTheDock = helper.absoluteVec(new Vec3(9.5, 3.0, 15.1));
        helper.startSequence()
                .thenExecuteFor(3, () -> assertRides(helper, truck, cow, place))
                .thenExecute(() -> {
                    cow.setPos(onTheDock);
                    cow.setOnGround(true);
                })
                .thenExecuteFor(
                        25,
                        () ->
                                helper.assertTrue(
                                        cow.position().closerThan(onTheDock, NEAR),
                                        "it went to " + helper.relativeVec(cow.position())))
                .thenSucceed();
    }

    private static void layDock(GameTestHelper helper) {
        for (BlockPos pos :
                BlockPos.betweenClosed(new BlockPos(2, 1, 15), new BlockPos(16, 2, 17))) {
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    /** The dock is as high as the deck. Only the edge of the cow is over the truck. */
    public static void aCowOnTheEdgeOfADockStaysThere(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, 12.9);
        layDock(helper);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, BESIDE);
        Vec3 onTheDock = helper.absoluteVec(new Vec3(9.5, 3.0, 15.1));
        cow.setPos(onTheDock);
        cow.setOnGround(true);
        double overTheTruck = truck.getZ() + 1.82 - cow.getBoundingBox().minZ;
        helper.assertTrue(overTheTruck > 0.0, "the cow is not over the truck");
        double start = truck.getX();
        helper.startSequence()
                .thenExecuteFor(
                        30,
                        () ->
                                helper.assertTrue(
                                        cow.position().closerThan(onTheDock, NEAR),
                                        "it went to " + helper.relativeVec(cow.position())))
                .thenExecute(() -> assertWent(helper, truck, start, 10.0))
                .thenSucceed();
    }

    public static void aDroppedItemStaysBehind(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, LANE);
        ItemEntity item = helper.spawnItem(Items.DIAMOND, Vec3.atBottomCenterOf(BESIDE));
        stand(item, truck, new Vec3(-5.0, DECK, 0.0));
        assertStayBehind(helper, truck, List.of(item));
    }

    public static void aZombieAndAVillagerStayBehind(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, LANE);
        Mob zombie = onTop(helper, EntityTypes.ZOMBIE, truck, new Vec3(-4.0, DECK, 0.0));
        Mob villager = onTop(helper, EntityTypes.VILLAGER, truck, new Vec3(-7.0, DECK, 0.0));
        assertStayBehind(helper, truck, List.of(zombie, villager));
    }

    // ---- The search ----

    /** The truck comes back under it, and only its next way counts. */
    public static void aCowThatSteppedOnInThisTickIsCarriedFromTheNext(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, BESIDE);
        // Only the edge of its box is on the body.
        Vec3 behindTheTail = new Vec3(-10.3, DECK, 0.0);
        Vec3 back = halfABlockBack(truck);
        Vec3[] start = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            truck.jolt(back);
                            stand(cow, truck, behindTheTail);
                            start[0] = cow.position();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    cow.position().closerThan(start[0], EXACT),
                                    "it went from " + start[0] + " to " + cow.position());
                            truck.jolt(back);
                        })
                .thenExecuteAfter(1, () -> assertRides(helper, truck, cow, behindTheTail))
                .thenExecute(() ->
                        helper.assertTrue(
                                cow.position().distanceTo(start[0]) > 0.4,
                                "the truck did not take it along"))
                .thenSucceed();
    }

    public static void aParkedTruckSearchesNothing(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        onTop(helper, EntityTypes.COW, truck, new Vec3(-5.0, DECK, 0.0));
        Vec3 back = halfABlockBack(truck);
        int[] searches = new int[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> searches[0] = VehicleDeck.animalSearches(truck))
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertValueEqual(
                                    VehicleDeck.animalSearches(truck),
                                    searches[0],
                                    "searches of a parked truck");
                            truck.jolt(back);
                        })
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertValueEqual(
                                        VehicleDeck.animalSearches(truck),
                                        searches[0] + 1,
                                        "searches after one move"))
                .thenSucceed();
    }

    /** The cab is 0.1 block before it. The truck drives fast, and then back against it. */
    public static void theTruckDoesNotRunOverTheCowThatItCarries(GameTestHelper helper) {
        VehicleEntity truck = driven(helper, VehicleKind.TRUCK, 14.5, LANE);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, BESIDE);
        Vec3 place = new Vec3(-2.32 - cow.getBbWidth() / 2.0 - 0.1, DECK, 0.0);
        stand(cow, truck, place);
        helper.startSequence()
                .thenExecuteFor(
                        25,
                        () -> {
                            assertRides(helper, truck, cow, place);
                            truck.car().speed = 16.0;
                        })
                .thenExecute(() -> VehicleTestRig.hold(truck, 0))
                .thenExecuteFor(
                        25,
                        () -> {
                            assertRides(helper, truck, cow, place);
                            truck.car().speed = -6.0;
                        })
                .thenExecute(() ->
                        helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "its health"))
                .thenSucceed();
    }

    // ---- What the watchers and a load make of it ----

    /** Its place goes out when the truck moves, once a second, at its own steps and at the end. */
    public static void aWatcherGetsThePlaceOfACowOnTheDeckAndThatItHasLeftIt(
            GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        Mob cow = onTop(helper, EntityTypes.COW, truck, new Vec3(-5.0, DECK, 0.6));
        VehicleTestRig.Connected watcher = VehicleTestRig.connectedPlayer(helper, BESIDE);
        Vec3 back = halfABlockBack(truck);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            List<DeckRiderPayload> heard = watcher.wordsAbout(truck, cow);
                            helper.assertTrue(heard.isEmpty(), "a parked truck tells " + heard);
                            truck.jolt(back);
                        })
                .thenExecuteAfter(3, () -> assertHeard(helper, watcher, truck, cow, true, -5.0))
                .thenExecuteAfter(20, () -> assertHeard(helper, watcher, truck, cow, true, -5.0))
                .thenExecute(() -> stand(cow, truck, new Vec3(-6.0, DECK, 0.6)))
                .thenExecuteAfter(3, () -> assertHeard(helper, watcher, truck, cow, true, -6.0))
                .thenExecute(() -> stand(cow, truck, new Vec3(-6.0, 0.0, 6.0)))
                .thenExecuteAfter(3, () -> assertHeard(helper, watcher, truck, cow, false, -6.0))
                .thenSucceed();
    }

    /**
     * The solid body of a vehicle is not saved. The cow comes into the level before the truck, so
     * it ticks once with nothing under it, as after a load of the world.
     */
    public static void aCowThatIsLoadedBeforeItsTruckStaysOnTheDeck(GameTestHelper helper) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, BESIDE);
        VehicleEntity truck =
                VehicleKind.TRUCK.entityType().create(helper.getLevel(), EntitySpawnReason.COMMAND);
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(TRUCK_PLACE));
        truck.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
        truck.completeParts();
        Vec3 place = new Vec3(-5.0, DECK, 0.6);
        stand(cow, truck, place);
        // An animal that stands is saved with the pull of its weight.
        cow.setDeltaMovement(0.0, -0.0784, 0.0);
        helper.assertTrue(helper.getLevel().addFreshEntity(truck), "the truck did not come");
        helper.assertTrue(truck.section(0) == null, "the truck has its solid body already");
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertRides(helper, truck, cow, place);
                            helper.assertTrue(cow.onGround(), "it has no hold on the deck");
                        })
                .thenSucceed();
    }

    /** The watcher has heard one word since the last look, and it is about this cow. */
    private static void assertHeard(
            GameTestHelper helper,
            VehicleTestRig.Connected watcher,
            VehicleEntity truck,
            Entity cow,
            boolean rides,
            double forward) {
        List<DeckRiderPayload> heard = watcher.wordsAbout(truck, cow);
        helper.assertValueEqual(heard.size(), 1, "words for the watcher");
        DeckRiderPayload word = heard.getFirst();
        helper.assertValueEqual(word.riderId(), cow.getId(), "the cow");
        helper.assertValueEqual(word.vehicleId(), truck.getId(), "the vehicle");
        helper.assertValueEqual(word.rides(), rides, "whether it rides");
        helper.assertTrue(
                Math.abs(word.forward() - forward) < NEAR, "it is told at " + word.forward());
        watcher.sent().clear();
    }

    // ---- Helpers ----

    /** Puts a vehicle that already drives on the road, with a mock driver on the gas. */
    private static VehicleEntity driven(
            GameTestHelper helper, VehicleKind kind, double x, double z) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity vehicle = VehicleDriveGameTests.onRoad(helper, kind, x, z, EAST, 8.0);
        VehicleTestRig.mockDriver(helper, vehicle);
        VehicleTestRig.hold(vehicle, CarInput.GAS);
        return vehicle;
    }

    /** Puts an animal that does nothing by itself on top of a vehicle. */
    static <T extends Mob> T onTop(
            GameTestHelper helper, EntityType<T> type, VehicleEntity vehicle, Vec3 point) {
        T animal = helper.spawnWithNoFreeWill(type, BESIDE);
        stand(animal, vehicle, point);
        return animal;
    }

    /** The same with an adult dinosaur, which looks along the vehicle. */
    private static Dinosaur dinosaurOnTop(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            VehicleEntity vehicle,
            Vec3 point) {
        Dinosaur animal = VehicleContactGameTests.adult(helper, type, 4.5, 4.5);
        animal.setNoAi(false);
        animal.removeFreeWill();
        animal.setYHeadRot(vehicle.getYRot());
        animal.setYBodyRot(vehicle.getYRot());
        stand(animal, vehicle, point);
        return animal;
    }

    private static Vec3 halfABlockBack(VehicleEntity vehicle) {
        return VehicleDeckGameTests.on(vehicle, new Vec3(-0.5, 0.0, 0.0))
                .subtract(vehicle.position());
    }

    private static void stand(Entity entity, VehicleEntity vehicle, Vec3 point) {
        entity.setPos(VehicleDeckGameTests.on(vehicle, point));
        entity.setOnGround(true);
    }

    static void assertRides(
            GameTestHelper helper, VehicleEntity vehicle, Entity animal, Vec3 point) {
        Vec3 off = animal.position().subtract(VehicleDeckGameTests.on(vehicle, point));
        helper.assertTrue(
                off.length() < RIDES_WITHIN, animal + " is " + off + " off its place on top");
    }

    private static void assertWent(
            GameTestHelper helper, VehicleEntity vehicle, double startX, double leastWay) {
        double way = vehicle.getX() - startX;
        helper.assertTrue(way > leastWay, "the vehicle went only " + way);
    }

    /** The truck drives away from under them: they fall straight down onto the road. */
    private static void assertStayBehind(
            GameTestHelper helper, VehicleEntity truck, List<? extends Entity> left) {
        double startOfTruck = truck.getX();
        List<Vec3> starts = left.stream().map(Entity::position).toList();
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertWent(helper, truck, startOfTruck, 14.0);
                            for (int i = 0; i < starts.size(); i++) {
                                Vec3 way = left.get(i).position().subtract(starts.get(i));
                                helper.assertTrue(
                                        way.horizontalDistance() < 0.5,
                                        left.get(i) + " went along by " + way);
                            }
                        })
                .thenSucceed();
    }
}
