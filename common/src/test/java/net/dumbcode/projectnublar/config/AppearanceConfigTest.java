package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.RenderKeys;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The keys for the look of a dinosaur: the defaults while no file is loaded, the ranges, and the
 * rules for a cache ceiling below the cache size and for a minimum above its maximum.
 */
class AppearanceConfigTest {
    private static final double TOLERANCE = 1.0E-9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void unload() {
        NublarConfig.CLIENT_SPEC.acceptConfig(null);
        NublarConfig.SERVER_SPEC.acceptConfig(null);
    }

    @Test
    void everyKeyOfF24HasItsDefaultBeforeTheFileLoads() {
        NublarConfig.CLIENT_SPEC.acceptConfig(null);
        NublarConfig.SERVER_SPEC.acceptConfig(null);

        assertEveryGetterGivesItsDefault();
    }

    @Test
    void theDefaultFilesGiveTheDefaults() {
        loadClient(defaults(NublarConfig.CLIENT_SPEC));
        loadServer(defaults(NublarConfig.SERVER_SPEC));

        assertEveryGetterGivesItsDefault();
    }

    private static void assertEveryGetterGivesItsDefault() {
        assertEquals(32, RenderKeys.bakeCacheSize());
        assertEquals(128, RenderKeys.bakeEditedCeiling());
        assertEquals(4.0, RenderKeys.addedGapBlocks(), TOLERANCE);
        assertFalse(RenderKeys.renderCounts());
        assertEquals(0.10, NublarConfig.appearance().yellowTipChance(), TOLERANCE);

        PigmentRates rates = NublarConfig.appearance().pigmentRates();
        assertEquals(0.01, rates.commonShowChance(), TOLERANCE);
        assertEquals(0.125, rates.commonCarrierChance(), TOLERANCE);
        assertEquals(0.00303, rates.uncommonShowChance(), TOLERANCE);
        assertEquals(0.05, rates.uncommonCarrierChance(), TOLERANCE);
        assertEquals(0.00125, rates.rareShowChance(), TOLERANCE);
        assertEquals(0.025, rates.rareCarrierChance(), TOLERANCE);
        assertEquals(0.001, rates.veryRareShowChance(), TOLERANCE);
        assertEquals(0.01, rates.veryRareCarrierChance(), TOLERANCE);
        assertEquals(0.5, rates.biomePull(), TOLERANCE);
        assertEquals(0.002, rates.comboChance(), TOLERANCE);
        assertEquals(0.6, rates.strengthMin(), TOLERANCE);
        assertEquals(1.0, rates.strengthMax(), TOLERANCE);
        assertEquals(0.2, rates.abundantGrowthMin(), TOLERANCE);
        assertEquals(1.0, rates.abundantGrowthMax(), TOLERANCE);
        assertEquals(0.02, rates.vitiligoAdultChance(), TOLERANCE);
        assertEquals(10, rates.vitiligoWindowDays());
        assertEquals(2.0, rates.vitiligoStressFactor(), TOLERANCE);
        assertEquals(10, rates.vitiligoSpreadDaysMin());
        assertEquals(40, rates.vitiligoSpreadDaysMax());
        assertEquals(0.333, rates.vitiligoStopChance(), TOLERANCE);
        assertEquals(0.002, rates.chimeraChance(), TOLERANCE);
        assertEquals(0.2, rates.chimeraPatchworkChance(), TOLERANCE);
        assertEquals(0.05, rates.donorChanceAxolotl(), TOLERANCE);
        assertEquals(0.05, rates.donorChanceBlackCat(), TOLERANCE);
        assertEquals(0.05, rates.donorChanceBlueParrot(), TOLERANCE);
        assertEquals(0.05, rates.donorChanceHorse(), TOLERANCE);
        assertEquals(0.05, rates.donorChanceCalicoCat(), TOLERANCE);
    }

