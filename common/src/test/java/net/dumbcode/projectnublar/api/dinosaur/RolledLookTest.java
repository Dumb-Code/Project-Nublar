package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The rolled look that a clone saves: the horns that a Triceratops hatched with, its yellow horn
 * tips, whether a player coloured its drive, its natural colours and the size of its skin set.
 */
class RolledLookTest {
    private static final Identifier TRICERATOPS = Identifier.parse("projectnublar:triceratops");

    /** Animals whose horns are written in the tests; the last UUID has a negative hash. */
    private static final UUID ZERO = UUID.fromString("00000000-0000-0000-0000-000000000000");

    private static final UUID SEVEN = UUID.fromString("00000000-0000-0000-0000-000000000007");
    private static final UUID TEN = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID RANDOM = UUID.fromString("6f1c9a52-3b0e-4d77-9c1e-5a2f80b4d613");
    private static final UUID NEGATIVE = UUID.fromString("00000000-0000-0000-0000-0000ffffffff");

    private static final UUID DRIVE = UUID.fromString("00000000-0000-0000-0000-00000000d001");

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BODY = VariantLayer.ownSet("body");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");

    /** The id of the skin set that {@link #withTallSet} adds to a species. */
    private static final String TALL = "tall";

    private static final double SIZE_TOLERANCE = 1e-9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // Horns

    /** Pinned: a changed rule would give the young of each saved animal other horns. */
    @Test
    void theRolledHornsAreThoseOfTodaysFunctionOfTheId() {
        assertEquals(new RolledHorns("horn1", "brown"), HornLook.roll(ZERO));
        assertEquals(new RolledHorns("horn4", "grey"), HornLook.roll(SEVEN));
        assertEquals(new RolledHorns("horn3", "black"), HornLook.roll(TEN));
        assertEquals(new RolledHorns("horn2", "black"), HornLook.roll(RANDOM));
        assertEquals(new RolledHorns("horn4", "brown"), HornLook.roll(NEGATIVE));
    }

