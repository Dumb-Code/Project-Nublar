package net.dumbcode.projectnublar.client.renderer.bake;

import net.dumbcode.projectnublar.client.renderer.detail.PoseStore;
import org.jetbrains.annotations.Nullable;

/**
 * What one animal remembers of its drawing: the skin that it draws, the skin that it waits for, and
 * its last pose. While a new skin waits, the animal goes on with the old one, so a new colour never
 * flashes.
 *
 * <p>A field of the animal, never a map entry, so it goes away with the animal. Not thread-safe:
 * only the render thread uses an instance.
 */
public final class DrawnSkin {
    /** The {@link #lastDrawnFrame} of an animal that no frame has drawn. */
    public static final long NEVER = Long.MIN_VALUE;

    private final PoseStore pose = new PoseStore();
    private @Nullable BakeKey key;
    private BakeCache.@Nullable Slot slot;
    private @Nullable BakeKey waitingFor;
    private long lastDrawnFrame = NEVER;

    /** Creates the state of an animal that has drawn nothing. */
    public DrawnSkin() {}

    /**
     * Notes that the animal draws a skin in this frame. It no longer waits for that skin; a wait
     * for another skin stays.
     *
     * @param key the key of the skin
     * @param slot the slot that holds it
     * @param frame the number of this frame
     */
    public void draws(BakeKey key, BakeCache.Slot slot, long frame) {
        this.key = key;
        this.slot = slot;
        this.lastDrawnFrame = frame;
        if (key.equals(this.waitingFor)) {
            this.waitingFor = null;
        }
    }

    /**
     * Notes the skin that the animal waits for. The skin that it draws stays.
     *
     * <p>Pass null when the animal draws the skin of its own look and still waits for another one:
     * its look changed back before the bake. {@link #draws} cannot tell this from a skin with no
     * colours that only fills the wait.
     *
     * @param key the key of the skin that is not baked yet, or null to wait for none
     */
    public void waitsFor(@Nullable BakeKey key) {
        this.waitingFor = key;
    }

    /**
     * Returns the slot that the animal drew last, to draw it again while a new skin waits, and
     * notes it as drawn in this frame. The slot counts only while it holds the skin of this animal:
     * after another skin took it, the animal forgets it and must ask for its own skin again.
     *
     * @param cache the cache that gave the slot
     * @param frame the number of this frame
     * @return the slot, or null when the animal has none that it may draw
     */
    public BakeCache.@Nullable Slot drawAgain(BakeCache cache, long frame) {
        if (this.slot == null || this.key == null) {
            return null;
        }
        if (!cache.stamp(this.slot, this.key, frame)) {
            this.slot = null;
            this.key = null;
            return null;
        }
        this.lastDrawnFrame = frame;
        return this.slot;
    }

    /** Returns the key of the skin that the animal draws, or null when it draws none. */
    public @Nullable BakeKey key() {
        return this.key;
    }

    /**
     * Returns the slot that the animal drew last, or null. Ask {@link BakeCache#holds} before you
     * draw it.
     */
    public BakeCache.@Nullable Slot slot() {
        return this.slot;
    }

    /** Returns the key of the skin that the animal waits for, or null when it waits for none. */
    public @Nullable BakeKey waitingFor() {
        return this.waitingFor;
    }

    /** Returns the number of the last frame that drew a baked skin, or {@link #NEVER}. */
    public long lastDrawnFrame() {
        return this.lastDrawnFrame;
    }

    /** Returns the last pose of the animal. */
    public PoseStore pose() {
        return this.pose;
    }
}
