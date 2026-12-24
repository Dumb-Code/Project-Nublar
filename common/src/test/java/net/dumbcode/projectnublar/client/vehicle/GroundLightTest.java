package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.Footprint;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.LightPool;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGround;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The light of the lamps on the tops of real blocks: which tops get it, how much, and where the
 * picture lies on them in a frame. The road of every test is stone with its top at 64, and it runs
 * to the south, along z.
 */
class GroundLightTest {
    /** The strength of the headlights on the road: 0.30 as a colour channel, 76 of 255. */
    private static final double FULL = 76.0 / 255.0;

    /** One step of a colour channel. */
    private static final double STEP = 1.0 / 255.0;

    private static final double EXACT = 1.0E-4;
    private static final int GROUND = 64;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // ---- Which tops, and where the picture lies on them ----

    @Test
    void aFlatRoadGivesOneQuadPerColumnAtEveryYawForBothVehicles() {
        for (VehicleKind kind : VehicleKind.values()) {
            int most = 0;
            for (float yaw = -180.0F; yaw < 180.0F; yaw += 7.5F) {
                Car car = new Car(kind, new World(), 0.3, 0.7, yaw);
                car.tick();
                List<Quad> quads = car.road(1.0F);
                most = Math.max(most, quads.size());
                assertEveryLitColumnHasOneQuad(car, quads, 1.0F, z -> GROUND);
            }
            assertTrue(most > 400 && most <= 640, kind + " has " + most);
        }
    }

    /**
     * Checks each column whose middle has a strength above 0.02 at the drawn place of a car.
     *
     * @param topAtZ the height of the road, which is the same from side to side
     */
    private static void assertEveryLitColumnHasOneQuad(
            Car car, List<Quad> quads, float partial, IntUnaryOperator topAtZ) {
        Map<Long, Integer> count = new HashMap<>();
        for (Quad quad : quads) {
            long column = quad.column();
            count.merge(column, 1, Integer::sum);
            assertEquals(topAtZ.applyAsInt(BlockPos.getZ(column)), quad.top(), EXACT);
        }
        for (int x = -50; x <= 50; x++) {
            for (int z = -50; z <= 50; z++) {
                int found = count.getOrDefault(BlockPos.asLong(x, 0, z), 0);
                boolean lit = car.strength(x + 0.5, z + 0.5, partial) > 0.02;
                assertTrue(lit ? found == 1 : found <= 1, found + " quads at " + x + ", " + z);
            }
        }
    }

    @Test
    void theUvOfACornerIsItsPlaceInTheCarsFrameAtThePartialTick() {
        Car car = new Car(VehicleKind.JEEP, new World(), 0.0, 0.0, 0.0F);
        car.tick();
        car.driveTo(0.0, 1.4, 0.0F);
        // Halfway through the tick the lamps are at z 0.7 + 2.38. The corner at x 3, z 20 is 16.92
        // blocks ahead of them and 3 to the left: (3 + 8) ÷ 16 and (16.92 + 2) ÷ 38.
        Corner corner = cornerAt(car.road(0.5F), 3.0, 20.0);
        assertEquals(0.6875, corner.u, EXACT);
        assertEquals(0.497_895, corner.v, EXACT);
        // At the end of the tick it is 0.7 blocks nearer.
        assertEquals(0.479_474, cornerAt(car.road(1.0F), 3.0, 20.0).v, EXACT);

        // With the nose to the east, south is to the right.
        Car east = new Car(VehicleKind.TRUCK, new World(), 0.0, 0.0, -90.0F);
        east.tick();
        Corner beside = cornerAt(east.road(1.0F), 11.0, 2.0);
        assertEquals((-2.0 + 8.0) / 16.0, beside.u, EXACT);
        assertEquals((11.0 - 1.37 + 2.0) / 38.0, beside.v, EXACT);

        // Behind the truck: 2 blocks behind its lamps of 3.5 blocks of shine, 2 to the left.
        Corner behind = cornerAt(east.shine(1.0F), -12.0, -2.0);
        assertEquals((2.0 + 3.0) / 6.0, behind.u, EXACT);
        assertEquals(((12.0 - 10.04) / 3.5 + 0.3) / 1.4, behind.v, EXACT);
    }

