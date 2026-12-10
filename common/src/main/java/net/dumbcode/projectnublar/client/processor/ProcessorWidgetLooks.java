package net.dumbcode.projectnublar.client.processor;

import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.processor.ProcessorScreenPlaces.InputPlace;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The Processor's slate frames, icons, label colour and message motion. */
final class ProcessorWidgetLooks {
    static final String KEY = "gui.projectnublar.processor.";
    private static final int WHITE = 0xFFFFFFFF;
    private static final int AMBER = 0xFFF0B43C;
    private static final int MESSAGE_FRAME_ROOM = 16;
    static final StatusChip.Look WARN =
            chip("chip_warn", StatusChip.IconSteps.still(sprite("icon_warn")));
    static final StatusChip.Look RUN =
            chip("chip_run", new StatusChip.IconStrip(sprite("icon_run_ring"), 16, 14));
    static final StatusChip.Look OK =
            chip("chip_ok", StatusChip.IconSteps.still(sprite("icon_ok")));

    /** The red chip of a fault that holds the run: "No power" or "Output full" (D533). */
    static final StatusChip.Look FAULT =
            chip("chip_fault", StatusChip.IconSteps.still(sprite("icon_fault")));

    static final NextInputGlow.Look NEXT_SLOT =
            new NextInputGlow.Look(sprite("glow_slot_warn"), 3, 1);
    static final NextInputGlow.Look DONE_SLOT =
            new NextInputGlow.Look(sprite("glow_slot_ok"), 3, 1);
    static final NextInputGlow.Look ARROW = new NextInputGlow.Look(sprite("glow_arrow"), 3, 1);
    static final Identifier MESSAGE = sprite("message");
    static final Identifier WATER_BAR = sprite("message_bar_water");
    static final Identifier OK_BAR = sprite("message_bar_ok");
    static final EventMessage.Look SLIDE =
            new EventMessage.Look(
                    EventMessage.FrameInsets.NONE,
                    WHITE,
                    new EventMessage.Slide(0.3, Easing.MESSAGE_STAY_SECONDS, 0.2, 8));

    private ProcessorWidgetLooks() {
        throw new AssertionError();
    }

    static Identifier sprite(String name) {
        return Constants.modLoc("processor/" + name);
    }

    static Component tubeMessage(
            Component name, String percent, int panelWidth, ToIntFunction<Component> measure) {
        Component full = Component.translatable(KEY + "message.tube", name, percent);
        int room = panelWidth - MESSAGE_FRAME_ROOM;
        if (measure.applyAsInt(full) <= room) {
            return full;
        }
        String shortKey = KEY + "message.tube_short";
        Component brief = Component.translatable(shortKey, name, percent);
        if (measure.applyAsInt(brief) <= room) {
            return brief;
        }
        // Measure the whole translated line, preserving the percent and its position in the
        // language.
        String fitted =
                TextFit.fit(
                        name.getString(),
                        room,
                        candidate ->
                                measure.applyAsInt(
                                        Component.translatable(
                                                shortKey, Component.literal(candidate), percent)));
        return Component.translatable(shortKey, Component.literal(fitted), percent);
    }

    private static StatusChip.Look chip(String frame, StatusChip.Icon icon) {
        return new StatusChip.Look(new StatusChip.ColouredFrame(sprite(frame)), icon, WHITE, false);
    }

    static EmptySlotIcon.Label label(String key, InputPlace place) {
        return new EmptySlotIcon.Label(
                Component.translatable(KEY + "label." + key),
                AMBER,
                place.labelX() - place.slotX(),
                place.labelY() - place.slotY(),
                place.centred());
    }
}
