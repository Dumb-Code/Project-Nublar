package net.dumbcode.projectnublar.network.s2c;

import io.netty.handler.codec.DecoderException;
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
 * allocates a projection, and more than {@link #MAX_MEDIANS} layer medians in all once it has read
 * them (each projection holds at most {@link SpeciesProjection#MAX_MEDIANS}).
 *
 * @param breedingEnabled the server's {@code features.breeding}
 * @param species         one projection per species record; at most {@link #MAX_SPECIES}, with
 *                        at most {@link #MAX_MEDIANS} layer medians in all
 */
public record SpeciesSyncPayload(boolean breedingEnabled, List<SpeciesProjection> species)
        implements CustomPacketPayload {

    /** The most projections that one payload carries. */
    public static final int MAX_SPECIES = 256;

    /**
     * The most layer medians of all projections together (F1.5 Task 8c). One median takes at most
     * 397 bytes (two names of 64 characters of up to 3 bytes, the sex, two floats), so they take
     * at most about 400 kilobytes, far below the 1 MiB limit of a clientbound payload; with ASCII
     * names, 139 bytes each. The six Beta species name 56.
     */
    public static final int MAX_MEDIANS = 1024;

    /** The payload id, {@code projectnublar:species_sync}. */
    public static final Type<SpeciesSyncPayload> TYPE =
            new Type<>(Constants.modLoc("species_sync"));

    /** The switch, then the bounded projection list. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeciesSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, SpeciesSyncPayload::breedingEnabled,
                    SpeciesProjection.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_SPECIES)),
                    SpeciesSyncPayload::species,
                    SpeciesSyncPayload::decoded);

    /**
     * Keeps an unmodifiable copy of the projections.
     *
     * @throws NullPointerException     if {@code species} or one of its projections is null
     * @throws IllegalArgumentException if {@code species} holds more than {@link #MAX_SPECIES}
     *                                  projections or more than {@link #MAX_MEDIANS} medians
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

    /** The decoded payload; more than {@link #MAX_MEDIANS} medians fail the decode. */
    private static SpeciesSyncPayload decoded(boolean breedingEnabled,
                                              List<SpeciesProjection> species) {
        int medians = medianCount(species);
        if (medians > MAX_MEDIANS) {
            throw new DecoderException("A species sync carries at most " + MAX_MEDIANS
                    + " layer medians, not " + medians);
        }
        return new SpeciesSyncPayload(breedingEnabled, species);
    }

    @Override
    public Type<SpeciesSyncPayload> type() {
        return TYPE;
    }
}
