package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;

/**
 * Eased turning for dinosaurs (playtest 4 fix P12b, motion cause 3). Before, the yaw turned at a fixed 10 degrees
 * per tick until aligned and then stopped (start and end at full rate), and the body yaw copied the yaw: a follower
 * swivelled 30 degrees in 3 hard ticks.
 * <ul>
 *   <li>{@link #yawStep}: the turn rate ramps in by {@link MassRules#turnSpeedUp} per tick up to the animal's top
 *       turn, and ramps out as the rest of the turn gets small, so it lands exactly on the wanted yaw without
 *       overshoot.</li>
 *   <li>{@link #bodyStep}: the body yaw moves {@link #BODY_TURN_FRACTION} of the way to its target each
 *       tick, at most {@link MassRules#bodyMaxStep}, instead of copying it.</li>
 * </ul>
 * The top turn ({@code maxTurn}, in degrees per tick) is the animal's own ({@code Dinosaur.maxTurnDegrees()}: its
 * species, its growth and its agility gene, D757 and D965), and the ramps and the body's cap follow it: an animal
 * that turns faster also starts and stops faster. At a top turn of 10 they have the P13b values (ruling 8): 2
 * degrees per tick for both ramps, and a cap of 15. Pure arithmetic.
 */
public final class TurnEasing {

    /**
     * Each tick the body yaw closes this fraction of the gap to its target yaw. P13b: a third (P12b: half), so
     * the body follows the yaw 1.5 x more slowly; behind a full-rate turn of 10 degrees per tick it lags 20 to 30
     * degrees (P12b: 10 to 20). There a 90-degree gap closes in 14 ticks (P12b: 10).
     */
    static final float BODY_TURN_FRACTION = 1F / 3F;
    /** A body gap this small (degrees) closes at once, so the easing ends instead of creeping. */
    static final float BODY_SNAP_DEGREES = 1F;

    private TurnEasing() {
    }

    /**
     * Returns this tick's signed yaw change toward a yaw {@code delta} degrees away. It ramps in from the previous
     * rate (a previous rate the other way counts as 0) by {@link MassRules#turnSpeedUp} per tick, is never above
     * {@code maxTurn}, brakes near the end by the same {@link MassRules#turnSpeedUp}, and never passes {@code delta}.
     * At a top turn of 10 a 30-degree turn takes 6 ticks: 2, 4, 6, 8, 6.3 and 3.7 degrees.
     *
     * @param delta        the rest of the turn, in degrees, wrapped to [-180, 180)
     * @param previousRate last tick's signed change; 0 if the body did not turn last tick
     * @param maxTurn      the animal's top turn, in degrees per tick, above 0
     * @return the change of this tick, in degrees
     */
    public static float yawStep(float delta, float previousRate, double maxTurn) {
        if (delta == 0F) {
            return 0F;
        }
        float sign = Math.signum(delta);
        float remaining = Math.abs(delta);
        float base = Math.signum(previousRate) == sign ? Math.abs(previousRate) : 0F;
        float speedUp = MassRules.turnSpeedUp(maxTurn);
        // Braking by speedUp degrees per tick, each tick, from this rate ends exactly at the wanted yaw.
        float easeOut = (float) Math.sqrt(2D * speedUp * remaining);
        float rate = Math.min(Math.min((float) maxTurn, easeOut), base + speedUp);
        return sign * Math.min(rate, remaining);
    }

    /**
     * Returns this tick's signed body-yaw change: {@link #BODY_TURN_FRACTION} of the gap, at most
     * {@link MassRules#bodyMaxStep}. That cap is above the top turn, or a body that lags a full-rate turn could never
     * catch up. A gap within {@link #BODY_SNAP_DEGREES} closes at once.
     *
     * @param gap     the degrees from the body yaw to its target yaw, wrapped to [-180, 180)
     * @param maxTurn the animal's top turn, in degrees per tick
     * @return the change of this tick, in degrees
     */
    public static float bodyStep(float gap, double maxTurn) {
        if (Math.abs(gap) <= BODY_SNAP_DEGREES) {
            return gap;
        }
        float cap = MassRules.bodyMaxStep(maxTurn);
        return Math.max(-cap, Math.min(cap, gap * BODY_TURN_FRACTION));
    }
}
