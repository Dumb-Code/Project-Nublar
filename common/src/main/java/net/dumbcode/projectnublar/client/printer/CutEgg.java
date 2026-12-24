package net.dumbcode.projectnublar.client.printer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The printed part of one machine's egg. Client render thread only.
 *
 * <p>Resolve and cut before submitting the egg or posing the bones, whichever comes first.
 * The collector keeps the layer lists until draw. A deferred bone update must reuse them.
 */
public final class CutEgg {
    private static final Identifier CAP_MODEL = Constants.modLoc("egg_print_cap");
    private static final float PIXELS_PER_BLOCK = 16F;

    final EggState state = new EggState();
    private final float[] xyz = new float[12];
    private final float[] uv = new float[8];
    private final EggCutMath.Cap cap = new EggCutMath.Cap();
    private @Nullable BakedQuad capFace;
    private @Nullable ItemStack lastStack;
    private BakedQuad[][] originals = new BakedQuad[0][];
    private int shellLayer;
    private float fullHeightBlocks;
    private float lastHeightPx;
    private boolean canCut;

    /**
     * Selects the full printed egg. Reuse the same stack object until the egg changes. A model with
     * a sloping face stays whole at every height.
     */
    public void resolve(ItemModelResolver resolver, ItemStack fullEgg, @Nullable Level level) {
        if (lastStack == fullEgg) {
            return;
        }
        if (capFace == null) {
            ItemStack capStack = fullEgg.copy();
            capStack.set(DataComponents.ITEM_MODEL, CAP_MODEL);
            resolver.updateForTopItem(state, capStack, ItemDisplayContext.NONE, level, null, 0);
            capFace = state.activeLayers.getFirst().prepareQuadList().getFirst();
        }

        resolver.updateForTopItem(state, fullEgg, ItemDisplayContext.NONE, level, null, 0);
        // The NONE transform shifts the bounds by half a block. The height stays the same.
        cacheLayers((float) state.getModelBoundingBox().getYsize());
        if (!canCut) {
            Constants.LOG.warn(
                    "Egg Printer shows the whole egg because model {} has a sloping face",
                    fullEgg.get(DataComponents.ITEM_MODEL));
        }
        lastStack = fullEgg;
    }

    void cacheLayers(float heightBlocks) {
        lastHeightPx = Float.NaN;
        cap.clear();
        fullHeightBlocks = heightBlocks;
        originals = new BakedQuad[state.activeLayers.size()][];
        shellLayer = -1;
        canCut = true;
        for (int i = 0; i < originals.length; i++) {
            originals[i] = state.activeLayers.get(i).prepareQuadList().toArray(BakedQuad[]::new);
            for (BakedQuad quad : originals[i]) {
                if (quad.materialInfo().isTinted()) {
                    shellLayer = i;
                }
                if (!isAxisAligned(quad)) {
                    canCut = false;
                }
            }
        }
    }

