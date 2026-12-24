package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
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
 *   <li>the risk behaviour, at the abnormal behaviour chance of {@link GenomeRisk};
 *   <li>the percent that a random-gene donor (the villager) gives each number gene (D578);
 *   <li>a natural colour for each layer that the player did not colour ({@link HatchColours}). The
 *       colours sit in the variation, apart from the player's, so they use no edit slot. Two of the
 *       player's colours that look the same shade are parted in a lab egg's clone, and its genome
 *       then holds the moved one (D796);
 *   <li>the horns of a Triceratops ({@link HornLook#roll}), which follow from the id of the baby,
 *       and yellow tips on them at {@code look.yellow_tip_chance}, in a lab egg only (D954).
 * </ul>
 *
 * <p>A clone also remembers whether its egg came from the lab with a colour of the player ({@link
 * CloneVariation#coloursEdited()}).
 *
 * <p>The colour buttons of the Edit tab call {@link #rollNatural} and {@link #rollRandom}. Every
 * method returns a new value and changes none of its arguments. Pure but for the random, the
 * donors' coats, which come from {@link GeneTable#current()}, and the numbers of {@link #roll},
 * which come from the loaded server file.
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
     * Rolls a hatch with the values of the loaded server file, or their defaults while none is
     * loaded, as the animal's stat rebuild reads them. A random-gene donor is an animal in {@link
     * DonorEffects#RANDOM_GENE_DONOR}.
     *
     * @param genome the egg's genome; it does not change
     * @param species the hatching animal's species record: its gender size weights, the heights of
     *     its skin sets and its palettes
     * @param input the id of the baby and the origin of the egg. A nest young has no colour of a
     *     colour family and no yellow tips, and its inherited colours never change
     * @param random the level's random
     * @return the animal's genome: a copy of {@code genome} with its rolled values
     * @throws NullPointerException if an argument is null
     */
    public static DinoData roll(
            DinoData genome, SpeciesData species, HatchInput input, RandomSource random) {
        return roll(genome, species, input, Numbers.loaded(), CloneRoll::isRandomGeneDonor, random);
    }

    /**
     * {@link #roll(DinoData, SpeciesData, HatchInput, RandomSource)} with the numbers and the test
     * of a random-gene donor given: a unit test has no server file and no bound entity tags.
     */
    static DinoData roll(
            DinoData genome,
            SpeciesData species,
            HatchInput input,
            Numbers numbers,
            Predicate<EntityType<?>> randomGeneDonor,
            RandomSource random) {
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(numbers, "numbers");
        Objects.requireNonNull(randomGeneDonor, "randomGeneDonor");
        Objects.requireNonNull(random, "random");

        EditGates gates = numbers.gates();
        Gender gender = input.sex() != null ? input.sex() : rollGender(genome, gates, random);
        double sizeFactor =
                heightRange(species, genome)
                        .hold(
                                rollFactor(gates.variationPercent(), random)
                                        * genderSizeWeight(species, gender));
        Map<Genes.Gene, Double> statFactors = rollStatFactors(gates.variationPercent(), random);
        RiskBehaviour riskBehaviour = rollRiskBehaviour(genome, numbers.risk(), random);
        Map<Genes.Gene, Double> randomGenes =
                rollRandomGenes(genome, gates, randomGeneDonor, random);
        HatchColours.Result hatched =
                HatchColours.roll(
                        species.look(),
                        gender,
                        genome,
                        input.origin(),
                        GeneTable.current(),
                        gates,
                        numbers.colours(),
                        random);
        // This draw depends on the origin. It comes after the others, so that a lab egg and a nest
        // egg of one seed get the same stats, size and gender.
        boolean yellowTips = rollYellowTips(species, input.origin(), numbers, random);

        return withNudged(genome, hatched.nudgedFixed())
                .withVariation(
                        new CloneVariation(
                                statFactors,
                                sizeFactor,
                                Optional.of(gender),
                                riskBehaviour,
                                randomGenes,
                                hatched.rolled(),
                                hatchHorns(species, input.babyId()),
                                yellowTips,
                                hasEditedColours(genome, input.origin()),
                                PigmentLook.NONE));
    }

    /**
     * The horns that a clone saves: those of its id, so an animal has the same horns as before they
     * were saved. A pick of the player lies over them. Empty for a species with no horns.
     */
    private static Optional<RolledHorns> hatchHorns(SpeciesData species, UUID babyId) {
        return HornLook.isHorned(species.entityType())
                ? Optional.of(HornLook.roll(babyId))
                : Optional.empty();
    }

    /** Whether a clone hatches with yellow horn tips: only one of a lab egg can (D954). */
    private static boolean rollYellowTips(
            SpeciesData species, EggOrigin origin, Numbers numbers, RandomSource random) {
        return origin == EggOrigin.LAB
                && HornLook.isHorned(species.entityType())
                && random.nextDouble() < numbers.yellowTipChance();
    }

    /** Whether a clone has a player's own colours: a nest egg only inherits such colours. */
    private static boolean hasEditedColours(DinoData genome, EggOrigin origin) {
        return origin == EggOrigin.LAB && !genome.layerColours().isEmpty();
    }

    /** A genome with some of its player's colours moved; the genome itself when none has moved. */
    private static DinoData withNudged(
            DinoData genome, Map<VariantLayer, LayerColour> nudgedFixed) {
        if (nudgedFixed.isEmpty()) {
            return genome;
        }
        Map<VariantLayer, LayerColour> colours = new HashMap<>(genome.layerColours());
        colours.putAll(nudgedFixed);
        return genome.withLayerColours(colours);
    }

    /**
     * Rolls a natural colour for each layer that the species has palettes for, and for each offset
     * layer from its source: the Edit tab's Natural button. Only the entries of {@code gender} and
     * those for both sexes roll (D587). The player takes the colours as an edit, so they are plain
     * draws: no donor shifts them, no family matches them (D925), and none moves away from another.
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
        SpeciesData.Look look = species.look();
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (Palette.Layer layer : look.palettes()) {
            if (layer.isFor(gender)) {
                HatchColours.plainDraw(layer, look.colourRange(), random)
                        .ifPresent(colour -> colours.put(layer.key(), colour));
            }
        }
        for (Palette.Layer layer : look.palettes()) {
            if (layer.isFor(gender) && layer.palettes().isEmpty() && layer.offset().isPresent()) {
                Palette.Offset offset = layer.offset().orElseThrow();
                LayerColour source = colours.get(offset.source(layer.key()));
                if (source != null) {
                    colours.put(layer.key(), offset.apply(source));
                }
            }
        }
        return Map.copyOf(colours);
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
     * (D795). An end that neither the set nor its species gives holds no size.
     *
     * @param species the animal's species record
     * @param genome the animal's genome, which names its skin set
     * @return the base height and the range, in blocks
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if the record breaks a height rule of {@link
     *     SpeciesValidation}, which no loaded record does
     */
    static HeightRange heightRange(SpeciesData species, DinoData genome) {
        String variant = genome.lookChoices().phenotype().modelVariant();
        SpeciesData.Growth growth = SkinSets.profile(species, variant).growth();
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
     * The numbers of the server file that a hatch reads.
     *
     * @param gates the variation percent, the gender rule, the donor share and the random-gene
     *     range
     * @param risk the risk numbers, for the abnormal behaviour chance
     * @param colours the strength of the donor tint and the values of the colour rules
     * @param yellowTipChance the chance, 0 to 1, that a lab clone with horns has yellow tips
     */
    record Numbers(
            EditGates gates, RiskCoefficients risk, ColourGates colours, double yellowTipChance) {
        /**
         * Checks the components.
         *
         * @throws NullPointerException if a component is null
         */
        Numbers {
            Objects.requireNonNull(gates, "gates");
            Objects.requireNonNull(risk, "risk");
            Objects.requireNonNull(colours, "colours");
        }

        /** Returns the values of the loaded server file, or the defaults while none is loaded. */
        static Numbers loaded() {
            boolean loaded = NublarConfig.SERVER_SPEC.isLoaded();
            return new Numbers(
                    loaded ? NublarConfig.editing().gates() : EditGates.DEFAULTS,
                    loaded ? NublarConfig.editing().risk() : RiskCoefficients.DEFAULTS,
                    NublarConfig.colours().gates(),
                    NublarConfig.appearance().yellowTipChance());
        }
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
