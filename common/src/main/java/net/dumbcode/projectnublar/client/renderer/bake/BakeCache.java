package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import org.jetbrains.annotations.Nullable;

/**
 * Which baked skins are kept, and which one is baked next. A herd that walks into view gets its
 * skins one per frame, and an animal in view never loses its skin.
 *
 * <p>The rules only: a slot is a number, a frame is a number, and the caller bakes and uploads. The
 * slots lie in this order, so a caller can give each number a texture for good: the slots of {@link
 * Room#PLAIN} and {@link Room#PRIORITY} together, those of {@link Room#UNCOLOURED}, the one of
 * {@link Room#PREVIEW}, and then those of {@link Room#WHOLE_SET}, which grow on need.
 *
 * <p>Not thread-safe: only the render thread uses an instance.
 */
public final class BakeCache {
    /** A skin drawn in this many last frames is never evicted; a request lives as long. */
    static final int KEPT_FRAMES = 20;

    private static final int NO_SLOT = -1;

    /** What the notices name. A constant, so that a waiting animal makes no text per frame. */
    private static final String NOTICE_ASSET = "dinosaur skins";

    private final int size;
    private final int priorityCeiling;
    private final Consumer<RenderNotices.Reason> notices;

    /** The skin of each slot, by the slot's index; null for a free one. */
    private final List<@Nullable Skin> slots = new ArrayList<>();

    private final Part coloured;
    private final Part uncoloured;
    private final Part preview;
    private final Part wholeSets;

    private long lastGeneration;
    private long lastJobFrame = Long.MIN_VALUE;
    private int evictions;
    private boolean ceilingNoticed;
    private boolean uncolouredNoticed;

    /**
     * Creates an empty cache.
     *
     * @param size the slots of PLAIN and PRIORITY together, 1 or more
     * @param priorityCeiling how far PRIORITY keys may grow these slots; read as at least {@code
     *     size}
     * @param uncolouredSlots the slots of UNCOLOURED, 1 or more
     * @throws IllegalArgumentException if {@code size} or {@code uncolouredSlots} is below 1
     */
    public BakeCache(int size, int priorityCeiling, int uncolouredSlots) {
        this(
                size,
                priorityCeiling,
                uncolouredSlots,
                reason -> RenderNotices.once(reason, NOTICE_ASSET));
    }

    /** Creates an empty cache that hands its notices to {@code notices}, each once. */
    BakeCache(
            int size,
            int priorityCeiling,
            int uncolouredSlots,
            Consumer<RenderNotices.Reason> notices) {
        if (size < 1 || uncolouredSlots < 1) {
            throw new IllegalArgumentException(
                    "A cache needs 1 slot or more in each room, not "
                            + size
                            + " and "
                            + uncolouredSlots);
        }
        this.size = size;
        this.priorityCeiling = Math.max(size, priorityCeiling);
        this.notices = notices;
        this.coloured = new Part(0, this.priorityCeiling);
        this.uncoloured = new Part(this.coloured.end, this.coloured.end + uncolouredSlots);
        this.preview = new Part(this.uncoloured.end, this.uncoloured.end + 1);
        this.wholeSets = new Part(this.preview.end, Integer.MAX_VALUE);
    }

    /** What kind of skin a key asks for. A key in two rooms has a skin in each. */
    public enum Room {
        /** The skin of an animal with rolled colours: it waits when the cache is full. */
        PLAIN,
        /** The skin of an animal with edited colours or a pigment look: it goes before PLAIN. */
        PRIORITY,
        /** The skin with no colours of a whole skin set: it always gets a slot. */
        WHOLE_SET,
        /** The skin with no colours of any other look. */
        UNCOLOURED,
        /** The animal of the Edit preview: one slot, for the newest key. */
        PREVIEW
    }

    /**
     * The place of a baked skin.
     *
     * @param index the number of the slot
     * @param generation another number each time the slot gets another key
     */
    public record Slot(int index, long generation) {}

