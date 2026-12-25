package net.dumbcode.projectnublar.entity.dinosaur.animation;

/**
 * How far the leg clip of an animal is meant to be, in ticks of the clip: the way of the legs
 * beside the way of the body. The game draws a body on its way from its last place to its new one,
 * evenly over the tick. The clock runs through the tick in the same way, at the rate that this
 * tick's move needs. So the legs keep pace with the drawn body on every frame, however many frames
 * the game draws in a tick. Client thread only.
 */
final class LegClock {
    private double ticksBefore;
    private double rate;

    /**
     * Starts a client tick.
     *
     * @param rate how many ticks of the clip the legs go in this tick, 0 or more
     */
    void tick(double rate) {
        this.ticksBefore += this.rate;
        this.rate = rate;
    }

    /** Returns the rate of this tick: 1 plays the clip as made. */
    double rate() {
        return this.rate;
    }

    /**
     * Returns how far the clip is meant to be on a frame, in ticks. Only the way between two frames
     * has a meaning.
     *
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    double at(float partialTick) {
        return this.ticksBefore + this.rate * partialTick;
    }
}
