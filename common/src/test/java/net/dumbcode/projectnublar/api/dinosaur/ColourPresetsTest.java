package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link ColourPresets}: the server's check of a preset that a player asks to save (F1.5 Task 11,
 * D584), and the presets' own rules. Each refusal stands beside the nearest preset that passes.
 */
class ColourPresetsTest {
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer STRIPES = VariantLayer.ownSet("stripes");
    private static final VariantLayer SPOTS = VariantLayer.ownSet("spots");
    private static final LayerColour GREEN = LayerColour.of(0x336633);

    /** Base for both sexes, stripes for males, spots for females. */
    private static final BaseSpecies SPECIES =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(
                            new BaseSpecies.ColourLayer(BASE, null),
                            new BaseSpecies.ColourLayer(STRIPES, Gender.MALE),
                            new BaseSpecies.ColourLayer(SPOTS, Gender.FEMALE)));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A drive with a sample of each of the 15 fish colours: the colour gene is isolated. */
    private static DriveData isolatedDrive() {
        DriveData drive = DriveData.EMPTY;
        for (DyeColor colour : EditRules.colourNeeds()) {
            drive = drive.withFishColour(colour);
        }
        return drive;
    }

    private static EditVerdict check(
            Map<VariantLayer, LayerColour> colours, BaseSpecies species, DriveData drive) {
        return ColourPresets.check(
                colours, new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species));
    }

    @Test
    void aPresetOfTheLayersOfBothSexesIsAccepted() {
        Map<VariantLayer, LayerColour> preset = Map.of(BASE, GREEN, STRIPES, GREEN, SPOTS, GREEN);

        assertEquals(EditVerdict.OK, check(preset, SPECIES, isolatedDrive()));
    }

    @Test
    void aPresetWithTheColourGeneLockedIsRefused() {
        DriveData fourteenColours = DriveData.EMPTY;
        for (DyeColor colour : EditRules.colourNeeds()) {
            if (colour != DyeColor.WHITE) {
                fourteenColours = fourteenColours.withFishColour(colour);
            }
        }

        assertEquals(
                EditVerdict.COLOUR_LOCKED, check(Map.of(BASE, GREEN), SPECIES, fourteenColours));
        assertEquals(
                EditVerdict.OK,
                check(
                        Map.of(BASE, GREEN),
                        SPECIES,
                        fourteenColours.withFishColour(DyeColor.WHITE)));
    }

    @Test
    void aPresetOnALayerThatTheSpeciesDoesNotHaveIsRefused() {
        VariantLayer wings = VariantLayer.ownSet("wings");
        VariantLayer otherSet = new VariantLayer("sorna", "base");

        assertEquals(
                EditVerdict.COLOUR_LAYER_UNKNOWN,
                check(Map.of(BASE, GREEN, wings, GREEN), SPECIES, isolatedDrive()));
        assertEquals(
                EditVerdict.COLOUR_LAYER_UNKNOWN,
                check(Map.of(otherSet, GREEN), SPECIES, isolatedDrive()));
    }

    @Test
    void aPresetForABaseThatIsNotADinosaurIsRefused() {
        assertEquals(
                EditVerdict.BASE_NOT_DINOSAUR,
                check(Map.of(BASE, GREEN), BaseSpecies.NOT_A_DINOSAUR, isolatedDrive()));
        assertEquals(EditVerdict.OK, check(Map.of(BASE, GREEN), SPECIES, isolatedDrive()));
    }

    /** A preset with no colour, or only unset ones, is refused; D584 sets no other limit (F14). */
    @Test
    void anEmptyPresetIsRefused() {
        assertEquals(EditVerdict.PRESET_EMPTY, check(Map.of(), SPECIES, isolatedDrive()));
        assertEquals(
                EditVerdict.PRESET_EMPTY,
                check(Map.of(BASE, LayerColour.UNSET), SPECIES, isolatedDrive()));
        assertEquals(EditVerdict.OK, check(Map.of(BASE, GREEN), SPECIES, isolatedDrive()));
    }

    @Test
    void aNewPresetGoesLastAndLeavesOutItsUnsetColours() {
        ColourPresets presets =
                ColourPresets.NONE
                        .with(Map.of(BASE, GREEN))
                        .with(Map.of(STRIPES, GREEN, SPOTS, LayerColour.UNSET));

        assertEquals(List.of(Map.of(BASE, GREEN), Map.of(STRIPES, GREEN)), presets.presets());
        assertTrue(ColourPresets.NONE.isEmpty());
    }

    /**
     * A new preset is checked alone: the presets that are there already stay the same objects, so a
     * long list is not copied again preset by preset at each save (D584 has no cap).
     */
    @Test
    void aNewPresetKeepsTheEarlierPresetsAsTheyAre() {
        ColourPresets one = ColourPresets.NONE.with(Map.of(BASE, GREEN));

        ColourPresets two = one.with(Map.of(STRIPES, GREEN));

        assertSame(one.presets().get(0), two.presets().get(0));
        assertEquals(List.of(Map.of(BASE, GREEN), Map.of(STRIPES, GREEN)), two.presets());
    }
}
