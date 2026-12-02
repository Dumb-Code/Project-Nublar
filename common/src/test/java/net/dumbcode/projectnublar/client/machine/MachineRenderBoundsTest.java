package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The render box of a machine comes from its geo model's visible bounds, centred on the master
 * cell's bottom centre and turned to the machine's facing.
 */
class MachineRenderBoundsTest {
    private static final double EPSILON = 1.0E-6;
    private static final BlockPos MASTER = new BlockPos(0, 64, 0);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aTallMachineBoxCoversItsHeight() {
        AABB box = MachineRenderBounds.box(MASTER, Direction.NORTH, 3.0F, 2.5F, 0.0F, 0.75F, 0.0F);

        assertBox(new AABB(-1.0, 63.5, -1.0, 2.0, 66.0, 2.0), box, "north");
    }

    @Test
    void facingDoesNotMoveTheCentre() {
        AABB north = MachineRenderBounds.box(MASTER, Direction.NORTH, 3.0F, 2.5F, 0.0F, 0.75F,
                0.0F);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            AABB turned = MachineRenderBounds.box(MASTER, facing, 3.0F, 2.5F, 0.0F, 0.75F, 0.0F);
            assertBox(north, turned, facing.getName());
        }
    }

    @Test
    void theBoxHoldsTheMasterCell() {
        // The test machine's geo model: 2 wide, 3 high, offset 1.5 up.
        AABB box = MachineRenderBounds.box(MASTER, Direction.EAST, 2.0F, 3.0F, 0.0F, 1.5F, 0.0F);
        AABB cell = new AABB(MASTER);

        assertTrue(box.minX <= cell.minX && box.minY <= cell.minY && box.minZ <= cell.minZ
                && box.maxX >= cell.maxX && box.maxY >= cell.maxY && box.maxZ >= cell.maxZ,
                "the box " + box + " holds the master cell " + cell);
    }

    /**
     * The offset is in the geo model's axes: x toward the counter-clockwise side of the facing
     * (where the columns go, as GeckoLib draws model x mirrored), z toward the back.
     */
    @Test
    void anOffsetTurnsWithTheFacing() {
        assertCentre(-0.5, 0.5, Direction.NORTH, 1.0F, 0.0F);
        assertCentre(0.5, -0.5, Direction.EAST, 1.0F, 0.0F);
        assertCentre(1.5, 0.5, Direction.SOUTH, 1.0F, 0.0F);
        assertCentre(0.5, 1.5, Direction.WEST, 1.0F, 0.0F);

        assertCentre(0.5, 1.5, Direction.NORTH, 0.0F, 1.0F);
        assertCentre(-0.5, 0.5, Direction.EAST, 0.0F, 1.0F);
        assertCentre(0.5, -0.5, Direction.SOUTH, 0.0F, 1.0F);
        assertCentre(1.5, 0.5, Direction.WEST, 0.0F, 1.0F);
    }

    @Test
    void aVerticalFacingOrANegativeSizeIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> MachineRenderBounds.box(MASTER, Direction.UP, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        assertThrows(IllegalArgumentException.class,
                () -> MachineRenderBounds.box(MASTER, Direction.NORTH, -1.0F, 1.0F, 0.0F, 0.0F,
                        0.0F));
        assertThrows(IllegalArgumentException.class,
                () -> MachineRenderBounds.box(MASTER, Direction.NORTH, 1.0F, Float.NaN, 0.0F,
                        0.0F, 0.0F));
    }

    private static void assertCentre(double x, double z, Direction facing, float offsetX,
            float offsetZ) {
        AABB box = MachineRenderBounds.box(MASTER, facing, 1.0F, 1.0F, offsetX, 0.5F, offsetZ);
        String what = facing.getName() + " with offset " + offsetX + ", " + offsetZ;
        assertEquals(x, box.getCenter().x, EPSILON, what + ": centre x of " + box);
        assertEquals(64.5, box.getCenter().y, EPSILON, what + ": centre y of " + box);
        assertEquals(z, box.getCenter().z, EPSILON, what + ": centre z of " + box);
    }

    private static void assertBox(AABB expected, AABB actual, String what) {
        String message = what + ": expected " + expected + " but was " + actual;
        assertEquals(expected.minX, actual.minX, EPSILON, message);
        assertEquals(expected.minY, actual.minY, EPSILON, message);
        assertEquals(expected.minZ, actual.minZ, EPSILON, message);
        assertEquals(expected.maxX, actual.maxX, EPSILON, message);
        assertEquals(expected.maxY, actual.maxY, EPSILON, message);
        assertEquals(expected.maxZ, actual.maxZ, EPSILON, message);
    }
}
