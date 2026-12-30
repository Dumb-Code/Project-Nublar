package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.entity.api.ParkedVehicles;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The GameTests of the paths past and over a parked vehicle (F2.2, {@link ParkedVehicles}).
 *
 * <p>A Jeep closes the way for the three light species. The three heavy ones go round it too, but
 * where they find no other way, they shove it away. The animals have no behaviours, so they go only
 * where the test sends them.
 */
public final class VehiclePathGameTests {
    private static final int FLOOR = 1;
    private static final int TRACK_LENGTH = 64;
    private static final double LANE = 12.5;
    private static final Vec3 START = new Vec3(3.5, FLOOR, LANE);

    /** After so many ticks an animal stands and can plan a path. */
    private static final int STAND_TICKS = 5;

    private static final float SOUTH = 0.0F;
    private static final float NORTH = 180.0F;
    private static final float EAST = -90.0F;
    private static final float WEST = 90.0F;

    /** So slowly a truck drives into the way of an animal, in blocks per second. */
    private static final double TRUCK_SPEED = 4.0;

    private static final double DECK_LANE = 5.5;
    private static final double DECK_HEIGHT = 1.94;
    private static final double DECK_HALF_WIDTH = 1.82;

    /** The middle of a deck is so far behind the place of the truck, which looks south here. */
    private static final double DECK_BEHIND = 5.75;

    private static final double HOOD_LANE = 17.5;
    private static final double HOOD_HEIGHT = 1.75;
    private static final double HOOD_HALF_WIDTH = 1.47;

    /** The middle of a hood is so far ahead of the place of the Jeep, which looks north here. */
    private static final double HOOD_AHEAD = 1.5;

    /** A dock ends at the last whole block before the near side, and reaches so far to each. */
    private static final int DOCK_END = 12;

    private static final int DOCK_LENGTH = 8;
    private static final int DOCK_ASIDE = 3;

    /** The row of the path places on the deck and on the hood. */
    private static final int TOP_ROW = FLOOR + 2;

    private static final BlockPos BEFORE_THE_PEN = new BlockPos(18, FLOOR, 12);

    /** Where the wall to the east of the big pen is. */
    private static final int BIG_PEN_END = 22;

    private static final double NEAR = 0.05;

    private VehiclePathGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Round a vehicle ----

