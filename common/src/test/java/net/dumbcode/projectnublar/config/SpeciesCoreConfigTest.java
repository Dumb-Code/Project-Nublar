package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The server keys for the body and the travel of a dinosaur: the defaults while no file is loaded,
 * the ranges, and the three rules that the loader does not test: the path prices, the order of the
 * masses and the order of the two lines of a need.
 */
class SpeciesCoreConfigTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final Map<String, Double> PRICES =
            Map.of(
                    "water.swim_cost", 8.0,
                    "water.wade_cost", 1.0,
                    "path.danger_fire_cost", 8.0);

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
        assertEquals(0.75, config.hungerWantsLine(), TOLERANCE);
        assertEquals(0.25, config.hungerUrgentLine(), TOLERANCE);
        assertEquals(0.25, config.thirstUrgentLine(), TOLERANCE);
        assertEquals(0.75, config.staminaWantsLine(), TOLERANCE);
        assertEquals(0.33, config.staminaUrgentLine(), TOLERANCE);
        assertTrue(config.growthEnabled());
        assertEquals(0.25, config.infantFraction(), TOLERANCE);
        assertEquals(0.08, config.hatchlingHealthShare(), TOLERANCE);
        assertEquals(0.08, config.hatchlingAttackShare(), TOLERANCE);
        assertEquals(0.6, config.hatchlingSpeedShare(), TOLERANCE);
        assertEquals(10.0, config.knockbackMassZeroKg(), TOLERANCE);
        assertEquals(3162.0, config.knockbackMassFullKg(), TOLERANCE);
        assertEquals(1.0, config.knockbackMaxResistance(), TOLERANCE);
        assertEquals(500, config.deathXpCap());
        assertEquals(0.75, config.remainsMinGrowth(), TOLERANCE);
        assertEquals(0.3, config.agilityTurnRateSpread(), TOLERANCE);
        assertEquals(50.0, config.temperamentLine(), TOLERANCE);
        assertEquals(1.0 / 3.0, config.warningCooldownSpread(), TOLERANCE);
        assertEquals(0.15, config.noticeRangeSpread(), TOLERANCE);
        assertEquals(2.0, config.nocturnalEdgeShiftHoursMax(), TOLERANCE);
        assertEquals(15.0, config.stressThresholdSpread(), TOLERANCE);
        assertEquals(0.25, config.drowsySpread(), TOLERANCE);
        assertEquals(0.5, config.retreatRatioSpread(), TOLERANCE);
        assertEquals(1.0 / 3.0, config.strollEnergySpread(), TOLERANCE);
        assertEquals(1.0 / 3.0, config.strollAggressionSpread(), TOLERANCE);
        assertEquals(1.0 / 3.0, config.strollStressToleranceSpread(), TOLERANCE);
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
        assertEquals(10, config.jumpGapTicks());
        assertEquals(12, config.sleepPreyBlocks());
        assertEquals(500, config.sleepOffsetMaxTicks());
        assertEquals(3000, config.babyNapTicks());
        assertEquals(1500, config.babyNightExtraTicks());
        assertTravelKeysGiveTheirDefaults();
    }

    @Test
    void everyKeyOfF22HasItsDefaultBeforeTheFileLoads() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);

        assertTravelKeysGiveTheirDefaults();
    }

    /** The keys of F2.2, on the config and through {@link TravelKeys}. */
    private static void assertTravelKeysGiveTheirDefaults() {
        SpeciesCoreConfig config = NublarConfig.species();

        assertEquals(4, config.pathBudgetPerTick());
        assertEquals(8.0, config.pathInvalidateRangeBlocks(), TOLERANCE);
        assertEquals(4, config.pathGateLookaheadNodes());
        assertEquals(3.0, config.pathGateAlignBlocks(), TOLERANCE);
        assertEquals(1.5, config.stuckSnapReachBlocks(), TOLERANCE);
        assertEquals(1024, config.roomFillCellsPerTick());
        assertEquals(200, config.roomRefillGapTicks());
        assertEquals(0.25, config.roomSharePerAdult(), TOLERANCE);
        assertEquals(4.0, config.roomHerdCapFactor(), TOLERANCE);

        assertEquals(4, TravelKeys.pathBudgetPerTick());
        assertEquals(8.0, TravelKeys.pathInvalidateRangeBlocks(), TOLERANCE);
        assertEquals(4, TravelKeys.pathGateLookaheadNodes());
        assertEquals(3.0, TravelKeys.pathGateAlignBlocks(), TOLERANCE);
        assertEquals(1.5, TravelKeys.stuckSnapReachBlocks(), TOLERANCE);
        assertEquals(1024, TravelKeys.roomFillCellsPerTick());
        assertEquals(200, TravelKeys.roomRefillGapTicks());
    }

    /** Each getter reads its own key: every value differs from its default and from its twins. */
    @Test
    void theLoadedValuesReachTheirGetters() {
        CommentedConfig file = defaults();
        file.set("needs.carcass_ticks", 1200);
        file.set("needs.stamina_run_seconds", 90);
        file.set("needs.band.hunger.wants", 0.8);
        file.set("needs.band.hunger.urgent", 0.3);
        file.set("needs.band.thirst.urgent", 0.2);
        file.set("needs.band.stamina.wants", 0.7);
        file.set("needs.band.stamina.urgent", 0.4);
        file.set("growth.enabled", false);
        file.set("growth.infant_fraction", 0.4);
        file.set("growth.hatchling_health_share", 0.11);
        file.set("growth.hatchling_attack_share", 0.12);
        file.set("growth.hatchling_speed_share", 0.13);
        file.set("body.knockback_mass_zero_kg", 20.0);
        file.set("body.knockback_mass_full_kg", 5000.0);
        file.set("body.knockback_max_resistance", 0.7);
        file.set("body.death_xp_cap", 100);
        file.set("body.remains_min_growth", 0.0);
        file.set("genes.agility.turn_rate_spread", 0.45);
        file.set("genes.aggression.temperament_line", 60.0);
        file.set("genes.aggression.warning_cooldown_spread", 0.41);
        file.set("genes.aggression.notice_range_spread", 0.42);
        file.set("genes.nocturnal.edge_shift_hours_max", 3.0);
        file.set("genes.stress_tolerance.threshold_spread", 20.0);
        file.set("genes.stress_tolerance.drowsy_spread", 0.43);
        file.set("genes.stress_tolerance.retreat_ratio_spread", 0.44);
        file.set("genes.stroll.energy_spread", 0.46);
        file.set("genes.stroll.aggression_spread", 0.47);
        file.set("genes.stroll.stress_tolerance_spread", 0.48);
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
        file.set("movement.jump_gap_ticks", 20);
        file.set("behaviour.hunt.sleep_prey_blocks", 9);
        file.set("sleep.offset_max_ticks", 0);
        file.set("sleep.baby_nap_ticks", 2000);
        file.set("sleep.baby_night_extra_ticks", 700);
        setTravelKeys(file);
        load(file);
        SpeciesCoreConfig config = NublarConfig.species();

        assertEquals(1200, config.carcassTicks());
        assertEquals(90, config.staminaRunSeconds());
        assertEquals(0.8, config.hungerWantsLine(), TOLERANCE);
        assertEquals(0.3, config.hungerUrgentLine(), TOLERANCE);
        assertEquals(0.2, config.thirstUrgentLine(), TOLERANCE);
        assertEquals(0.7, config.staminaWantsLine(), TOLERANCE);
        assertEquals(0.4, config.staminaUrgentLine(), TOLERANCE);
        assertFalse(config.growthEnabled());
        assertEquals(0.4, config.infantFraction(), TOLERANCE);
        assertEquals(0.11, config.hatchlingHealthShare(), TOLERANCE);
        assertEquals(0.12, config.hatchlingAttackShare(), TOLERANCE);
        assertEquals(0.13, config.hatchlingSpeedShare(), TOLERANCE);
        assertEquals(20.0, config.knockbackMassZeroKg(), TOLERANCE);
        assertEquals(5000.0, config.knockbackMassFullKg(), TOLERANCE);
        assertEquals(0.7, config.knockbackMaxResistance(), TOLERANCE);
        assertEquals(100, config.deathXpCap());
        assertEquals(0.0, config.remainsMinGrowth(), TOLERANCE);
        assertEquals(0.45, config.agilityTurnRateSpread(), TOLERANCE);
        assertEquals(60.0, config.temperamentLine(), TOLERANCE);
        assertEquals(0.41, config.warningCooldownSpread(), TOLERANCE);
        assertEquals(0.42, config.noticeRangeSpread(), TOLERANCE);
        assertEquals(3.0, config.nocturnalEdgeShiftHoursMax(), TOLERANCE);
        assertEquals(20.0, config.stressThresholdSpread(), TOLERANCE);
        assertEquals(0.43, config.drowsySpread(), TOLERANCE);
        assertEquals(0.44, config.retreatRatioSpread(), TOLERANCE);
        assertEquals(0.46, config.strollEnergySpread(), TOLERANCE);
        assertEquals(0.47, config.strollAggressionSpread(), TOLERANCE);
        assertEquals(0.48, config.strollStressToleranceSpread(), TOLERANCE);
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
        assertEquals(20, config.jumpGapTicks());
        assertEquals(9, config.sleepPreyBlocks());
        assertEquals(0, config.sleepOffsetMaxTicks());
        assertEquals(2000, config.babyNapTicks());
        assertEquals(700, config.babyNightExtraTicks());
        assertTravelKeysGiveTheirLoadedValues();
    }

    /** A value of its own for each key of F2.2. */
    private static void setTravelKeys(CommentedConfig file) {
        file.set("ai.path_budget_per_tick", 7);
        file.set("ai.path.invalidate_range_blocks", 5.5);
        file.set("ai.path.gate_lookahead_nodes", 3);
        file.set("ai.path.gate_align_blocks", 2.5);
        file.set("ai.stuck.snap_reach_blocks", 1.25);
        file.set("room.fill_cells_per_tick", 512);
        file.set("room.refill_gap_ticks", 160);
        file.set("room.share_per_adult", 0.5);
        file.set("room.herd_cap_factor", 6.0);
    }

    /** The values of {@link #setTravelKeys}, on the config and through {@link TravelKeys}. */
    private static void assertTravelKeysGiveTheirLoadedValues() {
        SpeciesCoreConfig config = NublarConfig.species();

        assertEquals(7, config.pathBudgetPerTick());
        assertEquals(5.5, config.pathInvalidateRangeBlocks(), TOLERANCE);
        assertEquals(3, config.pathGateLookaheadNodes());
        assertEquals(2.5, config.pathGateAlignBlocks(), TOLERANCE);
        assertEquals(1.25, config.stuckSnapReachBlocks(), TOLERANCE);
        assertEquals(512, config.roomFillCellsPerTick());
        assertEquals(160, config.roomRefillGapTicks());
        assertEquals(0.5, config.roomSharePerAdult(), TOLERANCE);
        assertEquals(6.0, config.roomHerdCapFactor(), TOLERANCE);

        assertEquals(7, TravelKeys.pathBudgetPerTick());
        assertEquals(5.5, TravelKeys.pathInvalidateRangeBlocks(), TOLERANCE);
        assertEquals(3, TravelKeys.pathGateLookaheadNodes());
        assertEquals(2.5, TravelKeys.pathGateAlignBlocks(), TOLERANCE);
        assertEquals(1.25, TravelKeys.stuckSnapReachBlocks(), TOLERANCE);
        assertEquals(512, TravelKeys.roomFillCellsPerTick());
        assertEquals(160, TravelKeys.roomRefillGapTicks());
    }

    @Test
    void everyKeyWithARangeHasTheRangeOfThePlan() {
        assertRange("needs.carcass_ticks", 20, 2_400_000);
        assertRange("needs.stamina_run_seconds", 10, 600);
        assertRange("needs.band.hunger.wants", 0, 1);
        assertRange("needs.band.hunger.urgent", 0, 1);
        assertRange("needs.band.thirst.urgent", 0, 1);
        assertRange("needs.band.stamina.wants", 0, 1);
        assertRange("needs.band.stamina.urgent", 0, 1);
        assertRange("growth.infant_fraction", 0.05, 0.95);
        assertRange("growth.hatchling_health_share", 0.01, 1);
        assertRange("growth.hatchling_attack_share", 0.01, 1);
        assertRange("growth.hatchling_speed_share", 0.01, 1);
        assertRange("body.knockback_mass_zero_kg", 0.1, 10_000);
        assertRange("body.knockback_mass_full_kg", 1, 1_000_000);
        assertRange("body.knockback_max_resistance", 0, 1);
        assertRange("body.death_xp_cap", 0, 5000);
        assertRange("body.remains_min_growth", 0, 1);
        assertRange("genes.agility.turn_rate_spread", 0, 0.6);
        assertRange("genes.aggression.temperament_line", 0, 1000);
        assertRange("genes.aggression.warning_cooldown_spread", 0, 0.9);
        assertRange("genes.aggression.notice_range_spread", 0, 0.9);
        assertRange("genes.nocturnal.edge_shift_hours_max", 0, 6);
        assertRange("genes.stress_tolerance.threshold_spread", 0, 50);
        assertRange("genes.stress_tolerance.drowsy_spread", 0, 0.9);
        assertRange("genes.stress_tolerance.retreat_ratio_spread", 0, 1);
        assertRange("genes.stroll.energy_spread", 0, 0.9);
        assertRange("genes.stroll.aggression_spread", 0, 0.9);
        assertRange("genes.stroll.stress_tolerance_spread", 0, 0.9);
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
        assertRange("movement.jump_gap_ticks", 0, 100);
        assertRange("behaviour.hunt.sleep_prey_blocks", 0, 64);
        assertRange("sleep.offset_max_ticks", 0, 6000);
        assertRange("sleep.baby_nap_ticks", 0, 12_000);
        assertRange("sleep.baby_night_extra_ticks", 0, 6000);
        for (Limits limits : limitsOfTravelKeys()) {
            assertRange(limits.path(), limits.min(), limits.max());
        }
    }

    @Test
    void aValueOutsideItsRangeTakesTheNearestLimit() {
        for (Limits limits : limitsOfTravelKeys()) {
            assertLoadedAs(limits.min(), limits, limits.min() - 1);
            assertLoadedAs(limits.max(), limits, limits.max() + 1);
        }
    }

    private static void assertLoadedAs(double expected, Limits limits, double written) {
        CommentedConfig file = defaults();
        file.set(limits.path(), written);
        load(file);

        String message = limits.path() + " = " + written;
        assertEquals(expected, limits.getter().getAsDouble(), TOLERANCE, message);
    }

    /** The ranges of the keys of F2.2 (D1118), each with the getter of its key. */
    private static List<Limits> limitsOfTravelKeys() {
        SpeciesCoreConfig config = NublarConfig.species();
        return List.of(
                new Limits("ai.path_budget_per_tick", 1, 1000, config::pathBudgetPerTick),
                new Limits(
                        "ai.path.invalidate_range_blocks",
                        0,
                        16,
                        config::pathInvalidateRangeBlocks),
                new Limits("ai.path.gate_lookahead_nodes", 0, 16, config::pathGateLookaheadNodes),
                new Limits("ai.path.gate_align_blocks", 0.5, 8, config::pathGateAlignBlocks),
                new Limits("ai.stuck.snap_reach_blocks", 0, 4, config::stuckSnapReachBlocks),
                new Limits("room.fill_cells_per_tick", 16, 16_384, config::roomFillCellsPerTick),
                new Limits("room.refill_gap_ticks", 20, 2400, config::roomRefillGapTicks),
                new Limits("room.share_per_adult", 0, 4, config::roomSharePerAdult),
                new Limits("room.herd_cap_factor", 1, 16, config::roomHerdCapFactor));
    }

    private record Limits(String path, double min, double max, DoubleSupplier getter) {}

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
    void anUrgentLineAboveTheWantsLineIsReadAsTheWantsLine() {
        CommentedConfig file = defaults();
        file.set("needs.band.hunger.wants", 0.5);
        file.set("needs.band.hunger.urgent", 0.6);
        load(file);

        SpeciesCoreConfig config = NublarConfig.species();
        assertEquals(0.5, config.hungerWantsLine(), TOLERANCE);
        assertEquals(0.5, config.hungerUrgentLine(), TOLERANCE);
        assertOneWarningNames("needs.band.hunger.urgent", "needs.band.hunger.wants");

        file = defaults();
        file.set("needs.band.stamina.wants", 0.2);
        load(file);

        assertEquals(0.2, config.staminaWantsLine(), TOLERANCE);
        assertEquals(0.2, config.staminaUrgentLine(), TOLERANCE);
        assertOneWarningNames("needs.band.stamina.urgent", "needs.band.stamina.wants");
    }

    @Test
    void anUrgentLineEqualToTheWantsLineIsNotWrong() {
        CommentedConfig file = defaults();
        file.set("needs.band.hunger.urgent", 0.75);
        load(file);

        assertEquals(0.75, NublarConfig.species().hungerUrgentLine(), TOLERANCE);
        assertEquals(List.of(), warnings());
    }

    private static void assertOneWarningNames(String urgentKey, String wantsKey) {
        List<String> warnings = warnings();
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.getFirst().contains(urgentKey), warnings.getFirst());
        assertTrue(warnings.getFirst().contains(wantsKey), warnings.getFirst());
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
