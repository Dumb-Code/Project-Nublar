package net.dumbcode.projectnublar.entity.dinosaur.ai;

import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

/**
 * What one ask of {@code /projectnublar debug route} found (F2.2). Two of them tell whether the
 * same ask gives the same route. It holds no path, so nobody can walk on it.
 *
 * @param result {@link SearchResult#REFUSED} when no search ran, and {@link SearchResult#FAILED}
 *     when the animal can plan no path now; both hold no route
 * @param reaches whether the route comes to the place
 * @param route the places of the route
 * @param placesLookedAt at how many places the search looked
 * @param placeLimit how many it may look at
 */
public record RouteReport(
        SearchResult result, boolean reaches, Route route, int placesLookedAt, int placeLimit) {
    /** A report keeps so many places of a route, as many as the debug visuals of a herd draw. */
    public static final int KEPT_PLACES = 24;

    /** What {@link #firstDifference} says of two equal routes. */
    public static final int SAME_ROUTE = 0;

    /** The report of an ask that got no place in the path budget. */
    public static final RouteReport REFUSED = withNoRoute(SearchResult.REFUSED);

    /** The report of an ask of an animal that can plan no path now. */
    public static final RouteReport NO_PATH = withNoRoute(SearchResult.FAILED);

    /**
     * The places of a route.
     *
     * @param count how many there are
     * @param digest a number that all of them make, in their order
     * @param first the first {@link #KEPT_PLACES} of them; it cannot be changed
     * @param end the last one; null for no route
     */
    public record Route(int count, long digest, List<BlockPos> first, @Nullable BlockPos end) {
        /** Makes a route; it keeps a copy of the first places. */
        public Route {
            first = List.copyOf(first);
        }
    }

    /** How a search ended. */
    public enum Exit {
        /** It came to the goal. */
        REACHED,
        /** It looked at as many places as it may. */
        LIMIT,
        /** There was no place left to look at. */
        NO_MORE_PLACES
    }

    private static RouteReport withNoRoute(SearchResult result) {
        return new RouteReport(result, false, new Route(0, 0, List.of(), null), 0, 0);
    }

    /**
     * Returns the report of a path.
     *
     * @param path what the search gave
     * @param placesLookedAt at how many places the search looked
     * @param placeLimit how many it may look at
     */
    public static RouteReport of(Path path, int placesLookedAt, int placeLimit) {
        int count = path.getNodeCount();
        List<BlockPos> first = new ArrayList<>(KEPT_PLACES);
        long digest = 0;
        for (int i = 0; i < count; i++) {
            BlockPos place = path.getNodePos(i);
            digest = HashCommon.mix(digest + place.asLong());
            if (i < KEPT_PLACES) {
                first.add(place);
            }
        }
        BlockPos end = count == 0 ? null : path.getNodePos(count - 1);
        Route route = new Route(count, digest, first, end);
        return new RouteReport(
                SearchResult.PATH, path.canReach(), route, placesLookedAt, placeLimit);
    }

    /** Returns how the search ended. Vanilla ends a search one place before its limit. */
    public Exit exit() {
        if (this.reaches) {
            return Exit.REACHED;
        }
        return this.placesLookedAt >= this.placeLimit - 1 ? Exit.LIMIT : Exit.NO_MORE_PLACES;
    }

    /**
     * Compares the route with that of an ask before.
     *
     * @return {@link #SAME_ROUTE}, or the number of the first place that differs, from 1 on. It is
     *     {@link #KEPT_PLACES} and 1 when all the places that both keep are equal, and the routes
     *     differ somewhere behind them
     */
    public int firstDifference(RouteReport before) {
        Route old = before.route;
        if (this.route.count == old.count && this.route.digest == old.digest) {
            return SAME_ROUTE;
        }
        int kept = Math.min(this.route.first.size(), old.first.size());
        for (int i = 0; i < kept; i++) {
            if (!this.route.first.get(i).equals(old.first.get(i))) {
                return i + 1;
            }
        }
        return kept + 1;
    }
}
