package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of animals that come onto a parked vehicle from a dock or a ledge of its height, as
 * a player can, and that do not get up from the flat ground (F1.15).
 *
 * <p>Each crossing goes from west to east: a dock, the vehicle, the flat ground behind it. The
 * animal crosses the deck of a truck from a dock and the hood of a Jeep from a ledge. Two more
 * animals of its kind make the same crossings with blocks in place of the vehicle, and those must
 * succeed: so a failure speaks of the vehicle, and not of the animal or of the way.
 *
 * <p>The animals have no behaviours, so they go only where the test sends them.
 */
public final class VehicleWalkOnGameTests {
    private static final int FLOOR = 1;
    private static final int TRACK_LENGTH = 64;

    private static final float SOUTH = 0.0F;
    private static final float NORTH = 180.0F;

    private static final double DECK_HEIGHT = 1.94;
    private static final double TRUCK_HALF_WIDTH = 1.82;
    private static final double HOOD_HEIGHT = 1.75;
    private static final double JEEP_HALF_WIDTH = 1.47;

    /** The middle of a deck is so far behind the place of the truck, which looks south here. */
    private static final double DECK_BEHIND = 5.75;

    /** The middle of a hood is so far ahead of the place of the Jeep, which looks north here. */
    private static final double HOOD_AHEAD = 1.5;

    private static final double DECK_LANE = 5.5;
    private static final double HOOD_LANE = 17.5;
    private static final double BLOCK_LANE = 14.5;

    /** So long an animal has for its way. */
    private static final int WALK_TICKS = 200;

    private static final double NEAR = 0.05;

    private VehicleWalkOnGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Straight across, with no path ----

    public static void aCowWalksStraightAcrossAParkedVehicle(GameTestHelper helper) {
        walkStraightAcross(helper, VehicleWalkOnGameTests::cow);
    }

    public static void aChickenWalksStraightAcrossAParkedVehicle(GameTestHelper helper) {
        walkStraightAcross(helper, VehicleWalkOnGameTests::chicken);
    }

    public static void aGallimimusWalksStraightAcrossAParkedVehicle(GameTestHelper helper) {
        walkStraightAcross(helper, VehicleWalkOnGameTests::gallimimus);
    }

    private static void walkStraightAcross(GameTestHelper helper, Spawner spawner) {
        List<Crossing> crossings = Crossing.all(helper, spawner);
        helper.onEachTick(() -> crossings.forEach(Crossing::headForTheFarSide));
        helper.succeedWhen(() -> crossings.forEach(Crossing::assertIsAcross));
    }

    // ---- With a path to a player on the vehicle ----

    public static void aCowComesOntoAParkedVehicleToAPlayer(GameTestHelper helper) {
        comeOntoItToAPlayer(helper, VehicleWalkOnGameTests::cow);
    }

    public static void aChickenComesOntoAParkedVehicleToAPlayer(GameTestHelper helper) {
        comeOntoItToAPlayer(helper, VehicleWalkOnGameTests::chicken);
    }

    public static void aGallimimusComesOntoAParkedVehicleToAPlayer(GameTestHelper helper) {
        comeOntoItToAPlayer(helper, VehicleWalkOnGameTests::gallimimus);
    }

    /**
     * The player stands in the middle. This says only that the animal ends on the vehicle, not how
     * near it comes to him: the path knows no vehicle and goes along the ground below.
     */
    private static void comeOntoItToAPlayer(GameTestHelper helper, Spawner spawner) {
        List<Crossing> crossings = Crossing.all(helper, spawner);
        helper.startSequence()
                .thenWaitUntil(() -> crossings.forEach(Crossing::sendToThePlayer))
                .thenExecuteAfter(WALK_TICKS, () -> crossings.forEach(Crossing::assertStandsOnIt))
                .thenSucceed();
    }

    // ---- From the flat ground ----

