package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The keys, defaults and ranges of the two TOML files, read from the specs without a loader, and
 * the correction that both loaders run on a file when they load it.
 */
class NublarConfigTest {

    private static final double TOLERANCE = 1.0E-9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void commonSpecHoldsEveryKeyWithItsDefault() {
        assertEquals(true, commonDefault("features.breeding"));

        String rex = "fossils.species.tyrannosaurus_rex.";
        assertEquals("biped", commonDefault(rex + "pieces"));
        assertEquals(List.of("tyrannosaurus_skull", "tyrannosaurus_foot", "tyrannosaurus_hand",
                "tyrannosaurus_pelvis"), commonDefault(rex + "special_pieces"));
        assertEquals(List.of(1, 2, 2, 1), commonDefault(rex + "special_weights"));
        assertEquals(1, commonDefault(rex + "weight"));
        assertEquals(List.of("cretaceous"), commonDefault(rex + "periods"));
        assertEquals(List.of("minecraft:desert", "minecraft:forest"),
                commonDefault(rex + "biomes"));

        assertEquals(List.of("ribcage", "bipedal_arm", "bipedal_leg", "tail", "neck"),
                commonDefault("fossils.sets.biped.pieces"));
        assertEquals(List.of(1, 2, 2, 1, 1), commonDefault("fossils.sets.biped.weights"));

        assertPeriod("carboniferous", 2, 20, 0.5);
        assertPeriod("jurassic", -12, 10, 0.4);
        assertPeriod("cretaceous", 40, 56, 0.4);

        assertQuality("fragmented", 40, 5.0);
        assertQuality("poor", 20, 7.5);
        assertQuality("common", 15, 10.0);
        assertQuality("pristine", 4, 30.0);

        assertEquals(true, commonDefault("power.team_reborn_energy_bridge"));
        assertEquals(true, commonDefault("size.use_scale_attribute"));
        assertEquals(4800, commonDefault("processor.base_run_time_ticks"));
        assertRange(NublarConfig.COMMON_SPEC, "processor.base_run_time_ticks", 1, 72_000);
        assertEquals(true, commonDefault("worldgen.fossil_ore"));
    }

    @Test
    void theOldKeyPathsAreGone() {
        List<String> oldPaths =
                List.of("compat", "sets", "periods", "qualities", "fossils.tyrannosaurus_rex");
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
    void aValueOutsideItsRangeIsClampedAndAWrongTypeTakesTheDefault() {
        assertEquals(1, correctedRunTime(-5));
        assertEquals(72_000, correctedRunTime(100_000));
        assertEquals(4800, correctedRunTime("fast"));
    }

    @Test
    void unknownWorldgenSwitchIsOn() {
        assertTrue(NublarConfig.worldgenSwitch("no_such_switch"));
    }

    @Test
    void theLoadedFileValuesReachTheGetters() {
        CommentedConfig common = defaults(NublarConfig.COMMON_SPEC);
        common.set("processor.base_run_time_ticks", 1200);
        common.set("features.breeding", false);
        common.set("worldgen.fossil_ore", false);
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        server.set("scan.fence_sensor_interval_ticks", 40);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(server));
        try {
            assertEquals(1200, NublarConfig.processorBaseRunTimeTicks());
            assertFalse(NublarConfig.breedingEnabledInFile());
            assertFalse(NublarConfig.worldgenSwitch("fossil_ore"));
            assertEquals(40, NublarConfig.fenceSensorScanIntervalTicks());
            assertEquals(30.0, NublarConfig.getQuality("pristine").dnaYield().get(), TOLERANCE);
            assertEquals("cretaceous", NublarConfig.getPeriod(48));
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    private static Object commonDefault(String path) {
        return valueSpec(NublarConfig.COMMON_SPEC, path).getDefault();
    }

    private static ModConfigSpec.ValueSpec valueSpec(ModConfigSpec spec, String path) {
        Object entry = spec.getSpec().get(path);
        return assertInstanceOf(ModConfigSpec.ValueSpec.class, entry,
                path + " is not a key of the spec");
    }

    private static void assertPeriod(String period, int minY, int maxY, double rarity) {
        String base = "fossils.periods." + period + ".";
        assertEquals(minY, commonDefault(base + "min_y"), base + "min_y");
        assertEquals(maxY, commonDefault(base + "max_y"), base + "max_y");
        assertEquals(rarity, (double) commonDefault(base + "rarity_mod"), TOLERANCE,
                base + "rarity_mod");
    }

    private static void assertQuality(String quality, int weight, double dnaYield) {
        String base = "fossils.qualities." + quality + ".";
        assertEquals(weight, commonDefault(base + "weight"), base + "weight");
        assertEquals(dnaYield, (double) commonDefault(base + "dna_yield"), TOLERANCE,
                base + "dna_yield");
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
        CommentedConfig config = defaults(NublarConfig.COMMON_SPEC);
        config.set("processor.base_run_time_ticks", value);
        NublarConfig.COMMON_SPEC.correct(config);
        return config.get("processor.base_run_time_ticks");
    }

    /** A loaded file held in memory; saving does nothing. */
    private record InMemoryConfig(CommentedConfig config) implements IConfigSpec.ILoadedConfig {
        @Override
        public void save() {
            // Nothing to write: the test file has no disk copy.
        }
    }
}
