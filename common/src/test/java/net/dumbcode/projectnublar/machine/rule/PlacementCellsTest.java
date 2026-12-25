package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.machine.rule.PlacementCells.Cell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The cells a click needs on level ground, beside a wall and beside a player. */
class PlacementCellsTest {
    private static final BlockPos CORE = new BlockPos(10, 64, -20);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aCellWithAnEmptyShapeIsFree() {
        assertTrue(PlacementCells.clearOfPlayer(Shapes.empty(), new AABB(CORE)));
    }

    @Test
    void aGapBetweenTwoBoxesOfAShapeIsFree() {
        VoxelShape sides =
                Shapes.or(Shapes.box(0, 0, 0, 0.125, 1, 1), Shapes.box(0.875, 0, 0, 1, 1, 1));
        AABB player = new AABB(0.2, 0, 0.2, 0.8, 1.8, 0.8);
        assertTrue(PlacementCells.clearOfPlayer(sides, player));
        assertFalse(PlacementCells.clearOfPlayer(sides, player.move(-0.1, 0, 0)));
        assertFalse(PlacementCells.clearOfPlayer(sides, player.move(0.1, 0, 0)));
    }

    @Test
    void theCellsOfAHeldChassisAreAllFreeOnFreeGround() {
        AABB player = new AABB(10.2, 64.25, -19.8, 10.8, 66.05, -19.2);
        List<Cell> clear = generatorBeside(player, 1);
        assertEquals(16, clear.size());
        assertTrue(PlacementCells.canPlace(clear));
        assertEquals(List.of(CORE), blocked(generatorBeside(player.move(0, -0.1, 0), 1)));
        assertFalse(PlacementCells.canPlace(generatorBeside(player, 3)));
    }

    @Test
    void aFreeGroundGives16FreeCells() {
        List<Cell> cells = generator(Direction.NORTH, Set.of());
        assertEquals(16, cells.size());
        assertEquals(16, cells.stream().map(Cell::pos).distinct().count());
        assertTrue(cells.stream().allMatch(Cell::free));
        assertEquals(CORE, cells.getFirst().pos());
        assertEquals(CORE.offset(1, 1, -3), cells.getLast().pos());
    }

