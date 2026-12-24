package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.world.level.pathfinder.PathType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The prices of water and fire. No config file is loaded, so each config price is its default. */
class PathCostsTest {
    private static final double EXACT = 1.0E-4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void anAnimalWithNoGeneHasThePricesOfTheConfig() {
        PathCosts costs = costs(1, 1);
        assertEquals(1, costs.priceOf(PathType.BREACH), EXACT);
        assertEquals(8, costs.priceOf(PathType.WATER), EXACT);
        assertEquals(8, costs.priceOf(PathType.WATER_BORDER), EXACT);
        assertEquals(8, costs.priceOf(PathType.FIRE_IN_NEIGHBOR), EXACT);
        assertEquals(0, costs.priceOf(PathType.WALKABLE), EXACT);
    }

    @Test
    void underwaterCapacityLowersTheSwimPrice() {
        assertEquals(3.5556, costs(2.25, 1).swim(), EXACT);
        assertEquals(16, costs(0.5, 1).swim(), EXACT);
        assertEquals(32, costs(0.1, 1).swim(), EXACT);
        assertEquals(32, costs(0, 1).swim(), EXACT);
        assertEquals(1, costs(0.1, 1).wade(), EXACT);
        assertEquals(8, costs(0.1, 1).dangerFire(), EXACT);
    }

    @Test
    void heatResistanceNeverOpensLava() {
        PathCosts costs = costs(1, 1.0E60);
        assertTrue(costs.priceOf(PathType.LAVA) < 0);
        assertTrue(costs.priceOf(PathType.FIRE_IN_NEIGHBOR) > 0);
        assertEquals(4, costs(1, 2).dangerFire(), EXACT);
        assertEquals(8, costs(1, 2).swim(), EXACT);
    }

    @Test
    void aTiredAnimalOnLandHasNoSwimCells() {
        assertTrue(PathCosts.closesSwimWater(true, Mode.LAND));
        assertTrue(PathCosts.closesSwimWater(true, Mode.WADE));
        assertFalse(PathCosts.closesSwimWater(true, Mode.SWIM));
        assertFalse(PathCosts.closesSwimWater(false, Mode.LAND));
    }

    private static PathCosts costs(double underwaterCapacity, double heatResistance) {
        return PathCosts.of(NublarConfig.species(), underwaterCapacity, heatResistance);
    }
}
