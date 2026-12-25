package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Vent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** World positions and initial velocities for fixed samples from the three smoke vents. */
class AdvancedGeneratorSmokeTest {
    private static final double EPSILON = 1.0E-9;
    private final BlockPos core = new BlockPos(10, 64, -20);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theRoofPuffRisesFromTheTurnedVent() {
        var roof = AdvancedGeneratorCells.vent(Vent.ROOF);
        Vec3 corner = new Vec3(1, -0.5, -1);
        assertVector(
                11.5625,
                66.00625,
                -20.0625,
                AdvancedGeneratorSmoke.startPoint(core, Direction.NORTH, roof, corner));
        assertVector(0, 0.04, 0, AdvancedGeneratorSmoke.velocity(Direction.NORTH, roof, 0.04));

        Vec3 edge = new Vec3(-0.5, 0.5, 1);
        assertVector(
                10.375,
                66.00625,
                -19.71875,
                AdvancedGeneratorSmoke.startPoint(core, Direction.WEST, roof, edge));
        assertVector(0, 0.07, 0, AdvancedGeneratorSmoke.velocity(Direction.WEST, roof, 0.07));
    }

    @Test
    void theRightPuffTurnsWithTheMachineAtTheChosenSpeed() {
        var right = AdvancedGeneratorCells.vent(Vent.RIGHT);
        Vec3 edge = new Vec3(1, -0.5, 1);
        assertVector(
                11.88125,
                65.0625,
                -22.375,
                AdvancedGeneratorSmoke.startPoint(core, Direction.NORTH, right, edge));
        assertVector(
                0.056631501382,
                0.019821025484,
                0,
                AdvancedGeneratorSmoke.velocity(Direction.NORTH, right, 0.06));

        Vec3 corner = new Vec3(-0.5, 1, -1);
        assertVector(
                7.4375,
                65.71875,
                -20.88125,
                AdvancedGeneratorSmoke.startPoint(core, Direction.WEST, right, corner));
        assertVector(
                0,
                0.019821025484,
                -0.056631501382,
                AdvancedGeneratorSmoke.velocity(Direction.WEST, right, 0.06));
    }

    @Test
    void theLeftPuffTravelsOutwardOnTheOppositeSide() {
        var left = AdvancedGeneratorCells.vent(Vent.LEFT);
        assertVector(
                10.11875,
                65.28125,
                -22.46875,
                AdvancedGeneratorSmoke.startPoint(core, Direction.NORTH, left, Vec3.ZERO));
        assertVector(
                -0.056631501382,
                0.019821025484,
                0,
                AdvancedGeneratorSmoke.velocity(Direction.NORTH, left, 0.06));
    }

    private static void assertVector(double x, double y, double z, Vec3 actual) {
        assertEquals(x, actual.x(), EPSILON, "x");
        assertEquals(y, actual.y(), EPSILON, "y");
        assertEquals(z, actual.z(), EPSILON, "z");
    }
}
