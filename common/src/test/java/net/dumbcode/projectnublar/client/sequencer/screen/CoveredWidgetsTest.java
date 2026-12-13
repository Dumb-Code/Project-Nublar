package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * The page widgets under a slot pop-up (review of 0d89ed8c, finding 4): closing a pop-up on the
 * Sequence tab switched the hidden Synthesis tab's Begin button on, so a click on the empty place
 * where it sits toggled synthesis. Two sliders stand in for a widget of the shown page and one of a
 * hidden page.
 */
class CoveredWidgetsTest {
    private final ShareSlider shown = slider();
    private final ShareSlider hidden = slider();
    private final List<ShareSlider> widgets = List.of(this.shown, this.hidden);

    /** A closed pop-up gives each widget its own flag back: the hidden page's widget stays off. */
    @Test
    void aClosedPopupGivesEachWidgetItsOwnFlagBack() {
        this.hidden.active = false;
        CoveredWidgets covered = new CoveredWidgets();

        covered.cover(this.widgets);
        assertFalse(this.shown.active, "a covered widget takes input");
        covered.uncover();

        assertTrue(this.shown.active, "the shown page's widget stays off");
        assertFalse(this.hidden.active, "the hidden page's widget was switched on");
    }

    /** A second cover while the pop-up stays open, such as a switch to another slot, keeps them. */
    @Test
    void aSecondCoverKeepsTheFlagsFromBeforeThePopup() {
        this.hidden.active = false;
        CoveredWidgets covered = new CoveredWidgets();

        covered.cover(this.widgets);
        covered.cover(this.widgets);
        covered.uncover();

        assertTrue(this.shown.active, "the second cover saved the covered flag");
        assertFalse(this.hidden.active);
    }

    private static ShareSlider slider() {
        Identifier sprite = Identifier.fromNamespaceAndPath("projectnublar", "test/slider");
        return new ShareSlider(
                new ShareSlider.Look(sprite, sprite, sprite, sprite),
                Component.literal("Turtle"),
                value -> {},
                value -> {});
    }
}
