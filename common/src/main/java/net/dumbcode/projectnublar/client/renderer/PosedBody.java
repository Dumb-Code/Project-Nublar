package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.mask.BoneMask;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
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
 * So this class makes no new object in a frame while the herd does not grow.
 *
 * <p>A body is its own work, and {@link #progress} hands it from thread to thread. The render
 * thread has it until {@link #start}. After that the first thread that takes the work has it, until
 * the work is done. Then the render thread has it again.
 */
final class PosedBody implements BoneSnapshots, DrawnSkin.PoseWork {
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

    /** Every batch that there is. It grows when a frame needs one and none is released. */
    private static final List<Batch> BATCHES = new ArrayList<>();

    /** The bodies that no thread was asked for yet, or null for none. */
    private static @Nullable Batch filling;

    /** Runs the batches. Only a test sets another one. */
    static Executor executor = Util.backgroundExecutor();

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

    /** The cheek skins, in the order of {@link DrawnBones#cheeks}. */
    private final CheekPose[] cheeks;

    private final PoseStack.Pose root = new PoseStack.Pose();
    private final Quaternionf turn = new Quaternionf();
    private final float[] turned;
    private final ByteBuffer block;

    /**
     * The number of the present submission and the {@link Step} of its work, in one value. So a
     * thread that comes late takes the work of its own submission, or nothing.
     */
    private final AtomicLong progress = new AtomicLong();

    /** The render thread while it waits for this body, else null. */
    private volatile @Nullable Thread waiting;

    private @Nullable Poser poser;
    private @Nullable RenderPassInfo<LivingEntityRenderState> pass;
    private @Nullable BitSet solid;
    private @Nullable DrawnSkin drawn;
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
        this.cheeks = new CheekPose[bones.cheeks().size()];
        for (int i = 0; i < this.cheeks.length; i++) {
            this.cheeks[i] = new CheekPose(bones.cheeks().get(i));
        }
        this.turned = new float[mostPoints];
        this.block = BufferUtils.createByteBuffer(bones.vertices() * EntityVertices.BYTES);
    }

    /**
     * Takes a body for an animal of this frame.
     *
     * @param bones the bones of its model
     * @param pass its pass in this frame. The stack of the pass is where the animal stands now, and
     *     that place is copied
     * @param poser poses the bones
     * @param drawn what the animal remembers of its pose, or null for nothing
     * @param light the packed light of the body
     * @param overlay its packed overlay
     * @param colour its ARGB colour
     */
    static PosedBody of(
            DrawnBones bones,
            RenderPassInfo<LivingEntityRenderState> pass,
            Poser poser,
            @Nullable DrawnSkin drawn,
            int light,
            int overlay,
            int colour) {
        PosedBody body = bones.take();
        body.progress.set(Step.IDLE.of(body.number() + 1));
        SUBMITTED.add(body);
        body.root.set(pass.poseStack().last());
        body.poser = poser;
        body.pass = pass;
        body.solid = null;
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
        if (isStarted()) {
            return;
        }
        long number = number();
        if (this.drawn != null) {
            // A shadow of a shader pack draws the animal a second time in the same frame.
            this.drawn.finishPose();
            this.drawn.posesWith(this, number);
        }
        this.progress.set(Step.READY.of(number));
        if (filling == null) {
            filling = Batch.take();
        }
        filling.add(this, number);
        if (filling.isFull()) {
            sendBatch();
        }
    }

    /** Whether {@link #start} came already in the present submission. */
    boolean isStarted() {
        return !isAt(Step.IDLE, number());
    }

    /** Returns the number of the present submission: each one has a higher number. */
    private long number() {
        return Step.numberIn(this.progress.get());
    }

    private boolean isAt(Step step, long number) {
        return this.progress.get() == step.of(number);
    }

    private static void sendBatch() {
        Batch batch = filling;
        if (batch != null) {
            filling = null;
            executor.execute(batch);
        }
    }

    /**
     * Does the work of a submission. Does nothing when another thread has that work or did it, and
     * when the body serves a later submission. Any thread.
     */
    private void workIfReady(long number) {
        if (!this.progress.compareAndSet(Step.READY.of(number), Step.RUNNING.of(number))) {
            return;
        }
        try {
            poseAndWrite();
        } finally {
            this.progress.set(Step.DONE.of(number));
            LockSupport.unpark(this.waiting);
        }
    }

    @Override
    public void finishPose(long number) {
        if (isAt(Step.READY, number) || isAt(Step.RUNNING, number)) {
            sendBatch();
            workIfReady(number);
            waitWhileRunning(number);
        }
    }

    private void waitWhileRunning(long number) {
        // Set before the look at the step: a thread that ends after that look sees who waits.
        this.waiting = Thread.currentThread();
        boolean isInterrupted = false;
        while (isAt(Step.RUNNING, number)) {
            LockSupport.park(this);
            // An interrupted thread does not park, and the pose has to end all the same.
            isInterrupted |= Thread.interrupted();
        }
        this.waiting = null;
        if (isInterrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private static void endFrame() {
        // One that was never drawn may still be at work, and a batch may still be filling.
        for (int i = 0; i < SUBMITTED.size(); i++) {
            PosedBody body = SUBMITTED.get(i);
            body.finishPose(body.number());
        }
        for (int i = 0; i < SUBMITTED.size(); i++) {
            SUBMITTED.get(i).giveBack();
        }
        SUBMITTED.clear();
    }

    private void giveBack() {
        if (this.drawn != null) {
            this.drawn.forgetPoseWork();
        }
        this.poser = null;
        this.pass = null;
        this.solid = null;
        this.drawn = null;
        this.bones.giveBack(this);
    }

    /**
     * Poses the bones of an animal. One object does it for all animals of a model: a new one for
     * each animal would be garbage in each frame.
     */
    @FunctionalInterface
    interface Poser {
        /**
         * Poses the bones of one animal, on any thread and for many animals at once. It may read
         * the render state and change what the animal remembers of its pose, and nothing else.
         *
         * @param pass the pass of the animal in this frame
         * @param snapshots gives the pose of each bone to change
         */
        void pose(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots);
    }

    /** How far the work of a submission is. */
    private enum Step {
        /** The render state of the animal can still change. */
        IDLE(0),

        /** The first thread that takes the work does it. */
        READY(1),

        /** One thread does the work. */
        RUNNING(2),

        /** The body can be drawn, until the frame ends. */
        DONE(3);

        /** So many low bits of {@link #progress} hold the step. */
        private static final int BITS = 2;

        private final long code;

        Step(long code) {
            this.code = code;
        }

        /** Returns the {@link #progress} of a submission that is at this step. */
        private long of(long number) {
            return number << BITS | this.code;
        }

        private static long numberIn(long progress) {
            return progress >>> BITS;
        }
    }

    /**
     * The bodies that go to a thread together, each with the number of its submission.
     *
     * <p>A batch that was sent belongs to its run until that run ends. The render thread can do all
     * the work itself before the run begins, so the end of a frame frees the bodies and never a
     * batch.
     */
    private static final class Batch implements Runnable {
        private final PosedBody[] bodies = new PosedBody[BATCH];
        private final long[] numbers = new long[BATCH];
        private int count;

        /** Whether the render thread may fill the batch. It hands over all that a run wrote. */
        private volatile boolean isReleased;

        /** Returns an empty batch, for one run. Render thread only. */
        private static Batch take() {
            for (int i = 0; i < BATCHES.size(); i++) {
                Batch batch = BATCHES.get(i);
                if (batch.isReleased) {
                    batch.isReleased = false;
                    return batch;
                }
            }
            Batch batch = new Batch();
            BATCHES.add(batch);
            return batch;
        }

        private void add(PosedBody body, long number) {
            this.bodies[this.count] = body;
            this.numbers[this.count] = number;
            this.count++;
        }

        private boolean isFull() {
            return this.count == BATCH;
        }

        @Override
        public void run() {
            try {
                for (int i = 0; i < this.count; i++) {
                    this.bodies[i].workIfReady(this.numbers[i]);
                }
            } finally {
                // A body holds its model, which a resource reload replaces.
                Arrays.fill(this.bodies, null);
                this.count = 0;
                this.isReleased = true;
            }
        }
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
        boolean isPosed = false;
        try {
            pose();
            if (this.writesBlock) {
                write();
            }
            isPosed = true;
        } catch (RuntimeException fault) {
            // As GeckoLib does: the game goes on without this animal.
            Constants.LOG.error("Cannot pose an animal", fault);
        } finally {
            // An error is not caught: the game stops with it, on whichever thread it comes.
            if (!isPosed) {
                Arrays.fill(this.isDrawn, false);
                for (CheekPose cheek : this.cheeks) {
                    cheek.clear();
                }
                this.written = 0;
            }
        }
    }

    private void pose() {
        Arrays.fill(this.isMoved, false);
        this.poser.pose(this.pass, this);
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
        poseCheeks();
    }

    private void poseCheeks() {
        for (int i = 0; i < this.cheeks.length; i++) {
            CheekSkin skin = this.bones.cheeks().get(i);
            if (this.isDrawn[skin.cheek()]) {
                this.cheeks[i].pose(this.places[skin.skull()], this.places[skin.jaw()]);
            } else {
                this.cheeks[i].clear();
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
        for (CheekPose cheek : this.cheeks) {
            this.written +=
                    cheek.put(
                            start + (long) this.written * EntityVertices.BYTES,
                            this.light,
                            this.overlay,
                            abgr);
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
        start();
        finishPose(number());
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
        for (int i = 0; i < this.cheeks.length; i++) {
            String cheek = this.bones.all().get(this.bones.cheeks().get(i).cheek()).name();
            if (mask == null || mask.draws(cheek)) {
                this.cheeks[i].write(buffer, light, overlay, colour);
            }
        }
    }
}
