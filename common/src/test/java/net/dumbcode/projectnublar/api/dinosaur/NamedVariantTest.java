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
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link NamedVariants}: a named variant pick (D800, D928) takes its skin and its genes from the
 * server's species record, keeps them while the drive allows it, and gives its genes in place of
 * the own edits ({@link GeneValues}). A unit test has no dinosaur of the mod: the horse and the
 * donkey stand in, with the facts of a dinosaur ({@link BaseSpecies}).
 */
class NamedVariantTest {
    private static final double TOLERANCE = 1e-9;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000d024");
    private static final String SORNA = "sorna";
    private static final String NUBLAR = "nublar";

    /** The skin sets that a species file lists: sorna of the forest and nublar of the plains. */
    private static final List<SpeciesData.Variant> TWO_SETS =
            List.of(
                    new SpeciesData.Variant(SORNA, "forest", SORNA),
                    new SpeciesData.Variant(NUBLAR, "plains", NUBLAR));

    private static final int TURTLE_RGB = 0x2E5A1C;

    private static Genes.Gene aggression;
    private static Genes.Gene agility;
    private static Genes.Gene immunity;
    private static Genes.Gene health;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        aggression = Genes.byName("aggression");
        agility = Genes.byName("agility");
        immunity = Genes.byName("immunity");
        health = Genes.byName("health");
    }

    /**
     * The fox gives aggression, the rabbit agility and the turtle immunity and health, and a swatch
     * of its coat.
     */
    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.FOX,
                        new GeneData(Map.of(aggression, 20.0), Map.of()),
                        EntityTypes.RABBIT,
                        new GeneData(Map.of(agility, 20.0), Map.of()),
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(immunity, 20.0, health, 20.0),
                                Map.of("base", List.of(TURTLE_RGB)))));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    /** A written 40 acts as 30 at the default slider range of 30 % at 100 % DNA. */
    @Test
    void aggression40AppliesThirtyAtRange30() {
        EditContext context = context(fullDrive(), species(named("alpha", aggression, 40)));

        DinoData stored = apply(pick(clean(), "alpha", Map.of(aggression, 99.0)), clean(), context);

        assertEquals(Map.of(aggression, 30.0), phenotype(stored).namedVariantGenes());
        assertEquals(30, valuesOf(stored).percent(aggression), TOLERANCE);
        assertEquals(
                List.of(new GeneValues.NamedVariantPart("alpha", 30)),
                valuesOf(stored).parts(aggression));
    }

    /** The pick's value takes the place of the own edit, which comes back when it is cleared. */
    @Test
    void clearingThePickBringsBackTheOwnEdit() {
        DinoData edited = clean();
        edited.setGeneValue(aggression, 10);
        DinoData picked = pick(edited, "alpha", Map.of(aggression, 20.0));

        assertEquals(20, valuesOf(picked).percent(aggression), TOLERANCE);
        assertEquals(
                10, valuesOf(withPhenotype(picked, Phenotype.NONE)).percent(aggression), TOLERANCE);
        assertEquals(edited.editCount(), picked.editCount(), "the own edit still uses its slot");
    }

    @Test
    void aSecondPickReplacesTheFirst() {
        EditContext context =
                context(
                        fullDrive(),
                        species(named("alpha", aggression, 40), named("beta", agility, 10)));
        DinoData first = apply(pick(clean(), "alpha", Map.of()), clean(), context);

        DinoData second = apply(pick(first, "beta", Map.of()), first, context);

        assertEquals(Optional.of("beta"), phenotype(second).namedVariant());
        assertEquals(Map.of(agility, 10.0), phenotype(second).namedVariantGenes());
        assertEquals(0, valuesOf(second).percent(aggression), TOLERANCE);
    }

    /** A kept pick keeps the values that the server applied, also at another slider range. */
    @Test
    void theSameIdKeepsTheStoredValuesAfterARangeChange() {
        BaseSpecies species = species(named("alpha", aggression, 40));
        DinoData stored = apply(pick(clean(), "alpha", Map.of()), clean(), context(30, species));

        DinoData again = clean();
        again.setGeneValue(immunity, 5);
        DinoData kept =
                apply(pick(again, "alpha", Map.of(aggression, 1.0)), stored, context(20, species));

        assertEquals(Map.of(aggression, 30.0), phenotype(kept).namedVariantGenes());
        assertEquals(5, kept.getAdvancedGenes().get(immunity), TOLERANCE, "the other edit stays");
    }

    /** One id on another base is a new pick: it takes the values of the new range. */
    @Test
    void equalIdsOnAnotherBaseTakeFreshValues() {
        BaseSpecies species = species(named("alpha", aggression, 40));
        DinoData horse = apply(pick(clean(), "alpha", Map.of()), clean(), context(30, species));

        DinoData donkey = clean(EntityTypes.DONKEY);
        DinoData fresh = apply(pick(donkey, "alpha", Map.of()), horse, context(20, species));

        assertEquals(Map.of(aggression, 20.0), phenotype(fresh).namedVariantGenes());
    }

    /**
     * A drive that has not isolated the pick's gene any more: the wish that keeps the pick and adds
     * a health edit is accepted, with no pick and with the edit.
     */
    @Test
    void aKeptPickThatTheDriveNoLongerAllowsIsDroppedAndTheEditIsStored() {
        BaseSpecies species = species(named("alpha", aggression, 40));
        DinoData stored = apply(pick(clean(), "alpha", Map.of()), clean(), context(30, species));
        DinoData wish = stored.copy();
        wish.setGeneValue(health, 5);
        EditContext noFox = context(drive(1.0, EntityTypes.TURTLE), species);

        DinoData kept = NamedVariants.withoutLostPick(wish, stored, noFox);

        assertEquals(EditVerdict.OK, EditRules.check(kept, noFox, stored));
        DinoData result = EditRules.storedGenome(kept, noFox, stored);
        assertEquals(Phenotype.NONE, phenotype(result));
        assertEquals(5, result.getAdvancedGenes().get(health), TOLERANCE);
        assertSame(wish, NamedVariants.withoutLostPick(wish, stored, context(30, species)));
    }

    /**
     * The pick set aggression; a reload gives the id agility. A drive with agility isolated and
     * aggression not drops the pick: it is tested with the genes that it stored.
     */
    @Test
    void aKeptPickIsTestedWithItsStoredGenes() {
        DinoData stored =
                apply(
                        pick(clean(), "alpha", Map.of()),
                        clean(),
                        context(30, species(named("alpha", aggression, 40))));
        EditContext reloaded =
                context(drive(1.0, EntityTypes.RABBIT), species(named("alpha", agility, 10)));

        DinoData kept = NamedVariants.withoutLostPick(stored, stored, reloaded);

        assertEquals(Phenotype.NONE, phenotype(kept));
    }

    /**
     * A save keeps a named variant id with no genes as it is (the v1 save fixture has one). The
     * next edit or Begin drops that pick and keeps the other edits.
     */
    @Test
    void anIdWithNoSavedGenesLoadsAndTheNextEditDropsIt() {
        CompoundTag saved = new CompoundTag();
        saved.putString("namedVariant", "alpha");
        Phenotype loaded = Phenotype.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertEquals(Optional.of("alpha"), loaded.namedVariant());
        assertEquals(saved, Phenotype.CODEC.encodeStart(NbtOps.INSTANCE, loaded).getOrThrow());

        DinoData stored = withPhenotype(clean(), loaded);
        stored.setGeneValue(immunity, 5);
        EditContext context = context(30, species(named("alpha", aggression, 40)));

        DinoData printed = EditRules.genomeToPrint(stored, context);
        assertEquals(Phenotype.NONE, phenotype(printed));
        assertEquals(5, printed.getAdvancedGenes().get(immunity), TOLERANCE);
        assertEquals(
                Phenotype.NONE, phenotype(NamedVariants.withoutLostPick(stored, stored, context)));
    }

    /**
     * A pick with layer picks that the drive loses below 100 %: the closed look goes whole, and
     * Begin keeps the health edit instead of printing a clean genome.
     */
    @Test
    void aLostPickBelowFullDnaTakesItsLookAndKeepsTheOtherEdits() {
        LayerPicks layers = new LayerPicks(Map.of(), List.of());
        DinoData stored =
                withPhenotype(
                        clean(),
                        new Phenotype(
                                Optional.empty(),
                                Optional.of("alpha"),
                                Optional.of(layers),
                                Map.of(aggression, 30.0)));
        stored.setGeneValue(health, 5);
        EditContext eighty =
                context(
                        drive(0.8, EntityTypes.FOX, EntityTypes.TURTLE),
                        species(named("alpha", aggression, 40)));

        DinoData printed = EditRules.genomeToPrint(stored, eighty);

        assertEquals(Phenotype.NONE, phenotype(printed));
        assertEquals(5, printed.getAdvancedGenes().get(health), TOLERANCE);
    }

    /**
     * A gene that the pick sets at 0 stays set: it holds the own edit back, shows a part of 0 and
     * is listed on the egg.
     */
    @Test
    void aGeneSetAtZeroStaysSet() {
        DinoData edited = clean();
        edited.setGeneValue(aggression, 10);
        DinoData picked = pick(edited, "alpha", Map.of(aggression, 0.0));

        assertEquals(0, valuesOf(picked).percent(aggression), TOLERANCE);
        assertEquals(
                List.of(new GeneValues.NamedVariantPart("alpha", 0)),
                valuesOf(picked).parts(aggression));
        assertEquals(0, picked.eggValues().effects().get(aggression.name()), TOLERANCE);
    }

    /**
     * A wish that keeps the pick of the nublar skin but sends the sorna skin, and edits the belly
     * of nublar, which follows its base, alone: the colour rules read the stored skin and refuse
     * it. With the sorna skin's units the edit would pass.
     */
    @Test
    void theColourRulesReadTheSkinThatTheServerStores() {
        VariantLayer nublarBase = new VariantLayer(NUBLAR, "base");
        VariantLayer nublarBelly = new VariantLayer(NUBLAR, "belly");
        BaseSpecies linked =
                linkedTwoSets(new NamedVariant("alpha", NUBLAR, Map.of(aggression, 40.0)));
        DriveData free = fullDrive();
        for (DyeColor colour : DriveData.GENE_COLOURS) {
            free = free.withFishColour(colour);
        }
        EditContext context = context(free, linked);
        LayerColour brown = hsl(20, 40, 40);
        Map<Genes.Gene, Double> genes = Map.of(aggression, 30.0);
        DinoData stored =
                withPhenotype(
                                clean(),
                                new Phenotype(
                                        Optional.of(NUBLAR),
                                        Optional.of("alpha"),
                                        Optional.empty(),
                                        genes))
                        .withLayerColours(Map.of(nublarBase, brown, nublarBelly, hsl(30, 40, 43)));
        DinoData forged =
                withPhenotype(
                                clean(),
                                new Phenotype(
                                        Optional.of(SORNA),
                                        Optional.of("alpha"),
                                        Optional.empty(),
                                        genes))
                        .withLayerColours(Map.of(nublarBase, brown, nublarBelly, hsl(120, 40, 40)));

        assertEquals(EditVerdict.COLOUR_LINKED_FOLLOWER, EditRules.check(forged, context, stored));
        assertEquals(EditVerdict.OK, ApplyColours.check(forged, stored, context));
    }

    /**
     * While colours are locked, a donor swatch may go on a swatch layer of the skin that the server
     * stores: a wish that keeps the pick of the nublar skin but sends the sorna skin may set the
     * nublar base, and may not set the sorna base.
     */
    @Test
    void theSwatchRuleReadsTheSkinThatTheServerStores() {
        EditContext locked =
                context(
                        fullDrive(),
                        linkedTwoSets(new NamedVariant("alpha", NUBLAR, Map.of(aggression, 40.0))));
        LayerColour swatch = LayerColour.of(TURTLE_RGB);
        DinoData stored = alphaWithTurtle(NUBLAR);
        DinoData forged = alphaWithTurtle(SORNA);

        assertEquals(
                EditVerdict.OK,
                EditRules.check(
                        forged.withLayerColours(Map.of(new VariantLayer(NUBLAR, "base"), swatch)),
                        locked,
                        stored));
        assertEquals(
                EditVerdict.COLOUR_LOCKED,
                EditRules.check(
                        forged.withLayerColours(Map.of(new VariantLayer(SORNA, "base"), swatch)),
                        locked,
                        stored));
    }

    /**
     * Below 100 % DNA the clone has the variant of the drive's biomes, the forest's Sorna here, and
     * while colours are locked a donor swatch may go on a swatch layer of that variant, the one
     * that the preview shows, and not of another. The stored genome holds no pick of the variant,
     * which the check refuses below 100 % (final fix 3).
     */
    @Test
    void theSwatchRuleReadsTheBiomeVariantBelowFullDna() {
        DriveData drive =
                biomeDrive(0.99, BiomeGroup.FOREST).withSample(sample(EntityTypes.TURTLE, 1.0));
        EditContext forest = context(drive, linkedTwoSets());
        DinoData stored = clean();
        stored.setBasePercentage(50);
        stored.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 50);
        LayerColour swatch = LayerColour.of(TURTLE_RGB);
        DinoData sorna = stored.withLayerColours(Map.of(new VariantLayer(SORNA, "base"), swatch));
        DinoData nublar = stored.withLayerColours(Map.of(new VariantLayer(NUBLAR, "base"), swatch));

        assertEquals(EditVerdict.OK, EditRules.check(sorna, forest, stored));
        assertEquals(EditVerdict.COLOUR_LOCKED, EditRules.check(nublar, forest, stored));
        assertEquals(Phenotype.NONE, phenotype(EditRules.storedGenome(sorna, forest, stored)));
    }

    /**
     * Below 100 % DNA the link rules read the units of the drive's biome variant, which the clone
     * draws: in the forest the Sorna belly follows the Sorna base. The belly edited alone is
     * refused, and a moved base moves the belly, while the stored genome holds no pick of Sorna
     * (final fix 3).
     */
    @Test
    void theLinkRulesReadTheBiomeVariantBelowFullDna() {
        DriveData drive = biomeDrive(0.99, BiomeGroup.FOREST);
        for (DyeColor colour : DriveData.GENE_COLOURS) {
            drive = drive.withFishColour(colour);
        }
        EditContext forest = context(drive, linkedTwoSets());
        VariantLayer base = new VariantLayer(SORNA, "base");
        VariantLayer belly = new VariantLayer(SORNA, "belly");
        LayerColour storedBelly = hsl(30, 40, 43);
        DinoData stored =
                clean().withLayerColours(Map.of(base, hsl(20, 40, 40), belly, storedBelly));
        DinoData bellyAlone =
                stored.withLayerColours(Map.of(base, hsl(20, 40, 40), belly, hsl(120, 40, 40)));
        DinoData baseMoved =
                stored.withLayerColours(Map.of(base, hsl(25, 40, 40), belly, storedBelly));

        assertEquals(
                EditVerdict.COLOUR_LINKED_FOLLOWER, EditRules.check(bellyAlone, forest, stored));
        assertEquals(
                Optional.of(base),
                NamedVariants.leadOfFollowerEditedAlone(bellyAlone, stored, forest),
                "the refusal's text names no lead");
        assertEquals(EditVerdict.OK, EditRules.check(baseMoved, forest, stored));
        DinoData moved = EditRules.storedGenome(baseMoved, forest, stored);
        assertNotEquals(storedBelly, moved.layerColour(belly), "the belly did not follow its base");
        assertEquals(Phenotype.NONE, phenotype(moved), "the biome's variant was stored as a pick");
    }

    /**
     * Below 100 % DNA "Save preset" sends the colours of the drive's biome variant, which the
     * window and the preview show: the server keeps two of one shade apart as at 100 %, where the
     * genome holds the pick of that variant (final fix pass, round 2).
     */
    @Test
    void aPresetBelowFullDnaIsKeptApartOnTheBiomeVariant() {
        BaseSpecies species = linkedTwoSets();
        VariantLayer base = new VariantLayer(SORNA, "base");
        VariantLayer belly = new VariantLayer(SORNA, "belly");
        Map<VariantLayer, LayerColour> oneShade =
                Map.of(base, hsl(20, 40, 40), belly, hsl(20, 40, 40));
        Phenotype sorna = new Phenotype(Optional.of(SORNA), Optional.empty(), Optional.empty());

        Map<VariantLayer, LayerColour> below =
                ApplyColours.resolvedPreset(
                        oneShade, clean(), context(biomeDrive(0.99, BiomeGroup.FOREST), species));

        assertNotEquals(below.get(base), below.get(belly), "the shown colours are one shade");
        assertEquals(
                ApplyColours.resolvedPreset(
                        oneShade, withPhenotype(clean(), sorna), context(fullDrive(), species)),
                below);
    }

    /** A species with the base set alone prints the stored genome itself. */
    @Test
    void printedGenomeOfASpeciesWithNoVariantIsTheStoredGenome() {
        DinoData stored = clean();
        stored.setGeneValue(immunity, 5);
        EditContext eighty = context(drive(0.8, EntityTypes.TURTLE), species());

        assertSame(stored, NamedVariants.printedGenome(stored, eighty));
        assertSame(stored, EditRules.genomeToPrint(stored, eighty));
        assertSame(stored, NamedVariants.printedGenome(stored, context(30, species())));
    }

    /**
     * The clone has the skin set of the drive's biomes, and equal shares give the base set (D180).
     * With no pick that is so at 100 % too.
     */
    @Test
    void printedGenomeTakesTheBiomeVariantBelowFullDna() {
        DinoData stored = clean();
        DriveData plains = biomeDrive(0.8, BiomeGroup.PLAINS);
        DriveData even = biomeDrive(0.4, BiomeGroup.PLAINS).withSample(forest(0.4));
        DriveData full = biomeDrive(0.8, BiomeGroup.PLAINS).withSample(forest(0.2));

        assertEquals(Optional.of(NUBLAR), printedVariant(stored, plains));
        assertEquals(8_000, even.speciesHundredths(EntityTypes.HORSE), "the even drive is at 80 %");
        assertEquals(Optional.of(""), printedVariant(stored, even));
        assertEquals(10_000, full.speciesHundredths(EntityTypes.HORSE), "the full drive");
        assertEquals(Optional.of(NUBLAR), printedVariant(stored, full));
        assertEquals(clean(), stored, "the stored genome does not change");
    }

    private static Optional<String> printedVariant(DinoData stored, DriveData drive) {
        return phenotype(EditRules.genomeToPrint(stored, context(drive, twoSets()))).variant();
    }

    /** A drive with {@code fraction} of the horse from one biome group. */
    private static DriveData biomeDrive(double fraction, BiomeGroup group) {
        DNAData sample = sample(EntityTypes.HORSE, fraction);
        sample.setBiomeGroup(group);
        return DriveData.EMPTY.withSample(sample).withId(DRIVE_ID);
    }

    private static DNAData forest(double fraction) {
        DNAData sample = sample(EntityTypes.HORSE, fraction);
        sample.setBiomeGroup(BiomeGroup.FOREST);
        return sample;
    }

    private static NamedVariant named(String id, Genes.Gene gene, double percent) {
        return new NamedVariant(id, VariantLayer.OWN_SET, Map.of(gene, percent));
    }

    /** A one-set species with these named variants. */
    private static BaseSpecies species(NamedVariant... named) {
        return new BaseSpecies(
                true,
                false,
                false,
                List.of(VariantLayer.OWN_SET),
                List.of(new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null)),
                BaseSpecies.LookLists.NONE,
                List.of(),
                Map.of(),
                List.of(named),
                LookRowsTest.setsOf(),
                (set, model, sex) -> List.of(LookRowsTest.row("base")));
    }

    /**
     * A species with the sets sorna and nublar, each with a base and a belly; the belly follows the
     * base, and the named variants given.
     */
    private static BaseSpecies linkedTwoSets(NamedVariant... named) {
        List<Palette.Layer> layers = new ArrayList<>();
        for (String set : List.of(SORNA, NUBLAR)) {
            layers.add(paletteLayer(new VariantLayer(set, "base")));
            layers.add(paletteLayer(new VariantLayer(set, "belly")));
        }
        SpeciesData.Look look =
                new SpeciesData.Look(
                        Optional.empty(),
                        LayerColour.MAX_RGB,
                        TWO_SETS,
                        layers,
                        SpeciesData.Look.DEFAULT_COLOUR_RANGE,
                        List.of(),
                        List.of(new SpeciesData.ColourLink("base", "belly")));
        return new BaseSpecies(
                true,
                false,
                false,
                List.of(VariantLayer.OWN_SET, SORNA, NUBLAR),
                BaseSpecies.colourLayersOf(look),
                BaseSpecies.LookLists.NONE,
                List.of(),
                BaseSpecies.colourUnitsOf(look),
                List.of(named),
                twoSets().sets(),
                (set, model, sex) -> List.of(LookRowsTest.row("base"), LookRowsTest.row("belly")));
    }

    /** A layer painted in a grey brown, with a median, so that it draws in its saved colour. */
    private static Palette.Layer paletteLayer(VariantLayer key) {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(20, 60),
                        new InclusiveRange<>(30, 60),
                        10);
        return new Palette.Layer(
                key,
                Optional.empty(),
                List.of(palette),
                Optional.empty(),
                Optional.of(new Palette.Median(40, 45)));
    }

    private static LayerColour hsl(int hue, int saturation, int lightness) {
        return LayerColour.of(Palette.rgbOf(hue, saturation, lightness));
    }

    /** A genome with the pick alpha of this skin, and half a turtle, whose swatch it may set. */
    private static DinoData alphaWithTurtle(String skin) {
        DinoData genome =
                withPhenotype(
                        clean(),
                        new Phenotype(
                                Optional.of(skin),
                                Optional.of("alpha"),
                                Optional.empty(),
                                Map.of(aggression, 30.0)));
        genome.setBasePercentage(50);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 50);
        return genome;
    }

    /** A species with the sets sorna of the forest and nublar of the plains. */
    private static BaseSpecies twoSets() {
        return new BaseSpecies(
                true,
                false,
                false,
                List.of(VariantLayer.OWN_SET, SORNA, NUBLAR),
                List.of(),
                BaseSpecies.LookLists.NONE,
                List.of(),
                Map.of(),
                List.of(),
                LookRowsTest.setsOf(TWO_SETS.toArray(SpeciesData.Variant[]::new)),
                null);
    }

    /** The context of a full drive at the slider range {@code range} at 100 % DNA. */
    private static EditContext context(int range, BaseSpecies species) {
        EditGates d = EditGates.DEFAULTS;
        EditGates gates =
                new EditGates(
                        d.cloneThreshold(),
                        d.editThreshold(),
                        d.genderSureThreshold(),
                        d.genderRandomChance(),
                        d.donorSlotThresholds(),
                        d.donorMaxShare(),
                        d.attackDefenseThreshold(),
                        d.clonesPerEditSlot(),
                        d.startingEditSlots(),
                        d.specialSlotThresholds(),
                        d.variationPercent(),
                        d.sliderRangeAtEditThreshold(),
                        range,
                        d.previewCensorBelow(),
                        d.hornListThreshold(),
                        d.randomGeneRange(),
                        d.rabbitAlbinoChance(),
                        d.baseMinShare());
        return new EditContext(fullDrive(), GeneTable.current(), gates, species);
    }

    private static EditContext context(DriveData drive, BaseSpecies species) {
        return new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species);
    }

    /** All the horse and donkey DNA, and all of the fox, the rabbit and the turtle. */
    private static DriveData fullDrive() {
        return drive(
                1.0, EntityTypes.FOX, EntityTypes.RABBIT, EntityTypes.TURTLE, EntityTypes.DONKEY);
    }

    /** {@code base} of the horse, and all the DNA of each donor. */
    private static DriveData drive(double base, EntityType<?>... donors) {
        DriveData drive = DriveData.EMPTY.withSample(sample(EntityTypes.HORSE, base));
        for (EntityType<?> donor : donors) {
            drive = drive.withSample(sample(donor, 1.0));
        }
        return drive.withId(DRIVE_ID);
    }

    private static DNAData sample(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }

    private static DinoData clean() {
        return clean(EntityTypes.HORSE);
    }

    private static DinoData clean(EntityType<?> base) {
        DinoData genome = new DinoData();
        genome.setBaseDino(base);
        genome.setBasePercentage(100);
        return genome;
    }

    /** A copy with a named variant pick of the own set, with the genes that the wish sends. */
    private static DinoData pick(DinoData genome, String id, Map<Genes.Gene, Double> genes) {
        Map<Genes.Gene, Double> sent = genes.isEmpty() ? Map.of(aggression, 1.0) : genes;
        return withPhenotype(
                genome, new Phenotype(Optional.empty(), Optional.of(id), Optional.empty(), sent));
    }

    private static DinoData withPhenotype(DinoData genome, Phenotype phenotype) {
        return genome.withLookChoices(
                new LookChoices(phenotype, Optional.empty(), Optional.empty(), List.of()));
    }

    private static Phenotype phenotype(DinoData genome) {
        return genome.lookChoices().phenotype();
    }

    /** What the server does with a wish: the lost pick goes, the check passes, it stores. */
    private static DinoData apply(DinoData wish, DinoData stored, EditContext context) {
        DinoData kept = NamedVariants.withoutLostPick(wish, stored, context);
        assertEquals(EditVerdict.OK, EditRules.check(kept, context, stored));
        return EditRules.storedGenome(kept, context, stored);
    }

    private static GeneValues valuesOf(DinoData genome) {
        return GeneValues.of(
                genome, GeneTable.current(), false, EditGates.DEFAULTS, RiskCoefficients.DEFAULTS);
    }
}
