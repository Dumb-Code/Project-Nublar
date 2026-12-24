package net.dumbcode.projectnublar.network.colour;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.ApplyColours;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariants;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * The Edit tab's view of a Sequencer for the player of one open menu (F1.5b Task 16, D927): it
 * makes the {@link EditViewPayload} from the Sequencer and sends it. Each loader's common set-up
 * hands {@link #send} to {@link SequencerMenu#setViewSender}, as it hands the colour buttons'
 * answer to {@code SequencerMenu.setColourButtons}. The server thread only.
 */
public final class EditViews {
    private EditViews() {
        throw new AssertionError("No EditViews instances");
    }

    /**
     * Returns the view of a Sequencer for one menu.
     *
     * @param containerId the id of the menu
     * @param sequencer the Sequencer of the menu
     * @return the view: the menu id, the Sequencer's view version now, the hidden colours beside
     *     its genome, the first two layers of the genome that look alike, and the linked layers and
     *     the named variants of its base species. The genes of a named variant are those that the
     *     server gives a pick: cut to the gene sliders' range at 100 % DNA. The layers are those of
     *     the skin set that the animal draws, the biome's with no pick ({@link
     *     NamedVariants#withBiomeVariant}), as the server's colour rules read them. The genome is a
     *     clean one with no hidden colour while another drive is in the slot than the one of the
     *     edits ({@link EditRules#ownEdits}). When that drive has its own dinosaurs, the view is of
     *     the first one and holds a view of each other one that a row of the Sequence tab gives
     */
    public static EditViewPayload of(int containerId, SequencerBlockEntity sequencer) {
        DinoData edits = sequencer.editsInSlot(null);
        Map<EntityType<?>, EditViewPayload> others = new HashMap<>();
        for (EntityType<?> type : EntityInit.dinosaurTypes()) {
            DinoData picked = sequencer.editsInSlot(type);
            if (type != edits.getBaseDino() && type == picked.getBaseDino()) {
                others.put(type, viewOf(containerId, sequencer, picked));
            }
        }
        return viewOf(containerId, sequencer, edits).withOthers(others);
    }

    /** The view of one genome that the drive in the slot gives, with no others. */
    private static EditViewPayload viewOf(
            int containerId, SequencerBlockEntity sequencer, DinoData edits) {
        BaseSpecies base = BaseSpecies.of(edits.getBaseDino(), SpeciesRegistry::get);
        DriveData drive = DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
        DinoData genome = NamedVariants.withBiomeVariant(edits, EditContext.of(drive, base));
        double minDifference = NublarConfig.colours().gates().minDifference();
        Optional<Map.Entry<VariantLayer, VariantLayer>> tooClose =
                ApplyColours.firstClosePair(genome, base, minDifference);
        int sliderRange = NublarConfig.editing().gates().sliderRangeAtFull();
        List<NamedVariant> namedVariants =
                base.namedVariants().stream()
                        .map(variant -> variant.appliedAt(sliderRange))
                        .toList();
        return new EditViewPayload(
                containerId,
                sequencer.viewVersion(),
                // The stored edits themselves, or a clean genome in place of another drive's.
                edits == sequencer.getDinoData() ? sequencer.hiddenColours() : HiddenColours.NONE,
                tooClose.map(pair -> new EditViewPayload.ClosePair(pair.getKey(), pair.getValue())),
                ApplyColours.leadOfFollower(genome, base),
                namedVariants);
    }

    /**
     * Sends the player of one menu the view of its Sequencer.
     *
     * @param player the player of the menu
     * @param containerId the id of the menu
     * @param sequencer the Sequencer of the menu
     */
    public static void send(ServerPlayer player, int containerId, SequencerBlockEntity sequencer) {
        Services.NETWORK.sendToPlayer(player, of(containerId, sequencer));
    }
}
