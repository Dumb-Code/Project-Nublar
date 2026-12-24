package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.minecraft.world.entity.EntityType;

/**
 * What a client knows of every species, for the client classes that must not name the data package.
 * Client side; safe on every thread.
 */
public final class SpeciesSnapshot {
    private SpeciesSnapshot() {
        throw new AssertionError("No SpeciesSnapshot instances");
    }

    /**
     * Returns what the server sent of each species, or an empty map while the client is on no
     * server. The map is another object when the server sent the species again, so one comparison
     * with {@code !=} finds a join, a {@code /reload} and a log-out. A sync that is not complete
     * changes nothing.
     */
    public static Map<EntityType<?>, SpeciesProjection> current() {
        return SpeciesRegistry.projections();
    }
}
