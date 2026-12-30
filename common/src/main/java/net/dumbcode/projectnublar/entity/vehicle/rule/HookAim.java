package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * What a click does for a player who carries the hook of a winch, at the place that he aims at. The
 * lengths are whole blocks, as he reads them.
 *
 * @param target what he aims at
 * @param blocks the length of the cable to that place, rounded up; at nothing, to himself
 * @param range the longest cable, rounded down
 * @param isTooFar whether the server refuses the hook there because the cable is too short
 */
public record HookAim(Target target, int blocks, int range, boolean isTooFar) {
    /** What a player with a hook in his hand aims at. */
    public enum Target {
        /** Nothing that takes the hook. */
        NOTHING,
        BLOCK,
        /** The bumper from which the hook comes. */
        BUMPER,
        /** A vehicle that takes the hook. */
        VEHICLE,
        /**
         * A vehicle that takes no hook: its own one is out, another one tows it, or it is the one
         * with this winch.
         */
        VEHICLE_ON_A_CABLE,
        /** A vehicle that is fixed on the deck of another one: it takes no hook. */
        VEHICLE_TIED_DOWN
    }

    /**
     * Returns the values for a target.
     *
     * @param target what the player aims at
     * @param length the length of the cable to that place, in blocks
     * @param range the longest cable, in blocks
     */
    public static HookAim of(Target target, double length, double range) {
        boolean takesTheHook = target == Target.BLOCK || target == Target.VEHICLE;
        return new HookAim(
                target,
                WinchRule.shownBlocks(length),
                (int) range,
                takesTheHook && WinchRule.reach(length, range) == WinchRule.Reach.TOO_FAR);
    }
}
