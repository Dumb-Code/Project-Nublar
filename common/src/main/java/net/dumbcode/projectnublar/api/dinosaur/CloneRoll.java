package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/**
 * The hatch roll (F1.5): what makes each clone of one genome differ. An egg carries no rolled
 * value; the roll runs once per animal, at hatch, on the level's random, and gives the animal's
 * genome its {@link CloneVariation}:
 *
 * <ul>
 *   <li>a stat factor from 1 − v to 1 + v for each number gene but size, with v = {@code
 *       editing.variation_percent} (D725). The factor sits apart from the gene values, so gene
 *       effects, breeding and the hunt-style input read the unvaried genes (BD-4, BD-5);
 *   <li>the size: a factor inside the same percent, times the species' {@code gender_size_weights}
 *       value of the rolled gender (decision 24), held inside the height range of the animal's skin
 *       set ({@link #heightRange}, D795). Only the hatch holds it: a load, growth and a reload keep
 *       the saved factor, and a size edit multiplies it;
 *   <li>the gender, by {@link EditRules#genderOutcome};
 *   <li>the morph: albino or melanistic at {@code editing.morph_chance}, and rabbit DNA adds an
 *       albino chance of up to {@code editing.rabbit_albino_chance} (D579);
 *   <li>the risk behaviour, at the abnormal behaviour chance of {@link GenomeRisk};
 *   <li>the percent that a random-gene donor (the villager) gives each number gene (D578);
 *   <li>a natural colour for each layer that the player did not colour, from the species' palettes
 *       (an offset layer follows its source), spread by the species' {@code look.colour_range} and
 *       shifted to the donors' colours ({@link DonorTint}, D878); a morph replaces that palette
 *       roll. The colours sit in the variation, apart from the player's, so they use no edit slot.
 * </ul>
 *
 * <p>The colour buttons of the Edit tab call {@link #rollNatural} and {@link #rollRandom}. Every
 * method returns a new value and changes none of its arguments. Pure but for the random and the
 * donors' coats, which come from {@link GeneTable#current()}: the numbers come from the arguments.
 */
public final class CloneRoll {
    private static final double PERCENT = 100.0;

    private static final double NO_CHANGE = 1.0;

    /** The size gene: its variation is the size factor, not a stat factor. */
    private static final Genes.Gene SIZE = Objects.requireNonNull(Genes.byName("size"), "size");

    /** The old gender gene: 2.0 is male, any other value female (decision 10). */
    private static final Genes.Gene GENDER =
            Objects.requireNonNull(Genes.byName("gender"), "gender");

    /** The four odd behaviours that a risky genome can hatch with. */
    private static final List<RiskBehaviour> RISK_BEHAVIOURS =
            List.of(
                    RiskBehaviour.STRESSES_EASILY,
                    RiskBehaviour.FLIPPED_DAY_NIGHT,
                    RiskBehaviour.LONER,
                    RiskBehaviour.MORE_AGGRESSIVE);

    private CloneRoll() {
        throw new AssertionError("No CloneRoll instances");
    }

    /**
     * Rolls a hatch with the loaded server file's {@code editing} and {@code colors} values, or
     * their defaults while none is loaded, as the animal's stat rebuild reads them. The egg item's
     * hatch calls it.
     *
     * @param genome the egg's genome; it does not change
     * @param species the hatching animal's species record
     * @param random the level's random
     * @return the animal's genome: a copy of {@code genome} with its rolled values
     * @throws NullPointerException if an argument is null
     */
    public static DinoData roll(DinoData genome, SpeciesData species, RandomSource random) {
        boolean loaded = NublarConfig.SERVER_SPEC.isLoaded();
        EditGates gates = loaded ? NublarConfig.editing().gates() : EditGates.DEFAULTS;
        RiskCoefficients coefficients =
                loaded ? NublarConfig.editing().risk() : RiskCoefficients.DEFAULTS;
        ColourGates colours = NublarConfig.colours().gates();
        return roll(genome, species, gates, coefficients, colours, random);
    }

