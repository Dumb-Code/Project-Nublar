package net.dumbcode.projectnublar.client.printer;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.Look;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.minecraft.resources.Identifier;

/** Printer plates, icons and motion. The sprites carry the state colours. */
final class EggPrinterWidgetLooks {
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

    static final Identifier CHIP_EDGE = sprite("chip_edge");
    static final Identifier EGG_LINES = sprite("egg_lines");
    static final Identifier SLOT_CHIP = sprite("slot_chip");
    static final Identifier SLOT_SENSOR = sprite("slot_sensor");
    // The glow sprites already peak at alpha 166, the top of the pulse.
    static final NextInputGlow.Look NEXT_SLOT =
            new NextInputGlow.Look(
                    sprite("glow_slot_warn"), GLOW_MARGIN, NextInputGlow.PEAK_OPACITY);
    static final NextInputGlow.Look DONE_SLOT =
            new NextInputGlow.Look(sprite("glow_slot_ok"), GLOW_MARGIN, NextInputGlow.PEAK_OPACITY);
    static final Identifier MESSAGE = sprite("message");
    static final Identifier MESSAGE_BAR = sprite("message_bar_ok");
    static final EventMessage.Look SLIDE =
            new EventMessage.Look(
                    new EventMessage.FrameInsets(6, 6, 6, 6),
                    PAPER,
                    new EventMessage.Slide(0.3, Easing.MESSAGE_STAY_SECONDS, 0.2, 8));

    private EggPrinterWidgetLooks() {
        throw new AssertionError("No instances");
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc("egg_printer/" + name);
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
}
