package net.dumbcode.projectnublar.block.entity;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;

/**
 * The fuel time that one generator sends to its displays. It counts down while fuel burns. It
 * stands while nothing burns, and also while a burning generator waits for its line.
 * Game-thread-only.
 */
final class GeneratorFuelDisplay {
    /** The update tag key of the game time at which the burning fuel ends; a save never has it. */
    private static final String SYNCED_FUEL_END_TAG = "synced_fuel_end_game_time";

    /** The update tag key of the burn time that stands; a save never has it. */
    private static final String SYNCED_FUEL_TICKS_LEFT_TAG = "synced_fuel_ticks_left";

    private static final String LIT_DURATION = "synced_lit_item_burn_ticks";

    /** The update tag has this key while the fuel time counts down, else {@link #LIT_LEFT}. */
    private static final String LIT_END = "synced_lit_item_end_game_time";

    private static final String LIT_LEFT = "synced_lit_item_ticks_left";

    private static final int SECONDS_PER_MINUTE = 60;

    /** Seconds below this get a leading 0 in the fuel line's "m:ss" text. */
    private static final int TWO_DIGIT_SECONDS = 10;

    /**
     * The bit that marks the hover lines key of a fuel time that counts down, its seconds left, so
     * it never equals the key of another state, the count of syncs read.
     */
    private static final long COUNTDOWN_KEY_BIT = Long.MIN_VALUE;

    /** True while the fuel time counts down, as the last sync sent it. */
    private boolean counting;

    /**
     * While the fuel time counts down: the game time at which the fuel ends, as the last sync sent
     * it; else 0. On the client, the synced one.
     */
    private long syncedFuelEndGameTime;

    /**
     * While the fuel time stands: the burn time that the generator holds, as the last sync sent it;
     * else 0. On the client, the synced one.
     */
    private long syncedFuelTicksLeft;

    private int litItemBurnTicks;
    private long litItemEndGameTime;
    private int heldItemTicks;

    void read(ValueInput input) {
        this.counting = input.getLong(LIT_END).isPresent();
        this.syncedFuelEndGameTime = input.getLongOr(SYNCED_FUEL_END_TAG, 0L);
        this.syncedFuelTicksLeft = input.getLongOr(SYNCED_FUEL_TICKS_LEFT_TAG, 0L);
        this.litItemBurnTicks = input.getIntOr(LIT_DURATION, 0);
        this.litItemEndGameTime = input.getLongOr(LIT_END, 0L);
        this.heldItemTicks = input.getIntOr(LIT_LEFT, 0);
    }

    void write(CompoundTag tag) {
        tag.putLong(SYNCED_FUEL_END_TAG, this.syncedFuelEndGameTime);
        tag.putLong(SYNCED_FUEL_TICKS_LEFT_TAG, this.syncedFuelTicksLeft);
        tag.putInt(LIT_DURATION, this.litItemBurnTicks);
        if (this.counting) {
            tag.putLong(LIT_END, this.litItemEndGameTime);
        } else {
            tag.putInt(LIT_LEFT, this.heldItemTicks);
        }
    }

    /**
     * Updates both clocks on the server. Lighting another identical item moves the item's end even
     * when the end of all fuel stays fixed. A steady burn moves neither end.
     *
     * @param fuelTicks the burn ticks of the lit item and of the fuel in the slots
     * @param itemTicks the burn ticks left of the lit item
     * @param itemDuration the burn ticks of the lit item when it was lit
     * @param counting whether the fuel time counts down; false makes it stand
     * @param gameTime the game time now
     * @return true when a value changed
     */
    boolean refresh(
            long fuelTicks, int itemTicks, int itemDuration, boolean counting, long gameTime) {
        long endGameTime = counting ? gameTime + fuelTicks : 0L;
        long ticksLeft = counting ? 0L : fuelTicks;
        long itemEnd = counting ? gameTime + itemTicks : 0L;
        int itemLeft = counting ? 0 : itemTicks;
        if (counting == this.counting
                && endGameTime == this.syncedFuelEndGameTime
                && ticksLeft == this.syncedFuelTicksLeft
                && itemDuration == this.litItemBurnTicks
                && itemEnd == this.litItemEndGameTime
                && itemLeft == this.heldItemTicks) {
            return false;
        }
        this.counting = counting;
        this.syncedFuelEndGameTime = endGameTime;
        this.syncedFuelTicksLeft = ticksLeft;
        this.litItemBurnTicks = itemDuration;
        this.litItemEndGameTime = itemEnd;
        this.heldItemTicks = itemLeft;
        return true;
    }

    int litItemBurnTicks() {
        return this.litItemBurnTicks;
    }

    int litItemTicksLeft(long gameTime) {
        return this.counting
                ? Math.clamp(this.litItemEndGameTime - gameTime, 0, Integer.MAX_VALUE)
                : this.heldItemTicks;
    }

    /**
     * Returns the synced burn ticks of all fuel: the ones left of a countdown, or the held ones.
     */
    long fuelTicksLeft(long gameTime) {
        return this.counting
                ? Math.max(0L, this.syncedFuelEndGameTime - gameTime)
                : this.syncedFuelTicksLeft;
    }

    /** Returns whether the synced fuel time counts down. */
    boolean isCounting() {
        return this.counting;
    }

    /** Returns the hover cache key while the fuel time counts down. */
    long countdownKey(long gameTime) {
        return COUNTDOWN_KEY_BIT | (fuelTicksLeft(gameTime) / SharedConstants.TICKS_PER_SECOND);
    }

    static String fuelTimeText(long ticks) {
        long seconds = Math.max(0L, ticks) / SharedConstants.TICKS_PER_SECOND;
        long rest = seconds % SECONDS_PER_MINUTE;
        return (seconds / SECONDS_PER_MINUTE) + (rest < TWO_DIGIT_SECONDS ? ":0" : ":") + rest;
    }
}
