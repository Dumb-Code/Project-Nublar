package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A car that lies on an edge with its body only slides off to the side where it is free. */
class EdgeSlideTest {
    private static final double EXACT = 1.0E-9;

    /** The deepest ground that counts, less a step: on open edges the car can fall so far. */
    private static final double DEEP = 3.0;

    private final CarSpace space = new CarSpace();
    private final CarSpace.Boxes boxes = new CarSpace.Boxes();
    private final CarState car = new CarState();

    /** The measures of a vehicle: its outline and where its wheels stand. */
    private record Car(
            double length,
            double width,
            double nose,
            double frontAxle,
            double rearAxle,
            double halfTrack) {}

    private static final Car JEEP = new Car(5.89, 2.8, 2.8, 1.69, -1.69, 1.08);
    private static final Car TRUCK = new Car(11.67, 3.63, 1.63, -0.5, -7.82, 1.37);

    /** The edge is to the west, and the nose looks 30 degrees away from it. */
    @Test
    void itSlidesAcrossTheEdgeAndNotAlongTheNoseFasterInEachTick() {
        box(-50.0, 0.0, -50.0, 0.0, 2.0, 50.0);
        set(JEEP, -30.0F, 2.2, 0.0);
        double[] speeds = {0.05, 0.09, 0.13, 0.17};
        for (double speed : speeds) {
            assertTrue(push(-30.0F, DEEP));
            assertEquals(speed, car.slideX, EXACT);
            assertEquals(0.0, car.slideZ, 0.0);
        }
    }

    /** Twelve ticks: the wheels have just left the edge in the first one, and it is free after. */
    @Test
    void aCarWithItsWheelsBeyondAnEdgeIsFreeAfterTwelveTicksAtEveryAngle() {
        box(-50.0, 0.0, -50.0, 0.0, 2.0, 50.0);
        for (Car kind : new Car[] {JEEP, TRUCK}) {
            for (int yaw = 0; yaw < 360; yaw += 3) {
                double x = -mostWestern(kind, yaw);
                car.clear();
                int ticks = 1;
                while (set(kind, yaw, x, 0.0)) {
                    ticks++;
                    assertTrue(ticks <= 12, kind + " at " + yaw + " still hangs");
                    assertTrue(push(yaw, DEEP), kind + " at " + yaw + " finds no way");
                    assertTrue(car.slideX > 0.0, kind + " at " + yaw + " slides back");
                    assertEquals(0.0, car.slideZ, 0.0, kind + " at " + yaw);
                    x += car.slideX;
                }
            }
        }
    }

    /** The side of its outline is a saw blade. Between two teeth a post still holds the car. */
    @Test
    void theEndOfTheWayIsClearOfAThinPostAtEveryAngle() {
        box(0.0, 0.0, 0.0, 0.25, 2.0, 0.25);
        for (int yaw = 0; yaw < 360; yaw += 7) {
            for (double x = -2.0; x < 2.0; x += 0.13) {
                car.clear();
                if (set(JEEP, yaw, x, 0.0) && push(yaw, DEEP)) {
                    double way = Math.hypot(car.slideX, car.slideZ);
                    double whole = (way + car.slideLeft) / way;
                    boolean holds = set(JEEP, yaw, x + whole * car.slideX, whole * car.slideZ);
                    assertFalse(holds, "at " + yaw + " from " + x);
                }
            }
        }
    }

    /** It lies on a pillar with its belly, or with its nose and its tail on two blocks. */
    @Test
    void aCarThatIsCarriedInTheMiddleTakesTheShorterWay() {
        box(0.0, 0.0, 0.0, 1.0, 2.0, 1.0);
        set(JEEP, 0.0F, 0.8, 0.5);
        assertTrue(push(0.0F, DEEP));
        assertEquals(0.05, car.slideX, EXACT);
        car.clear();
        set(JEEP, 0.0F, 0.2, 0.5);
        assertTrue(push(0.0F, DEEP));
        assertEquals(-0.05, car.slideX, EXACT);

        space.clear();
        box(0.0, 0.0, 2.0, 1.0, 2.0, 3.0);
        box(0.0, 0.0, -3.0, 1.0, 2.0, -2.0);
        car.clear();
        set(JEEP, 0.0F, 0.8, 0.0);
        assertTrue(push(0.0F, DEEP));
        assertEquals(0.05, car.slideX, EXACT);
        assertEquals(0.0, car.slideZ, 0.0);
    }

    /** Along the blocks a long car would need more than three and a half blocks. */
    @Test
    void aCarAcrossAPillarAtASlantLeavesItToItsOwnSide() {
        box(0.0, 0.0, 0.0, 1.0, 2.0, 1.0);
        double half = Math.sqrt(0.5);
        // The middle of the pillar is five blocks behind its place, and 0.3 to the left.
        set(TRUCK, 45.0F, 0.5 - 5.0 * half - 0.3 * half, 0.5 + 5.0 * half - 0.3 * half);
        assertTrue(push(45.0F, DEEP));
        assertEquals(-0.05 * half, car.slideX, EXACT);
        assertEquals(-0.05 * half, car.slideZ, EXACT);
    }