    /** Only what the search of each finds: the way through its Jeep is dearer than round it. */
    public static void aPathLeadsAHeavyAnimalRoundAParkedJeep(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        List<Dinosaur> animals = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : heavySpecies()) {
            Vec3 start = START.add(20.0 * animals.size(), 0.0, 0.0);
            VehicleContactGameTests.jeep(helper, start.x + 8.0, LANE, NORTH);
            animals.add(dinosaur(helper, type, start));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            for (Dinosaur animal : animals) {
                                Vec3 goal = animal.position().add(15.0, 0.0, 0.0);
                                findWayRound(helper, animal, BlockPos.containing(goal));
                            }
                        })
                .thenSucceed();
    }

    /** No path comes to the goal, 45 blocks away. But the one round the truck comes as far. */
    public static void aFarGoalIsNoReasonToShoveATruck(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity truck = VehicleContactGameTests.truck(helper, 12.0, 16.5, SOUTH);
        Dinosaur animal = dinosaur(helper, EntityInit.TYRANNOSAURUS_REX.get(), START);
        BlockPos goal = BlockPos.containing(animal.position().add(45.0, 0.0, 0.0));
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenWaitUntil(() -> {
                    Path path = pathTo(helper, animal, goal);
                    helper.assertFalse(path.canReach(), "it finds a way to the goal");
                    double end = path.getEndNode().x - truck.getX();
                    helper.assertTrue(end > DECK_HALF_WIDTH, "not past it: " + places(path));
                    assertKeepsApart(helper, animal, path, truck, FLOOR);
                })
                .thenSucceed();
    }

    /** Each of them has a Jeep of its own across its way, and walks past it. */
    public static void aPathLeadsRoundAParkedJeep(GameTestHelper helper) {
        List<EntityType<? extends Dinosaur>> species = lightSpecies();
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        List<Dinosaur> animals = new ArrayList<>();
        List<Vec3> goals = new ArrayList<>();
        for (int i = 0; i < species.size(); i++) {
            Vec3 start = START.add(20.0 * i, 0.0, 0.0);
            Dinosaur animal = dinosaur(helper, species.get(i), start);
            VehicleEntity jeep = VehicleContactGameTests.jeep(helper, start.x + 8.0, LANE, NORTH);
            helper.onEachTick(() -> assertApart(helper, animal, animal.position(), jeep));
            animals.add(animal);
            goals.add(animal.position().add(15.0, 0.0, 0.0));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            for (int i = 0; i < animals.size(); i++) {
                                BlockPos goal = BlockPos.containing(goals.get(i));
                                Path path = findWayRound(helper, animals.get(i), goal);
                                animals.get(i).getNavigation().moveTo(path, 1.0);
                            }
                        })
                .thenWaitUntil(() -> {
                    for (int i = 0; i < animals.size(); i++) {
                        double away = animals.get(i).position().distanceTo(goals.get(i));
                        helper.assertTrue(
                                away < 1.5, animals.get(i) + " is " + away + " from its goal");
                    }
                })
                .thenSucceed();
    }

    private static Path findWayRound(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Path path = pathTo(helper, animal, goal);
        helper.assertTrue(path.canReach(), animal + " finds no way round, only " + places(path));
        for (VehicleEntity jeep : vehicles(helper)) {
            assertKeepsApart(helper, animal, path, jeep, FLOOR);
        }
        return path;
    }

    /** The way through its Jeep is dearer for each of them, and none moves its Jeep in passing. */
    public static void aHeavyAnimalWalksRoundAParkedJeep(GameTestHelper helper) {
        walkRoundAParkedJeep(helper, heavySpecies());
    }

    /** A test of its own: the track has room for three of these ways. */
    public static void aParasaurolophusWalksRoundAParkedJeep(GameTestHelper helper) {
        walkRoundAParkedJeep(helper, List.of(EntityInit.PARASAUROLOPHUS.get()));
    }

    private static void walkRoundAParkedJeep(
            GameTestHelper helper, List<EntityType<? extends Dinosaur>> species) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        List<Walker> walkers = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : species) {
            double start = 21.0 * walkers.size() + 2.5;
            VehicleEntity jeep = VehicleContactGameTests.jeep(helper, start + 9.5, LANE, NORTH);
            Vec3 parked = jeep.position();
            helper.onEachTick(() -> {
                double way = jeep.position().distanceTo(parked);
                helper.assertTrue(way < NEAR, type + " shoves its Jeep " + way);
            });
            walkers.add(new Walker(helper, type, start, LANE, false));
        }
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walkers.forEach(Walker::sendRound))
                .thenWaitUntil(() -> walkers.forEach(Walker::assertArrived))
                .thenSucceed();
    }

    // ---- A vehicle comes into the way ----

    /** In the open each light species goes round it. In a lane that it fills the walk ends. */
    public static void aJeepPutInTheWayStopsItAndItFindsAnotherWayOrRefuses(GameTestHelper helper) {
        runIntoTheWay(
                helper,
                6,
                walker -> {
                    Vec3 way = walker.start.add(8.0, 0.0, 0.0);
                    // The place of a Jeep that looks north is a little behind its middle.
                    double z = walker.isInLane ? way.z - 0.15 : way.z;
                    VehicleContactGameTests.jeep(helper, way.x, z, NORTH);
                });
    }

    /** In the open it comes from the side, and in the lane it is at once before the animal. */
    public static void aTruckThatDrivesIntoTheWayStopsItAndItFindsAnotherWayOrRefuses(
            GameTestHelper helper) {
        runIntoTheWay(
                helper,
                4,
                walker -> {
                    Vec3 way = walker.start.add(9.0, 0.0, 0.0);
                    if (walker.isInLane) {
                        drive(helper, way.add(2.0, 0.0, 0.0), WEST, 2.0);
                    } else {
                        drive(helper, way.add(0.0, 0.0, -5.0), SOUTH, 8.0);
                    }
                });
    }

    /**
     * Lets each light species walk over open ground and along a closed lane.
     *
     * @param rows how wide the lanes are, in blocks
     * @param block brings the vehicle into the way of an animal that walks toward it
     */
    private static void runIntoTheWay(GameTestHelper helper, int rows, Consumer<Walker> block) {
        List<Walker> walkers = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : lightSpecies()) {
            int north = 4 + 18 * walkers.size();
            layLane(helper, north, rows);
            walkers.add(new Walker(helper, type, 4.5, north + 1 + rows / 2.0, true));
            walkers.add(new Walker(helper, type, 4.5, north + 20.5, false));
        }
        helper.onEachTick(() -> {
            for (Walker walker : walkers) {
                for (VehicleEntity vehicle : vehicles(helper)) {
                    Dinosaur animal = walker.animal;
                    assertApart(helper, animal, animal.position(), vehicle);
                }
            }
        });
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walkers.forEach(Walker::send))
                .thenWaitUntil(() -> walkers.forEach(walker -> walker.assertGone(2.0)))
                .thenExecute(() -> walkers.forEach(block))
                .thenWaitUntil(() -> walkers.forEach(Walker::assertGoneRoundOrEnded))
                .thenSucceed();
    }

    /** A lane from west to east, 24 blocks long inside, with both ends closed. */
    private static void layLane(GameTestHelper helper, int north, int rows) {
        int top = FLOOR + 3;
        fill(
                helper,
                new BlockPos(1, FLOOR, north),
                new BlockPos(26, top, north + rows + 1),
                Blocks.STONE);
        fill(
                helper,
                new BlockPos(2, FLOOR, north + 1),
                new BlockPos(25, top, north + rows),
                Blocks.AIR);
    }

    /** Puts an empty truck somewhere and lets it drive so many blocks straight on. */
    private static void drive(GameTestHelper helper, Vec3 from, float yaw, double blocks) {
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(
                        helper, VehicleKind.TRUCK, from.x, from.z, yaw, TRUCK_SPEED);
        Vec3 start = truck.position();
        helper.onEachTick(() -> {
            boolean isThere = truck.position().distanceTo(start) >= blocks;
            truck.car().speed = isThere ? 0.0 : TRUCK_SPEED;
        });
    }

    /** An animal that walks east, in a lane or in the open. */
    private static final class Walker {
        private static final double WALK_BLOCKS = 17.0;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final Vec3 start;
        private final Vec3 goal;
        private final boolean isInLane;

        Walker(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                double x,
                double z,
                boolean isInLane) {
            this.helper = helper;
            this.start = new Vec3(x, FLOOR, z);
            this.animal = dinosaur(helper, type, this.start);
            this.goal = this.animal.position().add(WALK_BLOCKS, 0.0, 0.0);
            this.isInLane = isInLane;
        }

        void send() {
            BlockPos place = BlockPos.containing(this.goal);
            Path path = pathTo(this.helper, this.animal, place);
            this.helper.assertTrue(path.canReach(), this.animal + " has no way to go");
            this.go(place, path);
        }

        /** Sends it along a path of which no place lies in a vehicle. */
        void sendRound() {
            BlockPos place = BlockPos.containing(this.goal);
            this.go(place, findWayRound(this.helper, this.animal, place));
        }

        /** Its walk target keeps the order alive through its tries, as that of a behaviour does. */
        private void go(BlockPos place, Path path) {
            BrainUtil.setMemory(
                    this.animal, MemoryModuleType.WALK_TARGET, new WalkTarget(place, 1.0F, 0));
            this.animal.getNavigation().moveTo(path, 1.0);
        }

        void assertGone(double blocks) {
            double gone = this.helper.relativeVec(this.animal.position()).x - this.start.x;
            this.helper.assertTrue(gone >= blocks, this.animal + " went only " + gone);
        }

        void assertArrived() {
            double away = this.animal.position().distanceTo(this.goal);
            Answer answer = this.animal.orderProgress().answer();
            // A wide body ends its walk up to a block and a half beside the middle of the goal.
            this.helper.assertTrue(
                    answer == Answer.ARRIVED && away < 2.5,
                    this.animal + " is " + away + " from its goal, " + answer);
        }

        void assertGoneRoundOrEnded() {
            if (this.isInLane) {
                Answer answer = this.animal.orderProgress().answer();
                this.helper.assertTrue(
                        answer == Answer.NO_WAY, this.animal + " goes on in its lane: " + answer);
            } else {
                this.assertArrived();
            }
        }
    }

    /** One search asks for each solid box of eight Jeeps and two trucks, over two cells of it. */
    public static void tenParkedVehiclesAreAllSeen(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        Dinosaur animal = dinosaur(helper, EntityInit.GALLIMIMUS.get(), START);
        for (int i = 0; i < 4; i++) {
            VehicleContactGameTests.jeep(helper, 10.0 + 13.0 * i, 9.0, NORTH);
            VehicleContactGameTests.jeep(helper, 10.0 + 13.0 * i, 19.0, SOUTH);
        }
        VehicleEntity jeep = vehicles(helper).getFirst();
        VehicleContactGameTests.truck(helper, 22.0, 2.5, EAST);
        VehicleContactGameTests.truck(helper, 55.0, 2.5, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            List<VehicleEntity> all = vehicles(helper);
                            helper.assertValueEqual(all.size(), 10, "the vehicles");
                            ParkedVehicles seen = search(animal);
                            all.forEach(vehicle -> assertSeen(helper, seen, vehicle, true));
                            // A place on the hood has ground, and one in a pit far below has none.
                            Vec3 hood = jeep.solidBoxes().getFirst().getCenter();
                            BlockPos place = BlockPos.containing(hood).above();
                            helper.assertTrue(isGround(seen, place), "no ground on " + place);
                            helper.assertFalse(isGround(seen, place.below(8)), "ground in a pit");
                        })
                .thenSucceed();
    }

    /** It rolls with nobody in it. It is seen as soon as it stands. */
    public static void aTruckThatRollsIsNoWallAndNoFloor(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        Dinosaur animal = dinosaur(helper, EntityInit.GALLIMIMUS.get(), START);
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.TRUCK, 20.0, DECK_LANE, EAST, 5.0);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertSeen(helper, search(animal), truck, false))
                .thenWaitUntil(() -> helper.assertTrue(truck.isStanding(), "the truck still rolls"))
                .thenExecuteAfter(1, () -> assertSeen(helper, search(animal), truck, true))
                .thenSucceed();
    }

    /** Its own car has no speed while it is fixed on the deck, so its truck answers for it. */
    public static void aJeepOnATruckThatRollsDoesNotStand(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity truck = VehicleContactGameTests.truck(helper, 20.0, LANE, EAST);
        VehicleEntity jeep = VehicleContactGameTests.jeep(helper, 14.0, LANE, EAST);
        jeep.setPos(jeep.position().add(0.0, DECK_HEIGHT, 0.0));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(VehicleLashing.isLashed(jeep), "the Jeep is not fixed"))
                .thenExecute(() -> {
                    helper.assertTrue(jeep.isStanding(), "it stands on a truck that stands");
                    truck.car().speed = 5.0;
                    helper.assertFalse(jeep.isStanding(), "it stands on a truck that rolls");
                })
                .thenSucceed();
    }

    /** With the Jeep in its gate the pen has no way out, and without it there is one. */
    public static void aPenThatOnlyAJeepClosesGivesNoWay(GameTestHelper helper) {
        VehicleEntity jeep = penWithAJeepInItsGate(helper);
        BlockPos goal = helper.absolutePos(BEFORE_THE_PEN);
        List<Dinosaur> animals = new ArrayList<>();
        for (EntityType<? extends Dinosaur> species : lightSpecies()) {
            animals.add(
                    dinosaur(helper, species, new Vec3(9.5, FLOOR, 8.0 + 4.0 * animals.size())));
        }
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> assertWay(helper, animals, goal, false))
                .thenExecute(jeep::discard)
                .thenExecuteAfter(1, () -> assertWay(helper, animals, goal, true))
                .thenSucceed();
    }

    /** The first search of the heavy animal looks at all the places that it may before it ends. */
    public static void anAdultTriceratopsShovesItsWayOutOfAPenThatAJeepCloses(
            GameTestHelper helper) {
        buildBigPen(helper);
        openGate(helper, BIG_PEN_END, 9);
        VehicleEntity jeep = jeepInGate(helper, BIG_PEN_END, 9, FLOOR);
        double start = jeep.getX();
        Dinosaur animal =
                dinosaur(helper, EntityInit.TRICERATOPS.get(), new Vec3(9.5, FLOOR, LANE));
        BlockPos goal = helper.absolutePos(new BlockPos(BIG_PEN_END + 5, FLOOR, 12));
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenWaitUntil(() -> {
                    assertWay(helper, animal, goal, true);
                    animal.getNavigation().moveTo(pathTo(helper, animal, goal), 1.0);
                })
                .thenWaitUntil(() -> {
                    double away = animal.position().distanceTo(Vec3.atBottomCenterOf(goal));
                    double way = jeep.getX() - start;
                    helper.assertTrue(
                            away < 2.0, "it is " + away + " from its goal, the Jeep went " + way);
                })
                .thenExecute(() -> helper.assertTrue(jeep.getX() - start > 3.0, "no shove"))
                .thenSucceed();
    }

    /** The open gate is 12 blocks beside the one with the Jeep, behind which the goal lies. */
    public static void aPathLeadsAHeavyAnimalThroughTheGateWithNoJeep(GameTestHelper helper) {
        buildBigPen(helper);
        openGate(helper, BIG_PEN_END, 3);
        openGate(helper, BIG_PEN_END, 15);
        VehicleEntity jeep = jeepInGate(helper, BIG_PEN_END, 3, FLOOR);
        Dinosaur animal =
                dinosaur(helper, EntityInit.TRICERATOPS.get(), new Vec3(14.5, FLOOR, 6.0));
        BlockPos goal = helper.absolutePos(new BlockPos(BIG_PEN_END + 5, FLOOR, 6));
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenWaitUntil(() -> {
                    Path path = pathTo(helper, animal, goal);
                    helper.assertTrue(path.canReach(), "no way out, only " + places(path));
                    assertKeepsApart(helper, animal, path, jeep, FLOOR);
                })
                .thenSucceed();
    }

    /** The step lies under the Jeep, so the animal is in it before it goes up. */
    public static void aStepUpAtAJeepIsAWayForWhoShovesIt(GameTestHelper helper) {
        VehicleEntity jeep = penWithAStep(helper, 13, 24, FLOOR + 1);
        assertWayForWhoShoves(helper, jeep, FLOOR, BEFORE_THE_PEN.above());
    }

    /** The ground is one block higher up to the side of the Jeep. */
    public static void aStepDownAtAJeepIsAWayForWhoShovesIt(GameTestHelper helper) {
        VehicleEntity jeep = penWithAStep(helper, 2, 11, FLOOR);
        assertWayForWhoShoves(helper, jeep, FLOOR + 1, BEFORE_THE_PEN);
    }

    private static void assertWayForWhoShoves(
            GameTestHelper helper, VehicleEntity jeep, int start, BlockPos end) {
        Mob triceratops = dinosaur(helper, EntityInit.TRICERATOPS.get(), new Vec3(6.5, start, 9.5));
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(9.5, start, 14.5));
        BlockPos goal = helper.absolutePos(end);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenWaitUntil(() -> assertWay(helper, triceratops, goal, true))
                .thenWaitUntil(() -> assertWay(helper, cow, goal, true))
                .thenExecute(() -> helper.assertTrue(jeep.isStanding(), "the Jeep moves"))
                .thenSucceed();
    }

    /**
     * Nobody can push a Jeep with a player in it, so nobody plans a way through it. The Jeep stands
     * one block higher than the animals. From there the hood is one step up for a Brachiosaurus.
     */
    public static void aJeepWithAPlayerInItClosesAPenForAll(GameTestHelper helper) {
        VehicleEntity jeep = penWithAStep(helper, 8, 24, FLOOR + 1);
        VehicleTestRig.mockDriver(helper, jeep);
        List<Mob> animals =
                List.of(
                        dinosaur(helper, EntityInit.TRICERATOPS.get(), new Vec3(4.5, FLOOR, 8.5)),
                        dinosaur(
                                helper, EntityInit.BRACHIOSAURUS.get(), new Vec3(4.5, FLOOR, 14.5)),
                        helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(6.5, FLOOR, 11.5)));
        BlockPos goal = helper.absolutePos(BEFORE_THE_PEN.above());
        GameTestSequence sequence = helper.startSequence().thenIdle(STAND_TICKS);
        for (Mob animal : animals) {
            sequence.thenWaitUntil(() -> assertWay(helper, animal, goal, false));
        }
        sequence.thenExecute(jeep::ejectPassengers).thenIdle(1);
        for (Mob animal : animals) {
            sequence.thenWaitUntil(() -> assertWay(helper, animal, goal, true));
        }
        sequence.thenSucceed();
    }

    private static VehicleEntity penWithAJeepInItsGate(GameTestHelper helper) {
        buildPen(helper, 13, 5, 18);
        openGate(helper, 13, 9);
        return jeepInGate(helper, 13, 9, FLOOR);
    }

    /** The same pen with ground that is one block higher from one row of blocks to another. */
    private static VehicleEntity penWithAStep(
            GameTestHelper helper, int firstX, int lastX, double jeepY) {
        buildPen(helper, 13, 5, 18);
        openGate(helper, 13, 9);
        fill(helper, new BlockPos(firstX, FLOOR, 5), new BlockPos(lastX, FLOOR, 18), Blocks.STONE);
        return jeepInGate(helper, 13, 9, jeepY);
    }

    /** 20 blocks long and wide inside. */
    private static void buildBigPen(GameTestHelper helper) {
        buildPen(helper, BIG_PEN_END, 1, 22);
    }

    /** Walls round a piece of the road, so high that no species jumps them. */
    private static void buildPen(GameTestHelper helper, int east, int north, int south) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        int top = FLOOR + 4;
        fill(helper, new BlockPos(1, FLOOR, north), new BlockPos(east, top, south), Blocks.STONE);
        fill(
                helper,
                new BlockPos(2, FLOOR, north + 1),
                new BlockPos(east - 1, top, south - 1),
                Blocks.AIR);
    }

    /** Opens a gate of 6 blocks in the wall to the east: a Jeep that stands across fills it. */
    private static void openGate(GameTestHelper helper, int x, int north) {
        fill(
                helper,
                new BlockPos(x, FLOOR, north),
                new BlockPos(x, FLOOR + 4, north + 5),
                Blocks.AIR);
    }

    private static VehicleEntity jeepInGate(GameTestHelper helper, int x, int north, double y) {
        return VehicleTerrainGameTests.vehicle(
                helper, VehicleKind.JEEP, x + 0.5, y, north + 2.85, NORTH);
    }

    private static void assertWay(
            GameTestHelper helper, List<Dinosaur> animals, BlockPos goal, boolean isThere) {
        animals.forEach(animal -> assertWay(helper, animal, goal, isThere));
    }

    /** Fails also while the second search of the animal waits for its place. */
    private static void assertWay(
            GameTestHelper helper, Mob animal, BlockPos goal, boolean isThere) {
        Path path = pathTo(helper, animal, goal);
        helper.assertValueEqual(
                path.canReach(), isThere, "a way out for " + animal + " by " + places(path));
    }

    // ---- In the water ----

    /** The Jeep stands in the middle of water in which the animal swims, two blocks deep. */
    public static void aPathLeadsASwimmerRoundAJeep(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        int bank = FLOOR + 1;
        fill(helper, new BlockPos(0, FLOOR, 0), new BlockPos(30, bank, 24), Blocks.STONE);
        fill(helper, new BlockPos(10, FLOOR, 2), new BlockPos(17, bank, 22), Blocks.WATER);
        VehicleEntity jeep = VehicleContactGameTests.jeep(helper, 14.0, LANE, NORTH);
        Dinosaur animal =
                dinosaur(helper, EntityInit.GALLIMIMUS.get(), new Vec3(7.5, bank + 1, LANE));
        BlockPos goal = helper.absolutePos(new BlockPos(20, bank + 1, 12));
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenWaitUntil(() -> {
                    Path path = pathTo(helper, animal, goal);
                    helper.assertTrue(path.canReach(), "no way over, only " + places(path));
                    assertSwimsBeside(helper, animal, path, jeep);
                })
                .thenSucceed();
    }

    private static void assertSwimsBeside(
            GameTestHelper helper, Dinosaur animal, Path path, VehicleEntity jeep) {
        double half = animal.getBbWidth() / 2.0 - NEAR;
        int swims = 0;
        for (int i = 0; i < path.getNodeCount(); i++) {
            if (path.getNode(i).type == PathType.WATER) {
                swims++;
                Vec3 place = path.getEntityPosAtNode(animal, i);
                AABB column = new AABB(place, place).inflate(half, 4.0, half);
                helper.assertFalse(
                        jeep.solidBoxes().stream().anyMatch(column::intersects),
                        "it swims through the Jeep: " + places(path));
            }
        }
        helper.assertTrue(swims > 0, "it does not swim: " + places(path));
    }

    // ---- Over a vehicle ----

    public static void aCowFindsItsWayOverAParkedVehicle(GameTestHelper helper) {
        walkOver(helper, top -> helper.spawnWithNoFreeWill(EntityTypes.COW, top.start()));
    }

    public static void aChickenFindsItsWayOverAParkedVehicle(GameTestHelper helper) {
        walkOver(helper, top -> helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, top.start()));
    }

    public static void aGallimimusFindsItsWayOverAParkedVehicle(GameTestHelper helper) {
        walkOver(helper, top -> dinosaur(helper, EntityInit.GALLIMIMUS.get(), top.start()));
    }

    private static void walkOver(GameTestHelper helper, Function<Top, Mob> spawner) {
        List<Crossing> crossings = Crossing.all(helper, spawner);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> crossings.forEach(crossing -> crossing.walk(Crossing::pathBehind)))
                .thenWaitUntil(() -> crossings.forEach(Crossing::assertIsAcross))
                .thenSucceed();
    }

    public static void aCowWalksOverAParkedVehicleUpToAPlayer(GameTestHelper helper) {
        walkUpToAPlayer(helper, top -> helper.spawnWithNoFreeWill(EntityTypes.COW, top.start()));
    }

    public static void aChickenWalksOverAParkedVehicleUpToAPlayer(GameTestHelper helper) {
        walkUpToAPlayer(
                helper, top -> helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, top.start()));
    }

    public static void aGallimimusWalksOverAParkedVehicleUpToAPlayer(GameTestHelper helper) {
        walkUpToAPlayer(helper, top -> dinosaur(helper, EntityInit.GALLIMIMUS.get(), top.start()));
    }

    private static void walkUpToAPlayer(GameTestHelper helper, Function<Top, Mob> spawner) {
        List<Crossing> crossings = Crossing.all(helper, spawner);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () ->
                                crossings.forEach(
                                        crossing -> crossing.walk(Crossing::pathToThePlayer)))
                .thenWaitUntil(() -> crossings.forEach(Crossing::assertIsAtThePlayer))
                .thenSucceed();
    }

    /** From the deck to the ground before the nose: down at a side, and not through the cab. */
    public static void aPathFromTheDeckDoesNotLeadDownThroughTheCab(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        double deck = FLOOR + DECK_HEIGHT;
        VehicleEntity first = VehicleContactGameTests.truck(helper, 22.0, DECK_LANE, EAST);
        VehicleEntity second = VehicleContactGameTests.truck(helper, 22.0, HOOD_LANE, EAST);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(18.0, deck, DECK_LANE));
        Mob gallimimus =
                dinosaur(helper, EntityInit.GALLIMIMUS.get(), new Vec3(18.0, deck, HOOD_LANE));
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            assertGoesDownBeside(helper, cow, first);
                            assertGoesDownBeside(helper, gallimimus, second);
                        })
                .thenSucceed();
    }

    private static void assertGoesDownBeside(
            GameTestHelper helper, Mob animal, VehicleEntity truck) {
        // A cow plans no way that is longer than 16 blocks.
        Path path = pathTo(helper, animal, BlockPos.containing(truck.position().add(3, 0, 0)));
        helper.assertTrue(path.canReach(), animal + " finds no way down, only " + places(path));
        assertKeepsApart(helper, animal, path, truck, FLOOR + 1);
    }

    // ---- Scenes ----

    /** The two tops that an animal can walk onto, each from a dock of its height to the west. */
    private enum Top {
        DECK(DECK_LANE, 14.0, DECK_HEIGHT, DECK_HALF_WIDTH, Blocks.STONE.defaultBlockState()),
        // Seven layers of snow on a full block are as high as a hood.
        HOOD(
                HOOD_LANE,
                13.5,
                HOOD_HEIGHT,
                HOOD_HALF_WIDTH,
                Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 7));

        private final double lane;
        private final double middleX;
        private final double height;
        private final double halfWidth;
        private final BlockState upperDock;

        Top(double lane, double middleX, double height, double halfWidth, BlockState upperDock) {
            this.lane = lane;
            this.middleX = middleX;
            this.height = height;
            this.halfWidth = halfWidth;
            this.upperDock = upperDock;
        }

        /** Lays the dock and parks the vehicle at its end. */
        private VehicleEntity build(GameTestHelper helper) {
            int first = DOCK_END - DOCK_LENGTH;
            int north = Mth.floor(lane) - DOCK_ASIDE;
            int south = Mth.floor(lane) + DOCK_ASIDE;
            for (int x = first; x < DOCK_END; x++) {
                for (int z = north; z <= south; z++) {
                    helper.setBlock(new BlockPos(x, FLOOR, z), Blocks.STONE);
                    helper.setBlock(new BlockPos(x, FLOOR + 1, z), upperDock);
                }
            }
            return this == DECK
                    ? VehicleContactGameTests.truck(helper, middleX, lane + DECK_BEHIND, SOUTH)
                    : VehicleContactGameTests.jeep(helper, middleX, lane + HOOD_AHEAD, NORTH);
        }

        private Vec3 start() {
            return new Vec3(DOCK_END - 2.5, FLOOR + 2, lane);
        }

        private Vec3 middle() {
            return new Vec3(middleX, FLOOR + height, lane);
        }

        private Vec3 farSide() {
            return middle().add(halfWidth - 0.4, 0.0, 0.0);
        }

        private Vec3 behind() {
            return new Vec3(DOCK_END + 8.5, FLOOR, lane);
        }
    }

    /** One animal on its dock, with a player at the far side of the vehicle before it. */
    private static final class Crossing {
        private final GameTestHelper helper;
        private final Top top;
        private final VehicleEntity vehicle;
        private final Mob animal;
        private final Player player;
        private final Vec3 middle;
        private boolean wasOnIt;

        private Crossing(GameTestHelper helper, Top top, Function<Top, Mob> spawner) {
            this.helper = helper;
            this.top = top;
            vehicle = top.build(helper);
            animal = spawner.apply(top);
            player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setPos(helper.absoluteVec(top.farSide()));
            middle = helper.absoluteVec(top.middle());
            helper.onEachTick(() -> wasOnIt |= isOnIt());
        }

        private static List<Crossing> all(GameTestHelper helper, Function<Top, Mob> spawner) {
            VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
            return Stream.of(Top.values()).map(top -> new Crossing(helper, top, spawner)).toList();
        }

        private Path pathBehind() {
            return pathTo(helper, animal, BlockPos.containing(helper.absoluteVec(top.behind())));
        }

        private Path pathToThePlayer() {
            Path path = animal.getNavigation().createPath(player, 0);
            helper.assertTrue(path != null, animal + " can plan no path now");
            return path;
        }

        /** Checks a way: it comes to its goal, and one of its places lies on the vehicle. */
        private Path findWay(Function<Crossing, Path> search) {
            Path path = search.apply(this);
            helper.assertTrue(path.canReach(), animal + " finds no way over the " + top);
            helper.assertTrue(hasPlaceOnTop(path), animal + " has no place on the " + top);
            // The ground under a vehicle is no wall for an animal of vanilla.
            assertKeepsApart(
                    helper, animal, path, vehicle, animal instanceof Dinosaur ? FLOOR : FLOOR + 1);
            return path;
        }

        private void walk(Function<Crossing, Path> search) {
            animal.getNavigation().moveTo(findWay(search), 1.0);
        }

        private boolean hasPlaceOnTop(Path path) {
            int topRow = helper.absolutePos(new BlockPos(0, TOP_ROW, 0)).getY();
            for (int i = 0; i < path.getNodeCount(); i++) {
                Vec3 place = path.getEntityPosAtNode(animal, i);
                if (place.y == topRow && Math.abs(place.x - middle.x) < top.halfWidth) {
                    return true;
                }
            }
            return false;
        }

        private boolean isOnIt() {
            return Math.abs(animal.getX() - middle.x) < top.halfWidth
                    && Math.abs(animal.getY() - middle.y) < NEAR;
        }

        private void assertIsAcross() {
            helper.assertTrue(wasOnIt, text("did not come onto it"));
            helper.assertTrue(animal.getX() > middle.x + top.halfWidth, text("is not across"));
        }

        private void assertIsAtThePlayer() {
            helper.assertTrue(animal.getNavigation().isDone(), text("still walks"));
            helper.assertTrue(isOnIt(), text("does not stand on it"));
            double away = player.getX() - animal.getX();
            helper.assertTrue(away < 1.5, text("is " + away + " blocks from the player"));
        }

        private String text(String fault) {
            return "%s, over the %s: %s, it is at %s from the middle of the top"
                    .formatted(animal, top, fault, animal.position().subtract(middle));
        }
    }

    private static List<EntityType<? extends Dinosaur>> lightSpecies() {
        return List.of(
                EntityInit.VELOCIRAPTOR.get(),
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.GALLIMIMUS.get());
    }

    private static List<EntityType<? extends Dinosaur>> heavySpecies() {
        return List.of(
                EntityInit.TRICERATOPS.get(),
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.BRACHIOSAURUS.get());
    }

    private static Dinosaur dinosaur(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 place) {
        Dinosaur animal = VehicleContactGameTests.adult(helper, type, place.x, place.z);
        animal.setPos(helper.absoluteVec(place));
        animal.setNoAi(false);
        animal.removeFreeWill();
        return animal;
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            helper.setBlock(pos, block);
        }
    }

    private static List<VehicleEntity> vehicles(GameTestHelper helper) {
        return helper.getLevel()
                .getEntitiesOfClass(VehicleEntity.class, helper.getBounds(), entity -> true);
    }

    // ---- Checks ----

    private static String places(Path path) {
        StringBuilder places = new StringBuilder();
        for (int i = 0; i < path.getNodeCount(); i++) {
            places.append(path.getNodePos(i).toShortString()).append("; ");
        }
        return places + "to " + path.getTarget().toShortString();
    }

    /** Fails while the animal can plan no path yet: it has just come, or the search is refused. */
    private static Path pathTo(GameTestHelper helper, Mob animal, BlockPos goal) {
        Path path = animal.getNavigation().createPath(goal, 0);
        helper.assertTrue(path != null, animal + " can plan no path now");
        return path;
    }

    private static ParkedVehicles search(Dinosaur animal) {
        return ParkedVehicles.forDinosaur(animal, animal.getBbHeight(), false);
    }

    private static boolean isGround(ParkedVehicles search, BlockPos place) {
        return search.isGround(place.getX(), place.getY(), place.getZ());
    }

    /** Checks each solid box: the way on the ground is closed there, and its top is a floor. */
    private static void assertSeen(
            GameTestHelper helper, ParkedVehicles search, VehicleEntity vehicle, boolean isSeen) {
        int ground = Mth.floor(vehicle.getY() + 0.5);
        for (AABB box : vehicle.solidBoxes()) {
            Vec3 middle = box.getCenter();
            String place = vehicle + " at " + middle;
            PathType type = search.typeAt(middle.x, ground, middle.z, PathType.WALKABLE);
            helper.assertValueEqual(
                    type, isSeen ? PathType.BLOCKED : PathType.WALKABLE, "the way at " + place);
            double floor = search.floorAt(middle.x, Mth.floor(box.maxY + 0.5), middle.z);
            helper.assertValueEqual(!Double.isNaN(floor), isSeen, "a floor on " + place);
        }
    }

    /**
     * Checks that the box of an animal is in no vehicle at each place of a path and between them.
     *
     * @param lowest the lowest row that counts, inside the test
     */
    private static void assertKeepsApart(
            GameTestHelper helper, Mob animal, Path path, VehicleEntity vehicle, int lowest) {
        int lowestRow = helper.absolutePos(new BlockPos(0, lowest, 0)).getY();
        for (int i = 1; i < path.getNodeCount(); i++) {
            Vec3 from = path.getEntityPosAtNode(animal, i - 1);
            Vec3 to = path.getEntityPosAtNode(animal, i);
            for (int part = 0; part <= 4; part++) {
                // The body goes level to the place above or below, and then up or down.
                Vec3 place =
                        from.lerp(to, part / 4.0).with(Direction.Axis.Y, Math.max(from.y, to.y));
                if (Math.min(from.y, to.y) >= lowestRow) {
                    assertApart(helper, animal, place, vehicle);
                }
            }
        }
    }

    private static void assertApart(
            GameTestHelper helper, Mob animal, Vec3 feet, VehicleEntity vehicle) {
        AABB body = animal.getDimensions(animal.getPose()).makeBoundingBox(feet).deflate(NEAR);
        for (AABB box : vehicle.solidBoxes()) {
            // A place lies up to half a block below the top on which the animal stands there.
            boolean isAbove = feet.y + 0.5 >= box.maxY;
            helper.assertTrue(
                    isAbove || !body.intersects(box), animal + " is in " + vehicle + " at " + feet);
        }
    }
}
