package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gives each dinosaur the texture of its finished skin. The animals of a frame ask for their skins
 * while the frame is prepared, and one job at its end makes at most one of them, so a herd that
 * walks into view never stops the game: its skins come one per frame.
 *
 * <p>A look with patches (piebald, vitiligo, a chimera) or grown layers is laid on another thread,
 * one at a time, and only its upload is a job of the frame.
 *
 * <p>A look that cannot be laid, on either thread, is in the log once and never stops the game. It
 * takes no slot, and nobody asks for it again until its skins are forgotten, as at a reload.
 *
 * <p>After a herd with edited colours left, the textures that the cache no longer needs are freed,
 * at most one per frame ({@link BakeCache#dropUnused}).
 *
 * <p>Render thread only, but for {@link #lookups} and {@link #countLookup}.
 */
public final class SkinBaker {
    private static final Logger LOG = LoggerFactory.getLogger("Project Nublar");

    /** The slots for the looks with no colours that are no whole skin set. */
    private static final int UNCOLOURED_SLOTS = 16;

    private static final int[] NO_TEXELS = {};

    private static final SkinBaker INSTANCE =
            new SkinBaker(
                    new SkinSlots(new SkinSlots.GameTextures()),
                    Util.backgroundExecutor().forName("dinosaurSkin"),
                    Util::getMillis);

    private final SkinSlots slots;
    private final Executor background;
    private final LongSupplier clock;
    private final LayerSources sources = new LayerSources();
    private final AtomicInteger lookups = new AtomicInteger();

    /** What lays each key that waits; it leaves with the last request for the key. */
    private final Map<BakeKey, Supplier<List<LayerCompositor.Source>>> asked = new HashMap<>();

    private final Predicate<BakeKey> isDone = key -> !this.cache.waits(key);

    /** The holes of each skin that a texture shows now. The Edit preview has none here. */
    private final Map<Identifier, SkinHoles> holes = new HashMap<>();

    /** The looks that could not be laid. */
    private final Set<BakeKey> failed = new HashSet<>();

    /** Set to the sizes of the config before the first frame ({@link #sizes}). */
    private BakeCache cache = new BakeCache(1, 1, UNCOLOURED_SLOTS);

    private int size = 1;
    private int priorityCeiling = 1;

    /** The look that another thread lays now, or whose pixels wait for their slot. */
    private @Nullable Laying laying;

    /** The animal of the Edit preview that asked last. */
    private @Nullable DrawnSkin previewed;

    /** The texels of the last skin that this thread laid: a dragged colour bakes in each frame. */
    private int[] texels = NO_TEXELS;

    private int bakesMade;

    /**
     * Creates a baker with no skin.
     *
     * @param slots the textures
     * @param background runs the looks that take too long for one frame
     * @param clock gives the time in milliseconds; it never goes back
     */
    SkinBaker(SkinSlots slots, Executor background, LongSupplier clock) {
        this.slots = slots;
        this.background = background;
        this.clock = clock;
    }

    /** Returns the baker of the running client. */
    public static SkinBaker get() {
        return INSTANCE;
    }

    /** Returns the painted texels of the layer files. */
    public LayerSources sources() {
        return this.sources;
    }

    /**
     * Returns the texture of a finished skin and notes in {@code state} that the animal draws it.
     * For a skin that is not ready it notes the request and returns null, and the animal draws
     * something else in this frame. A skin whose layer files are not read yet cannot be asked for,
     * and neither can one that could not be laid or that gives way to another look: the answer is
     * null, and nothing is noted.
     *
     * <p>In the room PREVIEW a changed skin is ready in the same frame, because it is the job of
     * that frame. A look that is laid on another thread is the exception: until it is ready, the
     * answer is the last skin of this animal, and null when there is none or when that is a
     * stand-in: the stand-in of another look must not stay in view. While a colour is dragged, that
     * is each look that was finished on the way, one after the other.
     *
     * <p>It never touches {@link DrawnSkin#waitsFor}: only the caller knows whether the key is the
     * animal's own look or a stand-in.
     *
     * @param state what the animal remembers
     * @param key the skin
     * @param room the kind of skin
     * @param sources gives the layers of the skin, the base first, when it is baked. For a look
     *     with a patch or a grown layer it runs on another thread, so it reads only immutable data
     *     that the caller collected before, never the animal
     * @return the texture, or null
     */
    public @Nullable Identifier skinOf(
            DrawnSkin state,
            BakeKey key,
            BakeCache.Room room,
            Supplier<List<LayerCompositor.Source>> sources) {
        long frame = FrameCount.now();
        BakeCache.Slot slot = this.cache.bakedSlotOf(key, room, frame);
        if (slot != null) {
            state.draws(key, slot, frame);
            return this.slots.name(slot.index());
        }
        if (this.cache.hasSkin(key, room) || this.failed.contains(key)) {
            return null;
        }
        if (!this.asked.containsKey(key)) {
            if (!this.sources.hasAll(key)) {
                return null;
            }
            this.asked.put(key, sources);
        }
        this.cache.slotOf(key, room, frame);
        if (room != BakeCache.Room.PREVIEW) {
            return null;
        }
        this.previewed = state;
        if (!BakeCache.isSlow(key)) {
            return this.slots.name(this.cache.previewIndex());
        }
        return state.isStandIn() ? null : skinBefore(state, key.model());
    }

    /**
     * Returns whether the skin that an animal drew last must give its place to that of another
     * animal, or to the new one of this animal. It then draws a stand-in as soon as one is ready,
     * and the skin again only until then: each time it does, the place is taken later.
     *
     * @param state what the animal remembers
     */
    public boolean givesWay(DrawnSkin state) {
        BakeKey key = state.key();
        BakeCache.Slot slot = state.slot();
        return key != null && slot != null && this.cache.givesWay(slot, key);
    }

    /**
     * Returns the skin that an animal drew last, to draw it again while its new one is not ready.
     *
     * @param state what the animal remembers
     * @param model the model that the animal draws now
     * @return the texture, or null when another skin has its slot by now, or when it is a skin for
     *     another model
     */
    public @Nullable Identifier skinBefore(DrawnSkin state, Identifier model) {
        BakeKey key = state.key();
        if (key == null || !key.model().equals(model)) {
            return null;
        }
        BakeCache.Slot slot = state.drawAgain(this.cache, FrameCount.now());
        return slot == null ? null : this.slots.name(slot.index());
    }

    /**
     * Makes at most one skin of those that the animals asked for, and frees at most one texture
     * that nobody needs. Call it once per presented frame, after the world and the screen are
     * extracted and before they are drawn.
     */
    public void runJob() {
        Laying laying = this.laying;
        if (laying != null && laying.picture.isDone() && !isWanted(laying)) {
            this.laying = null;
        }
        BakeCache.Job job = this.cache.nextJob(FrameCount.now(), this.laying == null);
        if (job != null) {
            run(job);
        }
        if (!this.asked.isEmpty()) {
            this.asked.keySet().removeIf(this.isDone);
        }
        int unused = this.cache.dropUnused(FrameCount.now(), this.clock.getAsLong());
        if (unused != BakeCache.NO_SLOT) {
            this.slots.free(unused);
            this.holes.remove(this.slots.name(unused));
        }
    }

    /** Notes that a look is laid. False when nobody waits for it now, and when it failed. */
    private boolean isWanted(Laying laying) {
        BakeKey key = laying.job.key();
        if (!this.cache.laid(key, laying.job.room())) {
            return false;
        }
        if (laying.picture.isCompletedExceptionally()) {
            fail(key, laying.picture.exceptionNow());
            return false;
        }
        return true;
    }

    /** Gives a look up, so that its animals go on with what they draw without it. */
    private void fail(BakeKey key, Throwable cause) {
        LOG.error("Cannot make the dinosaur skin {}", key, cause);
        this.failed.add(key);
        this.cache.forget(key::equals);
    }

    private void run(BakeCache.Job job) {
        BakeKey key = job.key();
        Supplier<List<LayerCompositor.Source>> layers = this.asked.get(key);
        if (job.slot() == null) {
            this.laying =
                    new Laying(
                            job,
                            this.previewed,
                            CompletableFuture.supplyAsync(
                                    () -> lay(key, layers.get(), NO_TEXELS), this.background));
            return;
        }
        DrawnSkin preview = this.previewed;
        Picture picture;
        if (BakeCache.isSlow(key)) {
            // Only the look that another thread has laid gets a slot.
            picture = this.laying.picture.join();
            preview = this.laying.preview;
            this.laying = null;
        } else {
            try {
                picture = lay(key, layers.get(), this.texels);
            } catch (RuntimeException e) {
                // One look with a fault must not stop the game.
                fail(key, e);
                return;
            }
            this.texels = picture.argb;
        }
        this.slots.upload(job.slot().index(), picture.argb, picture.width, picture.height);
        // A dragged colour bakes in each frame, for one animal on a screen.
        if (job.room() != BakeCache.Room.PREVIEW) {
            this.holes.put(
                    this.slots.name(job.slot().index()),
                    new SkinHoles(
                            Occupancy.ofClear(picture.argb, picture.width, picture.height)));
        }
        this.bakesMade++;
        if (job.room() == BakeCache.Room.PREVIEW && preview != null) {
            preview.draws(key, job.slot(), FrameCount.now());
            preview.drawsStandIn(false);
        }
    }

    /**
     * Lays the layers of a look. It reads only its arguments, so any thread may call it.
     *
     * @param scratch an array for the texels, used when it has the right size
     */
    private static Picture lay(BakeKey key, List<LayerCompositor.Source> layers, int[] scratch) {
        SparseLayer base = layers.getFirst().main().texels();
        int count = base.width() * base.height();
        int[] argb = scratch.length == count ? scratch : new int[count];
        LayerCompositor.composite(argb, thatFit(key, layers, base));
        return new Picture(argb, base.width(), base.height());
    }

    /** Leaves out a layer of another size: a mixed look can have the layers of two packs. */
    private static List<LayerCompositor.Source> thatFit(
            BakeKey key, List<LayerCompositor.Source> layers, SparseLayer base) {
        List<LayerCompositor.Source> fitting = new ArrayList<>(layers.size());
        for (LayerCompositor.Source layer : layers) {
            if (LayerSources.isOfOneSize(layer.main().texels(), base)
                    && (layer.second() == null
                            || LayerSources.isOfOneSize(layer.second().texels(), base))) {
                fitting.add(layer);
            } else {
                RenderNotices.once(
                        RenderNotices.Reason.LAYER_SIZE, "on " + key.layers().getFirst().texture());
            }
        }
        return fitting;
    }

    /**
     * Sets how many skins are kept. Call it before each frame; a changed number starts with an
     * empty cache.
     *
     * @param size the skins of animals with rolled colours, 1 or more
     * @param priorityCeiling up to how many skins the cache grows for edited animals
     */
    public void sizes(int size, int priorityCeiling) {
        if (size == this.size && priorityCeiling == this.priorityCeiling) {
            return;
        }
        clear();
        this.size = size;
        this.priorityCeiling = priorityCeiling;
        this.cache = this.cache.resized(size, priorityCeiling);
    }

    /**
     * Forgets the skins that match, and every request for them: their animals ask again.
     *
     * @param which which skins to forget
     */
    public void forget(Predicate<BakeKey> which) {
        this.cache.forget(which);
        this.asked.keySet().removeIf(which);
        this.failed.removeIf(which);
    }

    /** Forgets every skin and frees every texture: at a resource reload and when a world closes. */
    public void clear() {
        this.cache.clear();
        this.asked.clear();
        this.failed.clear();
        this.previewed = null;
        this.texels = NO_TEXELS;
        this.slots.clear();
        this.holes.clear();
    }

    /**
     * Returns the holes of the skin that a texture shows now.
     *
     * @param texture the texture that an animal draws
     * @return the holes, or null for a texture that is no finished skin of an animal in the world:
     *     then nobody knows where it is clear
     */
    public @Nullable SkinHoles holesOf(Identifier texture) {
        return this.holes.get(texture);
    }

    /**
     * Returns the key of the skin that a slot texture shows now. For the client tests.
     *
     * @param texture a texture of {@link #skinOf}
     * @return the key, or null when the slot is free or the texture is no slot
     */
    public @Nullable BakeKey keyOf(Identifier texture) {
        int index = this.slots.indexOf(texture);
        return index < 0 ? null : this.cache.keyAt(index);
    }

    /** Returns how many skins were uploaded since the client started. For the client tests. */
    public int bakesMade() {
        return this.bakesMade;
    }

    /** Returns how many skins gave their slot to another one. For the client tests. */
    public int evictions() {
        return this.cache.evictions();
    }

    /**
     * Returns how many times the client looked for a layer file or opened one since it started. A
     * frame does neither. For the client tests. Safe on every thread.
     */
    public int lookups() {
        return this.lookups.get();
    }

    /** Counts one look for a layer file. Safe on every thread. */
    public void countLookup() {
        this.lookups.incrementAndGet();
    }

    /** The texels of a finished skin. */
    private static final class Picture {
        private final int[] argb;
        private final int width;
        private final int height;

        private Picture(int[] argb, int width, int height) {
            this.argb = argb;
            this.width = width;
            this.height = height;
        }
    }

    /**
     * A look that another thread lays.
     *
     * @param job the job that started it
     * @param preview the animal of the Edit preview at that time; only it shows a look that a newer
     *     preview replaced
     * @param picture its texels, when they are there
     */
    private record Laying(
            BakeCache.Job job, @Nullable DrawnSkin preview, CompletableFuture<Picture> picture) {}
}
