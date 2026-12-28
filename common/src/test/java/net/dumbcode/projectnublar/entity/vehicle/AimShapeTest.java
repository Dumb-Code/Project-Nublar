package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Where a look ray meets a vehicle: at its solid boxes on level ground, at the drawn body on a
 * slope, and at its wheels.
 *
 * <p>A {@link Vec3} of this test is a place in the level of a vehicle that looks to the south from
 * the origin: x is left, y up and z forward.
 */
class AimShapeTest {
    private static final VehicleSpec JEEP = VehicleSpec.JEEP;
    private static final VehicleSpec TRUCK = VehicleSpec.TRUCK;

    private static final int ROLL_BAR = 1;
    private static final int SOFT_TOP = 2;

    /** The lower part of the drawn door panel of the Jeep on the driver's side. */
    private static final Vec3 DOOR = new Vec3(1.05, 1.0, -0.3);

    /** The eye of a player over the ground that he stands on. */
    private static final double EYE = 1.62;

    /** So far a survival player reaches an entity. */
    private static final double REACH = 3.0;

    private final AimShape.Hit hit = new AimShape.Hit();

    // ---- Level ground ----

    /** Each way of the parts and the roof to make a box higher or lower is here once. */
    @Test
    void onLevelGroundTheShapeIsWhereTheBoxesAre() {
        assertSameAsTheBoxes(JEEP, ROLL_BAR, JEEP.allParts());
        assertSameAsTheBoxes(JEEP, SOFT_TOP, JEEP.allParts());
        assertSameAsTheBoxes(JEEP, ROLL_BAR, 1);
        assertSameAsTheBoxes(TRUCK, 1, TRUCK.allParts());
        assertSameAsTheBoxes(TRUCK, 1, TRUCK.allParts() & ~(1 << TRUCK.cabBit()));
    }

    /** Looks from all around at the vehicle; a wheel can only be nearer than the nearest box. */
    private void assertSameAsTheBoxes(VehicleSpec spec, int variation, int parts) {
        Random random = new Random(43);
        double middle = (spec.nose() + spec.tail()) / 2.0;
        int found = 0;
        for (int look = 0; look < 3000; look++) {
            double around = random.nextDouble() * Math.TAU;
            double away = spec.length() / 2.0 + 2.0;
            Vec3 eye =
                    new Vec3(
                            away * Math.sin(around),
                            random.nextDouble() * 6.0,
                            middle + away * Math.cos(around));
            Vec3 at =
                    new Vec3(
                            random.nextDouble() * 5.0 - 2.5,
                            random.nextDouble() * 5.0 - 0.5,
                            middle + (random.nextDouble() - 0.5) * (spec.length() + 2.0));
            Vec3 way = at.subtract(eye).scale(3.0);

            int nearest = -1;
            double least = Double.POSITIVE_INFINITY;
            List<VehicleSpec.Section> sections = spec.sections();
            for (int i = 0; i < sections.size(); i++) {
                Optional<Vec3> place =
                        box(spec, sections.get(i), variation, parts).clip(eye, eye.add(way));
                double share = place.map(p -> p.distanceTo(eye) / way.length()).orElse(least);
                if (share < least - 1.0E-9) {
                    least = share;
                    nearest = i;
                }
            }

            boolean meets = first(spec, variation, parts, eye, way) && hit.share <= 1.0;
            if (meets && hit.kind == AimShape.Kind.WHEEL) {
                assertTrue(hit.share <= least, "look " + look + ": a box is before the wheel");
            } else {
                assertEquals(nearest >= 0, meets, "look " + look);
                assertEquals(nearest >= 0 ? least : 0.0, meets ? hit.share : 0.0, 1.0E-6);
                found += meets ? 1 : 0;
            }
        }
        assertTrue(found > 500, "only " + found + " looks met a box");
    }

    /** A section as {@code VehicleSections} places it for a vehicle that looks to the south. */
    private static AABB box(
            VehicleSpec spec, VehicleSpec.Section section, int variation, int parts) {
        double half = section.size() / 2.0;
        return new AABB(
                section.left() - half,
                section.bottom(spec.hasAllWheels(parts)),
                section.forward() - half,
                section.left() + half,
                section.top(spec.closedRoof(variation, parts)),
                section.forward() + half);
    }

