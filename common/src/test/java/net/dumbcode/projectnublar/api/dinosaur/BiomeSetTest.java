package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The biome of the fossils decides the skin set of a clone, at any share of DNA, and a pick of the
 * player wins over it ({@link EditRules#biomeVariant}, {@link NamedVariants#printedGenome}). The
 * sets and their biome groups are those of the game. The horse stands in for the raptor.
 */
class BiomeSetTest {
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000d013");
    private static final String SORNA = "sorna";

    private static EntityType<?> base;
    private static Genes.Gene aggression;
    private static List<SkinSet> raptor;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
        aggression = Genes.byName("aggression");
        raptor = LookRowsTest.setsOf(LookRowsTest.SORNA);
    }

    /** The fox gives aggression, so a drive with all of it has that gene isolated. */
    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(EntityTypes.FOX, new GeneData(Map.of(aggression, 20.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    /** The base set has the desert, and it competes: the Sorna badlands are the smaller part. */
    @Test
    void sixtyPercentDesertAndFortyPercentBadlandsGivesTheBaseSet() {
        assertEquals("", setOf(raptor, Map.of(BiomeGroup.DESERT, 0.6, BiomeGroup.BADLANDS, 0.4)));
        assertEquals(
                SORNA, setOf(raptor, Map.of(BiomeGroup.DESERT, 0.4, BiomeGroup.BADLANDS, 0.6)));
    }

    /** The one largest group decides: the 60 % of badlands and caves together do not. */
    @Test
    void fortyDesertThirtyFiveBadlandsAndTwentyFiveCavesGivesTheBaseSetOfTheGallimimus() {
        List<SkinSet> gallimimus = LookRowsTest.setsOf(variant("jw", "badlands", "caves"));

        assertEquals(
                "",
                setOf(
                        gallimimus,
                        Map.of(
                                BiomeGroup.DESERT, 0.4,
                                BiomeGroup.BADLANDS, 0.35,
                                BiomeGroup.CAVES, 0.25)));
        assertEquals(
                "jw",
                setOf(
                        gallimimus,
                        Map.of(
                                BiomeGroup.DESERT, 0.35,
                                BiomeGroup.BADLANDS, 0.4,
                                BiomeGroup.CAVES, 0.25)));
    }

    @Test
    void equalBadlandsAndCavesGiveTheBaseSetAlthoughBothBelongToOneSet() {
        assertEquals("", setOf(raptor, Map.of(BiomeGroup.BADLANDS, 0.5, BiomeGroup.CAVES, 0.5)));
        assertEquals(
                "",
                setOf(
                        raptor,
                        Map.of(
                                BiomeGroup.BADLANDS, 0.4,
                                BiomeGroup.CAVES, 0.4,
                                BiomeGroup.DESERT, 0.2)));
        assertEquals(
                SORNA, setOf(raptor, Map.of(BiomeGroup.BADLANDS, 0.51, BiomeGroup.CAVES, 0.49)));
    }

    /** Each of the four groups of the Sorna Triceratops gives it, not only the first one. */
    @Test
    void theLargestGroupOfASetWithFourGroupsGivesThatSet() {
        List<SkinSet> triceratops =
                LookRowsTest.setsOf(variant(SORNA, "badlands", "forest", "taiga", "hills"));

        for (BiomeGroup group :
                List.of(
                        BiomeGroup.BADLANDS,
                        BiomeGroup.FOREST,
                        BiomeGroup.TAIGA,
                        BiomeGroup.HILLS)) {
            assertEquals(
                    SORNA,
                    setOf(
                            triceratops,
                            Map.of(group, 0.4, BiomeGroup.PLAINS, 0.35, BiomeGroup.RIVER, 0.25)),
                    group.getSerializedName());
        }
    }

    @Test
    void equalSharesOfTwoSetsGiveTheBaseSet() {
        SpeciesData.Variant first = variant(SORNA, "forest");
        SpeciesData.Variant second = variant("isla", "swamp");
        Map<BiomeGroup, Double> equal = Map.of(BiomeGroup.FOREST, 0.5, BiomeGroup.SWAMP, 0.5);

        assertEquals("", setOf(LookRowsTest.setsOf(first, second), equal));
        assertEquals("", setOf(LookRowsTest.setsOf(second, first), equal));
    }

    /** Creative DNA and DNA of before the biomes has none: the clone still has a set. */
    @Test
    void noBiomeShareGivesTheBaseSet() {
        assertEquals("", setOf(raptor, Map.of()));
        for (double dna : new double[] {0.8, 1.0}) {
            assertEquals(
                    Optional.of(""),
                    printed(clean(), context(drive(dna, null))).variant(),
                    "" + dna);
        }
    }

    /** At 100 % DNA the biome decides as it does below, and the stored genome gets no pick. */
    @Test
    void atOneHundredPercentWithNoPickTheBiomeDecides() {
        DinoData stored = clean();

        for (double dna : new double[] {0.8, 1.0}) {
            assertEquals(
                    Optional.of(SORNA),
                    printed(stored, context(drive(dna, BiomeGroup.BADLANDS))).variant(),
                    "badlands at " + dna);
            assertEquals(
                    Optional.of(""),
                    printed(stored, context(drive(dna, BiomeGroup.DESERT))).variant(),
                    "desert at " + dna);
        }
        assertEquals(clean(), stored);
    }

    @Test
    void atOneHundredPercentAPickWinsOverTheBiome() {
        DinoData basePicked = with(pick(""));
        DinoData sornaPicked = with(pick(SORNA));
        EditContext badlands = context(drive(1.0, BiomeGroup.BADLANDS));
        EditContext desert = context(drive(1.0, BiomeGroup.DESERT));

        assertSame(basePicked, EditRules.genomeToPrint(basePicked, badlands));
        assertSame(sornaPicked, EditRules.genomeToPrint(sornaPicked, desert));
        assertEquals(
                Optional.of(SORNA),
                printed(clean(), badlands).variant(),
                "the biome gives the picked set too: the test proves nothing");
    }

    /** "No pick" is no key, and the base set picked is an empty text. */
    @Test
    void aPickedBaseSetIsSavedApartFromNoPick() {
        CompoundTag picked = saved(pick(""));
        CompoundTag none = saved(Phenotype.NONE);

        assertEquals(Optional.of(""), picked.getString("variant"));
        assertEquals(Optional.empty(), none.getString("variant"));
        assertEquals(pick(""), Phenotype.CODEC.parse(NbtOps.INSTANCE, picked).getOrThrow());
        assertEquals(Phenotype.NONE, Phenotype.CODEC.parse(NbtOps.INSTANCE, none).getOrThrow());
        assertNotEquals(pick(""), Phenotype.NONE);
        DinoData genome = with(pick(""));
        var tag = DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();
        assertEquals(genome, DinoData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
    }

    /** On the base model lie the fitted crests of the two other sets: a look has one of them. */
    @Test
    void anOrderWithTwoCrestsIsRefused() {
        VariantLayer sornaCrest = new VariantLayer(SORNA, "crest");
        VariantLayer islaCrest = new VariantLayer("isla", "crest");
        VariantLayer belly = VariantLayer.ownSet("belly");
        BaseSpecies threeSets = species(LookRowsTest.setsOf(LookRowsTest.SORNA, LookRowsTest.ISLA));

        assertEquals(
                EditVerdict.OK, checkMale(layers("", belly, sornaCrest), threeSets), "one crest");
        assertEquals(
                EditVerdict.OK, checkMale(layers("", belly, islaCrest), threeSets), "one crest");
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                checkMale(layers("", belly, sornaCrest, islaCrest), threeSets));
    }

    /**
     * The Sorna stripes and the Sorna base have files for the Sorna model only. With no pick the
     * biome gives the model.
     */
    @Test
    void aLayerOfASetWithNoFileForThePickedModelIsRefused() {
        VariantLayer stripes = new VariantLayer(SORNA, "stripes");
        BaseSpecies species = species(raptor);

        assertEquals(EditVerdict.PHENOTYPE_LAYER_INVALID, checkMale(layers("", stripes), species));
        assertEquals(EditVerdict.OK, checkMale(layers(SORNA, stripes), species));
        assertEquals(EditVerdict.PHENOTYPE_LAYER_INVALID, checkMale(withBase("", SORNA), species));
        assertEquals(EditVerdict.OK, checkMale(withBase(SORNA, SORNA), species));
        assertEquals(EditVerdict.OK, checkMale(withBase("", ""), species));

        Phenotype noPick =
                new Phenotype(
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(new LayerPicks(Map.of(), List.of(stripes))));
        assertEquals(
                EditVerdict.OK,
                EditRules.check(
                        male(noPick), context(hatched(BiomeGroup.BADLANDS, raptor), species)));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                EditRules.check(
                        male(noPick), context(hatched(BiomeGroup.DESERT, raptor), species)));
    }

    /**
     * A wish keeps the pick of a named variant with the base set, but names the Sorna set and a
     * layer that only the Sorna model has. The server stores its own skin, so it refuses the layer.
     */
    @Test
    void theLayerCheckReadsTheModelThatTheServerStores() {
        VariantLayer stripes = new VariantLayer(SORNA, "stripes");
        BaseSpecies species = species(raptor, alpha());
        EditContext context = context(hatched(BiomeGroup.BADLANDS, raptor), species);
        DinoData stored = male(namedPick(Optional.of(""), null));
        LayerPicks forged = new LayerPicks(Map.of(), List.of(stripes));

        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                EditRules.check(male(namedPick(Optional.of(SORNA), forged)), context, stored));
        LayerPicks own = new LayerPicks(Map.of(), List.of(VariantLayer.ownSet("stripes")));
        assertEquals(
                EditVerdict.OK,
                EditRules.check(male(namedPick(Optional.of(SORNA), own)), context, stored));
    }

    @Test
    void aWishWithPigmentCopiesOrAPullIsRefused() {
        EditContext context = context(drive(1.0, null));
        PigmentGenes albino =
                PigmentGenes.NORMAL.with(
                        PigmentGene.DARK, PigmentCondition.ALBINO, PigmentCondition.NORMAL);
        PigmentPull pull = new PigmentPull(0.5, 0, 0, 0, 0);

        assertEquals(
                EditVerdict.ROLLED_VALUE, EditRules.check(clean().withPigment(albino), context));
        assertEquals(
                EditVerdict.ROLLED_VALUE, EditRules.check(clean().withPigmentPull(pull), context));
        assertEquals(EditVerdict.OK, EditRules.check(clean(), context));
    }

    /**
     * The named variant alpha has the base set, and the badlands would give the Sorna set. The pick
     * stays with its name and its genes, also one that was saved with no {@code variant} key.
     */
    @Test
    void aNamedVariantOfTheBaseSetKeepsItsNameAndGenesAtOneHundredPercent() {
        EditContext context =
                context(
                        drive(1.0, BiomeGroup.BADLANDS).withSample(dna(EntityTypes.FOX, 1.0, null)),
                        species(raptor, alpha()));
        DinoData wish = with(namedPick(Optional.empty(), null));

        DinoData stored = EditRules.storedGenome(wish, context, clean());

        assertEquals(EditVerdict.OK, EditRules.check(wish, context, clean()));
        assertEquals(namedPick(Optional.of(""), null), phenotype(stored));
        assertSame(stored, EditRules.genomeToPrint(stored, context));
        DinoData older = with(namedPick(Optional.empty(), null));
        assertSame(older, EditRules.genomeToPrint(older, context));
    }

    /**
     * The species file has a colour entry for each crest, but a whole raptor draws only the crest
     * in its body. Facts with no rows, as a hatch builds them, keep each entry.
     */
    @Test
    void theColourWindowOfAWholeSetListsNoFittedOnlyRow() {
        BaseSpecies species = species(raptor);

        assertEquals(
                List.of(
                        VariantLayer.ownSet("base"),
                        VariantLayer.ownSet("belly"),
                        VariantLayer.ownSet("stripes")),
                EditRules.colourLayers(male(pick("")), species));
        assertEquals(
                List.of(
                        new VariantLayer(SORNA, "base"),
                        new VariantLayer(SORNA, "belly"),
                        new VariantLayer(SORNA, "stripes"),
                        new VariantLayer(SORNA, "quills")),
                EditRules.colourLayers(male(pick(SORNA)), species));
        VariantLayer crest = new VariantLayer(SORNA, "crest");
        assertEquals(
                List.of(VariantLayer.ownSet("base"), VariantLayer.ownSet("belly"), crest),
                EditRules.colourLayers(
                        male(layers("", VariantLayer.ownSet("belly"), crest)), species),
                "a picked crest has a colour");
        BaseSpecies noRows =
                new BaseSpecies(true, false, false, species.variants(), species.colourLayers());
        assertEquals(
                List.of(
                        VariantLayer.ownSet("base"),
                        VariantLayer.ownSet("belly"),
                        VariantLayer.ownSet("stripes"),
                        VariantLayer.ownSet("crest")),
                EditRules.colourLayers(male(pick("")), noRows));
    }

    private static String setOf(List<SkinSet> sets, Map<BiomeGroup, Double> shares) {
        return EditRules.biomeVariant(sets, shares);
    }

    private static Phenotype printed(DinoData stored, EditContext context) {
        return phenotype(EditRules.genomeToPrint(stored, context));
    }

    private static SpeciesData.Variant variant(String id, String... biomeGroups) {
        return new SpeciesData.Variant(
                id,
                id,
                List.of(biomeGroups),
                Optional.empty(),
                SkinSet.FULL_COLOUR_STRENGTH,
                SkinProfile.Overrides.NONE);
    }

    /** A named variant of the base set. */
    private static NamedVariant alpha() {
        return new NamedVariant("alpha", VariantLayer.OWN_SET, Map.of(aggression, 20.0));
    }

    /** The pick of {@link #alpha} with this saved skin and these layer picks. */
    private static Phenotype namedPick(Optional<String> skin, @Nullable LayerPicks layers) {
        return new Phenotype(
                skin, Optional.of("alpha"), Optional.ofNullable(layers), Map.of(aggression, 20.0));
    }

    private static Phenotype pick(String set) {
        return new Phenotype(Optional.of(set), Optional.empty(), Optional.empty());
    }

    /** The pick of a set with these belly and pattern layers. */
    private static Phenotype layers(String set, VariantLayer... order) {
        return pick(set).withLayers(new LayerPicks(Map.of(), List.of(order)));
    }

    /** The pick of a set with the base of a set and no other layer. */
    private static Phenotype withBase(String set, String baseSet) {
        return pick(set).withLayers(new LayerPicks(Map.of("base", baseSet), List.of()));
    }

    /**
     * The facts of the test raptor ({@link LookRowsTest}) with these sets: a colour entry for the
     * base, the belly, the stripes and the crest of each, and for the quills of a male Sorna.
     */
    private static BaseSpecies species(List<SkinSet> sets, NamedVariant... named) {
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (SkinSet set : sets) {
            for (String name : List.of("base", "belly", "stripes", "crest")) {
                layers.add(new BaseSpecies.ColourLayer(new VariantLayer(set.id(), name), null));
            }
        }
        layers.add(new BaseSpecies.ColourLayer(new VariantLayer(SORNA, "quills"), Gender.MALE));
        return new BaseSpecies(
                true,
                false,
                false,
                sets.stream().map(SkinSet::id).toList(),
                layers,
                BaseSpecies.LookLists.NONE,
                List.of(),
                Map.of(),
                List.of(named),
                sets,
                LookRowsTest.RAPTOR_ROWS);
    }

    private static EditVerdict checkMale(Phenotype look, BaseSpecies species) {
        return EditRules.check(male(look), context(hatched(null, species.sets()), species));
    }

    private static EditContext context(DriveData drive) {
        return context(drive, species(raptor));
    }

    private static EditContext context(DriveData drive, BaseSpecies species) {
        return new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species);
    }

    /** A drive with this share of the raptor, all of it from one biome group or from none. */
    private static DriveData drive(double fraction, @Nullable BiomeGroup group) {
        return DriveData.EMPTY.withSample(dna(base, fraction, group)).withId(DRIVE_ID);
    }

    /** A full drive that has hatched each set. */
    private static DriveData hatched(@Nullable BiomeGroup group, List<SkinSet> sets) {
        DriveData drive = drive(1.0, group);
        for (SkinSet set : sets) {
            drive = drive.withHatch(base, set.id());
        }
        return drive;
    }

    private static DNAData dna(EntityType<?> type, double fraction, @Nullable BiomeGroup group) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        sample.setBiomeGroup(group);
        return sample;
    }

    private static DinoData clean() {
        return DefaultBase.cleanGenome(base);
    }

    private static DinoData with(Phenotype look) {
        return clean().withLookChoices(
                        new LookChoices(look, Optional.empty(), Optional.empty(), List.of()));
    }

    private static DinoData male(Phenotype look) {
        return with(look).withGenderChoice(GenderChoice.MALE, true);
    }

    private static Phenotype phenotype(DinoData genome) {
        return genome.lookChoices().phenotype();
    }

    private static CompoundTag saved(Phenotype look) {
        return (CompoundTag) Phenotype.CODEC.encodeStart(NbtOps.INSTANCE, look).getOrThrow();
    }
}
