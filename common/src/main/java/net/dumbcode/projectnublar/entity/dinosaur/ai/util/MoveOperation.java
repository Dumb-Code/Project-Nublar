package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.ClimbOut;
import net.dumbcode.projectnublar.entity.dinosaur.HerdMoveControl;

/**
 * What can own the body of a dinosaur for some ticks (F2.1, row B20b). One runs at a time ({@link
 * HerdMoveControl#request}), and nothing else moves the body while it does. No save holds one.
 */
public enum MoveOperation {
    /** No operation: the animal walks, swims or stands. */
    NONE,
    /** The kick out of deep water onto a ledge ({@link ClimbOut}). */
    CLIMB_OUT,
    /** The jump onto a ledge or a fence, or over a fence ({@link JumpEdge}). */
    JUMP,
    /** The walk backward out of a tight spot. */
    REVERSE
}
