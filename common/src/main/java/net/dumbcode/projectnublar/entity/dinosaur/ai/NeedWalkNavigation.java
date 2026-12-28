package net.dumbcode.projectnublar.entity.dinosaur.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;

/**
 * A navigation that searches a second time for a walk to food or water (F2.1). A need behaviour
 * names the goal of its walk here, because the navigation itself knows only a place, not what the
 * walk is for.
 */
public interface NeedWalkNavigation {
    /**
     * Names the goal of the walk that a need behaviour starts now. It replaces the one before. Call
     * it after the walk target is set: the goal counts as long as the animal keeps that target.
     *
     * @param spot the walk target
     */
    void needWalkGoal(BlockPos spot);

    /** Returns whether the animal goes along a path now on a walk whose goal was named here. */
    boolean isOnNeedWalk();

    /** Returns {@link #isOnNeedWalk()} of an animal; false for one with another navigation. */
    static boolean isOnNeedWalk(Mob animal) {
        return animal.getNavigation() instanceof NeedWalkNavigation navigation
                && navigation.isOnNeedWalk();
    }

    /** Names the goal to the navigation of an animal, if it is one of these. */
    static void name(Mob animal, BlockPos spot) {
        if (animal.getNavigation() instanceof NeedWalkNavigation navigation) {
            navigation.needWalkGoal(spot);
        }
    }
}
