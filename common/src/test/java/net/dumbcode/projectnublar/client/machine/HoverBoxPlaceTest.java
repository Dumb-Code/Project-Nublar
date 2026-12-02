package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The place of the hover box on one screen axis: it keeps its place while it fits and moves back
 * from the far edge when it does not, so the whole box stays on the screen at every GUI scale.
 */
class HoverBoxPlaceTest {

    @Test
    void aBoxThatFitsKeepsItsPlace() {
        assertEquals(168, HoverBoxOverlay.place(168, 90, 320));
        assertEquals(230, HoverBoxOverlay.place(230, 90, 320), "a box that ends at the edge fits");
    }

    @Test
    void aBoxPastTheEdgeMovesBack() {
        assertEquals(230, HoverBoxOverlay.place(300, 90, 320));
    }

    @Test
    void aBoxWiderThanTheScreenStartsAtZero() {
        assertEquals(0, HoverBoxOverlay.place(168, 400, 320));
        assertEquals(0, HoverBoxOverlay.place(-40, 90, 320), "a negative offset stops at zero");
    }
}
