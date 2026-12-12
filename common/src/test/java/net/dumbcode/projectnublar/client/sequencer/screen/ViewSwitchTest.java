package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.junit.jupiter.api.Test;

/**
 * The Basic and Advanced switch of the Edit page: where each label sits and where the trapezoid
 * goes for it ({@code esub} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}).
 */
class ViewSwitchTest {
    /** The width of "Basic" and "Advanced" in the vanilla font. */
    private static final int BASIC_WIDTH = 26;

    private static final int ADVANCED_WIDTH = 48;

    @Test
    void theLabelsSitAtTheTopLeftWithAdvancedRightOfBasic() {
        assertEquals(10, ViewSwitch.labelX(ViewSwitch.View.BASIC, BASIC_WIDTH));
        assertEquals(39, ViewSwitch.labelX(ViewSwitch.View.ADVANCED, BASIC_WIDTH));
    }

    @Test
    void theTrapezoidGoesUnderTheBasicLabel() {
        assertEquals(
                new ScreenRectangle(-2, 8, BASIC_WIDTH + 24, 10),
                ViewSwitch.trapezoidBox(ViewSwitch.View.BASIC, BASIC_WIDTH, ADVANCED_WIDTH));
    }

    @Test
    void theTrapezoidGoesUnderTheAdvancedLabel() {
        assertEquals(
                new ScreenRectangle(27, 8, ADVANCED_WIDTH + 24, 10),
                ViewSwitch.trapezoidBox(ViewSwitch.View.ADVANCED, BASIC_WIDTH, ADVANCED_WIDTH));
    }

    @Test
    void eachTrapezoidHasItsLabelInTheMiddle() {
        for (ViewSwitch.View view : ViewSwitch.View.values()) {
            int labelWidth = view == ViewSwitch.View.BASIC ? BASIC_WIDTH : ADVANCED_WIDTH;
            int labelX = ViewSwitch.labelX(view, BASIC_WIDTH);
            ScreenRectangle box = ViewSwitch.trapezoidBox(view, BASIC_WIDTH, ADVANCED_WIDTH);
            assertEquals(labelX - box.left(), box.right() - (labelX + labelWidth));
            assertTrue(box.left() < labelX, view + " starts right of its label");
        }
    }

    @Test
    void theAdvancedLabelFitsInsideTheSwitch() {
        int room = ViewSwitch.advancedRoom(BASIC_WIDTH);
        assertTrue(room >= ADVANCED_WIDTH, "\"Advanced\" is cut at " + room + " px");
        assertTrue(
                ViewSwitch.labelX(ViewSwitch.View.ADVANCED, BASIC_WIDTH) + room
                        <= EditLayout.viewSwitch().right(),
                "the Advanced label passes the switch's right edge");
    }
}
