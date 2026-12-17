package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.TestBootstrap;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The {@code editing} block of the server file: every key with its default and its range, the check
 * of the two slot lists, and the snapshots that the pure rules read.
 */
class EditingConfigTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final String DONOR_SLOTS = "editing.donor_slot_thresholds";
    private static final String SPECIAL_SLOTS = "editing.special_slot_thresholds";
    private static final List<Integer> DEFAULT_SLOTS = List.of(50, 75, 100);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theEditingBlockHoldsEveryKey() {
        Set<String> keys = new TreeSet<>();
        UnmodifiableConfig editing = NublarConfig.SERVER_SPEC.getSpec().get("editing");
        collectKeys(editing, "editing.", keys);

        assertEquals(
                new TreeSet<>(
                        List.of(
                                "editing.clone_threshold",
                                "editing.edit_threshold",
                                "editing.gender_sure_threshold",
                                "editing.gender_random_chance",
                                DONOR_SLOTS,
                                "editing.donor_max_share",
                                "editing.base_min_share",
                                "editing.attack_defense_threshold",
                                "editing.clones_per_edit_slot",
                                "editing.starting_edit_slots",
                                SPECIAL_SLOTS,
                                "editing.variation_percent",
                                "editing.morph_chance",
                                "editing.slider_range.at_edit_threshold",
                                "editing.slider_range.at_full",
                                "editing.preview_censor_below",
                                "editing.horn_list_threshold",
                                "editing.random_gene_range",
                                "editing.rabbit_albino_chance",
                                "editing.risk.failure.per_share_squared",
                                "editing.risk.failure.per_edit",
                                "editing.risk.abnormal.per_share_squared",
                                "editing.risk.abnormal.per_edit",
                                "editing.risk.tradeoff.base",
                                "editing.risk.tradeoff.per_share_squared",
                                "editing.risk.tradeoff.per_edit",
                                "editing.risk.low_risk_share_factor",
                                "editing.risk.intelligence_stress_weight",
                                "editing.risk_behaviour.stress_threshold",
                                "editing.risk_behaviour.loner_group_max",
                                "editing.risk_behaviour.aggression_percent",
                                "editing.jump.base_height",
                                "editing.jump.per_gene",
                                "editing.jump.max_height",
                                "editing.immunity_immune_at")),
                keys);
    }

    @Test
    void theGateKeysHaveTheirDefaultsAndRanges() {
        assertInt("clone_threshold", 50, 0, 100);
        assertInt("edit_threshold", 70, 0, 100);
        assertInt("gender_sure_threshold", 80, 0, 100);
        assertDouble("gender_random_chance", 0.30, 0.0, 1.0);
        assertEquals(DEFAULT_SLOTS, defaultOf(DONOR_SLOTS));
        assertInt("donor_max_share", 50, 1, 100);
        assertInt("base_min_share", 50, 0, 100);
        assertInt("attack_defense_threshold", 90, 0, 100);
        assertInt("clones_per_edit_slot", 3, 1, 1000);
        assertInt("starting_edit_slots", 2, 0, 100);
        assertEquals(DEFAULT_SLOTS, defaultOf(SPECIAL_SLOTS));
        assertDouble("variation_percent", 8.0, 0.0, 50.0);
        assertDouble("morph_chance", 0.05, 0.0, 1.0);
        assertInt("slider_range.at_edit_threshold", 10, 0, 100);
        assertInt("slider_range.at_full", 30, 0, 100);
        assertInt("preview_censor_below", 30, 0, 100);
        assertInt("horn_list_threshold", 75, 0, 100);
        assertDouble("random_gene_range", 15.0, 0.0, 100.0);
        assertDouble("rabbit_albino_chance", 0.05, 0.0, 1.0);
    }

    @Test
    void theRiskKeysHaveTheirDefaultsAndRanges() {
        assertDouble("risk.failure.per_share_squared", 25.0, 0.0, 100.0);
        assertDouble("risk.failure.per_edit", 2.0, 0.0, 100.0);
        assertDouble("risk.abnormal.per_share_squared", 10.0, 0.0, 100.0);
        assertDouble("risk.abnormal.per_edit", 1.0, 0.0, 100.0);
        assertDouble("risk.tradeoff.base", 20.0, 0.0, 100.0);
        assertDouble("risk.tradeoff.per_share_squared", 60.0, 0.0, 100.0);
        assertDouble("risk.tradeoff.per_edit", 5.0, 0.0, 100.0);
        assertDouble("risk.low_risk_share_factor", 0.5, 0.0, 1.0);
        assertDouble("risk.intelligence_stress_weight", 0.5, 0.0, 1.0);
        assertInt("risk_behaviour.stress_threshold", -20, -100, 100);
        assertInt("risk_behaviour.loner_group_max", 1, 1, 64);
        assertInt("risk_behaviour.aggression_percent", 30, 0, 1000);
    }

    @Test
    void theJumpAndImmunityKeysHaveTheirDefaultsAndRanges() {
        assertDouble("jump.base_height", 1.25, 0.0, 8.0);
        assertDouble("jump.per_gene", 5.0, 0.0, 100.0);
        assertDouble("jump.max_height", 4.0, 0.0, 16.0);
        assertInt("immunity_immune_at", 100, 1, 1000);
    }

    /** Three whole numbers from 0 to 100 that do not fall; any other list takes the default. */
    @Test
    void aSlotListOfTwoNumbersOrAFallingListTakesTheDefault() {
        for (String key : List.of(DONOR_SLOTS, SPECIAL_SLOTS)) {
            assertEquals(DEFAULT_SLOTS, corrected(key, List.of(50, 75)), key);
            assertEquals(DEFAULT_SLOTS, corrected(key, List.of(50, 75, 100, 100)), key);
            assertEquals(DEFAULT_SLOTS, corrected(key, List.of(75, 50, 100)), key);
            assertEquals(DEFAULT_SLOTS, corrected(key, List.of(50, 75, 101)), key);
            assertEquals(DEFAULT_SLOTS, corrected(key, List.of(-1, 75, 100)), key);
            assertEquals(DEFAULT_SLOTS, corrected(key, List.of(50.5, 75, 100)), key);
            assertEquals(DEFAULT_SLOTS, corrected(key, "fifty"), key);
            assertEquals(List.of(0, 0, 100), corrected(key, List.of(0, 0, 100)), key);
            assertEquals(List.of(60L, 80L, 90L), corrected(key, List.of(60L, 80L, 90L)), key);
        }
    }

    @Test
    void theDefaultFileGivesTheDefaultSnapshots() {
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(defaults()));
        try {
            assertEquals(EditGates.DEFAULTS, NublarConfig.editing().gates());
            assertEquals(RiskCoefficients.DEFAULTS, NublarConfig.editing().risk());
            assertEquals(50, NublarConfig.editing().donorMaxShare());
            assertEquals(1.25, NublarConfig.editing().jumpBaseHeight(), TOLERANCE);
            assertEquals(5.0, NublarConfig.editing().jumpPerGene(), TOLERANCE);
            assertEquals(4.0, NublarConfig.editing().jumpMaxHeight(), TOLERANCE);
            assertEquals(100, NublarConfig.editing().immunityImmuneAt());
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    /** The least share of the base (D919) reaches the rules from the file, not its default. */
    @Test
    void theBaseMinShareOfTheFileReachesTheGates() {
        CommentedConfig file = defaults();
        file.set("editing.base_min_share", 60);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
        try {
            assertEquals(60, NublarConfig.editing().gates().baseMinShare());
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    /** The two factors of D867 and D868 reach the risk rule, each from its own key. */
    @Test
    void theTwoRiskFactorsOfTheFileReachTheCoefficients() {
        CommentedConfig file = defaults();
        file.set("editing.risk.low_risk_share_factor", 0.25);
        file.set("editing.risk.intelligence_stress_weight", 0.75);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
        try {
            RiskCoefficients risk = NublarConfig.editing().risk();
            assertEquals(0.25, risk.lowRiskShareFactor(), TOLERANCE);
            assertEquals(0.75, risk.intelligenceStressWeight(), TOLERANCE);
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    @Test
    void aBaseMinShareOutsideZeroToOneHundredIsRefused() {
        assertEquals(50, gates(DEFAULT_SLOTS, 3).baseMinShare(), "the constructor without it");
        assertEquals(0, gatesWithBaseMinShare(0).baseMinShare());
        assertEquals(100, gatesWithBaseMinShare(100).baseMinShare());
        assertThrows(IllegalArgumentException.class, () -> gatesWithBaseMinShare(-1));
        assertThrows(IllegalArgumentException.class, () -> gatesWithBaseMinShare(101));
    }

    @Test
    void aGatesValueWithABrokenSlotListOrNoClonesPerSlotIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> gates(List.of(75, 50, 100), 3));
        assertThrows(IllegalArgumentException.class, () -> gates(List.of(50, 75, 100), 0));
    }

    /** The value keeps its own copy: a later change to the caller's list changes nothing. */
    @Test
    void aGatesValueKeepsItsOwnSlotList() {
        List<Integer> slots = new ArrayList<>(List.of(50, 75, 100));
        EditGates gates = gates(slots, 3);

        slots.set(0, 99);

        assertEquals(List.of(50, 75, 100), gates.donorSlotThresholds());
    }

    /** The defaults with another donor slot list and clones per edit slot. */
    private static EditGates gates(List<Integer> donorSlotThresholds, int clonesPerEditSlot) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                donorSlotThresholds,
                d.donorMaxShare(),
                d.attackDefenseThreshold(),
                clonesPerEditSlot,
                d.startingEditSlots(),
                d.specialSlotThresholds(),
                d.variationPercent(),
                d.morphChance(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance());
    }

    /** The defaults with another least share of the base. */
    private static EditGates gatesWithBaseMinShare(int baseMinShare) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                d.donorSlotThresholds(),
                d.donorMaxShare(),
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                d.startingEditSlots(),
                d.specialSlotThresholds(),
                d.variationPercent(),
                d.morphChance(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance(),
                baseMinShare);
    }

    private static void assertInt(String key, int expected, int min, int max) {
        String path = "editing." + key;
        ModConfigSpec.ValueSpec value = valueSpec(path);
        assertEquals(expected, value.getDefault(), path);
        ModConfigSpec.Range<Integer> range = value.getRange();
        assertEquals(min, range.getMin(), path);
        assertEquals(max, range.getMax(), path);
    }

    private static void assertDouble(String key, double expected, double min, double max) {
        String path = "editing." + key;
        ModConfigSpec.ValueSpec value = valueSpec(path);
        assertEquals(expected, (double) value.getDefault(), TOLERANCE, path);
        ModConfigSpec.Range<Double> range = value.getRange();
        assertEquals(min, range.getMin(), TOLERANCE, path);
        assertEquals(max, range.getMax(), TOLERANCE, path);
    }

    private static Object defaultOf(String path) {
        return valueSpec(path).getDefault();
    }

    private static ModConfigSpec.ValueSpec valueSpec(String path) {
        Object entry = NublarConfig.SERVER_SPEC.getSpec().get(path);
        return assertInstanceOf(
                ModConfigSpec.ValueSpec.class, entry, path + " is not a key of the server spec");
    }

    private static void collectKeys(UnmodifiableConfig section, String prefix, Set<String> keys) {
        for (UnmodifiableConfig.Entry entry : section.entrySet()) {
            String path = prefix + entry.getKey();
            Object value = entry.getValue();
            if (value instanceof UnmodifiableConfig child) {
                collectKeys(child, path + ".", keys);
            } else {
                keys.add(path);
            }
        }
    }

    /** A server file with every key at its default, as a loader writes it for a missing file. */
    private static CommentedConfig defaults() {
        CommentedConfig config = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(config);
        return config;
    }

    /** Runs the load-time correction on a server file whose {@code path} is {@code value}. */
    private static Object corrected(String path, Object value) {
        CommentedConfig config = defaults();
        config.set(path, value);
        NublarConfig.SERVER_SPEC.correct(config);
        return config.get(path);
    }
}
