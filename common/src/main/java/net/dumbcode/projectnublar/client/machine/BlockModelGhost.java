package net.dumbcode.projectnublar.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Draws the ghost of a build that has no renderer, because the game draws it from its block model:
 * the Basic and the Creative Generator. It keeps the faces of the last model for the next frames,
 * so use one instance for one ghost. Client render thread only.
 */
public final class BlockModelGhost implements PartGhostRenderer<BlockEntity> {
    /** The faces of {@link #model} by texture. No generator has an animated one. */
    private final Map<TextureAtlasSprite, Faces> faces = new LinkedHashMap<>();

    /** The model that the faces are of. A resource reload brings another one. */
    private @Nullable BlockStateModel model;

    private BlockFaceLighting lighting = newLighting();

    /** The cell that the lighting is of. */
    private @Nullable BlockPos lit;

    /** Creates a renderer that has no model yet. */
    public BlockModelGhost() {}

    @Override
    public void submitPartGhost(
            BlockEntity build,
            Ghost ghost,
            PoseStack poses,
            SubmitNodeCollector tasks,
            CameraRenderState camera) {
        if (!(build.getLevel() instanceof BlockAndTintGetter level)) {
            return;
        }
        BlockState state = build.getBlockState();
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        BlockStateModel current = models.get(state);
        if (current != model) {
            readFaces(current);
            model = current;
        }

        BlockPos pos = build.getBlockPos();
        if (!pos.equals(lit)) {
            // The lighting samples once per game tick, also when the ghost has moved.
            lighting = newLighting();
            lit = pos;
        }
        lighting.sample(level, pos, state, build.getLevel().getGameTime());
        for (Faces sheet : faces.values()) {
            sheet.light(lighting, ghost.colour());
            tasks.order(MachineRenderer.GHOST_ORDER)
                    .submitCustomGeometry(
                            poses,
                            RenderTypes.entityTranslucent(ghost.tint().apply(sheet.texture)),
                            sheet);
        }
    }

    private static BlockFaceLighting newLighting() {
        return new BlockFaceLighting(Services.PLATFORM::blendsSlopedFaceShade);
    }

    @SuppressWarnings("deprecation") // NeoForge's own method does not exist on Fabric.
    private void readFaces(BlockStateModel next) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        next.collectParts(RandomSource.create(0), parts);
        faces.clear();
        for (BlockStateModelPart part : parts) {
            addFaces(part.getQuads(null));
            for (Direction side : Direction.values()) {
                addFaces(part.getQuads(side));
            }
        }
    }

    private void addFaces(List<BakedQuad> quads) {
        for (BakedQuad quad : quads) {
            TextureAtlasSprite sprite = quad.materialInfo().sprite();
            faces.computeIfAbsent(sprite, Faces::of).quads.add(quad);
        }
    }

    /**
     * Where a texture lies in the atlas.
     *
     * @param left the least u
     * @param top the least v
     * @param right the greatest u
     * @param bottom the greatest v
     */
    record Place(float left, float top, float right, float bottom) {
        /** Returns the u in the file of the texture for one in the atlas. */
        float u(float inAtlas) {
            return (inAtlas - left) / (right - left);
        }

        /** Returns the v in the file of the texture for one in the atlas. */
        float v(float inAtlas) {
            return (inAtlas - top) / (bottom - top);
        }
    }

    /**
     * The faces of one texture. A block model has its coordinates in the atlas of all blocks, but
     * the tinted copy of the texture is a file of its own.
     */
    static final class Faces implements SubmitNodeCollector.CustomGeometryRenderer {
        final List<BakedQuad> quads = new ArrayList<>();
        private final Identifier texture;
        private final Place place;
        private final Vector3f corner = new Vector3f();
        private @Nullable BlockFaceLighting lighting;
        private int colour;

        /**
         * Makes a sheet with no faces.
         *
         * @param texture the file of the texture
         * @param place its place in the atlas
         */
        Faces(Identifier texture, Place place) {
            this.texture = texture;
            this.place = place;
        }

        private static Faces of(TextureAtlasSprite sprite) {
            return new Faces(
                    SpriteSource.TEXTURE_ID_CONVERTER.idToFile(sprite.contents().name()),
                    new Place(sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1()));
        }

        /** Sets the light and the colour of the next draw. */
        void light(BlockFaceLighting lighting, int colour) {
            this.lighting = lighting;
            this.colour = colour;
        }

        @Override
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            if (lighting == null) {
                return;
            }
            Matrix4f cell = pose.pose();
            VertexConsumer lit = lighting.wrap(buffer, cell);
            for (BakedQuad quad : quads) {
                Vector3fc normal = quad.direction().getUnitVec3f();
                for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                    cell.transformPosition(quad.position(vertex), corner);
                    long inAtlas = quad.packedUV(vertex);
                    // The lighting gives the light of the face.
                    lit.addVertex(
                            corner.x,
                            corner.y,
                            corner.z,
                            colour,
                            place.u(UVPair.unpackU(inAtlas)),
                            place.v(UVPair.unpackV(inAtlas)),
                            OverlayTexture.NO_OVERLAY,
                            0,
                            normal.x(),
                            normal.y(),
                            normal.z());
                }
            }
        }
    }
}
