package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

/**
 * When an animal presses through a crowd. Two that walk go round each other, but among many they
 * can come to stand nose to nose: no body turns on the spot, so neither has the room to turn aside.
 * After a short wait the animal walks on against all others that walk too, and the push by weight
 * ({@code BodyPush}) moves the bodies apart, as with all animals of the game.
 *
 * <p>This is the clock of that. {@link Meetings#looksAtPress} says where it counts: not for two
 * alone, and not in a lane.
 *
 * <p>One per animal. The server thread only.
 */
final class PressPast {
    /** It presses on after so many ticks of waiting (a start value). */
    static final int WAIT_TICKS = 5;

    /**
     * It does so for so long: 20 seconds (a start value). With an end at the first one that it is
     * past, it stood again before the next one, and 1 of 6 walks more came too late.
     */
    static final int PRESS_TICKS = 400;

    /** After so long without a wait the count begins anew, in ticks (a guess). */
    static final int PAUSE_TICKS = 40;

    /** The order for which it counts. The next one begins anew. */
    private int order;

    private int waitedTicks;

    private long lastWait = Long.MIN_VALUE / 2;

    private long until = Long.MIN_VALUE;

    /**
     * Counts a tick in which the animal waits for another one that walks too. More than one call in
     * a tick counts once.
     *
     * @param order the number of the order of the animal
     * @param now the game time
     */
    void countWait(int order, long now) {
        if (order != this.order) {
            this.order = order;
            this.waitedTicks = 0;
            this.until = now;
        }
        if (now != this.lastWait) {
            this.waitedTicks = now - this.lastWait > PAUSE_TICKS ? 1 : this.waitedTicks + 1;
            this.lastWait = now;
        }
        if (this.waitedTicks >= WAIT_TICKS) {
            this.until = now + PRESS_TICKS;
        }
    }

    /** Returns whether the animal waited long enough on this order, and not too long ago. */
    boolean isOn(int order, long now) {
        return order == this.order && now < this.until;
    }
}
