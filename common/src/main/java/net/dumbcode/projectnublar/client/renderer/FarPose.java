package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.List;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin.View;
import net.dumbcode.projectnublar.client.renderer.detail.DetailBands;
import net.dumbcode.projectnublar.client.renderer.detail.PoseStore;
import net.dumbcode.projectnublar.client.renderer.detail.SeenDistance;
import net.dumbcode.projectnublar.entity.dinosaur.RenderKeys;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EntityDimensions;
import org.jetbrains.annotations.Nullable;

/**
 * The poses of a far herd, at a lower cost. A far animal takes a new pose from its clips only in
 * some of the frames, by how far away it looks and by its size, and holds its own last pose in the
 * others. Its clips go on in every frame, so a new pose is always the one of its time. Far away the
 * breathing sway stops too.
 *
 * <p>All animals of a model share its bones. So a pose is held as numbers of the animal ({@link
 * PoseStore}), and no object that GeckoLib made for a bone outlives its frame. Nothing here makes
 * an object per animal or frame.
 *
 * <p>The decision is for the render thread only. {@link #pose} may run on another thread ({@link
 * PosedBody}), on one thread at a time for each animal.
 */
final class FarPose {
    /** What the animal of a render state remembers of its poses. */
    static final DataTicket<DrawnSkin> DRAWN =
            DataTicket.create("projectnublar_dinosaur_drawn_skin", DrawnSkin.class);

    /** An animal that looks farther away than this does not sway, in blocks. */
    private static final double SWAY_BLOCKS = 32;

    /** The time in which the sway fades out or in, in ticks (start value). */
    private static final float SWAY_FADE_TICKS = 5;

    /** Stands for another model, to clear a {@link PoseStore}. */
    private static final Object NO_MODEL = new Object();

    private final Clips clips;

    /**
     * Creates the poses of one renderer.
     *
     * @param clips poses the bones as the clips of the animal say
     */
    FarPose(Clips clips) {
        this.clips = clips;
    }

    // The decision, when the render state is extracted.

    /**
     * Decides whether an animal takes a new pose in a frame, and how strongly it sways. A second
     * call in the same frame, as for a shadow, changes nothing.
     *
     * <p>An animal always takes a new pose in its first two frames in view. Two, because GeckoLib
     * starts a new clip at its first frame, and only the next frame can show another time of it:
     * the pose of an animal that lies at rest is the last one of its clip.
     *
     * <p>An animal on a screen or of a carcass has a negative entity id. It takes a new pose at
     * each call and sways, as at a distance of 0. It is never {@link View#BACK}: its owner sets the
     * time of its clips.
     *
     * @param drawn what the animal remembers
     * @param entityId its entity id
     * @param distance the distance between it and the camera, in blocks
     * @param fovDegrees the field of view of the camera, with the zoom of a spyglass
     * @param largestSide the largest side of its body, in blocks ({@link #largestSide})
     * @param age its age in ticks, with the part of the present tick
     * @param frame the number of this frame
     */
    static void decide(
            DrawnSkin drawn,
            int entityId,
            double distance,
            float fovDegrees,
            double largestSide,
            double age,
            long frame) {
        if (entityId < 0) {
            drawn.posesIn(frame, View.GOES_ON, true);
            drawn.seenAt(0, 0, 0);
            drawn.sways(1, age);
            return;
        }
        if (drawn.poseFrame() == frame) {
            return;
        }
        View view = viewOf(drawn, frame);
        boolean wasInView = view == View.GOES_ON;

        double seen = SeenDistance.seen(distance, fovDegrees);
        // A distance from before a gap says nothing about this one.
        double seenBefore = wasInView ? drawn.seenDistance() : Double.NaN;
        double step = DetailBands.stepBlocks(largestSide);
        double gap = RenderKeys.addedGapBlocks();
        int band = DetailBands.band(seen, seenBefore, step, gap, drawn.poseBand());
        int swayBand = DetailBands.band(seen, seenBefore, SWAY_BLOCKS, gap, drawn.swayBand());

        boolean isSecondFrame = drawn.view() != View.GOES_ON || drawn.isFirstPose();
        // An invisible animal has no pass, so a new pose can still be due from a frame before.
        boolean samples =
                !wasInView
                        || isSecondFrame
                        || drawn.samplesPose()
                        || DetailBands.samples(frame, entityId, band);
        float sway = swayBand == 0 ? 1 : 0;
        drawn.sways(wasInView ? faded(drawn, sway, age) : sway, age);
        drawn.seenAt(seen, band, swayBand);
        drawn.posesIn(frame, view, samples);
    }

