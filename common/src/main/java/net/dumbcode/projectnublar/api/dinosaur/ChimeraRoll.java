package net.dumbcode.projectnublar.api.dinosaur;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.ColourUnits.Unit;
import net.dumbcode.projectnublar.api.dinosaur.DonorShare.Donor;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.minecraft.util.RandomSource;

/**
 * The chimera part of a hatch ({@link CloneRoll}): about 1 egg in 500, of the lab or of a nest,
 * gives an animal that looks like two. A second half of its body has natural colours of its own,
 * pigment genes of its own with their own patches, and one eye of another colour. The DNA of a
 * calico cat raises the chance.
 *
 * <p>The second half of a lab clone rolls its pigment genes as every lab clone does; that of a nest
 * young gets its copies from the same two parents. The animal passes on the genes of its main half
 * alone ({@link DinoData#pigment()}).
 *
 * <p>Pure functions of their arguments but for the random.
 */
final class ChimeraRoll {
    /** The eye colour of a second half: the pale blue of the approved pictures. */
    static final int EYE_COLOUR = 0x8EDBEE;

    /** The splits into two halves, each equally likely; a patchwork has a chance of its own. */
    private static final List<ChimeraSplit> HALVES =
            List.of(ChimeraSplit.NOSE_TO_TAIL, ChimeraSplit.ACROSS, ChimeraSplit.SLANTED);

    /**
     * The least turn of a slanted split from nose to tail (0 degrees) and from across (90 degrees):
     * closer to them it looks like one of these two.
     */
    private static final double SLANT_MIN_DEGREES = 15;

    private static final double SLANT_MAX_DEGREES = 75;
    private static final double QUARTER_TURN_DEGREES = 90;

    private ChimeraRoll() {
        throw new AssertionError("No ChimeraRoll instances");
    }

    /**
     * Rolls the second half of a hatching animal. It draws one number, and all others only for a
     * chimera.
     *
     * @param genome the genome of the egg: its look, its donors, and its own pigment genes for a
     *     nest egg with no known parents
     * @param species the species record, with the palettes
     * @param input the origin of the egg and the parents of a nest young
     * @param sex the sex of the animal
     * @param rules the layers, the chances and the ranges
     * @param random the random source
     * @return the second half; empty for an animal that is no chimera
     */
    static Optional<Chimera> roll(
            DinoData genome,
            SpeciesData species,
            HatchInput input,
            Gender sex,
            CloneRoll.Rules rules,
            RandomSource random) {
        PigmentRates rates = rules.numbers().pigment();
        if (random.nextDouble() >= chance(genome, rules.numbers().gates(), rates)) {
            return Optional.empty();
        }
        Map<VariantLayer, LayerColour> colours = colours(genome, species, sex, rules, random);
        PigmentGenes genes = genes(genome, input, rules.numbers(), random);
        HalfLook look = PigmentRoll.look(genes, rates, random);
        ChimeraSplit split = split(rates, random);
        double angle = split == ChimeraSplit.SLANTED ? slant(random) : 0;
        // A split from nose to tail puts the second half on the side of this eye.
        EyeSide eye = random.nextBoolean() ? EyeSide.LEFT : EyeSide.RIGHT;
        return Optional.of(new Chimera(colours, genes, look, split, angle, EYE_COLOUR, eye));
    }

    /** The chance that an egg hatches a chimera, with its calico cat DNA. */
    static double chance(DinoData genome, EditGates gates, PigmentRates rates) {
        double calico = DonorShare.factor(genome, Donor.CALICO_CAT, gates);
        return rates.chimeraChance() + rates.donorChanceCalicoCat() * calico;
    }

    /** One natural roll of the palettes, of which the layers stay that the animal draws. */
    private static Map<VariantLayer, LayerColour> colours(
            DinoData genome,
            SpeciesData species,
            Gender sex,
            CloneRoll.Rules rules,
            RandomSource random) {
        Map<VariantLayer, LayerColour> rolled = CloneRoll.rollNatural(species, sex, random);
        List<Unit> drawn =
                ColourUnits.ofAnimal(
                        species.look(),
                        SkinSets.of(species),
                        rules.rows(),
                        genome.lookChoices().phenotype(),
                        sex);
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (Unit unit : drawn) {
            for (Palette.Layer layer : HatchColours.layersOf(unit)) {
                LayerColour colour = rolled.get(layer.key());
                if (colour != null) {
                    colours.put(layer.key(), colour);
                }
            }
        }
        return colours;
    }

    private static PigmentGenes genes(
            DinoData genome, HatchInput input, CloneRoll.Numbers numbers, RandomSource random) {
        if (input.origin() == EggOrigin.LAB) {
            return PigmentRoll.genes(genome, numbers.gates(), numbers.pigment(), random);
        }
        if (input.mother() == null) {
            return PigmentGenes.ofParents(genome.pigment(), genome.pigment(), random);
        }
        DinoData father = Objects.requireNonNull(input.father(), "father");
        return PigmentGenes.ofParents(input.mother().pigment(), father.pigment(), random);
    }

    private static ChimeraSplit split(PigmentRates rates, RandomSource random) {
        return random.nextDouble() < rates.chimeraPatchworkChance()
                ? ChimeraSplit.PATCHWORK
                : HALVES.get(random.nextInt(HALVES.size()));
    }

    /** An angle that is far from both other splits: 15 to 75 or 105 to 165 degrees. */
    private static double slant(RandomSource random) {
        double angle =
                SLANT_MIN_DEGREES + (SLANT_MAX_DEGREES - SLANT_MIN_DEGREES) * random.nextDouble();
        return random.nextBoolean() ? angle + QUARTER_TURN_DEGREES : angle;
    }
}
