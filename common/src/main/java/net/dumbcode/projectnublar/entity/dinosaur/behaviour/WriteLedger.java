package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.world.entity.schedule.Activity;
import org.jetbrains.annotations.Nullable;

/**
 * What each behaviour of one dinosaur holds: who wrote its walk, its look and its poses last. With
 * it a behaviour that stops ends only what it wrote itself, and an interruption ends all that the
 * left activity wrote.
 *
 * <p>There is one record per {@link Slot}: the owner, the run of the owner at the write, and the
 * object that was written. A write replaces the record of its slot, and only {@link #release} takes
 * a record away. So a record outlives the normal end of its behaviour.
 *
 * <p>The ledger never reads or changes a brain: the caller passes in what the memory holds now.
 * After its construction it makes no objects. For the game thread only.
 */
public final class WriteLedger {
    /** What {@link Owner#releasedAt()} gives for a run that was not released. */
    private static final long NOT_RELEASED = -1;

    /** Kept, because {@code Slot.values()} and the iterator of a map make an object per call. */
    private static final Slot[] slots = Slot.values();

    private final Map<Slot, Entry> entries = new EnumMap<>(Slot.class);

    /** Creates a ledger with no records. */
    public WriteLedger() {
        for (Slot slot : slots) {
            this.entries.put(slot, new Entry());
        }
    }

    /** A thing that more than one behaviour writes. */
    public enum Slot {
        /** The walk target. */
        WALK,
        /** The look target. */
        LOOK,
        /** The eating pose. */
        EATING,
        /** The drinking pose. */
        DRINKING,
        /** The attack pose. */
        ATTACKING,
        /** The roar pose. */
        ROARING,
        /** The small act that plays. */
        ACT
    }

    /** What an owner writes for. */
    public enum Kind {
        /** A walk with no goal. */
        STROLL,
        /** A walk that searches for something. */
        SEARCH,
        /** A walk to water or food. */
        NEED_WALK,
        /** A drink or a meal. */
        MEAL,
        /** A fight. */
        FIGHT,
        /** A walk after another animal. */
        FOLLOW,
        /** A swim to a bank. */
        BANK,
        /** A small act or a look. */
        ACT,
        /** None of the others. */
        OTHER
    }

    /**
     * Gives a run that is cut what it has earned until the cut. A release also calls it for an
     * owner whose run has ended normally, when a record of that run is left. So the action itself
     * tests that its run is open, and does nothing when it is not.
     *
     * <p>The action may write slots for its own owner: the same release takes them away too. It
     * does not begin a new run.
     */
    @FunctionalInterface
    public interface Settle {
        /**
         * Gives what the run has earned.
         *
         * @param now the game time of the cut
         */
        void settle(long now);
    }

    /** Ends in the brain what a record stood for. */
    @FunctionalInterface
    public interface Releaser {
        /**
         * Ends what was written into the slot, if it is still there: the memory can hold another
         * object by now.
         *
         * @param slot the slot of the record
         * @param value the object that was written, or null for a pose
         */
        void release(Slot slot, @Nullable Object value);
    }

    /** One writer: a behaviour instance, or another part of one animal that writes a slot. */
    public static final class Owner {
        private final Activity home;
        private final Kind kind;
        private final @Nullable Settle settle;
        private long run;
        private long releasedAt = NOT_RELEASED;

        /**
         * Creates an owner whose cut run has earned nothing.
         *
         * @param home the activity that the writer belongs to
         * @param kind what it writes for
         */
        public Owner(Activity home, Kind kind) {
            this.home = Objects.requireNonNull(home, "home");
            this.kind = Objects.requireNonNull(kind, "kind");
            this.settle = null;
        }

        /**
         * Creates an owner whose cut run has earned something, such as a drink or a meal.
         *
         * @param home the activity that the writer belongs to
         * @param kind what it writes for
         * @param settle gives what a cut run has earned. A release calls it once for a run, also
         *     when the run has ended normally and left a record: the action itself tests that its
         *     run is open
         */
        public Owner(Activity home, Kind kind, Settle settle) {
            this.home = Objects.requireNonNull(home, "home");
            this.kind = Objects.requireNonNull(kind, "kind");
            this.settle = Objects.requireNonNull(settle, "settle");
        }

