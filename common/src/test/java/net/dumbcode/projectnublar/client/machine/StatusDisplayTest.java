package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Which machines show a status panel, how it fades and scales with distance, and how much
 * of each bar is filled.
 */
class StatusDisplayTest {
    private static final double EPSILON = 1.0E-6;

    @Test
    void eightBlocksShowsAndNineDoesNot() {
        assertTrue(StatusDisplay.visible(64.0, 8, true, true), "8 blocks away at range 8");
        assertFalse(StatusDisplay.visible(81.0, 8, true, true), "9 blocks away at range 8");
    }

    @Test
    void offShowsNothing() {
        assertFalse(StatusDisplay.visible(0.0, 8, false, true));
        assertFalse(StatusDisplay.visible(64.0, 32, false, true));
    }

    @Test
    void anUnfinishedMachineShowsNoPanel() {
        assertFalse(StatusDisplay.visible(0.0, 8, true, false), "a base alone, close by");
        assertFalse(StatusDisplay.visible(64.0, 32, true, false), "a base alone, in range");
    }

    @Test
    void barPixelsClamp() {
        assertEquals(0, StatusDisplay.barPixels(-0.1F, 40));
        assertEquals(20, StatusDisplay.barPixels(0.5F, 40));
        assertEquals(40, StatusDisplay.barPixels(1.2F, 40));
    }

    @Test
    void thePanelDrawsOneBlockNearerButNeverPastHalfTheWay() {
        assertEquals(0.1, StatusDisplay.nearerShare(10), EPSILON);
        assertEquals(0.5, StatusDisplay.nearerShare(2), EPSILON);
        assertEquals(0.5, StatusDisplay.nearerShare(0.5), EPSILON);
        assertEquals(0.5, StatusDisplay.nearerShare(0), EPSILON);
    }

    @Test
    void thePanelIsOpaqueUpToThreeQuartersOfItsRange() {
        assertEquals(1.0, StatusDisplay.opacity(0.0, 12), EPSILON);
        assertEquals(1.0, StatusDisplay.opacity(9.0, 12), EPSILON);
        assertEquals(1.0, StatusDisplay.opacity(6.0, 8), EPSILON);
    }

    @Test
    void thePanelIsGoneAtItsRange() {
        assertEquals(0.0, StatusDisplay.opacity(12.0, 12), EPSILON);
        assertEquals(0.0, StatusDisplay.opacity(8.0, 8), EPSILON);
        assertEquals(0.0, StatusDisplay.opacity(13.0, 12), EPSILON);
    }

    @Test
    void theOpacityFallsEvenlyInTheLastQuarter() {
        assertEquals(0.75, StatusDisplay.opacity(9.75, 12), EPSILON);
        assertEquals(0.5, StatusDisplay.opacity(10.5, 12), EPSILON);
        assertEquals(0.25, StatusDisplay.opacity(11.25, 12), EPSILON);
        assertEquals(0.5, StatusDisplay.opacity(7.0, 8), EPSILON);
    }

    @Test
    void thePanelTextIsAtLeastSixPixelsFromTwoToTenBlocks() {
        StatusDisplay panel = processor();
        for (int fov : new int[] {70, 90, 110}) {
            double projection = 1 / Math.tan(Math.toRadians(fov / 2.0));
            for (int distance = 2; distance <= 10; distance++) {
                var camera = processorCamera(distance, fov);
                double scale = panel.scale(BlockPos.ZERO, camera, distance);
                double pixels = 5 * scale * 480 * projection / (2 * processorDepth(distance));
                assertEquals(6, pixels, 2.0E-6);
            }
        }
    }

    @Test
    void thePanelHasNoSizeStepOnAWalkFromOneToTwelveBlocks() {
        StatusDisplay panel = processor();
        for (int fov : new int[] {70, 90, 110}) {
            double previous = 0;
            for (int step = 100; step <= 1200; step++) {
                double distance = step / 100.0;
                // Keep the eye level and look at the panel throughout the walk.
                double across = Math.sqrt(distance * distance - .75 * .75);
                var camera = lookingAtPanel(fov, .5, 1.25, .5 - across, 0, 3.5, 1);
                double scale = panel.scale(BlockPos.ZERO, camera, distance);
                double clamped = Math.clamp(distance, 2, 10);
                double run = Math.sqrt(clamped * clamped - .75 * .75);
                double depth = Math.hypot(Math.hypot(run + .5, .5), 2.25);
                assertEquals(.005 * depth * Math.tan(Math.toRadians(fov / 2.0)), scale, EPSILON);
                if (step > 100) {
                    assertTrue(Math.abs(scale - previous) < .0001, "at " + distance);
                }
                previous = scale;
            }
        }
    }

