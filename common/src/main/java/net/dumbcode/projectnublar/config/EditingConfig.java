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
    private static final int FULL_PERCENT = 100;

    private final GateKeys gateKeys;
    private final SlotKeys slots;
    private final RollKeys rolls;
    private final RiskKeys risks;
    private final BehaviourKeys behaviours;
    private final EffectKeys effects;

    /**
     * Defines the {@code editing} block in the server spec. The server holder of {@link
     * NublarConfig} calls it once.
     */
    EditingConfig(ModConfigSpec.Builder builder) {
        builder.push("editing");
        gateKeys = new GateKeys(builder, EditGates.DEFAULTS);
        slots = new SlotKeys(builder, EditGates.DEFAULTS);
        rolls = new RollKeys(builder, EditGates.DEFAULTS);
        risks = new RiskKeys(builder, RiskCoefficients.DEFAULTS);
        behaviours = new BehaviourKeys(builder, RiskCoefficients.DEFAULTS);
        effects = new EffectKeys(builder);
        builder.pop();
    }

    /**
     * Returns the gate and variation values of the file as one immutable value, for the pure edit
     * rules. Make it once per rule run, not per frame: it copies the two slot lists.
     *
     * @throws IllegalStateException if the server file is not loaded
     */
    public EditGates gates() {
        return new EditGates(
                gateKeys.cloneThreshold.getAsInt(),
                gateKeys.editThreshold.getAsInt(),
                gateKeys.genderSureThreshold.getAsInt(),
                gateKeys.genderRandomChance.getAsDouble(),
                wholeNumbers(slots.donorSlotThresholds.get()),
                slots.donorMaxShare.getAsInt(),
                gateKeys.attackDefenseThreshold.getAsInt(),
                slots.clonesPerEditSlot.getAsInt(),
                slots.startingEditSlots.getAsInt(),
                wholeNumbers(slots.specialSlotThresholds.get()),
                rolls.variationPercent.getAsDouble(),
                rolls.morphChance.getAsDouble(),
                rolls.sliderRangeAtEditThreshold.getAsInt(),
                rolls.sliderRangeAtFull.getAsInt(),
                rolls.previewCensorBelow.getAsInt(),
                rolls.hornListThreshold.getAsInt(),
                rolls.randomGeneRange.getAsDouble(),
                rolls.rabbitAlbinoChance.getAsDouble(),
                slots.baseMinShare.getAsInt());
    }

    /**
     * Returns the risk numbers of the file as one immutable value, for the pure risk rule.
     *
     * @throws IllegalStateException if the server file is not loaded
     */
    public RiskCoefficients risk() {
        return new RiskCoefficients(
                risks.failurePerShareSquared.getAsDouble(),
                risks.failurePerEdit.getAsDouble(),
                risks.abnormalPerShareSquared.getAsDouble(),
                risks.abnormalPerEdit.getAsDouble(),
                risks.tradeOffBase.getAsDouble(),
                risks.tradeOffPerShareSquared.getAsDouble(),
                risks.tradeOffPerEdit.getAsDouble(),
                behaviours.stressThreshold.getAsInt(),
                behaviours.lonerGroupMax.getAsInt(),
                behaviours.aggressionPercent.getAsInt(),
                risks.lowRiskShareFactor.getAsDouble(),
                risks.intelligenceStressWeight.getAsDouble());
    }

    /**
     * Returns the most share in percent that one donor can have in the mix ({@code
     * editing.donor_max_share}): the value of {@link EditGates#donorMaxShare()}, without the list
     * copies of {@link #gates()}, for a reader that runs every frame or tick.
     *
     * @return the share, 1 to 100
     * @throws IllegalStateException if the server file is not loaded
     */
    public int donorMaxShare() {
        return slots.donorMaxShare.getAsInt();
    }

    /**
     * Returns the base dinosaur's DNA in percent below which the Edit tab's preview hides the
     * animal ({@code editing.preview_censor_below}): the value of {@link
     * EditGates#previewCensorBelow()}, without the list copies of {@link #gates()}, for the
     * preview, which reads it in each frame.
     *
     * @return the percent, 0 to 100
     * @throws IllegalStateException if the server file is not loaded
     */
    public int previewCensorBelow() {
        return rolls.previewCensorBelow.getAsInt();
    }

    /**
     * Returns the jump height of an animal with no jump gene ({@code editing.jump.base_height}).
     *
     * @return the height in blocks, 0 to 8
     * @throws IllegalStateException if the server file is not loaded
     */
    public double jumpBaseHeight() {
        return effects.jumpBaseHeight.getAsDouble();
    }

    /**
     * Returns the jump height factor per jump gene fraction ({@code editing.jump.per_gene}).
     *
     * @return the factor, 0 to 100
     * @throws IllegalStateException if the server file is not loaded
     */
    public double jumpPerGene() {
        return effects.jumpPerGene.getAsDouble();
    }

    /**
     * Returns the highest jump that a jump gene gives ({@code editing.jump.max_height}).
     *
     * @return the height in blocks, 0 to 16
     * @throws IllegalStateException if the server file is not loaded
     */
    public double jumpMaxHeight() {
        return effects.jumpMaxHeight.getAsDouble();
    }

    /**
     * Returns the immunity gene percent at which Poison has no time left ({@code
     * editing.immunity_immune_at}).
     *
     * @return the percent, 1 to 1,000
     * @throws IllegalStateException if the server file is not loaded
     */
    public int immunityImmuneAt() {
        return effects.immunityImmuneAt.getAsInt();
    }

    /** The load-time check keeps whole numbers only, so {@code intValue} loses nothing. */
    private static List<Integer> wholeNumbers(List<? extends Number> numbers) {
        List<Integer> whole = new ArrayList<>(numbers.size());
        for (Number number : numbers) {
            whole.add(number.intValue());
        }
        return whole;
    }

    /** Defines a key that holds a percent of DNA, 0 to 100. */
    private static ModConfigSpec.IntValue definePercent(
            ModConfigSpec.Builder builder, String key, int defaultPercent, String... comment) {
        return builder.comment(comment).defineInRange(key, defaultPercent, 0, FULL_PERCENT);
    }

    /** Defines a key that holds a chance, 0 to 1. */
    private static ModConfigSpec.DoubleValue defineChance(
            ModConfigSpec.Builder builder, String key, double defaultChance, String... comment) {
        return builder.comment(comment).defineInRange(key, defaultChance, 0.0, 1.0);
    }

    /** Defines a slot list: three whole percents that do not fall, else the default. */
    private static ModConfigSpec.ConfigValue<List<? extends Number>> defineSlots(
            ModConfigSpec.Builder builder, String key, List<Integer> defaultSlots, String slot) {
        return builder.comment(
                        "The base dinosaur's DNA percent that opens the first, second and",
                        "third " + slot + " slot. Three whole numbers from 0 to 100, none",
                        "below the one before it; a list that breaks this rule takes the",
                        "default.")
                .<List<? extends Number>>define(key, defaultSlots, EditGates::isThresholdList);
    }

    /** The keys of the DNA gates of cloning, editing and gender. */
    private static final class GateKeys {
        private final ModConfigSpec.IntValue cloneThreshold;
        private final ModConfigSpec.IntValue editThreshold;
        private final ModConfigSpec.IntValue genderSureThreshold;
        private final ModConfigSpec.DoubleValue genderRandomChance;
        private final ModConfigSpec.IntValue attackDefenseThreshold;

        private GateKeys(ModConfigSpec.Builder builder, EditGates gates) {
            cloneThreshold =
                    definePercent(
                            builder,
                            "clone_threshold",
                            gates.cloneThreshold(),
                            "The base dinosaur's DNA percent from which it can be cloned.");
            editThreshold =
                    definePercent(
                            builder,
                            "edit_threshold",
                            gates.editThreshold(),
                            "The base dinosaur's DNA percent from which a gene can be edited.");
            genderSureThreshold =
                    definePercent(
                            builder,
                            "gender_sure_threshold",
                            gates.genderSureThreshold(),
                            "The base dinosaur's DNA percent from which a picked gender is sure.");
            genderRandomChance =
                    defineChance(
                            builder,
                            "gender_random_chance",
                            gates.genderRandomChance(),
                            "The chance, 0 to 1, that a picked gender that is not sure comes",
                            "out random at hatch.");
            attackDefenseThreshold =
                    definePercent(
                            builder,
                            "attack_defense_threshold",
                            gates.attackDefenseThreshold(),
                            "The base dinosaur's DNA percent from which attack and defense genes",
                            "can be edited.");
        }
    }

    /** The keys of the donor, special and edit slots and of the shares of the mix. */
    private static final class SlotKeys {
        /** Numbers, not integers: TOML may read a whole number as a {@code Long}. */
        private final ModConfigSpec.ConfigValue<List<? extends Number>> donorSlotThresholds;

        private final ModConfigSpec.IntValue donorMaxShare;
        private final ModConfigSpec.IntValue baseMinShare;
        private final ModConfigSpec.IntValue clonesPerEditSlot;
        private final ModConfigSpec.IntValue startingEditSlots;
        private final ModConfigSpec.ConfigValue<List<? extends Number>> specialSlotThresholds;

        private SlotKeys(ModConfigSpec.Builder builder, EditGates gates) {
            donorSlotThresholds =
                    defineSlots(
                            builder, "donor_slot_thresholds", gates.donorSlotThresholds(), "donor");
            donorMaxShare =
                    builder.comment(
                                    "The most share in percent that one donor animal can have in the",
                                    "mix.")
                            .defineInRange(
                                    "donor_max_share", gates.donorMaxShare(), 1, FULL_PERCENT);
            baseMinShare =
                    definePercent(
                            builder,
                            "base_min_share",
                            gates.baseMinShare(),
                            "The least share in percent that the base dinosaur keeps in the mix.",
                            "The donors share the rest.");
            clonesPerEditSlot =
                    builder.comment(
                                    "How many clones of a species, hatched or failed, from one drive",
                                    "add one edit slot for that species on that drive.")
                            .defineInRange(
                                    "clones_per_edit_slot", gates.clonesPerEditSlot(), 1, 1000);
            startingEditSlots =
                    builder.comment("The edit slots that a new drive has for each species.")
                            .defineInRange(
                                    "starting_edit_slots", gates.startingEditSlots(), 0, 100);
            specialSlotThresholds =
                    defineSlots(
                            builder,
                            "special_slot_thresholds",
                            gates.specialSlotThresholds(),
                            "special gene");
        }
    }

    /** The keys of the hatch roll and of what the Edit tab shows. */
    private static final class RollKeys {
        private final ModConfigSpec.DoubleValue variationPercent;
        private final ModConfigSpec.DoubleValue morphChance;
        private final ModConfigSpec.IntValue sliderRangeAtEditThreshold;
        private final ModConfigSpec.IntValue sliderRangeAtFull;
        private final ModConfigSpec.IntValue previewCensorBelow;
        private final ModConfigSpec.IntValue hornListThreshold;
        private final ModConfigSpec.DoubleValue randomGeneRange;
        private final ModConfigSpec.DoubleValue rabbitAlbinoChance;

        private RollKeys(ModConfigSpec.Builder builder, EditGates gates) {
            variationPercent =
                    builder.comment(
                                    "How far in percent each stat of a clone can differ from its",
                                    "genome, up or down, rolled at hatch. Tuned in playtest.")
                            .defineInRange(
                                    "variation_percent", gates.variationPercent(), 0.0, 50.0);
            morphChance =
                    defineChance(
                            builder,
                            "morph_chance",
                            gates.morphChance(),
                            "The chance, 0 to 1, that a clone hatches albino or melanistic.");
            sliderRangeAtEditThreshold =
                    definePercent(
                            builder,
                            "slider_range.at_edit_threshold",
                            gates.sliderRangeAtEditThreshold(),
                            "How far in percent a gene slider moves each way at the edit",
                            "threshold. The range grows in a straight line to at_full at 100 %.");
            sliderRangeAtFull =
                    definePercent(
                            builder,
                            "slider_range.at_full",
                            gates.sliderRangeAtFull(),
                            "How far in percent a gene slider moves each way at 100 % DNA.");
            previewCensorBelow =
                    definePercent(
                            builder,
                            "preview_censor_below",
                            gates.previewCensorBelow(),
                            "The base dinosaur's DNA percent below which the Edit tab's preview",
                            "shows a black animal under static.");
            hornListThreshold =
                    definePercent(
                            builder,
                            "horn_list_threshold",
                            gates.hornListThreshold(),
                            "The Triceratops DNA percent that opens the horn set and horn colour",
                            "lists.");
            randomGeneRange =
                    builder.comment(
                                    "The most percent, up or down, that a random-gene donor",
                                    "(villager) gives each number gene at hatch, at a share of 50 %",
                                    "or more. Tuned in playtest.")
                            .defineInRange(
                                    "random_gene_range", gates.randomGeneRange(), 0.0, 100.0);
            rabbitAlbinoChance =
                    defineChance(
                            builder,
                            "rabbit_albino_chance",
                            gates.rabbitAlbinoChance(),
                            "The albino chance, 0 to 1, that rabbit DNA adds at hatch at a share of",
                            "donor_max_share or more; less at a lower share. Tuned in playtest.");
        }
    }

    /** The keys of the genome risk. */
    private static final class RiskKeys {
        private static final double MAX_RISK_PERCENT = 100.0;

        private final ModConfigSpec.DoubleValue failurePerShareSquared;
        private final ModConfigSpec.DoubleValue failurePerEdit;
        private final ModConfigSpec.DoubleValue abnormalPerShareSquared;
        private final ModConfigSpec.DoubleValue abnormalPerEdit;
        private final ModConfigSpec.DoubleValue tradeOffBase;
        private final ModConfigSpec.DoubleValue tradeOffPerShareSquared;
        private final ModConfigSpec.DoubleValue tradeOffPerEdit;
        private final ModConfigSpec.DoubleValue lowRiskShareFactor;
        private final ModConfigSpec.DoubleValue intelligenceStressWeight;

        private RiskKeys(ModConfigSpec.Builder builder, RiskCoefficients risk) {
            failurePerShareSquared =
                    defineRisk(
                            builder,
                            "risk.failure.per_share_squared",
                            risk.failurePerShareSquared(),
                            "The hatch failure chance in percent at full donor share (s = 1),",
                            "times s².");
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
                            "The abnormal behaviour chance in percent at full donor share,",
                            "times s².");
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
                            "The trade-off strength in percent that full donor share adds,",
                            "times s².");
            tradeOffPerEdit =
                    defineRisk(
                            builder,
                            "risk.tradeoff.per_edit",
                            risk.tradeOffPerEdit(),
                            "The trade-off strength in percent that each edit adds. At most",
                            "100 % in all.");
            lowRiskShareFactor =
                    defineFactor(
                            builder,
                            "risk.low_risk_share_factor",
                            risk.lowRiskShareFactor(),
                            "The part of its share, 0 to 1, that chicken or parrot DNA counts in",
                            "s. All other donors count in full. Tuned in playtest.");
            intelligenceStressWeight =
                    defineFactor(
                            builder,
                            "risk.intelligence_stress_weight",
                            risk.intelligenceStressWeight(),
                            "The part of the trade-off strength, 0 to 1, that an intelligence gain",
                            "costs in Composure. Fertility pays in full. Tuned in playtest.");
        }

        private static ModConfigSpec.DoubleValue defineFactor(
                ModConfigSpec.Builder builder,
                String key,
                double defaultFactor,
                String... comment) {
            return builder.comment(comment).defineInRange(key, defaultFactor, 0.0, 1.0);
        }

        private static ModConfigSpec.DoubleValue defineRisk(
                ModConfigSpec.Builder builder,
                String key,
                double defaultPercent,
                String meaning,
                String... more) {
            List<String> comment = new ArrayList<>(List.of(meaning));
            comment.addAll(List.of(more));
            comment.add("s = the share of all donors / 50, chicken and parrot by the low risk");
            comment.add("share factor. Tuned in playtest.");
            return builder.comment(comment.toArray(String[]::new))
                    .defineInRange(key, defaultPercent, 0.0, MAX_RISK_PERCENT);
        }
    }

    /** The keys of the risk behaviours that a risky genome can hatch with. */
    private static final class BehaviourKeys {
        private final ModConfigSpec.IntValue stressThreshold;
        private final ModConfigSpec.IntValue lonerGroupMax;
        private final ModConfigSpec.IntValue aggressionPercent;

        private BehaviourKeys(ModConfigSpec.Builder builder, RiskCoefficients risk) {
            stressThreshold =
                    builder.comment(
                                    "The stress threshold change of the \"stresses easily\" risk",
                                    "behaviour.")
                            .defineInRange(
                                    "risk_behaviour.stress_threshold",
                                    risk.stressThreshold(),
                                    -FULL_PERCENT,
                                    FULL_PERCENT);
            lonerGroupMax =
                    builder.comment(
                                    "The largest group that an animal with the \"loner\" risk",
                                    "behaviour joins.")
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
        }
    }

    /** The keys of the jump and immunity gene effects. */
    private static final class EffectKeys {
        private static final double JUMP_BASE_HEIGHT_DEFAULT = 1.25;
        private static final double JUMP_PER_GENE_DEFAULT = 5.0;
        private static final double JUMP_MAX_HEIGHT_DEFAULT = 4.0;
        private static final int IMMUNITY_IMMUNE_AT_DEFAULT = 100;

        private final ModConfigSpec.DoubleValue jumpBaseHeight;
        private final ModConfigSpec.DoubleValue jumpPerGene;
        private final ModConfigSpec.DoubleValue jumpMaxHeight;
        private final ModConfigSpec.IntValue immunityImmuneAt;

        private EffectKeys(ModConfigSpec.Builder builder) {
            jumpBaseHeight =
                    builder.comment(
                                    "The jump height in blocks of an animal with no jump gene. Tuned",
                                    "in playtest.")
                            .defineInRange("jump.base_height", JUMP_BASE_HEIGHT_DEFAULT, 0.0, 8.0);
            jumpPerGene =
                    builder.comment(
                                    "The jump height is base_height x (1 + per_gene x the jump gene as",
                                    "a fraction). Tuned in playtest.")
                            .defineInRange("jump.per_gene", JUMP_PER_GENE_DEFAULT, 0.0, 100.0);
            jumpMaxHeight =
                    builder.comment(
                                    "The highest jump in blocks that a jump gene gives. Tuned in",
                                    "playtest.")
                            .defineInRange("jump.max_height", JUMP_MAX_HEIGHT_DEFAULT, 0.0, 16.0);
            immunityImmuneAt =
                    builder.comment(
                                    "The immunity gene percent at which Poison has no time left on",
                                    "the animal: Poison time x (1 - gene % / this). Tuned in playtest.")
                            .defineInRange(
                                    "immunity_immune_at", IMMUNITY_IMMUNE_AT_DEFAULT, 1, 1000);
        }
    }
}
