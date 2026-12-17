package net.dumbcode.projectnublar.network.s2c;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the server's breeding switch and the projection of every species record of
 * its current data pack load. The server sends it to a player who joins and to every player
 * after {@code /reload}; the client keeps the values until it leaves the server. Wire format: the
 * switch as one byte, the projection count as a var-int, then each projection.
 *
 * <p>Immutable. The decode refuses a count above {@link #MAX_SPECIES} before it reads or
 * allocates a projection, and stops at the first projection that takes the layer medians past
 * {@link #MAX_MEDIANS} in all (each projection holds at most {@link SpeciesProjection#MAX_MEDIANS}).
 *
 * @param breedingEnabled the server's {@code features.breeding}
 * @param species         one projection per species record; at most {@link #MAX_SPECIES}, with
 *                        at most {@link #MAX_MEDIANS} layer medians in all
 */
public record SpeciesSyncPayload(boolean breedingEnabled, List<SpeciesProjection> species)
        implements CustomPacketPayload {

    /** The most projections that one payload carries. */
    public static final int MAX_SPECIES = 256;

    /** Clientbound limit less the switch and the two-byte count of up to 256 species. */
    public static final int MAX_PROJECTION_BYTES = 1_048_576 - 3;

    /**
     * The most layer medians of all projections together (F1.5 Task 8c). One entry with a median
     * takes at most 402 bytes (two names of 64 characters of up to 3 bytes, sex, presence, two
     * floats and the painted colour). The byte budget also covers entries without medians. The six
     * Beta species name 56.
     */
    public static final int MAX_MEDIANS = 1024;

    /** The payload id, {@code projectnublar:species_sync}. */
    public static final Type<SpeciesSyncPayload> TYPE =
            new Type<>(Constants.modLoc("species_sync"));

    /** The projection count as a var-int, then each projection, within both limits. */
    private static final StreamCodec<ByteBuf, List<SpeciesProjection>> SPECIES_CODEC =
            StreamCodec.of(SpeciesSyncPayload::encodeSpecies, SpeciesSyncPayload::decodeSpecies);

    /** The switch, then the bounded projection list. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeciesSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, SpeciesSyncPayload::breedingEnabled,
                    SPECIES_CODEC, SpeciesSyncPayload::species,
                    SpeciesSyncPayload::new);

    /**
     * Keeps an unmodifiable copy of the projections.
     *
     * @throws NullPointerException     if {@code species} or one of its projections is null
     * @throws IllegalArgumentException if {@code species} holds more than {@link #MAX_SPECIES}
     *                                  projections, too many bytes or more than
     *                                  {@link #MAX_MEDIANS} medians
     */
    public SpeciesSyncPayload {
        species = List.copyOf(species);
        if (species.size() > MAX_SPECIES) {
            throw new IllegalArgumentException("A species sync carries at most " + MAX_SPECIES
                    + " projections, not " + species.size());
        }
        int medians = medianCount(species);
        if (medians > MAX_MEDIANS) {
            throw new IllegalArgumentException("A species sync carries at most " + MAX_MEDIANS
                    + " layer medians, not " + medians);
        }
        int remaining = MAX_PROJECTION_BYTES;
        for (SpeciesProjection projection : species) {
            remaining -= projection.encodedBytes();
            if (remaining < 0) {
                throw new IllegalArgumentException("Species projections exceed "
                        + MAX_PROJECTION_BYTES + " bytes");
            }
        }
    }

    /**
     * Returns the number of layer medians of all {@code species} together.
     *
     * @param species the projections
     * @return the sum of their median counts
     */
    public static int medianCount(List<SpeciesProjection> species) {
        int count = 0;
        for (SpeciesProjection projection : species) {
            count += projection.medians().size();
        }
        return count;
    }

    private static void encodeSpecies(ByteBuf buf, List<SpeciesProjection> species) {
        ByteBufCodecs.writeCount(buf, species.size(), MAX_SPECIES);
        for (SpeciesProjection projection : species) {
            SpeciesProjection.STREAM_CODEC.encode(buf, projection);
        }
    }

    /** Reads the projections, and stops at the one that takes the medians past the limit. */
    private static List<SpeciesProjection> decodeSpecies(ByteBuf buf) {
        int count = ByteBufCodecs.readCount(buf, MAX_SPECIES);
        if (buf.readableBytes() > MAX_PROJECTION_BYTES) {
            throw new DecoderException(
                    "Species projections exceed " + MAX_PROJECTION_BYTES + " bytes");
        }
        List<SpeciesProjection> species = new ArrayList<>(count);
        int medians = 0;
        for (int i = 0; i < count; i++) {
            SpeciesProjection projection = SpeciesProjection.STREAM_CODEC.decode(buf);
            medians += projection.medians().size();
            if (medians > MAX_MEDIANS) {
                throw new DecoderException("A species sync carries at most " + MAX_MEDIANS
                        + " layer medians; projection " + (i + 1) + " of " + count
                        + " takes them to " + medians);
            }
            species.add(projection);
        }
        return species;
    }

    @Override
    public Type<SpeciesSyncPayload> type() {
        return TYPE;
    }
}