    /**
     * Rolls a hatch. A random-gene donor is an animal in {@link DonorEffects#RANDOM_GENE_DONOR}.
     *
     * @param genome the egg's genome; it does not change
     * @param species the hatching animal's species record: its gender size weights, height range
     *     and palettes
     * @param gates the variation percent, the morph chances, the gender rule, the donor share and
     *     the random-gene range
     * @param coefficients the risk numbers, for the abnormal behaviour chance
     * @param colours the strength of the donor tint
     * @param random the random source
     * @return the animal's genome: a copy of {@code genome} with its rolled values
     * @throws NullPointerException if an argument is null
     */
    public static DinoData roll(
            DinoData genome,
            SpeciesData species,
            EditGates gates,
            RiskCoefficients coefficients,
            ColourGates colours,
            RandomSource random) {
        return roll(
                genome,
                species,
                gates,
                coefficients,
                colours,
                CloneRoll::isRandomGeneDonor,
                random);
    }

    /**
     * {@link #roll(DinoData, SpeciesData, EditGates, RiskCoefficients, ColourGates, RandomSource)}
     * with the test of a random-gene donor given: a unit test has no bound entity tags.
     */
    static DinoData roll(
            DinoData genome,
            SpeciesData species,
            EditGates gates,
            RiskCoefficients coefficients,
            ColourGates colours,
            Predicate<EntityType<?>> randomGeneDonor,
            RandomSource random) {
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(gates, "gates");
        Objects.requireNonNull(coefficients, "coefficients");
        Objects.requireNonNull(colours, "colours");
        Objects.requireNonNull(randomGeneDonor, "randomGeneDonor");
        Objects.requireNonNull(random, "random");

        Gender gender = rollGender(genome, gates, random);
        double sizeFactor =
                heightRange(species, genome)
                        .hold(
                                rollFactor(gates.variationPercent(), random)
                                        * genderSizeWeight(species, gender));
        Morph morph = rollMorph(genome, gates, random);
        Map<Genes.Gene, Double> statFactors = rollStatFactors(gates.variationPercent(), random);
        RiskBehaviour riskBehaviour = rollRiskBehaviour(genome, coefficients, random);
        Map<Genes.Gene, Double> randomGenes =
                rollRandomGenes(genome, gates, randomGeneDonor, random);
        // A morph replaces the palette roll.
        Map<VariantLayer, LayerColour> layerColours =
                morph == Morph.NONE
                        ? naturalColours(
                                species.look(),
                                gender,
                                genome.layerColours(),
                                donorShift(genome, species.look(), gates, colours),
                                random)
                        : Map.of();
        return genome.withVariation(
                new CloneVariation(
                        statFactors,
                        sizeFactor,
                        morph,
                        Optional.of(gender),
                        riskBehaviour,
                        randomGenes,
                        layerColours));
    }

    /**
     * Rolls a natural colour for each layer that the species has palettes for, and for each offset
     * layer from its source: the Edit tab's Natural button. Only the entries of {@code gender} and
     * those for both sexes roll (D587). No donor shifts them: the player takes them as an edit.
     *
     * @param species the species record
     * @param gender the animal's gender: its palettes roll
     * @param random the random source
     * @return each rolled layer's colour; empty for a species with no palettes
     * @throws NullPointerException if an argument is null
     */
    public static Map<VariantLayer, LayerColour> rollNatural(
            SpeciesData species, Gender gender, RandomSource random) {
        Objects.requireNonNull(gender, "gender");
        Objects.requireNonNull(random, "random");
        return Map.copyOf(
                naturalColours(species.look(), gender, Map.of(), (_, rolled) -> rolled, random));
    }

    /**
     * Rolls a random colour for each given layer, inside {@link Palette#NO_NEON}: the Edit tab's
     * Random button. It never gives neon.
     *
     * @param layers the layers to colour
     * @param random the random source
     * @return each layer's colour
     * @throws NullPointerException if an argument or a layer is null
     */
    public static Map<VariantLayer, LayerColour> rollRandom(
            Collection<VariantLayer> layers, RandomSource random) {
        Objects.requireNonNull(random, "random");
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (VariantLayer layer : layers) {
            colours.put(Objects.requireNonNull(layer, "layer"), Palette.NO_NEON.roll(random));
        }
        return Map.copyOf(colours);
    }