    /**
     * Each animal walks against a truck and a Jeep of its own and jumps before it whenever it can.
     * In the same way it gets onto a single block. The chicken fits under the deck and stays there.
     */
    public static void fromFlatGroundNoAnimalGetsUp(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        List<Spawner> spawners =
                List.of(
                        VehicleWalkOnGameTests::cow,
                        VehicleWalkOnGameTests::chicken,
                        VehicleWalkOnGameTests::gallimimus);
        List<Climb> vehicles = new ArrayList<>();
        List<Climb> blocks = new ArrayList<>();
        for (int column = 0; column < spawners.size(); column++) {
            Spawner spawner = spawners.get(column);
            double x = 12.0 + 18.0 * column;
            VehicleEntity truck = truckAt(helper, x);
            DoubleSupplier side = () -> truck.getX() - TRUCK_HALF_WIDTH;
            vehicles.add(new Climb(helper, spawner, side, DECK_LANE, DECK_HEIGHT));
            VehicleEntity jeep = jeepAt(helper, x);
            side = () -> jeep.getX() - JEEP_HALF_WIDTH;
            vehicles.add(new Climb(helper, spawner, side, HOOD_LANE, HOOD_HEIGHT));
            helper.setBlock(BlockPos.containing(x, FLOOR, BLOCK_LANE), Blocks.STONE);
            double blockSide = helper.absoluteVec(new Vec3(x, FLOOR, BLOCK_LANE)).x;
            blocks.add(new Climb(helper, spawner, () -> blockSide, BLOCK_LANE, 1.0));
        }
        helper.onEachTick(() -> {
            vehicles.forEach(Climb::climb);
            blocks.forEach(Climb::climb);
        });
        helper.startSequence()
                .thenExecuteAfter(
                        WALK_TICKS,
                        () -> {
                            blocks.forEach(Climb::assertGotUp);
                            vehicles.forEach(Climb::assertStayedDown);
                        })
                .thenSucceed();
    }

