package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * The places of a herd that wait for members which have not come back since the server started
 * (F2.2). After a restart a herd knows only the members that have loaded. Without this a full herd
 * would take in newcomers, or merge with the full herd beside it, and be over its limit when the
 * rest loads.
 *
 * <p>Each member saves how many places its herd has taken. The herd that is made again reserves
 * them, by the highest number that a member brings, and each member that comes back takes one. What
 * nobody took after {@link #RESERVE_TICKS} is free: that member is dead, or it stays in land where
 * nobody goes. A member that comes back later is still let in.
 *
 * <p>A herd that was not made again reserves nothing. Server thread only.
 */
final class HerdReserve {
    /** So long the places wait, in ticks of game time that go on over a restart (start value). */
    static final int RESERVE_TICKS = ApartRule.APART_TICKS;

    /**
     * So long after its first member is back, a herd takes in nobody and joins no other one, in
     * ticks (start value). The members beside that one come back meanwhile, so the herd has its
     * real leader when two herds are compared.
     */
    static final int GATHER_TICKS = 20;

    /** No herd has so many members: a higher number comes from a damaged save. */
    private static final int MOST_PLACES = 10_000;

    /** Whether the herd was made again and still waits for members. */
    private boolean isOpen;

    private int places;

    /** The highest number that a member brought. It holds the members that left since, too. */
    private int highest;

    /** The game time at which that number was saved. */
    private long countedAt = DinoGroup.UNSET;

    /** The game time since which the places wait. */
    private long since = DinoGroup.UNSET;

    private long madeAgainAt = DinoGroup.UNSET;

    /** The herd is made again from a saved id. */
    void open(long now) {
        this.isOpen = true;
        this.since = now;
        this.madeAgainAt = now;
    }

    /**
     * A member came back. It takes one of the places. The number that it brings counts only above
     * the highest one so far: who died or split off since the restart is not reserved again.
     *
     * @param size the number of members, with this one
     * @param savedPlaces how many places the herd had taken when the member was saved; 0 when it
     *     saved none
     * @param savedSince the game time since which places waited then; {@link DinoGroup#UNSET} when
     *     none did. A time that cannot be, below 0 or after now, counts as now
     * @param savedAt the game time of that save
     */
    void memberIsBack(int size, int savedPlaces, long savedSince, long savedAt, long now) {
        this.places = Math.max(0, this.places - 1);
        long waitsSince = savedSince < 0 || savedSince > now ? now : savedSince;
        int brought = Math.min(savedPlaces, MOST_PLACES);
        int raise = brought - Math.max(this.highest, size);
        if (this.isOpen && now - waitsSince < RESERVE_TICKS && raise > 0) {
            this.places += raise;
            this.highest = brought;
            this.countedAt = savedAt;
            this.since = waitsSince;
        }
    }

    /**
     * Takes over the places of a herd that merged into this one. The later time counts, but not
     * that of a herd in which no place waits.
     */
    void takeOver(HerdReserve from) {
        if (from.isOpen) {
            if (this.places == 0) {
                this.since = from.since;
            } else if (from.places > 0) {
                this.since = Math.max(this.since, from.since);
            }
            this.isOpen = true;
        }
        this.places += from.places;
        this.highest += from.highest;
        this.countedAt = Math.max(this.countedAt, from.countedAt);
    }

    /** Gives places free for which nobody comes back, because these members are found or gone. */
    void release(int count) {
        this.places = Math.max(0, this.places - count);
    }

    /** Gives the places free when their time is over. */
    void endWhenOver(long now) {
        if (this.isOpen && now - this.since >= RESERVE_TICKS) {
            this.isOpen = false;
            this.places = 0;
        }
    }

    /** The places that wait now. */
    int places() {
        return this.places;
    }

    /** The game time at which the number was saved that this herd waits for. */
    long countedAt() {
        return this.countedAt;
    }

    /** The game time since which places wait; {@link DinoGroup#UNSET} while none do. */
    long since() {
        return this.places == 0 ? DinoGroup.UNSET : this.since;
    }

    /** Whether the first member came back less than {@link #GATHER_TICKS} ago. */
    boolean isGathering(long now) {
        return this.madeAgainAt != DinoGroup.UNSET && now - this.madeAgainAt < GATHER_TICKS;
    }
}
