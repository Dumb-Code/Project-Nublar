package net.dumbcode.projectnublar.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;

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
 * <p>Both tests replace the static species records, so they run only on the GameTest server ({@link
 * SpeciesRecordSwap}), each in an environment of its own, and they put the loaded records back on
 * every exit: after the last step, when the set-up or a step fails, and one tick before the time
 * limit. {@code runBeforeTestEnd} alone would miss an early success.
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

    /** First walkable layer of the herd arena ({@code HerdGameTests.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;

    private static final BlockPos PLAIN_POS = new BlockPos(6, FLOOR_Y, 12);

    private static final BlockPos FASTER_POS = new BlockPos(12, FLOOR_Y, 12);

    private static final BlockPos NO_RATE_POS = new BlockPos(18, FLOOR_Y, 12);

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
    private static SpeciesData withRate(SpeciesData record, Optional<Integer> ticks) {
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
}