    /** The horns that the egg's roll saves are those that the baby's own id gives it. */
    @Test
    void theLabRollKnowsTheBabysIdBeforeItRolls() {
        UUID first = new UUID(0, 1);
        EggHatch.Result pinned = EggHatch.roll(egg(), triceratops(), first, EggOrigin.LAB);
        assertTrue(pinned.hatched());
        assertEquals("d9e44f0e-fb79-31f3-8162-373ffbc277c0", pinned.babyId().toString());
        assertEquals(
                Optional.of(new RolledHorns("horn3", "grey")), pinned.rolled().variation().horns());

        Set<RolledHorns> seen = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            UUID eggId = new UUID(3, i);
            EggHatch.Result baby = EggHatch.roll(egg(), triceratops(), eggId, EggOrigin.LAB);
            if (baby.hatched()) {
                RolledHorns horns = baby.rolled().variation().horns().orElseThrow();
                assertEquals(HornLook.roll(EggHatch.babyId(eggId)), horns, () -> "egg " + eggId);
                seen.add(horns);
            }
        }
        assertTrue(seen.size() > 1, "every egg gave the horns " + seen);
    }

    @Test
    void overTwelveThousandIdsEachOfTheTwelveHornLooksComesWithinTenPercentOfOneTwelfth() {
        RandomSource ids = RandomSource.create(46);
        Map<RolledHorns, Integer> counts = new HashMap<>();
        for (int i = 0; i < 12_000; i++) {
            UUID baby = EggHatch.babyId(new UUID(ids.nextLong(), ids.nextLong()));
            counts.merge(HornLook.roll(baby), 1, Integer::sum);
        }

        assertEquals(12, counts.size(), "the horn looks that came");
        counts.forEach((horns, count) ->
                assertTrue(count >= 900 && count <= 1100, horns + " came " + count + " times"));
    }

    /** The picked part wins, and the other part stays the one that the hatch saved. */
    @Test
    void aPickWinsOverTheRoll() {
        DinoData hatched = egg().withVariation(withHorns(new RolledHorns("horn4", "black")));
        assertShows(4, 2, "horn4", "black", hatched, ZERO);

        assertShows(2, 2, "horn2", "black", hatched.withLookChoices(picks("horn2", null)), ZERO);
        assertShows(4, 1, "horn4", "grey", hatched.withLookChoices(picks(null, "grey")), ZERO);
        assertShows(2, 1, "horn2", "grey", hatched.withLookChoices(picks("horn2", "grey")), ZERO);
        assertShows(4, 2, "horn4", "black", hatched.withLookChoices(picks("horn9", "pink")), ZERO);

        DinoData clone =
                clone(egg().withLookChoices(picks("horn2", "grey")), triceratops(), EggOrigin.LAB);
        assertShows(2, 1, "horn2", "grey", clone, SEVEN);
    }

    /** An animal of a spawn egg or of an older save, and one with saved ids that no list holds. */
    @Test
    void anAnimalWithNoSavedRollStillShowsTheHornsOfItsId() {
        assertShows(1, 0, "horn1", "brown", egg(), ZERO);
        assertShows(4, 1, "horn4", "grey", egg(), SEVEN);
        assertShows(3, 2, "horn3", "black", egg(), TEN);

        DinoData unknown = egg().withVariation(withHorns(new RolledHorns("horn9", "pink")));
        assertShows(3, 2, "horn3", "black", unknown, TEN);
    }

    @Test
    void yellowTipsComeOnOneCloneInTen() {
        RandomSource random = RandomSource.create(954);
        HatchInput lab = HatchInput.of(SEVEN, EggOrigin.LAB);
        HatchInput nest = HatchInput.of(SEVEN, EggOrigin.NEST);
        int tips = 0;
        for (int i = 0; i < 10_000; i++) {
            if (HornLook.yellowTips(CloneRoll.roll(egg(), triceratops(), lab, random))) {
                tips++;
            }
            DinoData young = CloneRoll.roll(egg(), triceratops(), nest, random);
            assertFalse(HornLook.yellowTips(young), "a nest young rolled yellow tips");
        }
        assertTrue(tips >= 900 && tips <= 1100, tips + " of 10,000 clones have yellow tips");
    }

    /**
     * A lab egg draws its yellow tips after everything that a nest egg draws too, so both hatch the
     * same animal from one seed: its stats, size, sex, behaviour and the genes of a villager donor.
     */
    @Test
    void aLabEggAndANestEggOfOneSeedGiveOneAnimalWithHorns() {
        DinoData egg = egg();
        egg.setBasePercentage(50);
        egg.addEntity(new DinoData.EntityInfo(EntityTypes.VILLAGER, null), 50);
        Set<RiskBehaviour> behaviours = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) {
            CloneVariation lab = villagerMix(egg, EggOrigin.LAB, seed);
            CloneVariation nest = villagerMix(egg, EggOrigin.NEST, seed);
            String from = "seed " + seed;
            assertEquals(lab.statFactors(), nest.statFactors(), from);
            assertEquals(lab.sizeFactor(), nest.sizeFactor(), from);
            assertEquals(lab.gender(), nest.gender(), from);
            assertEquals(lab.riskBehaviour(), nest.riskBehaviour(), from);
            assertEquals(lab.randomGenePercents(), nest.randomGenePercents(), from);
            assertFalse(lab.randomGenePercents().isEmpty(), "the villager gave no gene");
            behaviours.add(lab.riskBehaviour());
        }
        assertTrue(behaviours.size() > 1, "no seed drew a risk behaviour");
    }

    private static CloneVariation villagerMix(DinoData egg, EggOrigin origin, long seed) {
        CloneRoll.Numbers numbers =
                new CloneRoll.Numbers(
                        EditGates.DEFAULTS, RiskCoefficients.DEFAULTS, ColourGates.DEFAULTS, 0.1);
        return CloneRoll.roll(
                        egg,
                        triceratops(),
                        HatchInput.of(SEVEN, origin),
                        numbers,
                        type -> type == EntityTypes.VILLAGER,
                        RandomSource.create(seed))
                .variation();
    }

    /** With a chance of 1 each Triceratops has yellow tips, and a Tyrannosaurus still has none. */
    @Test
    void aSpeciesWithNoHornsRollsNone() {
        CloneRoll.Numbers always =
                new CloneRoll.Numbers(
                        EditGates.DEFAULTS, RiskCoefficients.DEFAULTS, ColourGates.DEFAULTS, 1);
        HatchInput input = HatchInput.of(SEVEN, EggOrigin.LAB);
        RandomSource random = RandomSource.create(12);
        for (int i = 0; i < 100; i++) {
            CloneVariation horned =
                    CloneRoll.roll(egg(), triceratops(), input, always, type -> false, random)
                            .variation();
            assertTrue(horned.yellowTips());
            assertEquals(Optional.of(new RolledHorns("horn4", "grey")), horned.horns());

            CloneVariation rex =
                    CloneRoll.roll(
                                    egg(),
                                    SpeciesDataCodecTest.full(),
                                    input,
                                    always,
                                    type -> false,
                                    random)
                            .variation();
            assertFalse(rex.yellowTips());
            assertEquals(Optional.empty(), rex.horns());
        }
    }

    // Colours

    @Test
    void aCloneFromAnEditedDriveHasColoursEditedAndABredYoungHasNot() {
        DinoData edited = egg().withLayerColours(Map.of(BODY, LayerColour.of(0x336699)));

        DinoData clone = clone(edited, triceratops(), EggOrigin.LAB);
        assertTrue(clone.coloursEdited());
        assertTrue(reloaded(clone).coloursEdited(), "after a save and a load");
        assertFalse(edited.coloursEdited(), "the egg");

        DinoData plain = clone(egg(), triceratops(), EggOrigin.LAB);
        assertFalse(plain.coloursEdited());
        assertFalse(reloaded(plain).coloursEdited(), "after a save and a load");

        // The young inherits the colours, but no player chose them for it.
        DinoData young = clone(clone.toBredYoung(), triceratops(), EggOrigin.NEST);
        assertEquals(clone.layerColours(), young.layerColours());
        assertFalse(young.coloursEdited());
        assertFalse(reloaded(young).coloursEdited(), "after a save and a load");
    }

    /**
     * Each of 2,000 clones has a natural colour on the layer that the player did not colour, also
     * with a donor that gives albinos, and keeps the player's colour on the other one.
     */
    @Test
    void everyCloneRollsItsNaturalColours() {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(40, 60),
                        new InclusiveRange<>(40, 60),
                        10);
        SpeciesData species =
                SpeciesDataCodecTest.full()
                        .withLook(
                                new SpeciesData.Look(
                                        Optional.empty(),
                                        List.of(),
                                        List.of(layer(BASE, palette), layer(BELLY, palette))));
        LayerColour picked = LayerColour.of(0x336699);
        DinoData egg = egg().withLayerColours(Map.of(BELLY, picked));
        egg.setBasePercentage(50);
        egg.addEntity(new DinoData.EntityInfo(EntityTypes.RABBIT, null), 50);
        HatchInput input = HatchInput.of(SEVEN, EggOrigin.LAB);
        RandomSource random = RandomSource.create(3);

        for (int i = 0; i < 2_000; i++) {
            DinoData clone = CloneRoll.roll(egg, species, input, random);
            assertEquals(
                    Set.of(BASE), clone.variation().layerColours().keySet(), "the rolled colours");
            assertFalse(clone.colourOf("base").isUnset(), "a clone with no natural colour");
            assertEquals(picked, clone.colourOf("belly"), "the player's colour");
        }
    }

    /** A file can list a layer that only another model draws, as a raptor's second crest. */
    @Test
    void aLayerThatTheAnimalDoesNotDrawGetsNoColour() {
        VariantLayer crest = VariantLayer.ownSet("crest");
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(40, 60),
                        new InclusiveRange<>(40, 60),
                        10);
        SpeciesData species =
                SpeciesDataCodecTest.full()
                        .withLook(
                                new SpeciesData.Look(
                                        Optional.empty(),
                                        List.of(),
                                        List.of(layer(BASE, palette), layer(crest, palette))));
        for (EggOrigin origin : EggOrigin.values()) {
            DinoData animal = clone(egg(), species, origin);
            assertEquals(Set.of(BASE), animal.variation().layerColours().keySet(), "" + origin);
        }
    }

    /**
     * The hatch reads which layers an animal of its skin set draws. A shipped species draws every
     * layer that its file lists for the set, so the clones are those of a roll that takes the file
     * alone. The crest of the Velociraptor is left out here: the file has its colours for the model
     * of another set, so a whole raptor gets none of them.
     */
    @Test
    void theLayerTableChangesNoCloneOfAShippedSpecies() {
        for (String name :
                List.of(
                        "tyrannosaurus_rex",
                        "velociraptor",
                        "dilophosaurus",
                        "gallimimus",
                        "triceratops",
                        "brachiosaurus",
                        "parasaurolophus")) {
            SpeciesData species = SpeciesDataCodecTest.shippedWithNoCrest(name);
            for (GenderChoice sex : List.of(GenderChoice.MALE, GenderChoice.FEMALE)) {
                DinoData egg = egg().withGenderChoice(sex, true);
                Set<Map<VariantLayer, LayerColour>> seen = new HashSet<>();
                for (int seed = 0; seed < 200; seed++) {
                    HatchInput input = HatchInput.of(new UUID(4, seed), EggOrigin.LAB);
                    DinoData clone = CloneRoll.roll(egg, species, input, RandomSource.create(seed));
                    DinoData ofTheFile =
                            CloneRoll.roll(
                                    egg,
                                    species,
                                    input,
                                    CloneRoll.Numbers.loaded(),
                                    type -> false,
                                    RandomSource.create(seed));
                    assertEquals(ofTheFile, clone, name + " " + sex + ", seed " + seed);
                    seen.add(clone.variation().layerColours());
                }
                assertTrue(seen.size() > 100, name + " " + sex + ": " + seen.size() + " colours");
            }
        }
    }

    /** A young takes over the pigment genes, but not the pull of the fossils of its parents. */
    @Test
    void aBredYoungKeepsThePigmentGenesAndLosesThePull() {
        PigmentGenes carrier =
                PigmentGenes.NORMAL.with(
                        PigmentGene.DARK, PigmentCondition.ALBINO, PigmentCondition.NORMAL);
        DinoData parent =
                egg().withPigment(carrier).withPigmentPull(new PigmentPull(0.5, 0, 0, 0, 0));
        assertEquals(carrier, clone(parent, triceratops(), EggOrigin.LAB).pigment(), "a clone");

        DinoData young = parent.toBredYoung();

        assertEquals(carrier, young.pigment());
        assertEquals(PigmentPull.NONE, young.pigmentPull());
    }

    // Saves and wishes

    /**
     * The old key changes nothing: the animal loads with its other values, and saves without it.
     */
    @Test
    void anOldSaveWithAMorphKeyLoads() {
        DinoData clone = clone(egg(), triceratops(), EggOrigin.LAB);
        CompoundTag saved = encode(clone);
        CompoundTag variation = saved.getCompoundOrEmpty("variation");
        assertFalse(variation.contains("morph"), "a new save has the old key");
        for (String morph : List.of("albino", "melanistic", "striped")) {
            variation.putString("morph", morph);
            saved.put("variation", variation);

            DinoData loaded = DinoData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();

            assertEquals(clone, loaded, morph);
            assertFalse(encode(loaded).getCompoundOrEmpty("variation").contains("morph"), morph);
        }
    }

    /** No screen sends a value that only the hatch rolls: each one alone refuses the edit. */
    @Test
    void aWishWithRolledHornsIsRefused() {
        assertEquals(EditVerdict.OK, check(CloneVariation.EMPTY));
        assertEquals(EditVerdict.ROLLED_VALUE, check(withHorns(new RolledHorns("horn2", "grey"))));
        assertEquals(
                EditVerdict.ROLLED_VALUE,
                check(withLook(Optional.empty(), true, false, PigmentLook.NONE)));
        assertEquals(
                EditVerdict.ROLLED_VALUE,
                check(withLook(Optional.empty(), false, true, PigmentLook.NONE)));
        PigmentLook strong =
                new PigmentLook(
                        new PigmentLook.HalfLook(0.8, 1, Optional.empty(), 0),
                        Optional.empty(),
                        Optional.empty());
        assertEquals(
                EditVerdict.ROLLED_VALUE, check(withLook(Optional.empty(), false, false, strong)));
    }

    // Size

    /**
     * The skin set is 5 blocks tall and stays between 4.9 and 5.05: a clone that has the set gets a
     * factor from 0.98 to 1.01, and one with no pick or with an unknown id the range of the
     * species, 0.945 and more.
     */
    @Test
    void aSkinSetWithItsOwnHeightRollsItsSizeInItsRange() {
        SpeciesData species = withTallSet(SpeciesDataCodecTest.full());
        SizeRange tall = sizesOf(species, TALL);
        assertEquals(0.98, tall.smallest(), SIZE_TOLERANCE);
        assertEquals(1.01, tall.largest(), SIZE_TOLERANCE);

        for (String other : List.of("", "gone")) {
            SizeRange own = sizesOf(species, other);
            assertEquals(0.945, own.smallest(), SIZE_TOLERANCE, "with the id '" + other + "'");
            assertTrue(own.largest() > 1.15, "the largest of '" + other + "': " + own.largest());
        }
    }

    // The input

    /** A young whose sex is rolled already keeps it, whatever its genome picks. */
    @Test
    void aSexThatIsRolledAlreadyIsTheSexOfTheAnimal() {
        DinoData egg = egg().withGenderChoice(GenderChoice.MALE, true);
        HatchInput input = new HatchInput(SEVEN, EggOrigin.NEST, egg(), egg(), Gender.FEMALE);
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < 20; i++) {
            assertEquals(Gender.FEMALE, CloneRoll.roll(egg, triceratops(), input, random).gender());
        }
    }

    @Test
    void onlyANestYoungHasParentsAndThenItHasBoth() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new HatchInput(SEVEN, EggOrigin.NEST, egg(), null, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> new HatchInput(SEVEN, EggOrigin.LAB, egg(), egg(), null));
    }

    // Helpers

    /**
     * The sizes of 1,000 clones.
     *
     * @param smallest the smallest size factor
     * @param largest the largest size factor
     */
    private record SizeRange(double smallest, double largest) {}

    private static SizeRange sizesOf(SpeciesData species, String variant) {
        Phenotype look =
                new Phenotype(
                        Optional.of(variant).filter(id -> !id.isEmpty()),
                        Optional.empty(),
                        Optional.empty());
        DinoData egg =
                egg().withLookChoices(
                                new LookChoices(
                                        look, Optional.empty(), Optional.empty(), List.of()));
        RandomSource random = RandomSource.create(795);
        double smallest = Double.MAX_VALUE;
        double largest = 0;
        for (int i = 0; i < 1_000; i++) {
            DinoData clone =
                    CloneRoll.roll(egg, species, HatchInput.of(ZERO, EggOrigin.LAB), random);
            smallest = Math.min(smallest, clone.variation().sizeFactor());
            largest = Math.max(largest, clone.variation().sizeFactor());
        }
        return new SizeRange(smallest, largest);
    }

    private static SpeciesData withTallSet(SpeciesData species) {
        SkinProfile.GrowthValues heights =
                new SkinProfile.GrowthValues(Optional.of(5.0), Optional.of(4.9), Optional.of(5.05));
        SpeciesData.Variant tall =
                new SpeciesData.Variant(TALL, "", TALL)
                        .withOverrides(
                                new SkinProfile.Overrides(
                                        heights,
                                        SkinProfile.MovementValues.NONE,
                                        SkinProfile.BodyValues.NONE));
        return species.withLook(species.look().withVariants(List.of(tall)));
    }

    /** Checks both numbers that the renderer asks for and the ids that a young inherits. */
    private static void assertShows(
            int setNumber, int colourPlace, String set, String colour, DinoData genome, UUID id) {
        assertEquals(setNumber, HornLook.set(genome, id), "the horn set");
        assertEquals(colourPlace, HornLook.colour(genome, id), "the horn colour");
        assertEquals(new RolledHorns(set, colour), HornLook.shown(genome, id));
    }

    /** The look with these horn picks; null for a part with none. */
    private static LookChoices picks(String set, String colour) {
        return new LookChoices(
                Phenotype.NONE, Optional.ofNullable(set), Optional.ofNullable(colour), List.of());
    }

    private static CloneVariation withHorns(RolledHorns horns) {
        return withLook(Optional.of(horns), false, false, PigmentLook.NONE);
    }

    private static CloneVariation withLook(
            Optional<RolledHorns> horns,
            boolean yellowTips,
            boolean coloursEdited,
            PigmentLook pigment) {
        return new CloneVariation(
                Map.of(),
                1,
                Optional.empty(),
                RiskBehaviour.NONE,
                Map.of(),
                Map.of(),
                horns,
                yellowTips,
                coloursEdited,
                pigment);
    }

    private static DinoData clone(DinoData genome, SpeciesData species, EggOrigin origin) {
        return CloneRoll.roll(
                genome, species, HatchInput.of(SEVEN, origin), RandomSource.create(7));
    }

    private static CompoundTag encode(DinoData genome) {
        return (CompoundTag) DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();
    }

    private static DinoData reloaded(DinoData genome) {
        return DinoData.CODEC.parse(NbtOps.INSTANCE, encode(genome)).getOrThrow();
    }

    /**
     * A genome at 100 %, as a hatch receives it. A pig stands in for the mod's dinosaurs, which a
     * unit test cannot register.
     */
    private static DinoData egg() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.PIG);
        genome.setBasePercentage(100);
        return genome;
    }

    /** {@link SpeciesDataCodecTest#full()} under the entity type id of the horned species. */
    private static SpeciesData triceratops() {
        SpeciesData full = SpeciesDataCodecTest.full();
        return new SpeciesData(
                TRICERATOPS,
                full.clade(),
                full.stats(),
                full.group(),
                full.breeding(),
                full.growth(),
                full.behaviour(),
                full.diet(),
                full.fossil(),
                full.movement(),
                full.look(),
                full.carriedOver(),
                full.body(),
                full.mouth(),
                full.bodyProfile());
    }

    private static Palette.Layer layer(VariantLayer key, Palette palette) {
        return new Palette.Layer(key, List.of(palette), Optional.empty());
    }

    /** The server's check of an edit that sends these rolled values, on a drive at 100 % DNA. */
    private static EditVerdict check(CloneVariation rolled) {
        EntityType<?> base = EntityTypes.HORSE;
        DNAData sample = new DNAData();
        sample.setEntityType(base);
        sample.setDnaPercentage(1);
        BaseSpecies horned =
                new BaseSpecies(
                        true,
                        false,
                        true,
                        List.of(VariantLayer.OWN_SET),
                        List.of(),
                        HornLook.lookLists());
        EditContext context =
                new EditContext(
                        DriveData.EMPTY.withSample(sample).withId(DRIVE),
                        GeneTable.current(),
                        EditGates.DEFAULTS,
                        horned);
        return EditRules.check(DefaultBase.cleanGenome(base).withVariation(rolled), context);
    }
}
