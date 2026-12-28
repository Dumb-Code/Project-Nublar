package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import com.google.common.util.concurrent.Futures;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.mask.BoneMask;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

/**
 * One animal in one frame: the place of each bone, and the vertices of its body. Other threads work
 * them out between the submit and the draw, so that a herd does not hold up the render thread. The
 * numbers are those of {@link MaskedPass}'s own walk through the bones, to the last bit. Only the
 * sides of solid boxes that point away from the camera are not there ({@link #hideSides}): about
 * two of five.
 *
 * <p>GeckoLib keeps the pose of the present animal in the bones, which all animals of a model
 * share. This class keeps it for itself and never writes to a bone. So GeckoLib's listeners for the
 * place of a bone do not hear of it.
 *
 * <p>The order of a frame, all on the render thread: {@link #of}, then {@link #start} when nothing
 * changes the render state any more, then the draws. A draw waits for its own animal only, and does
 * the work itself when no thread has begun it. So a busy or a small computer is never slower than
 * with one thread. At the end of the frame every work is over, and the bodies serve the next frame.
 *
 * <p>Between {@link #start} and the first draw the object belongs to the thread that does the work;
 * {@link #work} hands it over in both directions.
 */
final class PosedBody implements BoneSnapshots {
    /** So many animals go to a thread at once: to wake one costs as much time as a few bones. */
    private static final int BATCH = 6;

    private static final float PIXELS = 16;

    /**
     * So much farther than its reach an animal must be from the camera before its hidden sides are
     * left out, in blocks: a box right before the eyes is cut open by the near plane of the view.
     */
    private static final float CLEAR_OF_EYES = 2;

    /** The bodies of this frame. */
    private static final List<PosedBody> SUBMITTED = new ArrayList<>();

    /** The works that no thread was asked for yet. */
    private static final List<FutureTask<?>> BATCHED = new ArrayList<>(BATCH);

    /** Whether the last body went into its buffer as one block. A shader pack takes none. */
    private static boolean takesBlocks = true;

    static {
        FrameCount.atEnd(PosedBody::endFrame);
    }

    private final DrawnBones bones;

    // For each bone: its pose, whether the pose is one of this frame, and where it draws.
    private final List<Optional<BoneSnapshot>> snapshots;
    private final boolean[] isMoved;
    private final PoseStack.Pose[] places;
    private final boolean[] isDrawn;
    private final boolean[] isClosed;

    private final PoseStack.Pose root = new PoseStack.Pose();
    private final Quaternionf turn = new Quaternionf();
    private final float[] turned;
    private final ByteBuffer block;

    private @Nullable Consumer<BoneSnapshots> poser;
    private @Nullable BitSet solid;
    private @Nullable DrawnSkin drawn;
    private @Nullable FutureTask<?> work;
    private int light;
    private int overlay;
    private int colour;
    private boolean writesBlock;

    /** The vertices in {@link #block}. */
    private int written;

    /** Creates a body with no animal; {@link DrawnBones#take} does it. */
    PosedBody(DrawnBones bones) {
        this.bones = bones;
        int count = bones.all().size();
        this.snapshots = new ArrayList<>(count);
        this.places = new PoseStack.Pose[count];
        int mostPoints = 0;
        for (int i = 0; i < count; i++) {
            this.snapshots.add(Optional.of(BoneSnapshot.create(bones.all().get(i))));
            this.places[i] = new PoseStack.Pose();
            mostPoints = Math.max(mostPoints, bones.meshOf(i).pointNumbers());
        }
        this.isMoved = new boolean[count];
        this.isDrawn = new boolean[count];
        this.isClosed = new boolean[count];
        this.turned = new float[mostPoints];
        this.block = BufferUtils.createByteBuffer(bones.vertices() * EntityVertices.BYTES);
    }

    /**
     * Takes a body for an animal of this frame.
     *
     * @param bones the bones of its model
     * @param root where the animal stands; copied
     * @param poser poses the bones. It runs on another thread: it may read the render state and
     *     change what the animal remembers of its pose, and nothing else
     * @param drawn what the animal remembers of its pose, or null for nothing
     * @param light the packed light of the body
     * @param overlay its packed overlay
     * @param colour its ARGB colour
     */
    static PosedBody of(
            DrawnBones bones,
            PoseStack.Pose root,
            Consumer<BoneSnapshots> poser,
            @Nullable DrawnSkin drawn,
            int light,
            int overlay,
            int colour) {
        PosedBody body = bones.take();
        SUBMITTED.add(body);
        body.root.set(root);
        body.poser = poser;
        body.drawn = drawn;
        body.light = light;
        body.overlay = overlay;
        body.colour = colour;
        body.writesBlock = takesBlocks;
        return body;
    }

