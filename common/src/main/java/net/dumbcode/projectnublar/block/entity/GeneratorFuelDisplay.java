package net.dumbcode.projectnublar.block.entity;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.storage.ValueInput;

/** The fuel countdown that one generator sends to its displays. Game-thread-only. */
final class GeneratorFuelDisplay {
    /** The update tag key of the game time at which the burning fuel ends; a save never has it. */
    private static final String SYNCED_FUEL_END_TAG = "synced_fuel_end_game_time";

    /** The update tag key of the burn time held while nothing burns; a save never has it. */
    private static final String SYNCED_FUEL_TICKS_LEFT_TAG = "synced_fuel_ticks_left";

    private static final int SECONDS_PER_MINUTE = 60;

    /** Seconds below this get a leading 0 in the fuel line's "m:ss" text. */
    private static final int TWO_DIGIT_SECONDS = 10;

    /**
     * The bit that marks the hover lines key of a burning Basic Generator, its fuel seconds left,
     * so it never equals the key of another state, the count of syncs read.
     */
    private static final long COUNTDOWN_KEY_BIT = Long.MIN_VALUE;

    /**
     * While the Basic Generator burns: the game time at which its fuel ends, as the last sync sent
     * it; 0 while it does not burn. On the client, the synced one.
     */
    private long syncedFuelEndGameTime;

    /**
     * While the Basic Generator does not burn: the burn time it holds, as the last sync sent it; 0
     * while it burns. On the client, the synced one.
     */
    private long syncedFuelTicksLeft;

    void read(ValueInput input) {
        this.syncedFuelEndGameTime = input.getLongOr(SYNCED_FUEL_END_TAG, 0L);
        this.syncedFuelTicksLeft = input.getLongOr(SYNCED_FUEL_TICKS_LEFT_TAG, 0L);
    }

    void write(CompoundTag tag) {
        tag.putLong(SYNCED_FUEL_END_TAG, this.syncedFuelEndGameTime);
        tag.putLong(SYNCED_FUEL_TICKS_LEFT_TAG, this.syncedFuelTicksLeft);
    }

    /**
     * Sets the synced fuel time from the Basic Generator's state after its tick: while it burns,
     * the game time at which its fuel ends; else the burn time it holds. Both count the lit item
     * and the fuel in the slot. A steady burn keeps the end time, so it syncs nothing; fuel that
     * comes or goes, or a pause, changes a value. The sync follows at once when this returns true.
     *
     * @return true when a value changed
     */
    // NeoForge deprecates burnDuration in favour of its stack-aware extension, which common code
    // cannot call; for vanilla fuels both give the furnace's value.
    @SuppressWarnings("deprecation")
    boolean refresh(
            FuelValues fuelValues,
            ItemStack fuelStack,
            int burnTicksLeft,
            boolean burning,
            long gameTime) {
        long ticks =
                burnTicksLeft + (long) fuelValues.burnDuration(fuelStack) * fuelStack.getCount();
        long endGameTime = burning ? gameTime + ticks : 0L;
        long ticksLeft = burning ? 0L : ticks;
        if (endGameTime == this.syncedFuelEndGameTime && ticksLeft == this.syncedFuelTicksLeft) {
            return false;
        }
        this.syncedFuelEndGameTime = endGameTime;
        this.syncedFuelTicksLeft = ticksLeft;
        return true;
    }

    /** Returns the ticks until the synced fuel end while the generator burns. */
    long burningTicksLeft(long gameTime) {
        return Math.max(0L, this.syncedFuelEndGameTime - gameTime);
    }

    /** Returns the synced fuel time held while the generator is stopped. */
    long heldTicksLeft() {
        return this.syncedFuelTicksLeft;
    }

    /** Returns the hover cache key while the Basic Generator burns. */
    long countdownKey(long gameTime) {
        return COUNTDOWN_KEY_BIT | (burningTicksLeft(gameTime) / SharedConstants.TICKS_PER_SECOND);
    }

    static String fuelTimeText(long ticks) {
        long seconds = Math.max(0L, ticks) / SharedConstants.TICKS_PER_SECOND;
        long rest = seconds % SECONDS_PER_MINUTE;
        return (seconds / SECONDS_PER_MINUTE) + (rest < TWO_DIGIT_SECONDS ? ":0" : ":") + rest;
    }
}
