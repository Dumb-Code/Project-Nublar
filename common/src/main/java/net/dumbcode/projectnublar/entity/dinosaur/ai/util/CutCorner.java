package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

/**
 * The last corner that an animal cut, for the Debug Stick (F2.2): a bend of its path that the body
 * went past without coming to it. A tester sees by it why an animal is beside its path. A place
 * that the body came to is none, and neither is one where the path goes straight on or the landing
 * of a jump.
 *
 * <p>Cost: a look at two numbers for each place that the body passes.
 */
final class CutCorner {
    /** A corner is shown for so long. In ticks. */
    static final int SHOWN_TICKS = 200;

    private @Nullable BlockPos place;
    private long time;

    /**
     * Notes the next place of the path when the body goes on without having come to it, and the
     * path bends there. Call it right before the path advances.
     *
     * @param path the path, not at its end
     * @param isThere whether the body came to the place
     * @param now the game time
     */
    void goOn(Path path, boolean isThere, long now) {
        if (!isThere
                && !(path.getNextNode() instanceof JumpEdge.Landing)
                && bendsAt(path, path.getNextNodeIndex())) {
            this.place = path.getNextNodePos();
            this.time = now;
        }
    }

    private static boolean bendsAt(Path path, int index) {
        if (index == 0 || index == path.getNodeCount() - 1) {
            return false;
        }
        BlockPos at = path.getNodePos(index);
        BlockPos in = at.subtract(path.getNodePos(index - 1));
        return !in.equals(path.getNodePos(index + 1).subtract(at));
    }

    /**
     * Returns the corner; null when there is none, or when it is too old.
     *
     * @param now the game time
     */
    @Nullable
    BlockPos place(long now) {
        return this.age(now) < 0 ? null : this.place;
    }

    /**
     * Returns the age of the corner in ticks; -1 when there is none, or when it is too old.
     *
     * @param now the game time
     */
    int age(long now) {
        long ticks = now - this.time;
        return this.place == null || ticks > SHOWN_TICKS ? -1 : (int) ticks;
    }
}
