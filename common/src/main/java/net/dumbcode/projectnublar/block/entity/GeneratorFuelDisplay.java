package net.dumbcode.projectnublar.block.entity;

import net.minecraft.SharedConstants;
import net.minecraft.core.NonNullList;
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

    private static final String LIT_DURATION = "synced_lit_item_burn_ticks";
    private static final String LIT_END = "synced_lit_item_end_game_time";
    private static final String LIT_LEFT = "synced_lit_item_ticks_left";

    private static final int SECONDS_PER_MINUTE = 60;

    /** Seconds below this get a leading 0 in the fuel line's "m:ss" text. */
    private static final int TWO_DIGIT_SECONDS = 10;

    /**
     * The bit that marks the hover lines key of a burning generator, its fuel seconds left, so it
     * never equals the key of another state, the count of syncs read.
     */
    private static final long COUNTDOWN_KEY_BIT = Long.MIN_VALUE;

    /**
     * While the generator burns: the game time at which its fuel ends, as the last sync sent it; 0
     * while it does not burn. On the client, the synced one.
     */
    private long syncedFuelEndGameTime;

    /**
     * While the generator does not burn: the burn time it holds, as the last sync sent it; 0 while
     * it burns. On the client, the synced one.
     */
    private long syncedFuelTicksLeft;

    private int litItemBurnTicks;
    private long litItemEndGameTime;
    private int heldItemTicks;

    void read(ValueInput input) {
        this.syncedFuelEndGameTime = input.getLongOr(SYNCED_FUEL_END_TAG, 0L);
        this.syncedFuelTicksLeft = input.getLongOr(SYNCED_FUEL_TICKS_LEFT_TAG, 0L);
        this.litItemBurnTicks = input.getIntOr(LIT_DURATION, 0);
        this.litItemEndGameTime = input.getLongOr(LIT_END, 0L);
        this.heldItemTicks = input.getIntOr(LIT_LEFT, 0);
    }

    void write(CompoundTag tag, boolean burning) {
        tag.putLong(SYNCED_FUEL_END_TAG, this.syncedFuelEndGameTime);
        tag.putLong(SYNCED_FUEL_TICKS_LEFT_TAG, this.syncedFuelTicksLeft);
        tag.putInt(LIT_DURATION, this.litItemBurnTicks);
        if (burning) {
            tag.putLong(LIT_END, this.litItemEndGameTime);
        } else {
            tag.putInt(LIT_LEFT, this.heldItemTicks);
        }
    }

    /**
     * Updates both clocks on the server. Lighting another identical item moves the item's end even
     * when the end of all fuel stays fixed. A steady burn moves neither end.
     *
     * @return true when a value changed
     */
    boolean refresh(
            FuelValues fuelValues,
            NonNullList<ItemStack> slots,
            GeneratorRules rules,
            int burnTicksLeft,
            int itemDuration,
            boolean burning,
            long gameTime) {
        long ticks = burnTicksLeft;
        for (int slot = 0; slot < slots.size(); slot++) {
            ItemStack stack = slots.get(slot);
            if (!stack.isEmpty()) {
                ticks += (long) rules.burnTicks(fuelValues, stack) * stack.getCount();
            }
        }
        long endGameTime = burning ? gameTime + ticks : 0L;
        long ticksLeft = burning ? 0L : ticks;
        long itemEnd = burning ? gameTime + burnTicksLeft : 0L;
        int itemLeft = burning ? 0 : burnTicksLeft;
        if (endGameTime == this.syncedFuelEndGameTime
                && ticksLeft == this.syncedFuelTicksLeft
                && itemDuration == this.litItemBurnTicks
                && itemEnd == this.litItemEndGameTime
                && itemLeft == this.heldItemTicks) {
            return false;
        }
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

    int litItemTicksLeft(long gameTime, boolean burning) {
        return burning
                ? Math.clamp(this.litItemEndGameTime - gameTime, 0, Integer.MAX_VALUE)
                : this.heldItemTicks;
    }

    /** Returns the ticks until the synced fuel end while the generator burns. */
    long burningTicksLeft(long gameTime) {
        return Math.max(0L, this.syncedFuelEndGameTime - gameTime);
    }

    /** Returns the synced fuel time held while the generator is stopped. */
    long heldTicksLeft() {
        return this.syncedFuelTicksLeft;
    }

    /** Returns the hover cache key while the generator burns. */
    long countdownKey(long gameTime) {
        return COUNTDOWN_KEY_BIT | (burningTicksLeft(gameTime) / SharedConstants.TICKS_PER_SECOND);
    }

    static String fuelTimeText(long ticks) {
        long seconds = Math.max(0L, ticks) / SharedConstants.TICKS_PER_SECOND;
        long rest = seconds % SECONDS_PER_MINUTE;
        return (seconds / SECONDS_PER_MINUTE) + (rest < TWO_DIGIT_SECONDS ? ":0" : ":") + rest;
    }
}
