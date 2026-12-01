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
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

/**
 * The keys, defaults and ranges of the two TOML files, read from the specs without a loader, and
 * the correction that both loaders run on a file when they load it.
 */
class NublarConfigTest {

    private static final double TOLERANCE = 1.0E-9;
    private static final Path REFERENCE_IN_REPOSITORY = Path.of("docs", "config-reference.md");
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
        assertEquals(List.of(1.05, 1.10, 1.15), commonDefault("power.run_cost_factor"));
        assertEquals(20, commonDefault("power.machine_base_draw_fe_per_tick"));
        assertRange(NublarConfig.COMMON_SPEC, "power.machine_base_draw_fe_per_tick", 0, 10_000);
        assertEquals(true, commonDefault("size.use_scale_attribute"));
        assertEquals(true, commonDefault("worldgen.fossil_ore"));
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
        server.set("scan.fence_sensor_interval_ticks", 40);
        server.set("processor.base_run_time_ticks", 1200);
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
    void clientSpecHoldsEveryKeyWithItsDefault() {
        String key = "machines.renderer_view_distance";
        assertEquals(Set.of(key, "hover_box.enabled", "hover_box.offset_x", "hover_box.offset_y",
                "status_display.enabled", "status_display.range"),
                keysOf(NublarConfig.CLIENT_SPEC));
        assertEquals(48, valueSpec(NublarConfig.CLIENT_SPEC, key).getDefault());
        assertRange(NublarConfig.CLIENT_SPEC, key, 16, 128);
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
    void theStatusDisplayKeysHaveTheirDefaultsAndRange() {
        assertEquals(true,
                valueSpec(NublarConfig.CLIENT_SPEC, "status_display.enabled").getDefault());
        assertEquals(8, valueSpec(NublarConfig.CLIENT_SPEC, "status_display.range").getDefault());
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

    /** Runs the load-time correction on a common file whose {@code path} is {@code value}. */
    private static Object correctedCommon(String path, Object value) {
        CommentedConfig config = defaults(NublarConfig.COMMON_SPEC);
        config.set(path, value);
        NublarConfig.COMMON_SPEC.correct(config);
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
        CommentedConfig config = defaults(NublarConfig.SERVER_SPEC);
        config.set("processor.base_run_time_ticks", value);
        NublarConfig.SERVER_SPEC.correct(config);
        return config.get("processor.base_run_time_ticks");
    }
}
