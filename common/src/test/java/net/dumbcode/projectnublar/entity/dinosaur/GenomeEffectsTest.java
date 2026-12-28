package net.dumbcode.projectnublar.entity.dinosaur;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EffectStamp;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link GenomeEffects}: a stat's effective value, and the rules that take each gene from its
 * factor to the value that its reader uses (F1.5 Tasks 6 and 7).
 */
class GenomeEffectsTest {
    private static final double TOLERANCE = 1e-9;

    /** The jump numbers of D575: 1.25 blocks, 5 per gene fraction, at most 4 blocks. */
    private static final GenomeEffects.JumpRule D575 = new GenomeEffects.JumpRule(1.25, 5, 4);

    /** Vanilla's jump strength ({@code Attributes.JUMP_STRENGTH}) and the peak it gives. */
    private static final double VANILLA_JUMP_STRENGTH = 0.42;

    private static final double VANILLA_JUMP_PEAK = 1.2522;

    /** A peak is a sum of whole ticks of motion: within one small tick step of its target. */
    private static final double PEAK_TOLERANCE = 0.003;

    private static final int IMMUNE_AT = 100;

    /** Vanilla's safe fall distance, {@code Attributes.SAFE_FALL_DISTANCE}'s default. */
    private static final double VANILLA_SAFE_FALL = 3;

    /** Game ticks in one minute. */
    private static final double TICKS_PER_MINUTE = 1200;

    private static final Genes.Gene SPEED = gene("speed");
    private static final GeneData BEE = new GeneData(Map.of(SPEED, 30.0), Map.of());

