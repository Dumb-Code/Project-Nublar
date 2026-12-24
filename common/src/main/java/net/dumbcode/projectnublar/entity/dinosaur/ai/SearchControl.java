package net.dumbcode.projectnublar.entity.dinosaur.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

/**
 * A navigation that tells how its path searches end, and that takes the rules of a journey (F2.2).
 * Code outside the path search asks it through this interface and does not name the class of the
 * navigation. The server thread only.
 *
 * <p>Many animals can want a path in one tick, and only some searches run in it. So each caller
 * reads {@link #lastResult} right after its request. After {@link SearchResult#REFUSED} nothing has
 * failed: the caller keeps its goal and asks again in the next tick.
 */
public interface SearchControl {
    /**
     * Returns how the newest request for a path ended. A path that the navigation gives back
     * because the animal already walks on it counts as a path. It is {@link SearchResult#FAILED}
     * before the first request.
     */
    SearchResult lastResult();

    /**
     * Gives up the open request of the animal, if there is one: it leaves each line in which it
     * waits. Call it when an asker does not want its path any more. {@link #lastResult} reads
     * {@link SearchResult#FAILED} after it.
     */
    void withdrawRequest();

    /**
     * Gives up the open request as {@link #withdrawRequest}, but only when it goes to this goal. An
     * asker that is not alone uses it, so that it leaves the request of another one in its line.
     */
    void withdrawRequestTo(BlockPos goal);

    /**
     * Sets the limits of each search to one goal: the first one, a second try, a new path to the
     * same goal. A search to another goal has none, and it leaves these in place. They replace the
     * ones before and end with {@link #clearJourneyLimits}.
     *
     * <p>When the animal walks to that goal already and the rest of its path breaks the limits, it
     * gives the path up now.
     *
     * @param goal the goal
     * @param jumpRiseBlocks the highest rise that the way may jump, in blocks; 0 for no jump
     * @param stepRiseBlocks the highest rise that the way may step up, in blocks; the step height
     *     of the animal still counts. A step down has no limit
     * @param swimAllowed whether the way may lead through water in which the animal swims. One that
     *     swims already still finds its way out
     */
    void setJourneyLimits(
            BlockPos goal, double jumpRiseBlocks, double stepRiseBlocks, boolean swimAllowed);

    /** Sets the limits of each search to one goal, with each step that the animal can take. */
    default void setJourneyLimits(BlockPos goal, double jumpRiseBlocks, boolean swimAllowed) {
        this.setJourneyLimits(goal, jumpRiseBlocks, Double.POSITIVE_INFINITY, swimAllowed);
    }

    /** Ends the limits of {@link #setJourneyLimits}. */
    void clearJourneyLimits();

    /** Returns the highest rise that the animal jumps now, in blocks; 0 when it does not jump. */
    double jumpRiseBlocks();

    /**
     * Searches a new way to a place that goes round one cell, also when the animal walks to that
     * place already. A way over the cell or beside it costs 16 more, once for each time that it
     * comes there, so the search still takes the only way there is. When the new way does not reach
     * the place, the animal keeps the path that it walks to it.
     *
     * @param target the goal
     * @param blocked the cell, as a place of a path
     * @return the new path or the one in use, or null when there is none now ({@link #lastResult}
     *     says why)
     */
    @Nullable
    Path searchAvoiding(BlockPos target, BlockPos blocked);

    /**
     * Asks one new path to the goal of the path in use, as after a block that changed on its way.
     * The animal walks on along the old path until it has the new one, and it keeps the old one
     * when there is no way now. The search goes through all gates. When it is refused, when the
     * animal is in the air, or right after another new plan, the ask stays open, and the animal
     * asks again itself in each tick.
     *
     * @return whether the animal goes along a new path now
     */
    boolean requestReplacement();

    // The debug tools.

    /**
     * Searches a way to a place and walks none of it. It is a new search with the animal's own
     * rules, and it takes one place of the path budget of the level. It changes nothing for the
     * animal: not its path, its open request or {@link #lastResult}. When the budget has no place
     * left the ask waits in no line.
     *
     * @param target the place; a goal in the air or in a solid block moves as that of a walk does
     */
    RouteReport inspect(BlockPos target);

    /**
     * Returns the last place of a path that the body went past without coming to it; null with none
     * in the last 200 ticks.
     */
    @Nullable
    BlockPos lastCutCorner();

    /** Returns the age of {@link #lastCutCorner} in ticks, or -1 when that is null. */
    int ticksSinceCutCorner();

    /**
     * Returns whether the newest request of an animal was refused: no search ran, and the animal
     * asks again in the next tick.
     */
    static boolean isRefused(Mob animal) {
        SearchControl control = of(animal);
        return control != null && control.lastResult() == SearchResult.REFUSED;
    }

    /** Returns the navigation of an animal, or null when it is not one of these. */
    static @Nullable SearchControl of(Mob animal) {
        return animal.getNavigation() instanceof SearchControl control ? control : null;
    }
}
