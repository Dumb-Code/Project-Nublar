package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Where the light of the headlights stands in the air, how bright it is, and who gets it. */
class LightCellsTest {
    /** The cells of a Jeep at (100.5, 64, 200.5) that looks to the south. */
    private static final BlockPos NEAR = new BlockPos(100, 65, 207);

    private static final BlockPos MIDDLE = new BlockPos(100, 65, 213);
    private static final BlockPos FAR = new BlockPos(100, 65, 219);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void threeCellsAheadOfTheLampsAtTheirLevels() {
        // The lamps of a Jeep are 2.38 blocks ahead of its place and 1.43 above it. Yaw 0 looks to
        // the south (z grows) and yaw 90 to the west (x falls).
        assertEquals(
                List.of(
                        new BlockPos(100, 65, 207),
                        new BlockPos(100, 65, 213),
                        new BlockPos(100, 65, 219)),
                places(VehicleSpec.JEEP, 100.5, 64.0, 200.5, 0.0F));
        assertEquals(
                List.of(
                        new BlockPos(95, 65, 200),
                        new BlockPos(89, 65, 200),
                        new BlockPos(83, 65, 200)),
                places(VehicleSpec.JEEP, 100.5, 64.0, 200.5, 90.0F));
        assertEquals(
                new BlockPos(96, 65, 207),
                places(VehicleSpec.JEEP, 100.5, 64.0, 200.5, 30.0F).getFirst());

        // The lamps of a truck are 1.37 ahead and 1.36 up. It looks to the north.
        assertEquals(
                List.of(
                        new BlockPos(0, 71, -5),
                        new BlockPos(0, 71, -11),
                        new BlockPos(0, 71, -17)),
                places(VehicleSpec.TRUCK, 0.5, 70.0, 0.5, 180.0F));

        assertEquals(14, LightCells.level(0, false));
        assertEquals(13, LightCells.level(1, false));
        assertEquals(11, LightCells.level(2, false));
    }

    @Test
    void withTheSoftLightOnTheCellsHaveTheLevelsTenTenAndNine() {
        assertEquals(10, LightCells.level(0, true));
        assertEquals(10, LightCells.level(1, true));
        assertEquals(9, LightCells.level(2, true));
    }

    @Test
    void aCellInsideAWallIsLeftOut() {
        LightWorld world = new LightWorld();
        world.fill(80, 60, 190, 120, 63, 230);
        // A wall 5 blocks high from 12 blocks ahead of the Jeep on: the second and third cell are
        // in it. A stone, 2 blocks high, is where the first one would be: that one stands on it.
        world.fill(80, 64, 212, 120, 68, 230);
        world.fill(80, 64, 207, 120, 65, 208);

        HeadlightField field = new HeadlightField();
        note(field, 1, VehicleSpec.JEEP, 100.5, 64.0, 200.5, 0.0F);
        field.step(world, world, 4, true, false);
        assertEquals(Set.of(new BlockPos(100, 66, 207)), world.lightBlocks());

        // With 3 blocks over the height of the lamps taken it stands before the stone.
        world.fill(80, 66, 207, 120, 67, 208);
        note(field, 1, VehicleSpec.JEEP, 100.5, 64.0, 200.5, 0.0F);
        field.step(world, world, 4, true, false);
        assertEquals(Set.of(new BlockPos(100, 65, 206)), world.lightBlocks());
    }

    @Test
    void aWallEightBlocksAheadHidesTheCellsBehindIt() {
        LightWorld world = roadToTheSouth();
        HeadlightField field = new HeadlightField();
        assertEquals(Set.of(NEAR, MIDDLE, FAR), litCells(field, world));

        // One block thick, 5 high and 11 wide. The cells behind it stand in free air.
        world.fill(95, 64, 211, 105, 68, 211);
        for (int tick = 0; tick < 5; tick++) {
            litCells(field, world);
        }
        assertEquals(Set.of(NEAR), litCells(field, world));
        assertEquals(0, world.light(new BlockPos(100, 64, 230)), "the room behind the wall");

        // A window in the line of the lamps lets the light through again.
        world.serverPuts(new BlockPos(100, 65, 211), Blocks.GLASS.defaultBlockState());
        for (int tick = 0; tick < 10; tick++) {
            litCells(field, world);
        }
        assertEquals(Set.of(NEAR, MIDDLE, FAR), litCells(field, world));
    }

