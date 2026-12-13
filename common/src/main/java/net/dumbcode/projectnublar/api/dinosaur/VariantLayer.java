package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;

/**
 * One colour layer of one variant (skin set) of a species: the key of a layer's colour, and an
 * entry of the Phenotype gene's layer order (D811). Two variants' layers with the same name are two
 * keys, so each keeps its own colour. Immutable.
 *
 * @param variant the variant id, as the species file's {@code look.variants} names it; {@link
 *     #OWN_SET} for the animal's own set
 * @param layer the layer name, as the layer's texture names it ({@code base} for the base pass)
 */
public record VariantLayer(String variant, String layer) {
    /**
     * The variant id of the animal's own set: its biome-decided variant. Until F2.2 adds variant
     * ids to the species files, it is the only set of every species.
     */
    public static final String OWN_SET = "";

    /**
     * The longest id (a variant, layer, horn or special-gene name). Ids are short names such as
     * {@code sorna} or {@code body-stripes}; the bound limits what a forged packet makes the server
     * allocate.
     */
    public static final int MAX_ID_LENGTH = 64;

    /** A look id: 1 to {@link #MAX_ID_LENGTH} characters. */
    static final Codec<String> ID = Codec.string(1, MAX_ID_LENGTH);

    /** A variant id or {@link #OWN_SET}: 0 to {@link #MAX_ID_LENGTH} characters. */
    static final Codec<String> VARIANT_ID = Codec.string(0, MAX_ID_LENGTH);

    /** The saved keys: {@code variant} (left out for {@link #OWN_SET}) and {@code layer}. */
    public static final MapCodec<VariantLayer> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    VARIANT_ID
                                            .optionalFieldOf("variant", OWN_SET)
                                            .forGetter(VariantLayer::variant),
                                    ID.fieldOf("layer").forGetter(VariantLayer::layer))
                            .apply(instance, VariantLayer::new));

    /** The saved form: the keys of {@link #MAP_CODEC} in one compound. */
    public static final Codec<VariantLayer> CODEC = MAP_CODEC.codec();

    /**
     * Checks the ids.
     *
     * @throws NullPointerException if an id is null
     * @throws IllegalArgumentException if the layer is empty, or an id is longer than {@link
     *     #MAX_ID_LENGTH}
     */
    public VariantLayer {
        checkVariantId("variant", variant);
        checkId("layer", layer);
    }

    /**
     * Checks a look id as {@link #ID} does on save: 1 to {@link #MAX_ID_LENGTH} characters. The
     * look records call it, so no value that they build fails to save or sync.
     *
     * @param what the id's name, for the message
     * @param id the id
     * @throws NullPointerException if {@code id} is null
     * @throws IllegalArgumentException if {@code id} is empty or too long
     */
    static void checkId(String what, String id) {
        Objects.requireNonNull(id, what);
        if (id.isEmpty() || id.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException(
                    what + " must be 1 to " + MAX_ID_LENGTH + " characters: " + id);
        }
    }

    /**
     * Checks a variant id as {@link #VARIANT_ID} does on save: 0 to {@link #MAX_ID_LENGTH}
     * characters, where "" is {@link #OWN_SET}.
     *
     * @param what the id's name, for the message
     * @param id the id
     * @throws NullPointerException if {@code id} is null
     * @throws IllegalArgumentException if {@code id} is too long
     */
    static void checkVariantId(String what, String id) {
        Objects.requireNonNull(id, what);
        if (id.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException(
                    what + " must be at most " + MAX_ID_LENGTH + " characters: " + id);
        }
    }

    /**
     * Returns the layer of the animal's own set.
     *
     * @param layer the layer name
     * @return the key
     */
    public static VariantLayer ownSet(String layer) {
        return new VariantLayer(OWN_SET, layer);
    }
}
