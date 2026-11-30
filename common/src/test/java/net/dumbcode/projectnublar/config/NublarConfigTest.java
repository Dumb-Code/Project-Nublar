package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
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

        assertEquals(-20, commonDefault("fossils.column_bottom_y"));
        assertRange(NublarConfig.COMMON_SPEC, "fossils.column_bottom_y", -64, 319);
        assertEquals(75, commonDefault("fossils.column_top_y"));
        assertRange(NublarConfig.COMMON_SPEC, "fossils.column_top_y", -64, 319);

        assertPeriod("carboniferous", 2, 20, 0.5, 60);
        assertPeriod("jurassic", -12, 10, 0.4, 56);
        assertPeriod("cretaceous", 40, 56, 0.4, 79);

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
        common.set("processor.base_run_time_ticks", 1200);
        common.set("features.breeding", false);
        common.set("worldgen.fossil_ore", false);
        common.set("fossils.column_bottom_y", -10);
        common.set("fossils.column_top_y", 60);
        common.set("fossils.periods.jurassic.length_my", 30);
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        server.set("scan.fence_sensor_interval_ticks", 40);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(server));
        try {
            assertEquals(1200, NublarConfig.processorBaseRunTimeTicks());
            assertFalse(NublarConfig.breedingEnabledInFile());
            assertFalse(NublarConfig.worldgenSwitch(NublarConfig.FOSSIL_ORE_SWITCH));
            assertEquals(-10, NublarConfig.fossilColumnBottomY());
            assertEquals(60, NublarConfig.fossilColumnTopY());
            assertEquals(List.of(Map.entry("carboniferous", 60), Map.entry("jurassic", 30),
                    Map.entry("cretaceous", 79)), NublarConfig.periodLengthsOldestFirst());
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

    private static void assertPeriod(String period, int minY, int maxY, double rarity,
                                     int lengthMy) {
        String base = "fossils.periods." + period + ".";
        assertEquals(minY, commonDefault(base + "min_y"), base + "min_y");
        assertEquals(maxY, commonDefault(base + "max_y"), base + "max_y");
        assertEquals(rarity, (double) commonDefault(base + "rarity_mod"), TOLERANCE,
                base + "rarity_mod");
        assertEquals(lengthMy, commonDefault(base + "length_my"), base + "length_my");
        assertRange(NublarConfig.COMMON_SPEC, base + "length_my", 1, 1000);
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
}
