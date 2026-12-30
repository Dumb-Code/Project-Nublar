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
import net.dumbcode.projectnublar.config.PigmentRates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The hatch roll (F1.5): what makes each clone of one genome differ. An egg carries no rolled
 * value; the roll runs once per animal, at hatch, on the level's random, and gives the animal's
 * genome its {@link CloneVariation}:
 *
 * <ul>
 *   <li>a stat factor from 1 − v to 1 + v for each number gene but size, with v = {@code
 *       editing.variation_percent} (D725). The factor sits apart from the gene values, so gene
 *       effects, breeding and the hunt-style input read the unvaried genes (BD-4, BD-5);
 *   <li>the size: a factor inside the species' {@code size_variation_percent}, or else the same
 *       percent, times the species' {@code gender_size_weights} value of the rolled gender
 *       (decision 24) and the weight of its crest, held inside the height range of the animal's
 *       skin set ({@link #heightRange}, D795). Only the hatch holds it: a load, growth and a reload
 *       keep the saved factor, and a size edit multiplies it;
 *   <li>the gender, by {@link EditRules#genderOutcome}. Layers that the player picked for the other
 *       sex give way to those of the rolled one ({@link MixedLook#forSex});
 *   <li>the risk behaviour, at the abnormal behaviour chance of {@link GenomeRisk};
 *   <li>the percent that a random-gene donor (the villager) gives each number gene (D578);
 *   <li>a natural colour for each layer that the player did not colour ({@link HatchColours}). The
 *       colours sit in the variation, apart from the player's, so they use no edit slot. Two of the
 *       player's colours that look the same shade are parted in a lab egg's clone, and its genome
 *       then holds the moved one (D796);
 *   <li>the horns of a Triceratops ({@link HornLook#roll}), which follow from the id of the baby,
 *       and yellow tips on them at {@code look.yellow_tip_chance}, in a lab egg only (D954);
 *   <li>the pigment genes of a lab egg's clone, which make it an albino, a piebald animal and so on
 *       ({@link PigmentRoll}), and for every animal how strong such a condition is and where its
 *       patches lie;
 *   <li>the second half of a chimera, for 1 egg in 500 of the lab or a nest ({@link ChimeraRoll}).
 * </ul>
 *
 * <p>A young that two animals breed ({@link #bredYoung}) rolls no new pigment gene: it has one copy
 * of each gene from each parent, and a mix of the looks of both.
 *
 * <p>A clone also remembers whether its egg came from the lab with a colour of the player ({@link
 * CloneVariation#coloursEdited()}).
 *
 * <p>An adult that no egg gave, such as one of the debug command, rolls nothing: {@link
 * #averageOfSex} gives it its genome.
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

    private static final double MALE_GENE_VALUE = 2;
    private static final double FEMALE_GENE_VALUE = 1;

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
        return roll(genome, species, input, Rules.loaded(species), random);
    }

    /**
     * {@link #roll(DinoData, SpeciesData, HatchInput, RandomSource)} with the numbers and the test
     * of a random-gene donor given, and with no layer table: the animal gets a colour for each
     * layer that the species file lists for its variant.
     */
    static DinoData roll(
            DinoData genome,
            SpeciesData species,
            HatchInput input,
            Numbers numbers,
            Predicate<EntityType<?>> randomGeneDonor,
            RandomSource random) {
        return roll(genome, species, input, new Rules(null, numbers, randomGeneDonor), random);
    }

    /** {@link #roll(DinoData, SpeciesData, HatchInput, RandomSource)} with the rules given. */
    static DinoData roll(
            DinoData genome,
            SpeciesData species,
            HatchInput input,
            Rules rules,
            RandomSource random) {
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(random, "random");
        DinoData crested = CrestLook.withShownCrest(genome, input.babyId());

        Numbers numbers = rules.numbers();
        EditGates gates = numbers.gates();
        Gender gender = input.sex() != null ? input.sex() : rollGender(genome, gates, random);
        double sizeFactor =
                heightRange(species, genome)
                        .hold(
                                rollFactor(sizeVariationPercent(species, gates), random)
                                        * genderSizeWeight(species, gender)
                                        * CrestLook.sizeWeight(crested));
        Map<Genes.Gene, Double> statFactors = rollStatFactors(gates.variationPercent(), random);
        RiskBehaviour riskBehaviour = rollRiskBehaviour(genome, numbers.risk(), random);
        Map<Genes.Gene, Double> randomGenes =
                rollRandomGenes(genome, gates, rules.randomGeneDonor(), random);
        // Both halves of a chimera and the colours read the layers that this sex has.
        DinoData looked = withLookFor(gender, crested, species, rules.rows());
        HatchColours.Result hatched =
                HatchColours.roll(
                        species,
                        rules.rows(),
                        gender,
                        looked,
                        input.origin(),
                        GeneTable.current(),
                        gates,
                        numbers.colours(),
                        random);
        // The draws from here on depend on the origin. They come after the others, so that a lab
        // egg and a nest egg of one seed get the same stats, size and gender. A new draw goes to
        // the end, so that it moves no other draw. An egg from before F2.4 does not hatch the
        // animal that its id gave then: the draw of the morph is gone.
        boolean yellowTips = rollYellowTips(species, input.origin(), numbers, random);
        PigmentGenes pigment = rollPigment(genome, input.origin(), numbers, random);
        PigmentLook.HalfLook pigmentLook = PigmentRoll.look(pigment, numbers.pigment(), random);
        Optional<PigmentLook.Chimera> chimera =
                ChimeraRoll.roll(looked, species, input, gender, rules, random);

        return withNudged(looked, hatched.nudgedFixed())
                .withPigment(pigment)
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
                                new PigmentLook(pigmentLook, Optional.empty(), chimera)));
    }

    /**
     * Rolls the genome of a young that two animals breed, with the values of the loaded server
     * file. The young shows a mix of the looks of its parents ({@link MixedLook}), gets one copy of
     * each pigment gene from each of them, and rolls its own sex, size, natural colours and
     * patches. A Parasaurolophus has the crest of one parent ({@link CrestLook#inherited}). Its
     * gene values, its donors and the colours that a player chose are the mother's.
     *
     * @param mother the genome of the mother; it does not change
     * @param father the genome of the father; it does not change
     * @param species the species record of the young
     * @param babyId the UUID that the young gets
     * @param random the level's random
     * @return the genome of the young with its rolled values: a new object
     * @throws NullPointerException if an argument is null
     */
    public static DinoData bredYoung(
            DinoData mother,
            DinoData father,
            SpeciesData species,
            UUID babyId,
            RandomSource random) {
        return bredYoung(mother, father, species, babyId, Rules.loaded(species), random);
    }

    /**
     * {@link #bredYoung(DinoData, DinoData, SpeciesData, UUID, RandomSource)} with the layers, the
     * numbers and the test of a random-gene donor given.
     *
     * @throws NullPointerException if an argument or the rows of the rules are null
     */
    static DinoData bredYoung(
            DinoData mother,
            DinoData father,
            SpeciesData species,
            UUID babyId,
            Rules rules,
            RandomSource random) {
        Objects.requireNonNull(father, "father");
        DinoData young = mother.toBredYoung();
        // The sex comes first, because it picks the layers that the young can have.
        Gender sex = rollGender(young, rules.numbers().gates(), random);
        LookRows.Fitted rows = Objects.requireNonNull(rules.rows(), "rows");
        Phenotype look =
                MixedLook.ofParents(rows, SkinSets.of(species), mother, father, sex, random);
        PigmentGenes pigment = PigmentGenes.ofParents(mother.pigment(), father.pigment(), random);

        LookChoices picks = young.lookChoices();
        boolean isCrested = CrestLook.isCrested(species.entityType());
        DinoData genome =
                young.withLookChoices(
                                new LookChoices(
                                        look,
                                        isCrested ? Optional.empty() : picks.hornSet(),
                                        picks.hornColour(),
                                        picks.specialGenes()))
                        .withPigment(pigment);
        if (isCrested) {
            genome = CrestLook.inherited(genome, random.nextBoolean() ? mother : father);
        }
        HatchInput input = new HatchInput(babyId, EggOrigin.NEST, mother, father, sex);
        return roll(genome, species, input, rules, random);
    }

    /**
     * Returns the genome of an average adult of one sex: no rolled variation, the fixed look of its
     * pigment conditions ({@link PigmentRoll#fixedLook}), the gender gene set, and the size factor
     * of the species for that sex (1 where it has none) times that of its crest ({@link
     * CrestLook#sizeWeight}). What an earlier hatch rolled is gone, so the size factor never counts
     * twice. The factor is not held to the height range of the skin set: the animal's body is
     * ({@link MassRules#adultHeight}).
     *
     * @param species the species record of the animal: its gender size weights
     * @param genome the genome; it does not change
     * @param gender the sex of the animal
     * @return a copy of {@code genome} with these values
     * @throws NullPointerException if an argument is null
     */
    public static DinoData averageOfSex(SpeciesData species, DinoData genome, Gender gender) {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(gender, "gender");

        double sizeFactor = genderSizeWeight(species, gender) * CrestLook.sizeWeight(genome);
        DinoData average = genome.withVariation(averageVariation(sizeFactor, genome.pigment()));
        average.setGeneValue(GENDER, gender == Gender.MALE ? MALE_GENE_VALUE : FEMALE_GENE_VALUE);
        return average;
    }

    /**
     * Returns the genome of a new animal that came with none, as from a plain {@code /summon}: a
     * clean one with the crest that its UUID gives it, and the size factor of that crest. So the
     * animal has the size of its crest, and its young can have the crest. Its sex stays unknown.
     *
     * @param type the species of the animal, one with a crest ({@link CrestLook#isCrested})
     * @param animal the UUID of the animal
     * @return a new genome
     */
    public static DinoData ofShownCrest(EntityType<?> type, UUID animal) {
        DinoData genome = CrestLook.withShownCrest(DefaultBase.cleanGenome(type), animal);
        return genome.withVariation(
                averageVariation(CrestLook.sizeWeight(genome), genome.pigment()));
    }

    /** Nothing rolled; genes that show a condition get the look that makes it visible. */
    private static CloneVariation averageVariation(double sizeFactor, PigmentGenes pigment) {
        CloneVariation none = CloneVariation.EMPTY;
        PigmentLook look =
                pigment.shown().isEmpty()
                        ? none.pigmentLook()
                        : new PigmentLook(
                                PigmentRoll.fixedLook(pigment), Optional.empty(), Optional.empty());
        return new CloneVariation(
                none.statFactors(),
                sizeFactor,
                none.gender(),
                none.riskBehaviour(),
                none.randomGenePercents(),
                none.layerColours(),
                none.horns(),
                none.yellowTips(),
                none.coloursEdited(),
                look);
    }

    /**
     * The pigment genes of an animal. Only a lab egg rolls them: a nest egg has those of its
     * parents. An egg that has a pigment gene already keeps its genes; the Sequencer makes none.
     */
    private static PigmentGenes rollPigment(
            DinoData genome, EggOrigin origin, Numbers numbers, RandomSource random) {
        return origin == EggOrigin.LAB && genome.pigment().equals(PigmentGenes.NORMAL)
                ? PigmentRoll.genes(genome, numbers.gates(), numbers.pigment(), random)
                : genome.pigment();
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

    /** A genome with the layers of the rolled sex; the genome itself when it has them already. */
    private static DinoData withLookFor(
            Gender gender, DinoData genome, SpeciesData species, LookRows.@Nullable Fitted rows) {
        if (rows == null) {
            return genome;
        }
        LookChoices choices = genome.lookChoices();
        Phenotype look = MixedLook.forSex(rows, SkinSets.of(species), genome, gender);
        return look.equals(choices.phenotype())
                ? genome
                : genome.withLookChoices(choices.withPhenotype(look));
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

    /** How far the size of a clone can differ, in percent: the species' own value goes first. */
    private static double sizeVariationPercent(SpeciesData species, EditGates gates) {
        return species.growth().sizeVariationPercent().orElse(gates.variationPercent());
    }

    /** The species' size weight of a gender (decision 24); 1 for a species with none. */
    private static double genderSizeWeight(SpeciesData species, Gender gender) {
        return species.growth()
                .genderSizeWeights()
                .map(weights -> genderSizeWeight(weights, gender))
                .orElse(NO_CHANGE);
    }

    /**
     * The size weight of a gender: the size factor of a clone of average size. The previews of a
     * client ask it too ({@link SpeciesProjection#sizeWeightOf}).
     */
    static double genderSizeWeight(SpeciesData.GenderSizeWeights weights, Gender gender) {
        return gender == Gender.MALE ? weights.male() : weights.female();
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
    static double shareFactor(double sharePercent, EditGates gates) {
        return Math.clamp(sharePercent / gates.donorMaxShare(), 0.0, 1.0);
    }

    /**
     * What a hatch reads beside the genome and the species record. A unit test gives its own: it
     * has no server file and no bound entity tags.
     *
     * @param rows the layers with a file for a model; null for none, and then a whole animal gets a
     *     colour for each layer that the species file lists
     * @param numbers the numbers of the server file
     * @param randomGeneDonor whether an animal is a random-gene donor
     */
    record Rules(
            LookRows.@Nullable Fitted rows,
            Numbers numbers,
            Predicate<EntityType<?>> randomGeneDonor) {
        /**
         * Checks the components.
         *
         * @throws NullPointerException if the numbers or the test are null
         */
        Rules {
            Objects.requireNonNull(numbers, "numbers");
            Objects.requireNonNull(randomGeneDonor, "randomGeneDonor");
        }

        /** Returns the rules of the game for a species, with the numbers of {@link Numbers}. */
        private static Rules loaded(SpeciesData species) {
            return new Rules(
                    new SpeciesLayers.OfSpecies(species.entityType()),
                    Numbers.loaded(),
                    CloneRoll::isRandomGeneDonor);
        }
    }

    /**
     * The numbers of the server file that a hatch reads.
     *
     * @param gates the variation percent, the gender rule, the donor share and the random-gene
     *     range
     * @param risk the risk numbers, for the abnormal behaviour chance
     * @param colours the strength of the donor tint and the values of the colour rules
     * @param yellowTipChance the chance, 0 to 1, that a lab clone with horns has yellow tips
     * @param pigment the chances and the ranges of the pigment conditions
     */
    record Numbers(
            EditGates gates,
            RiskCoefficients risk,
            ColourGates colours,
            double yellowTipChance,
            PigmentRates pigment) {
        /**
         * Checks the components.
         *
         * @throws NullPointerException if a component is null
         */
        Numbers {
            Objects.requireNonNull(gates, "gates");
            Objects.requireNonNull(risk, "risk");
            Objects.requireNonNull(colours, "colours");
            Objects.requireNonNull(pigment, "pigment");
        }

        /**
         * Makes the numbers with {@link PigmentRates#DEFAULTS}. The record names the components.
         *
         * @throws NullPointerException if a component is null
         */
        Numbers(
                EditGates gates,
                RiskCoefficients risk,
                ColourGates colours,
                double yellowTipChance) {
            this(gates, risk, colours, yellowTipChance, PigmentRates.DEFAULTS);
        }

        /** Returns the values of the loaded server file, or the defaults while none is loaded. */
        static Numbers loaded() {
            boolean loaded = NublarConfig.SERVER_SPEC.isLoaded();
            return new Numbers(
                    loaded ? NublarConfig.editing().gates() : EditGates.DEFAULTS,
                    loaded ? NublarConfig.editing().risk() : RiskCoefficients.DEFAULTS,
                    NublarConfig.colours().gates(),
                    NublarConfig.appearance().yellowTipChance(),
                    NublarConfig.appearance().pigmentRates());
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
