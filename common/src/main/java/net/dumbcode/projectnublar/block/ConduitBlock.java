package net.dumbcode.projectnublar.block;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.block.entity.ConduitBlockEntity;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jetbrains.annotations.Nullable;

/**
 * The Power Conduit ({@code projectnublar:power_conduit}): the mod's own thin cable. Conduits and
 * generators are the conductors of a power network; a conduit carries power to the machines and the
 * other energy blocks next to it.
 *
 * <p>Its shape is a core and one arm per connected side, {@value #THICKNESS_PIXELS} px across. The
 * six connection properties follow the neighbours: an arm shows toward a block that {@link
 * PowerHooks#connects} names (another conduit, a generator, a machine cell or another energy block
 * of the mod). The network itself follows the blocks in the world, not the arms.
 *
 * <p>It has no ticker and no storage, and it offers nothing to a loader's energy lookup. Its block
 * entity ({@link ConduitBlockEntity}) only tells the power networks when it loads or leaves. When
 * an arm toward a neighbour that is not a conductor appears or goes on the server, the conduit also
 * notes the neighbour's position at the networks, because a neighbour without a block entity hook
 * (a feeder, a fence post, an old machine) may have come or gone.
 */
public final class ConduitBlock extends PipeBlock implements EntityBlock {
    /**
     * The conduit's thickness in pixels (decision 22: a start value that a playtest may change).
     */
    public static final float THICKNESS_PIXELS = 4.0F;

    private static final MapCodec<ConduitBlock> CODEC = simpleCodec(ConduitBlock::new);
    private static final Direction[] DIRECTIONS = Direction.values();

    /**
     * Makes the conduit block with no arm.
     *
     * @param properties the block properties, with the block's registry key
     */
    public ConduitBlock(Properties properties) {
        super(THICKNESS_PIXELS, properties);
        this.registerDefaultState(
                this.stateDefinition
                        .any()
                        .setValue(NORTH, false)
                        .setValue(EAST, false)
                        .setValue(SOUTH, false)
                        .setValue(WEST, false)
                        .setValue(UP, false)
                        .setValue(DOWN, false));
    }

    @Override
    protected MapCodec<ConduitBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /**
     * Returns the conduit with an arm toward each neighbour that it connects to. A neighbour in a
     * chunk that is not loaded gets no arm, so placing a conduit never loads a chunk.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState();
        for (Direction side : DIRECTIONS) {
            BlockPos neighbour = pos.relative(side);
            boolean connected =
                    level.isLoaded(neighbour)
                            && PowerHooks.connects(
                                    level, neighbour, level.getBlockState(neighbour));
            state = state.setValue(PROPERTY_BY_DIRECTION.get(side), connected);
        }
        return state;
    }

    /**
     * Sets the arm toward the changed neighbour. On the server it also notes a neighbour that is no
     * conductor at the power networks when the arm changed or the neighbour connects (it may be
     * another endpoint block than before); the networks check it against their contacts. A
     * conductor that comes or goes runs its own block entity hook.
     */
    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess ticks,
            BlockPos pos,
            Direction directionToNeighbour,
            BlockPos neighbourPos,
            BlockState neighbourState,
            RandomSource random) {
        boolean connected = PowerHooks.connects(level, neighbourPos, neighbourState);
        BlockState updated =
                state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), connected);
        if ((connected || updated != state)
                && !isConductor(neighbourState)
                && level instanceof Level world) {
            PowerHooks.memberChanged(world, neighbourPos);
        }
        return updated;
    }

    /**
     * Returns true for a conductor of a power network: a conduit or a generator. Conductors join
     * networks and carry power onward; every other member is an endpoint.
     *
     * @param state any block state
     */
    public static boolean isConductor(BlockState state) {
        Block block = state.getBlock();
        return block instanceof ConduitBlock || block instanceof GeneratorBlock;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConduitBlockEntity(pos, state);
    }
}
