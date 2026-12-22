package net.dumbcode.projectnublar.client.printer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * The see-through egg of an idle printer. Client render thread only.
 *
 * <p>The game draws a see-through item after all ordered geometry, so over the dyed glass. The
 * ghost draws the same faces as ordered geometry instead, and the glass colour lies over it as in
 * the block model. It shares the glass's kind of render type: both draw to the main target, also
 * with improved transparency, and neither hides a pane behind it, because it writes no depth.
 */
final class GhostEgg implements SubmitNodeCollector.CustomGeometryRenderer {
    private static final RenderType SHEET = RenderTypes.bannerPattern(TextureAtlas.LOCATION_BLOCKS);

    private final List<BakedQuad> faces;
    private final AABB bounds;
    private final QuadInstance look = new QuadInstance();

    private GhostEgg(List<BakedQuad> faces, AABB bounds) {
        this.faces = List.copyOf(faces);
        this.bounds = bounds;
    }

    /** Resolves the ghost's item model. */
    static GhostEgg resolve(ItemModelResolver resolver) {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        stack.set(DataComponents.ITEM_MODEL, Constants.modLoc("egg_printer_ghost_egg"));
        CutEgg.EggState state = new CutEgg.EggState();
        resolver.updateForTopItem(state, stack, ItemDisplayContext.NONE, null, null, 0);
        List<BakedQuad> faces = new ArrayList<>();
        for (LayerRenderState layer : state.activeLayers) {
            faces.addAll(layer.prepareQuadList());
        }
        return new GhostEgg(faces, state.getModelBoundingBox());
    }

    AABB bounds() {
        return bounds;
    }

    /** Submits the ghost in the caller's pose, which it moves as the item transform does. */
    void submit(PoseStack poses, OrderedSubmitNodeCollector tasks, int light) {
        look.setLightCoords(light);
        ItemTransform.NO_TRANSFORM.apply(false, poses.last());
        tasks.submitCustomGeometry(poses, SHEET, this);
    }

    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        for (BakedQuad face : faces) {
            buffer.putBakedQuad(pose, face, look);
        }
    }
}