    @Test
    void aBoxAroundTheEyeIsNoTarget() {
        // On a slope the drawn deck can be around the head of a player who stands beside it.
        Vec3 inTheDeck = new Vec3(0.0, 1.5, -5.0);
        assertFalse(first(TRUCK, 1, TRUCK.allParts(), inTheDeck, new Vec3(0.0, 3.0, 0.0)));
    }

    // ---- Slopes ----

    @Test
    void noseDownOneInTwoARayAtTheDrawnDoorHits() {
        assertTheDoorIsHitBelowTheBoxes(-0.5, 0.0);
    }

    @Test
    void noseUpOneInTwoARayAtTheDrawnDoorHits() {
        assertTheDoorIsHitBelowTheBoxes(0.5, 0.0);
    }

    @Test
    void acrossASlopeOfOneInTwoARayAtTheDrawnDoorHits() {
        assertTheDoorIsHitBelowTheBoxes(0.0, -0.5);
    }

    /**
     * A Jeep stands on even ground that rises by so much per block forward and to the left, and a
     * player on the same ground looks at the door from 1.6 blocks beside it.
     */
    private void assertTheDoorIsHitBelowTheBoxes(double perForward, double perLeft) {
        // The place of a vehicle is as high as the highest ground under it.
        double place =
                Math.max(perForward * JEEP.nose(), perForward * JEEP.tail())
                        + Math.abs(perLeft) * JEEP.bodyWidth() / 2.0;
        GroundPose pose = new GroundPose(JEEP.wheelCount());
        GroundPose.solve(
                pose,
                (forward, left) -> perForward * forward + perLeft * left - place,
                JEEP.wheelForward(),
                JEEP.wheelLeft(),
                JEEP.baseline(),
                JEEP.track(),
                0.0);
        Vec3 door =
                new RiderSeats.Tilt(
                                pose.pitchDegrees(),
                                pose.rollDegrees(),
                                pose.chassisHeight(),
                                pose.pivotForward())
                        .move(DOOR.z, DOOR.x, DOOR.y, 0.0F);
        double left = door.x + 1.6;
        Vec3 eye = new Vec3(left, perForward * door.z + perLeft * left - place + EYE, door.z);
        Vec3 way = door.subtract(eye).normalize().scale(REACH);

        for (VehicleSpec.Section section : JEEP.sections()) {
            assertTrue(
                    box(JEEP, section, ROLL_BAR, JEEP.allParts()).clip(eye, eye.add(way)).isEmpty(),
                    () -> "the level box meets the ray: " + section);
        }

        double[] eyeInBody = inFrame(eye);
        double[] wayInBody = inFrame(way);
        DyeAim.turnIntoBody(pose, eyeInBody, wayInBody);
        assertTrue(AimShape.first(JEEP, ROLL_BAR, JEEP.allParts(), eyeInBody, wayInBody, hit));
        assertEquals(AimShape.Kind.SECTION, hit.kind);
        assertTrue(hit.share < 1.0, "beyond his reach");
        // The outer side of the left sections, a little before the door that he looks at.
        assertEquals(1.47, hit.left, 1.0E-6);
        assertEquals(DOOR.z, hit.forward, 0.2);
        assertEquals(DOOR.y, hit.up, 0.3);
    }

    // ---- Wheels ----

    @Test
    void aRayUnderTheBodyBetweenTheWheelsHitsNothing() {
        Vec3 across = new Vec3(-20.0, 0.0, 0.0);
        assertFalse(first(JEEP, ROLL_BAR, JEEP.allParts(), new Vec3(4.0, 0.3, 0.0), across));
        assertFalse(first(TRUCK, 1, TRUCK.allParts(), new Vec3(4.0, 0.7, -3.5), across));
        assertFalse(first(TRUCK, 1, TRUCK.allParts(), new Vec3(4.0, 0.2, 0.8), across));

        Vec3 along = new Vec3(0.0, 0.0, 30.0);
        assertFalse(first(JEEP, ROLL_BAR, JEEP.allParts(), new Vec3(0.0, 0.3, -9.0), along));
        assertFalse(first(TRUCK, 1, TRUCK.allParts(), new Vec3(0.0, 0.3, -15.0), along));
    }

