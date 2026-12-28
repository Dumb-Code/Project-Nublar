package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.HerdMoveControl;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One run of a {@link MoveOperation}: it chooses how the body moves in each tick. It never moves
 * the body itself: {@code Dinosaur.travel} does, once per tick. Server thread only.
 */
public interface BodyMove {
    /**
     * Chooses the motion of this tick. {@link HerdMoveControl} calls it once per control tick.
     *
     * @param animal the animal that moves
     * @return the exact motion, in blocks; {@code null} ends the operation
     */
    @Nullable
    Vec3 motion(Dinosaur animal);

    /**
     * Looks at the body after it moved by {@link #motion}. It reads the contacts of that move or
     * tests the ground under the box: vanilla sets the on-ground flag only in a move with a
     * downward part.
     *
     * @param animal the animal that moved
     * @return whether the operation goes on; {@code false} ends it
     */
    boolean afterMove(Dinosaur animal);
}
