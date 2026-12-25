package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.util.RandomSource;

/**
 * The pigment genes of an animal: two copies of each {@link PigmentGene}. An animal with one copy
 * of a condition looks normal and can pass it on; an animal with two copies shows it. An animal can
 * show one condition of each gene, so up to four at once. Immutable.
 *
 * <p>No argument may be null.
 */
public final class PigmentGenes {
    /** An animal with no condition: every copy is normal. */
    public static final PigmentGenes NORMAL = new PigmentGenes(Map.of());

    /** The line {@link #carriedText}; its argument is the list of the names. */
    public static final String CARRIES_KEY = "pigment." + Constants.MODID + ".carries";

    /**
     * The saved form: under each gene's name the {@code first} and the {@code second} copy, by
     * name. A normal copy is not written, and a missing key reads as normal. So does a name that
     * the gene does not know.
     */
    public static final Codec<PigmentGenes> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    copiesField(PigmentGene.DARK),
                                    copiesField(PigmentGene.YELLOW),
                                    copiesField(PigmentGene.RED),
                                    copiesField(PigmentGene.CELLS))
                            .apply(instance, PigmentGenes::ofCopies));

    /** The copies of every gene. */
    private final Map<PigmentGene, Copies> copies;

    /** What {@link #shown()} answers; a client asks it in each frame. */
    private final List<PigmentCondition> shown;

    /**
     * Copies {@code known}; a gene that is not in it has two normal copies.
     *
     * @throws IllegalArgumentException if a copy is a condition of another gene
     */
    private PigmentGenes(Map<PigmentGene, Copies> known) {
        this.copies = new EnumMap<>(PigmentGene.class);
        List<PigmentCondition> shownInOrder = new ArrayList<>();
        for (PigmentGene gene : PigmentGene.values()) {
            Copies ofGene = known.getOrDefault(gene, Copies.NORMAL);
            if (!ofGene.first().fits(gene) || !ofGene.second().fits(gene)) {
                throw new IllegalArgumentException("No copies of the gene " + gene + ": " + ofGene);
            }
            this.copies.put(gene, ofGene);
            if (ofGene.shown() != PigmentCondition.NORMAL) {
                shownInOrder.add(ofGene.shown());
            }
        }
        this.shown = List.copyOf(shownInOrder);
    }

    private static PigmentGenes ofCopies(Copies dark, Copies yellow, Copies red, Copies cells) {
        return new PigmentGenes(
                Map.of(
                        PigmentGene.DARK, dark,
                        PigmentGene.YELLOW, yellow,
                        PigmentGene.RED, red,
                        PigmentGene.CELLS, cells));
    }

    private static RecordCodecBuilder<PigmentGenes, Copies> copiesField(PigmentGene gene) {
        return Copies.codec(gene)
                .optionalFieldOf(gene.getSerializedName(), Copies.NORMAL)
                .forGetter(genes -> genes.copies(gene));
    }

    /**
     * Returns the genes of a young: of each gene one copy of the mother and one of the father, each
     * picked at even odds from the parent's two. It draws two booleans for each gene.
     *
     * @param mother the mother's genes; of a chimera those of its main half
     * @param father the father's genes; of a chimera those of its main half
     * @param random the source of the picks
     * @return the genes, with the mother's copy first
     */
    public static PigmentGenes ofParents(
            PigmentGenes mother, PigmentGenes father, RandomSource random) {
        Map<PigmentGene, Copies> young = new EnumMap<>(PigmentGene.class);
        for (PigmentGene gene : PigmentGene.values()) {
            PigmentCondition ofMother = mother.copies(gene).pick(random);
            PigmentCondition ofFather = father.copies(gene).pick(random);
            young.put(gene, new Copies(ofMother, ofFather));
        }
        return new PigmentGenes(young);
    }

    /**
     * Returns these genes with two new copies of one gene.
     *
     * @param gene the gene
     * @param first its first copy
     * @param second its second copy
     * @return the new genes
     * @throws IllegalArgumentException if a copy is a condition of another gene
     */
    public PigmentGenes with(PigmentGene gene, PigmentCondition first, PigmentCondition second) {
        Map<PigmentGene, Copies> changed = new EnumMap<>(copies);
        changed.put(gene, new Copies(first, second));
        return new PigmentGenes(changed);
    }

    /** Returns the two copies of {@code gene}: also what the animal carries and does not show. */
    public Copies copies(PigmentGene gene) {
        return copies.get(gene);
    }

    /**
     * Returns the condition of one gene that the animal shows. Two equal copies show. Of two
     * different conditions the rarer one shows, and of two that are equally rare the one that
     * stands first in the gene's list. One copy beside a normal one shows nothing.
     *
     * @param gene the gene
     * @return the condition, or {@link PigmentCondition#NORMAL} if the gene shows nothing
     */
    public PigmentCondition shown(PigmentGene gene) {
        return copies(gene).shown();
    }

    /**
     * Returns every condition that the animal shows, in the order of the genes and without {@link
     * PigmentCondition#NORMAL}: an unmodifiable list, empty for an animal that looks normal. It
     * allocates nothing.
     */
    public List<PigmentCondition> shown() {
        return shown;
    }

    /**
     * Returns the line that tells a player what an animal can pass on, such as {@code Carries:
     * albinism, leucism}. It names each condition of which the animal has a copy one time, in the
     * order of the genes, also one that the animal shows. An animal with normal copies alone gets
     * {@code Carries: nothing}.
     *
     * @param genes the genes of the animal
     * @return the translated line
     */
    public static Component carriedText(PigmentGenes genes) {
        List<PigmentCondition> carried = new ArrayList<>();
        for (PigmentGene gene : PigmentGene.values()) {
            Copies ofGene = genes.copies(gene);
            if (ofGene.first() != PigmentCondition.NORMAL) {
                carried.add(ofGene.first());
            }
            if (ofGene.second() != PigmentCondition.NORMAL && ofGene.second() != ofGene.first()) {
                carried.add(ofGene.second());
            }
        }
        if (carried.isEmpty()) {
            carried.add(PigmentCondition.NORMAL);
        }
        return Component.translatable(
                CARRIES_KEY,
                ComponentUtils.formatList(
                        carried,
                        ComponentUtils.DEFAULT_NO_STYLE_SEPARATOR,
                        condition -> Component.translatable(carriedNameKey(condition))));
    }

    /**
     * Returns the translation key of a condition's name in {@link #carriedText}, such as {@code
     * albinism}; for {@link PigmentCondition#NORMAL} that of {@code nothing}.
     */
    public static String carriedNameKey(PigmentCondition condition) {
        return CARRIES_KEY + "." + condition.getSerializedName();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PigmentGenes that && copies.equals(that.copies);
    }

    @Override
    public int hashCode() {
        return copies.hashCode();
    }

    @Override
    public String toString() {
        return "PigmentGenes" + copies;
    }

    /**
     * The two copies of one gene. Their order means nothing for the look. Immutable.
     *
     * @param first one copy; of a bred young the mother's
     * @param second the other copy; of a bred young the father's
     */
    public record Copies(PigmentCondition first, PigmentCondition second) {
        private static final Copies NORMAL =
                new Copies(PigmentCondition.NORMAL, PigmentCondition.NORMAL);

        /**
         * Checks the copies.
         *
         * @throws NullPointerException if a copy is null
         */
        public Copies {
            Objects.requireNonNull(first, "first");
            Objects.requireNonNull(second, "second");
        }

        private static Codec<Copies> codec(PigmentGene gene) {
            Codec<PigmentCondition> condition =
                    PigmentCondition.CODEC.validate(copy ->
                            copy.fits(gene)
                                    ? DataResult.success(copy)
                                    : DataResult.error(
                                            () -> copy + " is no condition of the gene " + gene));
            return RecordCodecBuilder.create(instance ->
                    instance.group(
                                    copyField(condition, "first").forGetter(Copies::first),
                                    copyField(condition, "second").forGetter(Copies::second))
                            .apply(instance, Copies::new));
        }

        private static MapCodec<PigmentCondition> copyField(
                Codec<PigmentCondition> condition, String key) {
            return condition.lenientOptionalFieldOf(key, PigmentCondition.NORMAL);
        }

        private PigmentCondition pick(RandomSource random) {
            return random.nextBoolean() ? first : second;
        }

        private PigmentCondition shown() {
            if (first == second) {
                return first;
            }
            if (first == PigmentCondition.NORMAL || second == PigmentCondition.NORMAL) {
                return PigmentCondition.NORMAL;
            }
            if (first.tier() != second.tier()) {
                return first.tier().isRarerThan(second.tier()) ? first : second;
            }
            return first.compareTo(second) < 0 ? first : second;
        }
    }
}
