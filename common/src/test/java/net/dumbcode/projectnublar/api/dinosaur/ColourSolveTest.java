package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourLink;
import net.dumbcode.projectnublar.config.ColourGates;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import org.junit.jupiter.api.Test;

/**
 * {@link ColourSolve} refuses a species whose palettes cannot give each colour layer a shade of its
 * own, and passes the six shipped files. The medians keep the drawn colour of a layer at its
 * palette colour, so the numbers of a test are what the player sees.
 */
class ColourSolveTest {
    private static final ColourGates GATES = ColourGates.DEFAULTS;
    private static final int MEDIAN_LIGHTNESS = 40;

    /** A species with no rows in the layer table: every layer of its file counts. */
    private static final Identifier NO_ROWS = Identifier.withDefaultNamespace("pig");

    @Test
    void twoLayersWithTheSameSingleColourFailTheFile() {
        SpeciesData.Look look = look(List.of(), single("base", 30), single("belly", 30));

        assertUnsolved("belly", look);
        assertFalse(ColourSolve.hasSolution(NO_ROWS, look, Gender.MALE, GATES));
        List<String> breaks = SpeciesValidation.ruleBreaks(withLook(look));
        assertEquals(2, breaks.size(), "one for each sex: " + breaks);
        for (Gender sex : Gender.values()) {
            String name = " " + sex.getSerializedName() + " projectnublar:tyrannosaurus_rex";
            assertTrue(
                    breaks.stream().anyMatch(line -> line.contains(name) && line.contains("belly")),
                    name + " in " + breaks);
        }

        SpeciesData.Look apart = look(List.of(), single("base", 30), single("belly", 40));
        assertSolved(apart);
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withLook(apart)));
    }

    /** The window of a follower is the lead's hue ± 30 degrees and its lightness ± 4 points. */
    @Test
    void aFollowerWhosePalettesNeverMeetItsLeadsWindowFails() {
        List<ColourLink> link = List.of(new ColourLink("base", "chin"));
        Palette.Layer base = single("base", 30);

        assertUnsolved("chin", look(link, base, layer("chin", palette(61, 61, 60, 60, 30, 30))));
        assertUnsolved("chin", look(link, base, layer("chin", palette(30, 30, 60, 60, 35, 90))));
        assertSolved(look(link, base, layer("chin", palette(60, 60, 60, 60, 30, 30))));
        assertSolved(look(link, base, layer("chin", palette(30, 30, 60, 60, 33, 90))));
        assertSolved(look(List.of(), base, layer("chin", palette(61, 61, 60, 60, 30, 30))));
    }

    /**
     * The window is the one of a hatch: that of the lead's saved colour. A near-grey lead of hue 20
     * is saved as {@code 0x807F7E}, whose hue is 30.
     */
    @Test
    void theWindowIsThatOfTheSavedLeadColour() {
        List<ColourLink> link = List.of(new ColourLink("base", "chin"));
        Palette.Layer base = layer("base", palette(20, 20, 1, 1, 50, 50));
        assertEquals(0x807F7E, Palette.rgbOf(20, 1, 50));

        assertSolved(look(link, base, layer("chin", palette(55, 55, 100, 100, 50, 50))));
        assertUnsolved(
                "chin", look(link, base, layer("chin", palette(355, 355, 100, 100, 50, 50))));
    }

    /** A lead at 10 degrees reaches back over 0 to a follower at 350 degrees. */
    @Test
    void aWindowCrossesTheRed() {
        List<ColourLink> link = List.of(new ColourLink("base", "chin"));
        Palette.Layer base = layer("base", palette(10, 10, 20, 20, 30, 30));

        assertSolved(look(link, base, layer("chin", palette(340, 359, 60, 60, 30, 30))));
        assertUnsolved("chin", look(link, base, layer("chin", palette(300, 339, 60, 60, 30, 30))));
    }

    @Test
    void aSecondLeadPointSavesAFollower() {
        List<ColourLink> link = List.of(new ColourLink("base", "chin"));
        Palette.Layer chin = layer("chin", palette(30, 30, 60, 60, 35, 35));

        assertUnsolved("chin", look(link, single("base", 30), chin));
        assertSolved(look(link, layer("base", palette(30, 30, 20, 20, 30, 32)), chin));
    }

    /** Only a lead of lightness 32 has the follower in its window: the eighth or ninth point. */
    @Test
    void onlyEightLeadPointsAreTried() {
        List<ColourLink> link = List.of(new ColourLink("base", "chin"));
        Palette.Layer chin = layer("chin", palette(30, 30, 60, 60, 35, 35));

        assertSolved(look(link, layer("base", palette(30, 30, 20, 20, 18, 32)), chin));
        assertUnsolved("chin", look(link, layer("base", palette(30, 30, 20, 20, 16, 32)), chin));
    }

    @Test
    void anOffsetLayerIsSolvedWithItsSource() {
        Palette.Layer base = single("base", 50);

        assertSolved(look(List.of(), base, offset("outline", "base", -20)));
        assertUnsolved("base", look(List.of(), base, offset("outline", "base", 0)));
    }

    @Test
    void anOffsetThatLandsOnAnotherLayerFailsTheFile() {
        Palette.Layer base = single("base", 30);
        Palette.Layer belly = single("belly", 50);

        assertUnsolved("belly", look(List.of(), base, belly, offset("outline", "belly", -20)));
        assertSolved(look(List.of(), base, belly, offset("outline", "belly", -10)));
    }

    /** The grid has 31, 33 and the end, 34: only the end is far enough from 30. */
    @Test
    void theEndOfARangeIsTried() {
        SpeciesData.Look look =
                look(
                        List.of(),
                        single("base", 30),
                        layer("belly", palette(30, 30, 20, 20, 31, 34)));

        assertSolved(look);
        assertUnsolved("belly", look(List.of(), single("base", 30), single("belly", 33)));
    }

    /**
     * The file of a raptor lists the crest that only the model of another set draws. A whole raptor
     * never draws it, so it cannot stop the file. Its stripes can.
     */
    @Test
    void aLayerThatAWholeAnimalNeverDrawsPlaysNoPart() {
        Identifier raptor = Constants.modLoc("velociraptor");
        SpeciesData.Look crest = look(List.of(), single("base", 30), single("crest", 30));
        SpeciesData.Look stripes = look(List.of(), single("base", 30), single("stripes", 30));

        assertUnsolved("crest", crest);
        for (Gender sex : Gender.values()) {
            assertEquals(Optional.empty(), ColourSolve.unsolvedLayer(raptor, crest, sex, GATES));
            assertEquals(
                    Optional.of(VariantLayer.ownSet("stripes")),
                    ColourSolve.unsolvedLayer(raptor, stripes, sex, GATES));
        }
    }

    @Test
    void theSixFilesHaveASolutionForBothSexes() {
        for (String species : SpeciesDataCodecTest.SHIPPED) {
            SpeciesData.Look look = SpeciesDataCodecTest.shipped(species).look();
            for (Gender sex : Gender.values()) {
                assertEquals(
                        Optional.empty(),
                        ColourSolve.unsolvedLayer(Constants.modLoc(species), look, sex, GATES),
                        species + " " + sex.getSerializedName());
            }
        }
    }

    private static void assertSolved(SpeciesData.Look look) {
        assertEquals(
                Optional.empty(), ColourSolve.unsolvedLayer(NO_ROWS, look, Gender.FEMALE, GATES));
        assertTrue(ColourSolve.hasSolution(NO_ROWS, look, Gender.FEMALE, GATES));
    }

    private static void assertUnsolved(String layer, SpeciesData.Look look) {
        assertEquals(
                Optional.of(VariantLayer.ownSet(layer)),
                ColourSolve.unsolvedLayer(NO_ROWS, look, Gender.FEMALE, GATES));
    }

    /** {@link SpeciesDataCodecTest#full()} with another look. */
    private static SpeciesData withLook(SpeciesData.Look look) {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.add("look", SpeciesData.Look.CODEC.encodeStart(JsonOps.INSTANCE, look).getOrThrow());
        return SpeciesDataCodecTest.parse(json).getOrThrow();
    }

    private static SpeciesData.Look look(List<ColourLink> links, Palette.Layer... layers) {
        return new SpeciesData.Look(
                Optional.empty(), 0xFFFFFF, List.of(), List.of(layers), 1.0, List.of(), links);
    }

    /** A layer of one colour: hue 30, saturation 20 and the lightness. */
    private static Palette.Layer single(String name, int lightness) {
        return layer(name, palette(30, 30, 20, 20, lightness, lightness));
    }

    private static Palette.Layer layer(String name, Palette palette) {
        return entry(name, List.of(palette), Optional.empty(), MEDIAN_LIGHTNESS);
    }

    private static Palette.Layer offset(String name, String from, int lightness) {
        return entry(
                name,
                List.of(),
                Optional.of(new Palette.Offset(from, 0, 0, lightness)),
                MEDIAN_LIGHTNESS + lightness);
    }

    private static Palette.Layer entry(
            String name,
            List<Palette> palettes,
            Optional<Palette.Offset> offset,
            int medianLightness) {
        return new Palette.Layer(
                VariantLayer.ownSet(name),
                Optional.empty(),
                palettes,
                offset,
                Optional.of(new Palette.Median(40, medianLightness)));
    }

    private static Palette palette(
            int hueLow,
            int hueHigh,
            int saturationLow,
            int saturationHigh,
            int lightnessLow,
            int lightnessHigh) {
        return new Palette(
                new InclusiveRange<>(hueLow, hueHigh),
                new InclusiveRange<>(saturationLow, saturationHigh),
                new InclusiveRange<>(lightnessLow, lightnessHigh),
                10);
    }
}