    /** A heavy animal on the flat ground pushes the Jeep ahead of it and does not climb it. */
    public static void aTriceratopsStillShovesAParkedJeep(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        // A lane that the Jeep closes: in open land the animal goes round it.
        for (int z : new int[] {14, 23}) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(0, FLOOR, z, TRACK_LENGTH - 1, FLOOR + 3, z)) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
        VehicleEntity jeep = jeepAt(helper, 20.0);
        double start = jeep.getX();
        Mob triceratops =
                dinosaur(helper, EntityInit.TRICERATOPS.get(), new Vec3(12.5, FLOOR, HOOD_LANE));
        double ground = triceratops.getY();
        Vec3 goal = helper.absoluteVec(new Vec3(55.5, FLOOR, HOOD_LANE));
        double[] highest = {ground};
        helper.onEachTick(() -> highest[0] = Math.max(highest[0], triceratops.getY()));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                triceratops.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0),
                                "the Triceratops finds no way"))
                .thenWaitUntil(() -> {
                    double way = jeep.getX() - start;
                    helper.assertTrue(way > 1.5, "the Jeep went only " + way);
                })
                .thenExecute(() ->
                        VehicleContactGameTests.assertNear(
                                helper, highest[0], ground, NEAR, "the highest place of its feet"))
                .thenSucceed();
    }

    // ---- Scenes ----

    /** Puts an animal with no behaviours at a place in the test. */
    @FunctionalInterface
    private interface Spawner {
        Mob spawn(GameTestHelper helper, Vec3 place);
    }

    private static Mob cow(GameTestHelper helper, Vec3 place) {
        return helper.spawnWithNoFreeWill(EntityTypes.COW, place);
    }

    private static Mob chicken(GameTestHelper helper, Vec3 place) {
        return helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, place);
    }

    private static Mob gallimimus(GameTestHelper helper, Vec3 place) {
        return dinosaur(helper, EntityInit.GALLIMIMUS.get(), place);
    }

    private static Mob dinosaur(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 place) {
        Dinosaur animal = VehicleContactGameTests.adult(helper, type, place.x, place.z);
        animal.setPos(helper.absoluteVec(place));
        animal.setNoAi(false);
        animal.removeFreeWill();
        return animal;
    }

    /** Parks a truck with the middle of its deck in the lane of the decks. */
    private static VehicleEntity truckAt(GameTestHelper helper, double x) {
        return VehicleContactGameTests.truck(helper, x, DECK_LANE + DECK_BEHIND, SOUTH);
    }

    /** Parks a Jeep with the middle of its hood in the lane of the hoods. */
    private static VehicleEntity jeepAt(GameTestHelper helper, double x) {
        return VehicleContactGameTests.jeep(helper, x, HOOD_LANE + HOOD_AHEAD, NORTH);
    }

    /**
     * What an animal crosses, inside the test.
     *
     * @param topMiddle the middle of its top
     * @param dockHeight the height of the dock before it
     * @param blocks how many blocks go on behind the dock in place of a vehicle; 0 for a vehicle
     */
    private record Bridge(
            String name, Vec3 topMiddle, double halfWidth, double dockHeight, int blocks) {
        /** Returns where the dock ends: at the last whole block before the near side. */
        double dockEnd() {
            return Math.floor(topMiddle.x - halfWidth);
        }
    }

    /** One animal on its way from a dock over what stands beside it. */
    private static final class Crossing {
        private static final int DOCK_LENGTH = 8;

        /** A dock reaches so many blocks to each side of the block in its lane. */
        private static final int DOCK_ASIDE = 3;

        private static final double START_BEFORE = 2.5;
        private static final double GOAL_BEHIND = 8.5;

        /** The crossings over blocks are so much farther east than those over the vehicles. */
        private static final int TO_THE_BLOCKS = 30;

        private static final double PLAIN_HEIGHT = 2.0;

        private final GameTestHelper helper;
        private final Bridge bridge;
        private final Mob animal;
        private final Player player;
        private final Vec3 topMiddle;
        private final Vec3 goal;
        private boolean isSent;
        private boolean wasOnIt;

        private Crossing(GameTestHelper helper, Spawner spawner, Bridge bridge) {
            this.helper = helper;
            this.bridge = bridge;
            double end = bridge.dockEnd();
            double lane = bridge.topMiddle().z;
            double dockTop = FLOOR + bridge.dockHeight();
            animal = spawner.spawn(helper, new Vec3(end - START_BEFORE, dockTop, lane));
            player = helper.makeMockPlayer(GameType.SURVIVAL);
            topMiddle = helper.absoluteVec(bridge.topMiddle());
            player.setPos(topMiddle);
            goal = helper.absoluteVec(new Vec3(end + GOAL_BEHIND, FLOOR, lane));
            helper.onEachTick(() -> wasOnIt |= isOnIt());
        }

        /** The two crossings over blocks come first, so a fault of the scene shows as one. */
        private static List<Crossing> all(GameTestHelper helper, Spawner spawner) {
            VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
            Vec3 deck = new Vec3(14.0, FLOOR + DECK_HEIGHT, DECK_LANE);
            Vec3 hood = new Vec3(13.5, FLOOR + HOOD_HEIGHT, HOOD_LANE);
            truckAt(helper, deck.x);
            jeepAt(helper, hood.x);
            Vec3 plain = new Vec3(deck.x, FLOOR + PLAIN_HEIGHT, deck.z).add(TO_THE_BLOCKS, 0, 0);
            Vec3 snow = hood.add(TO_THE_BLOCKS, 0, 0);
            List<Bridge> bridges =
                    List.of(
                            new Bridge("blocks", plain, 2.0, PLAIN_HEIGHT, 4),
                            new Bridge("blocks", snow, 1.5, HOOD_HEIGHT, 3),
                            new Bridge("the truck", deck, TRUCK_HALF_WIDTH, PLAIN_HEIGHT, 0),
                            new Bridge("the Jeep", hood, JEEP_HALF_WIDTH, HOOD_HEIGHT, 0));

            List<Crossing> crossings = new ArrayList<>();
            for (Bridge bridge : bridges) {
                layDock(helper, bridge);
                crossings.add(new Crossing(helper, spawner, bridge));
            }
            return crossings;
        }

        private static void layDock(GameTestHelper helper, Bridge bridge) {
            // Seven layers of snow on a full block are as high as a hood.
            BlockState upper =
                    bridge.dockHeight() == PLAIN_HEIGHT
                            ? Blocks.STONE.defaultBlockState()
                            : Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 7);
            int end = (int) bridge.dockEnd();
            int lane = (int) bridge.topMiddle().z;
            for (int x = end - DOCK_LENGTH; x < end + bridge.blocks(); x++) {
                for (int z = lane - DOCK_ASIDE; z <= lane + DOCK_ASIDE; z++) {
                    helper.setBlock(new BlockPos(x, FLOOR, z), Blocks.STONE);
                    helper.setBlock(new BlockPos(x, FLOOR + 1, z), upper);
                }
            }
        }

        private void headForTheFarSide() {
            animal.getMoveControl().setWantedPosition(goal.x, animal.getY(), goal.z, 1.0);
        }

        /** Sends it once, as soon as it stands: before that it can plan no path. */
        private void sendToThePlayer() {
            isSent = isSent || animal.getNavigation().moveTo(player, 1.0);
            helper.assertTrue(isSent, text("finds no path"));
        }

        private boolean isOnIt() {
            return Math.abs(animal.getX() - topMiddle.x) < bridge.halfWidth()
                    && Math.abs(animal.getY() - topMiddle.y) < NEAR;
        }

        private void assertStandsOnIt() {
            helper.assertTrue(isOnIt(), text("does not stand on it"));
        }

        private void assertIsAcross() {
            helper.assertTrue(wasOnIt, text("did not come onto it"));
            helper.assertTrue(
                    animal.getX() > topMiddle.x + bridge.halfWidth(), text("is not across"));
        }

        private String text(String fault) {
            return "%s, over %s: %s, it is at %s from the middle of the top"
                    .formatted(
                            animal.getType().toShortString(),
                            bridge.name(),
                            fault,
                            animal.position().subtract(topMiddle));
        }
    }

    /** One animal on the flat ground that walks east against something and jumps before it. */
    private static final class Climb {
        private static final double START_BEFORE = 2.5;

        /** The wanted place lies so far behind the near side, so the animal jumps before it. */
        private static final double BEHIND_THE_SIDE = 0.3;

        /** An animal that touches the side is at most so much farther from it than its width. */
        private static final double TOUCHES = 0.1;

        private final GameTestHelper helper;
        private final Mob animal;
        private final DoubleSupplier side;
        private final double height;
        private final Vec3 start;
        private boolean wasUp;
        private boolean wasAtTheSide;

        /**
         * Puts an animal to the west of something.
         *
         * @param side where its near side is now, in the level: a cow shoves a vehicle away
         * @param lane the lane of the animal, inside the test
         * @param height the height of its top
         */
        private Climb(
                GameTestHelper helper,
                Spawner spawner,
                DoubleSupplier side,
                double lane,
                double height) {
            this.helper = helper;
            this.side = side;
            this.height = height;
            double x = side.getAsDouble() - helper.absoluteVec(Vec3.ZERO).x - START_BEFORE;
            animal = spawner.spawn(helper, new Vec3(x, FLOOR, lane));
            start = animal.position();
        }

        private void climb() {
            double near = side.getAsDouble();
            animal.getMoveControl()
                    .setWantedPosition(near + BEHIND_THE_SIDE, start.y + height, start.z, 1.0);
            wasUp |= animal.onGround() && animal.getY() > start.y + height - NEAR;
            wasAtTheSide |= animal.getX() > near - animal.getBbWidth() / 2.0 - TOUCHES;
        }

        private void assertGotUp() {
            helper.assertTrue(
                    wasUp, animal.getType().toShortString() + " did not get onto a block");
        }

        private void assertStayedDown() {
            String who = animal.getType().toShortString() + " at the top of " + height;
            helper.assertTrue(wasAtTheSide, who + " did not come to the vehicle");
            helper.assertFalse(wasUp, who + " got up");
        }
    }
}
