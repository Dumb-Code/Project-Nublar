package net.dumbcode.projectnublar.entity.dinosaur.ai;

import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

/**
 * A navigation that tells how its path searches end (F2.2). Code outside the path search asks it
 * through this interface and does not name the class of the navigation. The server thread only.
 */
public interface SearchControl {
    /**
     * Returns how the newest request for a path ended. A path that the navigation gives back
     * because the animal already walks on it counts as a path. It is {@link SearchResult#FAILED}
     * before the first request.
     */
    SearchResult lastResult();

    /** Returns the navigation of an animal, or null when it is not one of these. */
    static @Nullable SearchControl of(Mob animal) {
        return animal.getNavigation() instanceof SearchControl control ? control : null;
    }
}
