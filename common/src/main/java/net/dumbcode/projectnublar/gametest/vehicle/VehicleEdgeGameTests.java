package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMoveCheck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.EdgeSlide;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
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

    /**
     * After the first touch of a fall over the side the car comes level this fast, in degrees per
     * tick. The landing does the rest.
     */
    private static final double COMES_LEVEL = 4.88;

    private static final double LANDING_PITCH = 8.5;
    private static final double LANDING_ROLL = 11.0;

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
        double[] roll = {6.7, 13.5, 18.8};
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

    /** Its body lies on the sleepers while each wheel is over a gap. That is no edge. */
    public static void aSlowCarKeepsToItsLineOnABridgeWithGaps(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 1, 4, 11, 12, 4, 13, Blocks.STONE);
        VehicleTerrainGameTests.fill(helper, 40, 4, 11, 61, 4, 13, Blocks.STONE);
        List<Runnable> drives = new ArrayList<>();
        for (int gap = 1; gap <= 2; gap++) {
            int wide = gap;
            drives.add(() -> laySleepers(helper, wide));
            for (VehicleKind kind : VehicleKind.values()) {
                drives.add(() -> overTheSleepers(helper, kind, wide));
            }
        }
        int[] next = new int[1];
        helper.startSequence()
                .thenExecuteFor(drives.size(), () -> runNext(drives, next))
                .thenExecute(() -> helper.assertValueEqual(next[0], 6, "drives and bridges"))
                .thenSucceed();
    }

    /**
     * The wheels feel blocks only, but the deck carries the Jeep. After a moment it is lashed there
     * ({@link VehicleLashGameTests}), and that does not move it.
     */
    public static void aJeepDrivesOnToTheDeckOfATruckAndParksThere(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 20, 1, 8, 20, 1, 17, Blocks.STONE_SLAB);
        VehicleTerrainGameTests.fill(helper, 21, 1, 8, 22, 1, 17, Blocks.STONE);
        VehicleTerrainGameTests.fill(helper, 22, 2, 8, 22, 2, 17, Blocks.STONE_SLAB);
        VehicleTerrainGameTests.fill(helper, 23, 1, 8, 23, 2, 17, Blocks.STONE);
        // Its tail is 10.04 behind its place, right at the high end of the ramp.
        VehicleEntity truck =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.TRUCK, 34.06, FLOOR, 12.5, EAST);
        VehicleEntity jeep =
                VehicleTerrainGameTests.vehicle(helper, VehicleKind.JEEP, 10.0, FLOOR, 12.5, EAST);
        CarState car = new CarState();
        car.faceYaw(jeep.getYRot());
        car.speed = 4.0;
        for (int tick = 0; tick < 200 && car.speed > 0.0; tick++) {
            boolean isOnTheDeck = VehicleTerrainGameTests.place(helper, jeep).x > 27.7;
            step(jeep, car, isOnTheDeck ? CarInput.BRAKE : CarInput.GAS);
            car.speed = Math.min(car.speed, 4.0);
        }
        Vec3 parked = VehicleTerrainGameTests.place(helper, jeep);
        near(helper, parked.y, FLOOR + 1.94, 1.0E-3, "the height of the Jeep on the deck");
        near(helper, parked.x, 28.2, 0.5, "the place of the Jeep on the deck");
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            Vec3 place = VehicleTerrainGameTests.place(helper, jeep);
                            near(helper, place.distanceTo(parked), 0.0, 1.0E-4, "its way");
                            helper.assertValueEqual(
                                    jeep.carriedById(), truck.getId(), "what carries it");
                        })
                .thenSucceed();
    }

    /**
     * The truck slides at almost 6 blocks per second when its driver gets out. That is not its own
     * speed, so it does not roll on with it over the low ground.
     */
    public static void aDriverWhoGetsOutInASlideLeavesACarThatComesToRest(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 1, 1, 1, 20, 2, 22, Blocks.STONE);
        // Its last axle is 7.82 behind its place: 0.3 past the edge at x 21.
        VehicleEntity truck =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.TRUCK, 29.12, FLOOR + 2.0, 12.0, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        Vec3[] left = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(0.5))
                .thenExecuteFor(7, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
                    left[0] = VehicleTerrainGameTests.place(helper, truck);
                    helper.assertTrue(left[0].x > 29.6, "it does not slide: " + left[0].x);
                    double speed = VehicleMoveCheck.lastSpeed(truck);
                    helper.assertTrue(speed < 0.6, "the slide counts as speed: " + speed);
                    driver.player().stopRiding();
                })
                .thenExecuteAfter(
                        60,
                        () -> {
                            VehicleTerrainGameTests.assertHeight(helper, truck, FLOOR);
                            helper.assertTrue(CarModel.isAtRest(truck.car()), "it still moves");
                            double way = VehicleTerrainGameTests.place(helper, truck).x - left[0].x;
                            helper.assertTrue(way < 4.0, "it went on for " + way + " blocks");
                        })
                .thenSucceed();
    }

    /** The high ground ends as a staircase of blocks, and the car creeps back to it. */
    public static void aCarThatRollsBackAtADiagonalSideSlidesOffAndDoesNotShake(
            GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        for (int x = 19; x <= 40; x++) {
            VehicleTerrainGameTests.fill(helper, x, 1, 1, x, 2, 40 - x, Blocks.STONE);
        }
        rollsBack(helper, VehicleKind.TRUCK, 33.2, 17.94, -6.0F, 30);
        rollsBack(helper, VehicleKind.JEEP, 31.64, 12.73, -21.0F, 23);
        helper.succeed();
    }

    /**
     * After a portal or a login a chunk beside the car can be missing for a moment. The car waits
     * and does not count as flying, or it would land with dust when the chunk comes. One that flies
     * goes on with its flight.
     */
    public static void aCarWaitsWhereTheWorldIsNotLoaded(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        // It is in no level, so nothing loads a chunk for it.
        VehicleEntity far =
                VehicleKind.JEEP.entityType().create(helper.getLevel(), EntitySpawnReason.COMMAND);
        Vec3 place = helper.absoluteVec(new Vec3(100_000.0, FLOOR, 12.0));
        far.setPos(place);
        far.setOnGround(false);
        CarState car = new CarState();
        car.standing = false;
        for (int tick = 0; tick < 60; tick++) {
            VehicleDrive.moveCar(far, car, CarInput.ofBits(tick < 30 ? 0 : CarInput.GAS));
            helper.assertValueEqual(
                    VehicleDrive.landing(far), VehicleStatePayload.NO_LANDING, "its landing");
        }
        helper.assertValueEqual(far.position(), place, "its place");
        helper.assertValueEqual(car.airTicks, 0, "the ticks of its flight");
        helper.assertValueEqual(car.verticalSpeed, 0.0, "its fall speed");

        VehicleEntity here =
                VehicleTerrainGameTests.vehicle(helper, VehicleKind.JEEP, 12.0, FLOOR, 12.0, EAST);
        here.setOnGround(false);
        car.faceYaw(EAST);
        for (int tick = 0; tick < 20; tick++) {
            step(here, car, CarInput.GAS);
            helper.assertValueEqual(
                    VehicleDrive.landing(here), VehicleStatePayload.NO_LANDING, "its landing");
            helper.assertValueEqual(car.airTicks, 0, "the ticks of its flight");
        }
        double way = VehicleTerrainGameTests.place(helper, here).x - 12.0;
        helper.assertTrue(way > 3.0, "it drives on for only " + way);

        CarState flying = new CarState();
        flying.standing = false;
        flying.airTicks = 5;
        flying.airPitch = -5.0;
        flying.verticalSpeed = -0.3;
        flying.speed = 10.0;
        for (int tick = 0; tick < 30; tick++) {
            VehicleDrive.moveCar(far, flying, CarInput.ofBits(CarInput.GAS));
        }
        helper.assertValueEqual(flying.airTicks, 5, "the ticks of a flight that waits");
        helper.assertValueEqual(flying.airPitch, -5.0, "its pitch");
        helper.assertValueEqual(flying.verticalSpeed, -0.3, "its fall speed");
        helper.assertValueEqual(flying.speed, 10.0, "its speed");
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
                .thenExecuteFor(drives.size(), () -> runNext(drives, next))
                .thenExecute(() -> helper.assertValueEqual(next[0], 228, "drives"))
                .thenSucceed();
    }

    /**
     * Runs one drive. A failed one runs again in the next tick, because a test goes on for one tick
     * after a failure and reports only the last one.
     */
    private static void runNext(List<Runnable> drives, int[] next) {
        drives.get(next[0]).run();
        next[0]++;
    }

    /** A vehicle that a failed drive left behind would stop the next one. */
    private static void drive(
            GameTestHelper helper, Case run, double pitchLimit, double rollLimit) {
        VehicleEntity vehicle = atTheStart(helper, run);
        try {
            drive(helper, run, vehicle, pitchLimit, rollLimit);
        } finally {
            vehicle.discard();
        }
    }

    private static void drive(
            GameTestHelper helper,
            Case run,
            VehicleEntity vehicle,
            double pitchLimit,
            double rollLimit) {
        CarState car = new CarState();
        car.faceYaw(vehicle.getYRot());
        car.speed = run.speed;
        car.oldSpeed = run.speed;
        GroundPose ground = new GroundPose(run.kind.spec().wheelCount());
        Seen before = new Seen(vehicle, car, ground, 0);
        float yaw = vehicle.getYRot();
        int slideTicks = 0;
        int flights = 0;
        double lowestWheel = Double.NaN;
        boolean wentDown = false;

        int tick = 0;
        while (!isAtTheEnd(helper, run, vehicle, before)) {
            tick++;
            String when = run + ", tick " + tick + ": ";
            step(vehicle, car, CarInput.GAS);
            car.speed = Math.min(car.speed, run.speed);
            slideTicks = car.slides && car.overSide ? slideTicks + 1 : 0;
            Seen now = new Seen(vehicle, car, ground, slideTicks);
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
            assertTurnsEvenly(helper, when, before, now, car.touched, pitchLimit, rollLimit);
            helper.assertTrue(
                    VehicleDrive.landing(vehicle) != VehicleStatePayload.BAD_LANDING,
                    when + "it landed badly");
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
    }

    private static void assertTurnsEvenly(
            GameTestHelper helper,
            String when,
            Seen before,
            Seen now,
            boolean touched,
            double pitchLimit,
            double rollLimit) {
        boolean lands = before.flies && !now.flies;
        // The nose sinks a little on top of what the ground does, but only in a slide.
        double ground = pitchLimit + (now.slides ? EdgeSlide.NOSE_SINKS : 0.0);
        double mostPitch = touched ? Math.max(COMES_LEVEL, pitchLimit) : ground;
        double pitch = Math.abs(now.pitch - before.pitch);
        helper.assertTrue(
                pitch <= (lands ? LANDING_PITCH : mostPitch), when + "the pitch moved by " + pitch);
        double roll = Math.abs(now.roll - before.roll);
        helper.assertTrue(
                roll <= (lands ? LANDING_ROLL : rollLimit), when + "the roll moved by " + roll);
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
            Seen now = new Seen(vehicle, car, ground, 0);
            near(helper, now.roll, -lean * side, 0.05, name + "the roll");
            near(helper, now.pitch, 0.0, 1.0E-6, name + "the pitch");
            helper.assertTrue(vehicle.position().equals(start), name + "it moved");
        }

        // A turn of 25 degrees, then straight on at 6 blocks per second.
        int turn = outward == side > 0 ? CarInput.RIGHT : CarInput.LEFT;
        double beyond = 0.0;
        Seen now = new Seen(vehicle, car, ground, 0);
        for (int tick = 0; tick < 60; tick++) {
            boolean turns = Math.abs(vehicle.getYRot() - EAST) < 25.0F;
            step(vehicle, car, CarInput.GAS | (turns ? turn : 0));
            car.speed = Math.min(car.speed, 6.0);
            now = new Seen(vehicle, car, ground, 0);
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
    /** The fall of two blocks takes 10 of the ticks. */
    private static void rollsBack(
            GameTestHelper helper, VehicleKind kind, double x, double z, float yaw, int most) {
        VehicleEntity vehicle =
                VehicleTerrainGameTests.vehicle(helper, kind, x, FLOOR + 2.0, z, yaw);
        CarState car = new CarState();
        car.faceYaw(yaw);
        car.speed = -1.0;
        car.oldSpeed = -1.0;
        int ticks = 0;
        int changes = 0;
        Vec3 slide = Vec3.ZERO;
        while (VehicleTerrainGameTests.place(helper, vehicle).y > FLOOR + 1.0E-4) {
            step(vehicle, car, 0);
            ticks++;
            helper.assertTrue(ticks <= most, kind + " stays up");
            Vec3 now = car.slides ? new Vec3(car.slideX, 0.0, car.slideZ).normalize() : slide;
            changes += slide != Vec3.ZERO && now.distanceTo(slide) > 0.1 ? 1 : 0;
            slide = now;
        }
        helper.assertTrue(changes <= 1, kind + " changed its side " + changes + " times");
        vehicle.discard();
    }

    /** Lays rows one block long over 27 blocks, with gaps between them. */
    private static void laySleepers(GameTestHelper helper, int gap) {
        VehicleTerrainGameTests.fill(helper, 13, 4, 11, 39, 4, 13, Blocks.AIR);
        for (int x = 12 + gap + 1; x < 40; x += gap + 1) {
            VehicleTerrainGameTests.fill(helper, x, 4, 11, x, 4, 13, Blocks.STONE);
        }
    }

    private static void overTheSleepers(GameTestHelper helper, VehicleKind kind, int gap) {
        double start = kind == VehicleKind.TRUCK ? 11.2 : 8.0;
        double end = kind == VehicleKind.TRUCK ? 51.0 : 45.0;
        VehicleEntity vehicle =
                VehicleTerrainGameTests.vehicle(helper, kind, start, FLOOR + 4.0, 12.5, EAST);
        try {
            overTheSleepers(helper, vehicle, end, kind + ", gaps of " + gap + ", x ");
        } finally {
            vehicle.discard();
        }
    }

    private static void overTheSleepers(
            GameTestHelper helper, VehicleEntity vehicle, double end, String what) {
        CarState car = new CarState();
        car.faceYaw(vehicle.getYRot());
        car.speed = 2.0;
        int ticks = 0;
        Vec3 place = VehicleTerrainGameTests.place(helper, vehicle);
        while (place.x < end) {
            step(vehicle, car, CarInput.GAS);
            car.speed = Math.min(car.speed, 2.0);
            place = VehicleTerrainGameTests.place(helper, vehicle);
            String name = what + place.x;
            near(helper, place.y, FLOOR + 4.0, 1.0E-4, name + ": the height");
            near(helper, place.z, 12.5, 1.0E-4, name + ": the line");
            ticks++;
            helper.assertTrue(ticks < 600, name + ": it does not get on");
        }
    }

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

    /**
     * How a car stands or flies after a tick, as the driver's client has it. While it slides off
     * over a side its nose sinks already.
     */
    private static final class Seen {
        private final Vec3 place;
        private final boolean flies;

        /** Whether it slides off over a side with no wheel on the ground. */
        private final boolean slides;

        private final double pitch;

        /** Above 0 the right side is up. */
        private final double roll;

        /** The height of the drawn car in the world. */
        private final double height;

        Seen(VehicleEntity vehicle, CarState car, GroundPose ground, int slideTicks) {
            place = vehicle.position();
            flies = car.airTicks > 0;
            slides = slideTicks > 0;
            if (flies) {
                pitch = car.airPitch;
                roll = car.airRoll;
                height = place.y;
            } else {
                VehicleTerrain.groundPose(vehicle, ground);
                pitch = ground.pitchDegrees() - EdgeSlide.NOSE_SINKS * slideTicks;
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
