package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The two look picks of the Sequencer that a clone hatches with: a pigment condition that the drive
 * has unlocked, and the yellow tips of a Triceratops, on or off. A unit test has no dinosaur of the
 * mod, so the horse stands in as a dinosaur with horn lists, with a second skin set of the forest,
 * and with a named variant.
 */
class PigmentPickTest {
    private static final UUID FIRST = new UUID(0L, 1L);
    private static final UUID SECOND = new UUID(0L, 2L);
    private static final UUID BABY = UUID.fromString("00000000-0000-0000-0000-000000000007");
    private static final int CLONES = 2_000;
    private static final EditGates GATES = EditGates.DEFAULTS;

    private static final PigmentCondition ALBINO = PigmentCondition.ALBINO;
    private static final PigmentCondition PIEBALD = PigmentCondition.PIEBALD;

    /**
     * Each gene shows a condition in about 1 clone of 5 and is carried by 2 of 5; no extra roll.
     */
    private static final PigmentRates MANY =
            PigmentRollTest.rates(new double[] {0.05, 0.1, 0.05, 0.1, 0.05, 0.1, 0.05, 0.1}, 0, 0);

    /** No gene shows anything by itself, and the extra roll gives each clone two conditions. */
    private static final PigmentRates ALWAYS_A_PAIR =
            PigmentRollTest.rates(
                    new double[] {0.000_1, 0, 0.000_1, 0, 0.000_1, 0, 0.000_1, 0}, 1, 0);

