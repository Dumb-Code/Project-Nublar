package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.HatchInput;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.BodyRoom;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.OneShotAction;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.pathfinder.Path;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the skin sets of a species (F2.4): the size, the movement and the clips of an animal
 * follow its skin set and the model of that set. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The species files need no set for these tests: a test that needs one gives a species the set
 * {@link #SET}, as a data pack does, and puts the loaded records back. So such a test runs only on
 * the GameTest server ({@link SpeciesRecordSwap}), in an environment of its own. The tests of the
 * female Dilophosaurus, of the male Tyrannosaurus and of the sets that the mod has itself read the
 * shipped records.
 */
public final class SkinSetGameTests {
    private static final String SET = "test";

    /** A model of the mod that is not the Velociraptor's, with other clips and other lengths. */
    private static final Identifier BIG_MODEL = Constants.modLoc("tyrannosaurus_rex_male");

    /** The bounds are larger than the model, so that a reader of the wrong number shows. */
    private static final SkinModel MODEL = new SkinModel(BIG_MODEL, 4.14, 13.5, 6);

    /** The model of the Gallimimus, which has a clip for a fright. */
    private static final SkinModel FRIGHT_MODEL =
            new SkinModel(Constants.modLoc("gallimimus"), 3.305, 8, 5);

    private static final BlockPos MIDDLE = GrowthGameTests.MIDDLE;
    private static final double TOLERANCE = GrowthGameTests.TOLERANCE;

    /** The part by which a ground speed may differ. */
    private static final double SPEED_TOLERANCE = 0.05;

    private static final int PAIRS = 100;

    /** The values of the synced one-shot byte: nothing and a fright. */
    private static final int NO_ONE_SHOT = 0;

    private static final int FRIGHT = OneShotAction.STARTLED.id();

    /** The clip of a fright of {@link #FRIGHT_MODEL}. */
    private static final double FRIGHT_SECONDS = 3.7083;

    /** {@link #FRIGHT_SECONDS} in whole ticks, rounded up. */
    private static final int FRIGHT_TICKS = 75;

    /** The death clip of the big model, 0.9583 seconds, and the 8 ticks that a death is longer. */
    private static final int DEATH_TICKS = 28;

    private SkinSetGameTests() {
        throw new AssertionError("No SkinSetGameTests instances");
    }

    // The sets of the mod.

    /**
     * The six species with more than one look: the fossils of these biomes give it, each sex has
     * its own layers there, and each of those that takes a colour has one to hatch in.
     */
    public static void eachBetaSetIsListedWithItsRowsForBothSexes(GameTestHelper helper) {
        assertSets(helper, EntityInit.TYRANNOSAURUS_REX.get(), "", Set.of(), 0, 0);
        assertSets(
                helper,
                EntityInit.VELOCIRAPTOR.get(),
                "sorna",
                Set.of(BiomeGroup.BADLANDS, BiomeGroup.HILLS, BiomeGroup.CAVES),
                10,
                12);
        assertSets(
                helper,
                EntityInit.DILOPHOSAURUS.get(),
                "jptg",
                Set.of(BiomeGroup.BADLANDS),
                14,
                14);
        assertSets(
                helper,
                EntityInit.TRICERATOPS.get(),
                "sorna",
                Set.of(BiomeGroup.BADLANDS, BiomeGroup.FOREST, BiomeGroup.TAIGA, BiomeGroup.HILLS),
                28,
                27);
        assertSets(
                helper,
                EntityInit.BRACHIOSAURUS.get(),
                "sorna",
                Set.of(BiomeGroup.DESERT, BiomeGroup.FOREST, BiomeGroup.HILLS),
                8,
                8);
        assertSets(
                helper,
                EntityInit.GALLIMIMUS.get(),
                "jw",
                Set.of(BiomeGroup.BADLANDS, BiomeGroup.CAVES),
                8,
                10);
        EntityType<? extends Dinosaur> crested = EntityInit.PARASAUROLOPHUS.get();
        assertSetIds(helper, crested, List.of(SkinSets.BASE, "tlw", "jp3", "jw"));
        assertSet(helper, crested, "tlw", Set.of(BiomeGroup.PLAINS, BiomeGroup.DESERT), 15, 13);
        assertSet(
                helper,
                crested,
                "jp3",
                Set.of(BiomeGroup.FOREST, BiomeGroup.SWAMP, BiomeGroup.TAIGA),
                14,
                14);
        assertSet(helper, crested, "jw", Set.of(BiomeGroup.BADLANDS, BiomeGroup.CAVES), 11, 11);
        helper.succeed();
    }

    /**
     * Checks the sets that the server loaded for a species with one set beside the base set.
     *
     * @param second the id of that set; empty for none
     */
    private static void assertSets(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            String second,
            Set<BiomeGroup> biomes,
            int femaleRows,
            int maleRows) {
        if (second.isEmpty()) {
            assertSetIds(helper, type, List.of(SkinSets.BASE));
            return;
        }
        assertSetIds(helper, type, List.of(SkinSets.BASE, second));
        assertSet(helper, type, second, biomes, femaleRows, maleRows);
    }

    private static void assertSetIds(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, List<String> expected) {
        List<String> ids =
                SkinSets.of(SpeciesRegistry.get(type)).stream().map(SkinSet::id).toList();
        helper.assertValueEqual(ids, expected, "sets of " + EntityType.getKey(type));
    }

    /**
     * Checks one set that the server loaded for a species.
     *
     * @param setId the id of the set
     * @param biomes its biome groups
     * @param femaleRows how many layers its female has
     * @param maleRows how many layers its male has
     */
    private static void assertSet(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            String setId,
            Set<BiomeGroup> biomes,
            int femaleRows,
            int maleRows) {
        SpeciesData species = SpeciesRegistry.get(type);
        Identifier id = EntityType.getKey(type);
        SkinSet set = SkinSets.resolve(SkinSets.of(species), setId);
        helper.assertValueEqual(
                Set.copyOf(set.biomeGroups()), biomes, "the biomes of " + id + " " + setId);
        for (Gender sex : Gender.values()) {
            String what = id + " " + setId + " " + sex;
            List<SpeciesLayers.Layer> rows = SpeciesLayers.of(id, setId, sex);
            helper.assertValueEqual(
                    rows.size(),
                    sex == Gender.MALE ? maleRows : femaleRows,
                    "the layers of " + what);
            for (SpeciesLayers.Layer row : rows) {
                VariantLayer key = new VariantLayer(setId, row.name());
                boolean hasColours =
                        species.look().palettes().stream()
                                .anyMatch(entry -> entry.key().equals(key) && entry.isFor(sex));
                helper.assertValueEqual(
                        hasColours,
                        row.kind() != SpeciesLayers.Kind.DETAIL,
                        "colours for " + row.name() + " of " + what);
            }
        }
    }

    /** The Sorna Velociraptor has a longer head, and is as tall as every Velociraptor. */
    public static void aSornaVelociraptorHasItsOwnModelFiles(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur nublar = spawn(helper, type, SkinSets.BASE);
        Dinosaur sorna = spawn(helper, type, "sorna");

        helper.assertValueEqual(
                nublar.drawnModel(), Constants.modLoc("velociraptor"), "the Nublar model");
        helper.assertValueEqual(
                sorna.drawnModel(), Constants.modLoc("velociraptor_sorna"), "the Sorna model");
        assertNear(helper, BodyMass.heightBlocks(sorna), 2.1, "the height");
        assertNear(helper, 3.515 * sorna.scaleFactor(), 2.1, "the drawn height");
        nublar.discard();
        sorna.discard();
        helper.succeed();
    }

    /** Only the Sorna male has quills on his head. */
    public static void theMaleSornaSetHasTheQuillRowAndTheFemaleHasNot(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        List<SkinSet> sets = SkinSets.of(SpeciesRegistry.get(type));
        LookRows.Fitted rows = new SpeciesLayers.OfSpecies(EntityType.getKey(type));
        VariantLayer quills = new VariantLayer("sorna", "quills");

        helper.assertTrue(
                LookRows.defaultOrder(rows, sets, "sorna", Gender.MALE).contains(quills),
                "a Sorna male has no quills");
        helper.assertFalse(
                LookRows.available(rows, sets, "sorna", Gender.FEMALE).contains(quills),
                "a Sorna female can have quills");
        helper.assertFalse(
                LookRows.defaultOrder(rows, sets, SkinSets.BASE, Gender.MALE).contains(quills),
                "a Nublar male has quills");
        helper.succeed();
    }

    /**
     * Each body with its own crest or the other one, with head quills or none. The Sequencer takes
     * all eight for a male on a drive that has all of the DNA and a hatch of each set.
     */
    public static void eachOfTheEightMaleRaptorLooksPassesTheLayerCheck(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        List<SkinSet> sets = SkinSets.of(SpeciesRegistry.get(type));
        LookRows.Fitted rows = new SpeciesLayers.OfSpecies(EntityType.getKey(type));
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1);
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample)
                        .withId(new UUID(27, 1))
                        .withHatch(type)
                        .withHatch(type, "sorna");
        EditContext context = EditContext.of(drive, BaseSpecies.of(type, SpeciesRegistry::get));
        VariantLayer quills = new VariantLayer("sorna", "quills");
        for (String body : List.of(SkinSets.BASE, "sorna")) {
            String other = body.equals(SkinSets.BASE) ? "sorna" : SkinSets.BASE;
            for (boolean hasOtherCrest : new boolean[] {false, true}) {
                for (boolean hasQuills : new boolean[] {false, true}) {
                    List<VariantLayer> order =
                            new ArrayList<>(LookRows.defaultOrder(rows, sets, body, Gender.MALE));
                    order.remove(quills);
                    if (hasQuills) {
                        order.add(quills);
                    }
                    if (hasOtherCrest) {
                        order.add(new VariantLayer(other, "crest"));
                    }
                    helper.assertValueEqual(
                            EditRules.check(maleRaptor(type, body, order), context),
                            EditVerdict.OK,
                            "the body '%s', the other crest %s, quills %s"
                                    .formatted(body, hasOtherCrest, hasQuills));
                }
            }
            // The body paints its own crest, so there is no layer of it for this body.
            helper.assertValueEqual(
                    EditRules.check(
                            maleRaptor(type, body, List.of(new VariantLayer(body, "crest"))),
                            context),
                    EditVerdict.PHENOTYPE_LAYER_INVALID,
                    "the own crest on the body '" + body + "'");
        }
        helper.succeed();
    }

    private static DinoData maleRaptor(EntityType<?> type, String body, List<VariantLayer> order) {
        DinoData wish = new DinoData();
        wish.setBaseDino(type);
        wish.setBasePercentage(100);
        LayerPicks picks = new LayerPicks(Map.of(BaseSpecies.BASE_LAYER, body), order);
        Phenotype look = new Phenotype(Optional.of(body), Optional.empty(), Optional.of(picks));
        return wish.withGenderChoice(GenderChoice.MALE, true)
                .withLookChoices(
                        new LookChoices(look, Optional.empty(), Optional.empty(), List.of()));
    }

    // Size.

    /**
     * What the server has of an animal of a set of 2.31 blocks, in a species of 2.1. The shadow and
     * the culling box of a client follow from the last two values.
     */
    public static void aSetWithElevenTenthsOfTheHeightIsElevenTenthsAsTallWithScaleModeOnAndOff(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        TestSet set = new TestSet(helper, type, Optional.empty(), height(2.31));
        try {
            for (boolean isScaleModeOn : new boolean[] {true, false}) {
                String mode =
                        isScaleModeOn ? " with the scale mode on" : " with the scale mode off";
                Dinosaur plain = spawn(helper, type, SkinSets.BASE, isScaleModeOn);
                Dinosaur tall = spawn(helper, type, SET, isScaleModeOn);

                assertNear(helper, BodyMass.heightBlocks(plain), 2.1, "the base height" + mode);
                assertNear(helper, BodyMass.heightBlocks(tall), 2.31, "the height in use" + mode);
                assertNear(
                        helper,
                        tall.getBbHeight() / plain.getBbHeight(),
                        1.1,
                        "the height of the box" + mode);
                assertNear(
                        helper,
                        tall.getBbWidth() / plain.getBbWidth(),
                        1.1,
                        "the width of the box" + mode);
                assertNear(helper, BodyMass.sizeRatio(tall), 1.1, "the size ratio" + mode);
                assertNear(
                        helper,
                        tall.getAttributeBaseValue(Attributes.SCALE),
                        isScaleModeOn ? 1.1 : 1.0,
                        "the scale attribute" + mode);
                assertNear(
                        helper,
                        BodyMass.currentKg(tall) / BodyMass.currentKg(plain),
                        1.331,
                        "the mass" + mode);
                assertNear(
                        helper,
                        tall.getScale() * tall.getAgeScale(),
                        1.1,
                        "what vanilla scales the shadow by" + mode);
                assertNear(helper, tall.scaleFactor(), 0.66, "the scale of the model" + mode);
                plain.discard();
                tall.discard();
            }
        } finally {
            set.restore();
        }
        helper.succeed();
    }

    /**
     * An animal grown with a set that a data pack no longer has: it goes back to the size and speed
     * of its species in the next growth pass. Its genome keeps the id, also through a save, so it
     * wears the set again when the data pack is back.
     */
    public static void anAnimalWithADroppedIdHasTheSpeciesProfileAndKeepsItsId(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SkinProfile.Overrides values =
                new SkinProfile.Overrides(
                        height(2.31).growth(),
                        speeds(Optional.of(4.0), Optional.empty()),
                        SkinProfile.BodyValues.NONE);
        TestSet set = new TestSet(helper, type, Optional.of(MODEL), values);
        CompoundTag saved;
        try {
            Dinosaur grown = spawn(helper, type, SET);
            assertNear(helper, BodyMass.heightBlocks(grown), 2.31, "the height with the set");
            assertNear(helper, speedOf(grown), 0.30133, "the movement attribute with the set");
            saved = GrowthGameTests.save(helper, grown);
            grown.discard();
        } finally {
            set.restore();
        }
        Dinosaur loaded = GrowthGameTests.load(helper, type, saved);
        SpeciesData species = SpeciesRegistry.get(type);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS + GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    loaded.skinSet().id(), SkinSets.BASE, "the set that it wears");
                            helper.assertValueEqual(
                                    loaded.skinProfile(),
                                    new SkinProfile(
                                            species.growth(),
                                            species.movement(),
                                            species.bodyProfile()),
                                    "its profile");
                            helper.assertValueEqual(
                                    loaded.drawnModel(),
                                    Constants.modLoc("velociraptor"),
                                    "its model");
                            assertNear(helper, BodyMass.heightBlocks(loaded), 2.1, "its height");
                            assertNear(helper, loaded.bodyBox().height(), 2.1, "its box");
                            assertNear(helper, speedOf(loaded), 0.223473, "its movement attribute");
                            Dinosaur again =
                                    GrowthGameTests.load(
                                            helper, type, GrowthGameTests.save(helper, loaded));
                            for (Dinosaur animal : List.of(loaded, again)) {
                                helper.assertValueEqual(
                                        variantOf(animal),
                                        Optional.of(SET),
                                        "the id that it keeps");
                            }
                            again.discard();
                            loaded.discard();
                        })
                .thenSucceed();
    }

    /**
     * One hundred clones of each sex, each pair from one seed, so that both sexes roll the same
     * sizes. The file of the species says how much larger the female is.
     */
    public static void aFemaleDilophosaurusIsTenPercentTallerThanAMale(GameTestHelper helper) {
        double male = meanHeight(helper, GenderChoice.MALE);
        double female = meanHeight(helper, GenderChoice.FEMALE);

        GrowthGameTests.assertNear(
                helper, female / male, 1.1, 0.01, "the female's height against the male's");
        helper.succeed();
    }

    private static double meanHeight(GameTestHelper helper, GenderChoice sex) {
        EntityType<? extends Dinosaur> type = EntityInit.DILOPHOSAURUS.get();
        DinoData genome = DefaultBase.cleanGenome(type).withGenderChoice(sex, true);
        double sum = 0;
        for (int i = 0; i < PAIRS; i++) {
            DinoData rolled =
                    CloneRoll.roll(
                            genome,
                            SpeciesRegistry.get(type),
                            HatchInput.of(new UUID(0, i), EggOrigin.LAB),
                            RandomSource.create(i));
            Dinosaur animal = GrowthGameTests.create(helper, type);
            animal.prepareSpawn(rolled, 1);
            helper.assertValueEqual(
                    animal.isMale(), sex == GenderChoice.MALE, "a male from the pick " + sex);
            sum += BodyMass.heightBlocks(animal);
        }
        return sum / PAIRS;
    }

    /**
     * The male's model is 4.140 blocks high and the female's 4.029. Each has its own scale, so both
     * stand 4 blocks high.
     */
    public static void aMaleTyrannosaurusIsAsTallAsItsSpecies(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        DinoData genome = DefaultBase.cleanGenome(type);
        Dinosaur male = place(helper, type, genome.withVariation(ofSex(Gender.MALE)));
        Dinosaur female = place(helper, type, genome.withVariation(ofSex(Gender.FEMALE)));

        helper.assertValueEqual(male.drawnModel(), BIG_MODEL, "the model of the male");
        helper.assertValueEqual(
                female.drawnModel(),
                Constants.modLoc("tyrannosaurus_rex"),
                "the model of the female");
        assertNear(helper, 4.140 * male.scaleFactor(), 4.0, "the drawn height of the male");
        GrowthGameTests.assertNear(
                helper, 4.029 * female.scaleFactor(), 4.0, 0.03, "the drawn height of the female");
        male.discard();
        female.discard();
        helper.succeed();
    }

    /** Rolled values with a sex and no other change. */
    private static CloneVariation ofSex(Gender sex) {
        return new CloneVariation(
                Map.of(), 1, Optional.of(sex), RiskBehaviour.NONE, Map.of(), Map.of());
    }

    /**
     * A server owner gives the Velociraptor an adult height of 3.15 blocks in place of 2.1. An
     * adult keeps its size ratio and its box then, and a new one has the same. Both models stay as
     * high as the box: that of the species and that of the Sorna set.
     */
    public static void anotherBaseHeightLeavesBothRaptorsInTheirHitbox(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        GrowthGameTests.RecordChange record = new GrowthGameTests.RecordChange(helper, type);
        Dinosaur nublar = spawn(helper, type, SkinSets.BASE, true);
        Dinosaur sorna = spawn(helper, type, "sorna", true);
        record.setBaseHeight(3.15);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS + GrowthGameTests.SETTLE_TICKS,
                        record.lastStep(() -> {
                            Dinosaur newNublar = spawn(helper, type, SkinSets.BASE, true);
                            Dinosaur newSorna = spawn(helper, type, "sorna", true);
                            assertFitsItsBox(helper, nublar, 3.502, "the Nublar raptor");
                            assertFitsItsBox(helper, newNublar, 3.502, "a new Nublar raptor");
                            assertFitsItsBox(helper, sorna, 3.515, "the Sorna raptor");
                            assertFitsItsBox(helper, newSorna, 3.515, "a new Sorna raptor");
                            List.of(nublar, sorna, newNublar, newSorna).forEach(Dinosaur::discard);
                        }))
                .thenSucceed();
    }

    /** The model of a raptor, this high at scale 1, is as high as its box of 2.1 blocks. */
    private static void assertFitsItsBox(
            GameTestHelper helper, Dinosaur raptor, double modelHeight, String who) {
        assertNear(helper, BodyMass.heightBlocks(raptor), 3.15, "the height in use of " + who);
        assertNear(helper, raptor.bodyBox().height(), 2.1, "the box of " + who);
        GrowthGameTests.assertNear(
                helper, modelHeight * raptor.scaleFactor(), 2.1, 0.01, "the model of " + who);
    }

    /**
     * A growing animal stops under a roof that is lower than its body. The body is as high as the
     * model that it draws, not as the bounds of its culling, so an animal with a model of its set
     * needs the height of its species. The model here of the Dilophosaurus is 3 blocks high.
     */
    public static void aSetWithItsOwnModelNeedsTheRoomOfThatModel(GameTestHelper helper) {
        SkinModel low = new SkinModel(BIG_MODEL, 3, 8, 6);
        Map<EntityType<? extends Dinosaur>, SkinModel> models =
                Map.of(EntityInit.VELOCIRAPTOR.get(), MODEL, EntityInit.DILOPHOSAURUS.get(), low);
        Map<EntityType<? extends Dinosaur>, Double> heights =
                Map.of(EntityInit.VELOCIRAPTOR.get(), 2.1, EntityInit.DILOPHOSAURUS.get(), 3.01);
        models.forEach((type, model) -> {
            TestSet set = new TestSet(helper, type, Optional.of(model), SkinProfile.Overrides.NONE);
            try {
                Dinosaur animal = spawn(helper, type, SET, true);
                EntityDimensions room = BodyRoom.standingBox(animal, 1);
                assertNear(helper, room.height(), heights.get(type), "the room of " + type);
                animal.discard();
            } finally {
                set.restore();
            }
        });
        helper.succeed();
    }

    // Movement.

    /** The set runs 5 blocks per second, the species 7.5; both walk at 2.2. */
    public static void aSetWithItsOwnRunSpeedRunsAtIt(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SkinProfile.Overrides slower =
                new SkinProfile.Overrides(
                        SkinProfile.GrowthValues.NONE,
                        speeds(Optional.empty(), Optional.of(5.0)),
                        SkinProfile.BodyValues.NONE);
        TestSet set = new TestSet(helper, type, Optional.empty(), slower);
        Run ofTheSet = new Run(helper, type, SET, 6);
        Run ofTheSpecies = new Run(helper, type, SkinSets.BASE, 18);
        List<Run> runs = List.of(ofTheSet, ofTheSpecies);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, set.step(() -> runs.forEach(Run::start)))
                .thenWaitUntil(() -> {
                    runs.forEach(Run::measure);
                    runs.forEach(Run::assertDone);
                })
                .thenExecute(
                        set.lastStep(() -> {
                            ofTheSet.assertSpeed(0.25);
                            ofTheSpecies.assertSpeed(0.375);
                            runs.forEach(run -> run.animal.discard());
                        }))
                .thenSucceed();
    }

    /**
     * The set turns 5 degrees per tick, and 12 at hatch; the species 10 and 20. The animal of a
     * client has no species record and takes the rates from what the server sends.
     */
    public static void aSetWithItsOwnTurnRateTurnsAtItOnBothSides(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SkinProfile.Overrides values =
                new SkinProfile.Overrides(
                        SkinProfile.GrowthValues.NONE,
                        new SkinProfile.MovementValues(
                                Optional.empty(),
                                Optional.empty(),
                                Optional.of(5.0),
                                Optional.of(12.0)),
                        SkinProfile.BodyValues.NONE);
        TestSet set = new TestSet(helper, type, Optional.empty(), values);
        Dinosaur adult = spawn(helper, type, SET);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        set.lastStep(() -> {
                            Dinosaur hatchling = place(helper, type, genomeOf(type, SET), 0);
                            Dinosaur plain = spawn(helper, type, SkinSets.BASE);
                            assertNear(helper, adult.maxTurnDegrees(), 5, "an adult's rate");
                            assertNear(helper, hatchling.maxTurnDegrees(), 12, "a hatchling's");
                            assertNear(helper, plain.maxTurnDegrees(), 10, "the base set's");
                            assertNear(helper, topTurn(adult), 5, "the turn of its walk");
                            assertNear(helper, topTurn(hatchling), 12, "that of a hatchling");
                            assertTurnsOnAClient(helper, adult, 5);
                            assertTurnsOnAClient(helper, hatchling, 12);
                            List.of(adult, hatchling, plain).forEach(Dinosaur::discard);
                        }))
                .thenSucceed();
    }

    private static void assertTurnsOnAClient(
            GameTestHelper helper, Dinosaur animal, double degrees) {
        onAClient(
                helper,
                animal,
                copy -> assertNear(helper, copy.maxTurnDegrees(), degrees, "on a client"));
    }

    /** Returns the most degrees that the walk of an animal turns it in a tick. */
    private static double topTurn(Dinosaur animal) {
        return Math.toDegrees(animal.ownMoveControl().limits().topRate());
    }

    // Clips.

    /**
     * A creeper comes near a Triceratops, whose own file has no clip for a fright. The file of the
     * model of its set has one, and the fright lasts as long as that clip.
     */
    public static void aOneShotOnTheServerLastsAsLongAsTheClipOfTheModel(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        TestSet set =
                new TestSet(helper, type, Optional.of(FRIGHT_MODEL), SkinProfile.Overrides.NONE);
        Dinosaur animal = placeAt(helper, type, genomeOf(type, SET), MIDDLE.west(4), 1);
        long[] start = new long[1];
        helper.startSequence()
                // The first look at the neighbours finds nobody, so the creeper then comes near.
                .thenIdle(20)
                .thenExecute(
                        set.step(() -> {
                            // With a file that nobody can read, a fright has a length too.
                            helper.assertValueEqual(
                                    DinoAnimationLengths.clipSeconds(
                                            animal.drawnModel(), "startled"),
                                    FRIGHT_SECONDS,
                                    "the length of the clip");
                            LivingEntity creeper =
                                    helper.spawnWithNoFreeWill(EntityTypes.CREEPER, MIDDLE);
                            BrainUtil.setMemory(
                                    animal,
                                    MemoryModuleType.NEAREST_LIVING_ENTITIES,
                                    List.of(creeper));
                        }))
                .thenWaitUntil(() -> assertOneShot(helper, animal, FRIGHT))
                .thenExecute(() -> start[0] = helper.getTick())
                .thenWaitUntil(() -> assertOneShot(helper, animal, NO_ONE_SHOT))
                .thenExecute(
                        set.lastStep(() -> {
                            GrowthGameTests.assertNear(
                                    helper,
                                    helper.getTick() - start[0],
                                    FRIGHT_TICKS,
                                    1,
                                    "the ticks of the fright");
                            animal.discard();
                        }))
                .thenSucceed();
    }

    private static void assertOneShot(GameTestHelper helper, Dinosaur animal, int expected) {
        helper.assertValueEqual(
                (int) animal.getEntityData().get(Dinosaur.ONE_SHOT),
                expected,
                "the one-shot of the animal with the model " + animal.drawnModel());
    }

    /**
     * The Velociraptor's file has a clip for a fright, and the file of the big model has none. A
     * creeper comes near an animal of each: only the one with the clip shows a fright. Then the
     * other one dies, and its body falls for the ticks of its own file: 28, not 43.
     */
    public static void aSetWithItsOwnModelPlaysOnlyTheClipsOfItsFile(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        TestSet set = new TestSet(helper, type, Optional.of(MODEL), SkinProfile.Overrides.NONE);
        Dinosaur big = placeAt(helper, type, genomeOf(type, SET), MIDDLE.west(4), 1);
        Dinosaur plain = placeAt(helper, type, genomeOf(type, SkinSets.BASE), MIDDLE.east(4), 1);
        long[] death = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        set.step(() -> {
                            helper.assertValueEqual(big.drawnModel(), BIG_MODEL, "the model");
                            onAClient(
                                    helper,
                                    big,
                                    copy -> {
                                        helper.assertValueEqual(
                                                copy.drawnModel(),
                                                BIG_MODEL,
                                                "the model on a client");
                                        assertNear(
                                                helper,
                                                4.14 * copy.scaleFactor(),
                                                2.1,
                                                "the drawn height");
                                        assertNear(
                                                helper,
                                                copy.modelBounds().height(),
                                                6,
                                                "the bounds");
                                    });
                        }))
                // The first look at the neighbours finds nobody, so the creeper then comes near.
                .thenIdle(20)
                .thenExecute(
                        set.step(() -> {
                            LivingEntity creeper =
                                    helper.spawnWithNoFreeWill(EntityTypes.CREEPER, MIDDLE);
                            for (Dinosaur animal : List.of(big, plain)) {
                                BrainUtil.setMemory(
                                        animal,
                                        MemoryModuleType.NEAREST_LIVING_ENTITIES,
                                        List.of(creeper));
                            }
                        }))
                .thenExecuteFor(20, set.step(() -> assertOneShot(helper, big, NO_ONE_SHOT)))
                .thenExecute(
                        set.step(() -> {
                            assertOneShot(helper, plain, FRIGHT);
                            death[0] = helper.getTick();
                            big.kill(helper.getLevel());
                        }))
                .thenWaitUntil(() -> helper.assertTrue(big.isRemoved(), "the body still falls"))
                .thenExecute(
                        set.lastStep(() -> {
                            GrowthGameTests.assertNear(
                                    helper,
                                    helper.getTick() - death[0],
                                    DEATH_TICKS,
                                    1,
                                    "the ticks of the fall");
                            plain.discard();
                        }))
                .thenSucceed();
    }

    /**
     * An animal gets up for as long as its model plays the clip for it: 7 seconds for the Sorna
     * Brachiosaurus, after a blend of 10 ticks. The two Velociraptors have no such clip and take 69
     * ticks. The animals come one after the other, so that none of them hunts.
     */
    public static void anAnimalGetsUpForAsLongAsTheClipOfItsModel(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        thenOneGetsUp(helper, sequence, EntityInit.BRACHIOSAURUS.get(), "sorna", 150);
        thenOneGetsUp(helper, sequence, EntityInit.VELOCIRAPTOR.get(), "sorna", 69);
        thenOneGetsUp(helper, sequence, EntityInit.VELOCIRAPTOR.get(), SkinSets.BASE, 69);
        sequence.thenSucceed();
    }

    /** An adult begins to get up, as at the end of a rest, and is up after some ticks. */
    private static void thenOneGetsUp(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            String setId,
            int ticks) {
        Dinosaur[] animal = new Dinosaur[1];
        long[] start = new long[1];
        sequence.thenExecute(() -> animal[0] = spawn(helper, type, setId))
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            BrainUtil.setMemory(
                                    animal[0], MemoryModuleTypeInit.GETTING_UP.get(), true);
                            animal[0].setNoAi(false);
                        })
                .thenWaitUntil(() -> helper.assertTrue(animal[0].isRising(), "it does not get up"))
                .thenExecute(() -> start[0] = helper.getTick())
                .thenWaitUntil(() -> helper.assertFalse(animal[0].isRising(), "it still gets up"))
                .thenExecute(() -> {
                    GrowthGameTests.assertNear(
                            helper,
                            helper.getTick() - start[0],
                            ticks,
                            2,
                            "the ticks in which " + animal[0].drawnModel() + " gets up");
                    animal[0].discard();
                });
    }

    // Set-up.

    /** The genome of a species alone, with a Variant pick. */
    private static DinoData genomeOf(EntityType<?> type, String setId) {
        DinoData genome = DefaultBase.cleanGenome(type);
        if (setId.equals(SkinSets.BASE)) {
            return genome;
        }
        Phenotype pick = new Phenotype(Optional.of(setId), Optional.empty(), Optional.empty());
        return genome.withLookChoices(
                new LookChoices(pick, Optional.empty(), Optional.empty(), List.of()));
    }

    private static Optional<String> variantOf(Dinosaur animal) {
        return animal.getDinoData().lookChoices().phenotype().variant();
    }

    /** An adult of a skin set with no AI, in the middle of the arena. */
    private static Dinosaur spawn(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, String setId) {
        return place(helper, type, genomeOf(type, setId));
    }

    /** {@link #spawn} in one of the two size modes; the config value changes in this tick only. */
    private static Dinosaur spawn(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            String setId,
            boolean isScaleModeOn) {
        boolean before = NublarConfig.useScaleAttribute();
        NublarConfig.USE_SCALE_ATTRIBUTE.set(isScaleModeOn);
        try {
            return spawn(helper, type, setId);
        } finally {
            NublarConfig.USE_SCALE_ATTRIBUTE.set(before);
        }
    }

    private static Dinosaur place(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, DinoData genome) {
        return place(helper, type, genome, 1);
    }

    private static Dinosaur place(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            DinoData genome,
            double fraction) {
        return placeAt(helper, type, genome, MIDDLE, fraction);
    }

    private static Dinosaur placeAt(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            DinoData genome,
            BlockPos pos,
            double fraction) {
        return GrowthGameTests.place(
                helper, GrowthGameTests.create(helper, type), pos, genome, fraction);
    }

    /** Sizes a set: its base height, with the range of the species. */
    private static SkinProfile.Overrides height(double blocks) {
        return new SkinProfile.Overrides(
                new SkinProfile.GrowthValues(
                        Optional.of(blocks), Optional.empty(), Optional.empty()),
                SkinProfile.MovementValues.NONE,
                SkinProfile.BodyValues.NONE);
    }

    /** The two speeds of a set, in blocks per second. */
    private static SkinProfile.MovementValues speeds(Optional<Double> walk, Optional<Double> run) {
        return new SkinProfile.MovementValues(walk, run, Optional.empty(), Optional.empty());
    }

    private static double speedOf(Dinosaur animal) {
        return animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
    }

    /**
     * Shows a check what a client has of an animal: its synced values, the species data and the
     * nights that the world skipped. The server sends each of them, the nights to a player who
     * joins; without them a client takes an adult that an earlier test let sleep for a young one.
     */
    private static void onAClient(
            GameTestHelper helper, Dinosaur original, Consumer<Dinosaur> check) {
        var before = List.copyOf(SpeciesRegistry.projections().values());
        try {
            SpeciesRegistry.acceptProjections(List.of(projectionOf(original.getType())));
            MinecraftServer server = helper.getLevel().getServer();
            GrowthClock.acceptSynced(GrowthClock.get(server).skippedTicks());
            var level = new ClientSideLevel(helper.getLevel());
            Dinosaur copy = (Dinosaur) original.getType().create(level, EntitySpawnReason.LOAD);
            var synced = original.getEntityData().getNonDefaultValues();
            helper.assertTrue(copy != null && synced != null, "no copy on a client");
            copy.getEntityData().assignValues(synced);
            check.accept(copy);
        } finally {
            GrowthClock.clearSynced();
            SpeciesRegistry.clearProjections();
            SpeciesRegistry.acceptProjections(before);
        }
    }

    /** What the server sends of a species; this package may not name the network classes. */
    private static SpeciesProjection projectionOf(EntityType<?> type) {
        SpeciesData species = SpeciesRegistry.get(type);
        return new SpeciesProjection(
                EntityType.getKey(type),
                (float) species.growth().baseHeightBlocks(),
                species.fossil().period(),
                List.of(),
                species.look().eggModel(),
                species.look().eggTint(),
                species.breeding().labHatchSuccess(),
                species.growth().growthDays(),
                (float) species.movement().turnRateDegPerTick(),
                (float) species.movement().hatchlingTurnRateDegPerTick(),
                (float) species.bodyProfile().adultMassKg(),
                SkinData.of(species));
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        GrowthGameTests.assertNear(helper, actual, expected, TOLERANCE, what);
    }

    /**
     * The skin set {@link #SET} of one species, for one test. The loaded records go back on every
     * exit: after the last step, when a step fails, and one tick before the time limit.
     */
    private static final class TestSet {
        private final Map<EntityType<?>, SpeciesData> loaded;

        TestSet(
                GameTestHelper helper,
                EntityType<?> type,
                Optional<SkinModel> model,
                SkinProfile.Overrides values) {
            SpeciesRecordSwap.require(helper);
            this.loaded = SpeciesRegistry.records();
            helper.runBeforeTestEnd(this::restore);
            SpeciesData.Variant set =
                    new SpeciesData.Variant(SET, SET, List.of(), model, 1, values);
            SpeciesData species = this.loaded.get(type);
            SpeciesData changed = species.withLook(species.look().withVariants(List.of(set)));
            SpeciesRegistry.replace(SpeciesRecordSwap.withRecord(this.loaded, type, changed));
        }

        Runnable step(Runnable step) {
            return SpeciesRecordSwap.restoringSpecies(this.loaded, step);
        }

        Runnable lastStep(Runnable step) {
            return () -> {
                try {
                    step.run();
                } finally {
                    this.restore();
                }
            };
        }

        void restore() {
            SpeciesRegistry.replace(this.loaded);
        }
    }

    /**
     * An adult that runs east along a lane of the track, as at an attack target. Its speed counts
     * from the end of the start-up.
     */
    private static final class Run {
        private static final int START_X = 3;
        private static final int WAY_BLOCKS = 30;
        private static final double START_UP_BLOCKS = 7;
        private static final double MEASURED_BLOCKS = 20;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos start;
        private double fromX = Double.NaN;
        private int fromTick;
        private double blocksPerTick = Double.NaN;

        Run(GameTestHelper helper, EntityType<? extends Dinosaur> type, String setId, int lane) {
            this.helper = helper;
            this.start = new BlockPos(START_X, LandPathGameTests.FLOOR_Y, lane);
            this.animal = placeAt(helper, type, genomeOf(type, setId), this.start, 1);
            this.animal.setYRot(-90F);
            this.animal.setNoAi(false);
            this.animal.removeFreeWill();
        }

        void start() {
            BlockPos goal = this.start.east(WAY_BLOCKS);
            Path path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.helper.assertTrue(path.canReach(), "no way across the flat ground");
            WalkScenes.letSprintAfterPrey(this.helper, this.animal, goal);
            this.animal.getNavigation().moveTo(path, this.animal.runModifier());
        }

        void measure() {
            double x = LandPathGameTests.relative(this.helper, this.animal).x - START_X;
            if (Double.isNaN(this.fromX)) {
                if (x >= START_UP_BLOCKS) {
                    this.fromX = x;
                    this.fromTick = this.animal.tickCount;
                }
            } else if (Double.isNaN(this.blocksPerTick) && x >= this.fromX + MEASURED_BLOCKS) {
                this.blocksPerTick = (x - this.fromX) / (this.animal.tickCount - this.fromTick);
            }
        }

        void assertDone() {
            this.helper.assertFalse(Double.isNaN(this.blocksPerTick), this.animal + " still runs");
        }

        void assertSpeed(double expected) {
            GrowthGameTests.assertNear(
                    this.helper,
                    this.blocksPerTick,
                    expected,
                    expected * SPEED_TOLERANCE,
                    "the blocks per tick of the set " + variantOf(this.animal));
        }
    }
}
