package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the natural heal (F1.5b Task 15, D922): a hurt animal that is left alone heals 1
 * health point each interval of its species ({@link GenomeEffects#regenIntervalTicks}), and the
 * health regen gene changes the interval. The Gallimimus gets a test record with a rate of 20
 * ticks, so no test waits for a real rate, and the Triceratops a test record with no rate. Run a
 * test with {@code /test run projectnublar:<name>}:
 *
 * <ul>
 *   <li>{@code aregengenehealssooner}
 *   <li>{@code ananimalwithnoaistillheals}
 * </ul>
 *
 * <p>Both of these tests replace the static species records, so they run only on the GameTest
 * server ({@link SpeciesRecordSwap}), each in an environment of its own, and they put the loaded
 * records back on every exit: after the last step, when the set-up or a step fails, and one tick
 * before the time limit. {@code runBeforeTestEnd} alone would miss an early success.
 *
 * <p>The other tests here hold the health at a spawn, at a load, after a new species record and
 * after a kill before the first tick. Those that replace the records follow the same rule.
 */
public final class HealingGameTests {
    /** The test record's rate: ticks for 1 health point. */
    private static final int TEST_RATE_TICKS = 20;

    /** The health regen edit of the faster animal: an interval of 20 ÷ 1.25 = 16 ticks. */
    private static final double REGEN_EDIT = 25D;

    private static final double FASTER_FACTOR = 1.25D;

    /** The health that each animal loses in the hurt tick: more than any test heals back. */
    private static final float HURT_POINTS = 10F;

    /** Ticks from the hurt to the check of {@link #aRegenGeneHealsSooner}. */
    private static final int WATCH_TICKS = 70;

    /** The heals in {@link #WATCH_TICKS}: at ticks 20, 40 and 60 after the hurt. */
    private static final int PLAIN_HEALS = 3;

    /** The heals in {@link #WATCH_TICKS} with +25 %: at ticks 16, 32, 48 and 64. */
    private static final int FASTER_HEALS = 4;

    /** Ticks from the hurt to the check of {@link #anAnimalWithNoAiStillHeals}: one heal, at 20. */
    private static final int NO_AI_WATCH_TICKS = 30;

    /** A genome of its own species only. */
    private static final double FULL_SHARE = 100D;

    /** First walkable layer of the herd arena ({@code WalkScenes.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;

    private static final BlockPos PLAIN_POS = new BlockPos(6, FLOOR_Y, 12);

    private static final BlockPos FASTER_POS = new BlockPos(12, FLOOR_Y, 12);

    private static final BlockPos NO_RATE_POS = new BlockPos(18, FLOOR_Y, 12);

    // Health at a spawn, a load and a new record.

    /** Ticks for a new animal's first server tick, which applies its species stats, to have run. */
    private static final int SPECIES_SETTLE_TICKS = 2;

    private static final double HEALTH_TOLERANCE = 1.0E-4D;

    /** The species tests' one animal: the middle of the arena. */
    static final BlockPos SPECIES_POS = new BlockPos(12, FLOOR_Y, 12);

    /** speciesChangeReachesALivingAnimal: the Velociraptor's first new {@code max_health}. */
    private static final double RAISED_MAX_HEALTH = 60D;

    /** speciesChangeReachesALivingAnimal: its second, below the animal's health. */
    private static final double LOWERED_MAX_HEALTH = 20D;

    /** The {@code max_health} of {@code SpeciesData.FALLBACK}. */
    private static final double FALLBACK_MAX_HEALTH = 200D;

    /** loadedDinosaurKeepsItsSavedHealth: the saved health, below the Velociraptor's 35. */
    private static final float SAVED_HEALTH = 10F;

    /** loadedDinosaurKeepsItsSavedHealth: the saved stamina, above the Velociraptor's energy. */
    private static final float SAVED_STAMINA = 300F;

    /** loadedDinosaurKeepsItsSavedHealth: the saved stamina of the starving animal. */
    private static final float STARVING_STAMINA = 100F;

    /** loadedDinosaurKeepsItsSavedHealth: the saved thirst of the starving animal, in percent. */
    private static final float STARVING_THIRST_PERCENT = 50F;

    static final float WHOLE_PERCENT = 100F;

    /** loadedDinosaurKeepsItsSavedHealth: a health above 20, vanilla's default maximum. */
    private static final float GIVEN_HEALTH = 30F;

    /** loadedDinosaurKeepsItsSavedHealth: a health above the Velociraptor's maximum, 35. */
    private static final float OVER_MAX_HEALTH = 500F;

    /** loadedDinosaurKeepsItsSavedHealth: the shipped Velociraptor file's {@code max_health}. */
    private static final double VELOCIRAPTOR_MAX_HEALTH = 35D;

    /**
     * A filled bar is at least this share of its maximum when the test checks it, in any world. A
     * forced new day takes one hunger and one thirst tick, and a time that falls due in the test's
     * few ticks one more. A bar that was not filled stays at 0.
     */
    static final float FILLED_FRACTION = 0.3F;

    /** The save key of a dinosaur's stamina bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String STAMINA_BAR_KEY = "stamina_bar";

    /** The save key of a dinosaur's hunger bar ({@code Dinosaur.addAdditionalSaveData}). */
    static final String HUNGER_BAR_KEY = "hunger_bar";

    /** The save keys of a dinosaur's thirst bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String THIRST_BAR_KEY = "thirst_bar";

    private static final BlockPos SAVED_HEALTH_POS = new BlockPos(8, FLOOR_Y, 12);

    private static final BlockPos NO_SAVED_HEALTH_POS = new BlockPos(16, FLOOR_Y, 12);

    private static final BlockPos GIVEN_HEALTH_POS = new BlockPos(8, FLOOR_Y, 6);

    private static final BlockPos OVER_MAX_HEALTH_POS = new BlockPos(16, FLOOR_Y, 6);

    private static final BlockPos STARVING_POS = new BlockPos(12, FLOOR_Y, 18);

    private HealingGameTests() {
        throw new AssertionError("No HealingGameTests instances");
    }

    /**
     * Three animals are hurt in one tick. 70 ticks later the Gallimimus of the test rate has gained
     * 3 points (at ticks 20, 40 and 60), the one with health regen +25 % 4 points (at ticks 16, 32,
     * 48 and 64), and the Triceratops, whose test record has no rate, none.
     */
    public static void aRegenGeneHealsSooner(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        try {
            SpeciesRegistry.replace(testRecords(loaded));
            EntityType<? extends Dinosaur> gallimimus = EntityInit.GALLIMIMUS.get();
            Dinosaur plain = spawn(helper, gallimimus, PLAIN_POS, genome -> {});
            Dinosaur faster = spawn(helper, gallimimus, FASTER_POS, HealingGameTests::editRegen);
            Dinosaur noRate =
                    spawn(helper, EntityInit.TRICERATOPS.get(), NO_RATE_POS, genome -> {});
            List<Dinosaur> animals = List.of(plain, faster, noRate);
            float[] hurtHealth = new float[animals.size()];
            helper.startSequence()
                    .thenExecuteAfter(
                            GenomeGameTests.SETTLE_TICKS,
                            restoringOnFailure(
                                    loaded,
                                    () -> {
                                        checkFactors(helper, plain, faster);
                                        hurt(helper, animals, hurtHealth);
                                    }))
                    .thenExecuteAfter(
                            WATCH_TICKS,
                            restoringAfter(
                                    loaded,
                                    () -> {
                                        checkGain(helper, plain, hurtHealth[0], PLAIN_HEALS);
                                        checkGain(helper, faster, hurtHealth[1], FASTER_HEALS);
                                        checkGain(helper, noRate, hurtHealth[2], 0);
                                    }))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /**
     * An animal with no AI heals too: the heal runs in the entity tick, not in the AI step that
     * vanilla skips for such a mob. 30 ticks after the hurt it has gained 1 point, at tick 20.
     */
    public static void anAnimalWithNoAiStillHeals(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        try {
            SpeciesRegistry.replace(testRecords(loaded));
            Dinosaur still = spawn(helper, EntityInit.GALLIMIMUS.get(), PLAIN_POS, genome -> {});
            still.setNoAi(true);
            List<Dinosaur> animals = List.of(still);
            float[] hurtHealth = new float[1];
            helper.startSequence()
                    .thenExecuteAfter(
                            GenomeGameTests.SETTLE_TICKS,
                            restoringOnFailure(loaded, () -> hurt(helper, animals, hurtHealth)))
                    .thenExecuteAfter(
                            NO_AI_WATCH_TICKS,
                            restoringAfter(
                                    loaded,
                                    () -> {
                                        helper.assertTrue(still.isNoAi(), "the animal has AI");
                                        checkGain(helper, still, hurtHealth[0], 1);
                                    }))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /** The loaded records with the Gallimimus at the test rate and the Triceratops with no rate. */
    private static Map<EntityType<?>, SpeciesData> testRecords(
            Map<EntityType<?>, SpeciesData> loaded) {
        Map<EntityType<?>, SpeciesData> records = new HashMap<>(loaded);
        EntityType<?> gallimimus = EntityInit.GALLIMIMUS.get();
        EntityType<?> triceratops = EntityInit.TRICERATOPS.get();
        records.put(
                gallimimus,
                withRate(SpeciesRegistry.get(gallimimus), Optional.of(TEST_RATE_TICKS)));
        records.put(triceratops, withRate(SpeciesRegistry.get(triceratops), Optional.empty()));
        return records;
    }

    /** {@code record} with another {@code stats.health_regen_ticks_per_half_heart}. */
    static SpeciesData withRate(SpeciesData record, Optional<Integer> ticks) {
        SpeciesData.Stats stats = record.stats();
        return new SpeciesData(
                record.entityType(),
                record.clade(),
                new SpeciesData.Stats(
                        stats.maxHealth(),
                        ticks,
                        stats.attackDamage(),
                        stats.defense(),
                        stats.speed(),
                        stats.energy(),
                        stats.hunger(),
                        stats.thirst(),
                        stats.drinkSecondsToFull(),
                        stats.stayAfterDrinkTicks(),
                        stats.stayAfterMealTicks()),
                record.group(),
                record.breeding(),
                record.growth(),
                record.behaviour(),
                record.diet(),
                record.fossil(),
                record.movement(),
                record.look(),
                record.carriedOver(),
                record.body(),
                record.mouth(),
                record.bodyProfile());
    }

    /**
     * Spawns an adult with its own species at 100 % and the given edits, at {@code pos}, as {@code
     * GenomeGameTests.hatch} does at its one place. Its first server tick rebuilds its stats and
     * gives it full health.
     */
    private static Dinosaur spawn(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            Consumer<DinoData> edits) {
        Dinosaur dinosaur = helper.spawn(type, pos);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(FULL_SHARE);
        edits.accept(genome);
        dinosaur.setDinoData(genome);
        return dinosaur;
    }

    /** The +25 % health regen edit. */
    private static void editRegen(DinoData genome) {
        genome.setGeneValue(GeneInit.HEALTH_REGEN.get(), REGEN_EDIT);
    }

    /** The genes give the factors that the test counts on: 1 for the plain animal, 1.25. */
    private static void checkFactors(GameTestHelper helper, Dinosaur plain, Dinosaur faster) {
        GenomeGameTests.assertNear(
                helper,
                plain.geneFactors().factor(GeneInit.HEALTH_REGEN.get()),
                1,
                "the plain health regen factor");
        GenomeGameTests.assertNear(
                helper,
                faster.geneFactors().factor(GeneInit.HEALTH_REGEN.get()),
                FASTER_FACTOR,
                "the faster health regen factor");
    }

    /** Takes {@link #HURT_POINTS} from each animal, all in this tick, and keeps the health left. */
    private static void hurt(GameTestHelper helper, List<Dinosaur> animals, float[] hurtHealth) {
        for (int i = 0; i < animals.size(); i++) {
            Dinosaur animal = animals.get(i);
            helper.assertTrue(
                    animal.getHealth() == animal.getMaxHealth(),
                    animal.getType() + " is not at full health before the hurt");
            animal.setHealth(animal.getMaxHealth() - HURT_POINTS);
            hurtHealth[i] = animal.getHealth();
        }
    }

    /** The animal lives and has gained {@code heals} points since the hurt. */
    private static void checkGain(
            GameTestHelper helper, Dinosaur animal, float hurtHealth, int heals) {
        helper.assertTrue(animal.isAlive(), animal.getType() + " died");
        GenomeGameTests.assertNear(
                helper,
                animal.getHealth() - hurtHealth,
                heals,
                "the health that " + animal.getType() + " gained");
    }

    /** Runs a step; when it fails, the loaded records go back first. */
    private static Runnable restoringOnFailure(
            Map<EntityType<?>, SpeciesData> loaded, Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
                SpeciesRegistry.replace(loaded);
                throw e;
            }
        };
    }

    /** Runs the last step, and puts the loaded records back whether it passes or fails. */
    private static Runnable restoringAfter(Map<EntityType<?>, SpeciesData> loaded, Runnable step) {
        return () -> {
            try {
                step.run();
            } finally {
                SpeciesRegistry.replace(loaded);
            }
        };
    }

    // Health at a spawn, a load and a new record.

    /**
     * A dinosaur spawned through its entity type alone, as {@code /summon} does, takes the stats of
     * its species file on its first server tick and starts at full health (engineering backlog
     * M0.B00 "Species data"). The expected maximum health is the {@code max_health} of each shipped
     * species file. The test reads the loaded records, so it runs in an environment of its own,
     * apart from the tests that replace them.
     */
    public static void summonedDinosaurTakesSpeciesStats(GameTestHelper helper) {
        List<ExpectedMaxHealth> expected =
                List.of(
                        new ExpectedMaxHealth(EntityInit.TYRANNOSAURUS_REX.get(), 155D),
                        new ExpectedMaxHealth(EntityInit.VELOCIRAPTOR.get(), 35D),
                        new ExpectedMaxHealth(EntityInit.DILOPHOSAURUS.get(), 40D),
                        new ExpectedMaxHealth(EntityInit.GALLIMIMUS.get(), 40D),
                        new ExpectedMaxHealth(EntityInit.TRICERATOPS.get(), 140D),
                        new ExpectedMaxHealth(EntityInit.BRACHIOSAURUS.get(), 300D),
                        new ExpectedMaxHealth(EntityInit.PARASAUROLOPHUS.get(), 100D));
        List<Dinosaur> animals = new ArrayList<>(expected.size());
        for (int i = 0; i < expected.size(); i++) {
            // Three rows of up to three, 8 blocks apart in the 24 x 24 arena.
            BlockPos pos = new BlockPos(4 + 8 * (i % 3), FLOOR_Y, 4 + 8 * (i / 3));
            animals.add(helper.spawn(expected.get(i).type(), pos));
        }

        helper.startSequence()
                .thenExecuteAfter(
                        SPECIES_SETTLE_TICKS,
                        () -> {
                            for (int i = 0; i < expected.size(); i++) {
                                Dinosaur animal = animals.get(i);
                                String name = EntityType.getKey(animal.getType()).getPath();
                                GrowthGameTests.assertNear(
                                        helper,
                                        animal.getMaxHealth(),
                                        expected.get(i).maxHealth(),
                                        HEALTH_TOLERANCE,
                                        "the " + name + "'s max health");
                                GrowthGameTests.assertNear(
                                        helper,
                                        animal.getHealth(),
                                        animal.getMaxHealth(),
                                        HEALTH_TOLERANCE,
                                        "the new " + name + "'s health");
                            }
                        })
                .thenSucceed();
    }

    /**
     * A dinosaur spawned from an item that carries entity data (a spawn egg: every 26.2 spawn egg
     * has {@code ENTITY_DATA}) starts at full health. Vanilla saves the fresh animal, merges the
     * item's data in and loads the result, so the animal is loaded with the default health 20; its
     * first tick must still raise it to the species maximum. The item is a plain stick with the
     * component, which spawns through the same {@code EntityType.spawn} call as {@code
     * SpawnEggItem} and has no look and no sex of its own ({@link SpawnEggGameTests}).
     */
    public static void spawnEggDinosaurStartsAtFullHealth(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        ItemStack egg = new ItemStack(Items.STICK);
        egg.set(DataComponents.ENTITY_DATA, TypedEntityData.of(type, new CompoundTag()));
        Dinosaur animal =
                type.spawn(
                        helper.getLevel(),
                        egg,
                        null,
                        helper.absolutePos(SPECIES_POS),
                        EntitySpawnReason.SPAWN_ITEM_USE,
                        false,
                        false);
        helper.assertTrue(animal != null, "the item spawned no Velociraptor");

        helper.startSequence()
                .thenExecuteAfter(
                        SPECIES_SETTLE_TICKS,
                        () ->
                                GrowthGameTests.assertNear(
                                        helper,
                                        animal.getHealth(),
                                        animal.getMaxHealth(),
                                        HEALTH_TOLERANCE,
                                        "the spawn-egg animal's health"))
                .thenSucceed();
    }

    /**
     * A dinosaur loaded from saved data with {@code Health} 10 keeps that health, and its saved
     * stamina 300 is cut to the species' {@code energy}, the new maximum; its hunger and thirst,
     * which the data does not hold, start full. One loaded without a saved health starts at full
     * health. A health of 30, above vanilla's default maximum of 20, stays 30; a health of 500
     * becomes the Velociraptor's maximum, 35. A starving animal whose data holds every bar keeps
     * them, its hunger at 0 too. All go through the vanilla load path ({@code
     * EntityType.loadEntityRecursive}), as a chunk load or {@code /summon} with data does.
     */
    public static void loadedDinosaurKeepsItsSavedHealth(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        CompoundTag saved = new CompoundTag();
        saved.putFloat(LivingEntity.TAG_HEALTH, SAVED_HEALTH);
        saved.putFloat(STAMINA_BAR_KEY, SAVED_STAMINA);
        Dinosaur loaded = WalkScenes.loadDinosaur(helper, type, saved, SAVED_HEALTH_POS);
        Dinosaur unsaved =
                WalkScenes.loadDinosaur(helper, type, new CompoundTag(), NO_SAVED_HEALTH_POS);
        Dinosaur given =
                WalkScenes.loadDinosaur(helper, type, healthOnly(GIVEN_HEALTH), GIVEN_HEALTH_POS);
        Dinosaur overMax =
                WalkScenes.loadDinosaur(
                        helper, type, healthOnly(OVER_MAX_HEALTH), OVER_MAX_HEALTH_POS);
        Dinosaur starving = loadStarving(helper, type);
        double energy = SpeciesRegistry.get(type).stats().energy();

        helper.startSequence()
                .thenExecuteAfter(
                        SPECIES_SETTLE_TICKS,
                        () -> {
                            GrowthGameTests.assertNear(
                                    helper,
                                    loaded.getHealth(),
                                    SAVED_HEALTH,
                                    HEALTH_TOLERANCE,
                                    "the loaded animal's health");
                            GrowthGameTests.assertNear(
                                    helper,
                                    DinoNeedsUtils.getCurrentStamina(loaded),
                                    energy,
                                    HEALTH_TOLERANCE,
                                    "the loaded animal's stamina");
                            checkFilled(helper, loaded, "the loaded animal");
                            GrowthGameTests.assertNear(
                                    helper,
                                    unsaved.getHealth(),
                                    unsaved.getMaxHealth(),
                                    HEALTH_TOLERANCE,
                                    "the health of an animal loaded without one");
                            GrowthGameTests.assertNear(
                                    helper,
                                    given.getHealth(),
                                    GIVEN_HEALTH,
                                    HEALTH_TOLERANCE,
                                    "the health given above vanilla's default maximum");
                            // The file's value, not getMaxHealth(): a wrong maximum must fail here.
                            GrowthGameTests.assertNear(
                                    helper,
                                    overMax.getHealth(),
                                    VELOCIRAPTOR_MAX_HEALTH,
                                    HEALTH_TOLERANCE,
                                    "the health given above the species maximum");
                            checkKeepsItsBars(helper, starving);
                        })
                .thenSucceed();
    }

    /** loadedDinosaurKeepsItsSavedHealth: loads an animal whose data holds each bar. */
    private static Dinosaur loadStarving(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        CompoundTag data = healthOnly(SAVED_HEALTH);
        data.putFloat(HUNGER_BAR_KEY, 0F);
        data.putFloat(THIRST_BAR_KEY, STARVING_THIRST_PERCENT);
        data.putFloat(STAMINA_BAR_KEY, STARVING_STAMINA);
        return WalkScenes.loadDinosaur(helper, type, data, STARVING_POS);
    }

    /** loadedDinosaurKeepsItsSavedHealth: the bars in the data of the starving animal stay low. */
    private static void checkKeepsItsBars(GameTestHelper helper, Dinosaur starving) {
        helper.assertTrue(
                DinoNeedsUtils.getCurrentHunger(starving) == 0F,
                "the saved hunger of 0 was filled");
        helper.assertTrue(
                DinoNeedsUtils.getCurrentThirst(starving)
                        <= STARVING_THIRST_PERCENT
                                / WHOLE_PERCENT
                                * DinoNeedsUtils.getMaxThirst(starving),
                "the saved thirst was filled");
    }

    /** Saved data that holds only a health. */
    private static CompoundTag healthOnly(float health) {
        CompoundTag data = new CompoundTag();
        data.putFloat(LivingEntity.TAG_HEALTH, health);
        return data;
    }

    /** The hunger and thirst bars, which the animal's data did not hold, were filled. */
    private static void checkFilled(GameTestHelper helper, Dinosaur animal, String who) {
        float hunger = DinoNeedsUtils.getCurrentHunger(animal);
        float thirst = DinoNeedsUtils.getCurrentThirst(animal);
        helper.assertTrue(
                hunger >= DinoNeedsUtils.getMaxHunger(animal) * FILLED_FRACTION,
                who + "'s hunger is not full: " + hunger);
        helper.assertTrue(
                thirst >= DinoNeedsUtils.getMaxThirst(animal) * FILLED_FRACTION,
                who + "'s thirst is not full: " + thirst);
    }

    /**
     * A dinosaur killed before its first server tick stays dead. One is loaded from data that holds
     * {@code Health} 10, as {@code /summon} with {@code {Health:10f}} loads it ({@link
     * WalkScenes#loadDinosaur}); the other is made as {@code /summon} without data makes it ({@link
     * WalkScenes#summon}), a fresh spawn that its first tick sets to full health. Both are killed
     * as {@code /kill} kills them, in the tick they were made in. Their first tick must not set a
     * health: after it, each is not alive and has health 0.
     */
    public static void killedBeforeItsFirstTickStaysDead(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur loaded =
                WalkScenes.loadDinosaur(helper, type, healthOnly(SAVED_HEALTH), SAVED_HEALTH_POS);
        Dinosaur summoned = WalkScenes.summon(helper, type, NO_SAVED_HEALTH_POS);
        loaded.kill(helper.getLevel());
        summoned.kill(helper.getLevel());

        helper.startSequence()
                .thenExecuteAfter(
                        SPECIES_SETTLE_TICKS,
                        () -> {
                            checkStaysDead(helper, loaded, "the loaded Velociraptor");
                            checkStaysDead(helper, summoned, "the summoned Velociraptor");
                        })
                .thenSucceed();
    }

    /** killedBeforeItsFirstTickStaysDead: the animal is not alive and has health 0. */
    private static void checkStaysDead(GameTestHelper helper, Dinosaur animal, String who) {
        helper.assertFalse(animal.isAlive(), who + " killed before its first tick is alive");
        helper.assertTrue(
                animal.getHealth() == 0F,
                who + " killed before its first tick has health " + animal.getHealth());
    }

    /**
     * A new species record reaches a living animal in its next growth pass, as after a data pack
     * reload: a Velociraptor's maximum health follows its record up to {@link #RAISED_MAX_HEALTH},
     * then down to {@link #LOWERED_MAX_HEALTH}, its health is cut to the new maximum, and it lives.
     * The test replaces the static species records, so it runs in an environment of its own, and it
     * puts the loaded records back on every exit: after the last step, when the set-up or a step
     * fails ({@link SpeciesRecordSwap#restoringSpecies}), and one tick before the time limit.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link SpeciesRecordSwap}).
     */
    public static void speciesChangeReachesALivingAnimal(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        try {
            Dinosaur raptor = helper.spawn(type, SPECIES_POS);
            SpeciesData record = SpeciesRegistry.get(type);
            Map<EntityType<?>, SpeciesData> raised =
                    SpeciesRecordSwap.withRecord(
                            loaded, type, withMaxHealth(record, RAISED_MAX_HEALTH));
            Map<EntityType<?>, SpeciesData> lowered =
                    SpeciesRecordSwap.withRecord(
                            loaded, type, withMaxHealth(record, LOWERED_MAX_HEALTH));
            helper.startSequence()
                    .thenExecuteAfter(
                            SPECIES_SETTLE_TICKS,
                            SpeciesRecordSwap.restoringSpecies(
                                    loaded, () -> SpeciesRegistry.replace(raised)))
                    .thenExecuteAfter(
                            GrowthCurve.PASS_TICKS,
                            SpeciesRecordSwap.restoringSpecies(
                                    loaded, () -> checkRaisedThenLower(helper, raptor, lowered)))
                    .thenExecuteAfter(
                            GrowthCurve.PASS_TICKS,
                            SpeciesRecordSwap.restoringSpecies(
                                    loaded, () -> checkLoweredThenRestore(helper, raptor, loaded)))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /** speciesChangeReachesALivingAnimal: the raise reached the animal; the record goes down. */
    private static void checkRaisedThenLower(
            GameTestHelper helper, Dinosaur raptor, Map<EntityType<?>, SpeciesData> lowered) {
        GrowthGameTests.assertNear(
                helper,
                raptor.getMaxHealth(),
                RAISED_MAX_HEALTH,
                HEALTH_TOLERANCE,
                "the max health after the raise");
        SpeciesRegistry.replace(lowered);
    }

    /** speciesChangeReachesALivingAnimal: the cut reached the animal, which lives; restore. */
    private static void checkLoweredThenRestore(
            GameTestHelper helper, Dinosaur raptor, Map<EntityType<?>, SpeciesData> loaded) {
        GrowthGameTests.assertNear(
                helper,
                raptor.getMaxHealth(),
                LOWERED_MAX_HEALTH,
                HEALTH_TOLERANCE,
                "the max health after the cut");
        GrowthGameTests.assertNear(
                helper,
                raptor.getHealth(),
                LOWERED_MAX_HEALTH,
                HEALTH_TOLERANCE,
                "the health after the cut");
        helper.assertTrue(raptor.isAlive(), "the Velociraptor died when its max health went down");
        SpeciesRegistry.replace(loaded);
    }

    /**
     * A dinosaur whose species has no record lives on the fallback record: with the Velociraptor
     * record left out, a new Velociraptor is alive after its first ticks with the fallback's
     * maximum health, 200. The test replaces the static species records and puts them back as
     * {@link #speciesChangeReachesALivingAnimal} does.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link SpeciesRecordSwap}).
     */
    public static void aSpeciesWithNoRecordUsesTheFallback(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        try {
            Map<EntityType<?>, SpeciesData> withoutRaptor = new HashMap<>(loaded);
            withoutRaptor.remove(type);
            SpeciesRegistry.replace(withoutRaptor);
            Dinosaur raptor = helper.spawn(type, SPECIES_POS);
            helper.startSequence()
                    .thenExecuteAfter(
                            SPECIES_SETTLE_TICKS,
                            SpeciesRecordSwap.restoringSpecies(
                                    loaded, () -> checkFallbackThenRestore(helper, raptor, loaded)))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /** aSpeciesWithNoRecordUsesTheFallback: the animal lives on the fallback; restore. */
    private static void checkFallbackThenRestore(
            GameTestHelper helper, Dinosaur raptor, Map<EntityType<?>, SpeciesData> loaded) {
        helper.assertTrue(raptor.isAlive(), "the Velociraptor without a record died");
        GrowthGameTests.assertNear(
                helper,
                raptor.getMaxHealth(),
                FALLBACK_MAX_HEALTH,
                HEALTH_TOLERANCE,
                "the max health without a record");
        SpeciesRegistry.replace(loaded);
    }

    /**
     * Wheat is in the diet of a Triceratops, but it has no food value: the owner keeps it, and the
     * hurt animal stays as it is. An apple heals the animal and is used up.
     */
    public static void wheatDoesNothingForAHurtTameAnimal(GameTestHelper helper) {
        Dinosaur animal =
                GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), SPECIES_POS, 1);
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        animal.tame(owner);
        helper.startSequence()
                .thenExecuteAfter(
                        SPECIES_SETTLE_TICKS,
                        () -> {
                            float hurt = animal.getMaxHealth() - HURT_POINTS;
                            animal.setHealth(hurt);
                            helper.assertValueEqual(
                                    fedWith(owner, animal, Items.WHEAT), 0, "the wheat used");
                            helper.assertValueEqual(
                                    animal.getHealth(), hurt, "the health after wheat");
                            helper.assertValueEqual(
                                    fedWith(owner, animal, Items.APPLE), 1, "the apples used");
                            helper.assertTrue(animal.getHealth() > hurt, "the apple heals nothing");
                        })
                .thenSucceed();
    }

    /** Uses an item on an animal, and returns how many of the item that took. */
    private static int fedWith(Player player, Dinosaur animal, Item item) {
        ItemStack stack = new ItemStack(item, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
        return 2 - stack.getCount();
    }

    /** {@code data} with its {@code stats.max_health} set to {@code maxHealth}. */
    static SpeciesData withMaxHealth(SpeciesData data, double maxHealth) {
        SpeciesData.Stats stats = data.stats();
        SpeciesData.Stats changed =
                new SpeciesData.Stats(
                        maxHealth,
                        stats.healthRegenTicksPerHalfHeart(),
                        stats.attackDamage(),
                        stats.defense(),
                        stats.speed(),
                        stats.energy(),
                        stats.hunger(),
                        stats.thirst(),
                        stats.drinkSecondsToFull(),
                        stats.stayAfterDrinkTicks(),
                        stats.stayAfterMealTicks());
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                changed,
                data.group(),
                data.breeding(),
                data.growth(),
                data.behaviour(),
                data.diet(),
                data.fossil(),
                data.movement(),
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }

    /**
     * summonedDinosaurTakesSpeciesStats: one species and the {@code max_health} of its shipped
     * file.
     *
     * @param type the species' entity type
     * @param maxHealth the expected maximum health
     */
    private record ExpectedMaxHealth(EntityType<? extends Dinosaur> type, double maxHealth) {}
}
