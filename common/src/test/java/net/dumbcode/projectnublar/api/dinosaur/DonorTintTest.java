package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.ColourConfig;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link DonorTint}: how far and to which colour the donors of a genome shift a layer (D878, D923),
 * on a rolled colour and on the preview, and the {@code colors} block that holds its strength.
 */
class DonorTintTest {
    private static final double TOLERANCE = 1.0E-9;

    private static final int FULL_PERCENT = 100;

    /** The brown that the hatch rolled in every example. */
    private static final LayerColour ROLLED = LayerColour.of(0x806040);

    private static final int WOLF = 0xB2B2B2;
    private static final int BLACK_WOLF = 0x39363C;
    private static final int PALE_WOLF = 0xD3CFCF;
    private static final int BEE_FIRST = 0xE6C15E;
    private static final int BEE_SECOND = 0x5A3023;

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer STRIPES = VariantLayer.ownSet("stripes");

    /** The stripes stand first in the file: the order of the tint is the one of the window. */
    private static final BaseSpecies SPECIES =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(
                            new BaseSpecies.ColourLayer(STRIPES, null),
                            new BaseSpecies.ColourLayer(BASE, null),
                            new BaseSpecies.ColourLayer(BELLY, null)));

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.WOLF,
                        coats(
                                Map.of(
                                        "base", List.of(WOLF),
                                        "black", List.of(BLACK_WOLF),
                                        "pale", List.of(PALE_WOLF))),
                        EntityTypes.COW,
                        coats(Map.of("base", List.of(0x000000))),
                        EntityTypes.BEE,
                        coats(Map.of("base", List.of(BEE_FIRST, BEE_SECOND))),
                        // The base of every mix: it has a coat, and still gives no tint.
                        EntityTypes.PIG,
                        coats(Map.of("base", List.of(0xF0A5A2))),
                        EntityTypes.VILLAGER,
                        coats(Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    // The worked examples

    @Test
    void aHalfWolfGivesSixTenthsOfItsColour() {
        assertShift(0.60, WOLF, 0x9E9184, mix(donor(EntityTypes.WOLF, 50)));
    }

    @Test
    void aTenthOfAWolfGivesAFaintShift() {
        assertShift(0.12, WOLF, 0x866A4E, mix(donor(EntityTypes.WOLF, 10)));
    }

    @Test
    void twoDonorsGiveTheMeanOfTheirColours() {
        DinoData genome = mix(donor(EntityTypes.WOLF, 25), donor(EntityTypes.COW, 25));

        assertShift(0.60, 0x595959, 0x695C4F, genome);
    }

    @Test
    void aLayerThatThePlayerColouredGetsNoTint() {
        DinoData genome =
                mix(donor(EntityTypes.WOLF, 50))
                        .withLayerColours(Map.of(BASE, LayerColour.of(0x336699)));

        assertEquals(
                Map.of(
                        BELLY,
                        new LayerColour(ARGB.scaleRGB(WOLF, 0.75F), 100, 100, 60),
                        STRIPES,
                        new LayerColour(ARGB.scaleRGB(WOLF, 0.75F), 100, 100, 60)),
                preview(genome));
    }

    @Test
    void noDonorGivesNoTint() {
        assertEquals(Optional.empty(), tint(mix(), 0));
        assertEquals(Optional.empty(), tint(mix(donor(EntityTypes.WOLF, 0)), 0));
        assertEquals(Map.of(), preview(mix()));
    }

    // Which colour a donor gives

    /** The window lists the base first, then the belly, then the other layers in file order. */
    @Test
    void theSecondSwatchGoesOnEveryLayerAfterTheFirst() {
        DinoData genome = mix(donor(EntityTypes.BEE, 50));
        LayerColour second = new LayerColour(BEE_SECOND, 100, 100, 60);

        assertEquals(
                Map.of(
                        BASE,
                        new LayerColour(BEE_FIRST, 100, 100, 60),
                        BELLY,
                        second,
                        STRIPES,
                        second),
                preview(genome));
        assertEquals(BEE_FIRST, tint(genome, 0).orElseThrow().rgb());
        assertEquals(BEE_SECOND, tint(genome, 1).orElseThrow().rgb());
        assertEquals(BEE_SECOND, tint(genome, 5).orElseThrow().rgb());
        assertEquals(BEE_SECOND, tint(genome, -1).orElseThrow().rgb(), "a layer off the list");
    }

    @Test
    void theTintTakesTheCoatThatThePlayerPicked() {
        assertEquals(WOLF, tint(mix(donor(EntityTypes.WOLF, 50)), 0).orElseThrow().rgb());
        assertEquals(
                BLACK_WOLF,
                tint(mix(donor(EntityTypes.WOLF, "minecraft:black", 50)), 0).orElseThrow().rgb());
    }

    /** 30 % black and 20 % pale: each coat counts with its own share and its own colour. */
    @Test
    void twoCoatsOfOneAnimalAreTwoDonors() {
        DinoData moreBlack =
                mix(
                        donor(EntityTypes.WOLF, "minecraft:black", 30),
                        donor(EntityTypes.WOLF, "minecraft:pale", 20));
        DinoData morePale =
                mix(
                        donor(EntityTypes.WOLF, "minecraft:black", 20),
                        donor(EntityTypes.WOLF, "minecraft:pale", 30));

        assertTint(0.60, 0x777377, moreBlack);
        assertTint(0.60, 0x959294, morePale);
    }

    @Test
    void aDonorWithNoColourAndTheBaseSpeciesGiveNoTint() {
        DinoData legacy = mix(donor(EntityTypes.PIG, 50));

        assertEquals(Optional.empty(), tint(mix(donor(EntityTypes.VILLAGER, 50)), 0));
        assertEquals(Optional.empty(), tint(legacy, 0), "the base in the donor map");
        assertTint(0.30, WOLF, mix(donor(EntityTypes.VILLAGER, 25), donor(EntityTypes.WOLF, 25)));
        assertTint(0.30, WOLF, mix(donor(EntityTypes.PIG, 25), donor(EntityTypes.WOLF, 25)));
    }

    // How strong the tint is

    @Test
    void aHalfDonorShiftsMoreThanATenth() {
        LayerColour half = shifted(mix(donor(EntityTypes.WOLF, 50)));
        LayerColour tenth = shifted(mix(donor(EntityTypes.WOLF, 10)));

        assertTrue(distance(half.rgb(), WOLF) < distance(tenth.rgb(), WOLF));
        assertTrue(distance(tenth.rgb(), WOLF) < distance(ROLLED.rgb(), WOLF));
    }

    /** A legacy mix with a donor above the most share, and donors that add up to more than 1. */
    @Test
    void oneDonorCountsWithAtMostTheMostShareAndTheWeightStopsAtOne() {
        assertTint(0.60, WOLF, mix(donor(EntityTypes.WOLF, 90)));
        DinoData twoHalves = mix(donor(EntityTypes.WOLF, 50), donor(EntityTypes.COW, 50));
        assertTint(1, 0x595959, twoHalves);
        assertEquals(0x595959, shifted(twoHalves).rgb());
    }

    /**
     * With a most share of 40 %, 11 % gives a weight of 0.165 and 36 % one of 0.54: the strength
     * 16.5 and the channel 53 + 125 × 0.54 = 120.5 are exact halves, and both round up.
     */
    @Test
    void anExactHalfRoundsUp() {
        EditGates gates = mostShare(40);
        GeneTable table = GeneTable.current();

        Map<VariantLayer, LayerColour> preview =
                DonorTint.preview(
                        mix(donor(EntityTypes.WOLF, 11)),
                        SPECIES,
                        table,
                        gates,
                        ColourGates.DEFAULTS);
        DonorTint.Tint tint =
                DonorTint.of(
                                mix(donor(EntityTypes.WOLF, 36)),
                                0,
                                table,
                                gates,
                                ColourGates.DEFAULTS)
                        .orElseThrow();

        assertEquals(new LayerColour(WOLF, 100, 100, 17), preview.get(BASE));
        LayerColour rolled = LayerColour.of(ARGB.color(0, 53, 53, 53));
        assertEquals(LayerColour.of(ARGB.color(0, 121, 121, 121)), DonorTint.shifted(rolled, tint));
    }

    @Test
    void strengthZeroGivesNoTint() {
        DinoData genome = mix(donor(EntityTypes.WOLF, 50));
        ColourGates none = strength(0);

        assertEquals(
                Optional.empty(),
                DonorTint.of(genome, 0, GeneTable.current(), EditGates.DEFAULTS, none));
        assertEquals(
                Map.of(),
                DonorTint.preview(genome, SPECIES, GeneTable.current(), EditGates.DEFAULTS, none));
    }

    @Test
    void theShiftKeepsTheOtherValuesOfTheRolledColour() {
        LayerColour rolled = new LayerColour(0x806040, 80, 90, 70);

        assertEquals(
                new LayerColour(0x9E9184, 80, 90, 70),
                DonorTint.shifted(rolled, new DonorTint.Tint(WOLF, 0.6)));
    }

    // The colors block of the server file

    @Test
    void theSixColourKeysHaveTheirDefaultsAndRanges() {
        assertKey("donor_tint_strength", 0.6, 0.0, 1.0);
        assertKey("family_chance", 0.5, 0.0, 1.0);
        assertKey("family_hue_span", 30, 0, 180);
        assertKey("lightness_step", 4, 1, 50);
        assertKey("min_difference", 3.5, 1.0, 10.0);
        assertKey("max_draws", 16, 1, 64);
    }

    @Test
    void theColourGatesComeFromTheFileAndAreTheDefaultsWithNone() {
        assertEquals(new ColourGates(0.5, 30, 4, 3.5, 16, 0.6), NublarConfig.colours().gates());

        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(file);
        file.set("colors.family_chance", 0.25);
        file.set("colors.family_hue_span", 45);
        file.set("colors.lightness_step", 6);
        file.set("colors.min_difference", 2.5);
        file.set("colors.max_draws", 8);
        file.set("colors.donor_tint_strength", 0.75);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
        ColourConfig colours = NublarConfig.colours();
        try {
            // What ColourConfigCheck does after its test of the shade values.
            colours.useShades(ColourConfig.Shades.of(colours.configured()));
            assertEquals(new ColourGates(0.25, 45, 6, 2.5, 8, 0.75), colours.gates());
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
            colours.useShades(ColourConfig.Shades.DEFAULTS);
        }
    }

    @Test
    void aStrengthOutsideZeroToOneOrNoDrawIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> strength(-0.1));
        assertThrows(IllegalArgumentException.class, () -> strength(1.1));
        assertThrows(IllegalArgumentException.class, () -> strength(Double.NaN));
        assertThrows(
                IllegalArgumentException.class, () -> new ColourGates(0.5, 30, 4, 3.5, 0, 0.6));
    }

    // Helpers

    private static GeneData coats(Map<String, List<Integer>> coats) {
        return new GeneData(Map.of(), coats);
    }

    private record Donor(DinoData.EntityInfo animal, int share) {}

    private static Donor donor(EntityType<?> type, int share) {
        return donor(type, null, share);
    }

    private static Donor donor(EntityType<?> type, @Nullable String variant, int share) {
        return new Donor(new DinoData.EntityInfo(type, variant), share);
    }

    /** A genome with these donors and the rest of the mix in its base, a pig as a stand-in. */
    private static DinoData mix(Donor... donors) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.PIG);
        int base = FULL_PERCENT;
        for (Donor donor : donors) {
            genome.addEntity(donor.animal(), donor.share());
            base -= donor.share();
        }
        genome.setBasePercentage(base);
        return genome;
    }

    private static Optional<DonorTint.Tint> tint(DinoData genome, int layerIndex) {
        return DonorTint.of(
                genome, layerIndex, GeneTable.current(), EditGates.DEFAULTS, ColourGates.DEFAULTS);
    }

    private static Map<VariantLayer, LayerColour> preview(DinoData genome) {
        return DonorTint.preview(
                genome, SPECIES, GeneTable.current(), EditGates.DEFAULTS, ColourGates.DEFAULTS);
    }

    /** {@link #ROLLED} on the first layer, as the hatch saves it. */
    private static LayerColour shifted(DinoData genome) {
        return DonorTint.shifted(ROLLED, tint(genome, 0).orElseThrow());
    }

    /** {@link ColourGates#DEFAULTS} with another strength of the donor tint. */
    private static ColourGates strength(double donorTintStrength) {
        ColourGates d = ColourGates.DEFAULTS;
        return new ColourGates(
                d.familyChance(),
                d.familyHueSpan(),
                d.lightnessStep(),
                d.minDifference(),
                d.maxDraws(),
                donorTintStrength);
    }

    /** {@link EditGates#DEFAULTS} with another most share of one donor. */
    private static EditGates mostShare(int donorMaxShare) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                d.donorSlotThresholds(),
                donorMaxShare,
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                d.startingEditSlots(),
                d.specialSlotThresholds(),
                d.variationPercent(),
                d.morphChance(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance());
    }

    /** Checks the weight and the colour of the tint on the first layer. */
    private static void assertTint(double weight, int rgb, DinoData genome) {
        DonorTint.Tint tint = tint(genome, 0).orElseThrow();
        assertEquals(weight, tint.weight(), TOLERANCE);
        assertEquals(Integer.toHexString(rgb), Integer.toHexString(tint.rgb()));
    }

    /** Checks the tint on the first layer, and what it makes of {@link #ROLLED}. */
    private static void assertShift(double weight, int target, int result, DinoData genome) {
        assertTint(weight, target, genome);
        assertEquals(LayerColour.of(result), shifted(genome));
    }

    /** The sum of the differences of the three channels. */
    private static int distance(int rgb, int other) {
        return Math.abs(ARGB.red(rgb) - ARGB.red(other))
                + Math.abs(ARGB.green(rgb) - ARGB.green(other))
                + Math.abs(ARGB.blue(rgb) - ARGB.blue(other));
    }

    private static <V extends Comparable<? super V>> void assertKey(
            String key, V expected, V min, V max) {
        String path = "colors." + key;
        ModConfigSpec.ValueSpec value =
                assertInstanceOf(
                        ModConfigSpec.ValueSpec.class,
                        NublarConfig.SERVER_SPEC.getSpec().get(path),
                        path + " is not a key of the server spec");
        assertEquals(expected, value.getDefault(), path);
        ModConfigSpec.Range<V> range = value.getRange();
        assertEquals(min, range.getMin(), path);
        assertEquals(max, range.getMax(), path);
    }
}