    /** Whether an animal is in {@link DonorEffects#RANDOM_GENE_DONOR}; needs the bound tags. */
    private static boolean isRandomGeneDonor(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(DonorEffects.RANDOM_GENE_DONOR);
    }

    /**
     * The gender: {@link EditRules#genderOutcome} of the genome's choice. An egg of the creative
     * tab, or one saved before F1.5, has no choice (Random) but the old gender gene: it keeps the
     * gender that the gene gives, as before F1.5.
     */
    private static Gender rollGender(DinoData genome, EditGates gates, RandomSource random) {
        if (genome.genderChoice() == GenderChoice.RANDOM
                && genome.getAdvancedGenes().containsKey(GENDER)) {
            return genome.gender();
        }
        return EditRules.genderOutcome(
                genome.genderChoice(),
                genome.genderSure(),
                random.nextDouble(),
                random.nextBoolean(),
                gates);
    }

    /** A factor from 1 − v to 1 + v, with v the variation percent ÷ 100. */
    private static double rollFactor(double variationPercent, RandomSource random) {
        return NO_CHANGE + variationPercent / PERCENT * (2 * random.nextDouble() - 1);
    }

    /** The species' size weight of a gender (decision 24); 1 for a species with none. */
    private static double genderSizeWeight(SpeciesData species, Gender gender) {
        return species.growth()
                .genderSizeWeights()
                .map(weights -> gender == Gender.MALE ? weights.male() : weights.female())
                .orElse(NO_CHANGE);
    }

    /**
     * The adult height of an animal's skin set: the one place that the size roll reads it from
     * (D795). Today every animal has its species' {@code growth} values; F2.2 puts a skin set's
     * overrides here, for the set that the genome draws. An end that the record does not give holds
     * no size.
     *
     * @param species the animal's species record
     * @param genome the animal's genome; F2.2 reads its skin set from it
     * @return the base height and the range, in blocks
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if the record breaks a height rule of {@link
     *     SpeciesValidation}, which no loaded record does
     */
    static HeightRange heightRange(SpeciesData species, DinoData genome) {
        Objects.requireNonNull(genome, "genome");
        SpeciesData.Growth growth = species.growth();
        return new HeightRange(
                growth.baseHeightBlocks(),
                growth.heightRangeMin().orElse(0.0),
                growth.heightRangeMax().orElse(Double.POSITIVE_INFINITY));
    }

