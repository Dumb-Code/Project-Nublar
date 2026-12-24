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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Where the light of the headlights stands in the air, how bright it is, and who gets it. */
class LightCellsTest {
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
                List.of(new BlockPos(0, 71, -5), new BlockPos(0, 71, -11), new BlockPos(0, 71, -17)),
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
        // in it. A step of 2 blocks lies under the first one, so that one stands on it.
        world.fill(80, 64, 212, 120, 68, 230);
        world.fill(80, 64, 205, 120, 65, 208);

        HeadlightField field = new HeadlightField();
        note(field, 1, VehicleSpec.JEEP, 100.5, 64.0, 200.5, 0.0F);
        field.step(world, world, 4, true, false);
        assertEquals(Set.of(new BlockPos(100, 66, 207)), world.lightBlocks());

        // With 3 blocks over the height of the lamps taken there is no place for it.
        world.fill(80, 66, 205, 120, 67, 208);
        note(field, 1, VehicleSpec.JEEP, 100.5, 64.0, 200.5, 0.0F);
        field.step(world, world, 4, true, false);
        assertEquals(Set.of(), world.lightBlocks());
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
                assertEquals(wanted, ahead, 2.2, "ahead at yaw " + yaw);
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
