package net.dumbcode.projectnublar.entity.dinosaur.ai;

import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

/**
 * A move control that takes a swimmer out of deep water (F2.1): it finds the way, and it climbs
 * onto a ledge when the path of the animal goes over one.
 */
public interface LedgeSwimmer {
    /**
     * Returns for how many ticks in a row the animal has been swimming, 0 while it does not. An
     * animal that wades does not swim.
     */
    int swimTicks();

    /**
     * Looks for the nearest dry ledge that the animal can climb, and gives the path onto it. It
     * costs one path search most of the time, and at most 6. A ledge that did not work is not given
     * again before all others were tried or the animal is at another place.
     *
     * @return a path for the navigation, or {@code null} when this search found none; the next one
     *     tries other ledges
     */
    @Nullable
    Path findPathToLedge();
}
