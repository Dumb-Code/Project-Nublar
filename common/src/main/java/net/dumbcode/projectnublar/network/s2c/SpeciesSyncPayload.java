package net.dumbcode.projectnublar.network.s2c;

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
 * allocates a projection.
 *
 * @param breedingEnabled the server's {@code features.breeding}
 * @param species         one projection per species record; at most {@link #MAX_SPECIES}
 */
public record SpeciesSyncPayload(boolean breedingEnabled, List<SpeciesProjection> species)
        implements CustomPacketPayload {

    /** The most projections that one payload carries. */
    public static final int MAX_SPECIES = 256;

    /** The payload id, {@code projectnublar:species_sync}. */
    public static final Type<SpeciesSyncPayload> TYPE =
            new Type<>(Constants.modLoc("species_sync"));

    /** The switch, then the bounded projection list. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeciesSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, SpeciesSyncPayload::breedingEnabled,
                    SpeciesProjection.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_SPECIES)),
                    SpeciesSyncPayload::species,
                    SpeciesSyncPayload::new);

    /**
     * Keeps an unmodifiable copy of the projections.
     *
     * @throws NullPointerException     if {@code species} or one of its projections is null
     * @throws IllegalArgumentException if {@code species} holds more than {@link #MAX_SPECIES}
     *                                  projections
     */
    public SpeciesSyncPayload {
        species = List.copyOf(species);
        if (species.size() > MAX_SPECIES) {
            throw new IllegalArgumentException("A species sync carries at most " + MAX_SPECIES
                    + " projections, not " + species.size());
        }
    }

    @Override
    public Type<SpeciesSyncPayload> type() {
        return TYPE;
    }
}
