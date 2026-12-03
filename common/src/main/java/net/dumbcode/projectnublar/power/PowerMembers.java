package net.dumbcode.projectnublar.power;

import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.DinosaurFeederBlock;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * conduit shows an arm toward exactly the blocks that its network counts. No method loads a chunk:
 * the callers read only loaded positions, and the machine lookups check their own.
 *
 * <p>Game-thread only: it reads the world.
 */
final class PowerMembers {

    private PowerMembers() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns true for a conductor: a conduit or a generator ({@link ConduitBlock#isConductor}).
     */
    static boolean isConductor(BlockState state) {
        return ConduitBlock.isConductor(state);
    }

    /** Returns true for a source: a generator. */
    static boolean isSource(BlockState state) {
        return state.getBlock() instanceof GeneratorBlock;
    }

    /**
     * Returns true when the conductor reaches toward {@code side}: a conduit when it has an arm on
     * that side, a generator on every side.
     */
    static boolean pointsAt(BlockState conductor, Direction side) {
        return !(conductor.getBlock() instanceof ConduitBlock)
                || conductor.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side));
    }

    /** Returns true when a conduit connects to the block {@code state} at {@code pos}. */
    static boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
        return isConductor(state) || isEndpointBlock(level, pos, state);
    }

    /**
     * Returns the endpoint that the block at {@code pos} belongs to: a machine's master or core
     * (null when that cell's chunk is not loaded or the machine is broken), or the block itself for
     * a feeder, a fence post block or a consumer.
     *
     * @param level the level; {@code pos} is in a loaded chunk
     * @param pos the block next to a conductor
     * @param state the block's state
     * @return the endpoint, or null when the block is no endpoint block or has no endpoint now
     */
    static @Nullable BlockPos endpointOf(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof MachineBlock || block instanceof MachinePartBlock) {
            return MachineBlock.findMaster(level, pos, state);
        }
        if (block instanceof MultiEntityBlock) {
            return MultiEntityBlock.findCore(level, pos, state);
        }
        return isEndpointBlock(level, pos, state) ? pos : null;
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
        return block instanceof MachineBlock
                || block instanceof MachinePartBlock
                || block instanceof MultiEntityBlock
                || block instanceof DinosaurFeederBlock
                || block instanceof ElectricFencePostBlock
                || (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof PowerConsumer);
    }
}
