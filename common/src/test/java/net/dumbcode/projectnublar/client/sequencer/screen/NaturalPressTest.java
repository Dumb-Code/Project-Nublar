package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.network.colour.SequencerColourButtons;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Presses of Natural for a Velociraptor of the base skin set, from the server's roll through the
 * colour try to the genome that the preview draws. The horse stands in for the entity type, with
 * the palettes of the shipped species file.
 */
class NaturalPressTest {
    private static final int PRESSES = 20;
    private static final long SEED = 1_000;
    private static final VariantLayer YELLOW = VariantLayer.ownSet("yellow");
    private static final VariantLayer BACK = VariantLayer.ownSet("back");

    private static SpeciesData raptor;

    @BeforeAll
    static void readTheSpeciesFile() throws IOException {
        TestBootstrap.ensure();
        InputStream stream =
                NaturalPressTest.class.getResourceAsStream(
                        "/data/projectnublar/species/velociraptor.json");
        assertNotNull(stream, "the species file is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            raptor =
                    SpeciesData.CODEC
                            .parse(JsonOps.INSTANCE, GsonHelper.parse(reader))
                            .getOrThrow();
        }
    }

    /** With a picked sex each layer shows the colour that the roll gave it, at every press. */
    @Test
    void thePreviewShowsWhatNaturalRolled() {
        assertPressesColour(GenderChoice.MALE, null, Gender.MALE);
        assertPressesColour(GenderChoice.FEMALE, null, Gender.FEMALE);
    }

    /**
     * With the sex on Random the preview draws a female, or a male while a layer that only males
     * have is selected. Natural rolls the palettes of that sex, so no layer of the shown animal
     * stays without a colour, and the choice stays Random.
     */
    @Test
    void withRandomSexNaturalRollsTheShownSex() {
        assertPressesColour(GenderChoice.RANDOM, null, Gender.FEMALE);
        assertPressesColour(GenderChoice.RANDOM, YELLOW, Gender.MALE);
    }

    /** The server's genome decides a picked sex, whatever sex the request names. */
    @Test
    void aPickedSexWinsOverTheSexOfTheRequest() {
        Map<VariantLayer, LayerColour> rolled =
                SequencerColourButtons.rollNatural(
                        raptor, GenderChoice.MALE, Gender.FEMALE, RandomSource.create(SEED));

        assertTrue(rolled.containsKey(YELLOW));
        assertFalse(rolled.containsKey(BACK));
    }

    /**
     * Presses Natural on one page and checks each layer of the preview's animal after each press.
     *
     * @param selected the selected layer of the colour window, or null for none
     * @param sex the sex that the preview must draw
     */
    private static void assertPressesColour(
            GenderChoice choice, @Nullable VariantLayer selected, Gender sex) {
        RandomSource server = RandomSource.create(SEED);
        RandomSource copy = RandomSource.create(SEED);
        ColourTry colourTry = new ColourTry();
        EditModel page = model(genome(choice));

        for (int press = 1; press <= PRESSES; press++) {
            EditModel before = model(colourTry.applyTo(page.candidate()));
            Gender asked =
                    ColourRules.shownSex(
                            before.candidate(), ColourRules.layerGender(before, selected));
            colourTry.set(
                    SequencerColourButtons.rollNatural(raptor, choice, asked, server),
                    page.candidate());

            EditModel tried = model(colourTry.applyTo(page.candidate()));
            DinoData shown =
                    PreviewSubject.shownGenome(
                            tried.candidate(),
                            tried.sources(),
                            ColourRules.layerGender(tried, selected));
            assertEquals(sex, shown.gender(), "the sex of the preview");
            assertEquals(choice, tried.candidate().genderChoice());
            Map<VariantLayer, LayerColour> expected = CloneRoll.rollNatural(raptor, sex, copy);
            for (Palette.Layer layer : raptor.look().palettes()) {
                VariantLayer key = layer.key();
                if (layer.isFor(sex) && key.variant().equals(VariantLayer.OWN_SET)) {
                    assertEquals(
                            expected.get(key),
                            shown.colourOf(key.layer()),
                            choice + ", press " + press + ", " + key.layer());
                }
            }
        }
    }

    private static DinoData genome(GenderChoice choice) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(100);
        return genome.withGenderChoice(choice, choice != GenderChoice.RANDOM);
    }

    private static EditModel model(DinoData wish) {
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (Palette.Layer layer : raptor.look().palettes()) {
            layers.add(new BaseSpecies.ColourLayer(layer.key(), layer.sex().orElse(null)));
        }
        BaseSpecies species =
                new BaseSpecies(true, false, false, List.of(VariantLayer.OWN_SET, "sorna"), layers);
        DNAData sample = new DNAData();
        sample.setEntityType(EntityTypes.HORSE);
        sample.setDnaPercentage(1);
        return EditModel.of(
                wish,
                new EditModel.Sources(
                        DriveData.EMPTY.withId(UUID.randomUUID()).withSample(sample),
                        GeneTable.current(),
                        EditGates.DEFAULTS,
                        RiskCoefficients.DEFAULTS,
                        species,
                        type -> ColourSwatch.WHITE));
    }
}