    /**
     * Whether an animal stands in the world, with the camera at the origin and well outside of its
     * body. An animal that something draws on a screen has another place there than in the world.
     *
     * @param place where it is drawn
     * @param distanceSq the square of its distance to the camera in the world
     * @param reach how far its body reaches from its position, in blocks
     */
    static boolean isSeenFromOutside(Matrix4f place, double distanceSq, float reach) {
        double distance = Math.sqrt(distanceSq);
        double drawnAt =
                Math.sqrt(
                        place.m30() * place.m30()
                                + place.m31() * place.m31()
                                + place.m32() * place.m32());
        return Math.abs(drawnAt - distance) < 1 && distance > reach + CLEAR_OF_EYES;
    }

    /**
     * Leaves out the sides of the body that point away from the camera. A mask still draws all
     * sides. Call it before {@link #start}, and only when {@link #isSeenFromOutside}.
     *
     * @param solid the sides that nobody sees from behind ({@link DrawnBones#solidSides})
     */
    void hideSides(BitSet solid) {
        this.solid = solid;
    }

    /**
     * Lets the work begin. From here on nobody may change the render state of the animal. Does
     * nothing when a draw needed the body before this call: its work is done then, and stays.
     */
    void start() {
        if (this.work != null) {
            return;
        }
        if (this.drawn != null) {
            // A shadow of a shader pack draws the animal a second time in the same frame.
            FutureTask<?> before = this.drawn.poseWork();
            if (before != null) {
                finish(before);
            }
        }
        this.work = new FutureTask<>(this::poseAndWrite, null);
        if (this.drawn != null) {
            this.drawn.posesWith(this.work);
        }
        BATCHED.add(this.work);
        if (BATCHED.size() == BATCH) {
            sendBatch();
        }
    }

    private static void sendBatch() {
        if (!BATCHED.isEmpty()) {
            List<FutureTask<?>> batch = List.copyOf(BATCHED);
            BATCHED.clear();
            Util.backgroundExecutor().execute(() -> batch.forEach(FutureTask::run));
        }
    }

    /** Waits for a work, or does it here when no thread has begun it. */
    private static void finish(FutureTask<?> work) {
        if (!work.isDone()) {
            sendBatch();
            // It does nothing when another thread has the work.
            work.run();
        }
        Futures.getUnchecked(work);
    }

    private void finish() {
        if (this.work == null) {
            start();
        }
        finish(this.work);
    }

    private static void endFrame() {
        for (int i = 0; i < SUBMITTED.size(); i++) {
            PosedBody body = SUBMITTED.get(i);
            // One that was never drawn may still be at work.
            body.finish();
            body.poser = null;
            body.solid = null;
            body.drawn = null;
            body.work = null;
            body.bones.giveBack(body);
        }
        SUBMITTED.clear();
    }

    /**
     * The animal that a renderer submits now. A layer can submit an animal through the same
     * renderer inside of another submit, as a layer of the client tests does. Each submit then has
     * a body of its own, because each one draws somewhere else. Render thread only.
     */
    static final class Submitted {
        private @Nullable PosedBody body;

        /** Creates the state of a renderer that submits nothing. */
        Submitted() {}

        /** Returns the body of the present submit, or null while it has none. */
        @Nullable
        PosedBody body() {
            return this.body;
        }

        /** Sets the body of the present submit. */
        void use(PosedBody body) {
            this.body = body;
        }

        /**
         * Begins a submit, which has no body yet.
         *
         * @return the body of the submit around it, or null, for {@link #end}
         */
        @Nullable
        PosedBody begin() {
            PosedBody around = this.body;
            this.body = null;
            return around;
        }

        /**
         * Ends the present submit: its body starts to work, and the submit around it goes on.
         *
         * @param around what {@link #begin} of the present submit returned
         */
        void end(@Nullable PosedBody around) {
            PosedBody own = this.body;
            this.body = around;
            if (own != null) {
                own.start();
            }
        }
    }

    // The work, on any thread.

    private void poseAndWrite() {
        this.written = 0;
        try {
            pose();
            if (this.writesBlock) {
                write();
            }
        } catch (RuntimeException fault) {
            // As GeckoLib does: the game goes on without this animal.
            Constants.LOG.error("Cannot pose an animal", fault);
            Arrays.fill(this.isDrawn, false);
            this.written = 0;
        }
    }

    private void pose() {
        Arrays.fill(this.isMoved, false);
        this.poser.accept(this);
        for (int bone = 0; bone < this.places.length; bone++) {
            int parent = this.bones.parentOf(bone);
            boolean isBelowClosed = parent != DrawnBones.NONE && this.isClosed[parent];
            BoneSnapshot moved = this.isMoved[bone] ? this.snapshots.get(bone).get() : null;
            this.isClosed[bone] = isBelowClosed || moved != null && moved.areChildrenHidden();
            this.isDrawn[bone] = !isBelowClosed && (moved == null || !moved.isHidden());
            if (!isBelowClosed) {
                PoseStack.Pose place = this.places[bone];
                place.set(parent == DrawnBones.NONE ? this.root : this.places[parent]);
                place(place, this.bones.all().get(bone), moved);
            }
        }
    }

