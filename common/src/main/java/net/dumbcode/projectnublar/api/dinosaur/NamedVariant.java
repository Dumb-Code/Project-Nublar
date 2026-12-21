package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One named variant of a species (D800), an entry of {@code look.named_variants} in its file: a
 * skin set with a name and gene values of its own. The player picks it in the Variant row of the
 * Edit tab; it uses no edit slot. Immutable.
 *
 * @param id {@code id}: the name of the variant, {@code [a-z0-9_]}, 1 to 32 characters
 * @param skin {@code skin}: the skin set that it draws, an id of {@code look.variants}; {@link
 *     VariantLayer#OWN_SET} when the key is absent. A file cannot name the own set: an empty text
 *     or a JSON null fails it
 * @param genes {@code genes}: the percent of each gene that it sets, only genes of {@link #GENES},
 *     each from −100 to +100. A species file holds them as written; the Edit tab's view holds them
 *     as the animal gets them ({@link #appliedAt})
 */
public record NamedVariant(String id, String skin, Map<Genes.Gene, Double> genes) {
    /** The most named variants of one species. */
    public static final int MAX_PER_SPECIES = 16;

    /** The names of the genes that a named variant can set, in the order in which a list shows. */
    public static final List<String> GENES =
            List.of(
                    "aggression",
                    "intelligence",
                    "social",
                    "tamability",
                    "nocturnal",
                    "stress_tolerance",
                    "agility");

    /** The largest gene value of a file, up or down, in percent. */
    private static final int MAX_PERCENT = 100;

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]{1,32}");

    private static final Codec<String> ID_CODEC =
            Codec.STRING.validate(id ->
                    ID_PATTERN.matcher(id).matches()
                            ? DataResult.success(id)
                            : DataResult.error(() -> idMessage(id)));

    private static final Codec<Genes.Gene> GENE_CODEC =
            Codec.STRING.comapFlatMap(NamedVariant::geneOf, Genes.Gene::name);

    private static final String SKIN_KEY = "skin";

    /**
     * The {@code skin} key: absent for the own set, else a variant id of 1 to {@link
     * VariantLayer#MAX_ID_LENGTH} characters. Not {@code optionalFieldOf}: {@code JsonOps} reads a
     * JSON null as an absent key there, and a null skin must fail the file (D436). Its map still
     * lists the key, with the null, in {@code entries}.
     */
    private static final MapCodec<String> SKIN_CODEC =
            new MapCodec<>() {
                @Override
                public <T> Stream<T> keys(DynamicOps<T> ops) {
                    return Stream.of(ops.createString(SKIN_KEY));
                }

                @Override
                public <T> DataResult<String> decode(DynamicOps<T> ops, MapLike<T> input) {
                    T value = input.get(SKIN_KEY);
                    if (value != null) {
                        return VariantLayer.ID
                                .parse(ops, value)
                                .mapError(message -> SKIN_KEY + ": " + message);
                    }
                    return hasKey(ops, input, SKIN_KEY)
                            ? DataResult.error(() -> SKIN_KEY + ": null is no variant id")
                            : DataResult.success(VariantLayer.OWN_SET);
                }

                @Override
                public <T> RecordBuilder<T> encode(
                        String skin, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                    return skin.isEmpty()
                            ? prefix
                            : prefix.add(SKIN_KEY, VariantLayer.ID.encodeStart(ops, skin));
                }
            };

    /** The keys of one {@code named_variants} entry, for {@link SpeciesData#NESTED_CODECS}. */
    static final MapCodec<NamedVariant> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    ID_CODEC.fieldOf("id").forGetter(NamedVariant::id),
                                    SKIN_CODEC.forGetter(NamedVariant::skin),
                                    Codec.unboundedMap(
                                                    GENE_CODEC,
                                                    Codec.doubleRange(-MAX_PERCENT, MAX_PERCENT))
                                            .fieldOf("genes")
                                            .forGetter(NamedVariant::genes))
                            .apply(instance, NamedVariant::new));

    /** One entry of the {@code named_variants} list. */
    public static final Codec<NamedVariant> CODEC = MAP_CODEC.codec();

    /**
     * The synced form, with no NBT: the two ids, then each gene's name and value. An id or a name
     * of more than {@link VariantLayer#MAX_ID_LENGTH} characters, and more genes than {@link
     * #GENES}, fail the decode before anything is made of them.
     */
    public static final StreamCodec<ByteBuf, NamedVariant> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                    NamedVariant::id,
                    ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                    NamedVariant::skin,
                    ByteBufCodecs.map(
                            HashMap::new,
                            ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH)
                                    .map(
                                            name -> geneOf(name).getOrThrow(DecoderException::new),
                                            Genes.Gene::name),
                            ByteBufCodecs.DOUBLE,
                            GENES.size()),
                    NamedVariant::genes,
                    NamedVariant::new);

    /**
     * Copies the genes and checks the components as the file's codec does.
     *
     * @throws NullPointerException if a component, a gene or a value is null
     * @throws IllegalArgumentException if the id does not match its pattern, the skin is longer
     *     than {@link VariantLayer#MAX_ID_LENGTH}, a gene is not in {@link #GENES}, or a value is
     *     not a number from −100 to +100
     */
    public NamedVariant {
        Objects.requireNonNull(id, "id");
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException(idMessage(id));
        }
        VariantLayer.checkVariantId("skin", skin);
        genes = Map.copyOf(genes);
        genes.forEach(NamedVariant::checkGene);
    }

    /**
     * Returns the percent that the animal gets for a gene: the written value, cut to the range of
     * the gene sliders at 100 % DNA.
     *
     * @param gene the gene
     * @param sliderRange how far in percent a gene slider moves at 100 % DNA, 0 or more
     * @return the percent, from −{@code sliderRange} to +{@code sliderRange}; 0 for a gene that the
     *     variant does not set
     * @throws IllegalArgumentException if {@code sliderRange} is below 0
     */
    public double applied(Genes.Gene gene, int sliderRange) {
        return Math.clamp(this.genes.getOrDefault(gene, 0D), -sliderRange, sliderRange);
    }

    /**
     * Returns the variant with each of its gene values as the animal gets it ({@link #applied}).
     *
     * @param sliderRange how far in percent a gene slider moves at 100 % DNA, 0 or more
     * @return a variant with the same id, skin and genes
     * @throws IllegalArgumentException if {@code sliderRange} is below 0
     */
    public NamedVariant appliedAt(int sliderRange) {
        return new NamedVariant(
                this.id,
                this.skin,
                this.genes.keySet().stream()
                        .collect(
                                Collectors.toMap(
                                        gene -> gene, gene -> applied(gene, sliderRange))));
    }

    private static DataResult<Genes.Gene> geneOf(String name) {
        return GENES.contains(name)
                ? DataResult.success(Genes.byName(name))
                : DataResult.error(() -> "Not a gene of " + GENES + ": " + name);
    }

    /** Returns true when the map has the key, also with a value that its {@code get} hides. */
    private static <T> boolean hasKey(DynamicOps<T> ops, MapLike<T> input, String key) {
        return input.entries()
                .anyMatch(entry ->
                        ops.getStringValue(entry.getFirst())
                                .result()
                                .filter(key::equals)
                                .isPresent());
    }

    private static void checkGene(Genes.Gene gene, double percent) {
        if (!GENES.contains(gene.name())) {
            throw new IllegalArgumentException("Not a gene of " + GENES + ": " + gene.name());
        }
        // The negated form also refuses NaN.
        if (!(Math.abs(percent) <= MAX_PERCENT)) {
            throw new IllegalArgumentException(
                    gene.name() + " must be within ±" + MAX_PERCENT + ": " + percent);
        }
    }

    private static String idMessage(String id) {
        return "The id of a named variant must match " + ID_PATTERN + ": " + id;
    }
}
