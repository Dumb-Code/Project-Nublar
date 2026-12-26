package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.renderer.base.RenderPassInfo;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.Nullable;

/**
 * The cubes of the bones that one renderer draws, as {@link CubeMesh} holds them: all faces, or
 * only those on which one texture shows. A paint or a lamp that is on a few faces of a model then
 * costs only these faces.
 *
 * <p>A mesh is made when its bone is drawn first, and kept. By reference: the hash code of a bone
 * runs without end. A renderer makes a new object when the game loads its resources again, so no
 * old bone stays. All objects make the same vertices of the same face, equal to the last bit, so a
 * paint never flickers through the body. Render thread only.
 */
public final class CubeMeshes {
    private final Reference2ObjectMap<GeoBone, CubeMesh> meshes =
            new Reference2ObjectOpenHashMap<>();
    private final @Nullable Occupancy texels;

    /** Creates the meshes with all faces. */
    public CubeMeshes() {
        this(null);
    }

    /**
     * Creates the meshes with some of the faces.
     *
     * @param texels the texels that the texture paints: a face with none of them is left out; null
     *     for all faces
     */
    public CubeMeshes(@Nullable Occupancy texels) {
        this.texels = texels;
    }

    /**
     * Submits one draw of the whole model in the pose of a pass, in place of GeckoLib's own slower
     * way. The light, the overlay and the colour are those of the pass.
     *
     * @param pass the pass of the entity in this frame
     * @param tasks takes the draw, in the order that the caller picked
     * @param type the render type
     */
    public void submit(RenderPassInfo<?> pass, OrderedSubmitNodeCollector tasks, RenderType type) {
        MaskedPass.submit(
                pass,
                tasks,
                type,
                this,
                null,
                null,
                pass.packedLight(),
                pass.packedOverlay(),
                pass.renderColor());
    }

    /** Whether no face is left out. */
    boolean isWhole() {
        return this.texels == null;
    }

    /** Returns the mesh of a bone, without its children. */
    CubeMesh of(CuboidGeoBone bone) {
        CubeMesh mesh = this.meshes.get(bone);
        if (mesh == null) {
            mesh = CubeMesh.of(bone, this::shows);
            this.meshes.put(bone, mesh);
        }
        return mesh;
    }

    private boolean shows(GeoQuad quad) {
        if (this.texels == null) {
            return true;
        }
        float left = Float.POSITIVE_INFINITY;
        float top = Float.POSITIVE_INFINITY;
        float right = Float.NEGATIVE_INFINITY;
        float bottom = Float.NEGATIVE_INFINITY;
        for (GeoVertex vertex : quad.vertices()) {
            left = Math.min(left, vertex.texU());
            top = Math.min(top, vertex.texV());
            right = Math.max(right, vertex.texU());
            bottom = Math.max(bottom, vertex.texV());
        }
        return this.texels.anyIn(left, top, right, bottom);
    }
}
