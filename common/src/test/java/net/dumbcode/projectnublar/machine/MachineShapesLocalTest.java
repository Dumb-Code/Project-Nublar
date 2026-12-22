package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A click on a turned machine reaches the same part of the north-facing model. */
class MachineShapesLocalTest {
    private static final BlockPos MASTER = new BlockPos(17, -60, -9);
    private static final Vec3 ORIGIN = Vec3.atLowerCornerOf(MASTER);
    private static final double EPSILON = 1.0E-9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aPointInTheMasterCellOfANorthMachineIsItself() {
        Vec3 point = new Vec3(0.25, 0.75, 0.125);
        Vec3 local = MachineShapes.toLocal(ORIGIN.add(point), MASTER, Direction.NORTH);
        assertEquals(0.0, point.distanceTo(local), EPSILON);
    }

    @Test
    void forEachFacingAPointInATurnedPartBoxMapsIntoTheNorthBox() {
        for (MachinePart part : SequencerMachine.DEFINITION.parts()) {
            List<AABB> boxes = part.shape().toAabbs();
            assertFalse(boxes.isEmpty(), part.name());
            for (AABB north : boxes) {
                Map<Direction, VoxelShape> turned = Shapes.rotateHorizontal(Shapes.create(north));
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    Vec3 hit = ORIGIN.add(turned.get(facing).bounds().getCenter());
                    Vec3 local = MachineShapes.toLocal(hit, MASTER, facing);
                    String where = part.name() + " facing " + facing + " at " + north;
                    assertTrue(north.contains(local), where);
                    assertEquals(0.0, north.getCenter().distanceTo(local), EPSILON, where);
                }
            }
        }
    }
}
