package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    /** The cars. */
    private static final int A = 1;

    private static final int B = 2;
    private static final int C = 3;

    /** The light of a beam stays on a car for so many ticks after it has stopped or left it. */
    private static final int BEAM_TICKS = 20;

    /** Slower than one block in a second, in blocks per second. */
    private static final double SLOW = 0.6;

    /** The eyes of a driver are this far above the cushion of his seat, in blocks. */
    private static final double DRIVER_EYE_UP = 1.02;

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

        /** Returns how far the car moves in this tick. */
        double way() {
            return Math.abs(x - oldX) + Math.abs(y - oldY) + Math.abs(z - oldZ);
        }

        /** The car has its lights on in this tick. */
        LightCells.Car shine(HeadlightField field) {
            LightCells.Car car = LightCellsTest.note(field, id, spec, x, y, z, yaw);
            car.pitch = pitch;
            return car;
        }

        /** Returns the block in which the game looks for the light of the car in a frame. */
        BlockPos probe(int frame) {
            return place(frame, 0.0, 0.0, eyeUp);
        }

        /** Returns the same block for the driver. */
        BlockPos driverProbe(int frame) {
            VehicleSpec.Point seat = spec.seats().getFirst();
            return place(
                    frame,
                    VehicleSpec.offsetX(seat.forward(), seat.left(), yaw),
                    VehicleSpec.offsetZ(seat.forward(), seat.left(), yaw),
                    seat.up() + DRIVER_EYE_UP);
        }

        private BlockPos place(int frame, double east, double south, double up) {
            double part = (double) frame / FRAMES_PER_TICK;
            return BlockPos.containing(
                    Mth.lerp(part, oldX, x) + east,
                    Mth.lerp(part, oldY, y) + up,
                    Mth.lerp(part, oldZ, z) + south);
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
        private int tick;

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
            tick++;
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
            return car.held.onBody(field, car.id, tick, car.way(), probe, world.light(probe));
        }

        /** Returns the light on the driver, after {@link #drawn} of the same frame. */
        int drawnOnDriver(TestCar car, int frame) {
            return car.held.onRider(world.light(car.driverProbe(frame)));
        }

        int glow() {
            return LightCells.level(0, softLight);
        }
    }

    /**
     * Looks at a car in every frame, and counts how often its light and that of its driver change.
     * Neither of them is ever darker than the world is at the car.
     */
    private static final class Watch {
        private final Night night;
        private final TestCar car;
        private int body = -1;
        private int bodyChanges;
        private int bodyRises;
        private int driver = -1;
        private int driverChanges;
        private int found = -1;
        private int foundChanges;
        private int foundOnDriver = -1;
        private int foundOnDriverChanges;
        private int mostOwnShare;

        Watch(Night night, TestCar car) {
            this.night = night;
            this.car = car;
        }

        /** Looks at the frames of a tick. */
        void look() {
            for (int frame = 0; frame < FRAMES_PER_TICK; frame++) {
                look(frame);
            }
        }

        private void look(int frame) {
            int nowFound = night.found(car, frame);
            int nowOnDriver = night.world.light(car.driverProbe(frame));
            int nowBody = night.drawn(car, frame);
            int nowDriver = night.drawnOnDriver(car, frame);
            int twin = night.twin(car, frame);
            assertTrue(nowBody >= twin, () -> this + " is darker than the world: " + twin);
            if (body >= 0) {
                bodyChanges += nowBody == body ? 0 : 1;
                bodyRises += nowBody > body ? 1 : 0;
                driverChanges += nowDriver == driver ? 0 : 1;
                foundChanges += nowFound == found ? 0 : 1;
                foundOnDriverChanges += nowOnDriver == foundOnDriver ? 0 : 1;
            }
            body = nowBody;
            driver = nowDriver;
            found = nowFound;
            foundOnDriver = nowOnDriver;
            mostOwnShare = Math.max(mostOwnShare, nowFound - twin);
        }

        /** With no rule the car and its driver would flicker here. */
        void requireFlickerWithNoRule() {
            assertTrue(foundChanges > 10 && foundOnDriverChanges > 10, toString());
        }

        void assertChanges(int most) {
            assertTrue(bodyChanges <= most && driverChanges <= most, toString());
        }

        @Override
        public String toString() {
            return "car %d at x %.1f, z %.1f: light %d, changes %d (up %d), driver %d, no rule %d, %d"
                    .formatted(
                            car.id,
                            car.x,
                            car.z,
                            body,
                            bodyChanges,
                            bodyRises,
                            driverChanges,
                            foundChanges,
                            foundOnDriverChanges);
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
            int foundOnDriverChanges,
            int bodyChanges,
            int driverChanges,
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
        TestCar car = car(A, kind).at(night.route, 0.0);
        Watch watch = new Watch(night, car);
        for (int tick = 0; tick < TICKS; tick++) {
            car.drive(night.route, way(night.route.road(), car.spec, speed, tick));
            car.shine(night.field);
            night.step();
            watch.look();
        }
        // The car is gone, and its cells with it.
        night.step();
        assertEquals(0, night.found(car, 0), "the road is not dark again");
        return new Run(
                kind,
                night.route,
                speed,
                softLight,
                watch.foundChanges,
                watch.foundOnDriverChanges,
                watch.bodyChanges,
                watch.driverChanges,
                watch.mostOwnShare);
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
                // On a slanting way the driver is too far from the cells for the weak ones.
                boolean isStraight = run.route().yaw() % 90.0F == 0.0F;
                assertTrue(!isStraight || run.foundOnDriverChanges() > 0, run.toString());
            }
        }
    }

    @Test
    void theBodyKeepsOneLightOnADarkRoad() {
        for (Run run : darkRuns) {
            assertEquals(0, run.bodyChanges(), run.toString());
            assertEquals(0, run.driverChanges(), run.toString());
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
            TestCar car = car(A, kind).at(night.route, 0.0);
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
                TestCar car = car(A, kind).at(night.route, 0.0);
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

    /** The light of a beam stays for a moment, but only that of another car. */
    @Test
    void aDrivingCarThatPutsItsLightsOutIsDarkAtOnce() {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 60.0);
        TestCar car = car(A, VehicleKind.JEEP).at(night.route, 0.0);
        for (int tick = 0; tick < 20; tick++) {
            car.drive(night.route, 1.4 * tick);
            boolean hasLights = tick < 10;
            if (hasLights) {
                car.shine(night.field);
            }
            night.step();
            eachFrame(frame -> assertEquals(hasLights ? night.glow() : 0, night.drawn(car, frame)));
        }
    }

    @Test
    void withItsLightsOffAndNoOtherCarNearNothingChanges() {
        for (boolean lightsOn : new boolean[] {true, false}) {
            Night night = new Night(Route.of(Road.KERB, 0.0F), 60.0);
            // The switch in the settings is off, or the lights of the car are.
            night.realLight = !lightsOn;
            TestCar far = car(B, VehicleKind.TRUCK).at(night.route, -60.0);
            night.lampBeside(10.0, 3);
            night.lampBeside(25.0, 12);
            TestCar car = car(A, VehicleKind.JEEP).at(night.route, 0.0);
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

    /**
     * Car B stands 8 blocks ahead of car A with its lights off, in the dark and with a little light
     * of a lamp. Car A switches its lights twice and then drives past.
     */
    @Test
    void theBeamOfAnotherCarDoesNotLightAParkedOne() {
        for (int lampLight : new int[] {0, 3}) {
            for (Road road : List.of(Road.FLAT, Road.KERB, Road.HILL)) {
                Night night = new Night(Route.of(road, 0.0F), 70.0);
                TestCar b = car(B, VehicleKind.JEEP).at(night.route, 30.0);
                if (lampLight > 0) {
                    night.lamp(b.probe(0).east(), lampLight + 1);
                }
                TestCar a = car(A, VehicleKind.JEEP).at(night.route, 22.0);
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
        TestCar b = car(B, VehicleKind.TRUCK).at(night.route, 40.0);
        TestCar a = car(A, VehicleKind.JEEP).at(night.route, 20.0);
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

    /**
     * Car B drives across the beam of car A, from the dark to a lamp. In the beam it is as bright
     * as the beam or as the lamp makes it, outside of it as the lamp makes it.
     */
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
        TestCar a = car(A, VehicleKind.JEEP).at(night.route, 0.0);
        TestCar b = car(B, kind).at(across, 14.0);
        int mostTwin = 0;
        for (double way = 14.0; way <= 34.0; way += speed / TICKS_PER_SECOND) {
            b.drive(across, way);
            a.shine(night.field);
            night.step();
            for (int frame = 0; frame < FRAMES_PER_TICK; frame++) {
                int drawn = night.drawn(b, frame);
                int twin = night.twin(b, frame);
                assertTrue(
                        drawn == twin || drawn == Math.max(twin, night.glow()),
                        kind + " on " + road + " at " + way + ": " + drawn + " beside " + twin);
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
            TestCar a = car(A, VehicleKind.JEEP).at(night.route, 0.0);
            TestCar b = car(B, VehicleKind.JEEP).at(night.route, 8.0);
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

    // ---- Cars that drive together ----

    /** Only the two nearest cars have the real light. Car C drives in the beam of car B. */
    @Test
    void ofThreeLitCarsInALineEachKeepsItsLight() {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 240.0);
        for (VehicleKind kind : VehicleKind.values()) {
            for (double speed : new double[] {speeds(kind)[0], speeds(kind)[2]}) {
                for (boolean softLight : new boolean[] {true, false}) {
                    night.softLight = softLight;
                    List<TestCar> cars = List.of(car(A, kind), car(B, kind), car(C, kind));
                    List<Watch> watches = cars.stream().map(car -> new Watch(night, car)).toList();
                    LightCells.Car last = null;
                    for (int tick = 0; tick < 120; tick++) {
                        for (int place = 0; place < cars.size(); place++) {
                            TestCar car = cars.get(place);
                            double way = 12.0 * place + speed / TICKS_PER_SECOND * tick;
                            car.drive(night.route, way);
                            last = car.shine(night.field);
                            last.distance = 12.0 * place;
                        }
                        night.step();
                        assertFalse(last.hasRealLight);
                        watches.forEach(Watch::look);
                    }
                    watches.getLast().requireFlickerWithNoRule();
                    watches.forEach(watch -> watch.assertChanges(0));
                    night.step();
                }
            }
        }
    }

    /**
     * Car B has its lights off and is first seen in the dark. When both drive off, it takes on the
     * light of the beam, once. The largest distance is at the end of the beam, whose cells come and
     * go there.
     */
    @Test
    void aCarWithItsLightsOffAheadOfALitOneKeepsItsLight() {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 240.0);
        for (double gap : new double[] {8.0, 12.0, 20.0, 26.0, 28.0}) {
            for (double speed : new double[] {4.0, 14.0, 28.0}) {
                for (boolean softLight : new boolean[] {true, false}) {
                    night.softLight = softLight;
                    TestCar a = car(A, VehicleKind.JEEP).at(night.route, 0.0);
                    TestCar b = car(B, VehicleKind.JEEP).at(night.route, gap);
                    Watch watch = new Watch(night, b);
                    watch.look();
                    for (int tick = 0; tick < 120; tick++) {
                        double way = speed / TICKS_PER_SECOND * tick;
                        a.drive(night.route, way);
                        b.drive(night.route, gap + way);
                        a.shine(night.field);
                        night.step();
                        watch.look();
                    }
                    if (gap == 12.0) {
                        watch.requireFlickerWithNoRule();
                        assertEquals(night.glow(), watch.body, watch.toString());
                    }
                    watch.assertChanges(1);
                    night.step();
                }
            }
        }
    }

    /** Car B comes toward car A on the other side of the road. */
    @Test
    void whenTwoCarsMeetTheirLightDoesNotFlicker() {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 140.0);
        Route other =
                new Route(Road.FLAT, 180.0F, night.route.x(120.0, 4.0), night.route.z(120.0, 4.0));
        night.lay(other, 140.0);
        for (double speed : new double[] {4.0, 14.0, 28.0}) {
            for (boolean softLight : new boolean[] {true, false}) {
                for (boolean bothLit : new boolean[] {true, false}) {
                    night.softLight = softLight;
                    TestCar a = car(A, VehicleKind.JEEP);
                    TestCar b = car(B, VehicleKind.TRUCK);
                    Watch first = new Watch(night, a);
                    Watch second = new Watch(night, b);
                    double step = speed / TICKS_PER_SECOND;
                    for (double way = 25.0; way < 95.0; way += step) {
                        a.drive(night.route, way);
                        b.drive(other, way);
                        a.shine(night.field);
                        if (bothLit) {
                            b.shine(night.field);
                        }
                        night.step();
                        first.look();
                        second.look();
                    }
                    first.assertChanges(0);
                    // With its lights off it gets as light as the beam once, and dark again once.
                    second.assertChanges(bothLit ? 0 : 2);
                    assertEquals(bothLit ? 0 : 1, second.bodyRises, second.toString());
                    night.step();
                }
            }
        }
    }

    /** Car B stops in the beam of car A, which then drives past it. */
    @Test
    void aCarThatHasStoppedInABeamOnlyGetsDarker() {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 120.0);
        TestCar a = car(A, VehicleKind.JEEP);
        TestCar b = car(B, VehicleKind.JEEP);
        for (int tick = 0; tick < 20; tick++) {
            a.drive(night.route, tick);
            b.drive(night.route, 12.0 + tick);
            a.shine(night.field);
            night.step();
            assertTrue(night.drawn(b, 0) >= night.twin(b, 0));
        }
        Watch watch = new Watch(night, b);
        for (int tick = 0; tick < 100; tick++) {
            a.drive(night.route, 19.0 + Math.max(0, tick - 2 * BEAM_TICKS));
            b.drive(night.route, 31.0);
            a.shine(night.field);
            night.step();
            watch.look();
            boolean isStillBright = tick < BEAM_TICKS - 1;
            assertTrue(!isStillBright || watch.body == night.glow(), watch.toString());
        }
        assertEquals(0, watch.bodyRises, watch.toString());
        assertEquals(0, watch.body, "the beam is gone");
    }

    /** At the speed of a winch. Car B needs more than a second for each block. */
    @Test
    void aSlowCarInABeamGetsLightOnceAndDarkOnce() {
        for (boolean softLight : new boolean[] {true, false}) {
            for (boolean stopsInBeam : new boolean[] {true, false}) {
                Night night = new Night(Route.of(Road.FLAT, 0.0F), 40.0);
                night.softLight = softLight;
                Route across = night.route.crossedBy(Road.FLAT, 9.0, 24.0);
                night.lay(across, 50.0);
                TestCar a = car(A, VehicleKind.JEEP).at(night.route, 0.0);
                TestCar b = car(B, VehicleKind.JEEP).at(across, 6.0);
                Watch watch = new Watch(night, b);
                double end = stopsInBeam ? 24.0 : 42.0;
                int ticks = (int) ((end - 6.0) / SLOW * TICKS_PER_SECOND) + 2 * BEAM_TICKS;
                int brightest = 0;
                for (int tick = 0; tick < ticks; tick++) {
                    b.drive(across, Math.min(6.0 + SLOW / TICKS_PER_SECOND * tick, end));
                    a.shine(night.field);
                    night.step();
                    watch.look();
                    brightest = Math.max(brightest, watch.body);
                }
                assertEquals(night.glow(), brightest, watch.toString());
                assertEquals(1, watch.bodyRises, watch.toString());
                // Where it stops, the light of the world may come back in more than one step.
                assertTrue(stopsInBeam || watch.bodyChanges == 2, watch.toString());
                assertTrue(watch.body < night.glow(), watch.toString());
            }
        }
    }

    /** The two cars drive side by side in the dark, each on its own road. */
    @Test
    void behindAWallTheBeamOfAnotherCarDoesNotCount() {
        Night night = new Night(Route.of(Road.FLAT, 0.0F), 100.0);
        Route other = new Route(Road.FLAT, 0.0F, night.route.x(0.0, 6.0), night.route.z(0.0, 6.0));
        night.lay(other, 100.0);
        // The wall is so high and so deep that no light comes round it.
        BlockPos low = night.route.block(-14.0, 3.0, -16);
        BlockPos high = night.route.block(100.0, 3.0, 16);
        for (LightWorld world : List.of(night.world, night.twin)) {
            world.fill(low.getX(), low.getY(), low.getZ(), high.getX(), high.getY(), high.getZ());
        }
        for (boolean softLight : new boolean[] {true, false}) {
            night.softLight = softLight;
            TestCar a = car(A, VehicleKind.JEEP).at(night.route, 0.0);
            TestCar b = car(B, VehicleKind.JEEP).at(other, 6.0);
            int[] near = {0};
            for (int tick = 0; tick < 80; tick++) {
                a.drive(night.route, 0.7 * tick);
                b.drive(other, 6.0 + 0.7 * tick);
                a.shine(night.field);
                night.step();
                eachFrame(frame -> {
                    near[0] += night.field.strongestAt(b.probe(frame)) > 0 ? 1 : 0;
                    assertEquals(0, night.found(b, frame));
                    assertEquals(0, night.drawn(b, frame));
                    assertEquals(0, night.drawnOnDriver(b, frame));
                });
            }
            assertTrue(near[0] > 0, "the light blocks are too far away to count");
            night.step();
        }
    }

    // ---- Help ----

    private static TestCar car(int id, VehicleKind kind) {
        return new TestCar(id, kind);
    }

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

    /**
     * Requires that the car and its driver have the light of the world.
     *
     * @return 1 when the light engine gives the car more light than that, else 0
     */
    private static int assertDrawnAsTwin(Night night, TestCar car) {
        eachFrame(frame -> {
            assertEquals(night.twin(car, frame), night.drawn(car, frame));
            assertEquals(night.twin(car, frame), night.drawnOnDriver(car, frame));
        });
        return night.found(car, 0) > night.twin(car, 0) ? 1 : 0;
    }
}