    @Test
    void oneStoneGivesOneBlockedCellAtTheStoneInEachOfThe4Directions() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertTrue(blocked(generator(facing, Set.of())).isEmpty());
            BlockPos stone = CORE.relative(facing, 3).relative(facing.getClockWise()).above();
            assertEquals(List.of(stone), blocked(generator(facing, Set.of(stone))), facing.name());
        }
    }

    @Test
    void aProcessorBaseBesideAWallGivesTheCellsOfTheWallAsBlocked() {
        List<Cell> clear = processor(Set.of());
        assertEquals(12, clear.size());
        assertTrue(blocked(clear).isEmpty());

        BlockPos left = CORE.west();
        Set<BlockPos> wall =
                Set.of(
                        left,
                        left.above(),
                        left.above(2),
                        left.south(),
                        left.south().above(),
                        left.south().above(2));
        List<Cell> cells = processor(wall);
        VoxelShape base = processorBase();
        assertFalse(PlacementCells.canPlace(cells, base, shape -> true));
        List<BlockPos> blocked = blocked(PlacementCells.blocked(cells, base, List.of()));
        assertEquals(6, blocked.size());
        assertEquals(wall, Set.copyOf(blocked));
    }

    @Test
    void theClickAndTheCellsAgreeOnEveryCase() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            List<Cell> clear = generator(facing, Set.of());
            assertTrue(PlacementCells.canPlace(clear));
            for (Cell cell : clear) {
                List<Cell> cells = generator(facing, Set.of(cell.pos()));
                assertEquals(List.of(cell.pos()), blocked(cells));
                assertEquals(blocked(cells).isEmpty(), PlacementCells.canPlace(cells));
            }
        }

        // A body just behind the inset end can share its cell, but cannot enter the block.
        AABB atCore = new AABB(CORE);
        List<Cell> behind = generatorBeside(atCore.move(0, 0, 0.75), 31);
        assertTrue(blocked(behind).isEmpty());
        assertTrue(PlacementCells.canPlace(behind));
        List<Cell> inside = generatorBeside(atCore, 31);
        assertEquals(List.of(CORE), blocked(inside));
        assertFalse(PlacementCells.canPlace(inside));

        VoxelShape base = processorBase();
        List<Cell> clear = processor(Set.of());
        assertTrue(PlacementCells.canPlace(clear, base, shape -> true));
        for (Cell cell : clear) {
            List<Cell> cells = processor(Set.of(cell.pos()));
            assertEquals(List.of(cell.pos()), blocked(cells));
            assertEquals(
                    blocked(cells).isEmpty(), PlacementCells.canPlace(cells, base, shape -> true));
        }

        // The player stands across two cells. The head is above the base and blocks no cell.
        AABB player = new AABB(9.7, 64, -19.8, 10.3, 65.8, -19.2);
        assertBody(clear, base, player, Set.of(CORE, CORE.west()));
        assertBody(processor(Set.of(CORE)), base, player, Set.of(CORE, CORE.west()));
        assertBody(clear, base, player.move(0, 1, 0), Set.of());
        // The edge of the base extends one pixel beyond the side of the master cell.
        assertBody(clear, base, player.move(1.3, 0, 0), Set.of(CORE.east()));
        assertBody(clear, base, player.move(1.4, 0, 0), Set.of());
    }

    private static void assertBody(
            List<Cell> cells, VoxelShape base, AABB body, Set<BlockPos> expected) {
        boolean fits =
                PlacementCells.canPlace(
                        cells,
                        base,
                        shape -> !Shapes.joinIsNotEmpty(shape, Shapes.create(body), BooleanOp.AND));
        List<Cell> marks = PlacementCells.blocked(cells, base, List.of(body));
        assertEquals(expected.size(), marks.size());
        assertEquals(expected, Set.copyOf(blocked(marks)));
        assertEquals(marks.isEmpty(), fits);
    }

    private static VoxelShape processorBase() {
        return new MachineShapes(ProcessorMachine.DEFINITION)
                .cellShape(1, Direction.NORTH, 0)
                .move(CORE);
    }

    private static List<Cell> generator(Direction facing, Set<BlockPos> stone) {
        return PlacementCells.check(
                AdvancedGeneratorCells.CELLS,
                cell -> AdvancedGeneratorCells.cellPos(CORE, facing, cell),
                (cell, pos) -> free(pos, stone));
    }

    private static List<Cell> generatorBeside(AABB player, int parts) {
        return PlacementCells.check(
                AdvancedGeneratorCells.CELLS,
                cell -> AdvancedGeneratorCells.cellPos(CORE, Direction.NORTH, cell),
                (cell, pos) ->
                        PlacementCells.clearOfPlayer(
                                AdvancedGeneratorCells.collision(parts, Direction.NORTH, cell)
                                        .move(pos),
                                player));
    }

    private static List<Cell> processor(Set<BlockPos> stone) {
        var shapes = new MachineShapes(ProcessorMachine.DEFINITION);
        return PlacementCells.check(
                ProcessorMachine.DEFINITION.cellCount(),
                cell -> CORE.offset(shapes.turnedCellOffset(Direction.NORTH, cell)),
                (cell, pos) -> free(pos, stone));
    }

    private static boolean free(BlockPos pos, Set<BlockPos> stone) {
        var block = pos.getY() < CORE.getY() || stone.contains(pos) ? Blocks.STONE : Blocks.AIR;
        return PlacementCells.isFree(block.defaultBlockState());
    }

    private static List<BlockPos> blocked(List<Cell> cells) {
        return cells.stream().filter(cell -> !cell.free()).map(Cell::pos).toList();
    }
}
