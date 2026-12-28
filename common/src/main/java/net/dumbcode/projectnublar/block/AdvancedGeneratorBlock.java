package net.dumbcode.projectnublar.block;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.effect.BlockBreakBurst;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorPartBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.PlacementCells;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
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

/** The sixteen conducting cells of a Advanced Generator. Only cell zero owns power and drops. */
public final class AdvancedGeneratorBlock extends GeneratorBlock {
    /** Index in the turned footprint, with the upper cells numbered eight through fifteen. */
    public static final IntegerProperty CELL =
            IntegerProperty.create("cell", 0, AdvancedGeneratorCells.CELLS - 1);

    /** One bit per fitted part. Every cell holds the same mask. */
    public static final IntegerProperty PARTS =
            IntegerProperty.create("parts", 1, AdvancedGeneratorParts.FULL_MASK);

    private static final MapCodec<AdvancedGeneratorBlock> ADVANCED_CODEC =
            simpleCodec(AdvancedGeneratorBlock::new);
    private static final int SILENT_REMOVAL_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Creates a generator whose plain front points along the placer's facing. */
    public AdvancedGeneratorBlock(Properties properties) {
        super(properties, Kind.ADVANCED);
        // Saved cells with no parts property belong to complete generators.
        registerDefaultState(
                stateDefinition
                        .any()
                        .setValue(FACING, Direction.NORTH)
                        .setValue(CELL, 0)
                        .setValue(PARTS, AdvancedGeneratorParts.FULL_MASK));
    }