    @Test
    void theIncubatorBoxFollowsThePanelAtTwoTenAndThirtyBlocks() {
        TestBootstrap.ensure();
        var machine = IncubatorMachine.DEFINITION;
        var panel = new StatusDisplay(new Font(null), machine.taskCount());
        panel.place(machine, Direction.NORTH);
        // Nine rows before the first text update. Include the model, raised lid and arm.
        var body = new AABB(-1.5, -.5, -1, 2, 3, 2);
        panel.buildBounds(BlockPos.ZERO, body);
        var near = incubatorBox(panel, 2, 90, 12);
        assertEquals(2.188664, near.maxX, EPSILON);
        assertEquals(4.645, near.maxY, EPSILON);
        var far = incubatorBox(panel, 10, 90, 12);
        assertEquals(8.025101, far.maxX, EPSILON);
        assertEquals(10.365, far.maxY, EPSILON);
        // Range 32 can still show this panel at 30. The usual range is 12.
        assertSame(far, incubatorBox(panel, 30, 90, 32));
        assertSame(body, incubatorBox(panel, 30, 90, 12));
        assertEquals(5.836437, incubatorBox(panel, 10, 70, 12).maxX, EPSILON);
        assertSame(near, incubatorBox(panel, 2, 90, 12));
    }

    private static AABB incubatorBox(StatusDisplay panel, double distance, int fov, int range) {
        var camera = lookingAtPanel(fov, .5, .5, .5 + distance, 0, 2.5, .5);
        return panel.bounds(BlockPos.ZERO, camera, range, true, true);
    }

    private static StatusDisplay processor() {
        TestBootstrap.ensure();
        var panel = new StatusDisplay(new Font(null), 1);
        panel.place(ProcessorMachine.DEFINITION, Direction.NORTH);
        return panel;
    }

    private static CameraRenderState processorCamera(double distance, int fov) {
        double across = Math.sqrt(distance * distance - 1.12 * 1.12);
        return lookingAtPanel(fov, .5, 1.62, .5 - across, 0, 3.5, 1);
    }

    private static CameraRenderState lookingAtPanel(int fov, double x, double y, double z,
            double targetX, double targetY, double targetZ) {
        var camera = new CameraRenderState();
        camera.pos = new Vec3(x, y, z);
        camera.viewRotationMatrix.setLookAt(0, 0, 0, (float) (targetX - x),
                (float) (targetY - y), (float) (targetZ - z), 0, 1, 0);
        camera.projectionMatrix.m11((float) (1 / Math.tan(Math.toRadians(fov / 2.0))));
        return camera;
    }

    // The Processor master is the front corner. Look at the bottom of the panel.
    private static double processorDepth(int distance) {
        double across = Math.sqrt(distance * distance - 1.12 * 1.12);
        return Math.hypot(Math.hypot(across + .5, .5), 3.5 - 1.62);
    }

    @Test
    void theSizeFactorStopsAtItsFloor() {
        StatusDisplay panel = processor();
        var near = processorCamera(1.5, 70);
        assertEquals(.010169, panel.scale(BlockPos.ZERO, near, 1.5), EPSILON);
    }

    @Test
    void theWidestPanelFitsTheServersSmokeAllowance() {
        StatusDisplay panel = processor();
        // The server reserves 66 font pixels on each side at 110 degrees.
        double[] halfWidths = {1.368929, 3.150048, 5.003594};
        for (int i = 0; i < halfWidths.length; i++) {
            int distance = 2 + 4 * i;
            var camera = processorCamera(distance, 110);
            double scale = panel.scale(BlockPos.ZERO, camera, distance);
            assertEquals(halfWidths[i], 66 * scale, 2.0E-6);
        }
    }
}
