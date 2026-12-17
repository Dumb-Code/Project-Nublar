package net.dumbcode.projectnublar.client.machine;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import net.dumbcode.projectnublar.client.sequencer.screens.MeterLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A glass rectangle in texture pixels on one named bone. The renderer shares the baked mapping
 * across machines until the model changes. Only the bone pose varies per draw. Render thread only.
 */
public final class ScreenLayer {
    private final String boneName;
    private final Box glass;
    private final Matrix4f pixels = new Matrix4f();
    private final Vector3f normal = new Vector3f();
    private @Nullable BakedGeoModel model;
    private @Nullable GeoBone bone;
    private boolean found;

    /** Describes the glass by its top left texture pixel and size, excluding any frame. */
    public ScreenLayer(String boneName, Box glass) {
        this.boneName = Objects.requireNonNull(boneName);
        this.glass = Objects.requireNonNull(glass);
    }

    /** Returns whether exactly one face of the bone contains the glass in this model. */
    public boolean resolve(BakedGeoModel model) {
        if (this.model == model) {
            return this.found;
        }
        this.model = model;
        this.found = false;
        this.bone = model.boneLookup().get().get(this.boneName);
        if (!(this.bone instanceof CuboidGeoBone cuboid)) {
            return false;
        }
        for (GeoCube candidate : cuboid.cubes) {
            for (GeoQuad quad : candidate.quads()) {
                if (quad == null
                        || !mapPixels(
                                quad,
                                model.properties().textureWidth(),
                                model.properties().textureHeight())) {
                    continue;
                }
                if (this.found) {
                    this.found = false;
                    return false;
                }
                bakeRotation(candidate, quad);
                this.found = true;
            }
        }
        return this.found;
    }

    // GeoCube.rotate creates a quaternion. Cache this fixed part of the pose at model load.
    private void bakeRotation(GeoCube cube, GeoQuad quad) {
        PoseStack local = new PoseStack();
        cube.translateToPivotPoint(local);
        cube.rotate(local);
        cube.translateAwayFromPivotPoint(local);
        this.pixels.mulLocal(local.last().pose());
        local.last().transformNormal(quad.normalX(), quad.normalY(), quad.normalZ(), this.normal);
    }

    // Choose axes by UV, including on flipped faces. The glass can be inset in a larger quad.
    private boolean mapPixels(GeoQuad quad, int textureWidth, int textureHeight) {
        GeoVertex[] corners = quad.vertices();
        GeoVertex topLeft = corners[0];
        GeoVertex topRight = corners[0];
        GeoVertex bottomLeft = corners[0];
        for (GeoVertex vertex : corners) {
            if (vertex.texU() <= topLeft.texU() && vertex.texV() <= topLeft.texV()) {
                topLeft = vertex;
            }
            if (vertex.texU() >= topRight.texU() && vertex.texV() <= topRight.texV()) {
                topRight = vertex;
            }
            if (vertex.texU() <= bottomLeft.texU() && vertex.texV() >= bottomLeft.texV()) {
                bottomLeft = vertex;
            }
        }
        float left = topLeft.texU() * textureWidth;
        float top = topLeft.texV() * textureHeight;
        float right = topRight.texU() * textureWidth;
        float bottom = bottomLeft.texV() * textureHeight;
        if (left > this.glass.u
                || top > this.glass.v
                || right < this.glass.u + this.glass.width
                || bottom < this.glass.v + this.glass.height) {
            return false;
        }
        float across = right - left;
        float down = bottom - top;
        this.pixels.set(
                (topRight.posX() - topLeft.posX()) / across,
                (topRight.posY() - topLeft.posY()) / across,
                (topRight.posZ() - topLeft.posZ()) / across,
                0,
                (bottomLeft.posX() - topLeft.posX()) / down,
                (bottomLeft.posY() - topLeft.posY()) / down,
                (bottomLeft.posZ() - topLeft.posZ()) / down,
                0,
                quad.normalX(),
                quad.normalY(),
                quad.normalZ(),
                0,
                topLeft.posX(),
                topLeft.posY(),
                topLeft.posZ(),
                1);
        this.pixels.translate(this.glass.u - left, this.glass.v - top, 0);
        return true;
    }

