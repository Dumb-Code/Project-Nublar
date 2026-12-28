package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The light on the body of a vehicle at night, in a small world with the game's own light engine:
 * it stays the same while the cells of the headlights jump on ahead, whoever they belong to, and
 * the light of the world still comes through. Every run has a twin world with no headlight.
 */
class BodyLightTest {
    /** The top of the road. */
    private static final int GROUND = 64;

    private static final int TICKS = 200;
    private static final int FRAMES_PER_TICK = 3;
    private static final double TICKS_PER_SECOND = 20.0;

    /** The way of a Jeep at top speed in that time, and what its headlights reach beyond. */
    private static final double LONGEST_DRIVE = 310.0;

    /** The two cars. */
    private static final int A = 1;

    private static final int B = 2;

    /** The road is this wide to each side of its middle, and lamps stand one block beside it. */
    private static final int HALF_WIDTH = 2;

    /** Every drive on a dark road, made once for the tests that read it. */
    private static List<Run> darkRuns = List.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        darkRuns = darkRuns();
    }

    // ---- The roads ----

    /** What lies on a road, and where: in blocks along it. */
    private enum Road {
        FLAT,
        /** One block up. */
        KERB,
        /** One block up for each two blocks on. */
        HILL,
        /** Six blocks high. No car goes through it. */
        WALL;

        private static final double KERB_AT = 30.0;
        private static final double HILL_AT = 20.0;
        private static final double WALL_AT = 40.0;

        /** Returns how many blocks lie on the road at a place. */
        private int blocks(double way) {
            return switch (this) {
                case FLAT -> 0;
                case KERB -> way < KERB_AT ? 0 : 1;
                case HILL -> (int) slope(way);
                case WALL -> way < WALL_AT ? 0 : 6;
            };
        }

        /** Returns the height of a wheel: it goes up the hill as on a ramp. */
        private double wheelUp(double way) {
            return this == HILL ? slope(way) : blocks(way);
        }

        private static double slope(double way) {
            return Math.max(0.0, (way - HILL_AT) / 2.0);
        }
    }

    /** A straight way over the land from a place. */
    private record Route(Road road, float yaw, double startX, double startZ) {
        /** Makes a way that starts near the middle of the world. */
        static Route of(Road road, float yaw) {
            return new Route(road, yaw, 0.3, 0.4);
        }

        /** Makes a way that crosses this one from its left to its right. */
        Route crossedBy(Road other, double way, double otherWay) {
            float across = yaw + 90.0F;
            return new Route(
                    other,
                    across,
                    x(way, 0.0) - VehicleSpec.offsetX(otherWay, 0.0, across),
                    z(way, 0.0) - VehicleSpec.offsetZ(otherWay, 0.0, across));
        }

        double x(double way, double left) {
            return startX + VehicleSpec.offsetX(way, left, yaw);
        }

        double z(double way, double left) {
            return startZ + VehicleSpec.offsetZ(way, left, yaw);
        }

        BlockPos block(double way, double left, int up) {
            return BlockPos.containing(x(way, left), GROUND + up, z(way, left));
        }

        /** Lays the road from behind its start up to a place. */
        void lay(LightWorld world, double end) {
            for (double way = -14.0; way < end; way += 1.0) {
                BlockPos low = block(way, 0.0, -2);
                int top = GROUND - 1 + road.blocks(way);
                world.fill(
                        low.getX() - HALF_WIDTH,
                        low.getY(),
                        low.getZ() - HALF_WIDTH,
                        low.getX() + HALF_WIDTH,
                        top,
                        low.getZ() + HALF_WIDTH);
            }
        }
    }

    /** A vehicle on a road, as the client has it. */
    private static final class TestCar {
        private final int id;
        private final VehicleSpec spec;
        private final double eyeUp;
        private final BodyLight.Held held = new BodyLight.Held();
        private double x;
        private double y;
        private double z;
        private float yaw;
        private double pitch;
        private double oldX;
        private double oldY;
        private double oldZ;

        TestCar(int id, VehicleKind kind) {
            this.id = id;
            spec = kind.spec();
            eyeUp = EntityDimensions.scalable(spec.mainWidth(), spec.mainHeight()).eyeHeight();
        }

        /** Puts the car on a road; it was there one tick ago too. */
        TestCar at(Route route, double way) {
            drive(route, way);
            oldX = x;
            oldY = y;
            oldZ = z;
            return this;
        }

        /** Drives the car to a place in one tick. */
        void drive(Route route, double way) {
            oldX = x;
            oldY = y;
            oldZ = z;
            double front = way + spec.wheelForward()[0];
            double rear = way + spec.rearPoint();
            double frontUp = route.road().wheelUp(front);
            double rearUp = route.road().wheelUp(rear);
            pitch = Math.atan2(frontUp - rearUp, front - rear);
            x = route.x(way, 0.0);
            y = GROUND + Mth.lerp((way - rear) / (front - rear), rearUp, frontUp);
            z = route.z(way, 0.0);
            yaw = route.yaw();
        }

        /** The car has its lights on in this tick. */
        void shine(HeadlightField field) {
            LightCellsTest.note(field, id, spec, x, y, z, yaw).pitch = pitch;
        }

        /** Returns the block in which the game looks for the light of the car in a frame. */
        BlockPos probe(int frame) {
            double part = (double) frame / FRAMES_PER_TICK;
            return BlockPos.containing(
                    Mth.lerp(part, oldX, x),
                    Mth.lerp(part, oldY, y) + eyeUp,
                    Mth.lerp(part, oldZ, z));
        }
    }

    /** A road at night with the headlights of the cars, and its twin with no headlight. */
    private static final class Night {
        private final Route route;
        private final HeadlightField field = new HeadlightField();
        private final LightWorld world = new LightWorld();
        private final LightWorld twin = new LightWorld();
        private boolean realLight = true;
        private boolean softLight = true;

        Night(Route route, double end) {
            this.route = route;
            lay(route, end);
        }

        void lay(Route road, double end) {
            road.lay(world, end);
            road.lay(twin, end);
        }

        void lamp(BlockPos pos, int level) {
            var block = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level);
            world.serverPuts(pos, block);
            twin.serverPuts(pos, block);
        }

        /** Stands a lamp beside the road, at the height of the lamps of a car. */
        void lampBeside(double way, int level) {
            int up = 1 + route.road().blocks(way);
            lamp(route.block(way, HALF_WIDTH + 1.0, up), level);
        }

        void step() {
            field.step(world, world, 4, realLight, softLight);
        }

        int found(TestCar car, int frame) {
            return world.light(car.probe(frame));
        }

        /** Returns the light that the world gives to a car with no headlight anywhere. */
        int twin(TestCar car, int frame) {
            return twin.light(car.probe(frame));
        }

        int drawn(TestCar car, int frame) {
            BlockPos probe = car.probe(frame);
            return BodyLight.drawn(
                    car.held,
                    probe,
                    world.light(probe),
                    field.strongestAt(probe),
                    field.glowOf(car.id));
        }

        int glow() {
            return LightCells.level(0, softLight);
        }
    }

    // ---- The car with its own lights on ----

    /** One drive of 200 ticks on a dark road. */
    private record Run(
            VehicleKind kind,
            Route route,
            double speed,
            boolean softLight,
            int foundChanges,
            int drawnChanges,
            int mostOwnShare) {}

    private static double[] speeds(VehicleKind kind) {
        return switch (kind) {
            case JEEP -> new double[] {4.0, 14.0, 28.0};
            case TRUCK -> new double[] {4.0, 10.0, 20.0};
        };
    }

    /** Returns where a car is that drives at a speed and stops before the wall. */
    private static double way(Road road, VehicleSpec spec, double speed, int tick) {
        double way = speed / TICKS_PER_SECOND * tick;
        // At a slanting wall the blocks of its front stand up to so much nearer.
        double stop = Road.WALL_AT - spec.nose() - 3.0;
        return road == Road.WALL ? Math.min(way, stop) : way;
    }

    /** Drives a car down a dark road. The road is dark again afterwards. */
    private static Run run(Night night, VehicleKind kind, double speed, boolean softLight) {
        night.softLight = softLight;
        TestCar car = new TestCar(A, kind).at(night.route, 0.0);
        int foundBefore = -1;
        int drawnBefore = -1;
        int foundChanges = 0;
        int drawnChanges = 0;
        int mostOwnShare = 0;
        for (int tick = 0; tick < TICKS; tick++) {
            car.drive(night.route, way(night.route.road(), car.spec, speed, tick));
            car.shine(night.field);
            night.step();
            for (int frame = 0; frame < FRAMES_PER_TICK; frame++) {
                int found = night.found(car, frame);
                int drawn = night.drawn(car, frame);
                foundChanges += foundBefore >= 0 && found != foundBefore ? 1 : 0;
                drawnChanges += drawnBefore >= 0 && drawn != drawnBefore ? 1 : 0;
                mostOwnShare = Math.max(mostOwnShare, found - night.twin(car, frame));
                foundBefore = found;
                drawnBefore = drawn;
            }
        }
        // The car is gone, and its cells with it.
        night.step();
        assertEquals(0, night.found(car, 0), "the road is not dark again");
        return new Run(
                kind, night.route, speed, softLight, foundChanges, drawnChanges, mostOwnShare);
    }

    /** Every drive on a dark road: both kinds, 8 headings, 3 speeds, each road, both settings. */
    private static List<Run> darkRuns() {
        List<Run> runs = new ArrayList<>();
        for (Road road : Road.values()) {
            for (int heading = 0; heading < 8; heading++) {
                Night night = new Night(Route.of(road, heading * 45.0F), LONGEST_DRIVE);
                for (VehicleKind kind : VehicleKind.values()) {
                    for (double speed : speeds(kind)) {
                        runs.add(run(night, kind, speed, true));
                        runs.add(run(night, kind, speed, false));
                    }
                }
            }
        }
        return runs;
    }

    /** What the rule is for: the light engine itself gives the car another light all the time. */
    @Test
    void withNoRuleTheProbeLightChanges() {
        for (Run run : darkRuns) {
            if (run.route().road() == Road.FLAT && run.speed() == speeds(run.kind())[2]) {
                assertTrue(run.foundChanges() > 0, run.toString());
            }
        }
    }

    @Test
    void theBodyKeepsOneLightOnADarkRoad() {
        for (Run run : darkRuns) {
            assertEquals(0, run.drawnChanges(), run.toString());
        }
    }

    @Test
    void theGlowIsTheMostThatTheOwnCellsGive() {
        for (boolean softLight : new boolean[] {true, false}) {
            int glow = LightCells.level(0, softLight);
            int most = 0;
            for (Run run : darkRuns) {
                if (run.softLight() == softLight) {
                    assertTrue(run.mostOwnShare() <= glow, run.toString());
                    most = Math.max(most, run.mostOwnShare());
                }
            }
            assertEquals(glow, most, "no cell ever comes as near as the glow says");
        }
    }

    /** With the soft light. The real light alone is as bright as a lamp beside the car. */
    @Test
    void aStrongLampStillLightsTheCar() {
        for (VehicleKind kind : VehicleKind.values()) {
            Night night = new Night(Route.of(Road.FLAT, 0.0F), 60.0);
            night.lampBeside(20.0, 15);
            int[] brighter = {0};
            TestCar car = new TestCar(A, kind).at(night.route, 0.0);
            for (int tick = 0; tick < 100; tick++) {
                car.drive(night.route, 0.4 * tick);
                car.shine(night.field);
                night.step();
                eachFrame(frame -> {
                    int twin = night.twin(car, frame);
                    int drawn = night.drawn(car, frame);
                    assertEquals(Math.max(twin, night.glow()), drawn, "in frame " + frame);
                    brighter[0] += twin > night.glow() ? 1 : 0;
                });
            }
            assertTrue(brighter[0] > 0, "the lamp is never brighter than the glow");
        }
    }

    @Test
    void theBodyIsNeverDarkerThanWithNoHeadlights() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (Road road : List.of(Road.FLAT, Road.KERB, Road.HILL)) {
                Night night = new Night(Route.of(road, 45.0F), 70.0);
                for (double way = 4.0; way < 60.0; way += 12.0) {
                    night.lampBeside(way, 3);
                    night.lampBeside(way + 6.0, 14);
                }
                TestCar car = new TestCar(A, kind).at(night.route, 0.0);
                for (int tick = 0; tick < 50; tick++) {
                    car.drive(night.route, tick);
                    if (tick % 20 < 10) {
                        car.shine(night.field);
                    }
                    night.step();
                    assertNotDarkerThanTwin(night, car);
                }
            }
        }
    }

    @Test
    void withItsLightsOffAndNoOtherCarNearNothingChanges() {
        for (boolean lightsOn : new boolean[] {true, false}) {
            Night night = new Night(Route.of(Road.KERB, 0.0F), 60.0);
            // The switch in the settings is off, or the lights of the car are.
            night.realLight = !lightsOn;
            TestCar far = new TestCar(B, VehicleKind.TRUCK).at(night.route, -60.0);
            night.lampBeside(10.0, 3);
            night.lampBeside(25.0, 12);
            TestCar car = new TestCar(A, VehicleKind.JEEP).at(night.route, 0.0);
            for (int tick = 0; tick < 100; tick++) {
                car.drive(night.route, 0.5 * tick);
                far.shine(night.field);
                if (lightsOn) {
                    car.shine(night.field);
                }
                night.step();
                eachFrame(frame -> assertEquals(night.found(car, frame), night.drawn(car, frame)));
            }
        }
    }

    // ---- The car in the beam of another one ----

    /** Car B stands 8 blocks ahead of car A, in the dark and with a little light of a lamp. */
    @Test
    void theBeamOfAnotherCarDoesNotLightAParkedOne() {
        for (int lampLight : new int[] {0, 3}) {
            for (Road road : List.of(Road.FLAT, Road.KERB, Road.HILL)) {
                Night night = new Night(Route.of(road, 0.0F), 70.0);
                TestCar b = new TestCar(B, VehicleKind.JEEP).at(night.route, 30.0);
                if (lampLight > 0) {
                    night.lamp(b.probe(0).east(), lampLight + 1);
                }
                TestCar a = new TestCar(A, VehicleKind.JEEP).at(night.route, 22.0);
                int[] inBeam = {0};
                for (int tick = 0; tick < 80; tick++) {
                    if (tick / 20 % 2 == 1) {
                        a.shine(night.field);
                    }
                    night.step();
                    inBeam[0] += assertDrawnAsTwin(night, b);
                }
                for (int tick = 0; tick < 40; tick++) {
                    a.drive(night.route, 22.0 + tick);
                    a.shine(night.field);
                    night.step();
                    inBeam[0] += assertDrawnAsTwin(night, b);
                }
                assertTrue(inBeam[0] > 0, "the beam never comes to the other car");
            }
        }
    }

    @Test
    void aVehicleFirstSeenInsideABeamOnlyGetsDarker() {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 80.0);
        TestCar b = new TestCar(B, VehicleKind.TRUCK).at(night.route, 40.0);
        TestCar a = new TestCar(A, VehicleKind.JEEP).at(night.route, 20.0);
        int[] before = {-1};
        for (int tick = 0; tick <= 100; tick++) {
            a.drive(night.route, 20.0 + 0.4 * tick);
            a.shine(night.field);
            night.step();
            eachFrame(frame -> {
                int drawn = night.drawn(b, frame);
                if (before[0] < 0) {
                    assertEquals(night.found(b, frame), drawn);
                    assertTrue(drawn > night.twin(b, frame), "the beam is not there yet");
                } else {
                    assertTrue(drawn <= before[0], "from " + before[0] + " to " + drawn);
                }
                assertTrue(drawn >= night.twin(b, frame));
                before[0] = drawn;
            });
        }
    }

    /** Car B drives across the beam of car A, from the dark to a lamp. */
    @Test
    void aVehicleThatDrivesIntoLampLightInsideABeamIsNeverBelowTheReference() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (Road road : List.of(Road.FLAT, Road.KERB, Road.HILL)) {
                for (double speed : new double[] {4.0, 28.0}) {
                    driveAcross(kind, road, speed);
                }
            }
        }
    }

    private static void driveAcross(VehicleKind kind, Road road, double speed) {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 40.0);
        Route across = night.route.crossedBy(road, 9.0, 24.0);
        night.lay(across, 50.0);
        BlockPos lamp = across.block(34.0, HALF_WIDTH + 1.0, 1 + road.blocks(34.0));
        night.lamp(lamp, 12);
        TestCar a = new TestCar(A, VehicleKind.JEEP).at(night.route, 0.0);
        TestCar b = new TestCar(B, kind).at(across, 14.0);
        int before = 0;
        BlockPos probeBefore = b.probe(0);
        int mostTwin = 0;
        for (double way = 14.0; way <= 34.0; way += speed / TICKS_PER_SECOND) {
            b.drive(across, way);
            a.shine(night.field);
            night.step();
            for (int frame = 0; frame < FRAMES_PER_TICK; frame++) {
                String when = kind + " on " + road + " at " + way;
                int drawn = night.drawn(b, frame);
                int twin = night.twin(b, frame);
                int blocks = b.probe(frame).distManhattan(probeBefore);
                assertTrue(drawn >= twin, () -> when + " is too dark: " + drawn);
                assertTrue(
                        drawn <= before + blocks,
                        when + " gets lighter from " + before + " to " + drawn);
                before = drawn;
                probeBefore = b.probe(frame);
                mostTwin = Math.max(mostTwin, twin);
            }
        }
        assertTrue(mostTwin > 5, "the lamp gives only " + mostTwin);
    }

    /** The own glow hides the beam. When car B puts its lights out, it is as dark as the world. */
    @Test
    void withItsOwnLightsOnTheOtherBeamChangesNothing() {
        for (boolean softLight : new boolean[] {true, false}) {
            Night night = new Night(Route.of(Road.FLAT, 0.0F), 50.0);
            Night alone = new Night(night.route, 50.0);
            night.softLight = softLight;
            alone.softLight = softLight;
            TestCar a = new TestCar(A, VehicleKind.JEEP).at(night.route, 0.0);
            TestCar b = new TestCar(B, VehicleKind.JEEP).at(night.route, 8.0);
            night.step();
            assertDrawnAsTwin(night, b);
            for (int tick = 0; tick < 60; tick++) {
                if (tick / 20 == 1) {
                    a.shine(night.field);
                }
                b.shine(night.field);
                b.shine(alone.field);
                night.step();
                alone.step();
                eachFrame(frame ->
                        assertEquals(
                                Math.max(alone.found(b, frame), night.glow()),
                                night.drawn(b, frame)));
            }
            a.shine(night.field);
            night.step();
            assertEquals(1, assertDrawnAsTwin(night, b), "the beam is not at the other car");
        }
    }

    // ---- Help ----

    private static void eachFrame(IntConsumer look) {
        for (int frame = 0; frame < FRAMES_PER_TICK; frame++) {
            look.accept(frame);
        }
    }

    private static void assertNotDarkerThanTwin(Night night, TestCar car) {
        eachFrame(frame -> {
            int drawn = night.drawn(car, frame);
            int twin = night.twin(car, frame);
            assertTrue(drawn >= twin, () -> "drawn with " + drawn + " and not " + twin);
        });
    }

    /** Returns 1 when the light engine gives the car more light than the world does, else 0. */
    private static int assertDrawnAsTwin(Night night, TestCar car) {
        eachFrame(frame -> assertEquals(night.twin(car, frame), night.drawn(car, frame)));
        return night.found(car, 0) > night.twin(car, 0) ? 1 : 0;
    }
}