    @Override
    protected MapCodec<AdvancedGeneratorBlock> codec() {
        return ADVANCED_CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL, PARTS);
    }

    /** Returns whether this generator cell has all five parts. */
    public static boolean isComplete(BlockState state) {
        return MachineAssembly.isComplete(state.getValue(PARTS), AdvancedGeneratorParts.COUNT);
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
                .setValue(CELL, AdvancedGeneratorCells.mirroredCell(state.getValue(CELL)));
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AdvancedGeneratorCells.outline(
                state.getValue(PARTS), state.getValue(FACING), state.getValue(CELL));
    }

    @Override
    protected VoxelShape getCollisionShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AdvancedGeneratorCells.collision(
                state.getValue(PARTS), state.getValue(FACING), state.getValue(CELL));
    }

    /** Keep the sound and chips at the broken cell even when the outline spans all 16 cells. */
    @Override
    protected void spawnDestroyParticles(
            Level level, Player player, BlockPos pos, BlockState state) {
        BlockBreakBurst.spawn(level, player, pos, state);
    }

    @Override
    public boolean isSource(BlockState state) {
        return state.getValue(CELL) == 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isSource(state)
                ? new AdvancedGeneratorBlockEntity(pos, state)
                : new AdvancedGeneratorPartBlockEntity(pos, state);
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
                    BlockInit.ADVANCED_GENERATOR_BLOCK_ENTITY.get(),
                    (world, pos, current, core) -> core.particleTick(world, current));
        }
        return createTickerHelper(
                type,
                BlockInit.ADVANCED_GENERATOR_BLOCK_ENTITY.get(),
                (world, pos, current, core) -> core.tick(world, pos, current, core));
    }

    /** Returns the core position for this generator cell without reading another chunk. */
    public static BlockPos corePos(BlockPos pos, BlockState state) {
        return AdvancedGeneratorCells.corePos(pos, state.getValue(FACING), state.getValue(CELL));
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

    // All properties must match. A nearby generator can occupy a missing cell.
    private static @Nullable BlockGetter matchingCore(
            BlockGetter level, BlockPos core, BlockState state) {
        BlockGetter blocks = loadedAt(level, core);
        return blocks != null && blocks.getBlockState(core) == state.setValue(CELL, 0)
                ? blocks
                : null;
    }

    /** Returns the live owner of this cell, or null without loading a missing chunk. */
    public static @Nullable AdvancedGeneratorBlockEntity findCore(
            BlockGetter level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof AdvancedGeneratorBlock)) {
            return null;
        }
        BlockPos core = corePos(pos, state);
        BlockGetter blocks = matchingCore(level, core, state);
        return blocks != null
                        && blocks.getBlockEntity(core) instanceof AdvancedGeneratorBlockEntity owner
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

    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (ItemInit.isGeneratorPart(stack.getItem())) {
            return ItemInit.isSpareGeneratorPart(stack.getItem(), state.getValue(PARTS))
                    ? InteractionResult.TRY_WITH_EMPTY_HAND
                    : InteractionResult.PASS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /**
     * {@inheritDoc} A generator part in the main hand passes. An unfinished generator passes any
     * other item there, and a finished one opens its menu.
     */
    @Override
    public boolean passesFirstPiece(Player player, BlockState state) {
        ItemStack inMainHand = player.getMainHandItem();
        return ItemInit.isGeneratorPart(inMainHand.getItem())
                || !isComplete(state) && !inMainHand.isEmpty();
    }

    private static boolean canPlacePart(int placed, int part) {
        return MachineAssembly.canPlace(placed, part, AdvancedGeneratorParts.requiresMask(part));
    }

    private static boolean canPlaceNow(ItemStack stack, int placed) {
        if (!ItemInit.isGeneratorPart(stack.getItem())) {
            return false;
        }
        // The Chassis starts a new generator. Only the other parts fit an existing one.
        var parts = ItemInit.ADVANCED_GENERATOR_PARTS;
        for (int part = AdvancedGeneratorParts.HOUSING; part < parts.size(); part++) {
            if (stack.getItem() == parts.get(part).get()) {
                return canPlacePart(placed, part);
            }
        }
        return false;
    }

    /**
     * Checks the footprint and the space the part adds on both sides without loading chunks. The
     * server fits the part before it notifies neighbours. The caller handles the item and sound. On
     * the client this only checks, for the click and for the ghost of the part.
     */
    public static boolean tryAddPart(
            Level level, BlockPos core, BlockState base, int part, @Nullable Player player) {
        int placed = base.getValue(PARTS);
        if (!canPlacePart(placed, part)) {
            return false;
        }
        int updated = placed | (1 << part);
        var cells = new BlockPos[AdvancedGeneratorCells.CELLS];
        Direction facing = base.getValue(FACING);
        for (int i = 0; i < cells.length; i++) {
            BlockPos pos = AdvancedGeneratorCells.cellPos(core, facing, i);
            var blocks = loadedAt(level, pos);
            if (blocks == null || blocks.getBlockState(pos) != base.setValue(CELL, i)) {
                return false;
            }
            if (!PlacementCells.canAddPart(
                    level,
                    pos,
                    AdvancedGeneratorCells.collision(placed, facing, i),
                    AdvancedGeneratorCells.collision(updated, facing, i),
                    player)) {
                return false;
            }
            cells[i] = pos;
        }

        if (level.isClientSide()) {
            return true;
        }
        var owner = findCore(level, core, base);
        if (owner == null || !owner.takeHandover()) {
            return false;
        }
        return updateParts(level, cells, base, base.setValue(PARTS, updated));
    }

    /** Gives a part that was just fitted the paint of its item, or its original paint for null. */
    public static void paintPart(Level level, BlockPos core, int part, @Nullable DyeColor paint) {
        if (level.getBlockEntity(core) instanceof AdvancedGeneratorBlockEntity owner) {
            owner.setDye(owner.dye().withBody(part, paint));
        }
    }

    private static boolean updateParts(
            Level level, BlockPos[] cells, BlockState before, BlockState after) {
        // A shape update while the masks differ would see an orphan.
        for (int i = 0; i < cells.length; i++) {
            if (!level.setBlock(cells[i], after.setValue(CELL, i), SILENT_REMOVAL_FLAGS)) {
                for (int j = 0; j < i; j++) {
                    level.setBlock(cells[j], before.setValue(CELL, j), SILENT_REMOVAL_FLAGS);
                }
                return false;
            }
        }
        for (int i = 0; i < cells.length; i++) {
            BlockPos pos = cells[i];
            level.updateNeighborsAt(pos, after.getBlock());
            after.setValue(CELL, i).updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
            PowerHooks.memberChanged(level, pos);
        }
        return true;
    }

    /** Resolves the painted hull from any of the sixteen cells without loading a chunk. */
    @Override
    protected @Nullable AdvancedGeneratorBlockEntity dyeOwner(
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
        if (!isComplete(state)) {
            if (!player.getMainHandItem().isEmpty()
                    || canPlaceNow(player.getOffhandItem(), state.getValue(PARTS))) {
                return InteractionResult.PASS;
            }
            owner.sendPartFirst(player);
            return InteractionResult.SUCCESS;
        }
        if (owner.isHandoverPending()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()
                || AdvancedGeneratorCells.isPumpHit(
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
        if (owner == null && !isSource(state)) {
            return List.of();
        }
        if (owner != null) {
            // A blast can ask before the first tick. If the source is away, use the core as is.
            owner.takeHandover();
            params.withOptionalParameter(LootContextParams.BLOCK_ENTITY, owner);
        }

        int placed = state.getValue(PARTS);
        List<ItemStack> drops = new ArrayList<>(AdvancedGeneratorParts.COUNT);
        for (int part = 0; part < AdvancedGeneratorParts.COUNT; part++) {
            if ((placed & (1 << part)) == 0) {
                continue;
            }
            var stack = new ItemStack(ItemInit.ADVANCED_GENERATOR_PARTS.get(part).get());
            if (owner != null) {
                stack.set(DataComponentInit.BODY_DYE.get(), owner.dye().body(part));
                if (part == AdvancedGeneratorParts.CHASSIS) {
                    stack.set(DataComponents.CUSTOM_NAME, owner.getCustomName());
                }
            }
            drops.add(stack);
        }
        return drops;
    }

    private static @Nullable AdvancedGeneratorBlockEntity ownerForDrops(
            BlockState state, LootParams.Builder params) {
        var entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof AdvancedGeneratorBlockEntity core) {
            return core;
        }
        if (entity instanceof AdvancedGeneratorPartBlockEntity part) {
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
        for (int i = 0; i < AdvancedGeneratorCells.CELLS; i++) {
            if (i == state.getValue(CELL)) {
                continue;
            }
            BlockPos cell = AdvancedGeneratorCells.cellPos(core, facing, i);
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
        for (int i = 0; i < AdvancedGeneratorCells.CELLS; i++) {
            if ((removed & (1 << i)) != 0) {
                BlockPos cell = AdvancedGeneratorCells.cellPos(core, facing, i);
                level.updateNeighborsAt(cell, this);
                air.updateNeighbourShapes(level, cell, Block.UPDATE_CLIENTS);
            }
        }
    }
}