    /**
     * A skin to bake now. The cache counts it as baked, so a caller that cannot bake it calls
     * {@link #forget} for its key.
     *
     * @param key what to bake
     * @param room the room that asked for it
     * @param slot where the skin goes
     */
    public record Job(BakeKey key, Room room, Slot slot) {}

    /**
     * Returns the slot of a baked skin and notes it as drawn in this frame. For a skin that is not
     * baked it only notes the request: ask again in the next frame.
     *
     * @param key the skin
     * @param room the kind of skin; a key of PLAIN that is also asked for as PRIORITY is PRIORITY
     * @param frame the number of this frame; it never goes back
     * @return the slot, or null while the key waits
     */
    public @Nullable Slot slotOf(BakeKey key, Room room, long frame) {
        Part part = partOf(room);
        boolean priority = room == Room.PRIORITY;
        Skin skin = part.baked.get(key);
        if (part == this.preview && (skin != null || !part.waiting.containsKey(key))) {
            part.waiting.clear();
        }
        if (skin != null) {
            skin.lastDrawn = frame;
            skin.priority |= priority;
            return skin.slot;
        }
        Request request = part.waiting.get(key);
        if (request == null) {
            request = new Request(room);
            part.waiting.put(key, request);
        } else if (priority) {
            request.room = room;
        }
        request.lastAsked = frame;
        return null;
    }

    /**
     * Returns whether a slot still has the skin that it was given for. Ask before each draw of a
     * kept slot: another skin may be in it by now.
     *
     * @param slot a slot of this cache
     * @param key the key that the slot was given for
     * @return false after the slot got another key, was forgotten or was cleared
     */
    public boolean holds(Slot slot, BakeKey key) {
        return heldBy(slot, key) != null;
    }

    /**
     * Notes a kept slot as drawn in this frame, so that it is not evicted, without asking for a
     * skin.
     *
     * @param slot a slot of this cache
     * @param key the key that the slot was given for
     * @param frame the number of this frame
     * @return what {@link #holds} returns; when it is false, nothing is noted
     */
    public boolean stamp(Slot slot, BakeKey key, long frame) {
        Skin skin = heldBy(slot, key);
        if (skin == null) {
            return false;
        }
        skin.lastDrawn = frame;
        return true;
    }

    private @Nullable Skin heldBy(Slot slot, BakeKey key) {
        Skin skin = skinAt(slot.index());
        return skin != null && skin.slot.generation() == slot.generation() && skin.key.equals(key)
                ? skin
                : null;
    }

    /**
     * Returns the skin to bake in this frame. Ask once per frame, after every request of the frame:
     * the Edit preview goes first, then the skins that every animal can fall back to, then
     * PRIORITY, then PLAIN, and in one room the key that waits longest.
     *
     * @param frame the number of this frame
     * @return the job, or null when there is nothing to do, and for each further call in one frame
     */
    public @Nullable Job nextJob(long frame) {
        if (frame == this.lastJobFrame) {
            return null;
        }
        this.lastJobFrame = frame;
        this.preview.dropOldRequests(frame);
        this.wholeSets.dropOldRequests(frame);
        this.uncoloured.dropOldRequests(frame);
        this.coloured.dropOldRequests(frame);

        Job job = nextIn(Room.PREVIEW, frame);
        if (job == null) {
            job = nextIn(Room.WHOLE_SET, frame);
        }
        if (job == null) {
            job = nextIn(Room.UNCOLOURED, frame);
        }
        if (job == null) {
            job = nextIn(Room.PRIORITY, frame);
        }
        return job == null ? nextIn(Room.PLAIN, frame) : job;
    }

    /** Gives a slot to the key of a room that waits longest, or null when none waits or fits. */
    private @Nullable Job nextIn(Room room, long frame) {
        Part part = partOf(room);
        BakeKey key = part.firstWaiting(room);
        if (key == null) {
            return null;
        }
        int index =
                switch (room) {
                    case PREVIEW -> previewIndex();
                    case WHOLE_SET -> wholeSetIndex(frame);
                    case UNCOLOURED -> uncolouredIndex(frame);
                    case PRIORITY -> priorityIndex(frame);
                    case PLAIN -> plainIndex(frame);
                };
        if (index == NO_SLOT) {
            return null;
        }
        Request request = part.waiting.remove(key);
        drop(skinAt(index));
        this.lastGeneration++;
        Skin skin = new Skin(key, new Slot(index, this.lastGeneration), part);
        skin.lastDrawn = request.lastAsked;
        skin.priority = room == Room.PRIORITY;
        part.baked.put(key, skin);
        while (this.slots.size() <= index) {
            this.slots.add(null);
        }
        this.slots.set(index, skin);
        return new Job(key, room, skin.slot);
    }

