package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord.Result;
import net.dumbcode.projectnublar.world.FenceReports;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * The measured ground of the herds and of the animals with no herd (BD-25 parts B to D, F2.2): one
 * record per herd, body size, step and part of the ground. In game this is how a herd knows its
 * pen.
 *
 * <p>A record is made when somebody asks for the ground of an animal ({@link #recordFor}), and it
 * is there a few ticks later. When a block in it changes, or a fence tells of a change, it is stale
 * and one new measure waits, at most one per {@code room.refill_gap_ticks}. After a reload of the
 * rules each record is stale: the step of an animal, or the leaves that hold it, can be others. A
 * record that stopped at land that did not tick looks again once per second. The records of a herd
 * or an animal that is gone are dropped. Nothing is saved.
 *
 * <p>One instance per level. It holds herds and ids, no entity and no level. Cost of a question:
 * the few records of the herd, with a few look-ups each. The server thread only.
 */
public final class RoomRecords {
    /** The ticks between two looks for land that ticks now, and for owners that are gone. */
    private static final int LOOK_TICKS = 20;

    /**
     * A herd keeps so many records; the one that nobody read for the longest time goes first. That
     * is enough for a species with 6 body sizes in a pen that a closed gate cuts in two. With fewer
     * than a herd reads, each new record pushes out one that is measured again at once.
     */
    static final int MOST_OF_A_HERD = 12;

    /** Weak keys, as in {@link GroupManager}: the records go with a level that is unloaded. */
    private static final Map<ServerLevel, RoomRecords> BY_LEVEL = new WeakHashMap<>();

    /** The listeners of {@link #onChange}. Each is a part of the mod, so none leaves. */
    private static final List<Consumer<RoomRecord>> LISTENERS = new CopyOnWriteArrayList<>();

    static {
        LevelWork.everyTick(RoomRecords::tick);
        FenceReports.listen(AreaWatch::fencesChanged);
    }

    /** The measured records by their owner: a {@link DinoGroup}, or the id of a lone animal. */
    private final Map<Object, List<RoomRecord>> byOwner = new HashMap<>();

    private final AreaWatch watch = new AreaWatch();
    private final RoomFills fills = new RoomFills(this);

    /** {@link TravelKeys#ruleLoads} at the last tick. */
    private int ruleLoads = TravelKeys.ruleLoads();

    /** The time of the last tick, for the order in which records are dropped. */
    private long now;

    /** The last answers of {@link #isCutOff}. */
    private final Map<UUID, CutOff> cutOff = new HashMap<>();

    RoomRecords() {}

    /** Whether an animal is cut off from its herd, until a game time. */
    private record CutOff(boolean isCutOff, long until) {}

    // Questions.

    /**
     * Returns the measured ground in which an animal is, with no measure of it when there is none.
     * A young animal reads the records of the herd of its adult.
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
            of(level).fills.askFirst(animal, ownerOf(animal), keyOf(animal));
        }
        return known;
    }

    /**
     * Returns the ground of a herd: the record that holds its leader. With none it queues one
     * measure at the leader.
     */
    static @Nullable RoomRecord ofHerd(DinoGroup herd) {
        for (ServerLevel level : BY_LEVEL.keySet()) {
            if (isAlive(level, herd)) {
                Dinosaur leader = GroupManager.leaderOf(herd, level);
                return leader == null ? null : recordFor(leader);
            }
        }
        return null;
    }

    /**
     * Returns the pen in which an animal is: its measured ground when that is closed and has not
     * changed since. Null for any other ground. It asks for a measure as {@link #recordFor} does.
     */
    static @Nullable RoomRecord penOf(Dinosaur animal) {
        RoomRecord record = recordFor(animal);
        return record != null && record.isPen() ? record : null;
    }

    /**
     * Tells a listener of each new result, each change of a measured ground and each record that is
     * dropped, from now on. A dropped record is {@link RoomRecord#stale} and never gets a new
     * result. The listener runs in the tick of the change, inside the call that changed the block.
     */
    public static void onChange(Consumer<RoomRecord> listener) {
        LISTENERS.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Goes through the loaded animals to which a record belongs: its herd with the young, or its
     * one animal.
     */
    static void forEachOwner(RoomRecord record, Consumer<Dinosaur> visitor) {
        for (ServerLevel level : BY_LEVEL.keySet()) {
            List<Dinosaur> animals = loadedOf(level, record.owner());
            if (!animals.isEmpty()) {
                animals.forEach(visitor);
                return;
            }
        }
    }

    // For tests.

    /**
     * Sets what the ground of a herd says, for a test: the leader is in it wherever it goes, each
     * of its walks ends in it, and it met no fence. A block that changes in the ground makes it
     * stale as always, and then the next measure replaces what the test has set.
     *
     * @param leader the leader of the herd, or an animal with no herd; it stands on the ground
     * @param result the result
     */
    public static void setForTest(Dinosaur leader, Result result) {
        if (!(leader.level() instanceof ServerLevel level)) {
            throw new IllegalArgumentException("not on a server: " + leader);
        }
        RoomRecords records = of(level);
        // A measure that runs already would put its own result in the place of this one.
        records.fills.stop(ownerOf(leader), keyOf(leader));
        RoomRecord record = records.find(leader);
        if (record == null) {
            RoomRecord first = new RoomRecord(ownerOf(leader), keyOf(leader));
            record = records.fills.measureNow(level, leader, first);
        }
        if (record == null) {
            throw new IllegalStateException("no ground at " + leader.position());
        }
        record.force(result);
        tell(record);
    }

    /** Returns whether a measure for the herd and the size of an animal waits or runs. */
    public static boolean isMeasureQueued(Dinosaur animal) {
        RoomRecords records =
                animal.level() instanceof ServerLevel level ? BY_LEVEL.get(level) : null;
        return records != null && records.fills.isAsked(ownerOf(animal), keyOf(animal));
    }

    /**
     * Returns what the measures of a level counted in its last tick ({@code
     * RoomRules.Fill#advance}). They added no more cells than that.
     */
    public static int cellsOfLastTick(ServerLevel level) {
        RoomRecords records = BY_LEVEL.get(level);
        return records == null ? 0 : records.fills.cellsOfLastTick();
    }

    // Owners.

    private static RoomRecords of(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(level, key -> new RoomRecords());
    }

    /**
     * How high a member of a herd may jump on its way to a goal: {@link RoomRules#memberJumpLimit}.
     * It asks for a measure of the ground of the member when there is none.
     *
     * @param groundLimit the limit for a walk that does not lead home, in ground that is measured
     *     and not closed
     */
    static double memberJumpLimit(Dinosaur member, BlockPos goal, double groundLimit) {
        RoomRecord home = homeOf(member);
        RoomRecord own = recordFor(member);
        return RoomRules.memberJumpLimit(
                home != null && home.hasGoal(goal), own == null ? null : own.result(), groundLimit);
    }

    /**
     * The pen of the herd of an animal that is outside of it, after a drink or a journey that it
     * left: there it belongs ({@link RoomRules#isOutside}). Null for any other animal, and while
     * its own ground is not measured; it asks for that measure.
     */
    static @Nullable RoomRecord homeOf(Dinosaur animal) {
        DinoGroup herd = GroupManager.groupOf(animal);
        RoomRecord pen = penOfHerd(animal);
        RoomRecord own = pen == null ? null : recordFor(animal);
        boolean isOutside =
                own != null && RoomRules.isOutside(own.result(), holdsMiddle(own, herd));
        return isOutside ? pen : null;
    }

    /**
     * Whether an animal is cut off from its herd by a fence that it may not jump: a member, or a
     * young of the herd, in closed ground that does not hold the middle of the herd area, or that
     * the leader has left before it roams. Such an animal lives in its pen: it grazes there, also
     * while its herd is on a roaming journey, and nobody waits for it. All rules of the herd ask
     * here.
     *
     * <p>Not on an urgent trip, and not on the way behind its herd after one: then it may jump. It
     * asks for no measure. An answer holds for {@value #LOOK_TICKS} ticks, so a block that changes
     * for a moment does not lay the bands of the herd again. The travel order hears of a new one.
     */
    static boolean isCutOff(Dinosaur animal) {
        RoomRecords records =
                animal.level() instanceof ServerLevel level ? BY_LEVEL.get(level) : null;
        if (records == null
                || !(ownerOf(animal) instanceof DinoGroup herd)
                || herd.isLeader(animal.getUUID())
                || herd.journey().isOnUrgentTrip(animal.getUUID())) {
            return false;
        }
        long now = animal.level().getGameTime();
        CutOff last = records.cutOff.get(animal.getUUID());
        if (last != null && now < last.until()) {
            return last.isCutOff();
        }
        boolean isCutOff = records.isBehindFence(animal, herd);
        records.cutOff.put(animal.getUUID(), new CutOff(isCutOff, now + LOOK_TICKS));
        if (last == null ? isCutOff : last.isCutOff() != isCutOff) {
            herd.compareOrder();
        }
        return isCutOff;
    }

    private boolean isBehindFence(Dinosaur animal, DinoGroup herd) {
        RoomRecord own = this.find(animal);
        if (own == null || own.result() != Result.COMPLETE || !herd.hasCentre()) {
            return false;
        }
        Dinosaur leader = GroupManager.leaderOf(herd, (ServerLevel) animal.level());
        RoomRecord leaders = leader == null ? null : this.find(leader);
        if (leaders != null && leaders.holds(animal)) {
            // The middle can lie in a narrow part that only smaller ones get into.
            return false;
        }
        boolean isLeft = leader != null && own.isPen() && !own.holds(leader);
        return !holdsMiddle(own, herd) || herd.journeyActive() && isLeft;
    }

    /**
     * The pen of the herd of an animal: closed ground of one of the herd that holds the middle of
     * the herd area. Null with none. It asks for no measure. A pen in which a block has changed
     * counts until the next measure says that it is open.
     */
    static @Nullable RoomRecord penOfHerd(Dinosaur animal) {
        DinoGroup herd = GroupManager.groupOf(animal);
        RoomRecords records =
                animal.level() instanceof ServerLevel level ? BY_LEVEL.get(level) : null;
        if (herd == null || records == null || !herd.hasCentre()) {
            return null;
        }
        for (RoomRecord record : records.byOwner.getOrDefault(herd, List.of())) {
            if (record.result() == Result.COMPLETE && holdsMiddle(record, herd)) {
                return record;
            }
        }
        return null;
    }

    /** Whether the ground of a record holds the middle of the herd area. */
    static boolean holdsMiddle(RoomRecord record, DinoGroup herd) {
        return record.holds(herd.centreX(), herd.centreY(), herd.centreZ());
    }

    /** The records of a level, or null while nobody has asked for one there. */
    static @Nullable RoomRecords ofMeasured(ServerLevel level) {
        return BY_LEVEL.get(level);
    }

    /**
     * The herd of an animal, that of the adult of a young one, or the id of an animal with none.
     */
    private static Object ownerOf(Dinosaur animal) {
        DinoGroup herd = GroupManager.groupOf(animal);
        if (herd == null) {
            herd = HerdYoung.herdOf(animal);
        }
        return herd == null ? animal.getUUID() : herd;
    }

    /** It takes the step of the attribute: for a part of a move an animal can have no step. */
    private static int keyOf(Dinosaur animal) {
        return RoomRules.bodyKey(
                animal.getBbWidth(),
                animal.getBbHeight(),
                animal.getAttributeValue(Attributes.STEP_HEIGHT));
    }

    /** Whether an animal has the owner and the body size of a record. */
    static boolean reads(Dinosaur animal, RoomRecord record) {
        return keyOf(animal) == record.bodyKey() && ownerOf(animal).equals(record.owner());
    }

    /**
     * An animal of a record that is in its cells now, the leader of the herd first; or null. One
     * that jumps or falls comes last.
     */
    static @Nullable Dinosaur readerIn(ServerLevel level, RoomRecord record) {
        Dinosaur found = null;
        for (Dinosaur animal : loadedOf(level, record.owner())) {
            if (reads(animal, record) && record.holds(animal)) {
                boolean canMeasure = RoomFills.canMeasure(animal);
                if (canMeasure && GroupManager.isLeader(animal)) {
                    return animal;
                }
                boolean isBetter = found == null || canMeasure && !RoomFills.canMeasure(found);
                found = isBetter ? animal : found;
            }
        }
        return found;
    }

    /** The loaded animals of an owner in a level: a herd with its young, or one animal. */
    private static List<Dinosaur> loadedOf(ServerLevel level, Object owner) {
        List<Dinosaur> animals = new ArrayList<>();
        if (owner instanceof DinoGroup herd) {
            for (UUID member : herd.memberIds()) {
                addIfOwned(animals, GroupManager.resolve(level, member), owner);
            }
            if (!animals.isEmpty()) {
                HerdYoung.forEachYoung(herd, animals::add);
            }
        } else {
            addIfOwned(animals, GroupManager.resolve(level, (UUID) owner), owner);
        }
        return animals;
    }

    private static void addIfOwned(
            List<Dinosaur> animals, @Nullable Dinosaur animal, Object owner) {
        if (animal != null && ownerOf(animal).equals(owner)) {
            animals.add(animal);
        }
    }

    /** Whether a herd has a loaded member in a level, or whether an animal is loaded there. */
    private static boolean isAlive(ServerLevel level, Object owner) {
        if (!(owner instanceof DinoGroup herd)) {
            Dinosaur animal = GroupManager.resolve(level, (UUID) owner);
            return animal != null && ownerOf(animal).equals(owner);
        }
        for (UUID member : herd.memberIds()) {
            Dinosaur animal = GroupManager.resolve(level, member);
            if (animal != null && GroupManager.groupOf(animal) == herd) {
                return true;
            }
        }
        return false;
    }

    // The records of one level.

    AreaWatch watch() {
        return this.watch;
    }

    RoomFills fills() {
        return this.fills;
    }

    /** The record of an animal's herd and size that holds the animal, or null. */
    @Nullable
    RoomRecord find(Dinosaur animal) {
        List<RoomRecord> theirs = this.byOwner.get(ownerOf(animal));
        if (theirs == null) {
            return null;
        }
        int key = keyOf(animal);
        for (RoomRecord record : theirs) {
            if (record.bodyKey() == key && record.holds(animal)) {
                record.readAt = this.now;
                return record;
            }
        }
        return null;
    }

    /** Takes a record that has a new result in place of the old ones of the same ground. */
    void put(RoomRecord record) {
        List<RoomRecord> theirs =
                this.byOwner.computeIfAbsent(record.owner(), key -> new ArrayList<>(1));
        List<RoomRecord> dropped = new ArrayList<>();
        for (RoomRecord other : theirs) {
            // A wall between two parts has gone.
            if (other != record
                    && other.bodyKey() == record.bodyKey()
                    && record.area().contains(other.area().firstCell())) {
                dropped.add(other);
            }
        }
        theirs.removeAll(dropped);
        if (!theirs.contains(record)) {
            theirs.add(record);
        }
        record.readAt = this.now;
        int most = record.owner() instanceof DinoGroup ? MOST_OF_A_HERD : 1;
        while (theirs.size() > most) {
            RoomRecord oldest =
                    theirs.stream()
                            .filter(other -> other != record)
                            .min(Comparator.comparingLong(other -> other.readAt))
                            .orElseThrow();
            theirs.remove(oldest);
            dropped.add(oldest);
        }
        this.watch.add(record);
        dropped.forEach(this::forget);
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
        List<RoomRecord> theirs = this.byOwner.get(record.owner());
        if (theirs != null && theirs.remove(record)) {
            if (theirs.isEmpty()) {
                this.byOwner.remove(record.owner());
            }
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
        records.now = level.getGameTime();
        records.followRules();
        if (records.now % LOOK_TICKS == 0) {
            records.look(level);
        }
        records.fills.tick(level);
    }

    /** Measures all ground again after a reload. It can come from the thread of a file watcher. */
    private void followRules() {
        int loads = TravelKeys.ruleLoads();
        if (loads == this.ruleLoads) {
            return;
        }
        this.ruleLoads = loads;
        this.fills.rulesChanged(this.now);
        List<RoomRecord> measured = new ArrayList<>();
        this.byOwner.values().forEach(measured::addAll);
        measured.forEach(this::groundChanged);
    }

    /** Drops the records of owners that are gone, and asks again for land that ticks now. */
    private void look(ServerLevel level) {
        this.cutOff.values().removeIf(answer -> answer.until() + LOOK_TICKS < this.now);
        List<RoomRecord> gone = new ArrayList<>();
        for (Iterator<Map.Entry<Object, List<RoomRecord>>> owners =
                        this.byOwner.entrySet().iterator();
                owners.hasNext(); ) {
            Map.Entry<Object, List<RoomRecord>> owner = owners.next();
            if (isAlive(level, owner.getKey())) {
                owner.getValue().forEach(record -> this.lookAgain(level, record));
            } else {
                gone.addAll(owner.getValue());
                owners.remove();
            }
        }
        gone.forEach(this::forget);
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
