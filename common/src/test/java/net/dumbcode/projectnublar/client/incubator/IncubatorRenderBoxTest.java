package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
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
    private static final Set<String> ARM =
            Set.of(
                    "RoboticHand1",
                    "RoboticHand2",
                    "RoboticHand3",
                    "RoboticHand4",
                    "RoboticHand5",
                    "RoboticHand6");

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
        LidLift opening = new LidLift(true, 100, 0);
        assertLifted(0, opening, 100);
        assertLifted(8, opening, 110);
        assertLifted(16, opening, 120);
        LidLift closing = new LidLift(false, 200, 20);
        assertLifted(16, closing, 200);
        assertLifted(8, closing, 210);
        assertLifted(0, closing, 220);
    }

    private static void assertLifted(double heightPx, LidLift lid, long gameTime)
            throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        EggsInNest nest = new EggsInNest();
        nest.samplePose(ArmEvent.AT_REST, lid, gameTime, 0);
        nest.poseBones(incubator.snapshots());

        double[] top = {16, 31.01, 0};
        double[] lifted = incubator.drawn("cover", top);
        assertEquals(top[0], lifted[0], EPSILON);
        assertEquals(top[1] + heightPx, lifted[1], EPSILON);
        assertEquals(top[2], lifted[2], EPSILON);
    }

    /** GeckoLib makes an object for each bone that a frame asks for. */
    @Test
    void anArmAtRestAsksForNoBone() throws IOException {
        EggsInNest nest = new EggsInNest();
        assertEquals(Set.of(), askedBones(nest, ArmEvent.AT_REST, LidLift.DOWN, 500));
        LidLift open = LidLift.settled(true);
        assertEquals(Set.of("cover"), askedBones(nest, ArmEvent.AT_REST, open, 500));

        // A return takes 65 ticks, and no sync tells the client that it is over.
        ArmEvent back = arm(ArmEvent.Kind.RETURN);
        assertEquals(ARM, askedBones(nest, back, LidLift.DOWN, 0));
        assertEquals(ARM, askedBones(nest, back, LidLift.DOWN, 64));
        assertEquals(Set.of(), askedBones(nest, back, LidLift.DOWN, 65));
        assertEquals(Set.of("cover"), askedBones(nest, back, open, 65));

        // A turn keeps its last pose until the next event comes.
        assertEquals(ARM, askedBones(nest, arm(ArmEvent.Kind.TURN), LidLift.DOWN, 0));
        assertEquals(ARM, askedBones(nest, arm(ArmEvent.Kind.TURN), LidLift.DOWN, 200));
    }

    private static Set<String> askedBones(
            EggsInNest nest, ArmEvent event, LidLift lid, long gameTime) throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        Set<String> asked = new HashSet<>();
        nest.samplePose(event, lid, gameTime, 0);
        nest.poseBones(name -> {
            asked.add(name);
            return incubator.snapshots().get(name);
        });
        return asked;
    }

    private static ArmEvent arm(ArmEvent.Kind kind) {
        HandPose grip = ArmSolver.grip(EggSpot.of(13.5F, 0, 80, 0, EggShapes.NORMAL));
        HandPose from = kind == ArmEvent.Kind.TURN ? HandPose.REST : grip;
        return new ArmEvent(kind, 0, 0, 1, from, grip, 15.99F, 0, 0);
    }

    /** Past the view distance the frame has no pose data, and the leaves must follow it there. */
    @Test
    void theLeavesOfAnEmptyNestHideAlsoWithNoPoseData()
            throws IOException, ReflectiveOperationException {
        assertTrue(leavesHide(false));
        assertFalse(leavesHide(true));
    }

    private static boolean leavesHide(boolean bedded)
            throws IOException, ReflectiveOperationException {
        BakedIncubator incubator = new BakedIncubator();
        IncubatorRenderer renderer = renderer();
        var state = renderState();
        renderer.setMolangQueryValues(machine(bedded), null, state, 0);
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

    /**
     * Returns an Incubator that knows only whether plant matter is in. It is made with no
     * constructor call, because the mod's blocks are not registered in a unit test.
     */
    private static IncubatorBlockEntity machine(boolean bedded)
            throws ReflectiveOperationException {
        // By name, because javac warns on a direct use of Unsafe.
        Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
        Field unsafe = unsafeType.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var machine =
                (IncubatorBlockEntity)
                        unsafeType
                                .getMethod("allocateInstance", Class.class)
                                .invoke(unsafe.get(null), IncubatorBlockEntity.class);
        Field leaves = IncubatorBlockEntity.class.getDeclaredField("bedded");
        leaves.setAccessible(true);
        leaves.setBoolean(machine, bedded);
        return machine;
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
