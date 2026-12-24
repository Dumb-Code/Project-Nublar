package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * The graze and rest spots that the members of one herd reserved, at most one for each member. Part
 * of {@link DinoGroup}. Game thread only.
 */
final class GrazeSpots {

    private final Map<UUID, HerdArea.Point> spots = new HashMap<>();
    private final Collection<HerdArea.Point> spotView =
            Collections.unmodifiableCollection(this.spots.values());

    void reserve(UUID member, double x, double z) {
        this.spots.put(member, new HerdArea.Point(x, z));
    }

    void release(UUID member) {
        this.spots.remove(member);
    }

    void clear() {
        this.spots.clear();
    }

    /** The member's spot, or {@code null} without one. */
    @Nullable
    HerdArea.Point of(UUID member) {
        return this.spots.get(member);
    }

    /** Every reserved spot, the leader's included, as a read-only view (debug visuals). */
    Collection<HerdArea.Point> all() {
        return this.spotView;
    }

    /** The other members' reserved spots, as a new list (spot picks only). */
    List<HerdArea.Point> allExcept(UUID member) {
        List<HerdArea.Point> reserved = new ArrayList<>(this.spots.size());
        for (Map.Entry<UUID, HerdArea.Point> entry : this.spots.entrySet()) {
            if (!entry.getKey().equals(member)) {
                reserved.add(entry.getValue());
            }
        }
        return reserved;
    }
}
