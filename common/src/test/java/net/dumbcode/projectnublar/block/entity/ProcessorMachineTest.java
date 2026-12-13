package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.Locale;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The outline of the whole Processor stays cheap to draw (F1.4b Task 15). Vanilla draws the outline
 * of the block under the crosshair in each frame, and each cell's shape is the whole machine. Its
 * edge walk ({@code DiscreteVoxelShape.forAllEdges}) visits every point of the shape's grid: one
 * plane per distinct coordinate on each axis. Two planes closer than a tenth of a pixel draw as one
 * line, so they only add cost.
 */
class ProcessorMachineTest {
    private static final MachineDefinition DEFINITION = ProcessorMachine.DEFINITION;

    /** A tenth of a texture pixel, in blocks. */
    private static final double TENTH_PIXEL = 1.0 / 160.0;

    /**
     * The grid points that the assembled Processor's outline may have. It was 26 x 23 x 17 = 10,166
     * before Task 15 (2.0 ms of walk per frame on the test PC) and is 17 x 17 x 14 = 4,046 after it
     * (0.72 ms).
     */
    private static final int MAX_GRID_POINTS = 4_100;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static VoxelShape wholeMachine() {
        return new MachineShapes(DEFINITION)
                .cellShape(DEFINITION.fullPartsMask(), Direction.NORTH, 0);
    }

    @Test
    void theOutlineGridStaysWithinItsBudget() {
        VoxelShape shape = wholeMachine();
        int x = shape.getCoords(Direction.Axis.X).size();
        int y = shape.getCoords(Direction.Axis.Y).size();
        int z = shape.getCoords(Direction.Axis.Z).size();
        int points = x * y * z;
        assertTrue(
                points <= MAX_GRID_POINTS,
                String.format(
                        Locale.ROOT,
                        "the outline grid is %d x %d x %d = %d points, more than %d",
                        x,
                        y,
                        z,
                        points,
                        MAX_GRID_POINTS));
    }

    @Test
    void noTwoOutlinePlanesAreCloserThanATenthOfAPixel() {
        VoxelShape shape = wholeMachine();
        for (Direction.Axis axis : Direction.Axis.values()) {
            DoubleList coords = shape.getCoords(axis);
            for (int i = 1; i < coords.size(); i++) {
                double gap = coords.getDouble(i) - coords.getDouble(i - 1);
                assertTrue(
                        gap >= TENTH_PIXEL,
                        String.format(
                                Locale.ROOT,
                                "the %s planes %s and %s are %.3f px apart",
                                axis,
                                coords.getDouble(i - 1),
                                coords.getDouble(i),
                                gap * 16.0));
            }
        }
    }
}