    /** Each getter reads its own key: every value differs from its default and from its twins. */
    @Test
    void theLoadedValuesReachTheirGetters() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("render.bake_cache_size", 48);
        client.set("render.bake_edited_ceiling", 200);
        client.set("detail.added_gap_blocks", 2.5);
        client.set("debug.render_counts", true);
        loadClient(client);
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        server.set("pigment.common.show_chance", 0.11);
        server.set("pigment.common.carrier_chance", 0.12);
        server.set("pigment.uncommon.show_chance", 0.13);
        server.set("pigment.uncommon.carrier_chance", 0.14);
        server.set("pigment.rare.show_chance", 0.15);
        server.set("pigment.rare.carrier_chance", 0.16);
        server.set("pigment.very_rare.show_chance", 0.17);
        server.set("pigment.very_rare.carrier_chance", 0.18);
        server.set("pigment.biome_pull", 3.0);
        server.set("pigment.combo_chance", 0.19);
        server.set("pigment.strength_min", 0.3);
        server.set("pigment.strength_max", 0.8);
        server.set("pigment.abundant_growth_min", 0.4);
        server.set("pigment.abundant_growth_max", 0.9);
        server.set("pigment.vitiligo_adult_chance", 0.21);
        server.set("pigment.vitiligo_window_days", 7);
        server.set("pigment.vitiligo_stress_factor", 5.0);
        server.set("pigment.vitiligo_spread_days_min", 12);
        server.set("pigment.vitiligo_spread_days_max", 33);
        server.set("pigment.vitiligo_stop_chance", 0.22);
        server.set("pigment.chimera_chance", 0.23);
        server.set("pigment.chimera_patchwork_chance", 0.24);
        server.set("pigment.donor_chance.axolotl", 0.25);
        server.set("pigment.donor_chance.black_cat", 0.26);
        server.set("pigment.donor_chance.blue_parrot", 0.27);
        server.set("pigment.donor_chance.horse", 0.28);
        server.set("pigment.donor_chance.calico_cat", 0.29);
        server.set("look.yellow_tip_chance", 0.31);
        loadServer(server);

