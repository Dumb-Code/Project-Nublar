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
 * drive in the slot holds the sent colours as a new preset of the species ({@link #landed}) or the
 * server refuses it ({@link #refused}). The Edit page holds it beside its colour try, so a resize
 * keeps the wait and closing the screen drops it. While it waits, Save preset is off. Not
 * thread-safe: the client thread only.
 */
final class PresetSave {
    private @Nullable Waiting waiting;

    /** Returns true while a sent save waits for the server: Save preset is off. */
    boolean isWaiting() {
        return this.waiting != null;
    }

    /**
     * Starts a save of the shown colours as a preset of the species.
     *
     * @param containerId the id of the menu
     * @param shown the model of the candidate with the try
     * @return the packet to send, or null while a save waits or with no base species
     */
    @Nullable
    SaveColourPresetPacket start(int containerId, EditModel shown) {
        EntityType<?> base = shown.candidate().getBaseDino();
        if (this.waiting != null || base == null) {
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
     * Ends the wait when the drive in the slot holds the save: the same drive and species, and the
     * sent colours among the presets added since the send.
     *
     * @param now the drive in the slot now
     * @param base the base species now, or null
     * @return true when the wait ended here: "Preset saved" shows
     */
    boolean landed(DriveData now, @Nullable EntityType<?> base) {
        Waiting sent = this.waiting;
        if (sent == null || !sent.isDoneOn(now, base)) {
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
     * @param drive the id of the drive in the slot at the send; null for a drive with no id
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

        boolean isDoneOn(DriveData now, @Nullable EntityType<?> base) {
            UUID id = now.id().orElse(null);
            if (base != this.species || id == null || !id.equals(this.drive)) {
                return false;
            }
            List<Map<VariantLayer, LayerColour>> saved = now.colourPresets(base);
            // Any preset added since the send, not only the last: another save may follow it.
            return saved.size() > this.countBefore
                    && saved.subList(this.countBefore, saved.size()).contains(this.colours);
        }
    }
}
