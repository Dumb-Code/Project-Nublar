package net.dumbcode.projectnublar.platform;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.renderer.v1.render.submit.ExtendedBlockModelSubmit;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The corners of a block that Fabric's renderer submits as a mesh. Client only: a class of its own,
 * so that a server, which has no such submit, never loads it.
 */
public final class FabricBlockCorners {
    private static final int QUAD_CORNERS = 4;

    private FabricBlockCorners() {
        throw new AssertionError("No instances");
    }

    /** Returns the corners in the space of the submit, or none for any other node. */
    public static List<Vector3fc> of(Object submit) {
        if (!(submit instanceof ExtendedBlockModelSubmit block)) {
            return List.of();
        }
        List<Vector3fc> corners = new ArrayList<>();
        Matrix4f pose = block.pose().pose();
        // Another mod may submit vanilla's parts, a mesh or both.
        if (block.mesh() != null) {
            block.mesh()
                    .forEach(quad -> {
                        for (int corner = 0; corner < QUAD_CORNERS; corner++) {
                            add(quad.copyPos(corner, new Vector3f()), pose, corners);
                        }
                    });
        }
        for (BlockStateModelPart part : block.modelParts()) {
            addQuads(part.getQuads(null), pose, corners);
            for (Direction side : Direction.values()) {
                addQuads(part.getQuads(side), pose, corners);
            }
        }
        return corners;
    }

    private static void addQuads(List<BakedQuad> quads, Matrix4f pose, List<Vector3fc> corners) {
        for (BakedQuad quad : quads) {
            for (int corner = 0; corner < QUAD_CORNERS; corner++) {
                add(new Vector3f(quad.position(corner)), pose, corners);
            }
        }
    }

    private static void add(Vector3f corner, Matrix4f pose, List<Vector3fc> corners) {
        corners.add(pose.transformPosition(corner));
    }
}