    /** A free slot of a part, else one of the skin that is out of view longest, else none. */
    private int freeOrIdle(Part part, long frame) {
        int free = freeIndex(part);
        return free == NO_SLOT ? evicted(idle(part, frame, true)) : free;
    }

    /** A slot for a skin that must have one: the room grows when no slot is free or out of view. */
    private int wholeSetIndex(long frame) {
        int index = freeOrIdle(this.wholeSets, frame);
        return index == NO_SLOT ? Math.max(this.slots.size(), this.wholeSets.start) : index;
    }

    private int uncolouredIndex(long frame) {
        int index = freeOrIdle(this.uncoloured, frame);
        if (index == NO_SLOT && !this.uncolouredNoticed) {
            this.uncolouredNoticed = true;
            this.notices.accept(RenderNotices.Reason.UNCOLOURED_SLOTS);
        }
        return index;
    }

    /**
     * A slot for an animal that always gets its own skin: it takes the place of a plain skin that
     * is out of view, then the cache grows, and at the ceiling the priority skin that is out of
     * view longest gives way.
     */
    private int priorityIndex(long frame) {
        int baked = this.coloured.baked.size();
        if (baked < this.size) {
            return freeIndex(this.coloured);
        }
        int index = evicted(idle(this.coloured, frame, false));
        if (index != NO_SLOT) {
            return index;
        }
        if (baked < this.priorityCeiling) {
            return freeIndex(this.coloured);
        }
        index = evicted(idle(this.coloured, frame, true));
        if (index == NO_SLOT && !this.ceilingNoticed) {
            this.ceilingNoticed = true;
            this.notices.accept(RenderNotices.Reason.BAKE_CEILING);
        }
        return index;
    }

    /**
     * A slot for an unedited animal, inside the size of the cache: while that many skins are in
     * view, it waits. In a cache that priority skins made larger, the skins out of view go until
     * there is a place, so a new edited animal finds room again.
     */
    private int plainIndex(long frame) {
        if (this.coloured.inView(frame) >= this.size) {
            return NO_SLOT;
        }
        while (this.coloured.baked.size() >= this.size) {
            evicted(plainOrAnyIdle(frame));
        }
        return freeIndex(this.coloured);
    }

    private @Nullable Skin plainOrAnyIdle(long frame) {
        Skin plain = idle(this.coloured, frame, false);
        return plain == null ? idle(this.coloured, frame, true) : plain;
    }

    /** The skin of a part that is out of view longest, or null when every one is in view. */
    private static @Nullable Skin idle(Part part, long frame, boolean priorityToo) {
        Skin oldest = null;
        for (Skin skin : part.baked.values()) {
            if (!isRecent(skin.lastDrawn, frame)
                    && (priorityToo || !skin.priority)
                    && (oldest == null || skin.lastDrawn < oldest.lastDrawn)) {
                oldest = skin;
            }
        }
        return oldest;
    }

    /** Evicts a skin and returns its slot's index, which is free then; none for null. */
    private int evicted(@Nullable Skin skin) {
        if (skin == null) {
            return NO_SLOT;
        }
        drop(skin);
        this.evictions++;
        return skin.slot.index();
    }

    /** The lowest free index of a part, or none when every slot that it has now has a skin. */
    private int freeIndex(Part part) {
        int end = part == this.wholeSets ? this.slots.size() : part.end;
        for (int index = part.start; index < end; index++) {
            if (skinAt(index) == null) {
                return index;
            }
        }
        return NO_SLOT;
    }

