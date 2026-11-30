package net.dumbcode.projectnublar.api.dinosaur;

import io.netty.buffer.ByteBuf;
import java.util.Objects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * The part of one species record that a client needs (engineering backlog M0.B00 "Species data"),
 * sent by the server in {@code SpeciesSyncPayload}. The species name does not travel: the client
 * takes it from the entity type's translation key. Variants join the projection when F2.2 fills
 * them; the variant list of every species file is empty today.
 *
 * <p>Immutable.
 *
 * @param entityType       the id of the species' entity type
 * @param baseHeightBlocks {@code growth.base_height_blocks} of the species record: the adult body
 *                         height, in blocks
 */
public record SpeciesProjection(Identifier entityType, float baseHeightBlocks) {

    /** The entity type id, then the height as a 4-byte float. */
    public static final StreamCodec<ByteBuf, SpeciesProjection> STREAM_CODEC =
            StreamCodec.composite(
                    Identifier.STREAM_CODEC, SpeciesProjection::entityType,
                    ByteBufCodecs.FLOAT, SpeciesProjection::baseHeightBlocks,
                    SpeciesProjection::new);

    /**
     * Checks the entity type id.
     *
     * @throws NullPointerException if {@code entityType} is null
     */
    public SpeciesProjection {
        Objects.requireNonNull(entityType, "entityType");
    }
}
