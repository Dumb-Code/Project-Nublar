package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of a vehicle on the side edge of a ramp (F4.3, D1189): no jolt, no hop, no loss of
 * speed and no turn, whatever the ramp is made of. They read the pose that the server and the
 * driver's client hold; the picture that a player sees follows it even more softly.
 *
 * <p>The ramp climbs to the east from x 16. It fills one half of the arena, so its edge is the line
 * z 12, and there is room for a truck on both sides of it. Each case runs a whole drive in one tick
 * of the test, with the same step that the game runs ({@link VehicleDrive#moveCar}).
 */
public final class VehicleEdgeGameTests {
    private static final float EAST = -90.0F;
    private static final double EDGE = 12.0;
    private static final int RAMP_START = 16;

    /** The top of the floor. */
    private static final double FLOOR = 1.0;

    /** A change of height smaller than this is a fall and no step, in blocks. */
    private static final double STEP = 0.3;

    /** The largest tilts of a car half over an edge: one block down on its track. */
    private static final double JEEP_LEAN = 24.85;

    private static final double TRUCK_LEAN = 20.05;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    private VehicleEdgeGameTests() {
        throw new AssertionError("No instances");
    }

    /** What the ramp is made of. */
    private enum Ramp {
        SLABS,
        STAIRS,
        BLOCKS
    }

    /** How the car meets the edge. */
    private enum Path {
        /** Up the ramp with its middle on the edge, so that two wheels are beyond it. */
        ALONG,
        /** Up the ramp and off it at 10 degrees. */
        SHALLOW,
        /** The same with its middle on the edge at the start. */
        GRAZING,
        /** The same at 16 degrees, where the outline of the car is a saw blade. */
        SLANTED,
        /** At 16 degrees off the slope itself and not off the level part behind it. */
        OFF_THE_SLOPE,
        /** Off the level part at 45 degrees. */
        STEEP
    }

    /** One drive. The side is 1 for the right one and -1 for the left one. */
    private record Case(
            VehicleKind kind, Ramp ramp, int height, int side, double speed, Path path) {}

    // ---- The tests ----

    /**
     * The limits are what the model gives over all places of the steps, with a little on top. At a
     * crawl, at half and at full top speed.
     */
    public static void aJeepOverTheSideEdgeOfAnyRampHasNoJolt(GameTestHelper helper) {
        double[] pitch = {5.5, 14.5, 18.0};
        double[] roll = {6.7, 13.0, 18.8};
        overTheEdge(helper, VehicleKind.JEEP, new double[] {2.0, 14.0, 28.0}, pitch, roll);
    }

    public static void aTruckOverTheSideEdgeOfAnyRampHasNoJolt(GameTestHelper helper) {
        double[] pitch = {4.0, 6.5, 8.0};
        double[] roll = {5.5, 8.5, 10.5};
        overTheEdge(helper, VehicleKind.TRUCK, new double[] {2.0, 10.0, 20.0}, pitch, roll);
    }

    /** It leans the same way in every tick, and with gas and a turn it leaves to either side. */
    public static void aVehicleParkedHalfOverTheEdgeIsStillAndDrivesOffToBothSides(
            GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        for (int side : new int[] {1, -1}) {
            for (int height = 1; height <= 2; height++) {
                build(helper, Ramp.SLABS, height, side);
                for (VehicleKind kind : VehicleKind.values()) {
                    parkedHalfOver(helper, kind, height, side, true);
                    parkedHalfOver(helper, kind, height, side, false);
                }
            }
        }
        helper.succeed();
    }

    /**
     * Only the nose or the tail still lies on the ramp, and the car creeps. The driver brakes,
     * pulls the handbrake or lets every key go: it slides off across the edge and does not turn. It
     * hangs for 12 ticks at most, and the fall of two blocks takes 10.
     */
    public static void nobodyCanStopACarThatHasNoWheelOnTheGround(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 1, 1, 1, 30, 2, 22, Blocks.STONE);
        for (VehicleKind kind : VehicleKind.values()) {
            for (boolean backward : new boolean[] {false, true}) {
                for (float turn : new float[] {0.0F, 30.0F, -30.0F}) {
                    for (int keys : new int[] {CarInput.BRAKE, CarInput.HANDBRAKE, 0}) {
                        slidesOff(helper, kind, backward, turn, keys);
                    }
                }
            }
        }
        helper.succeed();
    }

    /** Between two ledges no side is free. So the car stands there, and its engine works. */
    public static void aJeepOverATrenchStaysThereAndDrivesOutWithTheGas(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 1, 1, 1, 12, 2, 22, Blocks.STONE);
        VehicleTerrainGameTests.fill(helper, 18, 1, 1, 40, 2, 22, Blocks.STONE);
        // Its nose is 2.80 ahead of its place and its tail 3.09 behind; no wheel is on a ledge.
        VehicleEntity jeep =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.JEEP, 15.45, FLOOR + 2.0, 12.0, EAST);
        CarState car = new CarState();
        car.faceYaw(jeep.getYRot());
        for (int tick = 0; tick < 40; tick++) {
            step(jeep, car, 0);
        }
        Vec3 parked = VehicleTerrainGameTests.place(helper, jeep);
        near(helper, parked.x, 15.45, 1.0E-4, "the place of the parked Jeep");
        near(helper, parked.y, FLOOR + 2.0, 1.0E-4, "the height of the parked Jeep");
        for (int tick = 0; tick < 30; tick++) {
            step(jeep, car, CarInput.GAS);
        }
        Vec3 out = VehicleTerrainGameTests.place(helper, jeep);
        helper.assertTrue(out.x > 21.0, "it does not drive out of the trench: " + out.x);
        near(helper, out.y, FLOOR + 2.0, 1.0E-4, "the height of the Jeep on the ledge");
        near(helper, out.z, 12.0, 1.0E-4, "its line");
        helper.succeed();
    }

    /** Dug away under all wheels but not under the belly: it slides off its pillar by itself. */
    public static void aParkedJeepOnAPillarUnderItsBellySlidesOffIt(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 8, 1, 8, 16, 2, 16, Blocks.STONE);
        VehicleEntity jeep =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.JEEP, 12.5, FLOOR + 2.0, 12.5, EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            VehicleTerrainGameTests.assertHeight(helper, jeep, FLOOR + 2.0);
                            VehicleTerrainGameTests.fill(helper, 8, 1, 8, 16, 2, 16, Blocks.AIR);
                            VehicleTerrainGameTests.fill(
                                    helper, 12, 1, 12, 13, 2, 12, Blocks.STONE);
                        })
                .thenExecuteAfter(
                        40,
                        () -> {
                            VehicleTerrainGameTests.assertHeight(helper, jeep, FLOOR);
                            helper.assertTrue(jeep.onGround(), "it does not stand");
                            helper.assertTrue(CarModel.isAtRest(jeep.car()), "it still moves");
                            // To the side is the shorter way off a pillar two long and one wide.
                            double x = VehicleTerrainGameTests.place(helper, jeep).x;
                            near(helper, x, 12.5, 1.0E-4, "its place along the pillar");
                        })
                .thenSucceed();
    }

    /** At a slant, so it slides across its own way. With his client at the wheel, and the guard. */
    public static void aConnectedTruckThatBrakesWithItsLastAxleOverTheEdgeIsDownInFortyTicks(
            GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 1, 1, 1, 20, 2, 22, Blocks.STONE);
        // Its last axle is 7.82 behind its place: 0.3 past the edge at x 21, at 30 degrees.
        VehicleEntity truck =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.TRUCK, 28.72, FLOOR + 2.0, 12.0, EAST + 30.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(2.0))
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.BRAKE, 1))
                .thenExecute(() -> {
                    VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
                    VehicleTerrainGameTests.assertHeight(helper, truck, FLOOR);
                    helper.assertTrue(truck.getYRot() == EAST + 30.0F, "it turned");
                })
                .thenSucceed();
    }

    /** Off the side of a ramp of two blocks at top speed, with his client at the wheel. */
    public static void aConnectedHonestJeepOverTheSideOfARampIsNeverSetBack(GameTestHelper helper) {
        connectedOverTheSide(helper, VehicleKind.JEEP, 28.0, 30);
    }

    public static void aConnectedHonestTruckOverTheSideOfARampIsNeverSetBack(
            GameTestHelper helper) {
        connectedOverTheSide(helper, VehicleKind.TRUCK, 20.0, 47);
    }

    // ---- One drive over the edge ----

    private static void overTheEdge(
            GameTestHelper helper,
            VehicleKind kind,
            double[] speeds,
            double[] pitchLimits,
            double[] rollLimits) {
        VehicleTerrainGameTests.pave(helper);
        List<Runnable> drives = new ArrayList<>();
        for (int side : new int[] {1, -1}) {
            for (Ramp ramp : Ramp.values()) {
                for (int height = 1; height <= 2; height++) {
                    int high = height;
                    drives.add(() -> build(helper, ramp, high, side));
                    for (int i = 0; i < speeds.length; i++) {
                        double pitch = pitchLimits[i];
                        double roll = rollLimits[i];
                        for (Path path : Path.values()) {
                            Case run = new Case(kind, ramp, height, side, speeds[i], path);
                            drives.add(() -> drive(helper, run, pitch, roll));
                        }
                    }
                }
            }
        }
        // One drive per tick, so that no tick of the server gets long.
        int[] next = new int[1];
        helper.startSequence()
                .thenExecuteFor(drives.size(), () -> drives.get(next[0]++).run())
                .thenExecute(() -> helper.assertValueEqual(next[0], 228, "drives"))
                .thenSucceed();
    }

    private static void drive(
            GameTestHelper helper, Case run, double pitchLimit, double rollLimit) {
        VehicleEntity vehicle = atTheStart(helper, run);
        CarState car = new CarState();
        car.faceYaw(vehicle.getYRot());
        car.speed = run.speed;
        car.oldSpeed = run.speed;
        GroundPose ground = new GroundPose(run.kind.spec().wheelCount());
        Seen before = new Seen(vehicle, car, ground);
        float yaw = vehicle.getYRot();
        int flights = 0;
        double lowestWheel = Double.NaN;
        boolean wentDown = false;

        int tick = 0;
        while (!isAtTheEnd(helper, run, vehicle, before)) {
            tick++;
            String when = run + ", tick " + tick + ": ";
            step(vehicle, car, CarInput.GAS);
            car.speed = Math.min(car.speed, run.speed);
            Seen now = new Seen(vehicle, car, ground);
            helper.assertTrue(tick < 1000, when + "it does not get on");
            helper.assertTrue(vehicle.getYRot() == yaw, when + "it turned");
            // One block of climb per move is less than a Jeep at 28 needs on two stairs.
            double slowest =
                    run.ramp == Ramp.STAIRS && run.height == 2 && run.speed > 20.0
                            ? 19.0
                            : run.speed - 1.0E-6;
            helper.assertTrue(car.speed >= slowest, when + "it slowed down to " + car.speed);
            flights += now.flies && !before.flies ? 1 : 0;
            helper.assertTrue(flights <= run.height - 1, when + "flight " + flights);
            boolean takesOff = now.flies && !before.flies;
            helper.assertTrue(
                    !takesOff || !(lowestWheel < helper.absoluteVec(Vec3.ZERO).y + FLOOR + 0.1),
                    when + "it flies with a wheel on the low ground");
            lowestWheel = car.lowestWheel;
            double height = VehicleTerrainGameTests.place(helper, vehicle).y - FLOOR;
            helper.assertTrue(height < run.height + 1.0E-4, when + "it was thrown up to " + height);
            // A good landing can be up to 30 degrees off; these are less.
            boolean lands = before.flies && !now.flies;
            double pitch = Math.abs(now.pitch - before.pitch);
            helper.assertTrue(
                    pitch <= (lands ? 24.5 : pitchLimit), when + "the pitch moved by " + pitch);
            double roll = Math.abs(now.roll - before.roll);
            helper.assertTrue(
                    roll <= (lands ? 17.0 : rollLimit), when + "the roll moved by " + roll);
            if (!now.flies && !before.flies) {
                double jump = Math.abs(now.height - before.height);
                double way = now.place.subtract(before.place).horizontalDistance();
                helper.assertTrue(jump <= way + 0.17, when + "the car jumped by " + jump);
            }
            // Over a side it goes up with the ramp and down once. Down and up again is a shake.
            double climb = now.place.y - before.place.y;
            helper.assertTrue(climb < STEP || !wentDown, when + "it shakes: up again by " + climb);
            wentDown |= climb < -STEP;
            before = now;
        }
        assertEndsOnTheGround(helper, run, vehicle, before);
        vehicle.discard();
    }

    private static VehicleEntity atTheStart(GameTestHelper helper, Case run) {
        VehicleKind kind = run.kind;
        double half = kind.spec().bodyWidth() / 2.0;
        boolean truck = kind == VehicleKind.TRUCK;
        boolean steep = run.path == Path.STEEP;
        double x = steep ? 30.0 : 12.0;
        double y = steep ? FLOOR + run.height : FLOOR;
        float turn = 0.0F;
        double inside = 0.0;
        switch (run.path) {
            case ALONG -> {
                // On the edge.
            }
            case SHALLOW -> {
                turn = 10.0F;
                inside = half + 0.6;
            }
            case GRAZING -> turn = 10.0F;
            case SLANTED -> {
                turn = 16.0F;
                inside = truck ? -0.5 : 0.0;
            }
            case OFF_THE_SLOPE -> {
                turn = 16.0F;
                inside = 1.5;
            }
            case STEEP -> {
                turn = 45.0F;
                inside = truck ? 2.57 : 2.0;
            }
        }
        return VehicleTerrainGameTests.vehicle(
                helper, kind, x, y, EDGE - run.side * inside, EAST + turn * run.side);
    }

    /** A drive ends before the nose meets the wall of the arena. */
    private static boolean isAtTheEnd(
            GameTestHelper helper, Case run, VehicleEntity vehicle, Seen seen) {
        Vec3 place = VehicleTerrainGameTests.place(helper, vehicle);
        double beyond = (place.z - EDGE) * run.side;
        boolean isDown = beyond > 2.0 && seen.isLevelOnTheFloor(place);
        return switch (run.path) {
            case ALONG -> place.x >= 48.0;
            case SHALLOW, GRAZING -> isDown || place.x >= 58.0;
            case SLANTED, OFF_THE_SLOPE -> isDown || place.x >= 50.0;
            case STEEP -> {
                double nextWay = run.speed / 20.0 * 0.7072;
                yield isDown || beyond + nextWay > (run.kind == VehicleKind.TRUCK ? 8.5 : 8.0);
            }
        };
    }

    private static void assertEndsOnTheGround(
            GameTestHelper helper, Case run, VehicleEntity vehicle, Seen seen) {
        Vec3 place = VehicleTerrainGameTests.place(helper, vehicle);
        if (run.path == Path.ALONG) {
            // Two wheels are up and two are beyond the edge, one block down. With side 1 that is
            // the right side, and a car whose right side is low has a roll below 0.
            double lean = run.kind == VehicleKind.TRUCK ? TRUCK_LEAN : JEEP_LEAN;
            near(helper, seen.roll, -lean * run.side, 0.05, run + ": the roll");
            near(helper, seen.pitch, 0.0, 1.0E-6, run + ": the pitch");
            near(helper, place.y, FLOOR + run.height, 1.0E-4, run + ": the height");
            return;
        }
        // At speed the arena ends before a car that left the edge steeply is down.
        boolean isCutShort =
                run.path == Path.STEEP && (run.kind == VehicleKind.TRUCK || run.speed > 2.0);
        helper.assertTrue(
                isCutShort || seen.isLevelOnTheFloor(place), run + ": it does not stand level");
    }

    // ---- Half over the edge ----

    private static void parkedHalfOver(
            GameTestHelper helper, VehicleKind kind, int height, int side, boolean outward) {
        String name = kind + " at " + height + ", side " + side + (outward ? " out: " : " in: ");
        VehicleEntity vehicle =
                VehicleTerrainGameTests.vehicle(helper, kind, 32.0, FLOOR + height, EDGE, EAST);
        CarState car = new CarState();
        car.faceYaw(EAST);
        GroundPose ground = new GroundPose(kind.spec().wheelCount());
        double lean = kind == VehicleKind.TRUCK ? TRUCK_LEAN : JEEP_LEAN;
        Vec3 start = vehicle.position();
        for (int tick = 0; tick < 40; tick++) {
            step(vehicle, car, 0);
            Seen now = new Seen(vehicle, car, ground);
            near(helper, now.roll, -lean * side, 0.05, name + "the roll");
            near(helper, now.pitch, 0.0, 1.0E-6, name + "the pitch");
            helper.assertTrue(vehicle.position().equals(start), name + "it moved");
        }

        // A turn of 25 degrees, then straight on at 6 blocks per second.
        int turn = outward == side > 0 ? CarInput.RIGHT : CarInput.LEFT;
        double beyond = 0.0;
        Seen now = new Seen(vehicle, car, ground);
        for (int tick = 0; tick < 60; tick++) {
            boolean turns = Math.abs(vehicle.getYRot() - EAST) < 25.0F;
            step(vehicle, car, CarInput.GAS | (turns ? turn : 0));
            car.speed = Math.min(car.speed, 6.0);
            now = new Seen(vehicle, car, ground);
            beyond = (vehicle.getZ() - start.z) * side;
            if (!now.flies && now.roll == 0.0 && Math.abs(beyond) > 2.0) {
                break;
            }
        }
        helper.assertTrue(
                outward ? beyond > 2.0 : beyond < -2.0, name + "it went " + beyond + " outward");
        near(helper, now.roll, 0.0, 1.0E-6, name + "the roll at the end");
        near(helper, now.pitch, 0.0, 1.0E-6, name + "the pitch at the end");
        vehicle.discard();
    }

    // ---- With no wheel on the ground ----

    /** The car starts where its last wheels have just left the edge at x 31. */
    private static void slidesOff(
            GameTestHelper helper, VehicleKind kind, boolean backward, float turn, int keys) {
        double[] axles = kind.spec().wheelForward();
        double lastAxle = backward ? axles[0] : -axles[kind.spec().wheelCount() - 1];
        double radians = Math.toRadians(Math.abs(turn));
        double aside = kind.spec().wheelLeft()[0] * Math.tan(radians);
        double beyond = lastAxle + aside + 0.3;
        VehicleEntity vehicle =
                VehicleTerrainGameTests.vehicle(
                        helper,
                        kind,
                        31.0 + beyond * Math.cos(radians),
                        FLOOR + 2.0,
                        12.0,
                        (backward ? -EAST : EAST) + turn);
        CarState car = new CarState();
        car.faceYaw(vehicle.getYRot());
        car.speed = backward ? -0.5 : 0.5;
        car.oldSpeed = car.speed;
        float yaw = vehicle.getYRot();
        String name =
                kind + (backward ? " backward" : " forward") + " at " + turn + ", keys " + keys;
        step(vehicle, car, 0);
        near(helper, VehicleTerrainGameTests.place(helper, vehicle).y, 3.0, 1.0E-4, name);
        int ticks = 0;
        while (VehicleTerrainGameTests.place(helper, vehicle).y > FLOOR + 1.0E-4) {
            step(vehicle, car, keys);
            ticks++;
            helper.assertTrue(ticks <= 23, name + ": it stays up");
            helper.assertTrue(vehicle.getYRot() == yaw, name + ": it turned");
        }
        vehicle.discard();
    }

    // ---- With a client ----

    private static void connectedOverTheSide(
            GameTestHelper helper, VehicleKind kind, double speed, int ticks) {
        VehicleTerrainGameTests.pave(helper);
        build(helper, Ramp.SLABS, 2, 1);
        VehicleEntity vehicle =
                atTheStart(helper, new Case(kind, Ramp.SLABS, 2, 1, speed, Path.SHALLOW));
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, vehicle);
        double[] highest = new double[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(speed))
                .thenExecuteFor(
                        ticks,
                        () -> {
                            driver.honestTicks(CarInput.GAS, 1);
                            double y = VehicleTerrainGameTests.place(helper, vehicle).y;
                            highest[0] = Math.max(highest[0], y);
                        })
                .thenExecute(() -> {
                    VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
                    Vec3 place = VehicleTerrainGameTests.place(helper, vehicle);
                    near(helper, highest[0], FLOOR + 2.0, 1.0E-4, "the highest place");
                    near(helper, place.y, FLOOR, 1.0E-4, "the height at the end");
                    near(helper, place.x, 12.0 + 0.985 * speed / 20.0 * ticks, 0.1, "the way");
                    helper.assertTrue(vehicle.onGround(), "it does not stand");
                })
                .thenSucceed();
    }

    // ---- Helpers ----

    /** How a car stands or flies after a tick, as the driver's client has it. */
    private static final class Seen {
        private final Vec3 place;
        private final boolean flies;
        private final double pitch;

        /** Above 0 the right side is up. */
        private final double roll;

        /** The height of the drawn car in the world. */
        private final double height;

        Seen(VehicleEntity vehicle, CarState car, GroundPose ground) {
            place = vehicle.position();
            flies = car.airTicks > 0;
            if (flies) {
                pitch = car.airPitch;
                roll = car.airRoll;
                height = place.y;
            } else {
                VehicleTerrain.groundPose(vehicle, ground);
                pitch = ground.pitchDegrees();
                roll = ground.rollDegrees();
                height = place.y + ground.chassisHeight();
            }
        }

        boolean isLevelOnTheFloor(Vec3 placeInTest) {
            return !flies
                    && Math.abs(placeInTest.y - FLOOR) < 1.0E-4
                    && Math.abs(pitch) < 1.0E-6
                    && Math.abs(roll) < 1.0E-6;
        }
    }

    /** One tick of a car, outside the ticks of the world. */
    private static void step(VehicleEntity vehicle, CarState car, int keys) {
        VehicleDrive.moveCar(vehicle, car, CarInput.ofBits(keys));
        vehicle.removeLatestMovementRecording();
    }

    /**
     * Builds a ramp to the east on one side of the edge; with side 1 a car leaves it to the right.
     */
    private static void build(GameTestHelper helper, Ramp ramp, int height, int side) {
        VehicleTerrainGameTests.fill(helper, 1, 1, 1, 62, 3, 22, Blocks.AIR);
        int from = side > 0 ? 1 : 12;
        int to = side > 0 ? 11 : 22;
        int steps = ramp == Ramp.STAIRS ? height : 2 * height;
        VehicleTerrainGameTests.fill(
                helper, RAMP_START + steps, 1, from, 62, height, to, Blocks.STONE);
        for (int step = 0; step < steps; step++) {
            int x = RAMP_START + step;
            for (int z = from; z <= to; z++) {
                switch (ramp) {
                    case SLABS -> {
                        column(helper, x, z, (step + 1) / 2);
                        if (step % 2 == 0) {
                            helper.setBlock(x, step / 2 + 1, z, Blocks.STONE_SLAB);
                        }
                    }
                    case STAIRS -> {
                        column(helper, x, z, step);
                        helper.setBlock(x, step + 1, z, stairToTheEast());
                    }
                    case BLOCKS -> column(helper, x, z, step / 2 + 1);
                }
            }
        }
    }

    private static void column(GameTestHelper helper, int x, int z, int height) {
        for (int y = 1; y <= height; y++) {
            helper.setBlock(x, y, z, Blocks.STONE);
        }
    }

    private static BlockState stairToTheEast() {
        return Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
    }

    private static void near(
            GameTestHelper helper, double value, double expected, double tolerance, String what) {
        helper.assertTrue(
                Math.abs(value - expected) <= tolerance,
                what + " is " + value + " and not " + expected);
    }
}
