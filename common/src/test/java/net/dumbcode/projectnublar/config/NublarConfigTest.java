package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.processor.rule.ByproductTable;
import net.dumbcode.projectnublar.processor.rule.DnaRounding;
import net.dumbcode.projectnublar.worldgen.placement.FossilColumnPlacement;
import net.dumbcode.projectnublar.worldgen.placement.FossilCountPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

/**
 * The keys, defaults and ranges of the three TOML files, read from the specs without a loader, and
 * the correction that both loaders run on a file when they load it.
 */
class NublarConfigTest {

    private static final double TOLERANCE = 1.0E-9;
    private static final Path REFERENCE_IN_REPOSITORY = Path.of("docs", "config-reference.md");
    private static final Path EN_US_IN_REPOSITORY = Path.of("common", "src", "generated",
            "resources", "assets", "projectnublar", "lang", "en_us.json");
    private static final String TABLE_HEADER = "| Key | Default | Type | Section 11 ref | Added by |";
    /** The start of a section heading; the table of a section is above the next one. */
    private static final String SECTION_HEADING = "## ";
    /** The key cell of a table row: the dotted path alone, in backticks. */
    private static final Pattern KEY_CELL = Pattern.compile("^\\| `([a-z0-9_.]+)` \\|");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void onlyTodaysVersionIsValidAtTheRootOfEachFile() {
        for (ModConfigSpec spec : List.of(NublarConfig.COMMON_SPEC, NublarConfig.SERVER_SPEC,
                NublarConfig.CLIENT_SPEC)) {
            var version = valueSpec(spec, "config_version");
            assertEquals(NublarConfig.CONFIG_VERSION, version.getDefault());
            assertTrue(version.test(NublarConfig.CONFIG_VERSION));
            assertFalse(version.test(NublarConfig.CONFIG_VERSION - 1));
            assertFalse(version.test(NublarConfig.CONFIG_VERSION + 1));
            assertFalse(version.test(Integer.toString(NublarConfig.CONFIG_VERSION)));
            assertEquals(NublarConfig.CONFIG_VERSION, defaults(spec).getInt("config_version"));
        }
    }

    @Test
    void commonSpecHoldsEveryKeyWithItsDefault() {
        assertEquals(true, commonDefault("features.breeding"));

        assertEquals(-20, commonDefault("fossils.column_bottom_y"));
        assertRange(NublarConfig.COMMON_SPEC, "fossils.column_bottom_y", -64, 319);
        assertEquals(75, commonDefault("fossils.column_top_y"));
        assertRange(NublarConfig.COMMON_SPEC, "fossils.column_top_y", -64, 319);

        assertPeriod("carboniferous", 60);
        assertPeriod("jurassic", 56);
        assertPeriod("cretaceous", 79);

        assertQuality("fragmented", 40, 5.0);
        assertQuality("poor", 20, 7.5);
        assertQuality("common", 15, 10.0);
        assertQuality("pristine", 4, 30.0);

        assertEquals(true, commonDefault("power.team_reborn_energy_bridge"));
        assertEquals(List.of(1.05, 1.10, 1.15), commonDefault("power.run_cost_factor"));
        assertEquals(20, commonDefault("power.machine_base_draw_fe_per_tick"));
        assertRange(NublarConfig.COMMON_SPEC, "power.machine_base_draw_fe_per_tick", 0, 10_000);
        assertEquals(200, commonDefault("power.basic_output_fe_per_tick"));
        assertRange(NublarConfig.COMMON_SPEC, "power.basic_output_fe_per_tick", 1, 100_000);
        assertEquals(20_000, commonDefault("power.basic_buffer_fe"));
        assertRange(NublarConfig.COMMON_SPEC, "power.basic_buffer_fe", 0, 10_000_000);
        assertEquals(true, commonDefault("power.overload_trips"));
        assertEquals(100, commonDefault("power.unpowered_run_ticks"));
        assertRange(NublarConfig.COMMON_SPEC, "power.unpowered_run_ticks", 0, 1200);
        assertEquals(true, commonDefault("size.use_scale_attribute"));
        assertEquals(true, commonDefault("worldgen.fossil_ore"));
    }

    @Test
    void conduitLossDefaultsAndRangesUseTenThousandths() {
        assertEquals(25, commonDefault("power.conduit_loss.copper"));
        assertRange(NublarConfig.COMMON_SPEC, "power.conduit_loss.copper", 0, 10_000);
        assertEquals(10, commonDefault("power.conduit_loss.gold"));
        assertRange(NublarConfig.COMMON_SPEC, "power.conduit_loss.gold", 0, 10_000);
        assertEquals(5000, commonDefault("power.conduit_loss.cap"));
        assertRange(NublarConfig.COMMON_SPEC, "power.conduit_loss.cap", 0, 9000);
    }

    @Test
    void theOldFossilKeysAreGone() {
        var spec = NublarConfig.COMMON_SPEC.getSpec();
        assertFalse(spec.contains("fossils.species"));
        assertFalse(spec.contains("fossils.sets"));
        for (String period : List.of("carboniferous", "jurassic", "cretaceous")) {
            for (String key : List.of("min_y", "max_y", "rarity_mod")) {
                assertFalse(spec.contains("fossils.periods." + period + "." + key));
            }
        }
    }

    @Test
    void fossilKeysHoldTheirDefaults() {
        assertFossilDouble("over_max_chance", 0.05, 1.0);
        assertFossilDouble("exposed_vein_chance", 0.47, 1.0);
        assertFossilDouble("quality_spread.same", 0.70, 1.0);
        assertFossilDouble("quality_spread.up", 0.15, 1.0);
        assertFossilDouble("quality_spread.down", 0.15, 1.0);
        assertServerYield("fossils.special_piece_yield_multiplier", 1.5, 10.0);
        assertFossilDouble("amber_max_yield", 80.0, 100.0);
        assertFossilDouble("fortune_tier_up_chance", 0.075, 1.0);

        assertFossilDouble("periods.cretaceous.rarity", 2.95, 100.0);
        assertFossilDouble("periods.jurassic.rarity", 2.8, 100.0);
        assertFossilDouble("periods.carboniferous.rarity", 0.5, 100.0);
        assertFossilDouble("ore_rarity.single_ore", 1.03545, 64.0);
        assertFossilDouble("ore_rarity.small_cluster", 0.51415, 64.0);
        assertFossilDouble("ore_rarity.skeleton_cluster", 0.25675, 64.0);
        assertFossilDouble("ore_rarity.amber", 0.42, 64.0);

        for (var entry : Map.of("single_ore", 1, "small_cluster", 4,
                "skeleton_cluster", 15, "amber", 3).entrySet()) {
            String path = "fossils.vein_size." + entry.getKey();
            assertEquals(entry.getValue(), commonDefault(path), path);
            assertRange(NublarConfig.COMMON_SPEC, path, 0, 64);
        }
    }

