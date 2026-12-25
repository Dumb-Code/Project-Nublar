package net.dumbcode.projectnublar.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Face checks on state definitions. The GameTests check membership with registered blocks. */
class PowerMembersTest {
    private static BlockState generator;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        // The test JVM has only vanilla holders. Use the actual cell properties on one of them.
        generator =
                new StateDefinition.Builder<Block, BlockState>(Blocks.STONE)
                        .add(
                                AdvancedGeneratorBlock.FACING,
                                AdvancedGeneratorBlock.CELL,
                                AdvancedGeneratorBlock.PARTS)
                        .create(Block::defaultBlockState, BlockState::new)
                        .any()
                        .setValue(AdvancedGeneratorBlock.PARTS, 31);
    }

    private static BlockState cell(Direction facing, int index) {
        return generator
                .setValue(AdvancedGeneratorBlock.FACING, facing)
                .setValue(AdvancedGeneratorBlock.CELL, index);
    }

    @Test
    void aLinkNeedsASocketFaceOnEachGeneratorSide() {
        // Cable arms are an output of the rule. No arm is needed to start the link.
        var cable =
                new StateDefinition.Builder<Block, BlockState>(Blocks.IRON_BLOCK)
                        .add(
                                PipeBlock.NORTH,
                                PipeBlock.SOUTH,
                                PipeBlock.EAST,
                                PipeBlock.WEST,
                                PipeBlock.UP,
                                PipeBlock.DOWN)
                        .create(Block::defaultBlockState, BlockState::new)
                        .any();
        for (Direction side : Direction.values()) {
            cable = cable.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        }
        var basic = Blocks.FURNACE.defaultBlockState();
        var machine = Blocks.IRON_BLOCK.defaultBlockState();
        var members = new ArrayList<>(List.of(cable, basic, machine));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int i = 0; i < 16; i++) {
                members.add(cell(facing, i));
            }
        }

        for (var first : members) {
            for (var second : members) {
                for (Direction side : Direction.values()) {
                    boolean expected =
                            internal(first, side, second)
                                    || (external(first, side)
                                            && external(second, side.getOpposite()));
                    assertEquals(
                            expected,
                            PowerMembers.joins(first, side, second),
                            () -> first + " " + side + " " + second);
                }
            }
        }
    }

    private static boolean external(BlockState state, Direction side) {
        if (!state.hasProperty(AdvancedGeneratorBlock.CELL)) {
            return true;
        }
        Direction facing = state.getValue(AdvancedGeneratorBlock.FACING);
        return switch (state.getValue(AdvancedGeneratorBlock.CELL)) {
            case 2 -> side == facing.getCounterClockWise();
            case 3 -> side == facing.getClockWise();
            default -> false;
        };
    }

    private static boolean internal(BlockState first, Direction side, BlockState second) {
        return first.hasProperty(AdvancedGeneratorBlock.CELL)
                && second.hasProperty(AdvancedGeneratorBlock.CELL)
                && first.getValue(AdvancedGeneratorBlock.FACING)
                        == second.getValue(AdvancedGeneratorBlock.FACING)
                && position(first).relative(side).equals(position(second));
    }

    private static BlockPos position(BlockState state) {
        return AdvancedGeneratorCells.cellPos(
                BlockPos.ZERO,
                state.getValue(AdvancedGeneratorBlock.FACING),
                state.getValue(AdvancedGeneratorBlock.CELL));
    }

    @Test
    void theCellsOfOneGeneratorJoinOnEverySide() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int links = 0;
            for (int i = 0; i < 16; i++) {
                var first = cell(facing, i);
                for (Direction side : Direction.values()) {
                    for (int j = 0; j < 16; j++) {
                        var second = cell(facing, j);
                        if (internal(first, side, second)) {
                            assertTrue(PowerMembers.joins(first, side, second));
                            assertTrue(PowerMembers.joins(first, side, null));
                            links++;
                        }
                    }
                }
            }
            assertEquals(56, links);
        }
    }

    @Test
    void twoGeneratorsThatTouchJoinOnlySocketToSocket() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Direction side = facing.getClockWise();
            for (int row = 0; row < 8; row++) {
                var right = cell(facing, 2 * row + 1);
                var left = cell(facing, 2 * row);
                assertEquals(row == 1, PowerMembers.joins(right, side, left));
                assertEquals(row == 1, PowerMembers.joins(right, side, null));
                assertFalse(PowerMembers.joins(right, side, cell(facing, 0)));
                assertFalse(PowerMembers.joins(right, side, cell(side, 2)));
            }
        }
    }

    @Test
    void anUnfinishedCellJoinsNothing() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int i = 0; i < 16; i++) {
                var part = cell(facing, i).setValue(AdvancedGeneratorBlock.PARTS, 15);
                for (Direction side : Direction.values()) {
                    assertFalse(PowerMembers.joins(part, side, null));
                    assertFalse(PowerMembers.joins(part, side, Blocks.FURNACE.defaultBlockState()));
                    for (int j = 0; j < 16; j++) {
                        assertFalse(PowerMembers.joins(part, side, cell(facing, j)));
                        assertFalse(PowerMembers.joins(cell(facing, j), side, part));
                    }
                }
            }
        }
    }
}
