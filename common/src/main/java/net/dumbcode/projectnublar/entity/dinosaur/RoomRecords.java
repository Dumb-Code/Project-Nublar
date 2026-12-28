package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecord.Result;
import net.dumbcode.projectnublar.world.FenceReports;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * The measured ground of the animals (BD-25 part B, F2.2): one record per animal. In game this is
 * how the pen of an animal is known.
 *
 * <p>A record is made when somebody asks for the ground of an animal ({@link #recordFor}), and it
 * is there a few ticks later. It is the ground of the animal while the animal is in its cells and
 * has the same size and step; else the next question makes a new one in its place. When a block in
 * it changes, or a fence tells of a change, it is stale and one new measure waits, at most one per
 * {@code room.refill_gap_ticks}. After a reload of the rules each record is stale: the step of an
 * animal, or the leaves that hold it, can be others. A record that stopped at land that did not
 * tick looks again once per second. The record of an animal that is gone is dropped. Nothing is
 * saved.
 *
 * <p>One instance per level. It holds ids, no entity and no level. Cost of a question: a few
 * look-ups. The server thread only.
 */
public final class RoomRecords {
    /** The ticks between two looks for land that ticks now, and for animals that are gone. */
    private static final int LOOK_TICKS = 20;

    /** Weak keys: the records go with a level that is unloaded. */
    private static final Map<ServerLevel, RoomRecords> BY_LEVEL = new WeakHashMap<>();

    /** The listeners of {@link #onChange}. Each is a part of the mod, so none leaves. */
    private static final List<Consumer<RoomRecord>> LISTENERS = new CopyOnWriteArrayList<>();

    static {
        LevelWork.everyTick(RoomRecords::tick);
        FenceReports.listen(AreaWatch::fencesChanged);
    }

    /** The measured record of each animal, by its id. */
    private final Map<UUID, RoomRecord> byAnimal = new HashMap<>();

    private final AreaWatch watch = new AreaWatch();
    private final RoomFills fills = new RoomFills(this);

    /** {@link TravelKeys#ruleLoads} at the last tick. */
    private int ruleLoads = TravelKeys.ruleLoads();

    RoomRecords() {}

    // Questions.

    /**
     * Returns the measured ground in which an animal is, with no measure of it when there is none.
     *
     * @return the record; null when none is measured, and on the client
     */
    public static @Nullable RoomRecord peek(Dinosaur animal) {
        RoomRecords records =
                animal.level() instanceof ServerLevel level ? BY_LEVEL.get(level) : null;
        return records == null ? null : records.find(animal);
    }

    /**
     * Returns the measured ground in which an animal is, as {@link #peek}. With none it queues one
     * measure for the animal, and the answer comes in a later tick.
     */
    public static @Nullable RoomRecord recordFor(Dinosaur animal) {
        RoomRecord known = peek(animal);
        if (known == null && animal.isAlive() && animal.level() instanceof ServerLevel level) {
            of(level).fills.askFirst(animal.getUUID(), keyOf(animal));
        }
        return known;
    }

    /**
     * Tells a listener of each new result, each change of a measured ground and each record that is
     * dropped, from now on. A dropped record is {@link RoomRecord#stale} and never gets a new
     * result. The listener runs in the tick of the change, inside the call that changed the block.
     */
    public static void onChange(Consumer<RoomRecord> listener) {
        LISTENERS.add(Objects.requireNonNull(listener, "listener"));
    }

    // For tests.

    /**
     * Sets what the ground of an animal says, for a test: the animal is in it wherever it goes. A
     * block that changes in the ground makes it stale as always, and then the next measure replaces
     * what the test has set.
     *
     * @param animal the animal; it stands on the ground
     * @param result the result
     */
    public static void setForTest(Dinosaur animal, Result result) {
        if (!(animal.level() instanceof ServerLevel level)) {
            throw new IllegalArgumentException("not on a server: " + animal);
        }
        RoomRecords records = of(level);
        // A measure that runs already would put its own result in the place of this one.
        records.fills.stop(animal.getUUID(), keyOf(animal));
        RoomRecord record = records.find(animal);
        if (record == null) {
            RoomRecord first = new RoomRecord(animal.getUUID(), keyOf(animal));
            record = records.fills.measureNow(level, animal, first);
        }
        if (record == null) {
            throw new IllegalStateException("no ground at " + animal.position());
        }
        record.force(result);
        tell(record);
    }

    /** Returns whether a measure for an animal of this size waits or runs. */
    public static boolean isMeasureQueued(Dinosaur animal) {
        return queuedMeasures(animal) > 0;
    }

    /** Returns how many measures for an animal of this size wait or run. */
    public static int queuedMeasures(Dinosaur animal) {
        RoomRecords records =
                animal.level() instanceof ServerLevel level ? BY_LEVEL.get(level) : null;
        return records == null ? 0 : records.fills.asked(animal.getUUID(), keyOf(animal));
    }

    /**
     * Returns what the measures of a level counted in its last tick ({@code
     * RoomRules.Fill#advance}). They added no more cells than that.
     */
    public static int cellsOfLastTick(ServerLevel level) {
        RoomRecords records = BY_LEVEL.get(level);
        return records == null ? 0 : records.fills.cellsOfLastTick();
    }

    private static RoomRecords of(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(level, key -> new RoomRecords());
    }

    /** The records of a level, or null while nobody has asked for one there. */
    static @Nullable RoomRecords ofMeasured(ServerLevel level) {
        return BY_LEVEL.get(level);
    }

    /** It takes the step of the attribute: for a part of a move an animal can have no step. */
    private static int keyOf(Dinosaur animal) {
        return RoomRules.bodyKey(
                animal.getBbWidth(),
                animal.getBbHeight(),
                animal.getAttributeValue(Attributes.STEP_HEIGHT));
    }

    /** The living, loaded animal of a record while it has the body size of the record; or null. */
    static @Nullable Dinosaur bodyOf(ServerLevel level, RoomRecord record) {
        Dinosaur animal = animalOf(level, record);
        return animal != null && keyOf(animal) == record.bodyKey() ? animal : null;
    }

    private static @Nullable Dinosaur animalOf(ServerLevel level, RoomRecord record) {
        return level.getEntity(record.owner()) instanceof Dinosaur animal && animal.isAlive()
                ? animal
                : null;
    }

    // The records of one level.

    AreaWatch watch() {
        return this.watch;
    }

    RoomFills fills() {
        return this.fills;
    }

    /** The record of an animal while the animal is in its cells and has its size; or null. */
    @Nullable
    RoomRecord find(Dinosaur animal) {
        RoomRecord record = this.byAnimal.get(animal.getUUID());
        return record != null && record.bodyKey() == keyOf(animal) && record.holds(animal)
                ? record
                : null;
    }

    /** Takes a record that has a new result in place of the old one of the animal. */
    void put(RoomRecord record) {
        RoomRecord old = this.byAnimal.put(record.owner(), record);
        this.watch.add(record);
        if (old != null && old != record) {
            this.forget(old);
        }
        tell(record);
    }

    /** Notes that a block of a record changed: it is stale, and one new measure waits. */
    void groundChanged(RoomRecord record) {
        if (record.stale()) {
            return;
        }
        record.markStale();
        this.fills.askAgain(record, record.startedAt + TravelKeys.roomRefillGapTicks());
        tell(record);
    }

    /** Drops a record, if it is one that was measured before. */
    void drop(RoomRecord record) {
        if (this.byAnimal.remove(record.owner(), record)) {
            this.forget(record);
        }
    }

    private void forget(RoomRecord record) {
        this.watch.remove(record);
        this.fills.withdraw(record);
        record.markStale();
        tell(record);
    }

    private static void tell(RoomRecord record) {
        LISTENERS.forEach(listener -> listener.accept(record));
    }

    private static void tick(ServerLevel level) {
        RoomRecords records = BY_LEVEL.get(level);
        if (records == null) {
            return;
        }
        long now = level.getGameTime();
        records.followRules(now);
        if (now % LOOK_TICKS == 0) {
            records.look(level);
        }
        records.fills.tick(level);
    }

    /** Measures all ground again after a reload. It can come from the thread of a file watcher. */
    private void followRules(long now) {
        int loads = TravelKeys.ruleLoads();
        if (loads == this.ruleLoads) {
            return;
        }
        this.ruleLoads = loads;
        this.fills.rulesChanged(now);
        // A listener can change the records.
        List.copyOf(this.byAnimal.values()).forEach(this::groundChanged);
    }

    /** Drops the records of animals that are gone, and asks again for land that ticks now. */
    private void look(ServerLevel level) {
        for (RoomRecord record : List.copyOf(this.byAnimal.values())) {
            if (animalOf(level, record) == null) {
                this.drop(record);
            } else {
                this.lookAgain(level, record);
            }
        }
    }

    private void lookAgain(ServerLevel level, RoomRecord record) {
        if (record.result() == Result.UNKNOWN
                && !record.isQueued
                && record.area()
                        .closedChunks()
                        .longStream()
                        .anyMatch(chunk -> RoomFills.isTicking(level, chunk))) {
            this.fills.askAgain(record, record.startedAt + TravelKeys.roomRefillGapTicks());
        }
    }
}