    @Test
    void aWallTurnsTheSlideToTheOtherSideAndNoFreeSideEndsIt() {
        box(0.0, 0.0, 0.0, 1.0, 2.0, 1.0);
        box(2.5, 0.0, -50.0, 3.5, 6.0, 50.0);
        set(JEEP, 0.0F, 0.8, 0.5);
        assertTrue(push(0.0F, DEEP));
        assertEquals(-0.05, car.slideX, EXACT);

        // A trench whose walls carry its nose and its tail.
        space.clear();
        box(-50.0, 0.0, 2.0, 50.0, 2.0, 50.0);
        box(-50.0, 0.0, -50.0, 50.0, 2.0, -2.0);
        set(JEEP, 0.0F, 0.0, 0.0);
        assertFalse(push(0.0F, DEEP));
        assertEquals(0.0, car.slideX, 0.0);
        assertEquals(0.0, car.slideZ, 0.0);
    }

    /** At the end of the way across the edge the car would have gone through the post. */
    @Test
    void aPostBesideACornerOfTheCarBlocksTheWayPastIt() {
        box(-50.0, 0.0, -50.0, 0.0, 2.0, 50.0);
        set(JEEP, 45.0F, 1.47, 0.0);
        assertTrue(push(45.0F, DEEP));
        assertEquals(0.05, car.slideX, EXACT);

        box(1.17, 2.0, 2.5, 1.37, 4.0, 2.7);
        assertFalse(push(45.0F, DEEP));
    }

    /** The place between the pillar and the wall is as wide as the Jeep and 0.02 more. */
    @Test
    void aCarKeepsToItsSideAndStopsInANarrowPlace() {
        box(0.0, 0.0, 0.0, 1.0, 2.0, 1.0);
        box(3.82, 0.0, -50.0, 9.0, 6.0, 50.0);
        double x = 0.95;
        while (set(JEEP, 0.0F, x, 0.5)) {
            assertTrue(push(0.0F, DEEP));
            assertTrue(car.slideX > 0.0, "it goes back at " + x);
            assertEquals(0.0, car.slideZ, 0.0);
            x += car.slideX;
        }
        assertEquals(2.45, x, EXACT);
    }

    /** The blocks end as a staircase, and the truck rolls back to them at 1 block per second. */
    @Test
    void aTruckThatRollsBackAtADiagonalSideKeepsToOneSideAndIsSoonFree() {
        for (int x = -20; x < 20; x++) {
            box(x, 0.0, -50.0, x + 1.0, 2.0, -x);
        }
        double x = 3.2;
        double z = 6.94;
        car.speed = -1.0;
        int way = -1;
        int changes = 0;
        int ticks = 1;
        while (set(TRUCK, -6.0F, x, z)) {
            ticks++;
            assertTrue(ticks <= 18, "it still hangs at " + x + ", " + z);
            assertTrue(push(-6.0F, 1.4));
            assertTrue(ticks < 5 || car.speed > -0.9, "its own speed does not fade");
            changes += way >= 0 && car.slideWay != way ? 1 : 0;
            way = car.slideWay;
            x += car.slideX + 0.05 * car.speed * Math.sin(Math.toRadians(6.0));
            z += car.slideZ + 0.05 * car.speed * Math.cos(Math.toRadians(6.0));
        }
        assertTrue(changes <= 1, "it changed its side " + changes + " times");
    }

    /** Else it would tremble between its own way and its slide for as long as the pit is. */
    @Test
    void aCarThatStillHangsAfterTwelveTicksLosesItsOwnSpeed() {
        box(0.0, 0.0, 0.0, 1.0, 2.0, 1.0);
        car.speed = -5.0;
        set(JEEP, 0.0F, 0.8, 0.5);
        for (int tick = 0; tick < 12; tick++) {
            assertTrue(push(0.0F, DEEP));
            // The pillar goes along with the car: it is as far from its free side as before.
            car.slideLeft = 1.75;
        }
        assertEquals(-5.0, car.speed, 0.0);
        push(0.0F, DEEP);
        assertEquals(-4.0, car.speed, EXACT);
        for (int tick = 0; tick < 25; tick++) {
            push(0.0F, DEEP);
        }
        assertEquals(0.0, car.speed, 0.0);

        CarModel.slide(car, false);
        car.speed = 5.0;
        push(0.0F, DEEP);
        assertEquals(5.0, car.speed, 0.0);
    }

