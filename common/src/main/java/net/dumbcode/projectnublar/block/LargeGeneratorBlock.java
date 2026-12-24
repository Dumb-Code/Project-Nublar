package net.dumbcode.projectnublar.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.LargeGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.LargeGeneratorPartBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The sixteen conducting cells of a Large Generator. Only cell zero owns power and drops. */
public final class LargeGeneratorBlock extends GeneratorBlock {
    /** Index in the turned footprint, with the upper cells numbered eight through fifteen. */
    public static final IntegerProperty CELL =
            IntegerProperty.create("cell", 0, LargeGeneratorCells.CELLS - 1);

    private static final MapCodec<LargeGeneratorBlock> LARGE_CODEC =
            simpleCodec(LargeGeneratorBlock::new);
    private static final int SILENT_REMOVAL_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Creates a generator whose plain front points along the placer's facing. */
    public LargeGeneratorBlock(Properties properties) {
        super(properties, Kind.LARGE);
        registerDefaultState(
                stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CELL, 0));
    }

    @Override
    protected MapCodec<LargeGeneratorBlock> codec() {
        return LARGE_CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirrorCell(state, mirror);
    }

    static BlockState mirrorCell(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(CELL, LargeGeneratorCells.mirroredCell(state.getValue(CELL)));
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return LargeGeneratorCells.shape(state.getValue(FACING), state.getValue(CELL));
    }

    @Override
    public boolean isSource(BlockState state) {
        return state.getValue(CELL) == 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isSource(state)
                ? new LargeGeneratorBlockEntity(pos, state)
                : new LargeGeneratorPartBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!isSource(state)) {
            return null;
        }
        if (level.isClientSide()) {
            return createTickerHelper(
                    type,
                    BlockInit.LARGE_GENERATOR_BLOCK_ENTITY.get(),
                    (world, pos, current, core) -> core.particleTick(world, current));
        }
        return createTickerHelper(
                type,
                BlockInit.LARGE_GENERATOR_BLOCK_ENTITY.get(),
                (world, pos, current, core) -> core.tick(world, pos, current, core));
    }

    private static BlockPos corePos(BlockPos pos, BlockState state) {
        return LargeGeneratorCells.corePos(pos, state.getValue(FACING), state.getValue(CELL));
    }

    /** Returns the loaded chunk or null without loading it. Other block views pass through. */
    public static @Nullable BlockGetter loadedAt(BlockGetter level, BlockPos pos) {
        if (level instanceof Level world) {
            return world.getChunkSource()
                    .getChunkNow(
                            SectionPos.blockToSectionCoord(pos.getX()),
                            SectionPos.blockToSectionCoord(pos.getZ()));
        }
        return level;
    }

    // Both properties must match. A nearby generator can occupy a missing cell.
    private static @Nullable BlockGetter matchingCore(
            BlockGetter level, BlockPos core, BlockState state) {
        BlockGetter blocks = loadedAt(level, core);
        return blocks != null && blocks.getBlockState(core) == state.setValue(CELL, 0)
                ? blocks
                : null;
    }

    /** Returns the live owner of this cell, or null without loading a missing chunk. */
    public static @Nullable LargeGeneratorBlockEntity findCore(
            BlockGetter level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof LargeGeneratorBlock)) {
            return null;
        }
        BlockPos core = corePos(pos, state);
        BlockGetter blocks = matchingCore(level, core, state);
        return blocks != null
                        && blocks.getBlockEntity(core) instanceof LargeGeneratorBlockEntity owner
                        && !owner.isRemoved()
                ? owner
                : null;
    }

    private static boolean isOrphan(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos core = corePos(pos, state);
        BlockGetter blocks = loadedAt(level, core);
        return blocks != null && blocks.getBlockState(core) != state.setValue(CELL, 0);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess ticks,
            BlockPos pos,
            Direction direction,
            BlockPos neighbourPos,
            BlockState neighbour,
            RandomSource random) {
        BlockState updated =
                super.updateShape(
                        state, level, ticks, pos, direction, neighbourPos, neighbour, random);
        if (!isSource(state)) {
            var owner = findCore(level, pos, state);
            if (owner == null && !level.isClientSide() && isOrphan(level, pos, state)) {
                // The core can come later in the same structure.
                ticks.scheduleTick(pos, this, 1);
            }
            if (owner != null && level instanceof ServerLevel) {
                owner.outsideNeighbourChanged();
            }
        }
        return updated;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!isSource(state) && isOrphan(level, pos, state)) {
            level.removeBlock(pos, false);
        }
    }

    /** Resolves the painted hull from any of the sixteen cells without loading a chunk. */
    @Override
    protected @Nullable LargeGeneratorBlockEntity dyeOwner(
            Level level, BlockPos pos, BlockState state) {
        var owner = findCore(level, pos, state);
        return owner == null || owner.isHandoverPending() ? null : owner;
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var owner = findCore(level, pos, state);
        if (owner == null) {
            if (isSource(state) || !isOrphan(level, pos, state)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                level.removeBlock(pos, false);
            }
            return InteractionResult.SUCCESS;
        }
        if (owner.isHandoverPending()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()
                || LargeGeneratorCells.isPumpHit(
                        owner.getBlockPos(), state.getValue(FACING), hit.getLocation())) {
            owner.toggleSwitch();
        } else {
            player.openMenu(owner);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        var owner = ownerForDrops(state, params);
        if (owner == null) {
            return isSource(state) ? super.getDrops(state, params) : List.of();
        }
        // The loot table copies the core's name and paint before removal in an explosion.
        if (!owner.takeHandover()) {
            return List.of();
        }
        return super.getDrops(state.setValue(CELL, 0),
                params.withOptionalParameter(LootContextParams.BLOCK_ENTITY, owner));
    }

    private static @Nullable LargeGeneratorBlockEntity ownerForDrops(
            BlockState state, LootParams.Builder params) {
        var entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof LargeGeneratorBlockEntity core) {
            return core;
        }
        if (entity instanceof LargeGeneratorPartBlockEntity part) {
            return part.ownerForDrops();
        }
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        return origin == null
                ? null
                : findCore(params.getLevel(), BlockPos.containing(origin), state);
    }

    @Override
    protected void affectNeighborsAfterRemoval(
            BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        BlockPos core = corePos(pos, state);
        Direction facing = state.getValue(FACING);
        BlockState air = Blocks.AIR.defaultBlockState();
        int removed = 0;
        // Check the core first. Without a loaded, matching core a broken part goes alone.
        for (int i = 0; i < LargeGeneratorCells.CELLS; i++) {
            if (i == state.getValue(CELL)) {
                continue;
            }
            BlockPos cell = LargeGeneratorCells.cellPos(core, facing, i);
            BlockGetter blocks = loadedAt(level, cell);
            if (blocks == null || blocks.getBlockState(cell) != state.setValue(CELL, i)) {
                if (i == 0) {
                    return;
                }
                continue;
            }
            if (level.setBlock(cell, air, SILENT_REMOVAL_FLAGS)) {
                removed |= 1 << i;
            }
        }

        // Earlier shape updates would destroy the remaining parts as orphans, one break per cell.
        for (int i = 0; i < LargeGeneratorCells.CELLS; i++) {
            if ((removed & (1 << i)) != 0) {
                BlockPos cell = LargeGeneratorCells.cellPos(core, facing, i);
                level.updateNeighborsAt(cell, this);
                air.updateNeighbourShapes(level, cell, Block.UPDATE_CLIENTS);
            }
        }
    }
}
