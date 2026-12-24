package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * The model of a skin set that does not draw on the model of its species: the {@code model} object
 * of a {@code look.variants} entry. {@link SpeciesValidation#variantBreaks} checks the ranges.
 * Immutable.
 *
 * @param files {@code files}: the name of the model file and of the animation file, such as {@code
 *     projectnublar:velociraptor_sorna}
 * @param heightBlocks {@code height_blocks}: the height of the model at rest, as measured, in
 *     blocks. The game scales the model from it to the height of the animal
 * @param boundsWidth {@code bounds_width}: the width of the space that the model needs at rest, in
 *     blocks. The game draws the animal while a part of that space is on the screen
 * @param boundsHeight {@code bounds_height}: the height of that space, in blocks
 */
public record SkinModel(
        Identifier files, double heightBlocks, double boundsWidth, double boundsHeight) {
    /** The most UTF-8 bytes of {@code files}: the clients get it with the species. */
    public static final int MAX_FILES_BYTES = 64;

    /** The keys of the {@code model} object, for {@link SpeciesData#NESTED_CODECS}. */
    static final MapCodec<SkinModel> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Identifier.CODEC.fieldOf("files").forGetter(SkinModel::files),
                                    Codec.DOUBLE
                                            .fieldOf("height_blocks")
                                            .forGetter(SkinModel::heightBlocks),
                                    Codec.DOUBLE
                                            .fieldOf("bounds_width")
                                            .forGetter(SkinModel::boundsWidth),
                                    Codec.DOUBLE
                                            .fieldOf("bounds_height")
                                            .forGetter(SkinModel::boundsHeight))
                            .apply(instance, SkinModel::new));

    /** The {@code model} object. */
    public static final Codec<SkinModel> CODEC = MAP_CODEC.codec();

    /**
     * Checks the file name.
     *
     * @throws NullPointerException if {@code files} is null
     */
    public SkinModel {
        Objects.requireNonNull(files, "files");
    }
}
