package net.dumbcode.projectnublar.gametest.gene;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SequencerEditState;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/**
 * GameTests of the crest and the size of the Parasaurolophus (D1238), from the DNA of its fossils
 * to the adult, and of a summoned one. Run a test with {@code /test run projectnublar:<name>}: the
 * name is that of its method in lower case.
 */
public final class CrestLookGameTests {
    private static final int MAX_EGGS = 1000;

    private CrestLookGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * DNA from the desert prints the TLW skin with the Tubicen crest, and the animal that hatches
     * has both as an adult. With full DNA the player picks another crest, and that one hatches.
     */
    public static void aParasaurolophusGrowsUpWithTheCrestOfItsFossils(GameTestHelper helper) {
        EntityType<?> type = EntityInit.PARASAUROLOPHUS.get();
        DNAData sample = EditCheckGameTests.fullSample(type);
        sample.setBiomeGroup(BiomeGroup.DESERT);
        DriveData drive = DriveData.EMPTY.withSample(sample).withId(UUID.randomUUID());
        BaseSpecies species = BaseSpecies.of(type, SpeciesRegistry::get);
        EditContext context = EditContext.of(drive, species);
        DinoData clean = DefaultBase.cleanGenome(type);

        Dinosaur wild = adultOf(helper, clean, context);
        helper.assertValueEqual(shapeOf(wild), "tubicen", "the crest of the desert");
        helper.assertValueEqual(wild.skinSet().id(), "tlw", "the skin set of the desert");
        assertSizeAround(helper, wild, 1);

        LookChoices pick =
                new LookChoices(
                        Phenotype.NONE, Optional.of("cyrtocristatus"), Optional.empty(), List.of());
        DinoData wish = clean.withLookChoices(pick);
        helper.assertValueEqual(
                EditRules.check(wish, context, clean), EditVerdict.OK, "the pick of a crest");
        DinoData stored = EditRules.storedGenome(wish, context, clean);
        Dinosaur picked = adultOf(helper, stored, context);
        helper.assertValueEqual(shapeOf(picked), "cyrtocristatus", "the picked crest");
        assertSizeAround(helper, picked, 1.191);
        helper.succeed();
    }

    /**
     * Three animals as {@code /summon} makes them, one with each crest: a load of empty data, and
     * then the spawn set-up. The genome of each names the crest that it shows, so the one with the
     * Cyrtocristatus crest is larger, also after a load, and the young have that crest.
     */
    public static void aSummonedParasaurolophusHasTheSizeAndTheYoungOfItsCrest(
            GameTestHelper helper) {
        for (int id = 0; id < CrestLook.SHAPES.size(); id++) {
            Dinosaur animal = summoned(helper, new UUID(0, id));
            String shape = shapeOf(animal);
            DinoData genome = animal.getDinoData();
            helper.assertValueEqual(genome.crest(), Optional.of(shape), "the crest of the genome");
            double size = shape.equals("cyrtocristatus") ? 1.191 : 1;
            assertSizeIs(helper, animal, size, shape);

            CompoundTag saved = new CompoundTag();
            saved.store("dino_data", DinoData.CODEC, genome);
            Dinosaur loaded = load(helper, UUID.randomUUID(), saved);
            helper.assertValueEqual(shapeOf(loaded), shape, "the crest after a load");
            assertSizeIs(helper, loaded, size, "a loaded " + shape);

            DinoData young =
                    CloneRoll.bredYoung(
                            CrestLook.withShownCrest(genome, animal.getUUID()),
                            CrestLook.withShownCrest(genome, animal.getUUID()),
                            animal.getSpeciesData(),
                            UUID.randomUUID(),
                            helper.getLevel().getRandom());
            helper.assertValueEqual(young.crest(), Optional.of(shape), "the crest of its young");
        }
        helper.succeed();
    }

    private static void assertSizeIs(
            GameTestHelper helper, Dinosaur animal, double size, String what) {
        double ratio = BodyMass.sizeRatio(animal);
        helper.assertTrue(Math.abs(ratio - size) < 1.0E-4, "the size of " + what + " is " + ratio);
    }

    private static Dinosaur summoned(GameTestHelper helper, UUID id) {
        ServerLevel level = helper.getLevel();
        Dinosaur animal = load(helper, id, new CompoundTag());
        animal.finalizeSpawn(
                level,
                level.getCurrentDifficultyAt(animal.blockPosition()),
                EntitySpawnReason.COMMAND,
                null);
        return animal;
    }

    /** Loads an animal from data, in no level. */
    private static Dinosaur load(GameTestHelper helper, UUID id, CompoundTag data) {
        data.store("UUID", UUIDUtil.CODEC, id);
        return (Dinosaur)
                EntityType.loadEntityRecursive(
                        EntityInit.PARASAUROLOPHUS.get(),
                        data,
                        helper.getLevel(),
                        EntitySpawnReason.COMMAND,
                        created -> created);
    }

    /** The size that the animal rolled is at most the variation of a clone from its middle. */
    private static void assertSizeAround(GameTestHelper helper, Dinosaur animal, double middle) {
        double size = animal.getDinoData().variation().sizeFactor();
        double most = middle * NublarConfig.editing().gates().variationPercent() / 100 + 1.0E-9;
        helper.assertTrue(
                Math.abs(size - middle) <= most, "a size of " + size + " around " + middle);
    }

    private static String shapeOf(Dinosaur animal) {
        return CrestLook.shape(animal.getDinoData(), animal.getUUID());
    }

    /** Prints an egg of the genome, hatches it and lets the animal grow up, in no level. */
    private static Dinosaur adultOf(GameTestHelper helper, DinoData stored, EditContext context) {
        EntityType<?> type = stored.getBaseDino();
        SpeciesData data = SpeciesRegistry.get(type);
        DinoData printed =
                SequencerEditState.runStart(
                                stored,
                                type,
                                HiddenColours.NONE,
                                context,
                                helper.getLevel().registryAccess())
                        .genome();
        UUID egg = UUID.randomUUID();
        double rate = EggHatch.rate(data, EggOrigin.LAB);
        for (int i = 0; i < MAX_EGGS && !EggHatch.hatches(egg, rate); i++) {
            egg = UUID.randomUUID();
        }
        EggHatch.Result baby = EggHatch.roll(printed, data, egg, EggOrigin.LAB);
        helper.assertTrue(baby.hatched(), "the egg did not hatch");
        Dinosaur animal = (Dinosaur) type.create(helper.getLevel(), EntitySpawnReason.BREEDING);
        animal.setUUID(baby.babyId());
        animal.prepareHatchling(baby.rolled());
        animal.setGrowthFraction(1);
        helper.assertTrue(animal.isAdult(), "it did not grow up");
        return animal;
    }
}
