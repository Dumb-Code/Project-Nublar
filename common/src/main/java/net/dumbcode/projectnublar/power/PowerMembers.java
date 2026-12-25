package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.DinosaurFeederBlock;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Which blocks belong to a power network, and how. Conduits and generators are conductors: they
 * join networks and carry power onward. Machine cells (framework machines and the four old
 * machines), feeders, fence post blocks and blocks whose block entity is a {@link PowerConsumer}
 * are endpoint blocks: a network feeds them and they carry nothing onward. A machine's endpoint is
 * its master cell or its core, whichever cell touches the conductor.
 *
 * <p>The same rule sets the conduit's arms ({@link #connects}) and the network's members, so a
 * conduit shows an arm toward exactly the blocks that its network counts.
 *
 * <p>No method loads a chunk. Each reads the position that the caller hands it, which the caller
 * has read already; {@link #endpointOf} also reads a machine's master or core cell, but only when
 * that cell's chunk is in the level now ({@code ChunkSource.getChunkNow}). {@code Level.isLoaded}
 * is not enough: it is true while a chunk is still on its way, and a read then waits for it.
 *
 * <p>Game-thread only: it reads the world.
 */
final class PowerMembers {
    private static final int OUTSIDE = -1;
    private static final byte[][][] adjacentCells = buildAdjacentCells();

    private PowerMembers() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns true for a conductor: a conduit or a generator ({@link ConduitBlock#isConductor}).
     */
    static boolean isConductor(BlockState state) {
        return ConduitBlock.isConductor(state);
    }

    /** Returns the tier of a known conductor. Only a generator's source cell starts a line. */
    static byte conductorTier(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof ConduitBlock conduit) {
            return switch (conduit.tier()) {
                case COPPER -> ConduitPaths.COPPER;
                case GOLD -> ConduitPaths.GOLD;
            };
        }
        if (block instanceof GeneratorBlock generator && !generator.isSource(state)) {
            return ConduitPaths.GENERATOR_CELL;
        }
        return ConduitPaths.GENERATOR;
    }

    // Use the placement footprint once. A flood then needs no position objects for a link.
    private static byte[][][] buildAdjacentCells() {
        Direction[] sides = Direction.values();
        int count = AdvancedGeneratorCells.CELLS;
        byte[][][] cells = new byte[Direction.Plane.HORIZONTAL.length()][count][sides.length];
        LongArrayList positions = new LongArrayList(count);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            positions.clear();
            for (int i = 0; i < count; i++) {
                positions.add(AdvancedGeneratorCells.cellPos(BlockPos.ZERO, facing, i).asLong());
            }
            for (int i = 0; i < count; i++) {
                byte[] neighbours = cells[facing.get2DDataValue()][i];
                for (Direction side : sides) {
                    long next = BlockPos.offset(positions.getLong(i), side);
                    neighbours[side.get3DDataValue()] = (byte) positions.indexOf(next);
                }
            }
        }
        return cells;
    }

    /**
     * Checks both faces of a possible link. The caller checks membership separately. A cable's arms
     * follow these links, so an arm is only a condition at an unloaded neighbour (null).
     */
    static boolean joins(BlockState conductor, Direction side, @Nullable BlockState neighbour) {
        if (neighbour == null) {
            return conductor.getBlock() instanceof ConduitBlock
                    ? conductor.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side))
                    : accepts(conductor, side, null, true);
        }
        return accepts(conductor, side, neighbour, false)
                && accepts(neighbour, side.getOpposite(), conductor, false);
    }

    // Only a missing chunk can hide a matching cell. A cable always needs an outside face.
    private static boolean accepts(
            BlockState state, Direction side, @Nullable BlockState other, boolean unloaded) {
        if (!state.hasProperty(AdvancedGeneratorBlock.CELL)) {
            return true;
        }
        if (!AdvancedGeneratorBlock.isComplete(state)) {
            return false;
        }
        Direction facing = state.getValue(AdvancedGeneratorBlock.FACING);
        int cell = state.getValue(AdvancedGeneratorBlock.CELL);
        int next = adjacentCells[facing.get2DDataValue()][cell][side.get3DDataValue()];
        if (next == OUTSIDE) {
            return AdvancedGeneratorCells.socketFace(facing, cell) == side;
        }
        return unloaded
                || (other != null
                        && other.getBlock() == state.getBlock()
                        && other.getValue(AdvancedGeneratorBlock.FACING) == facing
                        && other.getValue(AdvancedGeneratorBlock.CELL) == next);
    }

    /** Returns whether the block belongs to the mod's network, independent of the face. */
    static boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
        return isConductor(state) || isEndpointBlock(level, pos, state);
    }

    /** Returns whether a cable can touch this face of a member. */
    static boolean connects(BlockGetter level, BlockPos pos, BlockState state, Direction face) {
        return connects(level, pos, state) && accepts(state, face, null, false);
    }

    /**
     * Returns the endpoint that the block at {@code pos} belongs to: a machine's master or core
     * (null when that cell's chunk is not in the level or the machine is broken), or the block
     * itself for a feeder, a fence post block or a consumer. A master or a core notes every cell of
     * its machine when it loads ({@code MachineBlockEntity}, {@code SyncingContainerBlockEntity}),
     * so a network that touched a cell before the master's or the core's chunk was in the level
     * looks at that cell again.
     *
     * @param level the level; {@code pos} is in a chunk that is in the level
     * @param pos the block next to a conductor
     * @param state the block's state
     * @return the endpoint, or null when the block is no endpoint block or has no endpoint now
     */
    static @Nullable BlockPos endpointOf(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof MachineBlock) {
            return pos;
        }
        if (block instanceof MachinePartBlock part) {
            return part.isInFootprint(state) && isInLevel(level, part.masterPos(state, pos))
                    ? MachineBlock.findMaster(level, pos, state)
                    : null;
        }
        if (block instanceof MultiEntityBlock) {
            return isInLevel(level, MultiBlock.getCorePos(state, pos))
                    ? MultiEntityBlock.findCore(level, pos, state)
                    : null;
        }
        return isEndpointBlock(level, pos, state) ? pos : null;
    }

    /** Returns true when the chunk that holds {@code pos} is in the level now; it loads nothing. */
    private static boolean isInLevel(Level level, BlockPos pos) {
        return level.getChunkSource()
                        .getChunkNow(
                                SectionPos.blockToSectionCoord(pos.getX()),
                                SectionPos.blockToSectionCoord(pos.getZ()))
                != null;
    }

    /**
     * Returns true when the block at {@code pos} is an endpoint itself: a framework machine's
     * master cell, an old machine's core, a feeder, a fence post block or a consumer.
     */
    static boolean holdsEndpoint(BlockGetter level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof MachinePartBlock) {
            return false;
        }
        if (block instanceof MultiEntityBlock) {
            return state.getValue(MultiBlock.ROWS) == 0
                    && state.getValue(MultiBlock.COLUMNS) == 0
                    && state.getValue(MultiBlock.DEPTH) == 0;
        }
        return isEndpointBlock(level, pos, state);
    }

    private static boolean isEndpointBlock(BlockGetter level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof AdvancedGeneratorBlock) {
            return false;
        }
        return block instanceof MachineBlock
                || block instanceof MachinePartBlock
                || block instanceof MultiEntityBlock
                || block instanceof DinosaurFeederBlock
                || block instanceof ElectricFencePostBlock
                || (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof PowerConsumer);
    }
}