    /** GeckoLib's {@code RenderUtil.prepMatrixForBone}, with a pose that is not in the bone. */
    private void place(PoseStack.Pose place, GeoBone bone, @Nullable BoneSnapshot moved) {
        float turnX = bone.baseRotX();
        float turnY = bone.baseRotY();
        float turnZ = bone.baseRotZ();
        if (moved != null) {
            if (moved.hasTranslation()) {
                place.translate(
                        -moved.getTranslateX() / PIXELS,
                        moved.getTranslateY() / PIXELS,
                        moved.getTranslateZ() / PIXELS);
            }
            turnX += moved.getRotX();
            turnY += moved.getRotY();
            turnZ += moved.getRotZ();
        }
        float pivotX = bone.pivotX() / PIXELS;
        float pivotY = bone.pivotY() / PIXELS;
        float pivotZ = bone.pivotZ() / PIXELS;
        place.translate(pivotX, pivotY, pivotZ);
        rotate(place, turnX, turnY, turnZ);
        if (moved != null && moved.hasScale()) {
            place.scale(moved.getScaleX(), moved.getScaleY(), moved.getScaleZ());
        }
        place.translate(-pivotX, -pivotY, -pivotZ);
    }

    /** GeckoLib's {@code RenderUtil.optionalRotateZYX}, with no new object. */
    private void rotate(PoseStack.Pose place, float x, float y, float z) {
        if (x == 0 && y == 0 && z == 0) {
            return;
        }
        if (x == 0 && y == 0) {
            this.turn.rotationZ(z);
        } else if (x == 0 && z == 0) {
            this.turn.rotationY(y);
        } else if (y == 0 && z == 0) {
            this.turn.rotationX(x);
        } else {
            this.turn.rotationZYX(z, y, x);
        }
        place.rotate(this.turn);
    }

    private void write() {
        long start = MemoryUtil.memAddress0(this.block);
        int abgr = ARGB.toABGR(this.colour);
        for (int bone = 0; bone < this.places.length; bone++) {
            if (this.isDrawn[bone]) {
                this.written +=
                        this.bones
                                .meshOf(bone)
                                .put(
                                        this.places[bone],
                                        start + (long) this.written * EntityVertices.BYTES,
                                        this.light,
                                        this.overlay,
                                        abgr,
                                        this.turned,
                                        this.solid,
                                        this.bones.firstFaceOf(bone));
            }
        }
    }

    // The poses, for the poser.

    /** Returns the pose of a bone: the one of this frame, or the rest pose to change. */
    @Override
    public Optional<BoneSnapshot> get(String bone) {
        int place = this.bones.placeOf(bone);
        if (place == DrawnBones.NONE) {
            return Optional.empty();
        }
        Optional<BoneSnapshot> snapshot = this.snapshots.get(place);
        if (!this.isMoved[place]) {
            this.isMoved[place] = true;
            snapshot.get()
                    .setScale(1, 1, 1)
                    .setTranslation(0, 0, 0)
                    .setRotation(0, 0, 0)
                    .skipRender(false)
                    .skipChildrenRender(false);
        }
        return snapshot;
    }

    @Override
    public BoneSnapshot get(GeoBone bone) {
        return get(bone.name()).orElseThrow();
    }

    /** Returns the pose that a bone has in this frame, or null while nothing moved it. */
    @Nullable
    BoneSnapshot moved(GeoBone bone) {
        int place = this.bones.placeOf(bone.name());
        return this.isMoved[place] ? this.snapshots.get(place).get() : null;
    }

    // The draws.

    /**
     * Draws the bones that a mask shows, or with null the whole body.
     *
     * @param buffer takes the vertices
     * @param light the packed light of this draw
     * @param overlay its packed overlay
     * @param colour its ARGB colour
     */
    void draw(@Nullable BoneMask mask, VertexConsumer buffer, int light, int overlay, int colour) {
        finish();
        boolean isBody =
                mask == null
                        && light == this.light
                        && overlay == this.overlay
                        && colour == this.colour;
        if (isBody && this.bones.vertices() > 0) {
            takesBlocks = EntityVertices.canWrite(buffer, this.bones.vertices());
        }
        if (isBody && takesBlocks && this.written > 0) {
            long to = EntityVertices.begin((BufferBuilder) buffer, this.written);
            MemoryUtil.memCopy(
                    MemoryUtil.memAddress0(this.block),
                    to,
                    (long) this.written * EntityVertices.BYTES);
            return;
        }
        for (int bone = 0; bone < this.places.length; bone++) {
            if (this.isDrawn[bone]
                    && (mask == null || mask.draws(this.bones.all().get(bone).name()))) {
                this.bones.meshOf(bone).write(this.places[bone], buffer, light, overlay, colour);
            }
        }
    }
}
