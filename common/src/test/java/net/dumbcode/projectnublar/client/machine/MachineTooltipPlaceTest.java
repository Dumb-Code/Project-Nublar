package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.junit.jupiter.api.Test;

/**
 * The place of a machine screen's tooltip in a 320 x 240 window: the vanilla positioner gives the
 * corner of the text, and the hover frame around it, 4 px on each side, stays on the screen.
 */
class MachineTooltipPlaceTest {
    private static final int GUI_WIDTH = 320;
    private static final int GUI_HEIGHT = 240;
    private static final int TEXT_WIDTH = 100;
    private static final int TEXT_HEIGHT = 19;

    private static Vector2ic placeAt(int mouseX, int mouseY) {
        Vector2ic corner =
                DefaultTooltipPositioner.INSTANCE.positionTooltip(
                        GUI_WIDTH, GUI_HEIGHT, mouseX, mouseY, TEXT_WIDTH, TEXT_HEIGHT);
        return MachineTooltip.place(corner, TEXT_WIDTH, TEXT_HEIGHT, GUI_WIDTH, GUI_HEIGHT);
    }

    @Test
    void theFrameStaysInsideTheScreenAtTheRightEdge() {
        // The text ends exactly at the edge, so vanilla keeps it there and the border is outside.
        assertEquals(new Vector2i(320 - 4 - 100, 88), placeAt(208, 100));
    }

    @Test
    void theFrameStaysInsideTheScreenAtTheBottomEdge() {
        // Two lines: vanilla keeps 3 px below the text, 1 px less than the border.
        assertEquals(new Vector2i(112, 240 - 4 - 19), placeAt(100, 239));
    }

    @Test
    void theFrameStaysInsideTheScreenAtTheTopEdge() {
        assertEquals(new Vector2i(112, 4), placeAt(100, 2));
    }

    @Test
    void aTooltipInTheMiddleDoesNotMove() {
        Vector2ic middle = new Vector2i(112, 88);
        Vector2ic corner = new Vector2i(0, 0);

        assertSame(
                middle,
                MachineTooltip.place(middle, TEXT_WIDTH, TEXT_HEIGHT, GUI_WIDTH, GUI_HEIGHT));
        assertEquals(
                new Vector2i(4, 4),
                MachineTooltip.place(corner, TEXT_WIDTH, TEXT_HEIGHT, GUI_WIDTH, GUI_HEIGHT),
                "the same tooltip in the corner moves by its border");
    }
}