    /** The lamps of the Jeep are at z 202.88, in the block 202. */
    @Test
    void aCarTwoBlocksBeforeAWallHasOneCellInFrontOfIt() {
        LightWorld world = roadToTheSouth();
        // So high that no light comes over it.
        world.fill(80, 64, 205, 120, 80, 205);
        HeadlightField field = new HeadlightField();
        assertEquals(Set.of(new BlockPos(100, 65, 204)), litCells(field, world));
        assertEquals(14, world.light(new BlockPos(100, 65, 204)), "at the wall");
        assertEquals(0, world.light(new BlockPos(100, 65, 206)), "behind it");
    }

    @Test
    void theCellBeforeAWallStandsInTheAirAndNotInAFence() {
        LightWorld world = roadToTheSouth();
        world.fill(80, 64, 206, 120, 80, 206);
        BlockPos fence = new BlockPos(100, 65, 205);
        world.serverPuts(fence, Blocks.OAK_FENCE.defaultBlockState());
        HeadlightField field = new HeadlightField();
        assertEquals(Set.of(fence.north()), litCells(field, world));
        assertEquals(Blocks.OAK_FENCE.defaultBlockState(), world.block(fence), "the fence stays");
    }

    @Test
    void lampsThatTouchAWallPutNoCellBehindIt() {
        LightWorld world = roadToTheSouth();
        world.fill(80, 64, 203, 120, 68, 203);
        HeadlightField field = new HeadlightField();
        assertEquals(Set.of(new BlockPos(100, 65, 202)), litCells(field, world));

        // The lamps in the wall itself, as after a push: no cell at all.
        world.fill(80, 64, 202, 120, 68, 202);
        assertEquals(Set.of(), litCells(field, world));
    }

    @Test
    void creepingUpToAWallMovesTheNearestCellByNoMoreThanAStep() {
        for (int wall = 215; wall <= 218; wall++) {
            LightWorld world = roadToTheSouth();
            world.fill(80, 64, wall, 120, 68, wall + 1);
            HeadlightField field = new HeadlightField();
            // The nearest cell is always the one with the lowest z.
            int before = 207;
            for (double z = 200.5; z < wall - 2.9; z += 0.1) {
                note(field, 1, VehicleSpec.JEEP, 100.5, 64.0, z, 0.0F);
                field.step(world, world, 4, true, false);
                int now = world.lightBlocks().stream().mapToInt(BlockPos::getZ).min().orElseThrow();
                assertTrue(now >= before && now <= before + 2, "from " + before + " to " + now);
                assertTrue(now < wall, now + " is behind the wall at " + wall);
                before = now;
            }
            assertEquals(Set.of(new BlockPos(100, 65, wall - 1)), world.lightBlocks());
        }
    }

    @Test
    void leavesGlassAndFencesHideNoCell() {
        for (Block block : List.of(Blocks.OAK_LEAVES, Blocks.GLASS, Blocks.OAK_FENCE)) {
            LightWorld world = roadToTheSouth();
            for (int up = 64; up < 68; up++) {
                world.serverPuts(new BlockPos(100, up, 205), block.defaultBlockState());
            }
            assertEquals(
                    Set.of(NEAR, MIDDLE, FAR),
                    litCells(new HeadlightField(), world),
                    () -> block + " hides a cell");
        }
    }

    @Test
    void theCellBehindTheEdgeOfAHillIsLeftOut() {
        LightWorld world = roadToTheSouth();
        // A ridge 3 blocks high between the second and the third cell.
        world.fill(80, 64, 215, 120, 66, 216);
        assertEquals(Set.of(NEAR, MIDDLE), litCells(new HeadlightField(), world));
    }