    boolean pose(PoseStack stack) {
        GeoBone owner = Objects.requireNonNull(this.bone);
        if (owner.frameSnapshot != null && owner.frameSnapshot.isHidden()
                || !poseParents(stack, owner)) {
            return false;
        }
        stack.last().pose().mul(this.pixels);
        return true;
    }

    private static boolean poseParents(PoseStack stack, GeoBone bone) {
        GeoBone parent = bone.parent();
        if (parent != null) {
            if (parent.frameSnapshot != null && parent.frameSnapshot.areChildrenHidden()
                    || !poseParents(stack, parent)) {
                return false;
            }
        }
        RenderUtil.prepMatrixForBone(stack, bone);
        return true;
    }

    static double squeeze(double point, int size, double share) {
        double centre = size / 2.0;
        return centre + (point - centre) * (1 + (size - 1) * share) / size;
    }

    void squeezePicture(PoseStack poses, ScreenState state) {
        float left = (float) squeeze(0, this.glass.width, state.width());
        float top = (float) squeeze(0, this.glass.height, state.height());
        poses.last()
                .pose()
                .translate(left, top, 0)
                .scale(1 - 2 * left / this.glass.width, 1 - 2 * top / this.glass.height, 1);
    }

    /** The direction of increasing progress on the glass. */
    public enum Axis {
        RIGHT,
        UP
    }

    /** The machine's colour choices for a meter, counted from the end where it starts filling. */
    public interface Inks {
        /** Returns the fill ink at this pixel. */
        int fill(int pixel);

        /** Returns the background ink at this pixel, or zero for a separately drawn track. */
        int track(int pixel);

        /** Returns the travelling light's ink. */
        int shine();
    }

    /**
     * A rectangle measured in texture pixels from the top left of a texture or glass.
     *
     * @param u left edge
     * @param v top edge
     * @param width horizontal span
     * @param height vertical span
     */
    public record Box(int u, int v, int width, int height) {}

    /**
     * A fixed meter on the glass.
     *
     * @param axis fill direction
     * @param box the meter bounds relative to the glass
     * @param index meter in the view state
     * @param inks the machine's fill, track and light colours
     */
    public record Meter(Axis axis, Box box, int index, Inks inks) {
        private int length() {
            return this.axis == Axis.UP ? this.box.height : this.box.width;
        }
    }

    /**
     * One machine's reusable drawing callbacks for a glass. Vanilla captures the posed matrix at
     * submission, so a deferred draw retains no pass, stack or world. Render thread only.
     */
    public abstract static class Picture {
        // Like StatusDisplay, leave a hundredth of a pixel between passes. Local Z is the
        // face normal in blocks, while the two pixel axes are already scaled by mapPixels.
        private static final float LAYER_STEP = 0.01f / 16;

        private final ScreenLayer layer;
        private final ScreenState state;
        private final Runnable applyPose = this::applyPose;
        private final SubmitNodeCollector.CustomGeometryRenderer cover = this::cover;
        private final SubmitNodeCollector.CustomGeometryRenderer line = this::line;
        private final Vector3f vertex = new Vector3f();
        private @Nullable PoseStack stack;
        private boolean visible;
        private int lineColour;
        private float brightness = 1;

        /** Binds one machine's picture to a shared glass mapping. */
        protected Picture(ScreenLayer layer, ScreenState state) {
            this.layer = Objects.requireNonNull(layer);
            this.state = Objects.requireNonNull(state);
        }

