package net.dumbcode.projectnublar.network.colour;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.ColourTrialResult;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.network.s2c.ColourTrialPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;

/**
 * The server's answer to Natural, Random and Reset in the colour control of the Edit tab (F1.5 Task
 * 11): a colour try ({@link ColourTrialPayload}) to the player who pressed, and nothing else. The
 * genome changes only when the player presses Apply and the edit packet passes its check.
 *
 * <ul>
 *   <li>Natural rolls the base species' palettes ({@link CloneRoll#rollNatural}) for the genome's
 *       gender choice; for Random, for the sex that the player's preview draws, so each layer of
 *       the shown animal gets a colour. The choice stays Random.
 *   <li>Random rolls each colour layer of the base species for the gender choice ({@link
 *       CloneRoll#rollRandom}).
 *   <li>Reset gives the species default: no colour, every layer unset.
 * </ul>
 *
 * <p>Natural and Random roll on the server random, and only when the drive in the slot has isolated
 * the colour gene ({@link EditRules#isIsolated}); else the answer is {@link
 * ColourTrialResult#LOCKED}. The server thread only.
 */
public final class SequencerColourButtons {
    /** The colour gene: Natural and Random need it isolated on the drive. */
    private static final Genes.Gene COLOUR = Objects.requireNonNull(Genes.byName("color"), "color");

    private SequencerColourButtons() {
        throw new AssertionError("No SequencerColourButtons instances");
    }

    /**
     * Answers one press of a colour button: sends the player the colour try. Each loader's common
     * set-up hands this method to {@link SequencerMenu#setColourButtons}.
     *
     * @param player the player who pressed
     * @param menu the player's open Sequencer menu
     * @param sequencer the Sequencer of the menu
     * @param button the colour button
     * @param shown the dinosaur that the player's Edit tab shows
     * @param shownSex the sex that the preview of the tab draws
     */
    public static void press(
            ServerPlayer player,
            SequencerMenu menu,
            SequencerBlockEntity sequencer,
            SequencerMenu.ColourButton button,
            EntityType<?> shown,
            Gender shownSex) {
        RandomSource random = player.level().getRandom();
        Services.NETWORK.sendToPlayer(
                player, trial(menu.containerId, sequencer, button, shown, shownSex, random));
    }

    /**
     * Returns the colour try of one press, for the menu {@code containerId}.
     *
     * @param containerId the id of the player's open menu
     * @param sequencer the Sequencer: its drive and its genome
     * @param button the colour button
     * @param shown the dinosaur that the player's Edit tab shows
     * @param shownSex the sex that the preview of the tab draws
     * @param random the server random
     * @return the try to send
     */
    private static ColourTrialPayload trial(
            int containerId,
            SequencerBlockEntity sequencer,
            SequencerMenu.ColourButton button,
            EntityType<?> shown,
            Gender shownSex,
            RandomSource random) {
        ColourTrialResult result = resultOf(button);
        if (result == ColourTrialResult.RESET) {
            return new ColourTrialPayload(containerId, result, Map.of());
        }
        DriveData drive = DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
        if (!EditRules.isIsolated(drive, COLOUR, GeneTable.current())) {
            return new ColourTrialPayload(containerId, ColourTrialResult.LOCKED, Map.of());
        }
        DinoData genome = sequencer.editsInSlot(shown);
        BaseSpecies base = BaseSpecies.of(genome.getBaseDino(), SpeciesRegistry::get);
        Map<VariantLayer, LayerColour> colours;
        if (result == ColourTrialResult.NATURAL) {
            colours =
                    base.dinosaur()
                            ? rollNatural(
                                    SpeciesRegistry.get(genome.getBaseDino()),
                                    genome.genderChoice(),
                                    shownSex,
                                    random)
                            : Map.of();
        } else {
            colours = CloneRoll.rollRandom(colourLayers(base, genome.genderChoice()), random);
        }
        return new ColourTrialPayload(containerId, result, colours);
    }

    /**
     * Rolls the colours of one press of Natural.
     *
     * @param species the record of the base species
     * @param choice the genome's gender choice: a Male or Female one gives the sex of the palettes
     * @param shownSex the sex that the player's preview draws, whose palettes Random rolls
     * @param random the server random
     * @return the colour of each layer of that sex
     */
    public static Map<VariantLayer, LayerColour> rollNatural(
            SpeciesData species, GenderChoice choice, Gender shownSex, RandomSource random) {
        Gender sex =
                switch (choice) {
                    case MALE -> Gender.MALE;
                    case FEMALE -> Gender.FEMALE;
                    case RANDOM -> shownSex;
                };
        return CloneRoll.rollNatural(species, sex, random);
    }

    /** The result that a colour button asks for. */
    private static ColourTrialResult resultOf(SequencerMenu.ColourButton button) {
        return switch (button) {
            case NATURAL -> ColourTrialResult.NATURAL;
            case RANDOM -> ColourTrialResult.RANDOM;
            case RESET -> ColourTrialResult.RESET;
        };
    }

    /** Each colour layer of the species for the gender choice, once, in the species' order. */
    private static Set<VariantLayer> colourLayers(BaseSpecies base, GenderChoice choice) {
        Set<VariantLayer> layers = new LinkedHashSet<>();
        for (BaseSpecies.ColourLayer layer : base.colourLayers()) {
            if (base.isColourLayer(layer.key(), choice)) {
                layers.add(layer.key());
            }
        }
        return layers;
    }
}