    private static boolean isAxisAligned(BakedQuad quad) {
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
            Vector3fc start = quad.position(i);
            Vector3fc end = quad.position((i + 1) % BakedQuad.VERTEX_COUNT);
            int axes =
                    (start.x() == end.x() ? 0 : 1)
                            + (start.y() == end.y() ? 0 : 1)
                            + (start.z() == end.z() ? 0 : 1);
            if (axes != 1) {
                return false;
            }
        }
        return true;
    }

    /**
     * Shows the egg up to the given height in model pixels. Zero hides it. At full height the
     * original shell and stamp replace the cut and its cream top.
     */
    public void cutAt(float heightPx) {
        if (!canCut || heightPx == lastHeightPx) {
            return;
        }
        float cutY = Math.clamp(heightPx / PIXELS_PER_BLOCK, 0F, fullHeightBlocks);
        boolean partial = cutY > 0 && cutY < fullHeightBlocks;
        Direction end = cutY == 0 ? Direction.DOWN : Direction.UP;
        cap.clear();
        for (int i = 0; i < originals.length; i++) {
            List<BakedQuad> quads = state.activeLayers.get(i).prepareQuadList();
            quads.clear();
            for (BakedQuad original : originals[i]) {
                if (partial) {
                    cutFace(original, cutY, i == shellLayer, quads);
                    continue;
                }
                // At either end the shell supplies the face. Never add a cream top.
                if (i == shellLayer && original.direction() == end) {
                    readPositions(original);
                    EggCutMath.includeInCap(cap, xyz, cutY, EggCutMath.DROPPED, true, true);
                }
                if (cutY > 0) {
                    quads.add(original);
                }
            }
        }
        if (partial && !cap.isEmpty() && capFace != null) {
            state.activeLayers.get(shellLayer).prepareQuadList().add(top(cutY, capFace));
        }
        lastHeightPx = heightPx;
    }

    float widthPx() {
        return cap.isEmpty() ? 0 : (cap.maxX - cap.minX) * PIXELS_PER_BLOCK;
    }

    float depthPx() {
        return cap.isEmpty() ? 0 : (cap.maxZ - cap.minZ) * PIXELS_PER_BLOCK;
    }

    private void readPositions(BakedQuad original) {
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
            Vector3fc corner = original.position(i);
            xyz[3 * i] = corner.x();
            xyz[3 * i + 1] = corner.y();
            xyz[3 * i + 2] = corner.z();
        }
    }

    private void cutFace(BakedQuad original, float cutY, boolean shell, List<BakedQuad> quads) {
        readPositions(original);
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
            long packed = original.packedUV(i);
            uv[2 * i] = UVPair.unpackU(packed);
            uv[2 * i + 1] = UVPair.unpackV(packed);
        }

        int result = EggCutMath.cut(xyz, uv, cutY);
        EggCutMath.includeInCap(
                cap, xyz, cutY, result, shell, original.direction() == Direction.UP);
        if (result == EggCutMath.KEPT) {
            quads.add(original);
        } else if (result == EggCutMath.CUT) {
            quads.add(
                    new BakedQuad(
                            position(original, 0),
                            position(original, 1),
                            position(original, 2),
                            position(original, 3),
                            UVPair.pack(uv[0], uv[1]),
                            UVPair.pack(uv[2], uv[3]),
                            UVPair.pack(uv[4], uv[5]),
                            UVPair.pack(uv[6], uv[7]),
                            original.direction(),
                            original.materialInfo()));
        }
    }

    private Vector3fc position(BakedQuad original, int corner) {
        Vector3fc point = original.position(corner);
        float y = xyz[3 * corner + 1];
        return point.y() == y ? point : new Vector3f(point.x(), y, point.z());
    }

    private BakedQuad top(float y, BakedQuad face) {
        // Keep the corner order of FaceInfo.UP so the top is visible from above.
        return new BakedQuad(
                new Vector3f(cap.minX, y, cap.minZ),
                new Vector3f(cap.minX, y, cap.maxZ),
                new Vector3f(cap.maxX, y, cap.maxZ),
                new Vector3f(cap.maxX, y, cap.minZ),
                face.packedUV(0),
                face.packedUV(1),
                face.packedUV(2),
                face.packedUV(3),
                Direction.UP,
                face.materialInfo());
    }

    /** Returns the full bounds so the base stays in place as the egg grows. */
    public AABB fullBounds() {
        return state.getModelBoundingBox();
    }

    /** Submits the current shell, stamp and top in the caller's pose. */
    public void submit(PoseStack poses, SubmitNodeCollector tasks, int light) {
        state.submit(poses, tasks, light, OverlayTexture.NO_OVERLAY, 0);
    }

    /** An item state that keeps its layers within reach. */
    static final class EggState extends ItemStackRenderState {
        final List<LayerRenderState> activeLayers = new ArrayList<>(2);

        // updateForTopItem clears the state before it fills the layers of the next model.
        @Override
        public void clear() {
            activeLayers.clear();
            super.clear();
        }

        @Override
        public LayerRenderState newLayer() {
            LayerRenderState layer = super.newLayer();
            activeLayers.add(layer);
            return layer;
        }
    }
}