    /** The hill is of whole blocks and rises 1 block in 2: its steps are as high as the lamps. */
    @Test
    void theNearestCellStaysOnTheWayUpAHill() {
        for (VehicleSpec spec : List.of(VehicleSpec.JEEP, VehicleSpec.TRUCK)) {
            LightWorld world = roadToTheSouth();
            for (int step = 1; step <= 20; step++) {
                world.fill(90, 63 + step, 198 + 2 * step, 110, 63 + step, 240);
            }
            HeadlightField field = new HeadlightField();
            for (double z = 204.0; z < 222.0; z += 0.3) {
                double driven = z;
                double y = 64.0 + (z - 200.0) / 2.0;
                note(field, 1, spec, 100.5, y, z, 0.0F).pitch = Math.atan(0.5);
                field.step(world, world, 4, true, false);
                assertFalse(world.lightBlocks().isEmpty(), () -> spec + " is dark at " + driven);
            }
        }
    }

    /** The post stands in the way for one tick; the light then comes back once and stays. */
    @Test
    void aPostThatPassesMakesNoCellFlicker() {
        LightWorld world = roadToTheSouth();
        HeadlightField field = new HeadlightField();
        litCells(field, world);
        // It is looked for when the car looks again, or when it drives on and the cells move.
        BlockPos post = new BlockPos(100, 65, 204);
        world.serverPuts(post, Blocks.OAK_LOG.defaultBlockState());
        int ticks = 0;
        while (litCells(field, world).size() == 3) {
            ticks++;
            assertTrue(ticks < 5, "a post in the way hides the cells within 5 ticks");
        }
        assertEquals(Set.of(post.north()), litCells(field, world), "the nearest one steps back");

        world.serverPuts(post, Blocks.AIR.defaultBlockState());
        List<Integer> litPerTick = new ArrayList<>();
        for (int tick = 0; tick < 11; tick++) {
            litPerTick.add(litCells(field, world).size());
        }
        // The car looks again in the fourth tick, and the far cells are lit in the fifth tick of
        // those in which they are seen.
        assertEquals(List.of(1, 1, 1, 1, 1, 1, 1, 3, 3, 3, 3), litPerTick);
        assertEquals(Set.of(NEAR, MIDDLE, FAR), world.lightBlocks());
    }

    /** Returns a flat road of stone with its top at 64. */
    private static LightWorld roadToTheSouth() {
        LightWorld world = new LightWorld();
        world.fill(80, 60, 190, 120, 63, 240);
        return world;
    }

    /** Runs a tick of a Jeep that stands on this road, and returns its cells. */
    private static Set<BlockPos> litCells(HeadlightField field, LightWorld world) {
        note(field, 1, VehicleSpec.JEEP, 100.5, 64.0, 200.5, 0.0F);
        field.step(world, world, 4, true, false);
        return world.lightBlocks();
    }

    /** The game builds the land around the light anew for each move: three at once cost one. */
    @Test
    void theCellsOfACarMoveInTheSameTick() {
        for (int yaw = 0; yaw < 360; yaw += 15) {
            List<BlockPos> before = null;
            int moves = 0;
            for (int tick = 0; tick < 40; tick++) {
                double way = 1.4 * tick;
                List<BlockPos> now =
                        places(
                                VehicleSpec.JEEP,
                                100.3 + VehicleSpec.offsetX(way, 0.0, yaw),
                                64.0,
                                200.4 + VehicleSpec.offsetZ(way, 0.0, yaw),
                                yaw);
                if (before != null && !now.equals(before)) {
                    moves++;
                    for (int cell = 0; cell < 3; cell++) {
                        assertFalse(now.get(cell).equals(before.get(cell)), yaw + " degrees");
                    }
                }
                before = now;
            }
            assertTrue(moves >= 18, yaw + " degrees: " + moves + " moves");
        }
    }

    @Test
    void aCellMovesOnlyWhenItsBlockChanges() {
        for (float yaw : new float[] {0.0F, 90.0F, 180.0F, -90.0F}) {
            List<BlockPos> before = places(VehicleSpec.JEEP, 100.5, 64.0, 200.5, yaw);
            int moves = 0;
            // 20 blocks in steps of a tenth of a block.
            for (int step = 1; step <= 200; step++) {
                double way = step * 0.1;
                List<BlockPos> now =
                        places(
                                VehicleSpec.JEEP,
                                100.5 + VehicleSpec.offsetX(way, 0.0, yaw),
                                64.0,
                                200.5 + VehicleSpec.offsetZ(way, 0.0, yaw),
                                yaw);
                if (!now.equals(before)) {
                    moves++;
                    for (int cell = 0; cell < 3; cell++) {
                        assertEquals(2, before.get(cell).distManhattan(now.get(cell)));
                    }
                }
                before = now;
            }
            assertEquals(10, moves, "moves on 20 blocks at yaw " + yaw);
        }
    }