    @Test
    void aTurnOfTenDegreesInATickLeavesNoColumnOut() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (float yaw : new float[] {0.0F, 37.0F, 135.0F}) {
                Car car = new Car(kind, new World(), 0.3, 0.7, yaw);
                car.tick();
                car.driveTo(
                        0.3 + VehicleSpec.offsetX(1.75, 0.0, yaw),
                        0.7 + VehicleSpec.offsetZ(1.75, 0.0, yaw),
                        yaw + 10.0F);
                for (float partial = 0.0F; partial <= 1.0F; partial += 0.125F) {
                    assertEveryLitColumnHasOneQuad(car, car.road(partial), partial, z -> GROUND);
                }
            }
        }
    }

    @Test
    void theQuadsFaceUp() {
        Car car = new Car(VehicleKind.JEEP, new World(), 0.3, 0.7, 20.0F);
        car.tick();
        List<Quad> quads = car.road(1.0F);
        assertEveryLitColumnHasOneQuad(car, quads, 1.0F, z -> GROUND);
        for (Quad quad : quads) {
            Corner a = quad.corners[0];
            Corner b = quad.corners[1];
            Corner c = quad.corners[2];
            // The game draws a face whose corners go round to the left for the one who looks at it.
            double up = (b.z - a.z) * (c.x - b.x) - (b.x - a.x) * (c.z - b.z);
            assertEquals(1.0, up, EXACT);
        }
    }

    // ---- Hills, steps, walls and roofs ----

    @Test
    void onAClimbOfOneInTwoTheRoadIsLitTwentyBlocksAheadAndTheRoadBehindAWallIsNot() {
        for (VehicleKind kind : VehicleKind.values()) {
            Car car = new Car(kind, World.climb(), 0.5, 40.0, 0.0F);
            car.tick();
            assertEquals(26.0, car.motion.pitchDegrees(), 2.0);
            assertEquals(0.30, car.light(4.0), 0.01);
            assertEquals(0.30, car.light(12.0), 0.01);
            assertEquals(0.205, car.light(20.0), 0.01);

            World walled = World.climb();
            int wall = (int) car.ahead(8.0);
            walled.fill(-30, 0, wall, 30, World.climbCell(wall) + 3, wall, Blocks.STONE);
            Car stopped = new Car(kind, walled, 0.5, 40.0, 0.0F);
            stopped.tick();
            assertEquals(0.30, stopped.light(5.0), 0.01);
            for (double ahead = 9.0; ahead < 34.0; ahead += 0.5) {
                assertEquals(0.0, stopped.light(ahead), EXACT, "at " + ahead);
            }
        }
    }

    @Test
    void onADescentOfOneInTwoTheRoadIsLitTwentyBlocksAhead() {
        for (VehicleKind kind : VehicleKind.values()) {
            // The nose looks to the north, down the climb.
            Car car = new Car(kind, World.climb(), 0.5, 80.0, 180.0F);
            car.tick();
            assertEquals(-26.0, car.motion.pitchDegrees(), 2.0);
            assertEquals(0.30, car.light(4.0), 0.01);
            assertEquals(0.30, car.light(12.0), 0.01);
            assertEquals(0.205, car.light(20.0), 0.01);
        }
    }

    @Test
    void aHumpAndAKerbOfOneBlockDarkenNothing() {
        for (VehicleKind kind : VehicleKind.values()) {
            World hump = new World().fill(-20, 64, 12, 20, 64, 12, Blocks.STONE);
            World kerbUp = new World().fill(-20, 64, 9, 20, 64, 60, Blocks.STONE);
            World kerbDown = new World().fill(-20, 63, 9, 20, 63, 60, Blocks.AIR);
            assertNoColumnIsDarker(new Car(kind, hump, 0.5, 0.5, 0.0F), z -> z == 12 ? 65 : 64);
            assertNoColumnIsDarker(new Car(kind, kerbUp, 0.5, 0.5, 0.0F), z -> z >= 9 ? 65 : 64);
            assertNoColumnIsDarker(new Car(kind, kerbDown, 0.5, 0.5, 0.0F), z -> z >= 9 ? 63 : 64);
        }
    }

    @Test
    void onAFlatRoadNoColumnIsInShade() {
        for (VehicleKind kind : VehicleKind.values()) {
            assertNoColumnIsDarker(new Car(kind, new World(), 0.5, 0.5, 30.0F), z -> GROUND);
        }
    }

    /** Checks that each column of the road that the lamps reach has its light, and all of it. */
    private static void assertNoColumnIsDarker(Car car, IntUnaryOperator topAtZ) {
        car.tick();
        assertEveryLitColumnHasOneQuad(car, car.road(1.0F), 1.0F, topAtZ);
        assertNoColumnIsDarker(car);
    }

    /** Checks that each piece of the road that is drawn has all of its light. */
    private static void assertNoColumnIsDarker(Car car) {
        for (Quad quad : car.road(1.0F)) {
            for (Corner corner : quad.corners) {
                assertEquals(FULL, corner.alpha, EXACT, "at " + corner.x + ", " + corner.z);
            }
        }
    }

    @Test
    void theRoadBehindAWallIsDarkAndTheRoadBesideAWallIsWhole() {
        for (VehicleKind kind : VehicleKind.values()) {
            World world = new World().fill(3, 64, -10, 3, 66, 60, Blocks.STONE);
            Car car = new Car(kind, world, 0.0, 0.5, 0.0F);
            car.tick();
            for (Quad quad : car.road(1.0F)) {
                // Neither the top of the wall nor the ground behind it has light.
                assertTrue(quad.corners[0].x < 3.0, "light at x " + quad.corners[0].x);
                for (Corner corner : quad.corners) {
                    assertEquals(FULL, corner.alpha, EXACT);
                }
            }
        }
    }

    /** The lamps are 1.4 blocks up: a bright strip on a wall would look as if light leaks out. */
    @Test
    void theTopOfAWallIsDarkAndAStepOfTheRoadIsLit() {
        double[] expected = {1.0, 0.376, 0.0, 0.0, 0.0};
        for (VehicleKind kind : VehicleKind.values()) {
            for (int high = 1; high <= 5; high++) {
                World world = new World().fill(-20, 64, 10, 20, 63 + high, 10, Blocks.STONE);
                Car car = new Car(kind, world, 0.5, 0.5, 0.0F);
                car.tick();
                double most = 0.0;
                for (Quad quad : car.road(1.0F)) {
                    if (quad.top() > GROUND + 0.5) {
                        most = Math.max(most, quad.corners[0].alpha);
                    }
                }
                // The lamps of the truck are 0.07 lower: at 2 blocks it has 0.32.
                double off = high == 2 ? 0.02 : EXACT;
                assertEquals(FULL * expected[high - 1], most, off, kind + ", " + high + " high");
            }
        }
    }

    /** Two terraces down, and a wall far to the side. The edges of the terraces darken nothing. */
    @Test
    void onlyWhatStandsAboveTheLampsThrowsAShade() {
        World world =
                new World()
                        .fill(-30, 62, 5, 30, 63, 60, Blocks.AIR)
                        .fill(-30, 60, 16, 30, 61, 60, Blocks.AIR)
                        .fill(-6, 62, 14, -5, 66, 15, Blocks.STONE);
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        // 2 blocks down seven eighths of the light, 4 blocks down five eighths.
        assertEquals(0.2625, car.light(9.0), 0.01);
        assertEquals(0.1875, car.lightAt(0.5, 17.5, 1.0F) / car.strengthAhead(14.62), 0.01);
    }

    /** The road goes up the bank and down again in steps of 1, so nothing of it is a wall. */
    @Test
    void theRoadBehindABankOfStepsIsDark() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (int high : new int[] {3, 5, 8}) {
                Car car = new Car(kind, new World(bank(high, Blocks.DIRT)), 0.5, 0.5, 0.0F);
                car.tick();
                assertEquals(0.30, car.light(4.0), 0.01);
                // The near side of the bank is lit.
                assertTrue(car.light(8.0) > 0.2, kind + " has " + car.light(8.0));
                // Behind the top, 14 blocks ahead at 3 and 18 at 8, lies the foot of the bank.
                for (double ahead = high == 8 ? 20.0 : 16.0; ahead < 34.0; ahead += 0.5) {
                    assertEquals(0.0, car.light(ahead), 0.005, high + " high, at " + ahead);
                }
            }
        }
    }

    /** A bank across the road from z 9 on, one block up per block and down again. */
    private static Land bank(int high, Block block) {
        return (x, y, z) -> {
            int top = Math.clamp(Math.min(z - 8, 2 * high + 9 - z), 0, high);
            Block found = y < GROUND ? Blocks.STONE : y < GROUND + top ? block : Blocks.AIR;
            return found.defaultBlockState();
        };
    }

    /** The plane of the car then goes over the wall, as that of a car that drives up to a hill. */
    @Test
    void theRoadBehindAWallStaysDarkWhileAKerbLiftsTheNose() {
        for (VehicleKind kind : VehicleKind.values()) {
            World world = new World().fill(-20, 64, 10, 20, 65, 10, Blocks.STONE);
            Car car = new Car(kind, world, 0.5, 0.5, 0.0F);
            car.tilt(17.0, 0.0);
            car.tick();
            assertEquals(0.30, car.light(4.0), 0.01);
            for (double ahead = 12.0; ahead < 34.0; ahead += 0.5) {
                assertEquals(0.0, car.light(ahead), EXACT, kind + " at " + ahead);
            }
        }
    }

    /** As the real light: what a player sees through does not stop it. */
    @Test
    void glassAndLeavesThrowNoShade() {
        World glass = new World().fill(-20, 64, 10, 20, 66, 10, Blocks.GLASS);
        World tower = new World().fill(-20, 64, 10, 20, 90, 10, Blocks.GLASS);
        World leaves = new World().fill(-20, 64, 10, 20, 66, 10, Blocks.OAK_LEAVES);
        World sill = new World().fill(-20, 64, 10, 20, 64, 10, Blocks.STONE);
        sill.fill(-20, 65, 10, 20, 66, 10, Blocks.GLASS);
        World underAStoneRoof = new World().fill(-20, 64, 10, 20, 66, 10, Blocks.GLASS);
        underAStoneRoof.fill(-20, 67, 10, 20, 69, 10, Blocks.STONE);
        World bank = new World(bank(5, Blocks.OAK_LEAVES));
        for (World world : List.of(glass, tower, leaves, sill, underAStoneRoof, bank)) {
            Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
            car.tick();
            assertEquals(0.265, car.light(16.0), 0.01);
            assertEquals(0.205, car.light(20.0), 0.01);
        }
    }

    /** Glass on a wall of stone: only the stone counts. */
    @Test
    void aWallEndsWhereItsGlassBegins() {
        World world = new World().fill(-20, 64, 10, 20, 65, 10, Blocks.STONE);
        world.fill(-20, 66, 10, 20, 69, 10, Blocks.GLASS);
        // The low wall behind it is higher than the shade of the stone and lower than that of the
        // glass.
        world.fill(-20, 64, 12, 20, 65, 12, Blocks.STONE);
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertEquals(0.0, car.light(12.0), EXACT);
        // 2 blocks up: (9 − 2) ÷ 8, and 0.43 as the top of a wall.
        assertEquals(0.376 * FULL, topAt(car.road(1.0F), 0, 12).corners[0].alpha, STEP);
    }

    /** The light meets the wall above its foot, which would let light through. */
    @Test
    void aWallOnAFootOfSlabsThrowsItsShade() {
        World world = new World().fill(-20, 64, 10, 20, 64, 10, Blocks.STONE_SLAB);
        world.fill(-20, 65, 10, 20, 67, 10, Blocks.STONE);
        for (VehicleKind kind : VehicleKind.values()) {
            Car car = new Car(kind, world, 0.5, 0.5, 0.0F);
            car.tick();
            assertEquals(0.30, car.light(4.0), 0.01);
            assertEquals(0.0, car.light(12.0), EXACT);
            assertEquals(0.0, car.light(20.0), EXACT);
        }
    }

    /** A wall with one open block under it is a wall all the same. The road under it is lit. */
    @Test
    void aWallWithAnOpenBlockAtItsFootThrowsItsShade() {
        World world = new World().fill(-20, 65, 10, 20, 67, 10, Blocks.STONE);
        for (VehicleKind kind : VehicleKind.values()) {
            Car car = new Car(kind, world, 0.5, 0.5, 0.0F);
            car.tick();
            assertEquals(0.30, car.light(4.0), 0.01);
            assertEquals(List.of(64.0), tops(car.road(1.0F), 0, 10));
            assertEquals(0.0, car.light(12.0), EXACT);
            assertEquals(0.0, car.light(20.0), EXACT);
        }
    }

    /** Glass and leaves may hang as low as that wall. A bridge hangs one block higher. */
    @Test
    void glassLeavesAndABridgeOverTheRoadThrowNoShade() {
        World glass = new World().fill(-20, 65, 10, 20, 67, 10, Blocks.GLASS);
        World leaves = new World().fill(-20, 65, 10, 20, 67, 10, Blocks.OAK_LEAVES);
        World bridge = new World().fill(-20, 66, 10, 20, 68, 14, Blocks.STONE);
        for (VehicleKind kind : VehicleKind.values()) {
            for (World world : List.of(glass, leaves, bridge)) {
                Car car = new Car(kind, world, 0.5, 0.5, 0.0F);
                car.tick();
                assertEquals(0.30, car.light(12.0), 0.01);
                assertEquals(0.205, car.light(20.0), 0.01);
            }
        }
    }

    private static Quad topAt(List<Quad> quads, int x, int z) {
        return quads.stream()
                .filter(quad -> quad.column() == BlockPos.asLong(x, 0, z))
                .findFirst()
                .orElseThrow();
    }

    /** A fence stops a cow and no light. */
    @Test
    void theRoadBehindAFenceOfThreeBlocksIsLit() {
        World world = new World();
        for (int x = -20; x <= 20; x++) {
            for (int y = 64; y <= 66; y++) {
                world.put(x, y, 10, fence());
            }
        }
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertEquals(0.30, car.light(12.0), 0.01);
        assertEquals(0.205, car.light(20.0), 0.01);
    }

    @Test
    void aRoadUnderABridgeGetsTheLightAndTheBridgeDoesNot() {
        for (VehicleKind kind : VehicleKind.values()) {
            World world = new World().fill(-20, 67, 8, 20, 67, 14, Blocks.STONE);
            Car car = new Car(kind, world, 0.5, 0.5, 0.0F);
            car.tick();
            assertNoColumnIsDarker(car);
            assertEveryLitColumnHasOneQuad(car, car.road(1.0F), 1.0F, z -> GROUND);
        }
    }

    /** The nose of a car dips on a kerb: the road on the viaduct is still the road. */
    @Test
    void aRoadOnAViaductKeepsItsLightWhenTheNoseDips() {
        World world = new World().fill(-40, 59, -60, 40, 62, 60, Blocks.AIR);
        for (double pitch : new double[] {0.0, -5.0, -11.0, -17.0}) {
            Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
            car.tilt(pitch, 0.0);
            car.tick();
            assertNoColumnIsDarker(car);
            assertEveryLitColumnHasOneQuad(car, car.road(1.0F), 1.0F, z -> GROUND);
        }
    }

    /** From the driver's seat a viaduct that turns, or one with a gap, goes on beyond the depth. */
    @Test
    void theRoadBeyondAGapIsLitAgain() {
        World world =
                new World()
                        .fill(-40, 54, -60, 40, 62, 60, Blocks.AIR)
                        .fill(-40, 63, 12, 40, 63, 14, Blocks.AIR);
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertEquals(0.0, car.lightAt(0.5, 13.5, 1.0F), EXACT);
        assertEquals(0.30, car.lightAt(0.5, 14.5 + 0.6, 1.0F), 0.01);
        assertEquals(0.205, car.light(20.0), 0.01);
    }

    /** Leaves hang 2 blocks over the lower ground, so only one block over the road before it. */
    @Test
    void theGroundUnderLowLeavesOneBlockDownIsLit() {
        World world =
                new World()
                        .fill(-30, 63, 8, 30, 63, 60, Blocks.AIR)
                        .fill(-30, 65, 8, 30, 67, 30, Blocks.OAK_LEAVES);
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertEquals(List.of(63.0), tops(car.road(1.0F), 0, 12));
        assertNoColumnIsDarker(car);
    }

    /** As a shadow of the game: a barrier has a shape and no picture. */
    @Test
    void aBlockThatNobodySeesGetsNoLight() {
        World world = new World().fill(0, 64, 10, 0, 64, 10, Blocks.BARRIER);
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertEquals(List.of(), tops(car.road(1.0F), 0, 10));
        assertEquals(List.of(64.0), tops(car.road(1.0F), 0, 11));
    }

    @Test
    void aSlabAndAStairGetTheirQuadsAtTheirOwnHeights() {
        World world = new World();
        world.put(0, 64, 10, Blocks.STONE_SLAB.defaultBlockState());
        world.put(
                0,
                64,
                12,
                Blocks.STONE_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.SOUTH));
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        List<Quad> quads = car.road(1.0F);
        assertEquals(List.of(64.5), tops(quads, 0, 10));
        assertEquals(List.of(64.5, 65.0), tops(quads, 0, 12));
        for (Quad quad : quads) {
            if (quad.column() == BlockPos.asLong(0, 0, 12) && quad.top() > 64.9) {
                // The high half of the stair is the south one.
                assertEquals(12.5, quad.corners[0].z, EXACT);
                assertEquals(13.0, quad.corners[1].z, EXACT);
            }
        }
        assertNoColumnIsDarker(car);
    }

    @Test
    void snowMudAndAFenceGetTheirQuadOnTheTopThatThePlayerSees() {
        World world = new World();
        world.put(0, 64, 8, Blocks.SNOW.defaultBlockState());
        world.put(0, 63, 10, Blocks.MUD.defaultBlockState());
        world.put(0, 64, 12, fence());
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        List<Quad> quads = car.road(1.0F);
        assertEquals(List.of(64.125), tops(quads, 0, 8));
        assertEquals(List.of(64.0), tops(quads, 0, 10));
        // Its rails stop a cow at 65.5, and the player sees them end at 65.
        assertEquals(65.0, tops(quads, 0, 12).getLast(), EXACT);
    }

    @Test
    void theGroundUnderAFenceGetsItsQuadToo() {
        World world = new World();
        world.put(0, 64, 10, fence());
        world.put(1, 64, 10, Blocks.OAK_FENCE.defaultBlockState());
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        List<Quad> quads = car.road(1.0F);
        assertEquals(List.of(64.0, 65.0), tops(quads, 0, 10));
        assertEquals(List.of(64.0, 65.0), tops(quads, 1, 10));
        assertNoColumnIsDarker(car);
    }

    private static BlockState fence() {
        return Blocks.OAK_FENCE
                .defaultBlockState()
                .setValue(FenceBlock.WEST, true)
                .setValue(FenceBlock.EAST, true);
    }

    /** Returns the tops of one column that have a quad, the lowest first. */
    private static List<Double> tops(List<Quad> quads, int x, int z) {
        List<Double> tops = new ArrayList<>();
        for (Quad quad : quads) {
            if (quad.column() == BlockPos.asLong(x, 0, z)) {
                tops.add(quad.top());
            }
        }
        tops.sort(Double::compare);
        return tops;
    }

    @Test
    void onATopNineBlocksBelowThePlaneAndTheLevelTheLightIsGone() {
        double[] expected = {1.0, 1.0, 0.875, 0.75, 0.625, 0.5, 0.375, 0.25, 0.125, 0.0};
        for (int depth = 1; depth <= 9; depth++) {
            World world = new World().fill(-30, 64 - depth, 6, 30, 63, 60, Blocks.AIR);
            Car car = new Car(VehicleKind.TRUCK, world, 0.5, 0.5, 0.0F);
            car.tick();
            assertEquals(0.30, car.light(3.0), 0.01);
            assertEquals(0.30 * expected[depth], car.light(10.0), 0.01, depth + " below");
        }
    }

    // ---- A vehicle that tilts and moves ----

    @Test
    void aKerbUnderTheCarChangesNothingOnAFlatRoad() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (double tilt : new double[] {-17.0, -9.0, 9.0, 17.0}) {
                Car car = new Car(kind, new World(), 0.5, 0.5, 0.0F);
                car.tilt(tilt, 0.0);
                car.tick();
                assertNoColumnIsDarker(car);
                Car leans = new Car(kind, new World(), 0.5, 0.5, 0.0F);
                leans.tilt(0.0, tilt);
                leans.tick();
                assertNoColumnIsDarker(leans);
            }
        }
    }

    @Test
    void inATunnelThreeHighATiltDoesNotPutTheLightOut() {
        for (double tilt : new double[] {-17.0, 0.0, 17.0}) {
            World world = new World().fill(-40, 67, -60, 40, 90, 60, Blocks.STONE);
            Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
            car.tilt(tilt, 0.0);
            car.tick();
            assertNoColumnIsDarker(car);
            assertEveryLitColumnHasOneQuad(car, car.road(1.0F), 1.0F, z -> GROUND);
        }
    }

    /** The nose still looks up from the climb, and the flat top of the hill lies ahead. */
    @Test
    void theTopOfAHillIsLitWhileTheCarIsOnTheWayUp() {
        World hill = World.climb().fill(-30, 72, 15, 30, 100, 90, Blocks.AIR);
        Car car = new Car(VehicleKind.JEEP, hill, 0.5, 10.0, 0.0F);
        car.tick();
        assertEquals(26.0, car.motion.pitchDegrees(), 2.0);
        // The top is at 72 and the car at 69: 2 to 3 blocks over its level, and far under its
        // plane. What lies between the two is where the car goes next.
        assertEquals(0.30, car.light(10.0), 0.01);
        assertEquals(0.205, car.light(20.0), 0.01);
    }

    /** Ground 7 blocks lower has a quarter of the light. A kerb of 3 ticks hardly changes that. */
    @Test
    void aKerbHardlyMovesTheLightOnLowerGround() {
        World world = new World().fill(-40, 57, 6, 40, 63, 60, Blocks.AIR);
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertEquals(0.075, car.light(12.0), 0.01);
        car.tilt(-9.0, 0.0);
        car.tick();
        car.tick();
        car.tick();
        assertTrue(car.light(12.0) < 0.17, "goes to " + car.light(12.0));
        // On a hill the car keeps its tilt, and the light comes.
        for (int tick = 0; tick < 40; tick++) {
            car.tick();
        }
        assertEquals(0.160, car.light(12.0), 0.01);
    }

    /** The plane of a car that levels out leaves a hill far ahead faster than its light fades. */
    @Test
    void aTopThatGoesOutOfReachFadesAndDoesNotVanish() {
        // A slope of 1 in 1 from z 18 on: from z 35 on it is 18 blocks up.
        World world =
                new World((x, y, z) ->
                        (y < GROUND + Math.clamp(z - 17, 0, 18) ? Blocks.STONE : Blocks.AIR)
                                .defaultBlockState());
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tilt(26.0, 0.0);
        car.tick();
        car.tilt(0.0, 0.0);
        for (double alpha : new double[] {0.24, 0.18, 0.12, 0.06, 0.0}) {
            car.tick();
            Quad edge = topAt(car.road(1.0F), 0, 35);
            assertEquals(82.0, edge.top(), EXACT);
            assertEquals(alpha, edge.corners[1].alpha, STEP);
        }
        car.tick();
        assertEquals(List.of(), tops(car.road(1.0F), 0, 35));
    }

    /** The road ahead of a fast car can come late. */
    @Test
    void aChunkThatArrivesBrightensAndDoesNotFlash() {
        World world = new World();
        world.unloadedFrom = 16;
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertEquals(0.30, car.lightAt(0.5, 14.5, 1.0F), 0.01);
        assertEquals(0.0, car.lightAt(0.5, 18.5, 1.0F), EXACT);
        world.unloadedFrom = Integer.MAX_VALUE;
        car.moveALittle();
        assertEquals(0.06, cornerAt(car.road(1.0F), 0.0, 18.0).alpha, STEP);
        car.moveALittle();
        assertEquals(0.12, cornerAt(car.road(1.0F), 0.0, 18.0).alpha, STEP);
    }

    /** A wall that somebody builds in one tick takes the light away in five. */
    @Test
    void aColumnChangesByAtMostAFifthOfItsShareInATick() {
        World world = new World();
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        world.fill(-20, 64, 8, 20, 66, 8, Blocks.STONE);
        double[] expected = {0.8, 0.6, 0.4, 0.2, 0.0, 0.0};
        double last = 1.0;
        for (double share : expected) {
            car.moveALittle();
            assertEquals(0.30 * last, car.lightAt(0.5, 14.5, 0.0F), 0.005);
            assertEquals(0.30 * share, car.lightAt(0.5, 14.5, 1.0F), 0.005);
            // The frames of the tick go from the one to the other.
            assertEquals(0.15 * (last + share), car.lightAt(0.5, 14.5, 0.5F), 0.005);
            last = share;
        }
    }

    /** The whole chain of a drive at top speed, with the real wheels and the real body. */
    @Test
    void overKerbsSlabsStairsAndHillsNoPlaceOfTheRoadFlickers() {
        for (VehicleKind kind : VehicleKind.values()) {
            assertNothingFlickers(kind, GroundLightTest::roughRoad);
            assertNothingFlickers(kind, GroundLightTest::steepHills);
        }
    }

    /** Checks that no piece of the road changes by more than a fifth of the light in a tick. */
    private static void assertNothingFlickers(VehicleKind kind, Land land) {
        Car car = new Car(kind, new World(land), 0.5, 6.0, 0.0F);
        car.tick();
        double worst = 0.0;
        for (int tick = 0; tick < 100; tick++) {
            Map<Long, Double> before = car.shares(1.0F);
            car.drive(1.4);
            Map<Long, Double> after = car.shares(1.0F);
            Set<Long> pieces = new HashSet<>(before.keySet());
            pieces.addAll(after.keySet());
            for (long piece : pieces) {
                double x = BlockPos.getX(piece) + 0.5;
                double z = BlockPos.getZ(piece) + 0.5;
                // A piece at the end of the picture comes and goes with the way of the car.
                if (Math.min(car.strength(x, z, 0.0F), car.strength(x, z, 1.0F)) > 0.1) {
                    double change =
                            after.getOrDefault(piece, 0.0) - before.getOrDefault(piece, 0.0);
                    worst = Math.max(worst, Math.abs(change));
                }
            }
        }
        assertTrue(worst <= 0.06 + STEP, kind + " changes by " + worst);
    }

    /** Hills of 20 blocks from foot to top, with steps of one block. */
    static BlockState steepHills(int x, int y, int z) {
        double top = Math.floor(5.0 * Math.sin(x * 0.10 + 1.0) + 5.0 * Math.cos(z * 0.13));
        return (y < GROUND + top ? Blocks.STONE : Blocks.AIR).defaultBlockState();
    }

    /** Kerbs of one block, slabs, a flight of stairs, and hills of 1 in 2 and 1 in 3. */
    static BlockState roughRoad(int x, int y, int z) {
        double top =
                switch (Math.floorMod(z, 100) / 10) {
                    case 1 -> 1.0;
                    case 2 -> z % 2 == 0 ? 0.5 : 0.0;
                    case 3 -> Math.min(z % 100 - 29, 6);
                    case 4 -> Math.max(6 - (z % 100 - 40) / 2 * 0.5 * 2, 1);
                    case 5 -> 1.0;
                    case 6 -> 1.0 + 0.5 * ((z % 100 - 60) / 3 * 2);
                    case 7 -> 7.0 - 0.5 * (z % 100 - 70);
                    case 8 -> 2.0;
                    default -> 0.0;
                };
        double above = GROUND + top - y;
        if (above >= 1.0) {
            return Blocks.STONE.defaultBlockState();
        }
        return above >= 0.5
                ? Blocks.STONE_SLAB.defaultBlockState()
                : Blocks.AIR.defaultBlockState();
    }

    // ---- The picture ----

    @Test
    void thePictureHasItsColourEverywhereAndTheStrengthAsItsAlpha() {
        LightPool light = LightPool.headlight(0.91);
        // Clear pixels have the colour too: else the edge of the light would be a dark line.
        assertEquals(0x00FFD98F, LightPicture.pixel(light, 0xFFD98F, 0, 0));
        assertEquals(0x00FFD98F, LightPicture.pixel(light, 0xFFD98F, 32, 127));
        assertEquals(0xFFFFD98F, LightPicture.pixel(light, 0xFFD98F, 32, 30));
        // Row 74 is 20.12 blocks ahead: (16 − 0.72 × 8.117) ÷ 15 of 255.
        assertEquals(173, LightPicture.pixel(light, 0xFFD98F, 32, 74) >>> 24, 1);
    }

    /**
     * A shader pack cuts the weak parts out of a shadow and leaves glowing eyes whole, so the light
     * is drawn as they are. In the plain game it mixes and hides as a shadow does.
     */
    @Test
    void theLightIsDrawnAsGlowingEyesAndLiesOnTheGroundAsAShadow() {
        Identifier picture = Identifier.withDefaultNamespace("dynamic/any");
        RenderType light = LightPicture.onTheGround(picture);
        RenderType eyes = RenderTypes.eyes(picture);
        RenderType shadow = RenderTypes.entityShadow(picture);
        assertSame(eyes.pipeline(), light.pipeline());
        assertEquals(
                shadow.pipeline().getColorTargetState(), light.pipeline().getColorTargetState());
        assertEquals(
                shadow.pipeline().getDepthStencilState(), light.pipeline().getDepthStencilState());
        assertEquals(shadow.format(), light.format());
        assertEquals(shadow.primitiveTopology(), light.primitiveTopology());
        assertTrue(light.toString().contains("view_offset_z_layering"), light.toString());
        assertTrue(light.toString().contains("dynamic/any"), light.toString());
    }

    /**
     * BSL shows both lights about twice as bright as the plain game. With 0.27 of their strength
     * the road stays visible under them. The player switches his pack while the light is on.
     */
    @Test
    void withAShaderPackBothLightsAreWeakerUntilItIsSwitchedOff() {
        Car car = new Car(VehicleKind.JEEP, new World(), 0.5, 0.5, 0.0F);
        car.lamps.braking = true;
        car.tick();
        car.light.dimForPack(true);
        // 0.30 × 0.27 = 0.081 and 0.22 × 0.27 = 0.059: 20 and 15 of 255.
        assertEquals(20.0 / 255.0, cornerAt(car.road(1.0F), 0.0, 10.0).alpha, EXACT);
        assertEquals(15.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, EXACT);
        car.light.dimForPack(false);
        assertEquals(FULL, cornerAt(car.road(1.0F), 0.0, 10.0).alpha, EXACT);
        assertEquals(56.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, EXACT);
    }

    // ---- Day, limits and switches ----

    @Test
    void inDaylightThePoolHasAQuarterOfItsStrength() {
        World world = new World();
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        world.sky = 15;
        car.tick();
        // 0.30 ÷ 4 = 0.075: 19 of 255.
        assertEquals(19.0 / 255.0, cornerAt(car.road(1.0F), 0.0, 10.0).alpha, EXACT);
        world.sky = 4;
        Car atNight = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        atNight.tick();
        assertEquals(FULL, cornerAt(atNight.road(1.0F), 0.0, 10.0).alpha, EXACT);
    }

    @Test
    void inDaylightTheRedShineHasAQuarterOfItsStrengthToo() {
        World world = new World();
        world.sky = 15;
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        // 0.10 ÷ 4 = 0.025: 6 of 255; while braking 0.22 ÷ 4 is 14.
        assertEquals(6.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, EXACT);
        car.lamps.braking = true;
        car.tick();
        assertEquals(14.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, EXACT);
    }

    /** Each column of a field of stairs has two tops, so the light meets its limit there. */
    @Test
    void atTheLimitTheFarthestColumnsAreLeftOut() {
        World world =
                new World((x, y, z) ->
                        y < GROUND
                                ? Blocks.STONE.defaultBlockState()
                                : y == GROUND
                                        ? Blocks.STONE_STAIRS.defaultBlockState()
                                        : Blocks.AIR.defaultBlockState());
        Car car = new Car(VehicleKind.TRUCK, world, 0.5, 0.5, 0.0F);
        car.tick();
        assertNotNull(car.light.road());
        assertTrue(car.light.road().quads() > 600 && car.light.road().quads() <= 640);

        double farthest = 0.0;
        Set<Long> lit = new HashSet<>();
        for (Quad quad : car.road(1.0F)) {
            lit.add(quad.column());
            farthest = Math.max(farthest, car.toTheLamps(quad.column()));
        }
        assertTrue(farthest > 15.0 && farthest < 30.0, "ends at " + farthest);
        for (int x = -20; x <= 20; x++) {
            for (int z = 0; z <= 40; z++) {
                long column = BlockPos.asLong(x, 0, z);
                if (car.strength(x + 0.5, z + 0.5, 1.0F) > 0.02 && !lit.contains(column)) {
                    assertTrue(car.toTheLamps(column) > farthest - 0.5);
                }
            }
        }
        // It fades out and has no cut edge.
        assertEquals(0.30, car.light(farthest - 6.0) / car.strengthAhead(farthest - 6.0), 0.01);
        assertTrue(car.light(farthest - 0.5) < 0.06);
    }

    @Test
    void aParkedCarReadsItsColumnsOnceInTwentyTicks() {
        World world = new World();
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        int once = world.reads;
        assertTrue(once > 400 && once < 700, once + " columns");
        for (int tick = 0; tick < 40; tick++) {
            car.tick();
        }
        assertEquals(3 * once, world.reads);
        car.driveTo(0.5, 0.9, 0.0F);
        assertTrue(world.reads > 3 * once);
    }

    @Test
    void withTheSoftLightOffNoPoolQuadIsMade() {
        World world = new World();
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.lamps.softLight = false;
        car.lamps.tailGlow = false;
        car.tick();
        assertNull(car.light.road());
        assertEquals(List.of(), car.road(1.0F));
        assertEquals(0, world.reads);
    }

    @Test
    void aCarThatIsNotRankedHasNoPoolButItsRedShine() {
        Car car = new Car(VehicleKind.TRUCK, new World(), 0.5, 0.5, 0.0F);
        car.lamps.softLight = false;
        car.tick();
        assertEquals(List.of(), car.road(1.0F));
        List<Quad> shine = car.shine(1.0F);
        assertTrue(shine.size() > 20 && shine.size() <= 96, shine.size() + " quads");
        // 0.10 as a colour channel is 25 of 255; while braking 0.22 is 56.
        assertEquals(25.0 / 255.0, shine.getFirst().corners[0].alpha, EXACT);
        car.lamps.braking = true;
        car.tick();
        assertEquals(56.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, EXACT);
        assertEquals(40.8 / 255.0, car.shine(0.5F).getFirst().corners[0].alpha, STEP);
        assertTrue(car.shine(1.0F).size() <= 96);
    }

    @Test
    void theRedShineIsLongerWhileTheDriverBrakes() {
        Car car = new Car(VehicleKind.TRUCK, new World(), 0.0, 0.0, -90.0F);
        car.tick();
        car.lamps.braking = true;
        car.tick();
        // 1.96 blocks behind the lamps: of 3.5 blocks of shine, on the way to 5, and of 5.
        assertEquals((1.96 / 3.5 + 0.3) / 1.4, cornerAt(car.shine(0.0F), -12.0, -2.0).v, EXACT);
        assertEquals((1.96 / 4.25 + 0.3) / 1.4, cornerAt(car.shine(0.5F), -12.0, -2.0).v, EXACT);
        assertEquals((1.96 / 5.0 + 0.3) / 1.4, cornerAt(car.shine(1.0F), -12.0, -2.0).v, EXACT);
    }

    /** Only the nearest cars have a shine. A car that falls behind must not flash. */
    @Test
    void aCarThatIsTooFarAwayLosesItsShineInFiveTicksAndKeepsItsHalos() {
        World world = new World();
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.lamps.softLight = false;
        car.tick();
        car.lamps.redShine = false;
        double[] expected = {20.0, 15.0, 10.0, 5.0, 0.0};
        for (double alpha : expected) {
            car.tick();
            assertEquals(alpha / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, STEP);
        }
        car.tick();
        assertNull(car.light.shine());
        assertTrue(car.light.hasHalos());
        int before = world.reads;
        car.driveTo(0.5, 1.9, 0.0F);
        assertEquals(before, world.reads);
        car.lamps.redShine = true;
        car.tick();
        assertEquals(5.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, STEP);
    }

    @Test
    void whoBrakesInTheDarkHasHisWholeShineInTheSameTick() {
        Car car = new Car(VehicleKind.JEEP, new World(), 0.5, 0.5, 0.0F);
        car.lamps.lights = false;
        car.lamps.softLight = false;
        for (int tick = 0; tick < 3; tick++) {
            car.tick();
        }
        assertFalse(car.light.hasHalos());
        car.lamps.braking = true;
        car.tick();
        assertTrue(car.light.hasHalos());
        assertEquals(56.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, EXACT);
    }

    @Test
    void withTheGlowOffNoShineAndNoHalo() {
        Car car = new Car(VehicleKind.JEEP, new World(), 0.5, 0.5, 0.0F);
        car.lamps.tailGlow = false;
        car.lamps.braking = true;
        car.tick();
        assertNull(car.light.shine());
        assertFalse(car.light.hasHalos());
        assertEquals(List.of(), car.shine(1.0F));
        assertFalse(car.road(1.0F).isEmpty());
    }

    @Test
    void aBrakeLightsTheRoadAlsoWithTheLightsOff() {
        Car car = new Car(VehicleKind.JEEP, new World(), 0.5, 0.5, 0.0F);
        car.lamps.lights = false;
        car.lamps.softLight = false;
        car.lamps.braking = true;
        car.tick();
        assertNull(car.light.road());
        assertEquals(56.0 / 255.0, car.shine(1.0F).getFirst().corners[0].alpha, EXACT);
    }

    /**
     * A driver brakes and switches his lights again and again, so the large arrays of each light
     * stay with the vehicle. Nothing of the old light may be in them: a wall that somebody builds
     * in the dark has its whole shade at once.
     */
    @Test
    void aLightThatComesAgainKeepsItsArraysAndShowsNothingOld() {
        for (VehicleKind kind : VehicleKind.values()) {
            World world = new World();
            Car car = new Car(kind, world, 0.5, 0.5, 0.0F);
            switchLamps(car, true);
            LitGround road = car.light.road();
            LitGround shine = car.light.shine();
            assertNotNull(road);
            assertNotNull(shine);
            for (int time = 0; time < 20; time++) {
                switchLamps(car, false);
                assertNull(car.light.road());
                assertNull(car.light.shine());
                assertEquals(List.of(), car.road(1.0F));
                assertEquals(List.of(), car.shine(1.0F));
                switchLamps(car, true);
                assertSame(road, car.light.road());
                assertSame(shine, car.light.shine());
            }

            switchLamps(car, false);
            int behind = Mth.floor(0.5 + kind.spec().tailLamps().getFirst().forward()) - 2;
            world.fill(-20, 64, 8, 20, 66, 8, Blocks.STONE);
            world.fill(-20, 64, behind, 20, 66, behind, Blocks.STONE);
            switchLamps(car, true);
            Car other = new Car(kind, world, 0.5, 0.5, 0.0F);
            switchLamps(other, true);
            // The headlights come up in five ticks, and the shine of a brake is whole at once.
            assertSameLight(other.road(1.0F), car.road(1.0F), 0.2);
            assertSameLight(other.shine(1.0F), car.shine(1.0F), 1.0);
        }
    }

    /** Runs one tick with the lights and the brake on, or with both off. */
    private static void switchLamps(Car car, boolean on) {
        car.lamps.lights = on;
        car.lamps.softLight = on;
        car.lamps.braking = on;
        car.tick();
    }

    /** Checks that a light lies as another one does, with a share of its strength. */
    private static void assertSameLight(List<Quad> expected, List<Quad> found, double share) {
        assertFalse(expected.isEmpty());
        assertEquals(expected.size(), found.size());
        for (int quad = 0; quad < found.size(); quad++) {
            for (int i = 0; i < 4; i++) {
                Corner corner = expected.get(quad).corners[i];
                Corner same = found.get(quad).corners[i];
                assertEquals(corner.x, same.x, EXACT);
                assertEquals(corner.z, same.z, EXACT);
                String place = "at " + corner.x + ", " + corner.z;
                assertEquals(share * corner.alpha, same.alpha, STEP, place);
            }
        }
    }

    @Test
    void aCarWithDarkLampsReadsAndDrawsNothing() {
        World world = new World();
        Car car = new Car(VehicleKind.JEEP, world, 0.5, 0.5, 0.0F);
        car.tick();
        int before = world.reads;
        car.lamps.lights = false;
        car.lamps.softLight = false;
        car.driveTo(0.5, 1.9, 0.0F);
        assertEquals(before, world.reads);
        assertNull(car.light.road());
        assertNull(car.light.shine());
        assertFalse(car.light.hasHalos());
    }

    /** Another car can lose its place among the nearest ones and get it back: it must not flash. */
    @Test
    void aCarThatGetsItsLightBrightensInFiveTicks() {
        Car car = new Car(VehicleKind.JEEP, new World(), 0.5, 0.5, 0.0F);
        car.lamps.softLight = false;
        car.tick();
        car.lamps.softLight = true;
        double[] expected = {0.06, 0.12, 0.18, 0.24, 0.30};
        for (double alpha : expected) {
            car.tick();
            assertEquals(alpha, cornerAt(car.road(1.0F), 0.0, 10.0).alpha, STEP);
        }
        car.lamps.softLight = false;
        car.tick();
        assertEquals(0.24, cornerAt(car.road(1.0F), 0.0, 10.0).alpha, STEP);
        for (int tick = 0; tick < 6; tick++) {
            car.tick();
        }
        assertNull(car.light.road());
    }

    // ---- The world, the car and what it draws ----

    /** What stands where, but for the blocks that a test has put. */
    interface Land {
        BlockState at(int x, int y, int z);
    }

    /** A small world. Its ground is stone with its top at 64, or a land of its own. */
    static final class World implements GroundLight.Ground, BlockGetter {
        private final Map<Long, BlockState> placed = new HashMap<>();
        private final Land land;
        int sky;
        int reads;

        /** The chunks from this z on are not loaded. */
        int unloadedFrom = Integer.MAX_VALUE;

        World() {
            this((x, y, z) -> (y < GROUND ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }

        World(Land land) {
            this.land = land;
        }

        /** Half a block up per block to the south, from slabs; at z 0 the top is at 64.5. */
        static World climb() {
            return new World((x, y, z) -> {
                double above = GROUND + 0.5 * (z + 1) - y;
                if (above >= 1.0) {
                    return Blocks.STONE.defaultBlockState();
                }
                return above >= 0.5
                        ? Blocks.STONE_SLAB.defaultBlockState()
                        : Blocks.AIR.defaultBlockState();
            });
        }

        /** Returns the highest cell of the climb that holds a block. */
        static int climbCell(int z) {
            return Mth.ceil(GROUND + 0.5 * (z + 1)) - 1;
        }

        World fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
            for (int x = x1; x <= x2; x++) {
                for (int y = y1; y <= y2; y++) {
                    for (int z = z1; z <= z2; z++) {
                        put(x, y, z, block.defaultBlockState());
                    }
                }
            }
            return this;
        }

        void put(int x, int y, int z, BlockState state) {
            placed.put(BlockPos.asLong(x, y, z), state);
        }

        /** Returns the mean top of a column under a height, as the wheels read it. */
        double top(int x, int z, double under, boolean mean) {
            BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
            for (int y = Mth.floor(under); y > under - 12.0; y--) {
                BlockState state = getBlockState(cell.set(x, y, z));
                VoxelShape shape = state.getCollisionShape(this, cell);
                if (shape.isEmpty()) {
                    continue;
                }
                if (!mean) {
                    return y + shape.max(Direction.Axis.Y);
                }
                double sum = 0.0;
                for (int i = 0; i < 4; i++) {
                    double sampleX = (i & 1) == 0 ? 0.25 : 0.75;
                    double sampleZ = (i & 2) == 0 ? 0.25 : 0.75;
                    sum += Math.max(0.0, shape.max(Direction.Axis.Y, sampleZ, sampleX));
                }
                return y + sum / 4.0;
            }
            return Double.NaN;
        }

        @Override
        public @Nullable BlockGetter blocks(int x, int z) {
            reads++;
            return z < unloadedFrom ? this : null;
        }

        /** As in the game, no light of the sky is inside a block that stops it. */
        @Override
        public int skyLight(BlockPos cell) {
            return getBlockState(cell).getLightDampening() == 15 ? 0 : sky;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState state = placed.get(pos.asLong());
            return state != null ? state : land.at(pos.getX(), pos.getY(), pos.getZ());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }

    /** A vehicle with its lights on, on the ground of a world. */
    static final class Car {
        final VehicleKind kind;
        final World world;
        final GroundLight light = new GroundLight();
        final GroundLight.Tick lamps = new GroundLight.Tick();
        BodyMotion motion = new BodyMotion();
        private final BodyMotion.Tick body = VehicleBonesTest.standing();
        private final WheelGround wheels;
        private boolean tilted;
        double x;
        double y;
        double z;
        float yaw;

        Car(VehicleKind kind, World world, double x, double z, float yaw) {
            this.kind = kind;
            this.world = world;
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            VehicleSpec spec = kind.spec();
            wheels =
                    new WheelGround(
                            spec.nose(), spec.tail(), spec.wheelForward(), spec.wheelLeft());
            double under = GROUND + 1.001;
            while (!(support(under) > 0.0 && support(under) == support(under + 1.0))) {
                under += 1.0;
            }
            y = support(under);
            lamps.lights = true;
            lamps.softLight = true;
            lamps.tailGlow = true;
            lamps.redShine = true;
        }

        /** Returns the highest ground under the outline that is not above a height. */
        private double support(double under) {
            VehicleSpec spec = kind.spec();
            double[] boxX = new double[100];
            double[] boxZ = new double[100];
            int boxes =
                    Footprint.boxes(spec.length(), spec.bodyWidth(), spec.nose(), yaw, boxX, boxZ);
            double highest = Double.NEGATIVE_INFINITY;
            for (int box = 0; box < boxes; box++) {
                for (int i = 0; i < 4; i++) {
                    int column = Mth.floor(x + boxX[box] + ((i & 1) == 0 ? -0.499 : 0.499));
                    int row = Mth.floor(z + boxZ[box] + ((i & 2) == 0 ? -0.499 : 0.499));
                    double top = world.top(column, row, under, false);
                    if (top <= under) {
                        highest = Math.max(highest, top);
                    }
                }
            }
            return highest;
        }

        /** Gives the vehicle a tilt of its own, whatever its ground is. */
        void tilt(double pitch, double roll) {
            motion = new BodyMotion();
            motion.step(kind, body, pose -> VehicleBonesTest.tilted(kind, pose, pitch, roll));
            tilted = true;
        }

        /** Runs one tick at the place where the vehicle is. */
        void tick() {
            move(x, z, yaw);
        }

        /** Moves so little that nothing but the reading of the ground comes of it. */
        void moveALittle() {
            move(x, z + 1.0E-6, yaw);
        }

        void drive(double way) {
            move(
                    x + VehicleSpec.offsetX(way, 0.0, yaw),
                    z + VehicleSpec.offsetZ(way, 0.0, yaw),
                    yaw);
        }

        void driveTo(double newX, double newZ, float newYaw) {
            move(newX, newZ, newYaw);
        }

        private void move(double newX, double newZ, float newYaw) {
            lamps.oldX = x;
            lamps.oldY = y;
            lamps.oldZ = z;
            lamps.oldYaw = yaw;
            body.oldY = y;
            body.way = Math.hypot(newX - x, newZ - z);
            body.speed = 20.0 * body.way;
            body.turned = newYaw != yaw;
            body.count++;
            x = newX;
            z = newZ;
            yaw = newYaw;
            y = Math.max(support(y + 1.001), y - 1.0);
            body.y = y;
            if (!tilted) {
                motion.step(kind, body, this::stand);
            }
            lamps.count++;
            lamps.x = x;
            lamps.y = y;
            lamps.z = z;
            lamps.yaw = yaw;
            lamps.pose = motion.pose(1.0F);
            light.step(kind, lamps, world);
        }

        private void stand(GroundPose pose) {
            VehicleSpec spec = kind.spec();
            wheels.read((column, row) -> world.top(column, row, y + 1.001, true), x, y, z, yaw);
            GroundPose.solve(
                    pose,
                    wheels,
                    spec.wheelForward(),
                    spec.wheelLeft(),
                    spec.baseline(),
                    spec.track(),
                    BodySprings.Setting.STRONG.travel(kind == VehicleKind.TRUCK));
        }

        private double drawnX(float partial) {
            return Mth.lerp(partial, lamps.oldX, x);
        }

        private double drawnY(float partial) {
            return Mth.lerp(partial, lamps.oldY, y);
        }

        private double drawnZ(float partial) {
            return Mth.lerp(partial, lamps.oldZ, z);
        }

        private float drawnYaw(float partial) {
            return Mth.rotLerp(partial, lamps.oldYaw, yaw);
        }

        /** Returns what a frame draws of the headlights. */
        List<Quad> road(float partial) {
            Recorder recorder = record(partial);
            light.drawRoad(new PoseStack().last(), recorder);
            return recorder.quads();
        }

        List<Quad> shine(float partial) {
            Recorder recorder = record(partial);
            light.drawShine(new PoseStack().last(), recorder);
            return recorder.quads();
        }

        private Recorder record(float partial) {
            light.place(
                    drawnX(partial), drawnY(partial), drawnZ(partial), drawnYaw(partial), partial);
            return new Recorder(drawnX(partial), drawnY(partial), drawnZ(partial));
        }

        /** Returns the strength of the light by its rule at a place of the world. */
        double strength(double worldX, double worldZ, float partial) {
            VehicleSpec.Point lamp = kind.spec().headlight();
            double fromX = worldX - drawnX(partial);
            double fromZ = worldZ - drawnZ(partial);
            return LightPool.headlight(lamp.left())
                    .strength(
                            VehicleSpec.forwardOf(fromX, fromZ, drawnYaw(partial)) - lamp.forward(),
                            VehicleSpec.leftOf(fromX, fromZ, drawnYaw(partial)));
        }

        double strengthAhead(double ahead) {
            return LightPool.headlight(kind.spec().headlight().left()).strength(ahead, 0.0);
        }

        /** Returns the z of a place ahead of the lamps, for a car that looks to the south. */
        double ahead(double blocks) {
            return z + kind.spec().headlight().forward() + blocks;
        }

        /** Returns how strong the light is on the middle line, some blocks ahead of the lamps. */
        double light(double ahead) {
            double forward = kind.spec().headlight().forward() + ahead;
            return lightAt(
                    x + VehicleSpec.offsetX(forward, 0.0, yaw),
                    z + VehicleSpec.offsetZ(forward, 0.0, yaw),
                    1.0F);
        }

        /** Returns the light at a place of the world: the rule × what the corners there have. */
        double lightAt(double worldX, double worldZ, float partial) {
            for (Quad quad : road(partial)) {
                if (quad.holds(worldX, worldZ)) {
                    return quad.alpha(worldX, worldZ) * strength(worldX, worldZ, partial);
                }
            }
            return 0.0;
        }

        /**
         * Returns the alpha in the middle of each piece of the road, by its place and height, where
         * the picture has a strength above 0.02.
         */
        Map<Long, Double> shares(float partial) {
            Map<Long, Double> shares = new HashMap<>();
            for (Quad quad : road(partial)) {
                double middleX = (quad.corners[0].x + quad.corners[2].x) / 2.0;
                double middleZ = (quad.corners[0].z + quad.corners[2].z) / 2.0;
                if (strength(middleX, middleZ, partial) > 0.02) {
                    BlockPos place = BlockPos.containing(middleX, quad.top() * 16.0, middleZ);
                    shares.put(place.asLong(), quad.alpha(middleX, middleZ));
                }
            }
            return shares;
        }

        double toTheLamps(long column) {
            double forward = kind.spec().headlight().forward();
            return Math.hypot(
                    BlockPos.getX(column) + 0.5 - x - VehicleSpec.offsetX(forward, 0.0, yaw),
                    BlockPos.getZ(column) + 0.5 - z - VehicleSpec.offsetZ(forward, 0.0, yaw));
        }
    }

    /** One corner of a quad in the world, with its place in the picture. */
    static final class Corner {
        double x;
        double y;
        double z;
        double alpha;
        double u;
        double v;
    }

    /** Four corners: north-west, south-west, south-east, north-east. */
    record Quad(Corner[] corners) {
        double top() {
            return corners[0].y;
        }

        long column() {
            return BlockPos.asLong(
                    Mth.floor((corners[0].x + corners[2].x) / 2.0),
                    0,
                    Mth.floor((corners[0].z + corners[2].z) / 2.0));
        }

        boolean holds(double x, double z) {
            return x >= corners[0].x - 1.0E-3
                    && x <= corners[2].x + 1.0E-3
                    && z >= corners[0].z - 1.0E-3
                    && z <= corners[2].z + 1.0E-3;
        }

        double alpha(double x, double z) {
            return Mth.lerp2(
                    (x - corners[0].x) / (corners[2].x - corners[0].x),
                    (z - corners[0].z) / (corners[2].z - corners[0].z),
                    corners[0].alpha,
                    corners[3].alpha,
                    corners[1].alpha,
                    corners[2].alpha);
        }
    }

    private static Corner cornerAt(List<Quad> quads, double x, double z) {
        for (Quad quad : quads) {
            for (Corner corner : quad.corners) {
                if (Math.abs(corner.x - x) < 1.0E-3 && Math.abs(corner.z - z) < 1.0E-3) {
                    return corner;
                }
            }
        }
        throw new AssertionError("No corner at " + x + ", " + z);
    }

    /** Takes the corners that the game would get, and puts them back into the world. */
    static final class Recorder implements VertexConsumer {
        private final List<Corner> corners = new ArrayList<>();
        private final double x;
        private final double y;
        private final double z;

        Recorder(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        List<Quad> quads() {
            assertEquals(0, corners.size() % 4);
            List<Quad> quads = new ArrayList<>();
            for (int i = 0; i < corners.size(); i += 4) {
                quads.add(new Quad(corners.subList(i, i + 4).toArray(new Corner[0])));
            }
            return quads;
        }

        @Override
        public VertexConsumer addVertex(float vertexX, float vertexY, float vertexZ) {
            Corner corner = new Corner();
            corner.x = x + vertexX;
            corner.y = Math.round((y + vertexY) * 4096.0) / 4096.0;
            corner.z = z + vertexZ;
            corners.add(corner);
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            assertEquals(0xFFFFFF, color & 0xFFFFFF);
            corners.getLast().alpha = (color >>> 24) / 255.0;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            corners.getLast().u = u;
            corners.getLast().v = v;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            throw new AssertionError("One number is enough");
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            // Full light: the shader of a shadow has no light map, and a pack's may have one.
            assertEquals(240, u);
            assertEquals(240, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            assertEquals(1.0F, normalY);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            throw new AssertionError("No lines");
        }
    }
}