    /**
     * Each number gene and the value it reaches in F1.5, as the task plan's table and Task 6 list
     * them. A gene with "value only" has no reader yet; its factor is ready for the package named.
     */
    private static final Map<String, String> TARGETS =
            Map.ofEntries(
                    entry("health", "MAX_HEALTH (Task 6)"),
                    entry("strength", "ATTACK_DAMAGE (Task 6)"),
                    entry("defense", "ARMOR (Task 6)"),
                    entry("speed", "MOVEMENT_SPEED (Task 6)"),
                    entry("size", "the adult height (GrowthPass), BodyFit and Dominance"),
                    entry("health_regen", "the natural heal interval (F1.5b Task 15)"),
                    entry("stomach_capacity", "the hunger fall per day"),
                    entry("eat_rate", "value only: F2.4 (the bite time)"),
                    entry("thirst", "the thirst fall per day"),
                    entry("energy", "the stamina maximum"),
                    entry("aggression", "the aggression attribute and Dominance"),
                    entry("intelligence", "the intelligence attribute"),
                    entry("social", "value only: F2.10 (the size of a group)"),
                    entry("tamability", "the trust threshold"),
                    entry("nocturnal", "value only: F2.0, F2.4"),
                    entry("stress_tolerance", "value only: F2.0, F2.4"),
                    entry("fertility", "the fertility attribute; F2.5 reads it for the clutch"),
                    entry("gestation_time", "value only: F2.5"),
                    entry("immunity", "the immunity attribute and the Poison time"),
                    entry("underwater_capacity", "the oxygen bonus"),
                    entry("heat_resistance", "the fire and lava damage"),
                    entry("jump", "the jump strength"),
                    entry("agility", "value only: F2.0, F2.1 (the turn rate)"));

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void keepTheLoadedAnimals() {
        this.loadedBefore = GeneTable.loaded().animals();
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void effectiveValueIsBaseTimesGeneTimesGrowthTimesVariation() {
        assertEquals(35 * 1.2 * 0.5 * 1.05, GenomeEffects.effective(35, 20, 0.5, 1.05), TOLERANCE);
        assertEquals(0.25 * 0.7, GenomeEffects.effective(0.25, -30, 1, 1), TOLERANCE);
    }

    @Test
    void aGeneOfZeroKeepsTheSpeciesBase() {
        assertEquals(155, GenomeEffects.effective(155, 0, 1, 1), TOLERANCE);
    }

    @Test
    void theTrustThresholdNeverFallsBelowAQuarterOfTheBase() {
        assertEquals(1000, GenomeEffects.trustThreshold(1000, 1), TOLERANCE);
        assertEquals(1000 / 1.25, GenomeEffects.trustThreshold(1000, 1.25), TOLERANCE);
        assertEquals(250, GenomeEffects.trustThreshold(1000, 5), TOLERANCE);
        // A tamability loss raises it: Hoglin DNA makes an animal harder to tame.
        assertEquals(4000, GenomeEffects.trustThreshold(1000, 0.25), TOLERANCE);
        assertEquals(Double.POSITIVE_INFINITY, GenomeEffects.trustThreshold(1000, 0), TOLERANCE);
    }

    @Test
    void aGroupSizeIsRoundedAndAtLeastOne() {
        assertEquals(20, GenomeEffects.groupCapacity(20, 1));
        assertEquals(30, GenomeEffects.groupCapacity(20, 1.5));
        assertEquals(8, GenomeEffects.groupCapacity(6, 1.25));
        assertEquals(1, GenomeEffects.groupCapacity(6, 0.1));
        assertEquals(1, GenomeEffects.groupCapacity(6, 0));
        // Not -1: the rounded number has more bits than an int.
        assertEquals(Integer.MAX_VALUE, GenomeEffects.groupCapacity(6, 1.0E300));
    }

    @Test
    void heatResistanceCutsDamageByItsPercentAndNeverBelowZero() {
        assertEquals(4, GenomeEffects.fireDamage(4, 1), TOLERANCE);
        assertEquals(2, GenomeEffects.fireDamage(4, 1.5), TOLERANCE);
        assertEquals(4 * 0.45, GenomeEffects.fireDamage(4, 1.55), 1e-6);
        assertEquals(0, GenomeEffects.fireDamage(4, 2), TOLERANCE);
        assertEquals(0, GenomeEffects.fireDamage(4, 3), TOLERANCE);
        // A heat loss makes fire hurt more.
        assertEquals(4.8, GenomeEffects.fireDamage(4, 0.8), 1e-6);
    }

    @Test
    void theJumpHeightFollowsTheGeneAndStopsAtTheCap() {
        assertEquals(1.25, D575.height(1), TOLERANCE);
        assertEquals(3.125, D575.height(1.3), TOLERANCE);
        assertEquals(4, D575.height(1.44), TOLERANCE);
        assertEquals(4, D575.height(3), TOLERANCE);
        assertEquals(0, D575.height(0.5), TOLERANCE);
    }

    @Test
    void theJumpStrengthGivesTheJumpHeightByVanillasMotion() {
        assertEquals(VANILLA_JUMP_PEAK, GenomeEffects.jumpPeak(VANILLA_JUMP_STRENGTH), 1e-4);
        for (double height : new double[] {1.25, 3.125, 4}) {
            double peak = GenomeEffects.jumpPeak(GenomeEffects.jumpStrength(height));
            assertTrue(
                    peak >= height && peak - height < PEAK_TOLERANCE,
                    "a jump to " + height + " peaks at " + peak);
        }
        assertEquals(0, GenomeEffects.jumpStrength(0), TOLERANCE);
    }

    @Test
    void aRaisedJumpRaisesTheSafeFallByTheHeightItGains() {
        assertEquals(0, D575.heightGain(1), TOLERANCE);
        assertEquals(1.875, D575.heightGain(1.3), TOLERANCE);
        assertEquals(2.75, D575.heightGain(3), TOLERANCE);
        // A lower jump lowers no safe fall.
        assertEquals(0, D575.heightGain(0.5), TOLERANCE);
        assertEquals(
                VANILLA_SAFE_FALL + 1.875, GenomeEffects.safeFallDistance(D575, 1.3), TOLERANCE);
        assertEquals(VANILLA_SAFE_FALL, GenomeEffects.safeFallDistance(D575, 1), TOLERANCE);
    }

    @Test
    void aLandingFromTheTopOfAnyJumpIsInsideTheSafeFall() {
        for (double factor : new double[] {1, 1.1, 1.3, 1.44, 3}) {
            double peak = GenomeEffects.jumpPeak(GenomeEffects.jumpStrength(D575.height(factor)));
            double safeFall = GenomeEffects.safeFallDistance(D575, factor);
            assertTrue(
                    peak < safeFall,
                    "a jump factor of " + factor + " peaks at " + peak + ", safe fall " + safeFall);
        }
    }

    @Test
    void aJumpRuleRefusesANegativeOrEndlessNumber() {
        assertThrows(IllegalArgumentException.class, () -> new GenomeEffects.JumpRule(-1, 5, 4));
        assertThrows(
                IllegalArgumentException.class,
                () -> new GenomeEffects.JumpRule(1.25, Double.NaN, 4));
        assertThrows(
                IllegalArgumentException.class,
                () -> new GenomeEffects.JumpRule(1.25, 5, Double.POSITIVE_INFINITY));
        assertThrows(
                IllegalArgumentException.class, () -> new GenomeEffects.JumpRule(1.25, 5, -0.5));
    }

    @Test
    void aFortyPercentImmunityGivesSixtyPercentOfThePoisonTime() {
        assertEquals(0.6, GenomeEffects.poisonTimeScale(1.4, IMMUNE_AT), TOLERANCE);
        assertEquals(1, GenomeEffects.poisonTimeScale(1, IMMUNE_AT), TOLERANCE);
        // Less immunity than the species base makes Poison last longer.
        assertEquals(1.2, GenomeEffects.poisonTimeScale(0.8, IMMUNE_AT), TOLERANCE);
    }

    @Test
    void aHundredPercentImmunityMakesTheAnimalImmune() {
        assertEquals(0, GenomeEffects.poisonTimeScale(2, IMMUNE_AT), TOLERANCE);
        assertEquals(0, GenomeEffects.poisonTimeScale(2.25, IMMUNE_AT), TOLERANCE);
    }

    @Test
    void anUnderwaterGainIsAnOxygenBonusAndALossIsNone() {
        assertEquals(1.25, GenomeEffects.oxygenBonus(2.25), TOLERANCE);
        assertEquals(0, GenomeEffects.oxygenBonus(1), TOLERANCE);
        assertEquals(0, GenomeEffects.oxygenBonus(0.7), TOLERANCE);
    }

    /** The worked examples of Task 15: a test species with a rate of 20 ticks per health point. */
    @Test
    void theRegenGeneScalesTheSpeciesInterval() {
        assertEquals(OptionalInt.of(20), GenomeEffects.regenIntervalTicks(20, 1));
        assertEquals(OptionalInt.of(16), GenomeEffects.regenIntervalTicks(20, 1.25));
        assertEquals(OptionalInt.of(40), GenomeEffects.regenIntervalTicks(20, 0.5));
        // Rounded to whole ticks, and never below 1.
        assertEquals(OptionalInt.of(7), GenomeEffects.regenIntervalTicks(20, 3));
        assertEquals(OptionalInt.of(1), GenomeEffects.regenIntervalTicks(1, 4));
        assertEquals(OptionalInt.of(1), GenomeEffects.regenIntervalTicks(0, 1));
    }

    /** A Tyrannosaurus (310 ticks, 155 health) with +25 % heals fully in 32 minutes, not 40. */
    @Test
    void aTyrannosaurusWithTwentyFivePercentRegenHealsFullyInThirtyTwoMinutes() {
        int interval = GenomeEffects.regenIntervalTicks(310, 1.25).orElseThrow();
        assertEquals(248, interval);
        assertEquals(32, interval * 155 / TICKS_PER_MINUTE, 0.05);
        int plain = GenomeEffects.regenIntervalTicks(310, 1).orElseThrow();
        assertEquals(40, plain * 155 / TICKS_PER_MINUTE, 0.05);
    }

    @Test
    void aRegenFactorOfZeroOrLessGivesNoHealing() {
        assertEquals(OptionalInt.empty(), GenomeEffects.regenIntervalTicks(20, 0));
        assertEquals(OptionalInt.empty(), GenomeEffects.regenIntervalTicks(20, -0.5));
        assertEquals(OptionalInt.empty(), GenomeEffects.regenIntervalTicks(20, Double.NaN));
        // A tiny factor gives the longest interval, not an overflow.
        assertEquals(
                OptionalInt.of(Integer.MAX_VALUE), GenomeEffects.regenIntervalTicks(386, 1e-12));
        assertThrows(IllegalArgumentException.class, () -> GenomeEffects.regenIntervalTicks(-1, 1));
    }

    @Test
    void aFactorGivesItsPercent() {
        assertEquals(30, GenomeEffects.percentOf(1.3), 1e-6);
        assertEquals(-100, GenomeEffects.percentOf(0), TOLERANCE);
    }

    @Test
    void everyNumberGeneHasATarget() {
        Set<String> numberGenes = new TreeSet<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER) {
                numberGenes.add(gene.name());
            }
        }
        assertEquals(numberGenes, new TreeSet<>(TARGETS.keySet()));