        /**
         * Submits the cover, the squeezed picture and its bright line after the glow. The supplied
         * brightness is the machine's pulse including the dot fade. The picture and the line also
         * take the face shade of the glass, as the glow mask and the idle block model do.
         *
         * <p>Calls {@link #paint} only for a visible picture larger than a line.
         */
        public final void submit(
                RenderPassInfo<?> pass,
                SubmitNodeCollector tasks,
                int order,
                double brightness,
                int lineColour) {
            if (!this.layer.resolve(pass.model())) {
                return;
            }
            PoseStack poses = pass.poseStack();
            poses.pushPose();
            try {
                if (!place(pass, brightness)) {
                    return;
                }
                this.lineColour = lineColour;
                if (this.state.height() < 1 || this.state.width() < 1) {
                    advanceLayer(poses);
                    tasks.order(order)
                            .submitCustomGeometry(poses, RenderTypes.textBackground(), this.cover);
                    this.layer.squeezePicture(poses, this.state);
                }
                if (this.state.height() > 0) {
                    advanceLayer(poses);
                    paint(poses, tasks, order + 1);
                }
                if (this.state.height() < 1 && brightness > 0) {
                    advanceLayer(poses);
                    tasks.order(order + 4)
                            .submitCustomGeometry(poses, RenderTypes.textBackground(), this.line);
                }
            } finally {
                poses.popPose();
            }
        }

        /**
         * Submits the picture at its full size, also while the screen is closing or closed: no
         * cover, no squeeze and no bright line. For a lamp that fades in place with the housing.
         *
         * @param pass this frame's render pass
         * @param tasks the collector for the screen geometry after the glow
         * @param order the draw order that {@link #submit} gets for an open screen
         * @param brightness the pulse to show, before the face shade
         */
        public final void submitWhole(
                RenderPassInfo<?> pass, SubmitNodeCollector tasks, int order, double brightness) {
            if (!this.layer.resolve(pass.model())) {
                return;
            }
            PoseStack poses = pass.poseStack();
            poses.pushPose();
            try {
                if (place(pass, brightness)) {
                    advanceLayer(poses);
                    paint(poses, tasks, order + 1);
                }
            } finally {
                poses.popPose();
            }
        }

        /** Moves the pass's stack to the glass and takes its shade, unless the bone is hidden. */
        private boolean place(RenderPassInfo<?> pass, double brightness) {
            PoseStack poses = pass.poseStack();
            this.stack = poses;
            pass.renderPosed(this.applyPose);
            this.stack = null;
            if (!this.visible) {
                return false;
            }
            Vector3f normal = poses.last().transformNormal(this.layer.normal, this.vertex);
            float shade = MachineRenderer.faceLighting(pass).shade(normal.x, normal.y, normal.z);
            this.brightness = (float) brightness * shade;
            return true;
        }

        private void applyPose() {
            this.visible = this.layer.pose(Objects.requireNonNull(this.stack));
        }

        /**
         * Advances the stack outwards for the next overlapping pass. Each submission copies its
         * pose, but draw order alone cannot separate coplanar depth-tested quads.
         *
         * @param poses the current glass pose, with the face normal as its Z axis
         */
        protected static void advanceLayer(PoseStack poses) {
            poses.translate(0, 0, LAYER_STEP);
        }

        private void cover(PoseStack.Pose pose, VertexConsumer buffer) {
            Box glass = this.layer.glass;
            rectangle(pose, buffer, 0, 0, glass.width, glass.height, ARGB.black(1f));
        }

        private void line(PoseStack.Pose pose, VertexConsumer buffer) {
            double flat = 1 - this.state.height();
            int rgb = ARGB.scaleRGB(ink(this.lineColour), this.brightness);
            rectangle(
                    pose,
                    buffer,
                    0,
                    0,
                    this.layer.glass.width,
                    this.layer.glass.height,
                    ARGB.color((float) (flat * flat), rgb));
        }

        /** Submits the paper, ink and texture in up to three consecutive orders. */
        protected abstract void paint(PoseStack poses, SubmitNodeCollector tasks, int order);

        /** Returns a solid colour before the pulse. Override for glass with a colour gain. */
        protected int ink(int rgb) {
            return rgb;
        }

        /** Draws an opaque rectangle with {@link #ink} at the pulse and shade of the picture. */
        protected final void colour(
                PoseStack.Pose pose,
                VertexConsumer buffer,
                float x,
                float y,
                float width,
                float height,
                int rgb) {
            rectangle(
                    pose,
                    buffer,
                    x,
                    y,
                    width,
                    height,
                    ARGB.opaque(ARGB.scaleRGB(ink(rgb), this.brightness)));
        }

