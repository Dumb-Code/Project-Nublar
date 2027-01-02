package net.dumbcode.projectnublar.entity.dinosaur;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.GeneTuning;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * One line of the Debug Stick per effect of the genes on behaviour ({@link Dinosaur#tuning}): the
 * six effects, and then the four factors of the strolls. A line has the value, each gene with its
 * percent, and the formula: the base and the spread. In the formula u is the percent of the gene
 * divided by 100, and held from -1 to 1. The reader of a factor has a base of its own, so here its
 * base is 1, and that of an offset is 0.
 */
public enum TuningLine {
    /** The time between two warnings, a factor. */
    WARNING_COOLDOWN((animal, tuning, config) ->
            new Words(
                    tuning.warningCooldownFactor(),
                    aggression(tuning),
                    sum(1, -config.warningCooldownSpread()))),
    /** The range at which it notices a player, a factor. */
    NOTICE_RANGE((animal, tuning, config) ->
            new Words(
                    tuning.noticeRangeFactor(),
                    aggression(tuning),
                    sum(1, config.noticeRangeSpread()))),
    /** The points of its stress threshold. */
    STRESS_THRESHOLD((animal, tuning, config) -> {
        int base = animal.getSpeciesData().behaviour().stressThreshold();
        return new Words(
                base + tuning.stressThresholdOffset(),
                stressTolerance(animal),
                sum(base, config.stressThresholdSpread()));
    }),
    /** The chance to get drowsy, a factor. */
    DROWSY_CHANCE((animal, tuning, config) ->
            new Words(
                    tuning.drowsyFactor(), stressTolerance(animal), sum(1, config.drowsySpread()))),
    /** The threat ratio at which it retreats, an offset. */
    RETREAT_RATIO((animal, tuning, config) ->
            new Words(
                    tuning.retreatRatioOffset(),
                    stressTolerance(animal),
                    sum(0, config.retreatRatioSpread()))),
    /** The degrees that it turns in one tick, at its age. */
    TURN_RATE((animal, tuning, config) ->
            new Words(
                    animal.maxTurnDegrees(),
                    gene("agility", tuning.agilityPercent()),
                    number(turnRateWithNoGene(animal))
                            + " × "
                            + factor(config.agilityTurnRateSpread()))),
    /** How long it stands between two strolls, a factor of three genes. */
    STAND_TIME((animal, tuning, config) ->
            new Words(
                    tuning.standFactor(),
                    energy(animal)
                            .append(", ")
                            .append(aggression(tuning))
                            .append(", ")
                            .append(stressTolerance(animal)),
                    "1 × "
                            + factor(-config.strollEnergySpread())
                            + " × "
                            + factor(-config.strollAggressionSpread())
                            + " × "
                            + factor(config.strollStressToleranceSpread()))),
    /** How long a stroll is, a factor. */
    STROLL_TIME((animal, tuning, config) ->
            new Words(tuning.walkFactor(), energy(animal), sum(1, config.strollEnergySpread()))),
    /** How fast it wishes to stroll, an offset. */
    STROLL_WISH((animal, tuning, config) ->
            new Words(
                    tuning.strollWishShift(),
                    aggression(tuning),
                    sum(0, GeneTuning.STROLL_WISH_SPREAD))),
    /** The time between two check looks, a factor. */
    CHECK_LOOK_TIME((animal, tuning, config) ->
            new Words(
                    tuning.checkFactor(),
                    stressTolerance(animal),
                    sum(1, GeneTuning.CHECK_SPREAD)));

    /** A line; its arguments are the name of the effect, its value, the genes and the formula. */
    public static final String LINE_KEY = "debug.projectnublar.tuning";

    /** A gene in a line; its arguments are its name and its percent with the sign. */
    public static final String GENE_KEY = "debug.projectnublar.tuning.gene";

    private final Effect effect;

    TuningLine(Effect effect) {
        this.effect = effect;
    }

    /** Returns the translation key of the name of this effect. */
    public String translationKey() {
        return LINE_KEY + "." + this.name().toLowerCase(Locale.ROOT);
    }

    /** Returns this line for an animal now. The server's only, as the tuning is. */
    Component text(Dinosaur animal) {
        Words words = this.effect.of(animal, animal.tuning(), NublarConfig.species());
        return Component.translatable(
                LINE_KEY,
                Component.translatable(this.translationKey()),
                number(words.value()),
                words.genes(),
                words.formula());
    }

    /** Reads one effect from the tuning of an animal and from the config that it is made with. */
    @FunctionalInterface
    private interface Effect {
        Words of(Dinosaur animal, GeneTuning tuning, SpeciesCoreConfig config);
    }

    private record Words(double value, Component genes, String formula) {}

    private static double turnRateWithNoGene(Dinosaur animal) {
        SkinNumbers numbers = animal.skinSet().numbers();
        return MassRules.maxTurn(
                numbers.turnRateDegrees(),
                numbers.hatchlingTurnRateDegrees(),
                animal.getGrowthFraction(),
                0,
                0);
    }

    // The genes.

    /** With what the "more aggressive" risk behaviour adds. */
    private static MutableComponent aggression(GeneTuning tuning) {
        return gene("aggression", tuning.aggressionPercent());
    }

    private static MutableComponent stressTolerance(Dinosaur animal) {
        return gene(
                "stress_tolerance", animal.geneFactors().percent(GeneInit.STRESS_TOLERANCE.get()));
    }

    private static MutableComponent energy(Dinosaur animal) {
        return gene("energy", animal.geneFactors().percent(GeneInit.ENERGY.get()));
    }

    /** The package of the genes knows their names, but this one may not ask it. */
    private static MutableComponent gene(String name, double percent) {
        return Component.translatable(
                GENE_KEY,
                Component.translatable("gene." + Constants.MODID + "." + name + ".full"),
                format("+0.#;-0.#", percent));
    }

    // The numbers.

    /** The base and the spread of an effect that adds: {@code 50 + 15 u}. */
    private static String sum(double base, double spread) {
        return number(base) + signed(spread);
    }

    /** One factor of an effect that multiplies: {@code (1 - 0.33 u)}. */
    private static String factor(double spread) {
        return "(1" + signed(spread) + ")";
    }

    private static String signed(double spread) {
        return (spread < 0 ? " - " : " + ") + number(Math.abs(spread)) + " u";
    }

    private static String number(double value) {
        return format("0.##", value);
    }

    private static String format(String pattern, double value) {
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT))
                .format(value);
    }
}
