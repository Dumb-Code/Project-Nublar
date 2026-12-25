package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.ArrayList;
import java.util.Arrays;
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
 * <p>Animals with edited colours can take many more slots than the size of the cache. After they
 * left, {@link #dropUnused} names the slots above the size one by one, so that the caller frees
 * their textures.
 *
 * <p>How a skin gives way when the slots of PLAIN and PRIORITY are all in view:
 *
 * <ul>
 *   <li>A PRIORITY key that waits always gets a slot while fewer PRIORITY looks than the ceiling
 *       are in view. When no slot is free and none is out of view, one skin gives way for it.
 *   <li>First goes a skin that is nobody's look any more: its animals changed and only draw it
 *       again ({@link #stamp}). Then goes one that only animals of PLAIN ask for. A skin that an
 *       animal of PRIORITY asks for in this frame never goes, so two animals can share one.
 *   <li>Its animals wear a stand-in as soon as one is ready ({@link #givesWay}). The slot gets the
 *       other skin only after no animal drew it for {@link #KEPT_FRAMES}.
 *   <li>Until then an animal of PRIORITY that goes back to the look has it at once, and the skin
 *       also stays when the key that waited is gone. Then another one gives way, or none.
 *   <li>For PLAIN, each PRIORITY key that waits counts as a skin in view. So an animal that gave
 *       its skin away asks in each frame and still takes no slot back while the others are there.
 * </ul>
 *
 * <p>The slots of the other rooms, also the one of the Edit preview, never give way like this.
 *
 * <p>A look with a patch or a grown layer takes too long for one frame, so its job has two parts:
 * the first one tells the caller to lay the look on another thread, and a job of a later frame
 * gives the finished skin its slot. Until then the slots keep what they have. An Edit preview that
 * is being laid still gets the slot when a newer one waits that must be laid too, so a dragged
 * colour is seen on its way.
 *
 * <p>Not thread-safe: only the render thread uses an instance.
 */
public final class BakeCache {
    /** A skin drawn in this many last frames is never evicted; a request lives as long. */
    static final int KEPT_FRAMES = 20;

    /**
     * How long no animal drew the skin of a slot above the size of the cache before its texture is
     * freed. A player who turns away from a herd, or works at a machine beside it, is mostly back
     * within this time and finds every skin as it was. It is also the least time between two makes
     * of one texture, so a herd at the edge of the size never frees and makes textures in turns.
     */
    static final long UNUSED_MILLIS = 60_000;

    /** The answer of {@link #dropUnused} when no texture is to be freed. */
    static final int NO_SLOT = -1;

    /** What the notices name. A constant, so that a waiting animal makes no text per frame. */
    private static final String NOTICE_ASSET = "dinosaur skins";

    /** The {@link Skin#lastPriority} of a skin that no animal of PRIORITY asked for. */
    private static final long NEVER = Long.MIN_VALUE;

    private final int size;
    private final int priorityCeiling;
    private final Consumer<RenderNotices.Reason> notices;

    /** The skin of each slot, by the slot's index; null for a free one. */
    private final List<@Nullable Skin> slots = new ArrayList<>();

    private final Part coloured;
    private final Part uncoloured;
    private final Part preview;
    private final Part wholeSets;

    /** Which slots of PLAIN and PRIORITY have a texture, by index: also one with no skin now. */
    private final boolean[] hasTexture;

    /** When an animal last drew each of these slots; kept only while {@link #isOverSize}. */
    private final long[] usedAt;

    private int textures;
    private boolean isOverSize;

    private long lastGeneration;
    private long lastJobFrame = Long.MIN_VALUE;
    private int evictions;
    private boolean ceilingNoticed;
    private boolean uncolouredNoticed;

    /** Whether a PRIORITY key waited at the end of the last {@link #makeWay}. */
    private boolean isMakingWay;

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
        this.hasTexture = new boolean[this.priorityCeiling];
        this.usedAt = new long[this.priorityCeiling];
    }

    /**
     * Returns an empty cache with other sizes in place of this one. The generations and the count
     * of evictions go on, so {@link #holds} of the new cache is false for each slot of this one.
     *
     * @param size as in the constructor
     * @param priorityCeiling as in the constructor
     */
    BakeCache resized(int size, int priorityCeiling) {
        int uncolouredSlots = this.uncoloured.end - this.uncoloured.start;
        BakeCache other = new BakeCache(size, priorityCeiling, uncolouredSlots, this.notices);
        other.lastGeneration = this.lastGeneration;
        other.evictions = this.evictions;
        return other;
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
     * What to do in this frame. With a slot, a skin to bake now: the cache counts it as baked, so a
     * caller that cannot bake it calls {@link #forget} for its key. With no slot, a look to lay on
     * another thread: the caller calls {@link #laid} when its pixels are there.
     *
     * @param key what to bake
     * @param room the room that asked for it
     * @param slot where the skin goes, or null for a look to lay on another thread
     */
    public record Job(BakeKey key, Room room, @Nullable Slot slot) {}

    /**
     * Returns whether a skin takes too long for one frame: its look draws a patch or a grown layer,
     * and to place those can take a quarter of a second.
     *
     * @param key the skin
     */
    static boolean isSlow(BakeKey key) {
        LookPart look = key.look();
        return look.second() != null || drawsMask(look.main());
    }

    private static boolean drawsMask(LookPart.HalfPart half) {
        return half.patch() != null || half.growth() != null;
    }

    /**
     * Returns the slot of a baked skin and notes it as drawn in this frame. For a skin that is not
     * baked it only notes the request: ask again in the next frame. A skin that gives way is not
     * given out for PLAIN, and no request is noted for it.
     *
     * @param key the skin
     * @param room the kind of skin; a key of PLAIN that is also asked for as PRIORITY is PRIORITY
     * @param frame the number of this frame; it never goes back
     * @return the slot, or null while the key waits or its skin gives way
     */
    public @Nullable Slot slotOf(BakeKey key, Room room, long frame) {
        Slot slot = bakedSlotOf(key, room, frame);
        if (slot != null || hasSkin(key, room)) {
            return slot;
        }
        Part part = partOf(room);
        Request request = part.waiting.get(key);
        if (part == this.preview) {
            this.preview.replaceRequests(key, frame);
        }
        if (request == null) {
            request = new Request(room, isSlow(key));
            part.waiting.put(key, request);
        } else if (room == Room.PRIORITY) {
            request.room = room;
        }
        request.lastAsked = frame;
        return null;
    }

    /** Does what {@link #slotOf} does for a baked skin, and notes nothing for any other. */
    @Nullable
    Slot bakedSlotOf(BakeKey key, Room room, long frame) {
        Part part = partOf(room);
        Skin skin = part.baked.get(key);
        if (skin == null) {
            return null;
        }
        if (room == Room.PRIORITY) {
            skin.lastPriority = frame;
            skin.givesWay = false;
        } else if (skin.givesWay) {
            return null;
        }
        if (part == this.preview) {
            part.waiting.clear();
        }
        skin.lastDrawn = frame;
        skin.lastAsked = frame;
        return skin.slot;
    }

    /** Returns whether a key has a skin in the part of a room, also one that gives way. */
    boolean hasSkin(BakeKey key, Room room) {
        return partOf(room).baked.containsKey(key);
    }

    /** Returns whether a key waits for its skin in any room. */
    boolean waits(BakeKey key) {
        return this.coloured.waiting.containsKey(key)
                || this.uncoloured.waiting.containsKey(key)
                || this.preview.waiting.containsKey(key)
                || this.wholeSets.waiting.containsKey(key);
    }

    /**
     * Notes that the pixels of a look that was laid on another thread are there: a next job gives
     * the skin its slot.
     *
     * @param key the key of the job with no slot
     * @param room the room of that job
     * @return false when nobody waits for these pixels any more: the key was forgotten, cleared or
     *     not asked for, or a newer Edit preview is there; the caller drops the pixels
     */
    boolean laid(BakeKey key, Room room) {
        Request request = partOf(room).waiting.get(key);
        if (request == null || request.progress == Progress.WAITS) {
            return false;
        }
        request.progress = Progress.LAID;
        return true;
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
     * skin. For the animal it is an old look: while a key of PRIORITY needs a slot, ask {@link
     * #givesWay} first, because a skin that is drawn again keeps its slot.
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

    /**
     * Returns whether the skin of a kept slot must give its place to a look of PRIORITY. Its animal
     * then draws a stand-in as soon as one is ready, and the slot again only until then.
     *
     * @param slot a slot of this cache
     * @param key the key that the slot was given for
     */
    boolean givesWay(Slot slot, BakeKey key) {
        Skin skin = heldBy(slot, key);
        return skin != null && skin.givesWay;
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
        return nextJob(frame, true);
    }

    /**
     * Returns the skin to bake in this frame, as {@link #nextJob(long)}.
     *
     * @param mayStart whether a look may start on another thread now; while false, a key that needs
     *     that waits, and the others go on
     */
    @Nullable
    Job nextJob(long frame, boolean mayStart) {
        if (frame == this.lastJobFrame) {
            return null;
        }
        this.lastJobFrame = frame;
        this.preview.dropOldRequests(frame);
        this.wholeSets.dropOldRequests(frame);
        this.uncoloured.dropOldRequests(frame);
        this.coloured.dropOldRequests(frame);

        Job job = nextIn(Room.PREVIEW, frame, mayStart);
        if (job == null) {
            job = nextIn(Room.WHOLE_SET, frame, mayStart);
        }
        if (job == null) {
            job = nextIn(Room.UNCOLOURED, frame, mayStart);
        }
        if (job == null) {
            job = nextIn(Room.PRIORITY, frame, mayStart);
        }
        if (job == null) {
            job = nextIn(Room.PLAIN, frame, mayStart);
        }
        makeWay(frame);
        return job;
    }

    /**
     * Lets one skin give way for each PRIORITY key that waits with no slot to come. Skins that are
     * no longer needed for it stay. The end of {@link #nextJob}, so every request of the frame is
     * known. While no such key waits this is one count.
     */
    private void makeWay(long frame) {
        int waiting = this.coloured.waitingFor(Room.PRIORITY);
        if (waiting == 0 && !this.isMakingWay) {
            return;
        }
        this.isMakingWay = waiting > 0;

        int lacking = waiting - (this.priorityCeiling - this.coloured.baked.size());
        for (int index = 0; index < this.coloured.end; index++) {
            Skin skin = skinAt(index);
            if (skin != null && (skin.givesWay || !isRecent(skin.lastDrawn, frame))) {
                lacking--;
            }
        }
        for (int index = 0; index < this.coloured.end && lacking < 0; index++) {
            Skin skin = skinAt(index);
            if (skin != null && skin.givesWay) {
                skin.givesWay = false;
                lacking++;
            }
        }
        for (; lacking > 0; lacking--) {
            Skin skin = nextToGiveWay(frame);
            if (skin == null) {
                noticeCeiling();
                return;
            }
            skin.givesWay = true;
        }
    }

    /**
     * The next skin in view to give way: one that is nobody's look now, else the one of PLAIN that
     * is drawn longest ago; null when an animal of PRIORITY needs each.
     */
    private @Nullable Skin nextToGiveWay(long frame) {
        Skin plain = null;
        for (int index = 0; index < this.coloured.end; index++) {
            Skin skin = skinAt(index);
            if (skin == null
                    || skin.givesWay
                    || !isRecent(skin.lastDrawn, frame)
                    || skin.lastDrawn == skin.lastPriority) {
                continue;
            }
            if (skin.lastDrawn > skin.lastAsked) {
                return skin;
            }
            if (plain == null || skin.lastDrawn < plain.lastDrawn) {
                plain = skin;
            }
        }
        return plain;
    }

    private void noticeCeiling() {
        if (!this.ceilingNoticed) {
            this.ceilingNoticed = true;
            this.notices.accept(RenderNotices.Reason.BAKE_CEILING);
        }
    }

    /** The job of the key of a room that waits longest, or null when none waits or fits. */
    private @Nullable Job nextIn(Room room, long frame, boolean mayStart) {
        Part part = partOf(room);
        BakeKey key = part.firstWaiting(room, mayStart);
        if (key == null) {
            return null;
        }
        Request request = part.waiting.get(key);
        if (request.slow && request.progress == Progress.WAITS && hasPlace(room, frame)) {
            request.progress = Progress.STARTED;
            return new Job(key, room, null);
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
            // Another skin took the place meanwhile: let the pixels go, so other looks can start.
            request.progress = Progress.WAITS;
            return null;
        }
        part.waiting.remove(key);
        drop(skinAt(index));
        this.lastGeneration++;
        Skin skin = new Skin(key, new Slot(index, this.lastGeneration), part);
        skin.lastDrawn = request.lastAsked;
        skin.lastAsked = request.lastAsked;
        skin.lastPriority = room == Room.PRIORITY ? request.lastAsked : NEVER;
        part.baked.put(key, skin);
        while (this.slots.size() <= index) {
            this.slots.add(null);
        }
        this.slots.set(index, skin);
        if (part == this.coloured && !this.hasTexture[index]) {
            this.hasTexture[index] = true;
            this.textures++;
        }
        return new Job(key, room, skin.slot);
    }

    /**
     * Returns a slot whose texture the caller must free now, at most one in a frame, so that a herd
     * that left costs no frame much. Only the slots of PLAIN and PRIORITY above the size of the
     * cache go, and each only after no animal drew it for {@link #UNUSED_MILLIS}: first those with
     * no skin, then the one that is unused longest. Its skin is forgotten, so {@link #holds} is
     * false for it and its animal asks again.
     *
     * <p>Ask once per frame, after {@link #nextJob}: what an animal draws in this frame has its
     * note by then. While the cache is inside its size this is one comparison.
     *
     * @param frame the number of this frame
     * @param nowMillis the time now, from a clock that never goes back
     * @return the number of the slot, or {@link #NO_SLOT}
     */
    int dropUnused(long frame, long nowMillis) {
        if (this.textures <= this.size) {
            this.isOverSize = false;
            return NO_SLOT;
        }
        if (!this.isOverSize) {
            // Until now nobody noted the times.
            this.isOverSize = true;
            Arrays.fill(this.usedAt, nowMillis);
        }
        int first = NO_SLOT;
        for (int index = 0; index < this.hasTexture.length; index++) {
            if (!this.hasTexture[index]) {
                continue;
            }
            Skin skin = skinAt(index);
            if (skin != null && isRecent(skin.lastDrawn, frame)) {
                this.usedAt[index] = nowMillis;
            } else if (first == NO_SLOT || goesBefore(index, first)) {
                first = index;
            }
        }
        if (first == NO_SLOT || nowMillis - this.usedAt[first] < UNUSED_MILLIS) {
            return NO_SLOT;
        }
        drop(skinAt(first));
        this.hasTexture[first] = false;
        this.textures--;
        return first;
    }

    /** Whether a slot out of view is freed before another: one with no skin, else the older. */
    private boolean goesBefore(int index, int other) {
        boolean isEmpty = skinAt(index) == null;
        return isEmpty == (skinAt(other) == null)
                ? this.usedAt[index] < this.usedAt[other]
                : isEmpty;
    }

    /** Whether a room has a slot for one more skin now. It evicts nothing. */
    private boolean hasPlace(Room room, long frame) {
        return switch (room) {
            case PREVIEW, WHOLE_SET -> true;
            case UNCOLOURED ->
                    freeIndex(this.uncoloured) != NO_SLOT
                            || idle(this.uncoloured, frame, true) != null;
            case PRIORITY ->
                    this.coloured.baked.size() < this.priorityCeiling
                            || idle(this.coloured, frame, true) != null;
            case PLAIN -> hasPlainPlace(frame);
        };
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
     * is out of view, then the cache grows, and at the ceiling it takes the place of the priority
     * skin that is out of view longest. With none of these it waits until a skin in view gave way
     * ({@link #makeWay}).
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
        return evicted(idle(this.coloured, frame, true));
    }

    /**
     * A slot for an unedited animal, inside the size of the cache: while that many skins are in
     * view, it waits. In a cache that priority skins made larger, the skins out of view go until
     * there is a place, so a new edited animal finds room again.
     */
    private int plainIndex(long frame) {
        if (!hasPlainPlace(frame)) {
            return NO_SLOT;
        }
        while (this.coloured.baked.size() >= this.size) {
            evicted(plainOrAnyIdle(frame));
        }
        return freeIndex(this.coloured);
    }

    /** A PRIORITY key that waits has a claim on a slot, so it counts as a skin in view. */
    private boolean hasPlainPlace(long frame) {
        return this.coloured.inView(frame) + this.coloured.waitingFor(Room.PRIORITY) < this.size;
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
                    && (priorityToo || skin.lastPriority == NEVER)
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

    /**
     * The lowest free index of a part, or none when every slot that it has now has a skin. A slot
     * that has its texture still goes before one whose texture was freed.
     */
    private int freeIndex(Part part) {
        int end = part == this.wholeSets ? this.slots.size() : part.end;
        int freed = NO_SLOT;
        for (int index = part.start; index < end; index++) {
            if (skinAt(index) != null) {
                continue;
            }
            if (part != this.coloured || this.hasTexture[index]) {
                return index;
            }
            if (freed == NO_SLOT) {
                freed = index;
            }
        }
        return freed;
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

    /**
     * Forgets every skin and every waiting key, and lets each notice come again. The caller frees
     * every texture with it.
     */
    public void clear() {
        forget(key -> true);
        Arrays.fill(this.hasTexture, false);
        this.textures = 0;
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

        /** The key of a room that waits longest and can go on now, or null. */
        private @Nullable BakeKey firstWaiting(Room room, boolean mayStart) {
            for (Map.Entry<BakeKey, Request> entry : this.waiting.entrySet()) {
                Request request = entry.getValue();
                if (request.room == room && request.canGoOn(mayStart)) {
                    return entry.getKey();
                }
            }
            return null;
        }

        /** How many keys of a room wait. */
        private int waitingFor(Room room) {
            int count = 0;
            for (Request request : this.waiting.values()) {
                if (request.room == room) {
                    count++;
                }
            }
            return count;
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

        /**
         * Lets a newer key take the place of the ones that wait. A look that is being laid stays
         * when the newer one is for the same model and must be laid too, as long as somebody asks
         * for the newer one. On another model it could never show.
         */
        private void replaceRequests(BakeKey newest, long frame) {
            boolean isSlow = isSlow(newest);
            Iterator<Map.Entry<BakeKey, Request>> entries = this.waiting.entrySet().iterator();
            while (entries.hasNext()) {
                Map.Entry<BakeKey, Request> entry = entries.next();
                if (isSlow
                        && entry.getValue().progress != Progress.WAITS
                        && entry.getKey().model().equals(newest.model())) {
                    entry.getValue().lastAsked = frame;
                } else if (!entry.getKey().equals(newest)) {
                    entries.remove();
                }
            }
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

        /** The last frame that drew it, as the look of an animal or as an old one. */
        private long lastDrawn;

        /** The last frame in which it was the look of an animal. */
        private long lastAsked;

        /** The last frame in which it was the look of an animal of PRIORITY, or {@link #NEVER}. */
        private long lastPriority;

        /** Whether its slot goes to a PRIORITY key that waits, as soon as nobody draws it. */
        private boolean givesWay;

        private Skin(BakeKey key, Slot slot, Part part) {
            this.key = Objects.requireNonNull(key, "key");
            this.slot = slot;
            this.part = part;
        }
    }

    /** How far the bake of a waiting key is. Only a slow one leaves {@link #WAITS}. */
    private enum Progress {
        WAITS,
        /** It is being laid on another thread. */
        STARTED,
        /** Its pixels are there. */
        LAID
    }

    /** A key that waits for its bake. */
    private static final class Request {
        private final boolean slow;
        private Room room;
        private Progress progress = Progress.WAITS;
        private long lastAsked;

        private Request(Room room, boolean slow) {
            this.room = room;
            this.slow = slow;
        }

        private boolean canGoOn(boolean mayStart) {
            return switch (this.progress) {
                case WAITS -> !this.slow || mayStart;
                case STARTED -> false;
                case LAID -> true;
            };
        }
    }
}
