package net.dumbcode.projectnublar.client.screen;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a {@link GuiEntityGroupRenderState}: all of its entities into the same texture, so one depth
 * buffer sorts them. Modelled on vanilla {@code GuiEntityRenderer}, which draws one entity. Vanilla
 * keeps one picture-in-picture renderer per state class, so two entity draws in one frame would
 * overwrite each other's texture; one group state per frame avoids that.
 *
 * <p>The loaders register this renderer for {@link GuiEntityGroupRenderState} with their
 * picture-in-picture renderer registration.
 *
 * <p>A group with a still picture ({@link GuiEntityGroupRenderState#stillPicture}) is drawn once:
 * while later states name the same still picture, vanilla shows the texture again
 * ({@link #textureIsReadyToBlit}). Render thread only.
 */
public class GuiEntityGroupRenderer extends PictureInPictureRenderer<GuiEntityGroupRenderState> {
    /** The depth that vanilla's picture-in-picture renderer draws to each side, in screen px. */
    public static final float VANILLA_DEPTH = 1000;

    /** How deep a group may be, as a multiple of the larger side of its picture. */
    private static final float DEPTH_PER_SIDE = 8;

    /** The deeper projection of {@link #useGroupDepth}; the GPU buffer closes with the renderer. */
    private final Projection groupProjection = new Projection();
    private final ProjectionMatrixBuffer groupProjectionBuffer =
            new ProjectionMatrixBuffer("PIP - " + getClass().getSimpleName() + " group depth");

    private final EntityRenderDispatcher entityRenderDispatcher;

    /** The still picture that the texture holds, or null when it holds the picture of one frame. */
    private @Nullable Object drawnPicture;

    /** Creates the renderer; the loaders pass the game's entity render dispatcher. */
    public GuiEntityGroupRenderer(EntityRenderDispatcher entityRenderDispatcher) {
        this.entityRenderDispatcher = entityRenderDispatcher;
    }

    @Override
    public Class<GuiEntityGroupRenderState> getRenderStateClass() {
        return GuiEntityGroupRenderState.class;
    }

    /**
     * The pose arrives centred on the box and scaled to the state's scale with z flipped, as for
     * vanilla entities. Each entity is moved from the box centre to its feet and turned there.
     */
    @Override
    protected void renderToTexture(GuiEntityGroupRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        this.drawnPicture = state.stillPicture();
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        CameraRenderState camera = new CameraRenderState();
        float centreX = (state.x0() + state.x1()) / 2.0F;
        float centreY = (state.y0() + state.y1()) / 2.0F;
        useGroupDepth(state);
        for (GuiEntityGroupRenderState.Entry entry : state.entities()) {
            poseStack.pushPose();
            // GUI pixels to blocks: the pose is scaled by (scale, scale, -scale).
            poseStack.translate((entry.x() - centreX) / state.scale(), (entry.y() - centreY) / state.scale(), -entry.z() / state.scale());
            poseStack.mulPose(entry.rotation());
            this.entityRenderDispatcher.submit(entry.renderState(), camera, 0.0, 0.0, 0.0, poseStack, submitNodeCollector);
            poseStack.popPose();
        }
    }

    /**
     * Returns true when the texture already holds the state's still picture, so the game shows it
     * again and draws no entity. Vanilla asks only when the texture keeps its size.
     */
    @Override
    protected boolean textureIsReadyToBlit(GuiEntityGroupRenderState state) {
        return state.showsPicture(this.drawnPicture);
    }

    /** The pose origin is the box centre, as for vanilla entities. */
    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "projectnublar_entity_group";
    }

    /**
     * Returns the depth that a group draws to each side of the picture's middle, in screen px:
     * vanilla's 1,000 px, or eight times the larger side of the picture when that is more. A model
     * turns about its middle and fits the picture's width at 1x, so a group zoomed up to eight
     * times (the Edit tab's preview: 4x, with the player in front) stays inside this depth.
     *
     * @param width the width of the picture in screen px
     * @param height the height of the picture in screen px
     */
    public static float depthRange(int width, int height) {
        return Math.max(VANILLA_DEPTH, DEPTH_PER_SIDE * Math.max(width, height));
    }

    /**
     * Draws the group with an orthographic projection as deep as {@link #depthRange}, in place of
     * vanilla's -1,000 to 1,000 px ({@code PictureInPictureRenderer} sets it just before {@link
     * #renderToTexture} and draws the features with it just after). The deeper projection squeezes
     * only the depth: the picture and the light on the models stay the same, and the D32 depth
     * buffer still tells apart depths far less than a pixel apart. Allocates nothing.
     */
    private void useGroupDepth(GuiEntityGroupRenderState state) {
        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        int width = (state.x1() - state.x0()) * guiScale;
        int height = (state.y1() - state.y0()) * guiScale;
        float depth = depthRange(width, height);
        this.groupProjection.setupOrtho(-depth, depth, width, height, true);
        RenderSystem.setProjectionMatrix(
                this.groupProjectionBuffer.getBuffer(this.groupProjection),
                ProjectionType.ORTHOGRAPHIC);
    }

    /** Closes the textures and the projection buffer. */
    @Override
    public void close() {
        super.close();
        this.groupProjectionBuffer.close();
    }
}