    @Test
    void aCellStandsInTheMiddleOfTheLightAtEveryYaw() {
        for (int yaw = 0; yaw < 360; yaw += 3) {
            List<BlockPos> places = places(VehicleSpec.TRUCK, 7.3, 64.0, -3.8, yaw);
            for (int cell = 0; cell < 3; cell++) {
                double x = places.get(cell).getX() + 0.5 - 7.3;
                double z = places.get(cell).getZ() + 0.5 + 3.8;
                double ahead = VehicleSpec.forwardOf(x, z, yaw) - 1.37;
                double wanted = 4.0 + 6.0 * cell;
                // Half a step of 2 blocks and half a block, on a slanting way.
                assertEquals(wanted, ahead, 2.7, "ahead at yaw " + yaw);
                assertEquals(0.0, VehicleSpec.leftOf(x, z, yaw), 1.0, "aside at yaw " + yaw);
            }
        }
    }

    @Test
    void onlyTheNearestFourCarsGetCells() {
        List<LightCells.Car> cars = new ArrayList<>();
        for (int id = 1; id <= 6; id++) {
            // Car 6 is the nearest one, 10 blocks away, and car 1 the farthest, 60.
            cars.add(car(id, 70.0 - 10.0 * id, false));
        }
        LightCells.rank(cars, 4);
        assertEquals(List.of(3, 4, 5, 6), ranked(cars));
        LightCells.rank(cars, 0);
        assertEquals(List.of(), ranked(cars));
        LightCells.rank(cars, 16);
        assertEquals(List.of(1, 2, 3, 4, 5, 6), ranked(cars));
    }

    @Test
    void theOwnCarComesFirst() {
        List<LightCells.Car> cars =
                List.of(car(1, 5.0, false), car(2, 6.0, false), car(3, 90.0, true));
        LightCells.rank(cars, 1);
        assertEquals(List.of(3), ranked(cars));
        LightCells.rank(cars, 2);
        assertEquals(List.of(1, 3), ranked(cars));
    }

    @Test
    void twoCarsSideBySideDoNotTakeTheLightFromEachOther() {
        LightCells.Car left = car(1, 30.0, false);
        LightCells.Car right = car(2, 30.5, false);
        List<LightCells.Car> cars = List.of(left, right);
        LightCells.rank(cars, 1);
        assertTrue(left.ranked);
        for (int tick = 0; tick < 20; tick++) {
            left.distance = 30.0 + 2.0 * (tick % 2);
            LightCells.rank(cars, 1);
            assertTrue(left.ranked, "tick " + tick);
        }
        left.distance = 32.6;
        LightCells.rank(cars, 1);
        assertFalse(left.ranked);
        assertTrue(right.ranked);
    }

    @Test
    void theRealLightGoesToTheTwoNearestAndTheOwnCarIsAlwaysOneOfThem() {
        List<LightCells.Car> cars =
                List.of(
                        car(1, 5.0, false),
                        car(2, 9.0, false),
                        car(3, 13.0, false),
                        car(4, 17.0, false),
                        car(5, 90.0, false));
        LightCells.rank(cars, 4);
        LightCells.rankRealLight(cars, 2);
        assertEquals(List.of(1, 2, 3, 4), ranked(cars));
        assertEquals(List.of(1, 2), withRealLight(cars));

        cars.get(4).own = true;
        LightCells.rank(cars, 4);
        LightCells.rankRealLight(cars, 2);
        assertEquals(List.of(1, 2, 3, 5), ranked(cars));
        assertEquals(List.of(1, 5), withRealLight(cars));
    }