    private static EntityType<?> base;
    private static Genes.Gene speed;
    private static Genes.Gene aggression;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
        speed = Genes.byName("speed");
        aggression = Genes.byName("aggression");
    }

    /** The fox gives both genes, so a drive with all of it has them isolated. */
    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.FOX,
                        new GeneData(Map.of(speed, 20.0, aggression, 20.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    // The check

    /** The unlock is per species, the gene opens at 100 % DNA, and no wish brings a copy. */
    @Test
    void aLockedConditionIsRefused() {
        DriveData drive = drive(100, FIRST).withUnlockedPigment(base, ALBINO);
        DriveData ofAnother = drive(100, FIRST).withUnlockedPigment(EntityTypes.DONKEY, ALBINO);
        DriveData weak = drive(99, FIRST).withUnlockedPigment(base, ALBINO);
        DinoData albino = withPigment(clean(), ALBINO);
        DinoData melanistic = withPigment(clean(), PigmentCondition.MELANISTIC);

        assertEquals(EditVerdict.OK, check(albino, drive));
        assertEquals(EditVerdict.LOOK_CLOSED, check(melanistic, drive));
        assertEquals(EditVerdict.LOOK_CLOSED, check(albino, drive(100, FIRST)));
        assertEquals(EditVerdict.LOOK_CLOSED, check(albino, ofAnother));
        assertEquals(EditVerdict.LOOK_CLOSED, check(albino, weak));
        assertEquals(
                EditVerdict.ROLLED_VALUE,
                check(albino.withPigment(twoCopies(PigmentGenes.NORMAL, ALBINO)), drive));
    }

    /**
     * D576: another condition takes no second slot, and the pick counts as an edit for the risk.
     */
    @Test
    void aPickUsesOneEditSlot() {
        DriveData drive =
                drive(100, FIRST)
                        .withUnlockedPigment(base, ALBINO)
                        .withUnlockedPigment(base, PIEBALD);
        DinoData albino = withPigment(clean(), ALBINO);
        DinoData edited = clean();
        edited.setGeneValue(speed, 5);

        assertEquals(1, albino.editCount());
        assertEquals(1, withPigment(albino, PIEBALD).editCount());
        assertEquals(0, withPigment(albino, null).editCount());
        assertEquals(
                GenomeRisk.evaluate(edited, RiskCoefficients.DEFAULTS),
                GenomeRisk.evaluate(albino, RiskCoefficients.DEFAULTS));
        assertNotEquals(
                GenomeRisk.evaluate(clean(), RiskCoefficients.DEFAULTS),
                GenomeRisk.evaluate(albino, RiskCoefficients.DEFAULTS));

        // A new drive has two edit slots, and three clones open one more.
        DinoData twoEdits = edited.copy();
        twoEdits.setGeneValue(aggression, 5);
        DinoData three = withPigment(twoEdits, ALBINO);
        assertEquals(EditVerdict.OK, check(twoEdits, drive));
        assertEquals(EditVerdict.TOO_MANY_EDITS, check(three, drive));
        DriveData hatched = drive.withHatch(base).withHatch(base).withHatch(base);
        assertEquals(EditVerdict.OK, check(three, hatched));
    }

    /** With all of them unlocked the row has the 14 conditions; no other name reads as a pick. */
    @Test
    void vitiligoAndChimeraAreNotInTheRow() {
        DriveData all = drive(100, FIRST);
        for (PigmentCondition condition : PigmentCondition.values()) {
            if (condition != PigmentCondition.NORMAL) {
                all = all.withUnlockedPigment(base, condition);
            }
        }

        assertEquals(
                List.of(
                        "albino",
                        "amelanistic",
                        "ino",
                        "hypomelanistic",
                        "isabelline",
                        "melanistic",
                        "axanthic",
                        "xanthic",
                        "cyan",
                        "anerythristic",
                        "erythristic",
                        "leucistic",
                        "piebald",
                        "abundant"),
                EditRules.pigmentEntries(base, all).stream()
                        .map(PigmentCondition::getSerializedName)
                        .toList());
        assertEquals(List.of(), EditRules.pigmentEntries(base, drive(100, FIRST)));
        assertEquals(List.of(), EditRules.pigmentEntries(null, all));
        for (String name : List.of("vitiligo", "chimera", "normal")) {
            JsonElement saved = JsonParser.parseString("{\"pigment\": \"" + name + "\"}");
            assertEquals(
                    Phenotype.NONE,
                    Phenotype.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow(),
                    name);
        }
        assertThrows(
                IllegalArgumentException.class,
                () -> Phenotype.NONE.withPigment(PigmentCondition.NORMAL));
    }

    // The hatch

    /** The other genes of a clone are those that it has with no pick, copy by copy. */
    @Test
    void aPickSetsBothCopiesOfItsGeneAndTheOtherGenesStillRoll() {
        Set<PigmentCondition> alsoShown = EnumSet.noneOf(PigmentCondition.class);
        for (PigmentCondition picked : List.of(ALBINO, PIEBALD)) {
            for (int seed = 0; seed < CLONES; seed++) {
                PigmentGenes with = genes(withPigment(clean(), picked), MANY, seed);
                PigmentGenes without = genes(clean(), MANY, seed);

                String where = picked + ", seed " + seed;
                assertEquals(new PigmentGenes.Copies(picked, picked), with.copies(picked.gene()));
                assertEquals(twoCopies(without, picked), with, where);
                alsoShown.addAll(with.shown());
            }
        }
        assertEquals(
                EnumSet.complementOf(EnumSet.of(PigmentCondition.NORMAL)),
                alsoShown,
                "the conditions of all clones");

        DinoData clone = hatch(withPigment(clean(), PIEBALD), PigmentRates.DEFAULTS, 1);
        assertEquals(PIEBALD, clone.pigment().shown(PigmentGene.CELLS));
        assertTrue(clone.variation().pigmentLook().main().piebald().isPresent(), "no patches");
        assertEquals(
                Optional.of(PIEBALD),
                clone.lookChoices().phenotype().pigment(),
                "the pick on the clone");
    }

    @Test
    void aCloneWithAPickGetsNoPairRoll() {
        int pairs = 0;
        for (int seed = 0; seed < CLONES; seed++) {
            assertEquals(2, genes(clean(), ALWAYS_A_PAIR, seed).shown().size(), "seed " + seed);
            if (genes(withPigment(clean(), ALBINO), ALWAYS_A_PAIR, seed).shown().size() > 1) {
                pairs++;
            }
        }
        // The single rolls of the other genes still give one now and then: about 1 in 1,000.
        assertTrue(pairs < CLONES / 50, pairs + " clones with a pick show a second condition");
    }

    /**
     * The hatch waits for the drive that the egg came from, also over a save of the world. A copy
     * that the animal only carries unlocks nothing, and a failed egg unlocks nothing.
     */
    @Test
    void aHatchOfAShowingAnimalUnlocksItsConditionOnTheDrive() {
        PigmentGenes genes =
                twoCopies(PigmentGenes.NORMAL, ALBINO)
                        .with(
                                PigmentGene.YELLOW,
                                PigmentCondition.AXANTHIC,
                                PigmentCondition.NORMAL);
        DinoData animal = withVariant(clean(), "sorna").withPigment(genes).withSourceDrive(FIRST);
        HatchTally tally = new HatchTally();

        assertTrue(tally.recordHatch(animal));
        tally.recordFailedEgg(
                clean().withPigment(twoCopies(PigmentGenes.NORMAL, PIEBALD))
                        .withSourceDrive(FIRST));

        HatchTally loaded = reloaded(tally);
        DriveData second = drive(100, SECOND);
        assertSame(second, loaded.collect(second), "another drive");
        DriveData first = loaded.collect(drive(100, FIRST));
        assertEquals(Set.of(ALBINO), first.unlockedPigment(base));
        assertEquals(Set.of(), first.unlockedPigment(EntityTypes.DONKEY));
        assertEquals(1, first.hatched(base, "sorna"));
        assertEquals(EditVerdict.OK, check(withPigment(clean(), ALBINO), first));

        // A chimera shows the conditions of both halves.
        Chimera secondHalf =
                new Chimera(
                        Map.of(),
                        twoCopies(PigmentGenes.NORMAL, PIEBALD),
                        HalfLook.NONE,
                        ChimeraSplit.ACROSS,
                        0,
                        0x8EDBEE,
                        EyeSide.LEFT);
        PigmentLook look =
                new PigmentLook(HalfLook.NONE, Optional.empty(), Optional.of(secondHalf));
        tally.recordHatch(
                clean().withPigment(twoCopies(PigmentGenes.NORMAL, PigmentCondition.CYAN))
                        .withVariation(rolled(Gender.MALE, false, look))
                        .withSourceDrive(SECOND));
        assertEquals(
                Set.of(PigmentCondition.CYAN, PIEBALD),
                tally.collect(second).unlockedPigment(base));
    }

    // The yellow tips

    @Test
    void theYellowTipPickOpensAtSeventyFivePercentAndUsesOneSlot() {
        BaseSpecies noHorns = species(false, BaseSpecies.LookLists.NONE);
        BaseSpecies noList = species(true, BaseSpecies.LookLists.NONE);

        for (boolean yellow : new boolean[] {true, false}) {
            DinoData picked = withTips(clean(), yellow);
            assertEquals(1, picked.editCount(), "the edits of " + yellow);
            assertEquals(EditVerdict.LOOK_CLOSED, check(picked, drive(74, FIRST)), "at 74 %");
            assertEquals(EditVerdict.OK, check(picked, drive(75, FIRST)), "at 75 %");
            assertEquals(
                    EditVerdict.LOOK_CLOSED,
                    EditRules.check(picked, context(drive(100, FIRST), noHorns)),
                    "a species with no horns");
            assertEquals(
                    EditVerdict.LOOK_CLOSED,
                    EditRules.check(picked, context(drive(100, FIRST), noList)),
                    "a species with no list of tips");
        }
        assertEquals(
                List.of("on", "off"),
                EditRules.lookEntries(LookChoice.YELLOW_TIPS, species(true, HornLook.lookLists())));

        DinoData horns =
                clean().withLookChoices(
                                new LookChoices(
                                        Phenotype.NONE,
                                        Optional.of("horn3"),
                                        Optional.of("grey"),
                                        Optional.of(true),
                                        List.of()));
        assertEquals(3, horns.editCount());
        assertEquals(EditVerdict.TOO_MANY_EDITS, check(horns, drive(75, FIRST)));
        DriveData hatched = drive(75, FIRST).withHatch(base).withHatch(base).withHatch(base);
        assertEquals(EditVerdict.OK, check(horns, hatched));
    }

    @Test
    void aTipPickWinsOverTheRoll() {
        for (boolean rolled : new boolean[] {true, false}) {
            DinoData animal =
                    clean().withVariation(rolled(Gender.FEMALE, rolled, PigmentLook.NONE));

            assertEquals(rolled, HornLook.yellowTips(animal), "no pick");
            assertTrue(HornLook.yellowTips(withTips(animal, true)), "on over " + rolled);
            assertFalse(HornLook.yellowTips(withTips(animal, false)), "off over " + rolled);
        }
    }

    // What keeps the picks

    /** Each step of the server that gives a genome another variant or drops a named one. */
    @Test
    void bothPicksStayWhenTheVariantChanges() {
        EditContext context = context(unlocked(BiomeGroup.FOREST));
        DinoData picked = withBoth(clean());

        DinoData ofTheBiome = NamedVariants.withBiomeVariant(picked, context);
        assertEquals("sorna", ofTheBiome.lookChoices().phenotype().modelVariant());
        assertBoth(ofTheBiome, "the variant of the biome");

        DinoData named = withBoth(withName(clean(), Map.of()));
        DinoData stored = NamedVariants.resolved(named, picked, context);
        assertEquals(
                Map.of(aggression, 20.0),
                stored.lookChoices().phenotype().namedVariantGenes(),
                "the named variant is not the server's");
        assertBoth(stored, "a new named variant");
        DinoData onlyTips = withPigment(named, null);
        assertEquals(
                Optional.empty(),
                NamedVariants.resolved(onlyTips, stored, context)
                        .lookChoices()
                        .phenotype()
                        .pigment(),
                "a pigment pick taken off beside a kept named variant");
        assertBoth(NamedVariants.resolved(named, onlyTips, context), "a kept named variant");

        DinoData lost = withBoth(withName(clean(), Map.of(Genes.byName("social"), 12.0)));
        DinoData without = NamedVariants.withoutLostPick(lost, lost, context);
        assertEquals(Optional.empty(), without.lookChoices().phenotype().namedVariant());
        assertBoth(without, "a named variant that the drive lost");
        assertBoth(NamedVariants.withoutName(named), "a genome without its name");

        LayerPicks layers = new LayerPicks(Map.of(), List.of());
        Phenotype look = picked.lookChoices().phenotype();
        assertEquals(Optional.of(ALBINO), look.withLayers(layers).pigment());
        assertEquals(Optional.of(layers), look.withLayers(layers).withPigment(PIEBALD).layers());
    }

    /** An Apply colours a layer, the stored genome is saved, and Begin prints it for the egg. */
    @Test
    void bothPicksStayThroughApplyAndBegin() {
        DriveData drive = unlocked(BiomeGroup.FOREST);
        EditContext context = context(drive);
        DinoData picked =
                EditRules.storedGenome(withBoth(clean()), context, clean().withSourceDrive(FIRST));
        DinoData painted =
                picked.withLayerColours(
                        Map.of(new VariantLayer("sorna", "base"), LayerColour.of(0xAA2211)));

        assertEquals(EditVerdict.OK, EditRules.check(painted, context, picked));
        DinoData applied = saved(EditRules.storedGenome(painted, context, picked));
        assertBoth(applied, "the stored genome after Apply");
        DinoData egg =
                SequencerEditState.runStart(
                                applied, base, HiddenColours.NONE, context, RegistryAccess.EMPTY)
                        .genome();

        assertBoth(egg, "the egg");
        assertEquals("sorna", egg.lookChoices().phenotype().modelVariant());
        assertEquals(PigmentGenes.NORMAL, egg.pigment(), "the copies are the hatch's");
        DinoData clone = saved(hatch(egg, PigmentRates.DEFAULTS, 3));
        assertBoth(clone, "the clone");
        assertEquals(ALBINO, clone.pigment().shown(PigmentGene.DARK));
        assertTrue(HornLook.yellowTips(clone));
    }

    /** Pinned: a changed key would take the picks from every saved genome. */
    @Test
    void thePicksHaveTheirOwnSavedKeys() {
        JsonElement saved =
                LookChoices.CODEC
                        .encodeStart(JsonOps.INSTANCE, withBoth(clean()).lookChoices())
                        .getOrThrow();

        assertEquals(
                JsonParser.parseString(
                        "{\"phenotype\": {\"pigment\": \"albino\"}, \"yellowTips\": true}"),
                saved);
        assertEquals(
                withBoth(clean()).lookChoices(),
                LookChoices.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    /**
     * The drive of the stored genome does not have the condition any more, as after a change by a
     * command. Every other edit stays, and a new pick of it is refused, not dropped.
     */
    @Test
    void aPickOfAConditionThatTheDriveLostGoesAwayAtBegin() {
        DinoData stored = withBoth(withVariant(clean(), "sorna")).withSourceDrive(FIRST);
        stored.setGeneValue(speed, 5);
        DriveData lost = drive(100, FIRST).withHatch(base).withHatch(base).withHatch(base);
        EditContext context = context(lost.withUnlockedPigment(base, PIEBALD));

        DinoData printed = EditRules.genomeToPrint(stored, context);

        assertEquals(withPigment(stored, null), printed);
        assertEquals(Optional.of(true), printed.lookChoices().yellowTips());
        assertEquals(Map.of(speed, 5.0), printed.getAdvancedGenes());
        assertEquals(EditVerdict.OK, EditRules.check(printed, context, stored));
        assertSame(
                stored,
                EditRules.genomeToPrint(stored, context(lost.withUnlockedPigment(base, ALBINO))),
                "a drive that has it");

        DinoData before = withPigment(stored, null);
        assertSame(stored, NamedVariants.withoutLostPick(stored, before, context), "a new pick");
        assertEquals(EditVerdict.LOOK_CLOSED, EditRules.check(stored, context, before));
        assertEquals(
                withPigment(stored, null),
                NamedVariants.withoutLostPick(stored, stored, context),
                "the kept pick in a wish");
    }

    /** The young has the copies of both parents. The horns that a player picked stay (F2.22). */
    @Test
    void aBredYoungKeepsNoPick() {
        SpeciesData triceratops = SpeciesDataCodecTest.shipped("triceratops");
        DinoData mother = parent(Gender.FEMALE, ALBINO);
        DinoData father = parent(Gender.MALE, PigmentCondition.MELANISTIC);
        Set<Gender> sexes = EnumSet.noneOf(Gender.class);
        for (int seed = 0; seed < 20; seed++) {
            DinoData young =
                    CloneRoll.bredYoung(
                            mother, father, triceratops, BABY, RandomSource.create(seed));

            String where = "seed " + seed + ", " + young.gender();
            assertEquals(Optional.empty(), young.lookChoices().phenotype().pigment(), where);
            assertEquals(Optional.empty(), young.lookChoices().yellowTips(), where);
            assertFalse(HornLook.yellowTips(young), where);
            assertEquals(Optional.of("horn3"), young.lookChoices().hornSet(), where);
            assertEquals(0, withoutHornSet(young).editCount(), where);
            assertEquals(
                    new PigmentGenes.Copies(ALBINO, PigmentCondition.MELANISTIC),
                    young.pigment().copies(PigmentGene.DARK),
                    where);
            sexes.add(young.gender());
        }
        assertEquals(EnumSet.allOf(Gender.class), sexes);
        LookChoices taken = mother.toBredYoung().lookChoices();
        assertEquals(Phenotype.NONE, taken.phenotype(), "what a young takes over");
        assertEquals(Optional.empty(), taken.yellowTips(), "what a young takes over");
        assertBoth(withPigment(mother, ALBINO), "the mother");
    }

    // Helpers

    private static void assertBoth(DinoData genome, String what) {
        LookChoices look = genome.lookChoices();
        assertEquals(Optional.of(ALBINO), look.phenotype().pigment(), what + ": the condition");
        assertEquals(Optional.of(true), look.yellowTips(), what + ": the tips");
    }

    private static DinoData clean() {
        return DefaultBase.cleanGenome(base);
    }

    private static DinoData withBoth(DinoData genome) {
        return withTips(withPigment(genome, ALBINO), true);
    }

    private static DinoData withPigment(DinoData genome, @Nullable PigmentCondition condition) {
        Phenotype look = genome.lookChoices().phenotype().withPigment(condition);
        return genome.withLookChoices(genome.lookChoices().withPhenotype(look));
    }

    private static DinoData withTips(DinoData genome, boolean yellow) {
        LookChoices look = genome.lookChoices();
        return genome.withLookChoices(
                new LookChoices(
                        look.phenotype(),
                        look.hornSet(),
                        look.hornColour(),
                        Optional.of(yellow),
                        look.specialGenes()));
    }

    private static DinoData withVariant(DinoData genome, String variant) {
        return genome.withLookChoices(
                genome.lookChoices()
                        .withPhenotype(
                                new Phenotype(
                                        Optional.of(variant), Optional.empty(), Optional.empty())));
    }

    /** The genome with the named variant alpha of the base set, which has these genes. */
    private static DinoData withName(DinoData genome, Map<Genes.Gene, Double> genes) {
        return genome.withLookChoices(
                genome.lookChoices()
                        .withPhenotype(
                                new Phenotype(
                                        Optional.of(VariantLayer.OWN_SET),
                                        Optional.of("alpha"),
                                        Optional.empty(),
                                        genes)));
    }

    private static DinoData withoutHornSet(DinoData genome) {
        return genome.withLookChoices(LookChoices.NONE);
    }

    private static PigmentGenes twoCopies(PigmentGenes genes, PigmentCondition condition) {
        return genes.with(condition.gene(), condition, condition);
    }

    private static PigmentGenes genes(DinoData egg, PigmentRates rates, long seed) {
        return PigmentRoll.genes(egg, GATES, rates, RandomSource.create(seed * 7_919));
    }

    /** The clone of a lab egg of a Triceratops that never rolls yellow tips by itself. */
    private static DinoData hatch(DinoData egg, PigmentRates rates, long seed) {
        CloneRoll.Numbers numbers =
                new CloneRoll.Numbers(
                        GATES, RiskCoefficients.DEFAULTS, ColourGates.DEFAULTS, 0, rates);
        return CloneRoll.roll(
                egg,
                SpeciesDataCodecTest.shipped("triceratops"),
                HatchInput.of(BABY, EggOrigin.LAB),
                numbers,
                type -> false,
                RandomSource.create(seed));
    }

    /** A hatched clone with every pick and with both copies of a condition of the dark gene. */
    private static DinoData parent(Gender sex, PigmentCondition condition) {
        LookChoices picks =
                new LookChoices(
                        Phenotype.NONE.withPigment(condition),
                        Optional.of("horn3"),
                        Optional.empty(),
                        Optional.of(true),
                        List.of());
        return clean().withLookChoices(picks)
                .withPigment(twoCopies(PigmentGenes.NORMAL, condition))
                .withVariation(rolled(sex, true, PigmentLook.NONE));
    }

    private static CloneVariation rolled(Gender sex, boolean yellowTips, PigmentLook look) {
        return new CloneVariation(
                Map.of(),
                1,
                Optional.of(sex),
                RiskBehaviour.NONE,
                Map.of(),
                Map.of(),
                Optional.empty(),
                yellowTips,
                false,
                look);
    }

    private static DinoData saved(DinoData genome) {
        var tag = DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();
        return DinoData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    private static HatchTally reloaded(HatchTally tally) {
        var tag = HatchTally.CODEC.encodeStart(NbtOps.INSTANCE, tally).getOrThrow();
        return HatchTally.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    private static EditVerdict check(DinoData wish, DriveData drive) {
        return EditRules.check(wish, context(drive));
    }

    private static EditContext context(DriveData drive) {
        return context(drive, species(true, HornLook.lookLists()));
    }

    private static EditContext context(DriveData drive, BaseSpecies species) {
        return new EditContext(drive, GeneTable.current(), GATES, species);
    }

    private static BaseSpecies species(boolean hornLists, BaseSpecies.LookLists lists) {
        return new BaseSpecies(
                true,
                false,
                hornLists,
                List.of(VariantLayer.OWN_SET, "sorna"),
                List.of(
                        new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null),
                        new BaseSpecies.ColourLayer(new VariantLayer("sorna", "base"), null)),
                lists,
                List.of(),
                Map.of(),
                List.of(new NamedVariant("alpha", VariantLayer.OWN_SET, Map.of(aggression, 20.0))),
                LookRowsTest.setsOf(new SpeciesData.Variant("sorna", "forest", "sorna")),
                null);
    }

    /** A drive with both genes isolated, no hatch and no condition unlocked. */
    private static DriveData drive(int basePercent, UUID id) {
        return DriveData.EMPTY
                .withSample(dna(base, basePercent / 100.0, null))
                .withSample(dna(EntityTypes.FOX, 1.0, null))
                .withId(id);
    }

    /** A drive that allows every edit of these tests, with the albino condition unlocked. */
    private static DriveData unlocked(BiomeGroup group) {
        DNAData fish = dna(EntityTypes.TROPICAL_FISH, 1.0, null);
        fish.setAllVariants(DriveData.GENE_COLOURS.stream().map(DyeColor::getName).toList());
        DriveData drive =
                DriveData.EMPTY
                        .withSample(dna(base, 1.0, group))
                        .withSample(dna(EntityTypes.FOX, 1.0, null))
                        .withSample(fish)
                        .withId(FIRST)
                        .withUnlockedPigment(base, ALBINO);
        for (int i = 0; i < 3 * GATES.clonesPerEditSlot(); i++) {
            drive = drive.withHatch(base);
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
}
