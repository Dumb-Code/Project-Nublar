package net.dumbcode.projectnublar.config;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The {@code editing} block of the server file ({@link NublarConfig#SERVER_FILE}): what a drive
 * allows in the Sequencer's Edit tab, the genome risk, the clone variation at hatch and the gene
 * effects of jump and immunity. The server sends the file to each client, so the screen and the
 * server read the same values. {@link NublarConfig#editing()} gives the one instance.
 *
 * <p>The pure rules take the snapshots {@link #gates()} and {@link #risk()}; the defaults of their
 * keys are {@link EditGates#DEFAULTS} and {@link RiskCoefficients#DEFAULTS}. Each getter reads the
 * loaded value, so a reload reaches the next call; it throws {@link IllegalStateException} while no
 * server file is loaded.
 */
public final class EditingConfig {
    private static final double JUMP_BASE_HEIGHT_DEFAULT = 1.25;
    private static final double JUMP_PER_GENE_DEFAULT = 5.0;
    private static final double JUMP_MAX_HEIGHT_DEFAULT = 4.0;
    private static final int IMMUNITY_IMMUNE_AT_DEFAULT = 100;
    private static final int FULL_PERCENT = 100;
    private static final double MAX_RISK_PERCENT = 100.0;

    private final ModConfigSpec.IntValue cloneThreshold;
    private final ModConfigSpec.IntValue editThreshold;
    private final ModConfigSpec.IntValue genderSureThreshold;
    private final ModConfigSpec.DoubleValue genderRandomChance;

    /** Numbers, not integers: TOML may read a whole number as a {@code Long}. */
    private final ModConfigSpec.ConfigValue<List<? extends Number>> donorSlotThresholds;

    private final ModConfigSpec.IntValue donorMaxShare;
    private final ModConfigSpec.IntValue attackDefenseThreshold;
    private final ModConfigSpec.IntValue clonesPerEditSlot;
    private final ModConfigSpec.IntValue startingEditSlots;
    private final ModConfigSpec.ConfigValue<List<? extends Number>> specialSlotThresholds;
    private final ModConfigSpec.DoubleValue variationPercent;
    private final ModConfigSpec.DoubleValue morphChance;
    private final ModConfigSpec.IntValue sliderRangeAtEditThreshold;
    private final ModConfigSpec.IntValue sliderRangeAtFull;
    private final ModConfigSpec.IntValue previewCensorBelow;
    private final ModConfigSpec.IntValue hornListThreshold;
    private final ModConfigSpec.DoubleValue randomGeneRange;
    private final ModConfigSpec.DoubleValue failurePerShareSquared;
    private final ModConfigSpec.DoubleValue failurePerEdit;
    private final ModConfigSpec.DoubleValue abnormalPerShareSquared;
    private final ModConfigSpec.DoubleValue abnormalPerEdit;
    private final ModConfigSpec.DoubleValue tradeOffBase;
    private final ModConfigSpec.DoubleValue tradeOffPerShareSquared;
    private final ModConfigSpec.DoubleValue tradeOffPerEdit;
    private final ModConfigSpec.IntValue stressThreshold;
    private final ModConfigSpec.IntValue lonerGroupMax;
    private final ModConfigSpec.IntValue aggressionPercent;
    private final ModConfigSpec.DoubleValue jumpBaseHeight;
    private final ModConfigSpec.DoubleValue jumpPerGene;
    private final ModConfigSpec.DoubleValue jumpMaxHeight;
    private final ModConfigSpec.IntValue immunityImmuneAt;

    /**
     * Defines the {@code editing} block in the server spec. The server holder of {@link
     * NublarConfig} calls it once.
     */
    EditingConfig(ModConfigSpec.Builder builder) {
        EditGates gates = EditGates.DEFAULTS;
        builder.push("editing");
        cloneThreshold =
                builder.comment("The base dinosaur's DNA percent from which it can be cloned.")
                        .defineInRange("clone_threshold", gates.cloneThreshold(), 0, FULL_PERCENT);
        editThreshold =
                builder.comment("The base dinosaur's DNA percent from which a gene can be edited.")
                        .defineInRange("edit_threshold", gates.editThreshold(), 0, FULL_PERCENT);
        genderSureThreshold =
                builder.comment(
                                "The base dinosaur's DNA percent from which a picked gender is sure.")
                        .defineInRange(
                                "gender_sure_threshold",
                                gates.genderSureThreshold(),
                                0,
                                FULL_PERCENT);
        genderRandomChance =
                builder.comment(
                                "The chance, 0 to 1, that a picked gender that is not sure comes",
                                "out random at hatch.")
                        .defineInRange(
                                "gender_random_chance", gates.genderRandomChance(), 0.0, 1.0);
        donorSlotThresholds =
                builder.comment(
                                "The base dinosaur's DNA percent that opens the first, second and",
                                "third donor slot. Three whole numbers from 0 to 100, none below the",
                                "one before it; a list that breaks this rule takes the default.")
                        .<List<? extends Number>>define(
                                "donor_slot_thresholds",
                                gates.donorSlotThresholds(),
                                EditGates::isThresholdList);
        donorMaxShare =
                builder.comment(
                                "The most share in percent that one donor animal can have in the mix.")
                        .defineInRange("donor_max_share", gates.donorMaxShare(), 1, FULL_PERCENT);
        attackDefenseThreshold =
                builder.comment(
                                "The base dinosaur's DNA percent from which attack and defense genes",
                                "can be edited.")
                        .defineInRange(
                                "attack_defense_threshold",
                                gates.attackDefenseThreshold(),
                                0,
                                FULL_PERCENT);
        clonesPerEditSlot =
                builder.comment(
                                "How many clones of a species, hatched or failed, from one drive add",
                                "one edit slot for that species on that drive.")
                        .defineInRange("clones_per_edit_slot", gates.clonesPerEditSlot(), 1, 1000);
        startingEditSlots =
                builder.comment("The edit slots that a new drive has for each species.")
                        .defineInRange(
                                "starting_edit_slots", gates.startingEditSlots(), 0, FULL_PERCENT);
        specialSlotThresholds =
                builder.comment(
                                "The base dinosaur's DNA percent that opens the first, second and",
                                "third special gene slot. Three whole numbers from 0 to 100, none",
                                "below the one before it; a list that breaks this rule takes the",
                                "default.")
                        .<List<? extends Number>>define(
                                "special_slot_thresholds",
                                gates.specialSlotThresholds(),
                                EditGates::isThresholdList);
        variationPercent =
                builder.comment(
                                "How far in percent each stat of a clone can differ from its genome,",
                                "up or down, rolled at hatch. Tuned in playtest.")
                        .defineInRange("variation_percent", gates.variationPercent(), 0.0, 50.0);
        morphChance =
                builder.comment("The chance, 0 to 1, that a clone hatches albino or melanistic.")
                        .defineInRange("morph_chance", gates.morphChance(), 0.0, 1.0);
        sliderRangeAtEditThreshold =
                builder.comment(
                                "How far in percent a gene slider moves each way at the edit",
                                "threshold. The range grows in a straight line to at_full at 100 %.")
                        .defineInRange(
                                "slider_range.at_edit_threshold",
                                gates.sliderRangeAtEditThreshold(),
                                0,
                                FULL_PERCENT);
        sliderRangeAtFull =
                builder.comment("How far in percent a gene slider moves each way at 100 % DNA.")
                        .defineInRange(
                                "slider_range.at_full", gates.sliderRangeAtFull(), 0, FULL_PERCENT);
        previewCensorBelow =
                builder.comment(
                                "The base dinosaur's DNA percent below which the Edit tab's preview",
                                "shows a black animal under static.")
                        .defineInRange(
                                "preview_censor_below",
                                gates.previewCensorBelow(),
                                0,
                                FULL_PERCENT);
        hornListThreshold =
                builder.comment(
                                "The Triceratops DNA percent that opens the horn set and horn colour",
                                "lists.")
                        .defineInRange(
                                "horn_list_threshold", gates.hornListThreshold(), 0, FULL_PERCENT);
        randomGeneRange =
                builder.comment(
                                "The most percent, up or down, that a random-gene donor (villager)",
                                "gives each number gene at hatch, at a share of 50 % or more. Tuned",
                                "in playtest.")
                        .defineInRange("random_gene_range", gates.randomGeneRange(), 0.0, 100.0);
        RiskCoefficients risk = RiskCoefficients.DEFAULTS;
        failurePerShareSquared =
                defineRisk(
                        builder,
                        "risk.failure.per_share_squared",
                        risk.failurePerShareSquared(),
                        "The hatch failure chance in percent at full donor share (s = 1), times s².");
        failurePerEdit =
                defineRisk(
                        builder,
                        "risk.failure.per_edit",
                        risk.failurePerEdit(),
                        "The hatch failure chance in percent that each edit adds.");
        abnormalPerShareSquared =
                defineRisk(
                        builder,
                        "risk.abnormal.per_share_squared",
                        risk.abnormalPerShareSquared(),
                        "The abnormal behaviour chance in percent at full donor share, times s².");
        abnormalPerEdit =
                defineRisk(
                        builder,
                        "risk.abnormal.per_edit",
                        risk.abnormalPerEdit(),
                        "The abnormal behaviour chance in percent that each edit adds.");
        tradeOffBase =
                defineRisk(
                        builder,
                        "risk.tradeoff.base",
                        risk.tradeOffBase(),
                        "The trade-off strength in percent with no donor and no edit.");
        tradeOffPerShareSquared =
                defineRisk(
                        builder,
                        "risk.tradeoff.per_share_squared",
                        risk.tradeOffPerShareSquared(),
                        "The trade-off strength in percent that full donor share adds, times s².");
        tradeOffPerEdit =
                defineRisk(
                        builder,
                        "risk.tradeoff.per_edit",
                        risk.tradeOffPerEdit(),
                        "The trade-off strength in percent that each edit adds. At most 100 % in all.");
        stressThreshold =
                builder.comment(
                                "The stress threshold change of the \"stresses easily\" risk",
                                "behaviour.")
                        .defineInRange(
                                "risk_behaviour.stress_threshold",
                                risk.stressThreshold(),
                                -100,
                                FULL_PERCENT);
        lonerGroupMax =
                builder.comment(
                                "The largest group that an animal with the \"loner\" risk behaviour",
                                "joins.")
                        .defineInRange(
                                "risk_behaviour.loner_group_max", risk.lonerGroupMax(), 1, 64);
        aggressionPercent =
                builder.comment(
                                "The aggression in percent that the \"more aggressive\" risk",
                                "behaviour adds.")
                        .defineInRange(
                                "risk_behaviour.aggression_percent",
                                risk.aggressionPercent(),
                                0,
                                1000);
        jumpBaseHeight =
                builder.comment(
                                "The jump height in blocks of an animal with no jump gene. Tuned in",
                                "playtest.")
                        .defineInRange("jump.base_height", JUMP_BASE_HEIGHT_DEFAULT, 0.0, 8.0);
        jumpPerGene =
                builder.comment(
                                "The jump height is base_height x (1 + per_gene x the jump gene as a",
                                "fraction). Tuned in playtest.")
                        .defineInRange("jump.per_gene", JUMP_PER_GENE_DEFAULT, 0.0, 100.0);
        jumpMaxHeight =
                builder.comment(
                                "The highest jump in blocks that a jump gene gives. Tuned in playtest.")
                        .defineInRange("jump.max_height", JUMP_MAX_HEIGHT_DEFAULT, 0.0, 16.0);
        immunityImmuneAt =
                builder.comment(
                                "The immunity gene percent at which Poison has no time left on the",
                                "animal: Poison time x (1 - gene % / this). Tuned in playtest.")
                        .defineInRange("immunity_immune_at", IMMUNITY_IMMUNE_AT_DEFAULT, 1, 1000);
        builder.pop();
    }

    private static ModConfigSpec.DoubleValue defineRisk(
            ModConfigSpec.Builder builder, String key, double defaultPercent, String meaning) {
        return builder.comment(meaning, "s = the share of all donors / 50. Tuned in playtest.")
                .defineInRange(key, defaultPercent, 0.0, MAX_RISK_PERCENT);
    }

    /**
     * Returns the gate and variation values of the file as one immutable value, for the pure edit
     * rules. Make it once per rule run, not per frame: it copies the two slot lists.
     *
     * @throws IllegalStateException if the server file is not loaded
     */
    public EditGates gates() {
        return new EditGates(
                cloneThreshold.getAsInt(),
                editThreshold.getAsInt(),
                genderSureThreshold.getAsInt(),
                genderRandomChance.getAsDouble(),
                wholeNumbers(donorSlotThresholds.get()),
                donorMaxShare.getAsInt(),
                attackDefenseThreshold.getAsInt(),
                clonesPerEditSlot.getAsInt(),
                startingEditSlots.getAsInt(),
                wholeNumbers(specialSlotThresholds.get()),
                variationPercent.getAsDouble(),
                morphChance.getAsDouble(),
                sliderRangeAtEditThreshold.getAsInt(),
                sliderRangeAtFull.getAsInt(),
                previewCensorBelow.getAsInt(),
                hornListThreshold.getAsInt(),
                randomGeneRange.getAsDouble());
    }

    /**
     * Returns the risk numbers of the file as one immutable value, for the pure risk rule.
     *
     * @throws IllegalStateException if the server file is not loaded
     */
    public RiskCoefficients risk() {
        return new RiskCoefficients(
                failurePerShareSquared.getAsDouble(),
                failurePerEdit.getAsDouble(),
                abnormalPerShareSquared.getAsDouble(),
                abnormalPerEdit.getAsDouble(),
                tradeOffBase.getAsDouble(),
                tradeOffPerShareSquared.getAsDouble(),
                tradeOffPerEdit.getAsDouble(),
                stressThreshold.getAsInt(),
                lonerGroupMax.getAsInt(),
                aggressionPercent.getAsInt());
    }

    /**
     * Returns the jump height of an animal with no jump gene ({@code editing.jump.base_height}).
     *
     * @return the height in blocks, 0 to 8
     * @throws IllegalStateException if the server file is not loaded
     */
    public double jumpBaseHeight() {
        return jumpBaseHeight.getAsDouble();
    }

    /**
     * Returns the jump height factor per jump gene fraction ({@code editing.jump.per_gene}).
     *
     * @return the factor, 0 to 100
     * @throws IllegalStateException if the server file is not loaded
     */
    public double jumpPerGene() {
        return jumpPerGene.getAsDouble();
    }

    /**
     * Returns the highest jump that a jump gene gives ({@code editing.jump.max_height}).
     *
     * @return the height in blocks, 0 to 16
     * @throws IllegalStateException if the server file is not loaded
     */
    public double jumpMaxHeight() {
        return jumpMaxHeight.getAsDouble();
    }

    /**
     * Returns the immunity gene percent at which Poison has no time left ({@code
     * editing.immunity_immune_at}).
     *
     * @return the percent, 1 to 1,000
     * @throws IllegalStateException if the server file is not loaded
     */
    public int immunityImmuneAt() {
        return immunityImmuneAt.getAsInt();
    }

    /** The load-time check keeps whole numbers only, so {@code intValue} loses nothing. */
    private static List<Integer> wholeNumbers(List<? extends Number> numbers) {
        List<Integer> whole = new ArrayList<>(numbers.size());
        for (Number number : numbers) {
            whole.add(number.intValue());
        }
        return whole;
    }
}