    @Test
    void withFewerCarsThanTwoTheRealLightHasFewerToo() {
        List<LightCells.Car> cars =
                List.of(car(1, 5.0, false), car(2, 9.0, false), car(3, 40.0, true));
        LightCells.rank(cars, 1);
        LightCells.rankRealLight(cars, 2);
        assertEquals(List.of(3), withRealLight(cars), "headlight_cars 1: only the own car");
        LightCells.rank(cars, 0);
        LightCells.rankRealLight(cars, 2);
        assertEquals(List.of(), withRealLight(cars), "headlight_cars 0");

        List<LightCells.Car> alone = List.of(car(4, 5.0, false));
        LightCells.rank(alone, 4);
        LightCells.rankRealLight(alone, 2);
        assertEquals(List.of(4), withRealLight(alone));
    }

    /** The second and the third car change places in each tick, by up to 2 blocks. */
    @Test
    void theRealLightDoesNotGoToAndFroBetweenTwoCars() {
        LightCells.Car second = car(2, 20.0, false);
        LightCells.Car third = car(3, 20.5, false);
        List<LightCells.Car> cars = List.of(car(1, 5.0, true), second, third, car(4, 21.0, false));
        for (int tick = 0; tick < 20; tick++) {
            second.distance = 20.0 + 2.0 * (tick % 2);
            LightCells.rank(cars, 4);
            LightCells.rankRealLight(cars, 2);
            assertEquals(List.of(1, 2), withRealLight(cars), "tick " + tick);
        }
        // Now the third one is nearer by more than 2 blocks, and keeps the light in its turn.
        second.distance = 22.6;
        LightCells.rank(cars, 4);
        LightCells.rankRealLight(cars, 2);
        assertEquals(List.of(1, 3), withRealLight(cars));
        second.distance = 19.0;
        LightCells.rank(cars, 4);
        LightCells.rankRealLight(cars, 2);
        assertEquals(List.of(1, 3), withRealLight(cars));
    }

    @Test
    void theHazeSwellsAndFadesWithinTenTicks() {
        LightCells.Car car = car(1, 5.0, true);
        car.thicken(false);
        assertEquals(0.0F, car.haze(1.0F));
        car.thicken(true);
        assertEquals(0.0F, car.haze(0.0F), 1.0E-6F);
        assertEquals(0.05F, car.haze(0.5F), 1.0E-6F);
        for (int tick = 0; tick < 12; tick++) {
            car.thicken(true);
        }
        assertEquals(1.0F, car.haze(0.0F), 1.0E-6F);
        car.thicken(false);
        assertEquals(0.9F, car.haze(1.0F), 1.0E-6F);

        LightCells.Car inTheRain = car(2, 5.0, false);
        inTheRain.thicken(true);
        assertEquals(1.0F, inTheRain.haze(0.0F), "a car that comes into view in the rain");
    }

    private static LightCells.Car car(int id, double blocksAway, boolean own) {
        LightCells.Car car = new LightCells.Car(id, VehicleSpec.JEEP.headlight());
        car.distance = blocksAway;
        car.own = own;
        return car;
    }

    private static List<Integer> ranked(List<LightCells.Car> cars) {
        return cars.stream().filter(car -> car.ranked).map(car -> car.id).toList();
    }

    private static List<Integer> withRealLight(List<LightCells.Car> cars) {
        return cars.stream().filter(car -> car.hasRealLight).map(car -> car.id).toList();
    }

    private static List<BlockPos> places(
            VehicleSpec spec, double x, double y, double z, float yaw) {
        LightCells.Car car = new LightCells.Car(1, spec.headlight());
        car.x = x;
        car.y = y;
        car.z = z;
        car.yaw = yaw;
        List<BlockPos> places = new ArrayList<>();
        for (int cell = 0; cell < 3; cell++) {
            BlockPos.MutableBlockPos place = new BlockPos.MutableBlockPos();
            LightCells.place(car, cell, place);
            places.add(place.immutable());
        }
        return places;
    }

    /** Tells a field about a car with its lights on, as the tick of the car does. */
    @SuppressWarnings("checkstyle:parameternumber")
    static LightCells.Car note(
            HeadlightField field,
            int id,
            VehicleSpec spec,
            double x,
            double y,
            double z,
            float yaw) {
        LightCells.Car car = field.car(id, spec.headlight());
        car.x = x;
        car.y = y;
        car.z = z;
        car.yaw = yaw;
        return car;
    }
}
