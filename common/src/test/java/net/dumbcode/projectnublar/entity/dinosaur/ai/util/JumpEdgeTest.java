package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.Movement;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.MovementOptions;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects.JumpRule;
import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.JumpEdge.Jumper;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.JumpEdge.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.StepRuleTest.BlockMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * How high an animal jumps ({@link JumpRules}), and its jumps at given blocks: what it can jump at,
 * the way of the body and its test. The body stands at the node {@link #FROM} and jumps toward
 * higher x. {@link #FRONT} is the first column in front of it; a wider body has it one column
 * farther on.
 *
 * <p>The game's own blocks do not exist in a unit test. Iron bars are the wire of an electric fence
 * here, 1 block high in each row, and {@link TestFences} knows which ones have power.
 */
class JumpEdgeTest {
    /** The feet of a body on the floor: its blocks are at y 0. */
    private static final int FEET = 1;

    private static final BlockPos FROM = new BlockPos(0, FEET, 0);
    private static final int FRONT = 1;
    private static final double STEP = 1;

    /** The floor goes so far in each direction. */
    private static final int FLOOR_BLOCKS = 9;

    private static final double TOLERANCE = 1.0E-6;

    /** The most block reads for the jumps of one place, on average and for any place. */
    private static final int AVERAGE_READS = 77;

    private static final int MOST_READS = 176;

    /** The jump numbers of D575, the defaults of {@code editing.jump}. */
    private static final JumpRule JUMP_RULE = new JumpRule(1.25, 5, 4);

    /** The percent of the jump gene of an unedited animal, a +30 % one and the highest one. */
    private static final double PLAIN = 0;

    private static final double PLUS_THIRTY = 30;
    private static final double HIGHEST = 51.5;

    /** A Velociraptor or a Gallimimus, a Dilophosaurus, and a species that never jumps. */
    private static final Movement TWO_BLOCK_JUMPER = movement(true, true);

    private static final Movement GENE_JUMPER = movement(false, true);
    private static final Movement NO_JUMPER = movement(false, false);

    /** Just more and just less than the 0.1 blocks at which a live wire shocks. */
    private static final double CLEAR = 0.101;

    private static final double TOO_NEAR = 0.099;

    /** Half the thickness of the one wire ({@link #setOneLiveWire}), 3/16 of a block. */
    private static final double HALF_WIRE = 1.5 / 16;

    private BlockMap blocks;
    private TestFences fences;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void setFloor() {
        this.blocks = new BlockMap();
        this.fences = new TestFences();
        this.fill(-FLOOR_BLOCKS, 0, FLOOR_BLOCKS, 0, Blocks.STONE);
    }

    // How high it jumps.

    @Test
    void anAdultJumpsTwoBlocks() {
        assertEquals(2, rise(TWO_BLOCK_JUMPER, 1, PLAIN), TOLERANCE);
        assertEquals(2, rise(TWO_BLOCK_JUMPER, 1.2, PLAIN), TOLERANCE);
        this.setElectricFence(FRONT, 2);
        assertTrue(this.kinds(velociraptor(1)).contains(Kind.OVER));
        this.setElectricFence(FRONT, 3);
        assertEquals(List.of(), this.kinds(velociraptor(1)));
    }

    @Test
    void aHalfGrownOneJumpsOne() {
        assertEquals(1.0, rise(TWO_BLOCK_JUMPER, 0.5, PLAIN), TOLERANCE);
        assertEquals(1.5, rise(TWO_BLOCK_JUMPER, 0.75, PLAIN), TOLERANCE);
        assertEquals(0.16, rise(TWO_BLOCK_JUMPER, 0.08, PLAIN), TOLERANCE);
    }

    @Test
    void aGeneOfPlusThirtyPercentClearsThree() {
        assertEquals(3.125, rise(TWO_BLOCK_JUMPER, 1, PLUS_THIRTY), TOLERANCE);
        this.setElectricFence(FRONT + 1, 3);
        assertEquals(List.of(), this.kinds(gallimimus(1)));
        assertEquals(List.of(Kind.OVER), this.kinds(gallimimus(1, PLUS_THIRTY)));
        this.setElectricFence(FRONT + 1, 4);
        assertEquals(List.of(), this.kinds(gallimimus(1, PLUS_THIRTY)));
    }

    @Test
    void theGeneShrinksWithAYoungAnimal() {
        assertEquals(2.5, rise(TWO_BLOCK_JUMPER, 0.8, PLUS_THIRTY), TOLERANCE);
        assertEquals(1.5625, rise(GENE_JUMPER, 0.5, PLUS_THIRTY), TOLERANCE);
        this.setElectricFence(FRONT, 2);
        assertEquals(List.of(), this.kinds(velociraptor(0.8)));
        assertTrue(this.kinds(velociraptor(0.8, PLUS_THIRTY)).contains(Kind.OVER));
        this.setElectricFence(FRONT, 3);
        assertEquals(List.of(), this.kinds(velociraptor(0.8, PLUS_THIRTY)));
    }

    /** A gene that is raised a little gives less than the 2 blocks that the species has. */
    @Test
    void anUnraisedGeneChangesNothing() {
        for (double percent : new double[] {-30, -5, PLAIN}) {
            assertEquals(2, rise(TWO_BLOCK_JUMPER, 1, percent), TOLERANCE, percent + " %");
            assertEquals(1, rise(TWO_BLOCK_JUMPER, 0.5, percent), TOLERANCE, percent + " %");
            assertEquals(0, rise(GENE_JUMPER, 1, percent), TOLERANCE, percent + " %");
        }
        assertEquals(2, rise(TWO_BLOCK_JUMPER, 1, 5), TOLERANCE, "raised by 5 %");
    }

    @Test
    void aDilophosaurusJumpsOnlyWithARaisedGene() {
        assertEquals(0, rise(GENE_JUMPER, 1, PLAIN), TOLERANCE);
        assertEquals(3.125, rise(GENE_JUMPER, 1, PLUS_THIRTY), TOLERANCE);
        assertEquals(0, rise(NO_JUMPER, 1, HIGHEST), TOLERANCE, "a species that never jumps");
        assertNull(dilophosaurus(PLAIN));
        this.setElectricFence(FRONT, 3);
        assertTrue(this.kinds(dilophosaurus(PLUS_THIRTY)).contains(Kind.OVER));
    }

    /** An animal that is larger than an adult of its species jumps no higher than 4 either. */
    @Test
    void theHighestGeneGivesFour() {
        assertEquals(4, rise(TWO_BLOCK_JUMPER, 1, HIGHEST), TOLERANCE);
        assertEquals(4, rise(GENE_JUMPER, 1.2, HIGHEST), TOLERANCE);
        for (int rows = 4; rows <= 8; rows++) {
            this.setElectricFence(FRONT, rows);
            assertEquals(
                    rows == 4,
                    this.kinds(velociraptor(1, HIGHEST)).contains(Kind.OVER),
                    "over " + rows + " blocks");
        }
    }

    /** The roof is in the highest row that the gene reaches, and an ordinary jump fits under it. */
    @Test
    void aRaisedGeneTakesNoJumpAwayUnderARoof() {
        this.setFence(FRONT, FEET, Blocks.OAK_FENCE);
        this.fill(FRONT, FEET + 4, FRONT, FEET + 4, Blocks.STONE);
        assertTrue(this.kinds(velociraptor(1)).contains(Kind.OVER));
        assertTrue(this.kinds(velociraptor(1, HIGHEST)).contains(Kind.OVER));
    }

    @Test
    void noEdgeAtHalfSizeOrForAHatchling() {
        assertNull(gallimimus(0.5));
        assertNull(gallimimus(0.08));
        assertNull(velociraptor(0.5));
        assertNull(velociraptor(0.08));
        // An animal with no size yet.
        assertNull(gallimimus(Double.NaN));
        assertNotNull(gallimimus(0.51));
    }

    // A ledge.

    @Test
    void aTwoBlockRisePassesForAnAdultAndFailsAtThreeQuarterSize() {
        this.setLedge(FRONT, 2);
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(1)));
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(1.2)));
        assertEquals(List.of(), this.kinds(velociraptor(0.75)));
        // From a slab the same ledge is a rise of 1.5.
        this.fill(-1, FEET, 0, FEET, Blocks.SMOOTH_STONE_SLAB);
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(0.75), FEET + 0.5));
        assertEquals(List.of(), this.kinds(velociraptor(0.7), FEET + 0.5));
    }

    /** It stands on two columns, so it lands two columns on, where all of it is on the ledge. */
    @Test
    void aGallimimusLandsWithItsWholeBodyOnTheLedge() {
        this.setLedge(FRONT + 1, 2);
        List<JumpEdge> edges = this.edges(gallimimus(1), FEET);
        assertEquals(1, edges.size());
        assertEquals(new BlockPos(2, FEET + 2, 0), edges.getFirst().landing());
        // A ledge that is one block deep does not hold it.
        this.fill(FRONT + 2, FEET, FLOOR_BLOCKS, FEET + 1, Blocks.AIR);
        assertEquals(List.of(), this.kinds(gallimimus(1)));
    }

    @Test
    void aBodyOfExactlyTwoBlocksJumpsWithTwoColumns() {
        Jumper two = Jumper.of(2, 2.6F, STEP, 2, BlockFilter.VANILLA);
        assertEquals(2, two.columns());
        assertEquals(new AABB(3, 5, 4, 5, 7.6F, 6), two.boxAt(new BlockPos(3, 0, 4), 5));
    }

    /**
     * Stairs lead up across its flight. It would land on their second step and face over their far
     * side, with no way to turn. On a slope that goes on ahead of it there is room.
     */
    @Test
    void aStepOfStairsAcrossTheFlightIsNoTarget() {
        this.setStairsAcross(3);
        assertEquals(List.of(), this.kinds(velociraptor(1)));
        this.setStairsAcross(4);
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(1)));
    }

    /** Steps of one block that rise toward higher z; the second one is right before the body. */
    private void setStairsAcross(int width) {
        for (int z = -1; z <= 3; z++) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(FRONT, FEET, z, FRONT + width - 1, FEET + 1 + z, z)) {
                this.blocks.set(pos, Blocks.STONE);
            }
        }
    }

    @Test
    void aStepIsNoJump() {
        this.setLedge(FRONT, 1);
        assertEquals(List.of(), this.kinds(velociraptor(1)));
    }

    @Test
    void risesOfTwoAndAHalfAndThreeFail() {
        this.setLedge(FRONT, 2);
        this.fill(FRONT, FEET + 2, FLOOR_BLOCKS, FEET + 2, Blocks.SMOOTH_STONE_SLAB);
        assertEquals(List.of(), this.kinds(velociraptor(1.2)));
        this.setLedge(FRONT, 3);
        assertEquals(List.of(), this.kinds(velociraptor(1.2)));
    }

    @Test
    void aFlightGoesStraightFromItsTakeOffToItsLanding() {
        BlockPos takeOff = new BlockPos(3, 0, -4);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Node landing = nodeAt(takeOff.relative(side, 2).above());
            Path path = new Path(List.of(nodeAt(takeOff), landing), BlockPos.ZERO, true);
            double yaw = JumpEdge.flightYaw(path, 0);
            assertEquals(Math.toRadians(side.toYRot()), yaw, 1.0E-6, "the flight " + side);
        }
    }

    private static Node nodeAt(BlockPos pos) {
        return new Node(pos.getX(), pos.getY(), pos.getZ());
    }

    /** The rise from a slab to the slab is 1.5 blocks. */
    @Test
    void aSlabToppedLandingFails() {
        this.setLedge(FRONT, 1);
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        this.fill(FRONT, FEET + 1, FLOOR_BLOCKS, FEET + 1, slab);
        assertEquals(List.of(), this.kinds(velociraptor(1)));
        // The same blocks with a sturdy top.
        BlockState top = slab.setValue(SlabBlock.TYPE, SlabType.TOP);
        this.fill(FRONT, FEET + 1, FLOOR_BLOCKS, FEET + 1, top);
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(1)));
    }

    // Fences.

    @Test
    void
            anOakFenceAWallAndAClosedGateGiveAnOverEdgeAtFullAndThreeQuarterSizeAndNoneAtSevenTenths() {
        for (Block block :
                List.of(Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.OAK_FENCE_GATE)) {
            this.setFence(FRONT, FEET, block);
            this.setFence(FRONT + 1, FEET, Blocks.AIR);
            assertTrue(this.kinds(velociraptor(1)).contains(Kind.OVER), block + " at full size");
            // At this size one column is enough for a Gallimimus.
            assertTrue(this.kinds(gallimimus(0.75)).contains(Kind.OVER), block + " at 0.75");
            assertEquals(List.of(), this.kinds(gallimimus(0.7)), block + " at 0.7");
            this.setFence(FRONT, FEET, Blocks.AIR);
            this.setFence(FRONT + 1, FEET, block);
            assertEquals(List.of(Kind.OVER), this.kinds(gallimimus(1)), block + " at two columns");
        }
    }

    @Test
    void anOpenGateIsNoTarget() {
        this.fill(
                FRONT,
                FEET,
                FRONT,
                FEET,
                Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.OPEN, true));
        assertEquals(List.of(), this.kinds(velociraptor(1)));
    }

    @Test
    void aFenceOnARiseIsTooHigh() {
        this.setLedge(FRONT, 1);
        this.setFence(FRONT, FEET + 1, Blocks.OAK_FENCE);
        assertEquals(List.of(), this.kinds(velociraptor(1)));
        this.setLedge(FRONT, 2);
        this.setFence(FRONT, FEET + 2, Blocks.OAK_FENCE);
        assertEquals(List.of(), this.kinds(velociraptor(1)));
    }

    @Test
    void aFenceTopHoldsABodyOnlyWithAFenceUnderAllOfIt() {
        this.setFence(FRONT, FEET, Blocks.COBBLESTONE_WALL);
        assertTrue(this.kinds(velociraptor(1)).contains(Kind.ONTO));
        this.setFence(FRONT, FEET, Blocks.AIR);
        this.setFence(FRONT + 1, FEET, Blocks.COBBLESTONE_WALL);
        assertFalse(this.kinds(gallimimus(1)).contains(Kind.ONTO));
        this.setFence(FRONT + 2, FEET, Blocks.COBBLESTONE_WALL);
        assertEquals(List.of(Kind.ONTO), this.kinds(gallimimus(1)));
        // One column of the four has no wall.
        this.blocks.set(new BlockPos(FRONT + 2, FEET, 1), Blocks.AIR);
        assertEquals(List.of(), this.kinds(gallimimus(1)));
    }

    /** A body on a fence is in the row right above the block of the fence, however high it is. */
    @Test
    void theLandingOnAFenceIsTheRowRightAboveItsBlock() {
        this.setFence(FRONT, FEET, Blocks.COBBLESTONE_WALL);
        this.assertLandsOnFence(1.5);
        this.setFence(FRONT, FEET, Blocks.IRON_BARS);
        this.assertLandsOnFence(1);
    }

    private void assertLandsOnFence(double height) {
        JumpEdge onto = this.edges(velociraptor(1), FEET).getLast();
        assertEquals(Kind.ONTO, onto.kind());
        assertEquals(new BlockPos(FRONT, FEET + 1, 0), onto.landing());
        assertEquals(FEET + height, onto.floor(), TOLERANCE);
    }

    @Test
    void aLowSecurityFenceGivesNoEdgeFromLevelGroundAndOneFromAOneBlockMound() {
        this.setElectricFence(FRONT + 1, 3);
        assertEquals(List.of(), this.kinds(gallimimus(1)));
        this.setMound();
        assertEquals(List.of(Kind.OVER), this.kinds(gallimimus(1), FEET + 1));
        // 2 blocks are too high for a smaller one.
        assertEquals(List.of(), this.kinds(gallimimus(0.9), FEET + 1));
    }

    // Power.

    /** A whole jump over a fence with power in each block, then flights near one wire. */
    @Test
    void aFlightOverALiveWireATenthOfABlockClearIsFree() {
        this.setElectricFence(FRONT + 1, 3);
        this.setMound();
        this.powerEachWire();
        assertEquals(List.of(Kind.OVER), this.kinds(gallimimus(1), FEET + 1));

        BlockPos wire = this.setOneLiveWire();
        List<AABB> tooLow = over(wire, TOO_NEAR);
        assertTrue(this.isWayFree(over(wire, CLEAR)));
        // The wire looks at the body after each tick, and the body is past it then.
        assertTrue(this.isWayFree(List.of(tooLow.getFirst(), tooLow.getLast())));
        assertTrue(this.isWayFree(beside(wire, CLEAR)));
    }

    /**
     * The fence goes from corner to corner of the blocks, and a wire comes to 0.03 blocks from the
     * body before the jump and after it. That wire is in the block beside the body, and the game
     * does not ask it about the body.
     */
    @Test
    void aSlantedLiveFenceIsClearedPastItsWiresInTheBlocksBeside() {
        BlockState wire =
                Blocks.IRON_BARS
                        .defaultBlockState()
                        .setValue(IronBarsBlock.NORTH, true)
                        .setValue(IronBarsBlock.SOUTH, true);
        for (int along = -3; along <= 3; along++) {
            for (int row = 0; row < 3; row++) {
                this.blocks.set(new BlockPos(FRONT + along, FEET + row, along), wire);
            }
        }
        this.powerEachWire();
        assertTrue(this.kinds(dilophosaurus(PLUS_THIRTY)).contains(Kind.OVER));
    }

    /**
     * The body stands 0.03 blocks from the end of the wire, and comes into the block of the wire
     * only when it is 0.2 blocks above it.
     */
    @Test
    void aWireThatIsNearBeforeTheBodyComesIntoItsBlockGivesNoShock() {
        BlockPos wire = this.setOneLiveWire();
        double above = wire.getY() + 0.5 + HALF_WIRE + 0.2;
        Jumper body = dilophosaurus(PLUS_THIRTY);
        List<AABB> plan =
                List.of(
                        body.boxAt(FROM, wire.getY()),
                        body.boxAt(FROM, above),
                        body.boxAt(FROM.east(), above),
                        body.boxAt(FROM.east(2), above));
        assertTrue(this.isWayFree(plan));
    }

    /** Without power nothing but the wire itself is in the way. */
    @Test
    void oneThatMeetsItIsNot() {
        BlockPos wire = this.setOneLiveWire();
        List<AABB> above = over(wire, TOO_NEAR);
        List<AABB> beside = beside(wire, TOO_NEAR);
        assertFalse(this.isWayFree(above), "from above");
        assertFalse(this.isWayFree(beside), "from the side");
        this.fences.powered.clear();
        assertTrue(this.isWayFree(above), "from above, with no power");
        assertTrue(this.isWayFree(beside), "from the side, with no power");
    }

    /** The animal looks again at the launch, so power that goes on later counts too. */
    @Test
    void aLiveLandingIsNot() {
        this.setElectricFence(FRONT, 1);
        assertEquals(List.of(Kind.OVER, Kind.ONTO), this.kinds(velociraptor(1)));
        this.powerEachWire();
        List<JumpEdge> live =
                JumpEdge.findTargets(
                        this.blocks, this.fences, velociraptor(1), FROM, FEET, Direction.EAST);
        assertEquals(List.of(Kind.OVER), live.stream().map(JumpEdge::kind).toList());

        List<AABB> onto = over(this.setOneLiveWire(), 0).subList(0, 2);
        assertFalse(this.isWayFree(onto), "it ends on the wire");
    }

    /**
     * One piece of wire with power, in the first column in front of the body: a chain that lies in
     * the middle of its block and goes to the east.
     */
    private BlockPos setOneLiveWire() {
        this.setElectricFence(FRONT, 3);
        this.setElectricFence(FRONT + 1, 3);
        this.fill(FRONT, FEET, FRONT + 1, FEET + 2, Blocks.AIR);
        this.fences.powered.clear();
        BlockPos wire = new BlockPos(FRONT, FEET + 2, 0);
        this.blocks.set(
                wire,
                Blocks.IRON_CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X));
        this.fences.powered.add(wire);
        return wire;
    }

    private void powerEachWire() {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        -FLOOR_BLOCKS, FEET, -FLOOR_BLOCKS, FLOOR_BLOCKS, FEET + 2, FLOOR_BLOCKS)) {
            if (this.fences.isFence(this.blocks, pos)) {
                this.fences.powered.add(pos.immutable());
            }
        }
    }

    /** A level flight so far over the wire; the second box is right over it. */
    private static List<AABB> over(BlockPos wire, double blocks) {
        double feet = wire.getY() + 0.5 + HALF_WIRE + blocks;
        Jumper body = velociraptor(1);
        return List.of(
                body.boxAt(FROM, feet),
                body.boxAt(FROM.east(), feet),
                body.boxAt(FROM.east(2), feet));
    }

    /** The same so far beside the wire, at its height. */
    private static List<AABB> beside(BlockPos wire, double blocks) {
        double side = wire.getZ() + 0.5 + HALF_WIRE + blocks;
        return over(wire, -0.5).stream().map(box -> box.move(0, 0, side - box.minZ)).toList();
    }

    private boolean isWayFree(List<AABB> plan) {
        return JumpEdge.isWayFree(this.blocks, this.fences, plan);
    }

    @Test
    void anOverLandingFourBlocksBelowFails() {
        this.setFence(FRONT, FEET, Blocks.OAK_FENCE);
        this.fill(FRONT + 1, 0, FLOOR_BLOCKS, 0, Blocks.AIR);
        this.fill(FRONT + 1, -4, FLOOR_BLOCKS, -4, Blocks.STONE);
        assertFalse(this.kinds(velociraptor(1)).contains(Kind.OVER));
        this.fill(FRONT + 1, -3, FLOOR_BLOCKS, -3, Blocks.STONE);
        assertTrue(this.kinds(velociraptor(1)).contains(Kind.OVER));
    }

    // The way.

    @Test
    void thePlanRisesBesideTheRiserAndMovesLevelOnlyAboveTheTop() {
        this.setLedge(FRONT, 2);
        // The body touches the riser.
        AABB takeOff = velociraptor(1).boxAt(FROM, FEET).move(0.165, 0, 0);
        List<AABB> plan = this.plan(velociraptor(1), takeOff);
        AABB ledge = new AABB(FRONT, 0, -5, FLOOR_BLOCKS, FEET + 2, 5);
        int turn = 0;
        while (plan.get(turn).minY < FEET + 2 + 0.01) {
            assertEquals(takeOff.minX, plan.get(turn).minX, TOLERANCE, "level move in " + turn);
            turn++;
        }
        // Speeds 0.583, 0.493, 0.404, 0.318, 0.233: the fifth tick is the first above the ledge.
        assertEquals(5, turn);
        assertTrue(plan.get(turn + 1).minX > takeOff.minX + 0.1);
        for (AABB box : plan) {
            assertFalse(box.deflate(TOLERANCE).intersects(ledge), "in the ledge: " + box);
        }
        AABB end = plan.getLast();
        assertEquals(FRONT + 0.5, end.getCenter().x, TOLERANCE);
        assertEquals(FEET + 2, end.minY, TOLERANCE);
        double highest = plan.stream().mapToDouble(box -> box.minY).max().orElseThrow();
        assertEquals(FEET + 2.25, highest, 0.005);
    }

    @Test
    void thePlanOverAFenceEndsInAStraightFall() {
        this.setFence(FRONT, FEET, Blocks.OAK_FENCE);
        List<AABB> plan = this.plan(velociraptor(1), velociraptor(1).boxAt(FROM, FEET));
        AABB end = plan.getLast();
        assertEquals(FRONT + 1.5, end.getCenter().x, TOLERANCE);
        assertEquals(FEET, end.minY, TOLERANCE);
        for (int tick = 1; tick < plan.size(); tick++) {
            boolean isBelowTop = plan.get(tick).minY < FEET + 1.5 + 0.01;
            double move = plan.get(tick).minX - plan.get(tick - 1).minX;
            assertTrue(!isBelowTop || Math.abs(move) < TOLERANCE, "level move in tick " + tick);
        }
    }

    /** The head of an adult goes up to 4.35 blocks above the floor. */
    @Test
    void anOverhangOneBlockAboveTheApexFails() {
        this.setLedge(FRONT, 2);
        this.blocks.set(new BlockPos(0, FEET + 4, 0), Blocks.STONE);
        assertEquals(List.of(), this.kinds(velociraptor(1)));
        this.blocks.set(new BlockPos(0, FEET + 4, 0), Blocks.AIR);
        this.blocks.set(new BlockPos(0, FEET + 5, 0), Blocks.STONE);
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(1)));
    }

    /** Each stands at the feet of the body before the jump, then at its feet on the ledge. */
    @Test
    void aBlockThatSlowsTheBodyIsInItsWay() {
        this.setLedge(FRONT, 2);
        for (BlockPos pos : List.of(FROM, new BlockPos(FRONT, FEET + 2, 0))) {
            this.blocks.set(pos, Blocks.COBWEB);
            assertEquals(List.of(), this.kinds(velociraptor(1)), "a cobweb at " + pos);
            this.blocks.set(pos, Blocks.POWDER_SNOW);
            assertEquals(List.of(), this.kinds(velociraptor(1)), "powder snow at " + pos);
            this.blocks.set(pos, Blocks.AIR);
        }
    }

    /**
     * Lava on the top of a fence, which the body would fly through, and a bush where it lands: what
     * no walk enters (F2.2, rule 11). None of them stops a body or slows a dinosaur.
     */
    @Test
    void aFlightDoesNotGoThroughABlockThatHurts() {
        this.setFence(FRONT, FEET, Blocks.OAK_FENCE);
        assertTrue(this.kinds(velociraptor(1)).contains(Kind.OVER));
        BlockPos onFence = new BlockPos(FRONT, FEET + 1, 0);
        this.blocks.set(onFence, Blocks.LAVA);
        assertEquals(List.of(), this.kinds(velociraptor(1)), "lava on the fence");
        this.blocks.set(onFence, Blocks.AIR);
        this.blocks.set(new BlockPos(FRONT + 1, FEET, 0), Blocks.SWEET_BERRY_BUSH);
        assertFalse(this.kinds(velociraptor(1)).contains(Kind.OVER), "a bush behind it");
    }

    /** It stands in a bush and jumps out of it, also through the next bush of the same patch. */
    @Test
    void aFlightLeavesThePatchInWhichTheBodyStands() {
        this.setLedge(FRONT, 2);
        BlockPos landing = new BlockPos(FRONT, FEET + 2, 0);
        this.blocks.set(FROM, Blocks.SWEET_BERRY_BUSH);
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(1)));
        this.blocks.set(landing, Blocks.SWEET_BERRY_BUSH);
        assertEquals(List.of(), this.kinds(velociraptor(1)), "another patch on the ledge");
        this.blocks.set(FROM.above(), Blocks.SWEET_BERRY_BUSH);
        assertEquals(List.of(Kind.LEDGE), this.kinds(velociraptor(1)), "one patch");
    }

    // The cost.

    /**
     * The blocks that the search reads for the jumps of one place, on ground with many ledges and
     * fences. The limits are the measured numbers and a quarter more.
     */
    @Test
    void theJumpsOfOnePlaceReadFewBlocks() {
        Jumper body = gallimimus(1);
        int most = 0;
        int sum = 0;
        int places = 0;
        this.setRoughGround();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                int feet = FEET + roughHeight(x, z);
                int before = this.blocks.reads();
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos from = new BlockPos(x, feet, z);
                    for (JumpEdge edge :
                            JumpEdge.findTargets(
                                    this.blocks, this.fences, body, from, feet, side)) {
                        JumpEdge.isWayFree(
                                this.blocks, this.fences, edge.plan(body, body.boxAt(from, feet)));
                    }
                }
                int reads = this.blocks.reads() - before;
                most = Math.max(most, reads);
                sum += reads;
                places++;
            }
        }
        assertTrue(sum / places <= AVERAGE_READS, "on average " + sum / places);
        assertTrue(most <= MOST_READS, "at most " + most);
    }

    private void setRoughGround() {
        for (int x = -FLOOR_BLOCKS; x <= FLOOR_BLOCKS; x++) {
            for (int z = -FLOOR_BLOCKS; z <= FLOOR_BLOCKS; z++) {
                int height = roughHeight(x, z);
                for (int up = 0; up < height; up++) {
                    this.blocks.set(new BlockPos(x, FEET + up, z), Blocks.STONE);
                }
                if (height == 0 && Math.floorMod(x + z, 3) == 0) {
                    this.blocks.set(new BlockPos(x, FEET, z), Blocks.OAK_FENCE);
                }
            }
        }
    }

    /** Squares of 3 by 3 blocks that are 0 to 3 blocks high. */
    private static int roughHeight(int x, int z) {
        return Math.floorMod(Math.floorDiv(x, 3) * 7 + Math.floorDiv(z, 3) * 5, 4);
    }

    // Bodies: an adult Velociraptor stands on one column, an adult Gallimimus on two.

    private static Jumper velociraptor(double sizeRatio) {
        return velociraptor(sizeRatio, PLAIN);
    }

    private static Jumper velociraptor(double sizeRatio, double jumpPercent) {
        return jumper(TWO_BLOCK_JUMPER, 0.67, 2.1, sizeRatio, jumpPercent);
    }

    private static Jumper gallimimus(double sizeRatio) {
        return gallimimus(sizeRatio, PLAIN);
    }

    private static Jumper gallimimus(double sizeRatio, double jumpPercent) {
        return jumper(TWO_BLOCK_JUMPER, 1.2, 2.6, sizeRatio, jumpPercent);
    }

    /** An adult Dilophosaurus. */
    private static Jumper dilophosaurus(double jumpPercent) {
        return jumper(GENE_JUMPER, 0.94, 2.43, 1, jumpPercent);
    }

    private static Jumper jumper(
            Movement movement, double width, double height, double sizeRatio, double jumpPercent) {
        return Jumper.of(
                (float) (width * sizeRatio),
                (float) (height * sizeRatio),
                STEP,
                rise(movement, sizeRatio, jumpPercent),
                BlockFilter.VANILLA);
    }

    private static double rise(Movement movement, double sizeRatio, double jumpPercent) {
        return JumpRules.riseBlocks(movement, sizeRatio, jumpPercent, JUMP_RULE);
    }

    private static Movement movement(boolean jumpsTwoBlocks, boolean jumpsWithGene) {
        Movement none = Movement.NONE;
        return new Movement(
                none.walkSpeed(),
                none.runSpeed(),
                none.turnRateDegPerTick(),
                none.hatchlingTurnRateDegPerTick(),
                jumpsTwoBlocks,
                none.turnRadiusBlocks(),
                none.adultStepHeightBlocks(),
                none.pathNodeCap(),
                none.leaves(),
                none.breaksLogsOnCharge(),
                none.pace(),
                none.heights(),
                none.gait(),
                new MovementOptions(Map.of(), Optional.of(jumpsWithGene)));
    }

    // Jumps.

    private List<Kind> kinds(Jumper body) {
        return this.kinds(body, FEET);
    }

    private List<Kind> kinds(Jumper body, double feet) {
        return this.edges(body, feet).stream().map(JumpEdge::kind).toList();
    }

    /** The jumps of a body in the middle of its node that pass both tests. */
    private List<JumpEdge> edges(Jumper body, double feet) {
        BlockPos from = new BlockPos(0, (int) Math.ceil(feet), 0);
        AABB takeOff = body.boxAt(from, feet);
        return JumpEdge.findTargets(this.blocks, this.fences, body, from, feet, Direction.EAST)
                .stream()
                .filter(edge ->
                        JumpEdge.isWayFree(this.blocks, this.fences, edge.plan(body, takeOff)))
                .toList();
    }

    private List<AABB> plan(Jumper body, AABB takeOff) {
        return JumpEdge.findTargets(this.blocks, this.fences, body, FROM, FEET, Direction.EAST)
                .getFirst()
                .plan(body, takeOff);
    }

    // Blocks. Each fills the same columns on both sides of the line of the jump.

    private void setLedge(int firstX, int height) {
        this.fill(firstX, FEET, FLOOR_BLOCKS, FEET + height - 1, Blocks.STONE);
    }

    private void setFence(int x, int y, Block block) {
        this.fill(x, y, x, y, block);
    }

    /** Sets the wires of an electric fence in the rows from the floor up. */
    private void setElectricFence(int x, int rows) {
        this.fill(x, FEET, x, FEET + rows - 1, Blocks.IRON_BARS);
    }

    /** One block of ground under the body, up to the fence. */
    private void setMound() {
        this.fill(-1, FEET, FRONT, FEET, Blocks.STONE);
    }

    private void fill(int firstX, int firstY, int lastX, int lastY, Block block) {
        this.fill(firstX, firstY, lastX, lastY, block.defaultBlockState());
    }

    private void fill(int firstX, int firstY, int lastX, int lastY, BlockState state) {
        for (BlockPos pos :
                BlockPos.betweenClosed(firstX, firstY, -FLOOR_BLOCKS, lastX, lastY, FLOOR_BLOCKS)) {
            this.blocks.set(pos, state);
        }
    }

    private static final class TestFences implements JumpEdge.Fences {
        private static final Set<Block> FENCES =
                Set.of(
                        Blocks.OAK_FENCE,
                        Blocks.COBBLESTONE_WALL,
                        Blocks.OAK_FENCE_GATE,
                        Blocks.IRON_BARS);

        private final Set<BlockPos> powered = new HashSet<>();

        @Override
        public boolean isFence(BlockGetter level, BlockPos pos) {
            return FENCES.contains(level.getBlockState(pos).getBlock());
        }

        @Override
        public boolean isPowered(BlockGetter level, BlockPos pos) {
            return this.powered.contains(pos);
        }
    }
}