        /** Begins a new run, at each start of the writer. It owns no record of an earlier run. */
        public void begin() {
            this.run++;
            this.releasedAt = NOT_RELEASED;
        }

        /** Returns the activity that the writer belongs to. */
        public Activity home() {
            return this.home;
        }

        /** Returns what the writer writes for. */
        public Kind kind() {
            return this.kind;
        }

        /**
         * Returns the game time at which this run was released, or -1 when it was not. It is set
         * right before the settle action of this owner is called, so a stop that comes at any time
         * after the cut sees it.
         */
        public long releasedAt() {
            return this.releasedAt;
        }

        private void noteRelease(long now) {
            boolean isFirst = this.releasedAt == NOT_RELEASED;
            this.releasedAt = now;
            if (isFirst && this.settle != null) {
                this.settle.settle(now);
            }
        }
    }

    /** The record of one slot. It has no owner while there is no record. */
    private static final class Entry {
        private @Nullable Owner owner;
        private long run;
        private @Nullable Object value;

        private void set(Owner owner, @Nullable Object value) {
            this.owner = owner;
            this.run = owner.run;
            this.value = value;
        }

        private void clear() {
            this.owner = null;
            this.value = null;
        }
    }

    /**
     * Records that the owner has written a slot in its run of now. The record of the slot before it
     * is gone.
     *
     * @param slot the slot that was written
     * @param owner the writer
     * @param value the very object that was put into the memory, or null for a pose
     */
    public void write(Slot slot, Owner owner, @Nullable Object value) {
        this.entries.get(slot).set(Objects.requireNonNull(owner, "owner"), value);
    }

    /**
     * Returns whether the slot still holds what this owner wrote in its run of now. An equal object
     * that is not the same object was written by another.
     *
     * @param slot the slot to test
     * @param owner the writer that asks
     * @param valueNow what the memory holds now, or null for a pose
     */
    public boolean owns(Slot slot, Owner owner, @Nullable Object valueNow) {
        Entry entry = this.entries.get(slot);
        return entry.owner == owner && entry.run == owner.run && entry.value == valueNow;
    }

    /**
     * Returns the owner that wrote what the slot holds now, in this run or an earlier one, or null
     * when the last recorded write was of another object.
     *
     * @param slot the slot to test
     * @param valueNow what the memory holds now, or null for a pose
     */
    public @Nullable Owner ownerOf(Slot slot, @Nullable Object valueNow) {
        Entry entry = this.entries.get(slot);
        return entry.value == valueNow ? entry.owner : null;
    }

    /**
     * Takes away each record of an activity that was left. First the settle action of each owner of
     * such a record is called, once for a run. Then the releaser is called for each record, with
     * those that a settle action wrote, and the record goes. {@link Activity#CORE} is never left,
     * so its records stay.
     *
     * @param left the activity that was left
     * @param now the game time
     * @param releaser is called for each of the records, also for one that is stale
     */
    public void release(Activity left, long now, Releaser releaser) {
        if (left.equals(Activity.CORE)) {
            return;
        }

        // All settle actions come first: one can write a slot that a single pass had left behind.
        for (Slot slot : slots) {
            Owner owner = this.entries.get(slot).owner;
            if (owner != null && owner.home.equals(left)) {
                owner.noteRelease(now);
            }
        }

        for (Slot slot : slots) {
            Entry entry = this.entries.get(slot);
            Owner owner = entry.owner;
            if (owner == null || !owner.home.equals(left)) {
                continue;
            }

            // Changes nothing, unless the settle action of another owner wrote this record.
            owner.noteRelease(now);
            Object value = entry.value;
            entry.clear();
            releaser.release(slot, value);
        }
    }
}
