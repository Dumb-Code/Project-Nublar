package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a machine's renderer draws of its model in one frame: each pass with its texture, and the
 * corners of its faces in blocks from the corner of the master's block. The renderer draws once
 * more, into this collector, at the time of the last frame. Filled once by {@link #of}, then only
 * read. Client thread only.
 *
 * <p>The order of the corners stays the same as long as the machine has the same parts, so a test
 * finds the corners of a part once, where it stands at rest ({@link #cornersIn}), and follows them.
 */
final class DrawnMachine extends SubmitNodeStorage {
    private static final int FACE_CORNERS = 4;
    private static final int GRID = 9;

    private final List<Pass> passes = new ArrayList<>();

    private DrawnMachine() {}

    /** Draws the machine at the master cell. Nothing is drawn when the block model shows it. */
    static DrawnMachine of(Minecraft client, BlockPos master) {
        BlockEntity entity = client.level.getBlockEntity(master);
        require(entity != null, "No machine at " + master);
        var dispatcher = client.getBlockEntityRenderDispatcher();
        var state =
                dispatcher.tryExtractRenderState(
                        entity,
                        client.getDeltaTracker().getGameTimeDeltaPartialTick(false),
                        null,
                        true);
        DrawnMachine drawn = new DrawnMachine();
        if (state != null) {
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), drawn, camera);
        }
        return drawn;
    }

    /** Returns how many passes draw with this text in the path of their texture. */
    int passes(String texture) {
        return (int)
                this.passes.stream().filter(pass -> pass.type.toString().contains(texture)).count();
    }

    /** Returns the places in the list of corners of those that lie in a box. */
    int[] cornersIn(AABB box) {
        List<Vec3> corners = body();
        return IntStream.range(0, corners.size())
                .filter(corner -> {
                    Vec3 place = corners.get(corner);
                    return place.x >= box.minX
                            && place.x <= box.maxX
                            && place.y >= box.minY
                            && place.y <= box.maxY
                            && place.z >= box.minZ
                            && place.z <= box.maxZ;
                })
                .toArray();
    }

    /** Returns the box round some corners of the model. */
    AABB box(int[] corners) {
        List<Vec3> body = body();
        return around(IntStream.of(corners).mapToObj(body::get).toList());
    }

    /**
     * Returns true when a face of the model reaches into a box. Reads {@value #GRID} by {@value
     * #GRID} points of each face, so a face that only cuts off a small edge of the box is missed.
     */
    boolean hasFaceIn(AABB box) {
        List<Vec3> corners = body();
        for (int face = 0; face + FACE_CORNERS <= corners.size(); face += FACE_CORNERS) {
            Vec3 first = corners.get(face);
            Vec3 second = corners.get(face + 1);
            Vec3 third = corners.get(face + 2);
            Vec3 fourth = corners.get(face + 3);
            for (int i = 0; i < GRID; i++) {
                double across = (double) i / (GRID - 1);
                Vec3 from = first.lerp(second, across);
                Vec3 to = fourth.lerp(third, across);
                for (int j = 0; j < GRID; j++) {
                    if (box.contains(from.lerp(to, (double) j / (GRID - 1)))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Returns the box round points. */
    static AABB around(List<Vec3> points) {
        require(!points.isEmpty(), "No points to put a box round");
        AABB box = new AABB(points.getFirst(), points.getFirst());
        for (Vec3 point : points) {
            box = box.minmax(new AABB(point, point));
        }
        return box;
    }

    /** Returns the corners of the whole model: the first of the passes with the most of them. */
    private List<Vec3> body() {
        Pass most = null;
        for (Pass pass : this.passes) {
            if (most == null || pass.corners.size() > most.corners.size()) {
                most = pass;
            }
        }
        require(most != null && !most.corners.isEmpty(), "The renderer draws no model");
        return most.corners;
    }

    @Override
    public void submitCustomGeometry(
            PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer geometry) {
        keep(pose, type, geometry);
    }

    @Override
    public SubmitNodeCollection order(int order) {
        return new Recorder(this);
    }

    private void keep(
            PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer geometry) {
        Pass pass = new Pass(type);
        geometry.render(pose.last(), pass);
        this.passes.add(pass);
    }

    /** Runs each submitted draw at once and keeps its corners; the game draws nothing of it. */
    private static final class Recorder extends SubmitNodeCollection {
        private final DrawnMachine drawn;

        Recorder(DrawnMachine drawn) {
            this.drawn = drawn;
        }

        @Override
        public void submitCustomGeometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer geometry) {
            this.drawn.keep(pose, type, geometry);
        }
    }

    /** The corners of one submitted draw. */
    private static final class Pass extends VertexReader {
        private final RenderType type;
        private final List<Vec3> corners = new ArrayList<>();

        Pass(RenderType type) {
            this.type = type;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.corners.add(new Vec3(x, y, z));
            return this;
        }
    }
}
