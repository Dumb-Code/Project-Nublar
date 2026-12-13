package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.components.AbstractWidget;

/**
 * The page widgets under an open slot pop-up. The pop-up switches every page widget off and, when
 * it closes, gives each widget its own flag back: a widget of a hidden page, such as the Synthesis
 * tab's Begin button, stays off, so a click on the empty place where it sits does nothing. Client
 * thread only.
 */
final class CoveredWidgets {
    /** Each covered widget's flag from before the pop-up opened; empty while none is covered. */
    private final Map<AbstractWidget, Boolean> flags = new IdentityHashMap<>();

    /**
     * Switches the widgets off. The flags that they had before the first cover are kept, so a
     * second cover while the pop-up stays open, such as a switch to another slot, keeps them.
     *
     * @param widgets the page widgets
     */
    void cover(List<? extends AbstractWidget> widgets) {
        if (this.flags.isEmpty()) {
            for (AbstractWidget widget : widgets) {
                this.flags.put(widget, widget.active);
            }
        }
        for (AbstractWidget widget : widgets) {
            widget.active = false;
        }
    }

    /** Gives each covered widget the flag that it had before the pop-up opened. */
    void uncover() {
        this.flags.forEach((widget, active) -> widget.active = active);
        this.flags.clear();
    }

    /** Forgets the covered widgets without a change, as the screen replaces them on a resize. */
    void forget() {
        this.flags.clear();
    }
}
