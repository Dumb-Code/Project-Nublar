package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the assembled outline, closed windows and slot contract. */
class EggPrinterMachineTest {
    private static final MachineDefinition DEFINITION = EggPrinterMachine.DEFINITION;

    /** A tenth of a texture pixel, in blocks. */
    private static final double TENTH_PIXEL = 1.0 / 160.0;

    private static final int MAX_GRID_POINTS = 200;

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

    @Test
    void eachPartShapeHasItsBoxes() {
        checkPart(
                0,
                4,
                List.of(
                        Shapes.box(-0.5, 0, 0, 0.5, 0.125, 1),
                        Shapes.box(0.5, 0, -0.125, 0.8125, 0.25, 1),
                        Shapes.box(-0.8125, 0, -0.125, -0.5, 0.25, 1),
                        Shapes.box(-0.5, 0, -0.0625, 0.5, 0.25, 0)));
        checkPart(1, 1, List.of(Shapes.box(-0.5, 0.875, 0.4375, 0.5, 1, 0.5625)));
        checkPart(2, 1, List.of(Shapes.box(-0.5, 0.125, 0, 0.5, 0.25, 0.875)));
        checkPart(
                3,
                6,
                List.of(
                        Shapes.box(0.5, 0.25, -0.125, 0.8125, 1, 1),
                        Shapes.box(-0.8125, 0.25, -0.125, -0.5, 1, 1),
                        Shapes.box(-0.5, 0.125, 0.875, 0.5, 1, 1),
                        Shapes.box(-0.5, 0.25, -0.0625, 0.5, 0.875, 0),
                        Shapes.box(-0.5, 0.875, -0.0625, 0.5, 1.0625, 0.0625),
                        Shapes.box(-0.5, 1, 0.0625, 0.5, 1.0625, 1)));
    }

    private static void checkPart(int index, int count, List<VoxelShape> boxes) {
        // Vanilla can merge adjoining boxes. Compare the volume of the entire union.
        assertEquals(count, EggPrinterMachine.boxes(index).size());
        VoxelShape expected = boxes.stream().reduce(Shapes::or).orElseThrow();
        VoxelShape actual = DEFINITION.parts().get(index).shape();
        assertFalse(Shapes.joinIsNotEmpty(expected, actual, BooleanOp.NOT_SAME), "part " + index);
    }

    @Test
    void theBaseNeedsNoPartAndEachOtherPartNeedsOnlyTheBase() {
        assertEquals(4, DEFINITION.parts().size());
        for (int i = 0; i < 4; i++) {
            assertEquals(i == 0 ? 0 : 1, DEFINITION.parts().get(i).requiresMask());
        }
    }

    @Test
    void theGlassBoxesLieOnTheOutsideOfTheBodyShape() {
        VoxelShape body = DEFINITION.parts().get(3).shape();
        for (double x : List.of(-0.37, 0.37)) {
            checkSurface(body, new Vec3(x, 0.75, -0.0625), new Vec3(0, 0, 0.001));
            checkSurface(body, new Vec3(x, 0.95, -0.0625), new Vec3(0, 0, 0.001));
            checkSurface(body, new Vec3(x, 1.0625, 0.5), new Vec3(0, -0.001, 0));
        }
    }

    private static void checkSurface(VoxelShape body, Vec3 face, Vec3 inward) {
        assertTrue(EggPrinterMachine.isGlass(face));
        assertTrue(body.toAabbs().stream().anyMatch(box -> box.contains(face.add(inward))));
        assertFalse(body.toAabbs().stream().anyMatch(box -> box.contains(face.subtract(inward))));
    }

    @Test
    void aPointOnTheLidFrameIsBody() {
        assertFalse(EggPrinterMachine.isGlass(new Vec3(0.39, 0.75, -0.0625)));
        assertFalse(EggPrinterMachine.isGlass(new Vec3(0, 1.0625, 0.9)));
    }

    @Test
    void aPointOnEachWindowIsGlass() {
        assertTrue(EggPrinterMachine.isGlass(new Vec3(0, 0.7, -0.063)));
        assertTrue(EggPrinterMachine.isGlass(new Vec3(0, 0.95, -0.0625)));
        assertTrue(EggPrinterMachine.isGlass(new Vec3(0, 1.0625, 0.5)));
    }

    @Test
    void theLayoutHasItsSixSlotsAtTheirPlaces() {
        var layout = EggPrinterMachine.LAYOUT;
        assertEquals(176, layout.width());
        assertEquals(230, layout.height());
        assertEquals(8, layout.inventoryX());
        assertEquals(148, layout.inventoryY());
        assertEquals(6, layout.slots().size());
        int[] x = {15, 15, 148, 148, 61, 99};
        int[] y = {110, 80, 60, 110, 104, 104};
        for (int i = 0; i < 6; i++) {
            assertEquals(x[i], layout.slots().get(i).x());
            assertEquals(y[i], layout.slots().get(i).y());
        }
    }

    @Test
    void entryIHasIndexI() {
        var slots = EggPrinterMachine.LAYOUT.slots();
        for (int i = 0; i < slots.size(); i++) {
            assertEquals(i, slots.get(i).index());
        }
    }
}
