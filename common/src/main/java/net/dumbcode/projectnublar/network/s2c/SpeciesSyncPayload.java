package net.dumbcode.projectnublar.network.s2c;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: one chunk of the species snapshot, which is the server's breeding switch and
 * the projection of every species record of its current data pack load. The server sends every
 * chunk to a player who joins and to every player after {@code /reload}; the client installs them
 * together when it has them all, and keeps the values until it leaves the server. Wire format: the
 * switch as one byte, the {@link Chunk}, the projection count as a var-int, then each projection.
 *
 * <p>Immutable. The decode refuses a wrong chunk number and a count above {@link #MAX_SPECIES}
 * before it reads or allocates a projection, and stops at the first projection that takes the layer
 * medians past {@link #MAX_MEDIANS} in all (each projection holds at most
 * {@link SpeciesProjection#MAX_MEDIANS}).
 *
 * @param breedingEnabled the server's {@code features.breeding}
 * @param chunk           which chunk of which snapshot this is
 * @param species         the projections of this chunk; at most {@link #MAX_SPECIES}, with at most
 *                        {@link #MAX_MEDIANS} layer medians in all
 */
public record SpeciesSyncPayload(
        boolean breedingEnabled, Chunk chunk, List<SpeciesProjection> species)
        implements CustomPacketPayload {

    /** The most projections of one snapshot, in all its chunks together. */
    public static final int MAX_SPECIES = 256;

    /** The most chunks of one snapshot. */
    public static final int MAX_CHUNKS = 16;

    /** The most bytes of one payload: half of vanilla's limit for a payload to the client. */
    public static final int MAX_SNAPSHOT_BYTES = 524_288;

    /**
     * The most bytes of the projections of one payload: the payload less the switch (1), the
     * generation (up to 5), the chunk index and count (1 each) and the projection count (up to 2).
     */
    public static final int MAX_PROJECTION_BYTES = MAX_SNAPSHOT_BYTES - 10;

    /**
     * The most layer medians of one snapshot, in all its chunks together (F1.5 Task 8c). The six
     * Beta species name 56.
     */
    public static final int MAX_MEDIANS = 1024;

    /** The payload id, {@code projectnublar:species_sync}. */
    public static final Type<SpeciesSyncPayload> TYPE =
            new Type<>(Constants.modLoc("species_sync"));

    /** The projection count as a var-int, then each projection, within both limits. */
    private static final StreamCodec<ByteBuf, List<SpeciesProjection>> SPECIES_CODEC =
            StreamCodec.of(SpeciesSyncPayload::encodeSpecies, SpeciesSyncPayload::decodeSpecies);

    /** The switch, the chunk, then the bounded projection list. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeciesSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, SpeciesSyncPayload::breedingEnabled,
                    Chunk.STREAM_CODEC, SpeciesSyncPayload::chunk,
                    SPECIES_CODEC, SpeciesSyncPayload::species,
                    SpeciesSyncPayload::new);

    /**
     * Keeps an unmodifiable copy of the projections.
     *
     * @throws NullPointerException     if {@code chunk}, {@code species} or one of its projections
     *                                  is null
     * @throws IllegalArgumentException if {@code species} holds more than {@link #MAX_SPECIES}
     *                                  projections, too many bytes or more than
     *                                  {@link #MAX_MEDIANS} medians
     */
    public SpeciesSyncPayload {
        Objects.requireNonNull(chunk, "chunk");
        species = List.copyOf(species);
        requireWithinLimits(species);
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
     * Returns the payloads of one snapshot: whole projections, in order, in as many chunks as they
     * need, and one chunk for no projection, because the switch travels too. The byte bounds of a
     * projection keep the largest snapshot at 7 chunks, below {@link #MAX_CHUNKS}.
     *
     * @param breedingEnabled the server's {@code features.breeding}
     * @param generation      the server's number of the data load
     * @param species         the projections of every species record
     * @return the payloads in chunk order, at least one; the list cannot be changed
     * @throws IllegalArgumentException if {@code species} holds more than {@link #MAX_SPECIES}
     *                                  projections or {@link #MAX_MEDIANS} medians
     * @throws io.netty.handler.codec.EncoderException if a projection has a text over its bound
     */
    public static List<SpeciesSyncPayload> ofSnapshot(
            boolean breedingEnabled, int generation, List<SpeciesProjection> species) {
        requireWithinLimits(species);
        List<List<SpeciesProjection>> chunks = chunksOf(species);
        List<SpeciesSyncPayload> payloads = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            payloads.add(new SpeciesSyncPayload(breedingEnabled,
                    new Chunk(generation, i, chunks.size()), chunks.get(i)));
        }
        return List.copyOf(payloads);
    }

    private static List<List<SpeciesProjection>> chunksOf(List<SpeciesProjection> species) {
        List<List<SpeciesProjection>> chunks = new ArrayList<>();
        List<SpeciesProjection> chunk = new ArrayList<>();
        chunks.add(chunk);
        int bytesLeft = MAX_PROJECTION_BYTES;
        for (SpeciesProjection projection : species) {
            int bytes = projection.encodedBytes();
            if (bytes > bytesLeft) {
                chunk = new ArrayList<>();
                chunks.add(chunk);
                bytesLeft = MAX_PROJECTION_BYTES;
            }
            chunk.add(projection);
            bytesLeft -= bytes;
        }
        return chunks;
    }

    private static void requireWithinLimits(List<SpeciesProjection> species) {
        if (species.size() > MAX_SPECIES) {
            throw new IllegalArgumentException("A species sync carries at most " + MAX_SPECIES
                    + " projections, not " + species.size());
        }
        int medians = medianCount(species);
        if (medians > MAX_MEDIANS) {
            throw new IllegalArgumentException("A species sync carries at most " + MAX_MEDIANS
                    + " layer medians, not " + medians);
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

    /**
     * The place of one payload in the snapshot that it belongs to. Immutable.
     *
     * @param generation the server's number of the data load that the snapshot shows
     * @param index      the place of this chunk, from 0
     * @param count      the number of chunks of the snapshot, 1 to {@link #MAX_CHUNKS}
     */
    public record Chunk(int generation, int index, int count) {
        /**
         * The three numbers as var-ints. A count outside 1 to {@link #MAX_CHUNKS} and an index that
         * is not below the count fail the decode.
         */
        public static final StreamCodec<ByteBuf, Chunk> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, Chunk::generation,
                        ByteBufCodecs.VAR_INT, Chunk::index,
                        ByteBufCodecs.VAR_INT, Chunk::count,
                        Chunk::decoded);

        /**
         * Checks the place.
         *
         * @throws IllegalArgumentException if {@code count} is outside 1 to {@link #MAX_CHUNKS}, or
         *                                  {@code index} is outside 0 to {@code count} - 1
         */
        public Chunk {
            if (count < 1 || count > MAX_CHUNKS || index < 0 || index >= count) {
                throw new IllegalArgumentException("No chunk " + index + " of " + count
                        + ": a species snapshot has 1 to " + MAX_CHUNKS + " chunks, from 0");
            }
        }

        private static Chunk decoded(int generation, int index, int count) {
            try {
                return new Chunk(generation, index, count);
            } catch (IllegalArgumentException e) {
                throw new DecoderException(e.getMessage(), e);
            }
        }
    }
}