    @Test
    void aRayAtTheLowerHalfOfEachWheelHitsThatWheel() {
        assertEachWheelIsHit(JEEP, new int[] {0, 6, 1, 7});
        assertEachWheelIsHit(TRUCK, new int[] {2, 8, 10, 3, 9, 11});
    }

    /**
     * @param over the section over each wheel
     */
    private void assertEachWheelIsHit(VehicleSpec spec, int[] over) {
        assertEquals(over.length, spec.wheelCount());
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            double forward = spec.wheelForward()[wheel];
            double side = Math.signum(spec.wheelLeft()[wheel]);
            Vec3 eye = new Vec3(side * 4.0, 1.0, forward);
            Vec3 low = new Vec3(spec.wheelLeft()[wheel], 0.1, forward);
            assertTrue(first(spec, 1, spec.allParts(), eye, low.subtract(eye)), "wheel " + wheel);
            assertEquals(AimShape.Kind.WHEEL, hit.kind, "wheel " + wheel);
            assertEquals(wheel, hit.index);
            double outside = Math.abs(spec.wheelLeft()[wheel]) + spec.tyreWidth() / 2.0;
            assertEquals(side * outside, hit.left, 1.0E-9);

            assertEquals(over[wheel], AimShape.sectionOfWheel(spec, wheel));
            // A click on any place of the wheel counts for that section.
            VehicleSpec.Section section = spec.sections().get(over[wheel]);
            for (double end : new double[] {-spec.wheelRadius(), spec.wheelRadius()}) {
                double[] edge = {forward + end, side * outside, 0.0};
                assertTrue(AimShape.covers(section, edge, 0.1), "wheel " + wheel);
            }
        }
    }

    /** His eye is in the front of a Jeep that has lost a wheel, and he looks down at that place. */
    @Test
    void aWheelThatIsNotFittedHasNoBox() {
        Vec3 eye = new Vec3(1.08, 1.6, 1.69);
        Vec3 down = new Vec3(0.0, -1.0, 0.0);
        int frontLeft = 1 << JEEP.wheelBit(0);
        int rearLeft = 1 << JEEP.wheelBit(1);
        assertTrue(first(JEEP, ROLL_BAR, JEEP.allParts() & ~rearLeft, eye, down));
        assertEquals(AimShape.Kind.WHEEL, hit.kind);
        assertFalse(first(JEEP, ROLL_BAR, JEEP.allParts() & ~frontLeft, eye, down));
        assertEquals(AimShape.Kind.NONE, hit.kind);
    }

    // ---- The clicked place ----

    @Test
    void aPlaceCountsOnTheShapeAndWithinTheMarginOfIt() {
        assertTrue(holds(new Vec3(1.47, 1.25, -0.3)), "on the side");
        assertTrue(holds(new Vec3(1.56, 1.25, -0.3)), "just beside it");
        assertFalse(holds(new Vec3(1.58, 1.25, -0.3)), "farther beside it");
        assertFalse(holds(new Vec3(0.5, 1.86, -0.3)), "over the open body");

        double outside = 1.08 + JEEP.tyreWidth() / 2.0;
        assertTrue(holds(new Vec3(outside, 0.2, 1.69)), "on the wheel");
        assertFalse(holds(new Vec3(outside + 0.11, 0.2, 1.69)), "beside the wheel");
        assertFalse(holds(new Vec3(outside, 0.2, 0.0)), "between the wheels");
    }

    private static boolean holds(Vec3 place) {
        return AimShape.holds(JEEP, ROLL_BAR, JEEP.allParts(), inFrame(place), 0.1);
    }

    // ---- Helpers ----

    private boolean first(VehicleSpec spec, int variation, int parts, Vec3 eye, Vec3 way) {
        return AimShape.first(spec, variation, parts, inFrame(eye), inFrame(way), hit);
    }

    private static double[] inFrame(Vec3 place) {
        return new double[] {place.z, place.x, place.y};
    }
}