        private void rectangle(
                PoseStack.Pose pose,
                VertexConsumer buffer,
                float x,
                float y,
                float width,
                float height,
                int argb) {
            // The world text background takes position, colour and packed light, and applies fog.
            int light = LightCoordsUtil.FULL_BRIGHT;
            position(pose, buffer, x, y).setColor(argb).setLight(light);
            position(pose, buffer, x, y + height).setColor(argb).setLight(light);
            position(pose, buffer, x + width, y + height).setColor(argb).setLight(light);
            position(pose, buffer, x + width, y).setColor(argb).setLight(light);
        }

        // Vanilla's pose-taking vertex overload makes a vector for each vertex.
        private VertexConsumer position(
                PoseStack.Pose pose, VertexConsumer buffer, float x, float y) {
            pose.pose().transformPosition(x, y, 0, this.vertex);
            return buffer.addVertex(this.vertex.x, this.vertex.y, this.vertex.z);
        }

        /** Draws a region of a texture at one source pixel per glass pixel. */
        protected final void texture(
                PoseStack.Pose pose,
                VertexConsumer buffer,
                float x,
                float y,
                float width,
                float height,
                float u,
                float v,
                int textureWidth,
                int textureHeight,
                double opacity) {
            int tint = ARGB.scaleRGB(ARGB.white((float) opacity), this.brightness);
            float right = (u + width) / textureWidth;
            float bottom = (v + height) / textureHeight;
            float left = u / textureWidth;
            float top = v / textureHeight;
            vertex(pose, buffer, x, y, left, top, tint);
            vertex(pose, buffer, x, y + height, left, bottom, tint);
            vertex(pose, buffer, x + width, y + height, right, bottom, tint);
            vertex(pose, buffer, x + width, y, right, top, tint);
        }

        private void vertex(
                PoseStack.Pose pose,
                VertexConsumer buffer,
                float x,
                float y,
                float u,
                float v,
                int tint) {
            BlockFaceLighting.evenNormal(
                    position(pose, buffer, x, y)
                            .setColor(tint)
                            .setUv(u, v)
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(LightCoordsUtil.FULL_BRIGHT));
        }

        /** Draws the scrolling rows of a repeating full-width strip, split only at its seam. */
        protected final void readout(
                PoseStack.Pose pose, VertexConsumer buffer, double row, int height, int rows) {
            float start = (float) row;
            float first = Math.min(height, rows - start);
            int width = this.layer.glass.width;
            if (first > 0) {
                texture(pose, buffer, 0, 0, width, first, 0, start, width, rows, 1);
            }
            if (first < height) {
                texture(pose, buffer, 0, first, width, height - first, 0, 0, width, rows, 1);
            }
        }

        /**
         * Draws a meter from the lower left of its first pixel. Track and fill meet at a fractional
         * pixel edge. A machine with a gap supplies its own remaining track.
         */
        protected final void meter(
                PoseStack.Pose pose, VertexConsumer buffer, Meter meter, double seconds) {
            double value = this.state.fill(meter.index);
            double share = this.state.lightShare(meter.index);
            int length = meter.length();
            for (int i = 0; i < length; i++) {
                float filled = (float) MeterLook.fillCoverage(i, length, value);
                if (filled > 0) {
                    double light = MeterLook.shine((i + .5) / length, share, seconds);
                    int ink = ARGB.srgbLerp((float) light, meter.inks.fill(i), meter.inks.shine());
                    band(pose, buffer, meter, i, filled, ink);
                }
                int track = meter.inks.track(i);
                if (filled < 1 && track != 0) {
                    band(pose, buffer, meter, i + filled, 1 - filled, track);
                }
            }
        }

        private void band(
                PoseStack.Pose pose,
                VertexConsumer buffer,
                Meter meter,
                float offset,
                float length,
                int rgb) {
            Box box = meter.box;
            if (meter.axis == Axis.UP) {
                float top = box.v + box.height - offset - length;
                colour(pose, buffer, box.u, top, box.width, length, rgb);
            } else {
                colour(pose, buffer, box.u + offset, box.v, length, box.height, rgb);
            }
        }
    }
}
