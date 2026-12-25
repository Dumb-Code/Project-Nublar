package net.dumbcode.projectnublar.platform;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.renderer.v1.render.submit.ExtendedBlockModelSubmit;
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
        block.mesh()
                .forEach(quad -> {
                    for (int corner = 0; corner < QUAD_CORNERS; corner++) {
                        corners.add(pose.transformPosition(quad.copyPos(corner, new Vector3f())));
                    }
                });
        return corners;
    }
}
