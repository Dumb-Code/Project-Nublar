package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

/** Unit tests of the distances at which a calf follows its parent, with the bodies of the mod. */
class CalfDistanceTest {
    /** The growth of the calf in each value of a row. */
    private static final double[] GROWTH = {0, 0.25, 0.5, 0.75};

    // The adult hitboxes with SCALE_MODE on (the default), and two of the entity types with it off.
    private static final Adult TYRANNOSAURUS = new Adult("tyrannosaurus_rex", 1.56, 4.0);
    private static final Adult VELOCIRAPTOR = new Adult("velociraptor", 0.67, 2.1);
    private static final Adult DILOPHOSAURUS = new Adult("dilophosaurus", 0.94, 3.01);
    private static final Adult GALLIMIMUS = new Adult("gallimimus", 1.2, 2.6);
    private static final Adult TRICERATOPS = new Adult("triceratops", 1.45, 3.0);
    private static final Adult BRACHIOSAURUS = new Adult("brachiosaurus", 2.37, 12.43);
    private static final Adult TYRANNOSAURUS_MODE_OFF = new Adult("tyrannosaurus_rex", 1, 3);
    private static final Adult BRACHIOSAURUS_MODE_OFF = new Adult("brachiosaurus", 2, 3);

    @Test
    void theStopDistanceOfEachSpeciesAsTheCalfGrows() {
        assertAll(
                () -> assertStops(TYRANNOSAURUS, 1, 3, 4, 4, 4),
                () -> assertStops(VELOCIRAPTOR, 1, 3, 3, 3, 3),
                () -> assertStops(DILOPHOSAURUS, 1, 3, 3, 3, 3),
                () -> assertStops(GALLIMIMUS, 1, 3, 3, 3, 4),
                () -> assertStops(TRICERATOPS, 1, 4, 4, 5, 5),
                () -> assertStops(BRACHIOSAURUS, 1, 4, 5, 5, 6),
                () -> assertStops(TYRANNOSAURUS_MODE_OFF, 1, 3, 3, 4, 4),
                () -> assertStops(BRACHIOSAURUS_MODE_OFF, 1, 4, 4, 5, 5));
    }

    @Test
    void aPairOfTwiceTheSizeStopsFartherAway() {
        double parent = BRACHIOSAURUS.width(1, 2);

        assertEquals(7, CalfDistance.stop(parent, BRACHIOSAURUS.width(0, 2)));
        assertEquals(9, CalfDistance.stop(parent, BRACHIOSAURUS.width(0.5, 2)));
        assertEquals(10, CalfDistance.stop(parent, BRACHIOSAURUS.width(0.75, 2)));
        // The box of 8 blocks would lose a parent at the start distance of 11.
        assertEquals(13, CalfDistance.search(parent, BRACHIOSAURUS.width(0.75, 2)));
    }

    @Test
    void theStartIsAlwaysInsideTheSearchBoxAndBelowSixteen() {
        for (double parent = 0.25; parent <= 12; parent += 0.25) {
            for (double calf = 0.25; calf <= 12; calf += 0.25) {
                int stop = CalfDistance.stop(parent, calf);
                int start = CalfDistance.start(parent, calf);
                int search = CalfDistance.search(parent, calf);
                String widths = "widths " + parent + " and " + calf;
                assertTrue(stop >= 3 && stop <= 12, widths + ": stop " + stop);
                assertEquals(stop + 1, start, widths);
                assertTrue(search >= 8 && search > start, widths + ": search " + search);
                assertTrue(start < 16, widths + ": start " + start);
            }
        }
    }

    /** A half-grown Tyrannosaurus is 2.19 blocks high, so its head is at the parent's feet. */
    @Test
    void aCalfTwoBlocksLowerIsTooNear() {
        // The room between the sides is 0.4 blocks: 1.775 less half of both widths.
        assertTrue(tooNear(boxAt(0, 0.85, 2.19), 1.775, 2));
    }

    /** The same place, but the parent stands 3 blocks higher: the calf is below its feet. */
    @Test
    void aCalfUnderACliffIsNot() {
        assertFalse(tooNear(boxAt(0, 0.85, 2.19), 1.775, 3));
    }

    @Test
    void aCalfWithHalfABlockOfRoomIsNotTooNear() {
        assertTrue(tooNear(boxAt(0, 0.85, 2.19), 1.87, 0));
        assertFalse(tooNear(boxAt(0, 0.85, 2.19), 1.88, 0));
    }

    /** It stops in time: with 0.6 blocks to rest it needs 1.1 blocks of room, not 0.5. */
    @Test
    void theWayToRestIsAPartOfTheRoom() {
        AABB calf = boxAt(0, 0.85, 2.19);
        assertTrue(tooNear(calf, 2.47, 0, 0.6));
        assertFalse(tooNear(calf, 2.48, 0, 0.6));
    }

    /** An adult Tyrannosaurus (clearance width 1.75) beside a half-grown one (1.0). */
    private static boolean tooNear(AABB calf, double parentX, double parentY) {
        return tooNear(calf, parentX, parentY, 0);
    }

    private static boolean tooNear(AABB calf, double parentX, double parentY, double rollBlocks) {
        AABB parent = boxAt(parentX, 1.56, 4).move(0, parentY, 0);
        return CalfDistance.tooNear(calf, parent, 1.75, 1, rollBlocks);
    }

    private static AABB boxAt(double x, double width, double height) {
        return new AABB(x - width / 2, 0, -width / 2, x + width / 2, height, width / 2);
    }

    private static void assertStops(Adult species, double sizeFactor, int... expected) {
        int[] stops = new int[GROWTH.length];
        for (int i = 0; i < GROWTH.length; i++) {
            stops[i] =
                    CalfDistance.stop(
                            species.width(1, sizeFactor), species.width(GROWTH[i], sizeFactor));
        }
        assertArrayEquals(expected, stops, species.toString());
    }

    /** The hitbox of an adult. */
    private record Adult(String species, double boxWidth, double boxHeight) {
        /** The width of the clearance box, with the size shares of the species files. */
        double width(double growth, double sizeFactor) {
            double ratio = GrowthCurve.sizeShare(growth, 0.08, 0.32, 0.25) * sizeFactor;
            return ClearanceBox.of(
                            this.species, this.boxWidth * ratio, this.boxHeight * ratio, ratio)
                    .width();
        }
    }
}