        GeneTable.publishLoaded(Map.of());
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() != GeneKind.NUMBER) {
                continue;
            }
            DinoData genome = new DinoData();
            genome.setGeneValue(gene, 30);
            GeneFactors factors =
                    GeneFactors.of(
                            genome,
                            GeneTable.loaded(),
                            EditGates.DEFAULTS,
                            RiskCoefficients.DEFAULTS);
            assertEquals(
                    1.3,
                    factors.factor(gene),
                    TOLERANCE,
                    gene.name() + " does not reach its reader: " + TARGETS.get(gene.name()));
        }
    }

    @Test
    void anAnimalWithNoStampFollowsTheFirstGeneTable() {
        GeneTable.publishLoaded(Map.of());
        assertFalse(GenomeEffects.followsAnotherTable(null));

        GeneTable.publishLoaded(Map.of(EntityTypes.BEE, BEE));
        assertTrue(GenomeEffects.followsAnotherTable(null));
    }

    @Test
    void anAnimalFollowsANewGeneTableOnce() {
        GeneTable.publishLoaded(Map.of(EntityTypes.BEE, BEE));
        EffectStamp stamp = EffectStamp.of(1, editedGenome(), 1, 0, true);
        assertFalse(GenomeEffects.followsAnotherTable(stamp));

        GeneTable.acceptSynced(Map.of(EntityTypes.BEE, BEE));
        assertTrue(GenomeEffects.followsAnotherTable(stamp));
        assertFalse(
                GenomeEffects.followsAnotherTable(EffectStamp.of(1, editedGenome(), 1, 0, true)));
    }

    @Test
    void aReloadThatRemovesTheGeneDataMakesTheFactorsNeutral() {
        GeneTable.publishLoaded(Map.of(EntityTypes.BEE, BEE));
        EffectStamp loaded = EffectStamp.of(1, editedGenome(), 1, 0, true);
        assertEquals(1.3, GenomeEffects.factorsOf(loaded).factor(SPEED), TOLERANCE);

        GeneTable.publishLoaded(Map.of());
        assertTrue(GenomeEffects.followsAnotherTable(loaded));
        EffectStamp empty = EffectStamp.of(1, editedGenome(), 1, 0, true);
        assertSame(GeneFactors.NEUTRAL, GenomeEffects.factorsOf(empty));
    }

    private static DinoData editedGenome() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, 30);
        return genome;
    }

    private static Genes.Gene gene(String name) {
        return Objects.requireNonNull(Genes.byName(name), name);
    }
}
