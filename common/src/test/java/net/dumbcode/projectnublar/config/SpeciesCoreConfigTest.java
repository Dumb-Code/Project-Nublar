package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The server keys for the body of a dinosaur: the defaults while no file is loaded, the ranges, and
 * the two rules that the loader does not test, the path prices and the order of the masses.
 */
class SpeciesCoreConfigTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final Map<String, Double> PRICES =
            Map.of(
                    "water.swim_cost", 8.0,
                    "water.wade_cost", 1.0,
                    "path.danger_fire_cost", 8.0,
                    "path.damage_fire_cost", 16.0);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void unload() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
    }

    /** Row I8: a value read before the file loads is the safe default. */
    @Test
    void everyGetterGivesItsDefaultBeforeTheFileLoads() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);

        assertEveryGetterGivesItsDefault();
    }

    @Test
    void theDefaultFileGivesTheDefaults() {
        load(defaults());

        assertEveryGetterGivesItsDefault();
        assertEquals(List.of(), warnings());
    }

    private static void assertEveryGetterGivesItsDefault() {
        SpeciesCoreConfig config = NublarConfig.species();

        assertEquals(24_000, config.carcassTicks());
        assertEquals(60, config.staminaRunSeconds());
        assertTrue(config.growthEnabled());
        assertEquals(0.25, config.infantFraction(), TOLERANCE);
        assertEquals(0.08, config.hatchlingHealthShare(), TOLERANCE);
        assertEquals(0.08, config.hatchlingAttackShare(), TOLERANCE);
        assertEquals(0.6, config.hatchlingSpeedShare(), TOLERANCE);
        assertFalse(config.speedFromStats());
        assertEquals(0.75, config.speedReference(), TOLERANCE);
        assertEquals(10.0, config.knockbackMassZeroKg(), TOLERANCE);
        assertEquals(3162.0, config.knockbackMassFullKg(), TOLERANCE);
        assertEquals(1.0, config.knockbackMaxResistance(), TOLERANCE);
        assertEquals(500, config.deathXpCap());
        assertEquals(0.75, config.remainsMinGrowth(), TOLERANCE);
        assertEquals(0.3, config.agilityTurnRateSpread(), TOLERANCE);
        assertEquals(0.9, config.wadeSpeedShare(), TOLERANCE);
        assertEquals(1.0, config.omegaCap(), TOLERANCE);
        assertEquals(0.2, config.exitGapShare(), TOLERANCE);
        assertEquals(0.25, config.exitGapMinBlocks(), TOLERANCE);
        assertEquals(4.0, config.bankToll(), TOLERANCE);
        assertEquals(1.5, config.swimSprintFactor(), TOLERANCE);
        assertEquals(0.5, config.calmSwimDrainShare(), TOLERANCE);
        assertEquals(32, config.bankSearchRadius());
        assertEquals(200, config.bankRetryTicks());
        assertEquals(0.67, config.bankResumeShare(), TOLERANCE);
        assertEquals(8.0, config.swimCost(), TOLERANCE);
        assertEquals(1.0, config.wadeCost(), TOLERANCE);
        assertEquals(8.0, config.dangerFireCost(), TOLERANCE);
        assertEquals(16.0, config.damageFireCost(), TOLERANCE);
        assertEquals(3.0, config.reverseMaxBlocks(), TOLERANCE);
        assertEquals(60, config.reverseMaxTicks());
        assertEquals(100, config.reverseCooldownTicks());
        assertEquals(1.0, config.reverseDepartureClearBlocks(), TOLERANCE);
        assertEquals(10, config.jumpGapTicks());
    }

    /** Each getter reads its own key: every value differs from its default and from its twins. */
    @Test
    void theLoadedValuesReachTheirGetters() {
        CommentedConfig file = defaults();
        file.set("needs.carcass_ticks", 1200);
        file.set("needs.stamina_run_seconds", 90);
        file.set("growth.enabled", false);
        file.set("growth.infant_fraction", 0.4);
        file.set("growth.hatchling_health_share", 0.11);
        file.set("growth.hatchling_attack_share", 0.12);
        file.set("growth.hatchling_speed_share", 0.13);
        file.set("movement.speed_from_stats", true);
        file.set("movement.speed_reference", 0.5);
        file.set("body.knockback_mass_zero_kg", 20.0);
        file.set("body.knockback_mass_full_kg", 5000.0);
        file.set("body.knockback_max_resistance", 0.7);
        file.set("body.death_xp_cap", 100);
        file.set("body.remains_min_growth", 0.0);
        file.set("genes.agility.turn_rate_spread", 0.45);
        file.set("water.wade_speed_share", 0.8);
        file.set("water.omega_cap", 0.6);
        file.set("water.exit_gap_share", 0.31);
        file.set("water.exit_gap_min_blocks", 0.32);
        file.set("water.bank_toll", 0.0);
        file.set("water.swim_sprint_factor", 1.2);
        file.set("water.calm_swim_drain_share", 0.35);
        file.set("water.bank_search_radius", 16);
        file.set("water.bank_retry_ticks", 300);
        file.set("water.bank_resume_share", 0.9);
        file.set("water.swim_cost", 2.5);
        file.set("water.wade_cost", 3.5);
        file.set("path.danger_fire_cost", 4.5);
        file.set("path.damage_fire_cost", 5.5);
        file.set("movement.reverse.max_blocks", 2.0);
        file.set("movement.reverse.max_ticks", 40);
        file.set("movement.reverse.cooldown_ticks", 50);
        file.set("movement.reverse.departure_clear_blocks", 1.5);
        file.set("movement.jump_gap_ticks", 20);
        load(file);
        SpeciesCoreConfig config = NublarConfig.species();

        assertEquals(1200, config.carcassTicks());
        assertEquals(90, config.staminaRunSeconds());
        assertFalse(config.growthEnabled());
        assertEquals(0.4, config.infantFraction(), TOLERANCE);
        assertEquals(0.11, config.hatchlingHealthShare(), TOLERANCE);
        assertEquals(0.12, config.hatchlingAttackShare(), TOLERANCE);
        assertEquals(0.13, config.hatchlingSpeedShare(), TOLERANCE);
        assertTrue(config.speedFromStats());
        assertEquals(0.5, config.speedReference(), TOLERANCE);
        assertEquals(20.0, config.knockbackMassZeroKg(), TOLERANCE);
        assertEquals(5000.0, config.knockbackMassFullKg(), TOLERANCE);
        assertEquals(0.7, config.knockbackMaxResistance(), TOLERANCE);
        assertEquals(100, config.deathXpCap());
        assertEquals(0.0, config.remainsMinGrowth(), TOLERANCE);
        assertEquals(0.45, config.agilityTurnRateSpread(), TOLERANCE);
        assertEquals(0.8, config.wadeSpeedShare(), TOLERANCE);
        assertEquals(0.6, config.omegaCap(), TOLERANCE);
        assertEquals(0.31, config.exitGapShare(), TOLERANCE);
        assertEquals(0.32, config.exitGapMinBlocks(), TOLERANCE);
        assertEquals(0.0, config.bankToll(), TOLERANCE);
        assertEquals(1.2, config.swimSprintFactor(), TOLERANCE);
        assertEquals(0.35, config.calmSwimDrainShare(), TOLERANCE);
        assertEquals(16, config.bankSearchRadius());
        assertEquals(300, config.bankRetryTicks());
        assertEquals(0.9, config.bankResumeShare(), TOLERANCE);
        assertEquals(2.5, config.swimCost(), TOLERANCE);
        assertEquals(3.5, config.wadeCost(), TOLERANCE);
        assertEquals(4.5, config.dangerFireCost(), TOLERANCE);
        assertEquals(5.5, config.damageFireCost(), TOLERANCE);
        assertEquals(2.0, config.reverseMaxBlocks(), TOLERANCE);
        assertEquals(40, config.reverseMaxTicks());
        assertEquals(50, config.reverseCooldownTicks());
        assertEquals(1.5, config.reverseDepartureClearBlocks(), TOLERANCE);
        assertEquals(20, config.jumpGapTicks());
    }

    @Test
    void everyKeyWithARangeHasTheRangeOfThePlan() {
        assertRange("needs.carcass_ticks", 20, 2_400_000);
        assertRange("needs.stamina_run_seconds", 10, 600);
        assertRange("growth.infant_fraction", 0.05, 0.95);
        assertRange("growth.hatchling_health_share", 0.01, 1);
        assertRange("growth.hatchling_attack_share", 0.01, 1);
        assertRange("growth.hatchling_speed_share", 0.01, 1);
        assertRange("movement.speed_reference", 0.05, 2);
        assertRange("body.knockback_mass_zero_kg", 0.1, 10_000);
        assertRange("body.knockback_mass_full_kg", 1, 1_000_000);
        assertRange("body.knockback_max_resistance", 0, 1);
        assertRange("body.death_xp_cap", 0, 5000);
        assertRange("body.remains_min_growth", 0, 1);
        assertRange("genes.agility.turn_rate_spread", 0, 0.6);
        assertRange("water.wade_speed_share", 0.1, 1);
        assertRange("water.omega_cap", 0.2, 1.5);
        assertRange("water.exit_gap_share", 0.05, 0.5);
        assertRange("water.exit_gap_min_blocks", 0, 1);
        assertRange("water.bank_toll", 0, 32);
        assertRange("water.swim_sprint_factor", 1, 1.5);
        assertRange("water.calm_swim_drain_share", 0.1, 0.9);
        assertRange("water.bank_search_radius", 8, 64);
        assertRange("water.bank_retry_ticks", 20, 2400);
        assertRange("water.bank_resume_share", 0.34, 1);
        assertRange("movement.reverse.max_blocks", 0, 6);
        assertRange("movement.reverse.max_ticks", 0, 200);
        assertRange("movement.reverse.cooldown_ticks", 0, 1200);
        assertRange("movement.reverse.departure_clear_blocks", 0.5, 3);
        assertRange("movement.jump_gap_ticks", 0, 100);
    }

    @Test
    void aFullMassNotAboveTheZeroMassGivesBothDefaults() {
        for (double fullKg : new double[] {400.0, 500.0}) {
            CommentedConfig file = defaults();
            file.set("body.knockback_mass_zero_kg", 500.0);
            file.set("body.knockback_mass_full_kg", fullKg);
            load(file);

            assertEquals(10.0, NublarConfig.species().knockbackMassZeroKg(), TOLERANCE);
            assertEquals(3162.0, NublarConfig.species().knockbackMassFullKg(), TOLERANCE);
            List<String> warnings = warnings();
            assertEquals(1, warnings.size(), warnings.toString());
            assertTrue(warnings.getFirst().contains("body.knockback_mass_full_kg"));
            assertTrue(warnings.getFirst().contains("body.knockback_mass_zero_kg"));
        }
    }

    @Test
    void aPriceOfZeroOrNaNGivesItsDefault() {
        double[] wrongPrices = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY};
        for (Map.Entry<String, Double> price : PRICES.entrySet()) {
            for (double wrongPrice : wrongPrices) {
                CommentedConfig file = defaults();
                file.set(price.getKey(), wrongPrice);
                load(file);

                String wrong = price.getKey() + " = " + wrongPrice;
                assertEquals(price.getValue(), readPrice(price.getKey()), TOLERANCE, wrong);
                List<String> warnings = warnings();
                assertEquals(1, warnings.size(), wrong + ": " + warnings);
                assertTrue(warnings.getFirst().contains(price.getKey()), warnings.getFirst());
            }
        }
    }

    /** TOML reads {@code 3} as a whole number; it is a price too. */
    @Test
    void aWholeNumberIsAPrice() {
        CommentedConfig file = defaults();
        file.set("water.swim_cost", 3);
        load(file);

        assertEquals(3.0, NublarConfig.species().swimCost(), TOLERANCE);
        assertEquals(List.of(), warnings());
    }

    /** The loader's range correction does not replace NaN. */
    @Test
    void aValueThatIsNotANumberGivesItsDefault() {
        CommentedConfig file = defaults();
        file.set("growth.hatchling_health_share", Double.NaN);
        load(file);

        assertEquals(0.08, NublarConfig.species().hatchlingHealthShare(), TOLERANCE);
    }

    @Test
    void withNoFileLoadedNothingIsWrong() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);

        assertEquals(List.of(), warnings());
    }

    private static double readPrice(String key) {
        SpeciesCoreConfig config = NublarConfig.species();
        return switch (key) {
            case "water.swim_cost" -> config.swimCost();
            case "water.wade_cost" -> config.wadeCost();
            case "path.danger_fire_cost" -> config.dangerFireCost();
            case "path.damage_fire_cost" -> config.damageFireCost();
            default -> throw new IllegalArgumentException("no price key: " + key);
        };
    }

    private static List<String> warnings() {
        List<String> log = new ArrayList<>();
        NublarConfig.species().logWrongValues(log::add);
        return log;
    }

    private static void assertRange(String path, double min, double max) {
        Object entry = NublarConfig.SERVER_SPEC.getSpec().get(path);
        var spec = assertInstanceOf(ModConfigSpec.ValueSpec.class, entry, path);
        ModConfigSpec.Range<?> range = spec.getRange();
        assertEquals(min, ((Number) range.getMin()).doubleValue(), TOLERANCE, path);
        assertEquals(max, ((Number) range.getMax()).doubleValue(), TOLERANCE, path);
    }

    private static void load(CommentedConfig file) {
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    /** A file with every key at its default, as a loader writes it for a missing file. */
    private static CommentedConfig defaults() {
        CommentedConfig config = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(config);
        return config;
    }
}