    private static View viewOf(DrawnSkin drawn, long frame) {
        if (drawn.poseFrame() == DrawnSkin.NEVER) {
            return View.FIRST;
        }
        return drawn.poseFrame() == frame - 1 ? View.GOES_ON : View.BACK;
    }

    /** The strength of the sway on its way to another one, so that the body does not jump. */
    private static float faded(DrawnSkin drawn, float target, double age) {
        float before = drawn.swayStrength();
        float change = Math.max(0, (float) (age - drawn.swayAge()) / SWAY_FADE_TICKS);
        return target > before
                ? Math.min(target, before + change)
                : Math.max(target, before - change);
    }

    /**
     * Returns the largest side of the body of an animal.
     *
     * @param adult the box of an adult of its species
     * @param sizeRatio its size ratio; NaN for an animal that has none yet
     */
    static double largestSide(EntityDimensions adult, double sizeRatio) {
        double side = Math.max(adult.width(), adult.height());
        return Double.isNaN(sizeRatio) ? side : side * sizeRatio;
    }

    // The pose, when the animal is drawn.

    /**
     * Poses the bones of an animal: from its clips, or as in its last pose. An animal with no pose
     * of this model takes a new one.
     *
     * @param pass the pass of the animal in this frame
     * @param bones every bone of the model of the pass, always in one order
     * @param snapshots gives the pose of each bone in this pass
     */
    void pose(
            RenderPassInfo<LivingEntityRenderState> pass,
            List<GeoBone> bones,
            BoneSnapshots snapshots) {
        DrawnSkin drawn = pass.getGeckolibData(DRAWN);
        PoseStore pose = drawn.pose();
        pose.begin(pass.model(), bones.size());
        if (!drawn.samplesPose() && !pose.isEmpty()) {
            hold(pose, bones, snapshots);
            return;
        }
        boolean isFirst = pose.isEmpty();
        // This clears the store: a bone that only an older clip moved goes back to its place.
        pose.begin(NO_MODEL, bones.size());
        pose.begin(pass.model(), bones.size());
        this.clips.pose(pass, snapshots);
        for (int i = 0; i < bones.size(); i++) {
            BoneSnapshot moved = movedOf(bones.get(i), snapshots);
            if (moved != null) {
                pose.store(i, moved);
            }
        }
        drawn.tookPose(isFirst);
    }

    /** The pose that the clips gave a bone in this pass, or null when they did not move it. */
    private static @Nullable BoneSnapshot movedOf(GeoBone bone, BoneSnapshots snapshots) {
        return snapshots instanceof PosedBody body ? body.moved(bone) : bone.frameSnapshot;
    }

    private static void hold(PoseStore pose, List<GeoBone> bones, BoneSnapshots snapshots) {
        for (int i = 0; i < bones.size(); i++) {
            // The store comes first: GeckoLib makes an object for each bone that it is asked for.
            if (pose.has(i)) {
                pose.load(i, snapshots.get(bones.get(i)));
            }
        }
    }

    /** Poses the bones of an animal as its clips say. */
    @FunctionalInterface
    interface Clips {
        /** Writes the pose of this frame into the snapshots of the bones that the clips move. */
        void pose(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots);
    }
}
