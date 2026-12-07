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
 * @param period           {@code fossil.period} of the species record: the geological period
 *                         word, such as {@code cretaceous}, that the Sequencer's info card shows
 */
public record SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period) {

    /** The entity type id, the height as a 4-byte float, then the period as a UTF-8 string. */
    public static final StreamCodec<ByteBuf, SpeciesProjection> STREAM_CODEC =
            StreamCodec.composite(
                    Identifier.STREAM_CODEC, SpeciesProjection::entityType,
                    ByteBufCodecs.FLOAT, SpeciesProjection::baseHeightBlocks,
                    ByteBufCodecs.STRING_UTF8, SpeciesProjection::period,
                    SpeciesProjection::new);

    /**
     * Checks the entity type id and the period.
     *
     * @throws NullPointerException if {@code entityType} or {@code period} is null
     */
    public SpeciesProjection {
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(period, "period");
    }
}
