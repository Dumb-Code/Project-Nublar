package net.dumbcode.projectnublar.gametest;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * GameTests of the core stat genes (F1.5 Task 6): an animal gets its stats from its genome in
 * {@link GenomeEffects#apply}, once per change. Each test spawns an animal as an egg hatch does,
 * gives it a genome and checks its attributes after its first ticks. Each runs in an empty
 * environment of its own ({@code ModGameTestProvider}, a species test). Run a test with {@code
 * /test run projectnublar:<name>}, where the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code athirtypercentspeededitchangesthemovementspeedattribute}
 *   <li>{@code ahealtheditchangesmaximumhealth}
 *   <li>{@code asecondrebuildwithanunchangedstampwritesnothing}
 *   <li>{@code anuneditedanimalkeepstodaysstatsandsize}
 *   <li>{@code areloadrebuildsonce}
 *   <li>{@code asizeeditscalestheanimal}
 * </ul>
 *
 * {@code areloadrebuildsonce} replaces the species records, so it runs only on the GameTest server
 * ({@link SpeciesRecordSwap}).
 */
public final class GenomeGameTests {
    /** First walkable layer of the herd arena ({@code HerdGameTests.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;

    private static final BlockPos ANIMAL_POS = new BlockPos(12, FLOOR_Y, 12);

    /** Ticks for the first server tick and the stat rebuild to run. */
    private static final int SETTLE_TICKS = 2;

    /** Ticks after a rebuild in which no second one may run. */
    private static final int WATCH_TICKS = 3;

    private static final double TOLERANCE = 1.0E-4D;

    private static final double SPEED_EDIT = 30D;
    private static final double HEALTH_EDIT = 20D;
    private static final double SIZE_EDIT = 20D;

    /** An adult: growth stage 4. */
    private static final int ADULT_STAGE = 4;

    private GenomeGameTests() {
        throw new AssertionError("No GenomeGameTests instances");
    }

