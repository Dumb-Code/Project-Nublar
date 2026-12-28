package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * How far the horn and the crashes are heard, and how much speed a hit has cost, from the speeds
 * that the server knows after each tick. The brake of the Jeep takes 1 block per second in a tick.
 * The GameTests have the walls and the sounds.
 */
class VehicleNoiseTest {
    private static final double JEEP_BRAKING = 20.0;
    private static final double EXACT = 1.0E-9;

    private final VehicleNoise.State state = new VehicleNoise.State();
    private double x;
    private double lastSpeed;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // ---- Volume and reach ----

    /**
     * A driver hears his own horn and each hard crash in the outside view too. The camera is
     * farthest away when it looks along the line from the vehicle's place to the point that it
     * turns about: 1.57 + 6.8 blocks for the Jeep, 4.78 + 13.4 for the truck.
     */
    @Test
    void theHornAndAHardCrashReachTheFarthestOutsideCameraOfEachKind() {
        assertReach(VehicleKind.JEEP, VehicleHandling.JEEP_START, 8.37, 16.0F);
        assertReach(VehicleKind.TRUCK, VehicleHandling.TRUCK_START, 18.18, 32.0F);
    }

    /** From a loss of 3 to one of 10 blocks per second. A light touch is no sound for far away. */
    @Test
    void aSlowBumpIsSoftAndCarriesSixteenBlocksForBothKinds() {
        for (VehicleKind kind : VehicleKind.values()) {
            assertEquals(0.3, VehicleNoise.crashVolume(kind, 3.0), EXACT);
            assertEquals(0.45, VehicleNoise.crashVolume(kind, 6.5), EXACT);
            assertEquals(0.6, VehicleNoise.crashVolume(kind, 9.999), 0.001);
            assertEquals(16.0F, reach(VehicleNoise.crashVolume(kind, 9.999)));
        }
    }

    @Test
    void aHardCrashIsLouderThanEachBumpAndThatOfAJeepIsNeverAboveOne() {
        assertEquals(0.7, VehicleNoise.crashVolume(VehicleKind.JEEP, 10.0), EXACT);
        assertEquals(1.0, VehicleNoise.crashVolume(VehicleKind.JEEP, 28.0), EXACT);
        assertEquals(1.0, VehicleNoise.crashVolume(VehicleKind.JEEP, 40.0), EXACT);
        assertEquals(2.0, VehicleNoise.crashVolume(VehicleKind.TRUCK, 10.0), EXACT);
        assertEquals(2.0, VehicleNoise.crashVolume(VehicleKind.TRUCK, 40.0), EXACT);
    }

    private static void assertReach(
            VehicleKind kind, VehicleHandling handling, double farthestCamera, float reach) {
        VehicleSpec.Point target = kind.spec().viewTarget();
        double toTarget = Math.hypot(Math.hypot(target.forward(), target.left()), target.up());
        double camera = toTarget + handling.extras().cameraDistance();
        assertEquals(farthestCamera, camera, 0.01, "the farthest camera of " + kind);
        assertTrue(reach > camera, "the camera of " + kind + " is out of reach");
        assertEquals(reach, reach(VehicleNoise.hornVolume(kind)), "the horn of " + kind);
        assertEquals(reach, reach(VehicleNoise.crashVolume(kind, 10.0)), "a crash of " + kind);
    }

    /** Asks the game how far it sends a sound of a volume, in blocks. */
    private static float reach(double volume) {
        return SoundEvent.createVariableRangeEvent(Constants.modLoc("any"))
                .getRange((float) volume);
    }

    // ---- The horn ----

    /** The press tells of itself, and then the held key once in 20 ticks. */
    @Test
    void aHeldHornSendsTheGameEventOnceInTwentyTicks() {
        assertTrue(state.takeHorn(100));
        List<Long> events = new ArrayList<>();
        for (long now = 100; now <= 165; now++) {
            if (state.takeHornEvent(now)) {
                events.add(now);
            }
        }
        assertEquals(List.of(120L, 140L, 160L), events);

        assertTrue(state.takeHorn(170), "a new press");
        assertFalse(state.takeHornEvent(180));
        assertTrue(state.takeHornEvent(190));
    }

    /** Else a changed client could write it, or it would switch something else. */
    @Test
    void theBitOfTheHornIsNoOtherBit() {
        int others =
                VehicleEntity.DRIVER_BITS
                        | VehicleEntity.LIGHTS
                        | VehicleEntity.WINCH_PULL
                        | VehicleEntity.RADIO_ON;
        assertEquals(1, Integer.bitCount(VehicleNoise.HORN));
        assertEquals(0, others & VehicleNoise.HORN);
    }

    // ---- One in ten ticks ----

    /** A crash and a thud on the closed roof both ask here, in any order. */
    @Test
    void twoCrashSoundsOfAVehicleAreAtLeastTenTicksApart() {
        assertTrue(state.takeCrash(100));
        assertFalse(state.takeCrash(101));
        assertFalse(state.takeCrash(109));
        assertTrue(state.takeCrash(110), "one that was refused does not count");
        assertFalse(state.takeCrash(119));
        assertTrue(state.takeCrash(120));
    }

    // ---- What is right ahead ----

