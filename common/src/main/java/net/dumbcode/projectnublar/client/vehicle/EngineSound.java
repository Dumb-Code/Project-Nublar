package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.EngineTone;

/**
 * What the engine of one vehicle sounds like now: the volumes of its two loops and their pitch. The
 * gas makes it louder and higher, the speed higher. For a listener beside the road it is a little
 * higher while the vehicle comes closer and a little lower while it drives away. Nothing here
 * jumps: every value glides from tick to tick.
 */
final class EngineSound {
    /** In a tick the pitch goes this share of the way to its new value. */
    private static final double PITCH_SHARE = 0.5;

    /**
     * And it goes no farther than this in a tick. A car that passes right beside a player at full
     * speed turns from the high to the low tone in about four ticks, and the small jumps of a car
     * that comes over a bad connection are not heard.
     */
    private static final double PITCH_STEP = 0.05;

    /**
     * Two cars at the highest speed of all come closer by 4.4 blocks per tick. What is faster than
     * this is a teleport.
     */
    private static final double FASTEST_CLOSING = 5.0;

    private double throttle;
    private double pitch = EngineTone.pitch(0.0, 0.0);

    /** The distance to the listener after the last tick; NaN = nobody has listened yet. */
    private double lastDistance = Double.NaN;

    /**
     * Moves the sound on by one tick.
     *
     * @param gas whether the driver holds the gas, also against a wall
     * @param speedShare the speed as a share of the top speed, 0 or more
     * @param distance the way to the player who listens, in blocks; 0 for a rider
     */
    void tick(boolean gas, double speedShare, double distance) {
        throttle = EngineTone.throttle(throttle, gas);
        double closing = lastDistance - distance;
        lastDistance = distance;
        if (!(Math.abs(closing) <= FASTEST_CLOSING)) {
            closing = 0.0;
        }
        double goal = EngineTone.pitch(throttle, speedShare) * EngineTone.doppler(closing);
        pitch += Math.clamp((goal - pitch) * PITCH_SHARE, -PITCH_STEP, PITCH_STEP);
    }

    /** Returns the volume of the idle loop, 0 to 1. */
    double idleVolume() {
        return EngineTone.idleVolume(throttle);
    }

    /** Returns the volume of the driving loop, 0 to 1. */
    double drivingVolume() {
        return throttle;
    }

    /** Returns the pitch of both loops. */
    double pitch() {
        return pitch;
    }
}