        assertEquals(48, RenderKeys.bakeCacheSize());
        assertEquals(200, RenderKeys.bakeEditedCeiling());
        assertEquals(2.5, RenderKeys.addedGapBlocks(), TOLERANCE);
        assertTrue(RenderKeys.renderCounts());
        assertEquals(0.31, NublarConfig.appearance().yellowTipChance(), TOLERANCE);
        assertEquals(
                new PigmentRates(
                        0.11, 0.12, 0.13, 0.14, 0.15, 0.16, 0.17, 0.18, 3.0, 0.19, 0.3, 0.8, 0.4,
                        0.9, 0.21, 7, 5.0, 12, 33, 0.22, 0.23, 0.24, 0.25, 0.26, 0.27, 0.28, 0.29),
                NublarConfig.appearance().pigmentRates());
    }

    @Test
    void theEditedCeilingIsNeverBelowTheCacheSize() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("render.bake_cache_size", 200);
        client.set("render.bake_edited_ceiling", 64);
        loadClient(client);

        assertEquals(200, RenderKeys.bakeCacheSize());
        assertEquals(200, RenderKeys.bakeEditedCeiling());
    }

    @Test
    void aMinimumAboveItsMaximumTakesTheMinimumForBoth() {
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        server.set("pigment.strength_min", 0.9);
        server.set("pigment.strength_max", 0.7);
        server.set("pigment.abundant_growth_min", 0.8);
        server.set("pigment.abundant_growth_max", 0.3);
        server.set("pigment.vitiligo_spread_days_min", 50);
        server.set("pigment.vitiligo_spread_days_max", 20);
        loadServer(server);
        PigmentRates rates = NublarConfig.appearance().pigmentRates();

        assertEquals(0.9, rates.strengthMin(), TOLERANCE);
        assertEquals(0.9, rates.strengthMax(), TOLERANCE);
        assertEquals(0.8, rates.abundantGrowthMin(), TOLERANCE);
        assertEquals(0.8, rates.abundantGrowthMax(), TOLERANCE);
        assertEquals(50, rates.vitiligoSpreadDaysMin());
        assertEquals(50, rates.vitiligoSpreadDaysMax());
    }

    @Test
    void everyKeyWithARangeHasTheRangeOfThePlan() {
        assertRange(NublarConfig.CLIENT_SPEC, "render.bake_cache_size", 1, 512);
        assertRange(NublarConfig.CLIENT_SPEC, "render.bake_edited_ceiling", 1, 512);
        assertRange(NublarConfig.CLIENT_SPEC, "detail.added_gap_blocks", 0, 16);
        for (String tier : List.of("common", "uncommon", "rare", "very_rare")) {
            assertShare("pigment." + tier + ".show_chance");
            assertShare("pigment." + tier + ".carrier_chance");
        }
        assertRange(NublarConfig.SERVER_SPEC, "pigment.biome_pull", 0, 10);
        assertShare("pigment.combo_chance");
        assertShare("pigment.strength_min");
        assertShare("pigment.strength_max");
        assertShare("pigment.abundant_growth_min");
        assertShare("pigment.abundant_growth_max");
        assertShare("pigment.vitiligo_adult_chance");
        assertRange(NublarConfig.SERVER_SPEC, "pigment.vitiligo_window_days", 1, 1000);
        assertRange(NublarConfig.SERVER_SPEC, "pigment.vitiligo_stress_factor", 1, 10);
        assertRange(NublarConfig.SERVER_SPEC, "pigment.vitiligo_spread_days_min", 1, 1000);
        assertRange(NublarConfig.SERVER_SPEC, "pigment.vitiligo_spread_days_max", 1, 1000);
        assertShare("pigment.vitiligo_stop_chance");
        assertShare("pigment.chimera_chance");
        assertShare("pigment.chimera_patchwork_chance");
        for (String donor : List.of("axolotl", "black_cat", "blue_parrot", "horse", "calico_cat")) {
            assertShare("pigment.donor_chance." + donor);
        }
        assertShare("look.yellow_tip_chance");
    }

    /** The loader's range correction does not replace NaN. */
    @Test
    void aValueThatIsNotANumberGivesItsDefault() {
        CommentedConfig client = defaults(NublarConfig.CLIENT_SPEC);
        client.set("detail.added_gap_blocks", Double.NaN);
        loadClient(client);
        CommentedConfig server = defaults(NublarConfig.SERVER_SPEC);
        server.set("pigment.strength_min", Double.NaN);
        loadServer(server);

        assertEquals(4.0, RenderKeys.addedGapBlocks(), TOLERANCE);
        assertEquals(0.6, NublarConfig.appearance().pigmentRates().strengthMin(), TOLERANCE);
    }

    private static void assertShare(String path) {
        assertRange(NublarConfig.SERVER_SPEC, path, 0, 1);
    }

    private static void assertRange(ModConfigSpec spec, String path, double min, double max) {
        Object entry = spec.getSpec().get(path);
        var value = assertInstanceOf(ModConfigSpec.ValueSpec.class, entry, path);
        ModConfigSpec.Range<?> range = value.getRange();
        assertEquals(min, ((Number) range.getMin()).doubleValue(), TOLERANCE, path);
        assertEquals(max, ((Number) range.getMax()).doubleValue(), TOLERANCE, path);
    }

    private static void loadClient(CommentedConfig file) {
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    private static void loadServer(CommentedConfig file) {
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    /** A file with every key at its default, as a loader writes it for a missing file. */
    private static CommentedConfig defaults(ModConfigSpec spec) {
        CommentedConfig config = CommentedConfig.inMemory();
        spec.correct(config);
        return config;
    }
}