    /**
     * A Jeep at 28 blocks per second hits a parked truck that is turned by 30 degrees. It slides a
     * little to the side in the tick of the hit, and has more than 0.3 block free again then.
     */
    @Test
    void aParkedTruckTurnedByThirtyDegreesIsRightAheadAfterAHardHit() {
        for (float side = 0.0F; side < 360.0F; side += 90.0F) {
            assertTruckIsAheadAfterAHit(side + 5.0F, 30.0F);
            assertTruckIsAheadAfterAHit(side - 5.0F, -30.0F);
        }
    }

    private static void assertTruckIsAheadAfterAHit(float yaw, float truckTurn) {
        CarSpace.Boxes jeep = boxes(VehicleSpec.JEEP, yaw);
        double truckX = VehicleSpec.offsetX(22.0, 0.0, yaw);
        double truckZ = VehicleSpec.offsetZ(22.0, 0.0, yaw);
        CarSpace space = new CarSpace();
        space.addCar(boxes(VehicleSpec.TRUCK, yaw + truckTurn), truckX, 0.0, truckZ);
        CarSpace.Way way = new CarSpace.Way();
        space.at(0.0, 0.0, 0.0);
        String hit = "a hit at yaw " + yaw + " on a truck turned by " + truckTurn;
        assertTrue(VehicleNoise.isStopped(space, jeep, yaw, 1.4, 20, way), "no " + hit);
        assertTrue(Math.hypot(way.x, way.z) < 0.9, "no hard one: " + hit);
        int steps = VehicleNoise.stepsToVehicle(0.0);
        assertTrue(VehicleNoise.isStopped(space, jeep, yaw, 0.3, steps, way), hit);
    }

    private static CarSpace.Boxes boxes(VehicleSpec spec, float yaw) {
        CarSpace.Boxes boxes = new CarSpace.Boxes();
        boxes.set(
                CarSpace.Outline.of(
                        spec.length(),
                        spec.bodyWidth(),
                        spec.nose(),
                        forward -> spec.topAt(forward, false)),
                yaw);
        return boxes;
    }

    // ---- The loss of speed ----

    /** In the tick of the hit the car goes the way that is left up to the wall. */
    @Test
    void aHitCountsWholeAlsoWhenItIsSpreadOverTwoTicks() {
        drive(28.0, 28.0, 25.2);
        assertEquals(2.8, loss(), EXACT);
        drive(0.0);
        assertEquals(28.0, loss(), EXACT);
    }

    @Test
    void aSlowBumpInTwoSmallPartsCountsAsOne() {
        drive(4.0, 4.0, 2.0);
        assertEquals(2.0, loss(), EXACT);
        drive(0.0);
        assertEquals(4.0, loss(), EXACT);
    }

    @Test
    void theBrakeIsNoHit() {
        drive(28.0, 27.0, 26.0, 25.0);
        assertEquals(0.0, loss(), EXACT);
    }

    /** Three ticks with no word of the client, then its four moves at once. */
    @Test
    void theBrakeOverALateConnectionIsNoHit() {
        drive(28.0, 28.0);
        stay(3);
        drive(24.0);
        assertEquals(0.0, loss(), EXACT);
        stay(3);
        drive(20.0);
        assertEquals(0.0, loss(), EXACT);
        stay(3);
        drive(0.0);
        assertEquals(24.0, loss(), EXACT);
    }

    /** The guard shares its way out over two ticks, so it looks like half of the speed. */
    @Test
    void oneMoveThatComesLateIsNoHit() {
        drive(28.0, 28.0);
        stay(1);
        drive(14.0);
        assertEquals(0.0, loss(), EXACT);
        drive(28.0, 28.0);
        assertEquals(0.0, loss(), EXACT);
    }

    /** A tick with no word, then two moves at once, and the second one has hit something. */
    @Test
    void aHitBehindALateMoveIsHeardWithTheNextMove() {
        drive(28.0, 28.0);
        stay(1);
        drive(14.0);
        assertEquals(0.0, loss(), EXACT);
        drive(14.0);
        assertEquals(14.0, loss(), EXACT);
    }

    /** At 5 blocks per second after two ticks it is at most 10. */
    @Test
    void aHitThatNoLateMoveExplainsIsHeardAtOnce() {
        drive(28.0, 28.0);
        stay(1);
        drive(5.0);
        assertEquals(18.0, loss(), EXACT);
    }

    /** After ten ticks with no move the server takes the speed of a car as 0. */
    @Test
    void aClientThatFallsSilentHasNotHitAnything() {
        drive(28.0, 28.0);
        stay(9);
        assertTrue(state.measure(0.0, new Vec3(x, 0.0, 0.0)));
        assertEquals(0.0, loss(), EXACT);
        drive(5.0);
        assertEquals(0.0, loss(), EXACT);
    }

    @Test
    void aHitInReverseCountsToo() {
        drive(-9.0, -9.0, 0.0);
        assertEquals(9.0, loss(), EXACT);
    }

    private double loss() {
        return state.loss(JEEP_BRAKING);
    }

    private void drive(double... speeds) {
        for (double speed : speeds) {
            x += speed / 20.0;
            lastSpeed = speed;
            assertTrue(state.measure(speed, new Vec3(x, 0.0, 0.0)), "a move at " + speed);
        }
    }

    private void stay(int ticks) {
        Vec3 place = new Vec3(x, 0.0, 0.0);
        for (int tick = 0; tick < ticks; tick++) {
            assertFalse(state.measure(lastSpeed, place), "no move");
        }
    }
}
