package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class PlacedEggRendererTest {
    private static final float EPSILON = 1.0E-6F;

    @Test
    void aLargeShellStandsOnTheGroundWithItsScale() {
        // The item in display context NONE starts half a block below the origin.
        var bounds = new AABB(-0.15625, -0.5, -0.15625, 0.15625, -0.1, 0.15625);
        var placed = new Matrix4f();
        PlacedEggRenderer.placeShell(placed, bounds, 1.5F);
        assertEquals(0, placed.transformPosition(new Vector3f(0, -0.5F, 0)).y, EPSILON);
        assertEquals(0.6F, placed.transformPosition(new Vector3f(0, -0.1F, 0)).y, EPSILON);
        assertEquals(0.46875F, placed.transformDirection(new Vector3f(0.3125F, 0, 0)).x, EPSILON);
        assertEquals(0.46875F, placed.transformDirection(new Vector3f(0, 0, 0.3125F)).z, EPSILON);
    }
}
