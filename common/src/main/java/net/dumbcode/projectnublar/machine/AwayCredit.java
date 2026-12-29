package net.dumbcode.projectnublar.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntImmutableList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.power.rule.SlotCredit;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What a generator or a lab machine held when its wait for the power line began: its baseline. Only
 * that gets work for the time of the wait. A player who comes back to a machine whose generator is
 * still far away can fill it, but the replay of the owed ticks does not see what is new.
 *
 * <p>Before a replay {@link #park} takes what is new out of the slots, and shows an output slot as
 * full as it was. After it {@link #restore} keeps what the replay left as the new baseline and
 * brings the rest back. The same goes for the stores that are no slot, with {@link #amountInReplay}
 * and {@link #amountBack}. A task that began in the wait has no past: {@link #markedTasks}.
 *
 * <p>A slot or a store that the baseline does not have was empty. Game-thread only, mutable; the
 * block entity that waits owns it.
 */
public final class AwayCredit {
    /** The key of the saved form in the {@code projectnublar} compound of a block entity. */
    public static final String SAVE_KEY = "away_credit";

    private static final int MAX_ENTRIES = 256;

    /** The saved form. A replay is never open in a save, so what it parked is not saved. */
    public static final Codec<AwayCredit> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    ItemStack.OPTIONAL_CODEC
                                            .sizeLimitedListOf(MAX_ENTRIES)
                                            .fieldOf("slots")
                                            .forGetter(credit -> credit.slots),
                                    Codec.INT
                                            .sizeLimitedListOf(MAX_ENTRIES)
                                            .fieldOf("amounts")
                                            .forGetter(credit -> credit.amounts),
                                    Codec.INT
                                            .sizeLimitedListOf(MAX_ENTRIES)
                                            .fieldOf("tasks_with_no_past")
                                            .forGetter(AwayCredit::markedTasks))
                            .apply(instance, AwayCredit::new));

    /** The first stack of each slot, a copy. */
    private final List<ItemStack> slots;

    /** The first amount of each store. */
    private final IntArrayList amounts;

    private IntList markedTasks;

    /** True once the owner owes time, or came from a save that has the credit. */
    private boolean inSaves;

    // What the running replay does not see; all zero and empty between two replays.
    private ItemStack[] parked = {};
    private int[] shownAbove = {};
    private int[] hiddenAmounts = {};

    private AwayCredit(List<ItemStack> slots, List<Integer> amounts, List<Integer> markedTasks) {
        this.slots = new ArrayList<>(slots.size());
        for (ItemStack stack : slots) {
            this.slots.add(stack.copy());
        }
        this.amounts = new IntArrayList(amounts);
        this.markedTasks = new IntImmutableList(markedTasks);
    }

    /**
     * Makes the baseline of a block now. It copies both arguments, and no task is marked.
     *
     * @param slots the stacks of the block's slots
     * @param amounts what its stores hold that are no slot
     */
    public static AwayCredit of(List<ItemStack> slots, int[] amounts) {
        return new AwayCredit(slots, IntList.of(amounts), IntList.of());
    }

    /**
     * Reads the credit from the added compound of a saved block entity.
     *
     * @return the credit, or null when the save has none
     */
    public static @Nullable AwayCredit load(CompoundTag added, DynamicOps<Tag> ops) {
        AwayCredit credit = added.read(SAVE_KEY, CODEC, ops).orElse(null);
        if (credit != null) {
            credit.keepInSaves();
        }
        return credit;
    }

    /** Writes the credit into each save from now on: the owner was found to owe time. */
    public void keepInSaves() {
        this.inSaves = true;
    }

    /**
     * Writes the credit into the added compound of the owner's save, with the marks of now. An
     * owner that was never found to owe time and still holds its baseline gets no key: the next
     * load makes the same baseline from the save itself.
     *
     * @param slotsNow the stacks of the owner's slots
     * @param amountsNow what its stores hold that are no slot
     * @param tasks the indices of the tasks that have no past
     */
    public void save(
            CompoundTag added,
            DynamicOps<Tag> ops,
            List<ItemStack> slotsNow,
            int[] amountsNow,
            IntList tasks) {
        this.inSaves |= differsFrom(slotsNow, amountsNow, tasks);
        // A failed encode with no partial value must not leave an old credit.
        added.remove(SAVE_KEY);
        if (this.inSaves) {
            keepMarks(tasks);
            CODEC.encodeStart(ops, this)
                    .resultOrPartial(error ->
                            Constants.LOG.warn("Failed to save the credit of a wait. {}", error))
                    .ifPresent(tag -> added.put(SAVE_KEY, tag));
        }
    }

    /**
     * Returns true when the slot held this very stack. The owner asks before it rewrites a stack in
     * the wait: only a stack that was there keeps its credit ({@link #rewrote}).
     */
    public boolean held(int slot, ItemStack stack) {
        return ItemStack.matches(first(slot), stack);
    }

    /** Takes the owner's own rewrite of a stack in the wait, so the same stack keeps its credit. */
    public void rewrote(int slot, ItemStack stack) {
        setFirst(slot, stack);
    }

    /** Keeps the indices of the tasks that have no past now. */
    public void keepMarks(IntList tasks) {
        this.markedTasks = new IntImmutableList(tasks);
    }

    /** Returns the indices of the tasks that have no past, unmodifiable. */
    public IntList markedTasks() {
        return this.markedTasks;
    }

    /**
     * Returns true when the slots, the stores or the marked tasks of the owner differ from this
     * baseline.
     */
    public boolean differsFrom(List<ItemStack> slotsNow, int[] amountsNow, IntList tasks) {
        for (int i = 0; i < Math.max(this.slots.size(), slotsNow.size()); i++) {
            ItemStack now = i < slotsNow.size() ? slotsNow.get(i) : ItemStack.EMPTY;
            if (!ItemStack.matches(first(i), now)) {
                return true;
            }
        }
        for (int i = 0; i < Math.max(this.amounts.size(), amountsNow.length); i++) {
            if (firstAmount(i) != (i < amountsNow.length ? amountsNow[i] : 0)) {
                return true;
            }
        }
        return !this.markedTasks.equals(tasks);
    }

    /**
     * Sets the slots to what the replay may see. A slot that tasks take from shows its first item
     * and at most the first count. A slot that tasks only put into shows its first stack, also when
     * items were taken out of it, so the room is that of the time away. {@link #restore} must
     * follow. It changes the stacks in place and tells nobody.
     *
     * @param now the slots of the owner
     * @param extractOnly true for a slot that tasks only put into
     * @param jobSeat true for a slot whose stack is the job itself; it stays as it is
     */
    public void park(NonNullList<ItemStack> now, IntPredicate extractOnly, IntPredicate jobSeat) {
        this.parked = new ItemStack[now.size()];
        Arrays.fill(this.parked, ItemStack.EMPTY);
        this.shownAbove = new int[now.size()];
        for (int i = 0; i < now.size(); i++) {
            if (!jobSeat.test(i)) {
                parkSlot(now, i, extractOnly.test(i));
            }
        }
    }

    private void parkSlot(NonNullList<ItemStack> now, int slot, boolean showsFirstCount) {
        ItemStack first = first(slot);
        ItemStack stack = now.get(slot);
        boolean same = ItemStack.isSameItemSameComponents(first, stack);
        int kept = SlotCredit.kept(same, first.getCount(), stack.getCount());
        int away = SlotCredit.parked(same, stack.getCount(), kept);
        if (away > 0) {
            this.parked[slot] = stack.split(away);
        }
        int above = showsFirstCount ? SlotCredit.shownAbove(first.getCount(), kept) : 0;
        this.shownAbove[slot] = above;
        if (kept + above == 0) {
            now.set(slot, ItemStack.EMPTY);
        } else if (above > 0) {
            now.set(slot, first.copy());
        }
    }

    /**
     * Returns what a replay may see of a store: the smaller of the first amount and the amount now.
     * {@link #amountBack} must follow.
     */
    public int amountInReplay(int index, int amountNow) {
        int seen = SlotCredit.amount(firstAmount(index), amountNow);
        if (this.hiddenAmounts.length <= index) {
            this.hiddenAmounts = Arrays.copyOf(this.hiddenAmounts, index + 1);
        }
        this.hiddenAmounts[index] = amountNow - seen;
        return seen;
    }

    /**
     * Returns what the running replay does not see of a store. It comes back at the end, so what
     * the replay puts into the store must leave room for it. Outside a replay it is 0.
     */
    public int hiddenAmount(int index) {
        return index < this.hiddenAmounts.length ? this.hiddenAmounts[index] : 0;
    }

    /**
     * First keeps what the replay left in each slot as the new baseline. Then takes the shown items
     * off and puts the parked items back.
     *
     * @param now the slots of the owner, as the replay left them
     * @param overflow gets each stack that does not fit
     */
    public void restore(NonNullList<ItemStack> now, Consumer<ItemStack> overflow) {
        for (int i = 0; i < now.size(); i++) {
            ItemStack left = now.get(i);
            setFirst(i, left);
            if (this.shownAbove[i] > 0) {
                left.shrink(this.shownAbove[i]);
            }
            putBack(now, i, this.parked[i], overflow);
        }
        this.parked = new ItemStack[0];
        this.shownAbove = new int[0];
    }

    private static void putBack(
            NonNullList<ItemStack> now, int slot, ItemStack back, Consumer<ItemStack> overflow) {
        ItemStack left = now.get(slot);
        if (left.isEmpty()) {
            now.set(slot, back);
            return;
        }
        if (ItemStack.isSameItemSameComponents(left, back)) {
            int fits = Math.clamp(left.getMaxStackSize() - left.getCount(), 0, back.getCount());
            left.grow(fits);
            back.shrink(fits);
        }
        if (!back.isEmpty()) {
            overflow.accept(back);
        }
    }

    /**
     * Makes the amount that a replay left the new baseline first, then returns the amount of now:
     * that amount plus what the replay did not see.
     */
    public int amountBack(int index, int amountAfterReplay) {
        while (this.amounts.size() <= index) {
            this.amounts.add(0);
        }
        this.amounts.set(index, amountAfterReplay);
        int hidden = this.hiddenAmounts[index];
        this.hiddenAmounts[index] = 0;
        return amountAfterReplay + hidden;
    }

    private ItemStack first(int slot) {
        return slot < this.slots.size() ? this.slots.get(slot) : ItemStack.EMPTY;
    }

    private void setFirst(int slot, ItemStack stack) {
        while (this.slots.size() <= slot) {
            this.slots.add(ItemStack.EMPTY);
        }
        this.slots.set(slot, stack.copy());
    }

    private int firstAmount(int index) {
        return index < this.amounts.size() ? this.amounts.getInt(index) : 0;
    }
}
