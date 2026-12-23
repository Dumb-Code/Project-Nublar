package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.incubator.rule.LidLift;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The box in which the game draws the Incubator, and the bones that move or hide in it. */
final class IncubatorRenderBoxTest {
    private static final BlockPos MASTER = new BlockPos(10, 64, -20);
    private static final double EPSILON = 1.0E-5;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theBoxHoldsTheFrameworksBoxWithItsStatusPanel() {
        AABB framework = new AABB(-1.5, 0, -1, 1.5, 5.5, 1).move(MASTER);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            AABB box = IncubatorRenderer.withReach(framework, MASTER, facing);
            assertEquals(framework, box.intersect(framework), facing.getName());
            assertEquals(MASTER.getY() + 5.5, box.maxY, facing.getName());
        }
    }

    @Test
    void theBoxHoldsTheLiftedLidAndTheArmInFrontOfTheCells() throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        AABB cell = new AABB(MASTER);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            AABB box = IncubatorRenderer.withReach(cell, MASTER, facing).inflate(EPSILON);
            for (JsonObject cube : incubator.cubes("cover")) {
                assertHolds(box, facing, incubator, cube, LidLift.LIFT_PX);
            }
            for (int bone = 1; bone <= 6; bone++) {
                for (JsonObject cube : incubator.cubes("RoboticHand" + bone)) {
                    if (!cube.has("rotation")) {
                        assertHolds(box, facing, incubator, cube, 0);
                    }
                }
            }
        }
    }

    private static void assertHolds(
            AABB box, Direction facing, BakedIncubator incubator, JsonObject cube, float liftPx) {
        PoseStack poses = machinePose(incubator, facing);
        for (int corner = 0; corner < BakedIncubator.CORNERS; corner++) {
            double[] file = BakedIncubator.corner(cube, corner);
            file[1] += liftPx;
            Vector3f drawn = poses.last().pose().transformPosition(BakedIncubator.toRender(file));
            assertTrue(
                    box.contains(
                            MASTER.getX() + drawn.x,
                            MASTER.getY() + drawn.y,
                            MASTER.getZ() + drawn.z),
                    () -> facing + ": " + drawn + " is outside " + box);
        }
    }

    /** Returns the pose in which GeckoLib draws the model, from the master cell's corner. */
    private static PoseStack machinePose(BakedIncubator incubator, Direction facing) {
        var state = renderState();
        state.addGeckolibData(GeoBlockRenderer.DIRECTION_FACING, facing);
        var pass = pass(renderer(), incubator, state);
        pass.renderer().preRenderPass(pass, null);
        pass.renderer().adjustRenderPose(pass);
        return pass.poseStack();
    }

    @Test
    void theLidLiftsTheCoverByItsHeight() throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        double[] top = {16, 31.01, 0};
        EggsInNest.liftLid(incubator.snapshots(), LidLift.LIFT_PX);

        double[] lifted = incubator.drawn("cover", top);
        assertEquals(top[0], lifted[0], EPSILON);
        assertEquals(top[1] + 16, lifted[1], EPSILON);
        assertEquals(top[2], lifted[2], EPSILON);
    }

    /** Past the view distance the frame has no pose data, and the leaves must follow it there. */
    @Test
    void theLeavesOfAnEmptyNestHideAlsoWithNoPoseData() throws IOException {
        assertTrue(leavesHide(false));
        assertEquals(false, leavesHide(true));
    }

    private static boolean leavesHide(boolean bedded) throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        IncubatorRenderer renderer = renderer();
        var state = renderState();
        state.addGeckolibData(IncubatorRenderer.BEDDED, bedded);
        var pass = pass(renderer, incubator, state);
        pass.addBoneUpdater(renderer::adjustModelBonesForRender);
        renderer.adjustRenderPose(pass);

        AtomicBoolean hidden = new AtomicBoolean();
        pass.renderPosed(() -> {
            var leaves = incubator.model.getBone("bedding").orElseThrow().frameSnapshot;
            hidden.set(leaves != null && leaves.isHidden());
        });
        return hidden.get();
    }

    private static IncubatorRenderer renderer() {
        // Neither the pose nor the bones need the client's model resolvers.
        return new IncubatorRenderer(
                new BlockEntityRendererProvider.Context(
                        null, null, null, null, null, null, null, null));
    }

    private static RenderPassInfo<BlockEntityRenderState> pass(
            IncubatorRenderer renderer, BakedIncubator incubator, BlockEntityRenderState state) {
        return new RenderPassInfo<>(
                renderer, state, new PoseStack(), incubator.model, null, true) {};
    }

    // The game supplies this map through a mixin. Common tests have no mixins.
    private static BlockEntityRenderState renderState() {
        return new BlockEntityRenderState() {
            private final Map<DataTicket<?>, Object> data = new HashMap<>();

            @Override
            public Map<DataTicket<?>, Object> getDataMap() {
                return data;
            }
        };
    }
}