    /** Its nose is on the high end. The slab before it is lower, but that is no way out. */
    @Test
    void aCarOnARampLeavesItAcrossItsSideAndNotDownTheSlope() {
        box(-9.0, 0.0, 0.0, 0.0, 2.0, 50.0);
        box(-9.0, 0.0, -1.0, 0.0, 1.5, 0.0);
        box(-9.0, 0.0, -2.0, 0.0, 1.0, -1.0);
        box(-9.0, 0.0, -3.0, 0.0, 0.5, -2.0);
        set(JEEP, 0.0F, -0.1, -2.4);
        assertTrue(push(0.0F, 1.4));
        assertEquals(0.05, car.slideX, EXACT);
        assertEquals(0.0, car.slideZ, 0.0);
    }

    /** On terraces no way of three blocks ends as deep as the ground under its wheels. */
    @Test
    void anyLowerPlaceWillDoWhenTheDeepGroundIsTooFar() {
        box(-50.0, 0.0, -50.0, 0.0, 2.0, 50.0);
        box(0.0, 0.0, -50.0, 50.0, 1.0, 50.0);
        set(JEEP, 0.0F, 1.0, 0.0);
        assertTrue(push(0.0F, DEEP));
        assertEquals(0.05, car.slideX, EXACT);
    }

    /** Whatever the place on the bridge is, and also across it at a slant. */
    @Test
    void aBridgeWithGapsCarriesACarOnAllSidesOfItsMiddle() {
        for (int gap = 1; gap <= 2; gap++) {
            space.clear();
            for (int z = -60; z < 60; z += gap + 1) {
                box(-1.0, 1.0, z, 2.0, 2.0, z + 1.0);
            }
            for (Car kind : new Car[] {JEEP, TRUCK}) {
                for (double z = 0.0; z < 3.0; z += 0.05) {
                    for (float yaw : new float[] {0.0F, 20.0F, 180.0F}) {
                        set(kind, yaw, 0.5 - middleX(kind, yaw), z);
                        assertTrue(
                                space.isCarriedAround(boxes, 0.51),
                                kind + ", gap " + gap + ", at " + z + ", yaw " + yaw);
                    }
                }
            }
        }
    }

    @Test
    void neitherAnEdgeNorANarrowPillarCarriesACarOnAllSides() {
        box(-50.0, 0.0, -50.0, 0.0, 2.0, 50.0);
        for (Car kind : new Car[] {JEEP, TRUCK}) {
            for (int yaw = 0; yaw < 360; yaw += 3) {
                assertTrue(set(kind, yaw, -mostWestern(kind, yaw), 0.0));
                assertFalse(space.isCarriedAround(boxes, 0.51), kind + " at " + yaw);
            }
        }

        space.clear();
        box(0.0, 0.0, -1.0, 1.0, 2.0, 1.0);
        set(JEEP, 0.0F, 0.5, 0.145);
        assertFalse(space.isCarriedAround(boxes, 0.51));
        // It is far below the car, or it is a wall beside it.
        box(-9.0, 0.0, -9.0, 9.0, 1.9, 9.0);
        box(1.9, 0.0, -9.0, 9.0, 3.0, 9.0);
        assertFalse(space.isCarriedAround(boxes, 0.51));
    }

    @Test
    void aSlideRunsOutInAFewTicks() {
        car.slideX = 0.1;
        car.slideZ = -0.2;
        EdgeSlide.runOut(car);
        assertEquals(0.07, car.slideX, EXACT);
        assertEquals(-0.14, car.slideZ, EXACT);
        for (int tick = 1; tick < 9; tick++) {
            EdgeSlide.runOut(car);
        }
        assertEquals(0.0, car.slideX, 0.0);
        assertEquals(0.0, car.slideZ, 0.0);
    }

    private void box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        space.addSolid(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** Sets the car down two blocks high, and returns whether something carries it. */
    private boolean set(Car kind, float yaw, double x, double z) {
        CarSpace.Outline outline =
                CarSpace.Outline.of(kind.length, kind.width, kind.nose, ahead -> 2.0);
        boxes.set(outline, yaw);
        return space.at(x, 2.0, z).isAtEdge(boxes);
    }

    private boolean push(float yaw, double down) {
        CarModel.slide(car, EdgeSlide.push(car, space, boxes, yaw, down));
        return car.slides;
    }

    /** Returns how far to the east the middle of the body is from the place of the car. */
    private static double middleX(Car kind, double yaw) {
        return -(kind.nose - kind.length / 2.0) * Math.sin(Math.toRadians(yaw));
    }

    /** Returns how far to the east the most western wheel is from the place of the car. */
    private static double mostWestern(Car kind, double yaw) {
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        double most = Double.POSITIVE_INFINITY;
        for (double ahead : new double[] {kind.frontAxle, kind.rearAxle}) {
            most = Math.min(most, -kind.halfTrack * Math.abs(cos) - ahead * sin);
        }
        return most;
    }
}