    /**
     * A +30 % speed edit makes a Velociraptor's movement speed 1.3 times the base speed, 0.25.
     * Speed is no trade-off cost of any other gene here, so no cost lowers it.
     */
    public static void aThirtyPercentSpeedEditChangesTheMovementSpeedAttribute(
            GameTestHelper helper) {
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::editSpeed);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> checkSpeed(helper, raptor))
                .thenSucceed();
    }

    /**
     * A +20 % health edit makes a Velociraptor's maximum health 1.2 times its species value; a new
     * animal starts at that maximum.
     */
    public static void aHealthEditChangesMaximumHealth(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> genome.setGeneValue(GeneInit.HEALTH.get(), HEALTH_EDIT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double expected = raptor.getSpeciesData().stats().maxHealth() * 1.2;
                            assertNear(
                                    helper, raptor.getMaxHealth(), expected, "the maximum health");
                            assertNear(
                                    helper,
                                    raptor.getHealth(),
                                    expected,
                                    "the new animal's health");
                        })
                .thenSucceed();
    }

    /**
     * A rebuild with the stamp unchanged writes no attribute and keeps the animal's gene factors:
     * no attribute becomes dirty and the factors stay the same object.
     */
    public static void aSecondRebuildWithAnUnchangedStampWritesNothing(GameTestHelper helper) {
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::editSpeed);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            GeneFactors before = raptor.geneFactors();
                            Set<AttributeInstance> dirty =
                                    Set.copyOf(raptor.getAttributes().getAttributesToUpdate());
                            GenomeEffects.apply(raptor);
                            helper.assertTrue(
                                    raptor.geneFactors() == before,
                                    "a rebuild with an equal stamp made new gene factors");
                            helper.assertTrue(
                                    dirty.equals(raptor.getAttributes().getAttributesToUpdate()),
                                    "a rebuild with an equal stamp wrote an attribute");
                            checkSpeed(helper, raptor);
                        })
                .thenSucceed();
    }

    /**
     * An animal with no edit and no donor keeps today's stats and size: its species record's
     * maximum health, attack damage and armour, the base speed 0.25, and its species' adult scale.
     */
    public static void anUneditedAnimalKeepsTodaysStatsAndSize(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur rex = helper.spawn(type, ANIMAL_POS);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(100D);
        rex.setDinoData(genome);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> checkSpeciesStats(helper, rex))
                .thenSucceed();
    }

    /**
     * A data pack reload rebuilds an animal's stats once: after the species records are replaced (a
     * new generation, as a reload makes), the animal has new gene factors on its next tick and
     * keeps them on the ticks after, and its edit still holds. The test puts the loaded records
     * back as {@code HerdGameTests.speciesChangeReachesALivingAnimal} does.
     */
    public static void aReloadRebuildsOnce(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::editSpeed);
        GeneFactors[] seen = new GeneFactors[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            seen[0] = raptor.geneFactors();
                            SpeciesRegistry.replace(loaded);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    raptor.geneFactors() != seen[0],
                                    "the reload did not rebuild the stats");
                            seen[0] = raptor.geneFactors();
                            checkSpeed(helper, raptor);
                        })
                .thenExecuteAfter(
                        WATCH_TICKS,
                        () ->
                                helper.assertTrue(
                                        raptor.geneFactors() == seen[0],
                                        "one reload rebuilt the stats twice"))
                .thenSucceed();
    }

    /**
     * A +20 % size edit makes a Tyrannosaurus 1.2 times its species' adult scale. With the scale
     * attribute on, the {@code SCALE} attribute holds that size.
     */
    public static void aSizeEditScalesTheAnimal(GameTestHelper helper) {
        Dinosaur rex =
                hatch(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        genome -> genome.setGeneValue(GeneInit.SIZE.get(), SIZE_EDIT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double expected =
                                    Dinosaur.scaleFactor(1.2, ADULT_STAGE, rex.adultScaleOffset());
                            assertNear(helper, rex.scaleFactor(), expected, "the size");
                            if (rex.getEntityData().get(Dinosaur.SCALE_MODE)) {
                                assertNear(
                                        helper,
                                        rex.getAttributeBaseValue(Attributes.SCALE),
                                        expected,
                                        "the scale attribute");
                            }
                        })
                .thenSucceed();
    }

    /**
     * Spawns an adult the way {@code IncubatedEggItem} hatches one: a genome of its own species at
     * 100 % with the given edits, set after the spawn. Its first server tick fixes its size mode
     * and rebuilds its stats.
     */
    private static Dinosaur hatch(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Consumer<DinoData> edits) {
        Dinosaur dinosaur = helper.spawn(type, ANIMAL_POS);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(100D);
        edits.accept(genome);
        dinosaur.setDinoData(genome);
        return dinosaur;
    }

    /** The +30 % speed edit. */
    private static void editSpeed(DinoData genome) {
        genome.setGeneValue(GeneInit.SPEED.get(), SPEED_EDIT);
    }

    /** The movement speed of a +30 % speed edit: base and value 0.25 × 1.3. */
    private static void checkSpeed(GameTestHelper helper, Dinosaur animal) {
        double expected = Dinosaur.BASE_MOVEMENT_SPEED * 1.3;
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED),
                expected,
                "the movement speed base");
        assertNear(
                helper,
                animal.getAttributeValue(Attributes.MOVEMENT_SPEED),
                expected,
                "the movement speed");
    }

    /** The stats of the species record and the size at gene 0. */
    private static void checkSpeciesStats(GameTestHelper helper, Dinosaur animal) {
        SpeciesData.Stats stats = animal.getSpeciesData().stats();
        assertNear(helper, animal.getMaxHealth(), stats.maxHealth(), "the maximum health");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.ATTACK_DAMAGE),
                stats.attackDamage(),
                "the attack damage");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.ARMOR),
                stats.defense(),
                "the armour");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED),
                Dinosaur.BASE_MOVEMENT_SPEED,
                "the movement speed");
        assertNear(helper, animal.scaleFactor(), animal.adultScaleOffset(), "the size");
        double scale =
                animal.getEntityData().get(Dinosaur.SCALE_MODE) ? animal.adultScaleOffset() : 1D;
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.SCALE),
                scale,
                "the scale attribute");
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(
                Math.abs(actual - expected) <= TOLERANCE,
                what + " is " + actual + ", expected " + expected);
    }
}