    /**
     * Forgets every skin and every waiting key that matches: the skins of a species whose files
     * changed.
     *
     * @param which which keys to forget
     */
    public void forget(Predicate<BakeKey> which) {
        for (int index = 0; index < this.slots.size(); index++) {
            Skin skin = this.slots.get(index);
            if (skin != null && which.test(skin.key)) {
                drop(skin);
            }
        }
        this.coloured.waiting.keySet().removeIf(which);
        this.uncoloured.waiting.keySet().removeIf(which);
        this.preview.waiting.keySet().removeIf(which);
        this.wholeSets.waiting.keySet().removeIf(which);
    }

    /** Forgets every skin and every waiting key, and lets each notice come again. */
    public void clear() {
        forget(key -> true);
        this.ceilingNoticed = false;
        this.uncolouredNoticed = false;
    }

    /**
     * Returns the key of the skin in a slot.
     *
     * @param index the number of the slot
     * @return the key, or null when the slot is free
     */
    public @Nullable BakeKey keyAt(int index) {
        Skin skin = skinAt(index);
        return skin == null ? null : skin.key;
    }

    /** Returns the number of the one slot of {@link Room#PREVIEW}. */
    public int previewIndex() {
        return this.preview.start;
    }

    /**
     * Returns how many skins went to make place for another one. A replaced Edit preview and a
     * forgotten skin do not count.
     */
    public int evictions() {
        return this.evictions;
    }

    /** Returns how many skins the slots of a room hold; PLAIN and PRIORITY share their slots. */
    int bakedIn(Room room) {
        return partOf(room).baked.size();
    }

    private void drop(@Nullable Skin skin) {
        if (skin != null) {
            skin.part.baked.remove(skin.key);
            this.slots.set(skin.slot.index(), null);
        }
    }

    private @Nullable Skin skinAt(int index) {
        return index < this.slots.size() ? this.slots.get(index) : null;
    }

    private Part partOf(Room room) {
        return switch (room) {
            case PLAIN, PRIORITY -> this.coloured;
            case WHOLE_SET -> this.wholeSets;
            case UNCOLOURED -> this.uncoloured;
            case PREVIEW -> this.preview;
        };
    }

    /** Whether a frame is one of the last {@link #KEPT_FRAMES}, this one included. */
    private static boolean isRecent(long then, long frame) {
        return frame - then < KEPT_FRAMES;
    }

    /** The slots from {@code start} up to {@code end}, with their skins and the keys that wait. */
    private static final class Part {
        private final int start;
        private final int end;
        private final Map<BakeKey, Skin> baked = new HashMap<>();

        /** In the order of the first request. */
        private final Map<BakeKey, Request> waiting = new LinkedHashMap<>();

        private Part(int start, int end) {
            this.start = start;
            this.end = end;
        }

        /** The key of a room that waits longest, or null. */
        private @Nullable BakeKey firstWaiting(Room room) {
            for (Map.Entry<BakeKey, Request> entry : this.waiting.entrySet()) {
                if (entry.getValue().room == room) {
                    return entry.getKey();
                }
            }
            return null;
        }

        /** How many skins an animal drew in the last frames. */
        private int inView(long frame) {
            int count = 0;
            for (Skin skin : this.baked.values()) {
                if (isRecent(skin.lastDrawn, frame)) {
                    count++;
                }
            }
            return count;
        }

        private void dropOldRequests(long frame) {
            Iterator<Request> requests = this.waiting.values().iterator();
            while (requests.hasNext()) {
                if (!isRecent(requests.next().lastAsked, frame)) {
                    requests.remove();
                }
            }
        }
    }

    /** A baked skin in its slot. */
    private static final class Skin {
        private final BakeKey key;
        private final Slot slot;
        private final Part part;
        private long lastDrawn;
        private boolean priority;

        private Skin(BakeKey key, Slot slot, Part part) {
            this.key = Objects.requireNonNull(key, "key");
            this.slot = slot;
            this.part = part;
        }
    }

    /** A key that waits for its bake. */
    private static final class Request {
        private Room room;
        private long lastAsked;

        private Request(Room room) {
            this.room = room;
        }
    }
}