    /** A stat factor for each number gene but size, in the gene registry's order. */
    private static Map<Genes.Gene, Double> rollStatFactors(
            double variationPercent, RandomSource random) {
        Map<Genes.Gene, Double> factors = new HashMap<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER && !gene.equals(SIZE)) {
                factors.put(gene, rollFactor(variationPercent, random));
            }
        }
        return factors;
    }

    /**
     * The morph. Rabbit DNA's albino chance comes first: {@code editing.rabbit_albino_chance} ×
     * min(1, share ÷ {@code editing.donor_max_share}). Then {@code editing.morph_chance} of albino
     * or melanistic, half each.
     */
    private static Morph rollMorph(DinoData genome, EditGates gates, RandomSource random) {
        double rabbit =
                gates.rabbitAlbinoChance()
                        * shareFactor(donorShare(genome, EntityTypes.RABBIT), gates);
        double roll = random.nextDouble();
        if (roll < rabbit) {
            return Morph.ALBINO;
        }
        if (roll < rabbit + gates.morphChance()) {
            return random.nextBoolean() ? Morph.ALBINO : Morph.MELANISTIC;
        }
        return Morph.NONE;
    }

    /** The risk behaviour: one of the four at the genome's abnormal behaviour chance. */
    private static RiskBehaviour rollRiskBehaviour(
            DinoData genome, RiskCoefficients coefficients, RandomSource random) {
        if (random.nextDouble() >= abnormalChance(genome, coefficients)) {
            return RiskBehaviour.NONE;
        }
        return RISK_BEHAVIOURS.get(random.nextInt(RISK_BEHAVIOURS.size()));
    }

    /**
     * The genome's abnormal behaviour chance. A genome that {@link GenomeRisk} refuses (a donor
     * share below 0 or not a number, from a broken save) hatches with none, and one warning in the
     * log, as the stat rebuild treats it.
     */
    private static double abnormalChance(DinoData genome, RiskCoefficients coefficients) {
        try {
            return GenomeRisk.evaluate(genome, coefficients).abnormalChance();
        } catch (IllegalArgumentException e) {
            Constants.LOG.warn(
                    "A genome of base {} has no valid risk, so it hatches with no risk"
                            + " behaviour: {}",
                    genome.getBaseDino(),
                    e.getMessage());
            return 0;
        }
    }

    /**
     * The percent of each number gene that the random-gene donors give: for each such donor animal,
     * one value from −range to +range, with range = {@code editing.random_gene_range} × min(1,
     * share ÷ the most share). The share is that of all the animal's entries, so one animal never
     * gives more than the range (D578). Empty for a genome with no such donor.
     */
    private static Map<Genes.Gene, Double> rollRandomGenes(
            DinoData genome,
            EditGates gates,
            Predicate<EntityType<?>> randomGeneDonor,
            RandomSource random) {
        Map<Genes.Gene, Double> percents = new HashMap<>();
        for (EntityType<?> type : donorTypes(genome)) {
            if (!randomGeneDonor.test(type)) {
                continue;
            }
            double range = gates.randomGeneRange() * shareFactor(donorShare(genome, type), gates);
            for (Genes.Gene gene : GeneInit.getList()) {
                if (gene.kind() == GeneKind.NUMBER) {
                    percents.merge(gene, range * (2 * random.nextDouble() - 1), Double::sum);
                }
            }
        }
        return percents;
    }

    /** The donor animals of a genome, each once, however many entries it has. */
    private static Set<EntityType<?>> donorTypes(DinoData genome) {
        Set<EntityType<?>> types = new LinkedHashSet<>();
        for (DinoData.EntityInfo donor : genome.getEntityPercentages().keySet()) {
            if (isDonor(genome, donor.type())) {
                types.add(donor.type());
            }
        }
        return types;
    }

    /** The share of all entries of one donor animal, in percent. */
    private static double donorShare(DinoData genome, EntityType<?> donorType) {
        double share = 0;
        for (Map.Entry<DinoData.EntityInfo, Double> donor :
                genome.getEntityPercentages().entrySet()) {
            EntityType<?> type = donor.getKey().type();
            if (type == donorType && isDonor(genome, type)) {
                share += donor.getValue();
            }
        }
        return share;
    }

    /**
     * Whether an entry of the donor map is a donor: a genome of the legacy Edit page holds its base
     * species there too (decision 8).
     */
    static boolean isDonor(DinoData genome, EntityType<?> type) {
        return type != null && type != genome.getBaseDino();
    }

    /** min(1, share ÷ the most share that one donor can have), not below 0. */
    private static double shareFactor(double sharePercent, EditGates gates) {
        return Math.clamp(sharePercent / gates.donorMaxShare(), 0.0, 1.0);
    }

    /**
     * The donor tint of a hatch (D878), for the palette roll: gives a layer's rolled colour shifted
     * to the colours of the genome's donors, or the rolled colour itself with no donor. A layer has
     * the place that it has in the Edit tab's list, so the preview shows the same tint.
     */
    private static BiFunction<VariantLayer, LayerColour, LayerColour> donorShift(
            DinoData genome, SpeciesData.Look look, EditGates gates, ColourGates colours) {
        GeneTable table = GeneTable.current();
        List<VariantLayer> listed = EditRules.colourLayers(genome, colourLayersOf(look));
        return (layer, rolled) ->
                DonorTint.of(genome, listed.indexOf(layer), table, gates, colours)
                        .map(tint -> DonorTint.shifted(rolled, tint))
                        .orElse(rolled);
    }

    /** Facts with the colour layers of a species record and nothing else, for the layer list. */
    private static BaseSpecies colourLayersOf(SpeciesData.Look look) {
        return new BaseSpecies(
                true,
                false,
                false,
                List.of(VariantLayer.OWN_SET),
                BaseSpecies.colourLayersOf(look));
    }

    /**
     * The palette roll, over the entries of {@code gender} and of both sexes: a colour, scaled by
     * the species' {@link SpeciesData.Look#colourRange()} and then passed through {@code shift},
     * for each layer that has palettes and is not in {@code kept} (the player's colours), then for
     * each offset layer not in {@code kept} whose source has a colour, the player's or a rolled
     * one. An offset layer follows the shifted colour of its source, so it is not shifted again. It
     * returns the rolled colours only, and none past {@link DinoData#MAX_LAYER_COLOURS} with {@code
     * kept}.
     */
    private static Map<VariantLayer, LayerColour> naturalColours(
            SpeciesData.Look look,
            Gender gender,
            Map<VariantLayer, LayerColour> kept,
            BiFunction<VariantLayer, LayerColour, LayerColour> shift,
            RandomSource random) {
        Map<VariantLayer, LayerColour> colours = new HashMap<>(kept);
        for (Palette.Layer layer : look.palettes()) {
            if (!layer.isFor(gender)
                    || layer.palettes().isEmpty()
                    || !hasRoom(colours, layer.key())) {
                continue;
            }
            Palette.pick(layer.palettes(), random)
                    .map(palette -> palette.roll(random, layer.centre(), look.colourRange()))
                    .ifPresent(
                            colour -> colours.put(layer.key(), shift.apply(layer.key(), colour)));
        }
        for (Palette.Layer layer : look.palettes()) {
            if (!layer.isFor(gender)
                    || layer.offset().isEmpty()
                    || !hasRoom(colours, layer.key())) {
                continue;
            }
            Palette.Offset offset = layer.offset().orElseThrow();
            LayerColour source = colours.get(offset.source(layer.key()));
            if (source != null) {
                colours.put(layer.key(), offset.apply(source));
            }
        }
        colours.keySet().removeAll(kept.keySet());
        return colours;
    }

    /** Whether a layer still needs a colour and the genome has room for one more. */
    private static boolean hasRoom(Map<VariantLayer, LayerColour> colours, VariantLayer key) {
        return !colours.containsKey(key) && colours.size() < DinoData.MAX_LAYER_COLOURS;
    }

    /**
     * The adult height of a skin set, in blocks: its base height and the range that a clone's size
     * stays in ({@link #heightRange}).
     *
     * @param baseBlocks the base height, above 0
     * @param minBlocks the lowest adult height; 0 when the data gives no lower end
     * @param maxBlocks the highest adult height; endless when the data gives no upper end
     */
    record HeightRange(double baseBlocks, double minBlocks, double maxBlocks) {
        /**
         * Checks the heights. They are plain numbers, so there is nothing to copy.
         *
         * @throws IllegalArgumentException if the base is not above 0, or the lowest height is
         *     above the highest
         */
        HeightRange {
            if (!(baseBlocks > 0) || !(minBlocks <= maxBlocks)) {
                throw new IllegalArgumentException(
                        "a height range needs a base above 0 and its lowest height at most its"
                                + " highest, not base "
                                + baseBlocks
                                + ", "
                                + minBlocks
                                + " to "
                                + maxBlocks);
            }
        }

        /**
         * Returns a size factor held to {@code [min ÷ base, max ÷ base]}, so the clone's height
         * stays in the range: the Tyrannosaurus (base 4, 3.78 to 6 blocks) turns 0.92 into 0.945
         * and keeps 1.08. With no range the factor stays as it is.
         *
         * @param sizeFactor the drawn size factor, with the gender weight
         * @return the held size factor
         */
        double hold(double sizeFactor) {
            return Math.clamp(
                    sizeFactor, this.minBlocks / this.baseBlocks, this.maxBlocks / this.baseBlocks);
        }
    }
}
