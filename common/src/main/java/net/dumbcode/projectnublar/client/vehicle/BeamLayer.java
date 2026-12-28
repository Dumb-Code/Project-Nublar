package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The faint beam that hangs in the air before each headlight and each lamp on the roof. It is two
 * crossed strips that get wider and weaker with the way, and it shows more in rain, snow and the
 * smoke of a drift.
 *
 * <p>Client render thread only.
 */
final class BeamLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    /** The strength of the beam as an alpha, 1 to 255; no ticket = no beam in this frame. */
    static final DataTicket<Integer> ALPHA =
            DataTicket.create("projectnublar_vehicle_beam", Integer.class);

    private static final int COLOUR = 0xFFD98F;

    /** The strength in clear air, and in rain, snow or smoke. */
    private static final float CLEAR = 0.064F;

    private static final float HAZY = 0.115F;

    /** The measures of a strip, in blocks. */
    static final float LENGTH = 22.0F;

    private static final float WIDTH_AT_LAMP = 0.6F;
    private static final float WIDTH_AT_END = 8.6F;

    /** The beam sinks by this much on its way. */
    private static final float DROP = 0.66F;

    /** A strip has this many pieces, short ones at the lamp, so that the picture lies straight. */
    private static final int PIECES = 6;

    /** One for each strength, so that a frame makes no new one. */
    private static final List<SubmitNodeCollector.CustomGeometryRenderer> STRIPS =
            IntStream.rangeClosed(0, ARGB.as8BitChannel(HAZY)).mapToObj(BeamLayer::strips).toList();

    /** The picture of the beam; null until the first one is drawn. */
    private static @Nullable RenderType picture;

    private final VehicleBones bones;

    /** The left headlight and the right one. */
    private final List<VehicleSpec.Point> headlights;

    private final PerBoneRender<EntityRenderState> submit = this::submitBeams;

    // Reused in each frame.
    private final Vector3f lamp = new Vector3f();
    private final Quaternionf turn = new Quaternionf();

    /**
     * Makes the layer.
     *
     * @param renderer the renderer of the vehicle
     * @param bones its bones
     */
    BeamLayer(GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer, VehicleBones bones) {
        super(renderer);
        this.bones = bones;
        VehicleSpec.Point left = bones.spec().headlight();
        headlights = List.of(left, new VehicleSpec.Point(left.forward(), -left.left(), left.up()));
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        if (vehicle.flag(VehicleEntity.LIGHTS) && VehicleConfig.looks().headlightBeam()) {
            float haze = HeadlightField.haze(vehicle, partialTick);
            state.addGeckolibData(ALPHA, alpha(haze, GroundLight.isPackInUse()));
        }
    }

    /**
     * Returns the strength of the beam as an alpha, 0 to 255.
     *
     * @param haze how thick the air is, 0 to 1
     * @param packInUse whether a shader pack draws this frame; the beam is then as much weaker as
     *     the light on the ground
     */
    static int alpha(float haze, boolean packInUse) {
        double strength = Mth.lerp(haze, CLEAR, HAZY) * GroundLight.packShare(packInUse);
        return ARGB.as8BitChannel((float) strength);
    }

    @Override
    public void addPerBoneRender(
            RenderPassInfo<EntityRenderState> pass,
            BiConsumer<GeoBone, PerBoneRender<EntityRenderState>> consumer) {
        if (pass.getGeckolibData(ALPHA) != null) {
            Optional<GeoBone> body = pass.model().getBone(VehicleBones.BODY);
            if (body.isPresent()) {
                consumer.accept(body.get(), submit);
            }
        }
    }

    private void submitBeams(
            RenderPassInfo<EntityRenderState> pass, GeoBone body, SubmitNodeCollector tasks) {
        if (picture == null) {
            picture = Picture.make();
        }
        submitBeams(pass, body, tasks, picture);
    }

    /** Submits one beam for each lamp of the vehicle that shines ahead. */
    void submitBeams(
            RenderPassInfo<EntityRenderState> pass,
            GeoBone body,
            SubmitNodeCollector tasks,
            RenderType type) {
        PoseStack poses = pass.poseStack();
        // The pose stands at the pivot of the body; a lamp counts from the origin of the file.
        body.translateAwayFromPivotPoint(poses);
        submitAtEach(pass, headlights, tasks, type);
        int variation = pass.getGeckolibData(VehicleRenderKeys.VARIATION);
        submitAtEach(pass, bones.spec().roofLamps(variation), tasks, type);
    }

    private void submitAtEach(
            RenderPassInfo<EntityRenderState> pass,
            List<VehicleSpec.Point> lamps,
            SubmitNodeCollector tasks,
            RenderType type) {
        PoseStack poses = pass.poseStack();
        BodyMotion.Pose pose = pass.getGeckolibData(VehicleRenderKeys.BODY_POSE);
        for (int i = 0; i < lamps.size(); i++) {
            poses.pushPose();
            putAtTheLamp(poses, pose, lamps.get(i));
            tasks.submitCustomGeometry(poses, type, STRIPS.get(pass.getGeckolibData(ALPHA)));
            poses.popPose();
        }
    }

    /**
     * Moves the pose from the origin of the model file into a lamp: the beam goes to −z, and the
     * pose counts blocks of the game. The lamp moves with the body on its springs, but the beam
     * only tilts with the ground: the shake of the engine would else swing its far end about.
     *
     * @param place the lamp, in the frame of the vehicle
     */
    void putAtTheLamp(PoseStack poses, BodyMotion.Pose pose, VehicleSpec.Point place) {
        bones.inFile(place.forward(), place.left(), place.up(), lamp);
        poses.translate(lamp.x, lamp.y, lamp.z);
        Vector3f springs = pose.springAngles();
        poses.mulPose(turn.rotationZYX(springs.z, springs.y, springs.x).conjugate());
        float scale = 1.0F / (float) bones.spec().scale();
        poses.scale(scale, scale, scale);
    }

    /** Returns what draws the two crossed strips of one lamp, each from both sides. */
    static SubmitNodeCollector.CustomGeometryRenderer strips(int alpha) {
        int colour = ARGB.color(alpha, COLOUR);
        return (pose, vertices) -> {
            for (int piece = 0; piece < PIECES; piece++) {
                float from = Mth.square((float) piece / PIECES);
                float to = Mth.square((piece + 1.0F) / PIECES);
                for (int side = -1; side <= 1; side += 2) {
                    piece(pose, vertices, colour, from, to, side, 0.0F);
                    piece(pose, vertices, colour, from, to, 0.0F, side);
                }
            }
        };
    }

    /**
     * Draws one piece of a strip, seen from one side.
     *
     * @param from where the piece begins, as a share of the way
     * @param to where it ends
     * @param x the way across the strip: 1 or −1 for a flat one, and 0 for an upright one
     * @param y 1 or −1 for an upright one, and 0 for a flat one
     */
    @SuppressWarnings("checkstyle:parameternumber")
    private static void piece(
            PoseStack.Pose pose,
            VertexConsumer vertices,
            int colour,
            float from,
            float to,
            float x,
            float y) {
        corner(pose, vertices, colour, from, -x, -y, 0.0F);
        corner(pose, vertices, colour, to, -x, -y, 0.0F);
        corner(pose, vertices, colour, to, x, y, 1.0F);
        corner(pose, vertices, colour, from, x, y, 1.0F);
    }

    @SuppressWarnings("checkstyle:parameternumber")
    private static void corner(
            PoseStack.Pose pose,
            VertexConsumer vertices,
            int colour,
            float way,
            float x,
            float y,
            float u) {
        float half = Mth.lerp(way, WIDTH_AT_LAMP, WIDTH_AT_END) / 2.0F;
        vertices.addVertex(pose, x * half, y * half - DROP * way, -LENGTH * way)
                .setColor(colour)
                .setUv(u, way)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    /** The strength of the beam over a strip, as a picture that the code works out once. */
    private static final class Picture extends DynamicTexture {
        private static final int WIDTH = 32;
        private static final int HEIGHT = 64;

        private Picture(Identifier name) {
            super(name::toString, WIDTH, HEIGHT, true);
            // The game would show each pixel as a square and repeat the picture beyond its edges.
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            for (int row = 0; row < HEIGHT; row++) {
                for (int column = 0; column < WIDTH; column++) {
                    double strength = strength((column + 0.5) / WIDTH, (row + 0.5) / HEIGHT);
                    getPixels().setPixel(column, row, ARGB.white((float) strength));
                }
            }
            upload();
        }

        private static RenderType make() {
            Identifier name = Constants.modLoc("dynamic/vehicle_beam");
            Minecraft.getInstance().getTextureManager().register(name, new Picture(name));
            return RenderTypes.eyes(name);
        }
    }

    /**
     * Returns the strength at a place of a strip, 0 to 1.
     *
     * @param across the way across the strip, 0 to 1; the middle is the brightest
     * @param way the way from the lamp, 0 to 1
     */
    static double strength(double across, double way) {
        double nearMiddle = Math.max(0.0, 1.0 - 2.0 * Math.abs(across - 0.5));
        return nearMiddle * nearMiddle * Math.pow(1.0 - way, 1.6);
    }
}
