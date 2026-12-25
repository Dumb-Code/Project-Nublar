package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * The two gates that one herd has for the path searches of its members (F2.2). In game a member
 * that is held back keeps its goal and gets its path some ticks later, so a stuck herd costs no
 * more than a small one.
 *
 * <ul>
 *   <li><b>The fallback gate:</b> {@value #PER_TICK} fallback paths of the herd in one tick, and
 *       {@value #COOLDOWN_TICKS} ticks between two of one member.
 *   <li><b>The large gate,</b> only in a herd of a species whose adult is {@value
 *       #LARGE_BOX_BLOCKS} blocks wide or more: {@value #LARGE_PER_TICK} search of any kind in one
 *       tick. It counts each search of each member: a leg of the leader, a fallback path, a walk to
 *       food or water, a hunt, a new path to the same goal, a second try.
 * </ul>
 *
 * <p>{@link #gatesOf} tells which of them a search must pass. The path search asks them together
 * with the gate of the level ({@link SearchAdmission#admitAll}), and a place is spent only when the
 * search runs. So a member that its herd holds back takes no place of the level. An asker keeps its
 * place in a line while its asks are at most 20 ticks apart. One budget per herd, whatever its
 * bands. The server thread only.
 */
public final class FallbackBudget {
    static final int PER_TICK = 2;
    static final int COOLDOWN_TICKS = 60;
    static final int LARGE_PER_TICK = 1;

    /** An adult with a movement box so wide belongs to a large species. In blocks. */
    static final double LARGE_BOX_BLOCKS = 2.0;

    private static final SearchAdmission[] NO_GATES = {};

    private final SearchAdmission fallbackGate = new SearchAdmission(PER_TICK, COOLDOWN_TICKS);
    private final SearchAdmission largeGate = new SearchAdmission(LARGE_PER_TICK, 0);

    // The fallback gate comes first. A member that waits for its next fallback path then stands in
    // no line of the large gate, where it would hold back each mate that asks before it.
    private final SearchAdmission[] fallbackGates = {this.fallbackGate};
    private final SearchAdmission[] largeGates = {this.largeGate};
    private final SearchAdmission[] largeFallbackGates = {this.fallbackGate, this.largeGate};

    /**
     * Returns the gates of its herd that a search of an animal must pass, in the order of asking.
     * The gate of the level comes after them. The array is empty for an animal with no herd. It
     * belongs to the herd: the caller copies it and changes nothing in it.
     *
     * <p>The goal is that of a fallback path when it lies in the block column of the goal that the
     * follower named to its move control: vanilla moves the goal of a search up or down to the
     * ground.
     *
     * @param animal the animal that wants to search
     * @param goal where it wants to go
     */
    public static SearchAdmission[] gatesOf(Dinosaur animal, BlockPos goal) {
        DinoGroup herd = GroupManager.groupOf(animal);
        if (herd == null) {
            return NO_GATES;
        }
        BlockPos named =
                animal.getMoveControl() instanceof HerdMoveControl control
                        ? control.fallbackGoal()
                        : null;
        return herd.fallbacks()
                .gates(isLargeSpecies(animal.getType().getWidth()), isInColumn(goal, named));
    }

    /**
     * Whether the adults of a species count as large.
     *
     * @param adultWidth the width of the movement box of an adult, in blocks
     */
    static boolean isLargeSpecies(double adultWidth) {
        return adultWidth >= LARGE_BOX_BLOCKS;
    }

    private static boolean isInColumn(BlockPos goal, @Nullable BlockPos named) {
        return named != null && goal.getX() == named.getX() && goal.getZ() == named.getZ();
    }

    /** Returns the gates of one search, as {@link #gatesOf} does. */
    SearchAdmission[] gates(boolean isLargeSpecies, boolean isFallback) {
        if (isLargeSpecies) {
            return isFallback ? this.largeFallbackGates : this.largeGates;
        }
        return isFallback ? this.fallbackGates : NO_GATES;
    }

    /**
     * The guard held the path of a member and stopped it ({@code HerdMoveControl.PATH_HOLD_TICKS}):
     * its time between two fallback paths starts again, so it does not ask for the same path at
     * once (playtest 2 fix P8a).
     */
    void holdEnded(UUID member, long gameTime) {
        this.fallbackGate.restartWait(member, gameTime);
    }

    /** Drops a member that left the herd. */
    void forget(UUID member) {
        this.fallbackGate.forget(member);
        this.largeGate.forget(member);
    }
}
