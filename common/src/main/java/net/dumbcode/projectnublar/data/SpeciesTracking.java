package net.dumbcode.projectnublar.data;

import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.world.entity.EntityType;

/**
 * How far the server sends each species to a player: {@code behaviour.tracking_range_chunks} of its
 * species file (engineering backlog M0.B00). Each loader's {@code EntityTypeTrackingMixin} gives it
 * to vanilla in place of the range that the entity type was built with.
 *
 * <p>Vanilla reads the range when it adds an entity to a level and keeps it for that entity, so
 * after a data pack reload an animal that is already in a level keeps its old range until it is
 * next added to one: when its chunk loads again, or when it changes the dimension.
 *
 * <p>Thread-safe: it reads one immutable snapshot of {@link SpeciesRegistry}.
 */
public final class SpeciesTracking {
    private SpeciesTracking() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the tracking range of {@code type}: the one of its loaded species record, or {@code
     * builtIn} when it has none (an entity of vanilla or another mod, a species with no file, or
     * any type before the first data load). One map look-up, with no allocation and no log line.
     * Server side, as the records are.
     *
     * @param type an entity type
     * @param builtIn the range that the type was built with, in chunks
     * @return the range in chunks; 1 to 32 for a loaded species
     */
    public static int rangeChunks(EntityType<?> type, int builtIn) {
        SpeciesData species = SpeciesRegistry.records().get(type);
        return species == null ? builtIn : species.behaviour().trackingRangeChunks();
    }
}