    @Test
    void fossilYieldUsesDefaultsBeforeTheServerFileLoads() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
        var sample = new DNAData();
        sample.setQuality(Quality.PRISTINE);
        sample.setFossilPiece(FossilPiece.TYRANNOSAURUS_SKULL);
        assertEquals(0.45, sample.getDnaPercentage(), TOLERANCE);
    }

    private static void assertFossilDouble(String key, double expected, double max) {
        String path = "fossils." + key;
        assertEquals(expected, (double) commonDefault(path), TOLERANCE, path);
        ModConfigSpec.Range<Double> range = valueSpec(NublarConfig.COMMON_SPEC, path).getRange();
        assertEquals(0.0, range.getMin(), TOLERANCE, path);
        assertEquals(max, range.getMax(), TOLERANCE, path);
    }

    @Test
    void existingPlacementModifiersReadTheCurrentFile() {
        var amber = new FossilCountPlacement("amber", false);
        var column = FossilColumnPlacement.INSTANCE;
        var random = RandomSource.create(0);
        var origin = new BlockPos(15, 40, -16);
        var config = defaults(NublarConfig.COMMON_SPEC);
        config.set("fossils.ore_rarity.amber", 0.0);
        config.set("fossils.column_bottom_y", 5);
        config.set("fossils.column_top_y", 4);
        try {
            NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(config));
            assertEquals(0, amber.getPositions(null, random, origin).count());
            assertEquals(0, column.getPositions(null, random, origin).count());

            config.set("fossils.ore_rarity.amber", 2.0);
            config.set("fossils.column_top_y", 5);
            NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(config));
            assertEquals(List.of(origin, origin), amber.getPositions(null, random, origin).toList());
            assertEquals(List.of(origin.atY(5)), column.getPositions(null, random, origin).toList());
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    @Test
    void unknownPeriodHasNoRarity() {
        assertEquals(0.0, NublarConfig.periodRarity("unknown"), TOLERANCE);
    }

    @Test
    void unknownOreRarityAndVeinSizeKeysAreZero() {
        assertEquals(0.0, NublarConfig.oreRarity("unknown"), TOLERANCE);
        assertEquals(0, NublarConfig.veinSize("unknown"));
    }

    @Test
    void amberOreSwitchDefaultsOn() {
        assertEquals("amber_ore", NublarConfig.AMBER_ORE_SWITCH);
        assertEquals(true, commonDefault("worldgen.amber_ore"));
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        try {
            assertTrue(NublarConfig.worldgenSwitch(NublarConfig.AMBER_ORE_SWITCH));
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    @Test
    void loadedFossilRollSettingsReachTheirGetters() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("fossils.over_max_chance", 0.25);
        common.set("fossils.quality_spread.same", 0.2);
        common.set("fossils.quality_spread.up", 0.3);
        common.set("fossils.quality_spread.down", 0.5);
        common.set("fossils.amber_max_yield", 60.0);
        common.set("fossils.fortune_tier_up_chance", 0.125);
        common.set("fossils.periods.jurassic.rarity", 0.0);
        common.set("fossils.ore_rarity.amber", 0.0);
        common.set("fossils.vein_size.amber", 0);
        common.set("worldgen.amber_ore", false);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        try {
            assertEquals(0.25, NublarConfig.fossilOverMaxChance(), TOLERANCE);
            assertEquals(0.2, NublarConfig.qualitySpreadSame(), TOLERANCE);
            assertEquals(0.3, NublarConfig.qualitySpreadUp(), TOLERANCE);
            assertEquals(0.5, NublarConfig.qualitySpreadDown(), TOLERANCE);
            assertEquals(60.0, NublarConfig.amberMaxYieldPercent(), TOLERANCE);
            assertEquals(0.125, NublarConfig.fortuneTierUpChancePerLevel(), TOLERANCE);
            assertEquals(2.95, NublarConfig.periodRarity("cretaceous"), TOLERANCE);
            assertEquals(0.0, NublarConfig.periodRarity("jurassic"), TOLERANCE);
            assertEquals(0.5, NublarConfig.periodRarity("carboniferous"), TOLERANCE);
            assertEquals(1.03545, NublarConfig.oreRarity("single_ore"), TOLERANCE);
            assertEquals(0.51415, NublarConfig.oreRarity("small_cluster"), TOLERANCE);
            assertEquals(0.25675, NublarConfig.oreRarity("skeleton_cluster"), TOLERANCE);
            assertEquals(0.0, NublarConfig.oreRarity("amber"), TOLERANCE);
            assertEquals(1, NublarConfig.veinSize("single_ore"));
            assertEquals(4, NublarConfig.veinSize("small_cluster"));
            assertEquals(15, NublarConfig.veinSize("skeleton_cluster"));
            assertEquals(0, NublarConfig.veinSize("amber"));
            assertFalse(NublarConfig.worldgenSwitch(NublarConfig.AMBER_ORE_SWITCH));
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theOldKeyPathsAreGone() {
        List<String> oldPaths = List.of("compat", "sets", "periods", "qualities",
                "fossils.tyrannosaurus_rex", "processor");
        for (String oldPath : oldPaths) {
            assertFalse(NublarConfig.COMMON_SPEC.getSpec().contains(oldPath), oldPath);
        }
    }

    @Test
    void serverSpecHoldsTheScanInterval() {
        String key = "scan.fence_sensor_interval_ticks";
        assertEquals(20, valueSpec(NublarConfig.SERVER_SPEC, key).getDefault());
        assertRange(NublarConfig.SERVER_SPEC, key, 1, 200);
    }

    @Test
    void serverSpecHoldsTheProcessorRunTime() {
        String key = "processor.base_run_time_ticks";
        assertEquals(4800, valueSpec(NublarConfig.SERVER_SPEC, key).getDefault());
        assertRange(NublarConfig.SERVER_SPEC, key, 1, 32_767);
    }

    @Test
    void labSpeedUsesTheServerRangeAndFallsBackToOne() {
        String path = "machines.speed_factor";
        assertFalse(NublarConfig.COMMON_SPEC.getSpec().contains(path));
        assertFalse(NublarConfig.CLIENT_SPEC.getSpec().contains(path));
        var value = valueSpec(NublarConfig.SERVER_SPEC, path);
        assertEquals(1.0, (double) value.getDefault(), TOLERANCE);
        ModConfigSpec.Range<Double> range = value.getRange();
        assertEquals(0.1, range.getMin(), TOLERANCE);
        assertEquals(10.0, range.getMax(), TOLERANCE);
        assertEquals(1.0, NublarConfig.labSpeed(), TOLERANCE);
        var config = defaults(NublarConfig.SERVER_SPEC);
        config.set(path, 1.5);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(config));
        try {
            assertEquals(1.5, NublarConfig.labSpeed(), TOLERANCE);
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
        assertEquals(1.0, NublarConfig.labSpeed(), TOLERANCE);
    }

    @Test
    void processorKeysHaveTheirServerDefaultsAndRanges() {
        var rounding = valueSpec(NublarConfig.SERVER_SPEC, "processor.rounding");
        assertEquals(DnaRounding.WHOLE, rounding.getDefault());
        for (String mode : List.of("NONE", "HALF", "WHOLE")) {
            assertTrue(rounding.test(mode), mode);
        }
        assertFalse(rounding.test("UNKNOWN"));

        assertProcessorInt("run_time_ticks.iron", 3600, 1, 32_767);
        assertProcessorInt("run_time_ticks.gold", 2400, 1, 32_767);
        assertProcessorInt("run_time_ticks.diamond", 1200, 1, 32_767);
        assertProcessorInt("tank_buckets.base", 2, 1, 32);
        assertProcessorInt("tank_buckets.iron", 3, 1, 32);
        assertProcessorInt("tank_buckets.gold", 4, 1, 32);
        assertProcessorInt("tank_buckets.diamond", 8, 1, 32);
        assertProcessorInt("tank_buckets.netherite", 12, 1, 32);
        assertServerYield("processor.filter_boost.iron", 0.15, 10.0);
        assertServerYield("processor.filter_boost.gold", 0.20, 10.0);
        assertServerYield("processor.filter_boost.diamond", 0.25, 10.0);
        assertProcessorInt("filter_durability.iron", 150, 1, 100_000);
        assertProcessorInt("filter_durability.gold", 250, 1, 100_000);
        assertProcessorInt("filter_durability.diamond", 500, 1, 100_000);
        assertProcessorInt("water_per_run_mb", 250, 0, 32_000);
        assertProcessorInt("byproduct_weight.sand", 35, 0, 1_000_000);
        assertProcessorInt("byproduct_weight.gravel", 35, 0, 1_000_000);
        assertProcessorInt("byproduct_weight.iron_nugget", 13, 0, 1_000_000);
        assertProcessorInt("byproduct_weight.gold_nugget", 12, 0, 1_000_000);
        assertProcessorInt("byproduct_weight.diamond", 1, 0, 1_000_000);
    }

    private static void assertProcessorInt(String key, int expected, int min, int max) {
        String path = "processor." + key;
        assertEquals(expected, valueSpec(NublarConfig.SERVER_SPEC, path).getDefault());
        assertRange(NublarConfig.SERVER_SPEC, path, min, max);
    }

    @Test
    void processorGettersUseDefaultsBeforeTheServerFileLoads() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
        int[] ticks = {4800, 3600, 2400, 1200};
        for (int tier = 0; tier < ticks.length; tier++) {
            assertEquals(ticks[tier], NublarConfig.processorRunTimeTicks(tier));
        }
        int[] capacities = {2000, 3000, 4000, 8000, 12_000};
        for (int tier = 0; tier < capacities.length; tier++) {
            assertEquals(capacities[tier], NublarConfig.processorTankMb(tier));
        }
        double[] boosts = {0.15, 0.20, 0.25};
        int[] runs = {150, 250, 500};
        for (int tier = 1; tier <= runs.length; tier++) {
            assertEquals(boosts[tier - 1], NublarConfig.processorFilterBoost(tier), TOLERANCE);
            assertEquals(runs[tier - 1], NublarConfig.processorFilterDurability(tier));
        }
        assertEquals(DnaRounding.WHOLE, NublarConfig.processorRounding());
        assertEquals(250, NublarConfig.processorWaterPerRunMb());
    }

    @Test
    void theDefaultWeightsAddUpTo96() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
        int[] expected = {35, 35, 13, 12, 1};
        int total = 0;
        for (int index = 0; index < ByproductTable.COUNT; index++) {
            int weight = NublarConfig.processorByproductWeight(index);
            assertEquals(expected[index], weight);
            total += weight;
        }
        assertEquals(96, total);
    }

    @Test
    void rejectsByproductIndexesOutsideTheTable() {
        assertThrows(IndexOutOfBoundsException.class,
                () -> NublarConfig.processorByproductWeight(-1));
        assertThrows(IndexOutOfBoundsException.class,
                () -> NublarConfig.processorByproductWeight(ByproductTable.COUNT));
    }

    @Test
    void anOlderServerConfigGainsTheNetheriteTankDefault() {
        var config = defaults(NublarConfig.SERVER_SPEC);
        config.set("processor.tank_buckets.diamond", 32);
        config.remove("processor.tank_buckets.netherite");

        NublarConfig.SERVER_SPEC.correct(config);

        assertEquals(12, config.getInt("processor.tank_buckets.netherite"));
        assertEquals(32, config.getInt("processor.tank_buckets.diamond"));
    }

    @Test
    void processorGettersReadTheLoadedServerValues() {
        var config = defaults(NublarConfig.SERVER_SPEC);
        config.set("processor.rounding", "HALF");
        config.set("processor.base_run_time_ticks", 1200);
        config.set("processor.run_time_ticks.gold", 3600);
        config.set("processor.tank_buckets.iron", 32);
        config.set("processor.tank_buckets.netherite", 1);
        config.set("processor.filter_boost.diamond", 0.20);
        config.set("processor.filter_durability.gold", 150);
        config.set("processor.water_per_run_mb", 0);
        config.set("processor.byproduct_weight.sand", 0);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(config));
        try {
            assertEquals(DnaRounding.HALF, NublarConfig.processorRounding());
            assertEquals(1200, NublarConfig.processorRunTimeTicks(0));
            assertEquals(3600, NublarConfig.processorRunTimeTicks(2));
            assertEquals(32_000, NublarConfig.processorTankMb(1));
            assertEquals(1000, NublarConfig.processorTankMb(4));
            assertEquals(0.20, NublarConfig.processorFilterBoost(3), TOLERANCE);
            assertEquals(150, NublarConfig.processorFilterDurability(2));
            assertEquals(0, NublarConfig.processorWaterPerRunMb());
            assertEquals(0, NublarConfig.processorByproductWeight(ByproductTable.SAND));
            assertEquals(35, NublarConfig.processorByproductWeight(ByproductTable.GRAVEL));
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    @Test
    void processorGettersRejectTiersOutsideTheirRange() {
        for (int tier : new int[]{-1, 4}) {
            assertThrows(IndexOutOfBoundsException.class,
                    () -> NublarConfig.processorRunTimeTicks(tier));
        }
        for (int tier : new int[]{-1, 5}) {
            assertThrows(IndexOutOfBoundsException.class,
                    () -> NublarConfig.processorTankMb(tier));
        }
        for (int tier : new int[]{0, 4}) {
            assertThrows(IndexOutOfBoundsException.class,
                    () -> NublarConfig.processorFilterBoost(tier));
            assertThrows(IndexOutOfBoundsException.class,
                    () -> NublarConfig.processorFilterDurability(tier));
        }
    }

    /** A client ticks a Processor too, also before it has the server file. */
    @Test
    void theRunTimeIsTheDefaultWhileTheServerFileIsNotLoaded() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);

        assertEquals(4800, NublarConfig.processorBaseRunTimeTicks());
    }

    /** The key's old place: the loader removes the section at the next start and logs it. */
    @Test
    void anOldRunTimeKeyInTheCommonFileIsRemoved() {
        CommentedConfig config = defaults(NublarConfig.COMMON_SPEC);
        config.set("processor.base_run_time_ticks", 200);

        assertFalse(NublarConfig.COMMON_SPEC.isCorrect(config));
        NublarConfig.COMMON_SPEC.correct(config);
        assertFalse(config.contains("processor"));
    }

    @Test
    void aValueOutsideItsRangeIsClampedAndAWrongTypeTakesTheDefault() {
        assertEquals(1, correctedRunTime(-5));
        assertEquals(32_767, correctedRunTime(100_000));
        assertEquals(4800, correctedRunTime("fast"));
    }

    /**
     * The key paths come from the specs, not from a list in this test, so a new key without a row
     * in {@code docs/config-reference.md} fails here.
     */
    @Test
    void everyKeyHasARowInTheConfigReference() throws IOException {
        Set<String> missingCommon = new TreeSet<>(keysOf(NublarConfig.COMMON_SPEC));
        missingCommon.removeAll(rowKeys(NublarConfig.COMMON_FILE));
        assertEquals(Set.of(), missingCommon,
                "keys of " + NublarConfig.COMMON_FILE + " with no row in the config reference");

        Set<String> missingServer = new TreeSet<>(keysOf(NublarConfig.SERVER_SPEC));
        missingServer.removeAll(rowKeys(NublarConfig.SERVER_FILE));
        assertEquals(Set.of(), missingServer,
                "keys of " + NublarConfig.SERVER_FILE + " with no row in the config reference");

        Set<String> missingClient = new TreeSet<>(keysOf(NublarConfig.CLIENT_SPEC));
        missingClient.removeAll(rowKeys(NublarConfig.CLIENT_FILE));
        assertEquals(Set.of(), missingClient,
                "keys of " + NublarConfig.CLIENT_FILE + " with no row in the config reference");
    }

    @Test
    void everyRowOfTheConfigReferenceNamesARealKey() throws IOException {
        Set<String> unknownCommon = new TreeSet<>(rowKeys(NublarConfig.COMMON_FILE));
        unknownCommon.removeAll(keysOf(NublarConfig.COMMON_SPEC));
        assertEquals(Set.of(), unknownCommon,
                "rows of the " + NublarConfig.COMMON_FILE + " table that name no key");

        Set<String> unknownServer = new TreeSet<>(rowKeys(NublarConfig.SERVER_FILE));
        unknownServer.removeAll(keysOf(NublarConfig.SERVER_SPEC));
        assertEquals(Set.of(), unknownServer,
                "rows of the " + NublarConfig.SERVER_FILE + " table that name no key");

        Set<String> unknownClient = new TreeSet<>(rowKeys(NublarConfig.CLIENT_FILE));
        unknownClient.removeAll(keysOf(NublarConfig.CLIENT_SPEC));
        assertEquals(Set.of(), unknownClient,
                "rows of the " + NublarConfig.CLIENT_FILE + " table that name no key");
    }

    @Test
    void unknownWorldgenSwitchIsOn() {
        assertTrue(NublarConfig.worldgenSwitch("no_such_switch"));
    }

    /**
     * Worldgen asks once per chunk, so a typo in a switch name must not log once per chunk. The
     * names are new on each run: the set of logged names lasts as long as the JVM.
     */
    @Test
    void anUnknownWorldgenSwitchWarnsOncePerName() {
        String typo = "fossil_ore_typo_" + UUID.randomUUID();
        String otherTypo = "amber_ore_typo_" + UUID.randomUUID();
        List<String> log = new ArrayList<>();

        assertTrue(NublarConfig.worldgenSwitch(typo, log::add));
        assertTrue(NublarConfig.worldgenSwitch(typo, log::add));
        assertEquals(1, log.size(), "one line per unknown name: " + log);
        assertTrue(log.getFirst().contains(typo), log.getFirst());

        NublarConfig.worldgenSwitch(otherTypo, log::add);
        assertEquals(2, log.size(), "another unknown name logs its own line: " + log);
    }

    @Test
    void theLoadedFileValuesReachTheGetters() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("features.breeding", false);
        common.set("worldgen.fossil_ore", false);
        common.set("fossils.column_bottom_y", -10);
        common.set("fossils.column_top_y", 60);
        common.set("fossils.periods.jurassic.length_my", 30);
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        server.set("fossils.qualities.pristine.dna_yield", 18.0);
        server.set("fossils.special_piece_yield_multiplier", 2.0);
        server.set("scan.fence_sensor_interval_ticks", 40);
        server.set("processor.base_run_time_ticks", 1200);
        server.set("needs.carcass_ticks", 600);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(server));
        try {
            assertEquals(1200, NublarConfig.processorBaseRunTimeTicks());
            assertEquals(600, NublarConfig.species().carcassTicks());
            assertFalse(NublarConfig.breedingEnabledInFile());
            assertFalse(NublarConfig.worldgenSwitch(NublarConfig.FOSSIL_ORE_SWITCH));
            assertEquals(-10, NublarConfig.fossilColumnBottomY());
            assertEquals(60, NublarConfig.fossilColumnTopY());
            assertEquals(List.of(Map.entry("carboniferous", 60), Map.entry("jurassic", 30),
                    Map.entry("cretaceous", 79)), NublarConfig.periodLengthsOldestFirst());
            assertEquals(40, NublarConfig.fenceSensorScanIntervalTicks());
            assertEquals(2.0, NublarConfig.specialPieceYieldMultiplier(), TOLERANCE);
            assertEquals(18.0, NublarConfig.getQuality("pristine").yieldPercent(), TOLERANCE);
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    /** One factor per upgrade tier 1 to 3, each 1.0 to 2.0; a broken list takes the default. */
    @Test
    void theRunCostFactorHoldsThreeFactorsFromOneToTwo() {
        String key = "power.run_cost_factor";
        assertEquals(List.of(1.05, 1.10, 1.15), correctedCommon(key, List.of(1.05, 3.0, 1.15)));
        assertEquals(List.of(1.05, 1.10, 1.15), correctedCommon(key, List.of(1.2, 1.4)));
        assertEquals(List.of(1.05, 1.10, 1.15),
                correctedCommon(key, List.of(1.2, 1.4, 1.6, 1.8)));
        assertEquals(List.of(1.05, 1.10, 1.15), correctedCommon(key, List.of(0.99, 1.4, 1.6)));
        assertEquals(List.of(1.05, 1.10, 1.15),
                correctedCommon(key, List.of(1.2, Double.NaN, 1.6)));
        assertEquals(List.of(1.05, 1.10, 1.15), correctedCommon(key, "fast"));
        assertEquals(List.of(1.0, 1.5, 2.0), correctedCommon(key, List.of(1.0, 1.5, 2.0)));
        // TOML reads "[1, 2, 2]" as whole numbers; they are factors too.
        assertEquals(List.of(1, 2, 2), correctedCommon(key, List.of(1, 2, 2)));
    }

    @Test
    void theRunCostFactorFollowsTheTier() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("power.run_cost_factor", List.of(1.2, 1.4, 1.6));
        common.set("power.machine_base_draw_fe_per_tick", 30);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        try {
            assertEquals(1.0, NublarConfig.runCostFactor(0), TOLERANCE);
            assertEquals(1.2, NublarConfig.runCostFactor(1), TOLERANCE);
            assertEquals(1.4, NublarConfig.runCostFactor(2), TOLERANCE);
            assertEquals(1.6, NublarConfig.runCostFactor(3), TOLERANCE);
            assertEquals(1.6, NublarConfig.runCostFactor(4), TOLERANCE);
            assertThrows(IllegalArgumentException.class, () -> NublarConfig.runCostFactor(-1));
            assertEquals(30, NublarConfig.machineBaseDrawFePerTick());
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theGeneratorPowerValuesReachTheirGetters() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("power.basic_output_fe_per_tick", 300);
        common.set("power.basic_buffer_fe", 45_000);
        common.set("power.overload_trips", false);
        common.set("power.unpowered_run_ticks", 40);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        try {
            assertEquals(300, NublarConfig.basicOutputFePerTick());
            assertEquals(45_000, NublarConfig.basicBufferFe());
            assertFalse(NublarConfig.overloadTrips());
            assertEquals(40, NublarConfig.unpoweredRunTicks());
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    @Test
    void advancedGeneratorSettingsHaveTheirDefaultsAndRanges() {
        assertCommonInt("power.advanced_output_multiplier", 4, 1, 64);
        assertCommonInt("power.advanced_fuel_multiplier", 2, 1, 64);
        assertCommonInt("power.advanced_buffer_fe", 80_000, 0, 10_000_000);
    }

    @Test
    void advancedGeneratorUsesTheConfiguredBasicOutputAndItsOwnSettings() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("power.basic_output_fe_per_tick", 300);
        common.set("power.advanced_output_multiplier", 5);
        common.set("power.advanced_fuel_multiplier", 3);
        common.set("power.advanced_buffer_fe", 95_000);
        withCommonFile(common, () -> {
            assertEquals(1500, NublarConfig.advancedOutputFePerTick());
            assertEquals(3, NublarConfig.advancedFuelMultiplier());
            assertEquals(95_000, NublarConfig.advancedBufferFe());
        });
    }

    @Test
    void theSequencerKeysHaveTheirDefaultsAndRanges() {
        assertEquals(20, commonDefault("sequencer.drive_seconds.hard_drive"));
        assertRange(NublarConfig.COMMON_SPEC, "sequencer.drive_seconds.hard_drive", 1, 3600);
        assertEquals(10, commonDefault("sequencer.drive_seconds.ssd"));
        assertRange(NublarConfig.COMMON_SPEC, "sequencer.drive_seconds.ssd", 1, 3600);
        assertEquals(20, commonDefault("power.machine_draw.sequencer.sequence"));
        assertRange(NublarConfig.COMMON_SPEC, "power.machine_draw.sequencer.sequence", 0, 10_000);
        var damage = valueSpec(NublarConfig.COMMON_SPEC, "sequencer.syringe_damage");
        assertEquals(1.0, (double) damage.getDefault(), TOLERANCE);
        ModConfigSpec.Range<Double> range = damage.getRange();
        assertEquals(0.0, range.getMin(), TOLERANCE);
        assertEquals(1024.0, range.getMax(), TOLERANCE);
    }

    @Test
    void theSequencerValuesReachTheirGetters() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("sequencer.drive_seconds.hard_drive", 12);
        common.set("sequencer.drive_seconds.ssd", 3);
        common.set("power.machine_draw.sequencer.sequence", 35);
        common.set("sequencer.syringe_damage", 2.5);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        try {
            assertEquals(12, NublarConfig.sequencerDriveSeconds("hard_drive"));
            assertEquals(3, NublarConfig.sequencerDriveSeconds("ssd"));
            assertEquals(35, NublarConfig.sequencerSequenceDrawFePerTick());
            assertEquals(2.5, NublarConfig.syringeDamage(), TOLERANCE);
            assertThrows(IllegalArgumentException.class,
                    () -> NublarConfig.sequencerDriveSeconds("floppy"));
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theSynthesisKeysHaveTheirDefaultsAndRanges() {
        Map.of("base", 10, "iron", 7, "gold", 4, "diamond", 2).forEach((chip, minutes) ->
                assertCommonInt("sequencer.synthesis_minutes." + chip, minutes, 1, 27));
        Map.of("base", 20, "iron", 30, "gold", 55, "diamond", 115).forEach((chip, draw) ->
                assertCommonInt("power.machine_draw.sequencer.synthesis." + chip, draw, 0, 10_000));
        assertCommonInt("sequencer.ingredients_per_run.water", 500, 1, 32_000);
        for (String matter : List.of("sugar", "bone_matter", "plant_matter")) {
            assertCommonInt("sequencer.ingredients_per_run." + matter, 8, 1, 99);
        }
        Map.of("base", 16, "iron", 24, "gold", 32, "diamond", 40, "netherite", 48)
                .forEach((tank, units) ->
                        assertCommonInt("sequencer.tank_matter." + tank, units, 1, 99));
        Map.of("base", 1.0, "iron", 1.5, "gold", 2.0, "diamond", 2.5, "netherite", 3.0)
                .forEach(NublarConfigTest::assertSequencerTankBuckets);
    }

    @Test
    void thePrinterKeysHaveTheirDefaultsAndRanges() {
        Map.of("base", 10, "iron", 8, "gold", 6, "diamond", 4).forEach((chip, minutes) ->
                assertCommonInt("printer.minutes." + chip, minutes, 1, 120));
        Map.of("base", 20, "iron", 26, "gold", 37, "diamond", 58).forEach((chip, draw) ->
                assertCommonInt("power.machine_draw.printer." + chip, draw, 0, 10_000));
        assertCommonInt("printer.bone_meal_per_egg", 16, 1, 30);
        String path = "printer.break_chance";
        assertEquals(0.10, (double) commonDefault(path), TOLERANCE, path);
        ModConfigSpec.Range<Double> range = valueSpec(NublarConfig.COMMON_SPEC, path).getRange();
        assertEquals(0.0, range.getMin(), TOLERANCE, path);
        assertEquals(1.0, range.getMax(), TOLERANCE, path);
    }

    @Test
    void thePrinterReadsEachChipAndUsesDiamondAboveTierThree() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        List<String> chips = List.of("base", "iron", "gold", "diamond");
        for (int tier = 0; tier < chips.size(); tier++) {
            common.set("printer.minutes." + chips.get(tier), 12 - tier);
            common.set("power.machine_draw.printer." + chips.get(tier), 50 + tier);
        }
        common.set("printer.break_chance", 0.25);
        common.set("printer.bone_meal_per_egg", 30);
        withCommonFile(common, () -> {
            for (int tier = 0; tier < chips.size(); tier++) {
                assertEquals(12 - tier, NublarConfig.printerMinutes(tier));
                assertEquals(50 + tier, NublarConfig.printerDrawFePerTick(tier));
            }
            assertEquals(9, NublarConfig.printerMinutes(4));
            assertEquals(53, NublarConfig.printerDrawFePerTick(4));
            assertEquals(0.25, NublarConfig.printerBreakChance(), TOLERANCE);
            assertEquals(30, NublarConfig.printerBoneMealPerEgg());
        });
    }

    @Test
    void theIncubatorKeysHaveTheirDefaultsAndRanges() {
        assertServerInt("incubation.minutes", 30, 1, 240);
        assertBulbScale("base", 1.0);
        assertBulbScale("warm", 0.833_333_333_333);
        assertBulbScale("warmer", 0.666_666_666_667);
        assertBulbScale("hot", 0.5);
        Map.of("none", 100, "small", 150, "large", 200).forEach((container, units) ->
                assertServerInt("incubation.plant_matter." + container, units, 1, 10_000));
        assertServerInt("incubation.plant_matter_per_minute", 2, 0, 1200);
        assertServerInt("incubation.stall_death_minutes", 5, 1, 120);
        assertServerInt("incubation.arm_turn_interval_ticks", 6000, 20, 72_000);
        Map.of("base", 9, "warm", 11, "warmer", 13, "hot", 15).forEach((lamp, level) ->
                assertServerInt("incubation.light_level." + lamp, level, 0, 15));
        Map.of("base", 20, "warm", 25, "warmer", 33, "hot", 46).forEach((lamp, draw) ->
                assertCommonInt("power.machine_draw.incubator." + lamp, draw, 0, 10_000));
    }

    private static void assertServerInt(String path, int expected, int min, int max) {
        assertEquals(expected, valueSpec(NublarConfig.SERVER_SPEC, path).getDefault(), path);
        assertRange(NublarConfig.SERVER_SPEC, path, min, max);
    }

    private static void assertBulbScale(String lamp, double expected) {
        String path = "incubation.bulb_scale." + lamp;
        var value = valueSpec(NublarConfig.SERVER_SPEC, path);
        assertEquals(expected, (double) value.getDefault(), TOLERANCE, path);
        ModConfigSpec.Range<Double> range = value.getRange();
        assertEquals(0.05, range.getMin(), TOLERANCE, path);
        assertEquals(4.0, range.getMax(), TOLERANCE, path);
    }

    /** A client asks for these values too, also before it has the server file. */
    @Test
    void theIncubatorGettersUseDefaultsBeforeTheServerFileLoads() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
        assertEquals(30, NublarConfig.incubationMinutes());
        assertEquals(0.5, NublarConfig.incubationBulbScale(3), TOLERANCE);
        assertEquals(100, NublarConfig.incubationPlantMatter(0));
        assertEquals(2, NublarConfig.incubationPlantMatterPerMinute());
        assertEquals(5, NublarConfig.incubationStallDeathMinutes());
        assertEquals(6000, NublarConfig.incubationArmTurnIntervalTicks());
        assertEquals(9, NublarConfig.incubationLightLevel(0));
    }

    @Test
    void theIncubatorReadsEachTierAndUsesTheLastAboveIt() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        List<String> lamps = List.of("base", "warm", "warmer", "hot");
        for (int tier = 0; tier < lamps.size(); tier++) {
            common.set("power.machine_draw.incubator." + lamps.get(tier), 60 + tier);
            server.set("incubation.bulb_scale." + lamps.get(tier), 2.0 + tier / 4.0);
            server.set("incubation.light_level." + lamps.get(tier), 3 + tier);
        }
        List<String> containers = List.of("none", "small", "large");
        for (int tier = 0; tier < containers.size(); tier++) {
            server.set("incubation.plant_matter." + containers.get(tier), 10 + tier);
        }
        server.set("incubation.minutes", 7);
        server.set("incubation.plant_matter_per_minute", 8);
        server.set("incubation.stall_death_minutes", 9);
        server.set("incubation.arm_turn_interval_ticks", 200);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(server));
        try {
            withCommonFile(common, () -> {
                for (int tier = 0; tier <= lamps.size(); tier++) {
                    int read = Math.min(tier, 3);
                    assertEquals(60 + read, NublarConfig.incubatorDrawFePerTick(tier));
                    assertEquals(2.0 + read / 4.0, NublarConfig.incubationBulbScale(tier),
                            TOLERANCE);
                    assertEquals(3 + read, NublarConfig.incubationLightLevel(tier));
                }
            });
            for (int tier = 0; tier <= containers.size(); tier++) {
                assertEquals(10 + Math.min(tier, 2), NublarConfig.incubationPlantMatter(tier));
            }
            assertEquals(7, NublarConfig.incubationMinutes());
            assertEquals(8, NublarConfig.incubationPlantMatterPerMinute());
            assertEquals(9, NublarConfig.incubationStallDeathMinutes());
            assertEquals(200, NublarConfig.incubationArmTurnIntervalTicks());
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    private static void assertCommonInt(String path, int expected, int min, int max) {
        assertEquals(expected, commonDefault(path), path);
        assertRange(NublarConfig.COMMON_SPEC, path, min, max);
    }

    private static void assertSequencerTankBuckets(String tank, double expected) {
        String path = "sequencer.tank_buckets." + tank;
        assertEquals(expected, (double) commonDefault(path), TOLERANCE, path);
        ModConfigSpec.Range<Double> range = valueSpec(NublarConfig.COMMON_SPEC, path).getRange();
        assertEquals(0.5, range.getMin(), TOLERANCE, path);
        assertEquals(32.0, range.getMax(), TOLERANCE, path);
    }

    @Test
    void theFourBaseMachinesDrawOneHundredFePerTick() {
        withCommonFile(defaults(NublarConfig.COMMON_SPEC), () -> assertEquals(100,
                3 * NublarConfig.machineBaseDrawFePerTick()
                        + NublarConfig.sequencerSequenceDrawFePerTick()
                        + NublarConfig.sequencerSynthesisDrawFePerTick(0)));
    }

    @Test
    void eachChipHasItsMinutesAndItsDraw() {
        int[] minutes = {10, 7, 4, 2};
        int[] draws = {20, 30, 55, 115};
        withCommonFile(defaults(NublarConfig.COMMON_SPEC), () -> {
            for (int tier = 0; tier < minutes.length; tier++) {
                assertEquals(minutes[tier], NublarConfig.sequencerSynthesisMinutes(tier));
                assertEquals(draws[tier], NublarConfig.sequencerSynthesisDrawFePerTick(tier));
            }
            assertEquals(2, NublarConfig.sequencerSynthesisMinutes(4), "above the last chip");
            assertEquals(115, NublarConfig.sequencerSynthesisDrawFePerTick(4));
            assertThrows(IndexOutOfBoundsException.class,
                    () -> NublarConfig.sequencerSynthesisMinutes(-1));
        });
    }

    @Test
    void eachSequencerTankHoldsItsWaterAndItsMatter() {
        int[] waterMb = {1000, 1500, 2000, 2500, 3000};
        int[] matter = {16, 24, 32, 40, 48};
        withCommonFile(defaults(NublarConfig.COMMON_SPEC), () -> {
            for (int tier = 0; tier < waterMb.length; tier++) {
                assertEquals(waterMb[tier], NublarConfig.sequencerTankWaterMb(tier));
                assertEquals(matter[tier], NublarConfig.sequencerTankMatter(tier));
            }
            assertEquals(3000, NublarConfig.sequencerTankWaterMb(5), "above the last tank");
            assertEquals(48, NublarConfig.sequencerTankMatter(5));
        });
    }

    @Test
    void theSynthesisTiersReadTheirOwnFileValues() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("sequencer.synthesis_minutes.iron", 9);
        common.set("power.machine_draw.sequencer.synthesis.gold", 77);
        common.set("sequencer.tank_buckets.base", 1.2346);
        common.set("sequencer.tank_matter.diamond", 45);
        withCommonFile(common, () -> {
            assertEquals(9, NublarConfig.sequencerSynthesisMinutes(1));
            assertEquals(77, NublarConfig.sequencerSynthesisDrawFePerTick(2));
            assertEquals(1235, NublarConfig.sequencerTankWaterMb(0), "rounded to whole mB");
            assertEquals(45, NublarConfig.sequencerTankMatter(3));
        });
    }

    @Test
    void theUsePerRunIsTheFileValueUpToTheBaseTank() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("sequencer.ingredients_per_run.water", 750);
        common.set("sequencer.ingredients_per_run.sugar", 3);
        common.set("sequencer.ingredients_per_run.bone_matter", 4);
        common.set("sequencer.ingredients_per_run.plant_matter", 5);
        withCommonFile(common, () -> {
            assertEquals(750, NublarConfig.sequencerWaterPerRunMb());
            assertEquals(3, NublarConfig.sequencerSugarPerRun());
            assertEquals(4, NublarConfig.sequencerBoneMatterPerRun());
            assertEquals(5, NublarConfig.sequencerPlantMatterPerRun());
        });

        common.set("sequencer.tank_buckets.base", 0.7);
        common.set("sequencer.tank_matter.base", 2);
        withCommonFile(common, () -> {
            assertEquals(700, NublarConfig.sequencerWaterPerRunMb());
            assertEquals(2, NublarConfig.sequencerSugarPerRun());
            assertEquals(2, NublarConfig.sequencerBoneMatterPerRun());
            assertEquals(2, NublarConfig.sequencerPlantMatterPerRun());
        });
    }

    /** Runs the checks while {@code common} is the loaded common file. */
    private static void withCommonFile(CommentedConfig common, Runnable checks) {
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        try {
            checks.run();
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theScreenKeysHaveTheirDefaultsAndValues() {
        assertEquals(false,
                valueSpec(NublarConfig.CLIENT_SPEC, "screen.reduced_motion").getDefault());
        assertEquals("standard",
                valueSpec(NublarConfig.CLIENT_SPEC, "screen.contrast").getDefault());
        assertEquals("standard", correctedClient("screen.contrast", "loud"));
        assertEquals("medium", correctedClient("screen.contrast", "medium"));
        assertEquals("high", correctedClient("screen.contrast", "high"));
    }

    @Test
    void theScreenValuesReachTheirGetters() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("screen.reduced_motion", true);
        client.set("screen.contrast", "high");
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(client));
        try {
            assertTrue(NublarConfig.screenReducedMotion());
            assertEquals("high", NublarConfig.screenContrast());
        } finally {
            NublarConfig.CLIENT_SPEC.acceptConfig(null);
        }
    }

    @Test
    void clientSpecHoldsEveryKeyWithItsDefault() {
        String key = "machines.renderer_view_distance";
        assertEquals(Set.of("config_version", key, "hover_box.enabled", "hover_box.offset_x",
                "hover_box.offset_y",
                "status_display.enabled", "status_display.range", "names.full_species_names",
                "screen.reduced_motion", "screen.contrast", "render.bake_cache_size",
                "render.bake_edited_ceiling", "detail.added_gap_blocks", "debug.render_counts",
                "vehicles.body_movement",
                "vehicles.driver_hands", "vehicles.driver_view_tilt", "vehicles.view_shake",
                "vehicles.view_recentre", "vehicles.fov_change", "vehicles.headlight_beam",
                "vehicles.headlight_soft_light", "vehicles.headlight_real_light",
                "vehicles.headlight_cars", "vehicles.tail_light_glow", "vehicles.drift_smoke",
                "vehicles.tyre_marks", "vehicles.slipstream_lines", "vehicles.slipstream_sound",
                "vehicles.slipstream_view", "vehicles.key_list", "vehicles.speed_display"),
                keysOf(NublarConfig.CLIENT_SPEC));
        assertEquals(48, valueSpec(NublarConfig.CLIENT_SPEC, key).getDefault());
        assertRange(NublarConfig.CLIENT_SPEC, key, 16, 128);
    }

    /** The config screen shows a raw key where the language file has no name for it. */
    @Test
    void everyKeyAndSectionHasANameForTheConfigScreen() throws IOException {
        String names = Files.readString(RepositoryFiles.resolve(EN_US_IN_REPOSITORY),
                StandardCharsets.UTF_8);
        Set<String> unnamed = new TreeSet<>();
        for (ModConfigSpec spec : List.of(NublarConfig.COMMON_SPEC, NublarConfig.SERVER_SPEC,
                NublarConfig.CLIENT_SPEC)) {
            for (String key : keysOf(spec)) {
                for (String part : key.split("\\.")) {
                    if (!names.contains("\"projectnublar.configuration." + part + "\":")) {
                        unnamed.add(part);
                    }
                }
            }
        }
        assertEquals(Set.of(), unnamed, "run :neoforge:runData");
    }

    @Test
    void theStatusDisplayKeysHaveTheirDefaultsAndRange() {
        assertEquals(true,
                valueSpec(NublarConfig.CLIENT_SPEC, "status_display.enabled").getDefault());
        assertEquals(12, valueSpec(NublarConfig.CLIENT_SPEC, "status_display.range").getDefault());
        assertRange(NublarConfig.CLIENT_SPEC, "status_display.range", 1, 32);
    }

    @Test
    void theStatusDisplayValuesReachTheirGetters() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("status_display.enabled", false);
        client.set("status_display.range", 20);
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(client));
        try {
            assertFalse(NublarConfig.statusDisplayEnabled());
            assertEquals(20, NublarConfig.statusDisplayRange());
        } finally {
            NublarConfig.CLIENT_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theToggleFlipsTheStatusDisplayInTheFile() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(client));
        try {
            assertFalse(NublarConfig.toggleStatusDisplay());
            assertFalse(NublarConfig.statusDisplayEnabled());
            assertEquals(false, client.get("status_display.enabled"));
            assertTrue(NublarConfig.toggleStatusDisplay());
            assertTrue(NublarConfig.statusDisplayEnabled());
            assertEquals(true, client.get("status_display.enabled"));
        } finally {
            NublarConfig.CLIENT_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theClientFileValueReachesItsGetter() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("machines.renderer_view_distance", 64);
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(client));
        try {
            assertEquals(64, NublarConfig.machineRendererViewDistance());
        } finally {
            NublarConfig.CLIENT_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theSpeciesNameKeyShowsTheGenusUntilTheFileSaysFull() {
        assertEquals(false,
                valueSpec(NublarConfig.CLIENT_SPEC, "names.full_species_names").getDefault());
        assertFalse(NublarConfig.fullSpeciesNames(), "no client file loaded");

        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("names.full_species_names", true);
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(client));
        try {
            assertTrue(NublarConfig.fullSpeciesNames());
        } finally {
            NublarConfig.CLIENT_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theHoverBoxKeysHaveTheirDefaultsAndRanges() {
        assertEquals(true, valueSpec(NublarConfig.CLIENT_SPEC, "hover_box.enabled").getDefault());
        assertEquals(8, valueSpec(NublarConfig.CLIENT_SPEC, "hover_box.offset_x").getDefault());
        assertEquals(8, valueSpec(NublarConfig.CLIENT_SPEC, "hover_box.offset_y").getDefault());
        assertRange(NublarConfig.CLIENT_SPEC, "hover_box.offset_x", -200, 200);
        assertRange(NublarConfig.CLIENT_SPEC, "hover_box.offset_y", -200, 200);
    }

    @Test
    void theHoverBoxValuesReachTheirGetters() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("hover_box.enabled", false);
        client.set("hover_box.offset_x", -12);
        client.set("hover_box.offset_y", 30);
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(client));
        try {
            assertFalse(NublarConfig.hoverBoxEnabled());
            assertEquals(-12, NublarConfig.hoverBoxOffsetX());
            assertEquals(30, NublarConfig.hoverBoxOffsetY());
        } finally {
            NublarConfig.CLIENT_SPEC.acceptConfig(null);
        }
    }

    @Test
    void theEditingValuesReachTheirSnapshots() {
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        server.set("editing.edit_threshold", 60);
        server.set("editing.donor_slot_thresholds", List.of(40, 60, 90));
        server.set("editing.variation_percent", 3.0);
        server.set("editing.risk.tradeoff.per_edit", 7.0);
        server.set("editing.risk_behaviour.loner_group_max", 2);
        server.set("editing.jump.max_height", 3.5);
        server.set("editing.immunity_immune_at", 80);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(server));
        try {
            EditingConfig editing = NublarConfig.editing();
            assertEquals(60, editing.gates().editThreshold());
            assertEquals(List.of(40, 60, 90), editing.gates().donorSlotThresholds());
            assertEquals(3.0, editing.gates().variationPercent(), TOLERANCE);
            assertEquals(50, editing.gates().cloneThreshold());
            assertEquals(7.0, editing.risk().tradeOffPerEdit(), TOLERANCE);
            assertEquals(2, editing.risk().lonerGroupMax());
            assertEquals(3.5, editing.jumpMaxHeight(), TOLERANCE);
            assertEquals(80, editing.immunityImmuneAt());
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    /** Runs the load-time correction on a common file whose {@code path} is {@code value}. */
    private static Object correctedCommon(String path, Object value) {
        CommentedConfig config = defaults(NublarConfig.COMMON_SPEC);
        config.set(path, value);
        NublarConfig.COMMON_SPEC.correct(config);
        return config.get(path);
    }

    /** Runs the load-time correction on a client file whose {@code path} is {@code value}. */
    private static Object correctedClient(String path, Object value) {
        CommentedConfig config = defaults(NublarConfig.CLIENT_SPEC);
        config.set(path, value);
        NublarConfig.CLIENT_SPEC.correct(config);
        return config.get(path);
    }

    /** Every key of the spec as a dotted path, such as {@code scan.fence_sensor_interval_ticks}. */
    private static Set<String> keysOf(ModConfigSpec spec) {
        Set<String> keys = new TreeSet<>();
        collectKeys(spec.getSpec(), "", keys);
        return keys;
    }

    private static void collectKeys(UnmodifiableConfig section, String prefix, Set<String> keys) {
        for (Map.Entry<String, Object> entry : section.valueMap().entrySet()) {
            String path = prefix + entry.getKey();
            if (entry.getValue() instanceof UnmodifiableConfig child) {
                collectKeys(child, path + ".", keys);
            } else {
                keys.add(path);
            }
        }
    }

    /**
     * A changed table header under one heading fails, and the search does not go on to the table
     * under the next heading.
     */
    @Test
    void theTableSearchStopsAtTheNextHeading() {
        List<String> page = List.of("## `config/first.toml`", "",
                "| Key | Default |", "| --- | --- |", "| `first.key` | `1` |", "",
                "## `config/second.toml`", "",
                TABLE_HEADER, "| --- | --- | --- | --- | --- |",
                "| `second.key` | `2` | int | 11.1 | M0.B00 |");

        assertThrows(AssertionFailedError.class,
                () -> tableKeys(page, "## `config/first.toml`"));
    }

    @Test
    void aRepeatedKeyRowFails() {
        String heading = "## `config/first.toml`";
        List<String> page = List.of(heading, "", TABLE_HEADER, "| --- | --- | --- | --- | --- |",
                "| `first.key` | `1` | int | 11.1 | M0.B00 |",
                "| `first.key` | `2` | int | 11.1 | M0.B00 |");

        assertThrows(AssertionFailedError.class, () -> tableKeys(page, heading));
    }

    /** The keys of the table under the heading of {@code fileName} in the config reference. */
    private static Set<String> rowKeys(String fileName) throws IOException {
        Path page = RepositoryFiles.resolve(REFERENCE_IN_REPOSITORY);
        assertTrue(Files.isRegularFile(page), "no config reference at " + page);
        return tableKeys(Files.readAllLines(page, StandardCharsets.UTF_8),
                "## `config/" + fileName + "`");
    }

    /**
     * The keys in the first column of the table under {@code heading} in {@code lines}. The
     * search for the table header stops at the next {@code ## } heading, so a changed header
     * cannot make it read the next section's table. The table ends at the first line that does
     * not start with a bar. A key in two rows fails.
     */
    private static Set<String> tableKeys(List<String> lines, String heading) {
        int headingLine = lines.indexOf(heading);
        assertTrue(headingLine >= 0, "the config reference has no heading " + heading);
        int header = headingLine + 1;
        while (header < lines.size() && !lines.get(header).equals(TABLE_HEADER)
                && !lines.get(header).startsWith(SECTION_HEADING)) {
            header++;
        }
        assertTrue(header < lines.size() && lines.get(header).equals(TABLE_HEADER),
                "no table header " + TABLE_HEADER + " under " + heading
                        + " before the next heading");
        Set<String> keys = new TreeSet<>();
        // The line after the header is the separator line.
        for (int i = header + 2; i < lines.size() && lines.get(i).startsWith("|"); i++) {
            Matcher key = KEY_CELL.matcher(lines.get(i));
            assertTrue(key.find(), "row " + (i + 1) + " has no key in backticks: " + lines.get(i));
            assertTrue(keys.add(key.group(1)),
                    "row " + (i + 1) + " repeats the key " + key.group(1) + " under " + heading);
        }
        assertFalse(keys.isEmpty(), "the table under " + heading + " has no row");
        return keys;
    }

    private static Object commonDefault(String path) {
        return valueSpec(NublarConfig.COMMON_SPEC, path).getDefault();
    }

    private static ModConfigSpec.ValueSpec valueSpec(ModConfigSpec spec, String path) {
        Object entry = spec.getSpec().get(path);
        return assertInstanceOf(ModConfigSpec.ValueSpec.class, entry,
                path + " is not a key of the spec");
    }

    private static void assertPeriod(String period, int lengthMy) {
        String base = "fossils.periods." + period + ".";
        assertEquals(lengthMy, commonDefault(base + "length_my"), base + "length_my");
        assertRange(NublarConfig.COMMON_SPEC, base + "length_my", 1, 1000);
    }

    private static void assertQuality(String quality, int weight, double dnaYield) {
        String base = "fossils.qualities." + quality + ".";
        assertEquals(weight, commonDefault(base + "weight"), base + "weight");
        assertServerYield(base + "dna_yield", dnaYield, 100.0);
    }

    private static void assertServerYield(String key, double expected, double max) {
        assertFalse(NublarConfig.COMMON_SPEC.getSpec().contains(key), key);
        var value = valueSpec(NublarConfig.SERVER_SPEC, key);
        assertEquals(expected, (double) value.getDefault(), TOLERANCE, key);
        ModConfigSpec.Range<Double> range = value.getRange();
        assertEquals(0.0, range.getMin(), TOLERANCE, key);
        assertEquals(max, range.getMax(), TOLERANCE, key);
    }

    private static void assertRange(ModConfigSpec spec, String path, int min, int max) {
        ModConfigSpec.Range<Integer> range = valueSpec(spec, path).getRange();
        assertEquals(min, range.getMin(), path);
        assertEquals(max, range.getMax(), path);
    }

    /** A file with every key at its default, as a loader writes it for a missing file. */
    private static CommentedConfig defaults(ModConfigSpec spec) {
        CommentedConfig config = CommentedConfig.inMemory();
        spec.correct(config);
        return config;
    }

    /** Runs the load-time correction on a file whose run time is {@code value}. */
    private static Object correctedRunTime(Object value) {
        CommentedConfig config = defaults(NublarConfig.SERVER_SPEC);
        config.set("processor.base_run_time_ticks", value);
        NublarConfig.SERVER_SPEC.correct(config);
        return config.get("processor.base_run_time_ticks");
    }
}
