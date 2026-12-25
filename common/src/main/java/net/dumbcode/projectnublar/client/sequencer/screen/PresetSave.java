package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * "Save preset" of the colour control: one save at a time. Each save gets a number of its own, and
 * it waits from its send until the server's answer to that number ({@link #answered}, F1.5b Task
 * 16): {@code OK} shows "Preset saved", a refusal shows its reason. The answer ends the wait also
 * when the server stored other colours than the ones sent, or the page shows another base by then;
 * the saved preset reaches the screen with the drive stack. The Edit page holds it beside its
 * colour try, so a resize keeps the wait and closing the screen drops it. While it waits, Save
 * preset is off. Not thread-safe: the client thread only.
 */
final class PresetSave {
    /** What shows when the server saved the preset: "Preset saved". */
    static final Component SAVED = Component.translatable(ColourControl.KEY + "saved");

    private int requests;
    private @Nullable Waiting waiting;

    /** Returns true while a sent save waits for the server: Save preset is off. */
    boolean isWaiting() {
        return this.waiting != null;
    }

    /**
     * Returns true when there is nothing to save: no shown layer has a colour ({@link
     * ColourRules#presetColours}), and the server refuses an empty preset ({@code
     * ColourPresets.check}). Save preset is off then.
     *
     * @param shown the model of the candidate with the try
     */
    static boolean isEmpty(EditModel shown) {
        return ColourRules.presetColours(shown).isEmpty();
    }

    /**
     * Starts a save of the shown colours as a preset of the species, made on the screen's view now
     * ({@link EditView}), with the next number of this page's saves.
     *
     * @param containerId the id of the menu
     * @param shown the model of the candidate with the try
     * @return the packet to send, or null while a save waits, with no base species or with no
     *     colour to save ({@link #isEmpty})
     */
    @Nullable
    SaveColourPresetPacket start(int containerId, EditModel shown) {
        EntityType<?> base = shown.candidate().getBaseDino();
        if (this.waiting != null || base == null || isEmpty(shown)) {
            return null;
        }
        int number = ++this.requests;
        this.waiting = new Waiting(number);
        return ColourRules.presetPacket(containerId, base, shown, EditView.version(), number);
    }

    /**
     * Takes the server's answer to a save of this page: the answer to the waiting save ends its
     * wait; an answer of another number changes nothing.
     *
     * @param number the number of the answered save
     * @param verdict the server's verdict
     * @return what the page shows: "Preset saved" for {@code OK}, else the reason; null for an
     *     answer of another number
     */
    @Nullable
    Component answered(int number, EditVerdict verdict) {
        Waiting sent = this.waiting;
        if (sent == null || sent.number() != number) {
            return null;
        }
        this.waiting = null;
        return verdict == EditVerdict.OK ? SAVED : ColourRules.refusal(verdict);
    }

    /**
     * A sent save.
     *
     * @param number the number of the save, which the server's answer carries
     */
    private record Waiting(int number) {}
}
