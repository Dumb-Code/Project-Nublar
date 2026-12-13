package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * "Save preset" of the colour control: one save at a time. A save waits from its send until the
 * drive in the slot holds the sent colours as a new preset of the species it was saved for ({@link
 * #landed}), whatever base the page shows by then, or the server refuses it ({@link #refused}). The
 * Edit page holds it beside its colour try, so a resize keeps the wait and closing the screen drops
 * it. While it waits, Save preset is off. Not thread-safe: the client thread only.
 */
final class PresetSave {
    private @Nullable Waiting waiting;

    /** Returns true while a sent save waits for the server: Save preset is off. */
    boolean isWaiting() {
        return this.waiting != null;
    }

    /**
     * Returns true when there is nothing to save: the shown genome has no layer colour, and the
     * server refuses an empty preset ({@code ColourPresets.check}). Save preset is off then.
     *
     * @param shown the model of the candidate with the try
     */
    static boolean isEmpty(EditModel shown) {
        return shown.candidate().layerColours().isEmpty();
    }

    /**
     * Starts a save of the shown colours as a preset of the species.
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
        DriveData drive = shown.sources().drive();
        SaveColourPresetPacket packet = ColourRules.presetPacket(containerId, shown);
        this.waiting =
                new Waiting(
                        drive.id().orElse(null),
                        base,
                        drive.colourPresets(base).size(),
                        packet.colours());
        return packet;
    }

    /**
     * Ends the wait when the drive in the slot holds the save: the same drive, and the sent colours
     * among the presets of the saved species added since the send. The base that the page shows now
     * does not count, so a switch to another species during the save ends the wait too.
     *
     * @param now the drive in the slot now
     * @return true when the wait ended here: "Preset saved" shows
     */
    boolean landed(DriveData now) {
        Waiting sent = this.waiting;
        if (sent == null || !sent.isDoneOn(now)) {
            return false;
        }
        this.waiting = null;
        return true;
    }

    /**
     * Ends the wait at the server's refusal of a save.
     *
     * @return true when a save waited: the refusal is its, and its reason shows
     */
    boolean refused() {
        if (this.waiting == null) {
            return false;
        }
        this.waiting = null;
        return true;
    }

    /**
     * A sent save.
     *
     * @param drive the id of the drive in the slot at the send; null for a drive with no id, which
     *     the server may name before the save lands
     * @param species the base species
     * @param countBefore the species' preset count at the send
     * @param colours the sent colours
     */
    private record Waiting(
            @Nullable UUID drive,
            EntityType<?> species,
            int countBefore,
            Map<VariantLayer, LayerColour> colours) {
        /** Copies the colours. */
        Waiting {
            colours = Map.copyOf(colours);
        }

        boolean isDoneOn(DriveData now) {
            // A drive that had no id at the send is the one in the slot: an edit names it.
            if (this.drive != null && !this.drive.equals(now.id().orElse(null))) {
                return false;
            }
            List<Map<VariantLayer, LayerColour>> saved = now.colourPresets(this.species);
            // Any preset added since the send, not only the last: another save may follow it.
            return saved.size() > this.countBefore
                    && saved.subList(this.countBefore, saved.size()).contains(this.colours);
        }
    }
}
