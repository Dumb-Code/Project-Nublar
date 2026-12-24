package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.client.renderer.detail.PoseStore;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * What one animal remembers of its drawing: the look that it wants, the skin that it draws, the
 * skin that it waits for, and its last pose. While a new skin waits, the animal goes on with the
 * old one, so a new colour never flashes.
 *
 * <p>A field of the animal, never a map entry, so it goes away with the animal. Not thread-safe:
 * only the render thread uses an instance.
 */
public final class DrawnSkin {
    /** The {@link #lastDrawnFrame} of an animal that no frame has drawn. */
    public static final long NEVER = Long.MIN_VALUE;

    private static final Object[] NO_STAMPS = {};

    private final PoseStore pose = new PoseStore();
    private BakeCache.@Nullable Room screenRoom;

    private @Nullable Look look;

    /** The values that {@link #look} was made from. */
    private @Nullable Object[] stamps = NO_STAMPS;

    private @Nullable BakeKey key;
    private BakeCache.@Nullable Slot slot;
    private boolean isStandIn;
    private @Nullable BakeKey waitingFor;
    private long lastDrawnFrame = NEVER;

    /** The answer of the frame {@link #textureFrame}. */
    private @Nullable Identifier texture;

    private long textureFrame = NEVER;

    /** Creates the state of an animal of the world that has drawn nothing. */
    public DrawnSkin() {}

    /**
     * One skin that an animal can ask the {@link SkinBaker} for.
     *
     * @param key what the skin shows
     * @param room the kind of skin
     * @param sources gives its layers when it is baked
     */
    public record Request(
            BakeKey key, BakeCache.Room room, Supplier<List<LayerCompositor.Source>> sources) {
        /** Checks that every part is there. */
        public Request {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(room, "room");
            Objects.requireNonNull(sources, "sources");
        }
    }

    /**
     * The look of an animal: its own skin, and what it draws while that one is not ready.
     *
     * @param own the skin of the animal
     * @param standIns skins with no colours, the one that is most like the animal first; copied
     * @param baseFile the base layer file of its skin set, for the time before the first bake
     */
    public record Look(Request own, List<Request> standIns, Identifier baseFile) {
        /** Copies the stand-ins and checks that every part is there. */
        public Look {
            Objects.requireNonNull(own, "own");
            standIns = List.copyOf(standIns);
            Objects.requireNonNull(baseFile, "baseFile");
        }

        /** Returns the model that the files of the look are painted for. */
        public Identifier model() {
            return this.own.key().model();
        }
    }

    /**
     * Makes this the state of an animal on a screen. Its own skin then goes into the room of that
     * screen, whatever its colours are.
     *
     * @param room {@link BakeCache.Room#PREVIEW} for the Edit preview, {@link
     *     BakeCache.Room#PRIORITY} for any other animal on a screen
     */
    public void showInScreen(BakeCache.Room room) {
        this.screenRoom = Objects.requireNonNull(room, "room");
        this.textureFrame = NEVER;
    }

    /** Returns the room of {@link #showInScreen}, or null for an animal of the world. */
    public BakeCache.@Nullable Room screenRoom() {
        return this.screenRoom;
    }

    /**
     * Returns the look that was made from some values. Makes no object, so the renderer asks in
     * each frame. A value that is equal to the one before counts as the same value.
     *
     * @param madeFrom the values now, always in one order; not kept
     * @return the look of the last {@link #keep}, or null when a value is another one since then
     */
    public @Nullable Look lookOf(@Nullable Object[] madeFrom) {
        if (this.stamps.length != madeFrom.length) {
            return null;
        }
        for (int i = 0; i < madeFrom.length; i++) {
            if (this.stamps[i] != madeFrom[i]) {
                if (!Objects.equals(this.stamps[i], madeFrom[i])) {
                    return null;
                }
                // The next frame then needs no deep compare.
                this.stamps[i] = madeFrom[i];
            }
        }
        return this.look;
    }

    /**
     * Keeps a new look. The skin that the animal draws stays until the new one is ready.
     *
     * @param look the look
     * @param madeFrom the values that it was made from, for {@link #lookOf}; copied
     */
    public void keep(Look look, @Nullable Object[] madeFrom) {
        this.look = Objects.requireNonNull(look, "look");
        this.stamps = madeFrom.clone();
        this.textureFrame = NEVER;
    }

    /**
     * Returns the texture that the animal draws in a frame when it was asked for in that frame
     * already: a second view of the animal needs no second search.
     *
     * @param frame the number of this frame
     * @return the texture of {@link #drewIn}, or null in another frame or after a new look
     */
    public @Nullable Identifier textureOf(long frame) {
        return this.textureFrame == frame ? this.texture : null;
    }

    /**
     * Notes the texture that the animal draws in a frame, a baked skin or a layer file.
     *
     * @param texture the texture
     * @param frame the number of this frame
     */
    public void drewIn(Identifier texture, long frame) {
        this.texture = texture;
        this.textureFrame = frame;
    }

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

    /**
     * Notes whether the skin that the animal draws only fills the wait for its own one.
     *
     * @param isStandIn true for one of {@link Look#standIns}, false for a skin of its own
     */
    public void drawsStandIn(boolean isStandIn) {
        this.isStandIn = isStandIn;
    }

    /**
     * Returns whether the skin that the animal draws is a stand-in. After a change of the look a
     * skin of its own stays in view until the new one is ready; a stand-in does not.
     */
    public boolean isStandIn() {
        return this.isStandIn;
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
