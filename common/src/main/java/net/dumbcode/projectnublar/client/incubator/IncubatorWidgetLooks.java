package net.dumbcode.projectnublar.client.incubator;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Look;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.minecraft.resources.Identifier;

/** Incubator plates, icons, cues and motion. The sprites carry the state colours. */
final class IncubatorWidgetLooks {
    private static final int PAPER = 0xFFD8D8CE;
    private static final int GLOW_MARGIN = 14;
    private static final StatusChip.Look OK = still("chip_ok", "icon_ok");
    private static final StatusChip.Look WARN = still("chip_warn", "icon_warn");
    private static final StatusChip.Look FAULT = still("chip_fault", "icon_fault");
    private static final StatusChip.Look RUN =
            new StatusChip.Look(
                    new StatusChip.ColouredFrame(sprite("chip_run")),
                    new StatusChip.IconStrip(sprite("icon_run_ring"), 16, 14),
                    PAPER,
                    false);
    private static final Identifier MESSAGE_BAR_OK = sprite("message_bar_ok");
    private static final Identifier MESSAGE_BAR_FAULT = sprite("message_bar_fault");

    static final Identifier SLOT_BULB = sprite("slot_bulb");
    static final Identifier SLOT_CONTAINER = sprite("slot_container");
    static final Identifier CUE_OK = sprite("cue_ok");
    static final Identifier CUE_FULL = sprite("cue_full");
    static final Identifier CUE_CHECK = sprite("cue_check");
    static final Identifier CUE_CROSS = sprite("cue_cross");
    // The glow sprite already peaks at the top of the pulse.
    static final NextInputGlow.Look NEXT_SLOT =
            new NextInputGlow.Look(
                    sprite("glow_slot_warn"), GLOW_MARGIN, NextInputGlow.PEAK_OPACITY);
    static final Identifier MESSAGE = sprite("message");
    static final EventMessage.Look SLIDE =
            new EventMessage.Look(
                    new EventMessage.FrameInsets(6, 6, 6, 6),
                    PAPER,
                    new EventMessage.Slide(0.3, Easing.MESSAGE_STAY_SECONDS, 0.2, 8));

    private IncubatorWidgetLooks() {
        throw new AssertionError("No instances");
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc("incubator/" + name);
    }

    private static StatusChip.Look still(String frame, String icon) {
        return new StatusChip.Look(
                new StatusChip.ColouredFrame(sprite(frame)),
                StatusChip.IconSteps.still(sprite(icon)),
                PAPER,
                false);
    }

    static StatusChip.Look chip(Look look) {
        return switch (look) {
            case OK -> OK;
            case WARN -> WARN;
            case RUN -> RUN;
            case FAULT -> FAULT;
        };
    }

    /** Returns the strip at the left of a message: red for a loss, green for any other. */
    static Identifier messageBar(Look look) {
        return look == Look.FAULT ? MESSAGE_BAR_FAULT : MESSAGE_BAR_OK;
    }
}
