package net.dumbcode.projectnublar.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.effect.BlockBreakBurst;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Every cell of a framework machine except the master: it holds its facing and its cell index,
 * and finds its master from them. It has no item and no loot table; its shape follows the parts
 * that the master's block state holds, so it is dynamic.
 * <p>
 * A use, with an item or with an empty hand, goes to the master ({@link MachineBlock}), so it
 * also opens the master's menu. Removing this cell removes the master, and the master removes the
 * other cells. A cell whose master is gone (a command or a world edit removed it, see
 * {@link #isMasterGone}) goes away at use or one tick after a shape update, with no drop. A cell
 * whose master cell is in a chunk that is not loaded stays and does nothing until that chunk
 * loads. A cell with no master found, or a cell index outside its machine's footprint, has a full
 * cube shape.
 */
public class MachinePartBlock extends BaseEntityBlock {
    /** The facing of the cell's machine. */
    public static final EnumProperty<Direction> FACING = MachineBlock.FACING;
    /** The cell's index in the machine's footprint; cell 0 is the master, so it is never here. */
    public static final IntegerProperty CELL =
            IntegerProperty.create("cell", 1, MachineDefinition.MAX_CELLS - 1);

    /**
     * Gives the registered part block of a machine name, so the codec of this block type writes
     * only the name.
     */
    private static final MapCodec<MachinePartBlock> CODEC = Codec.STRING.fieldOf("machine")
            .flatXmap(MachinePartBlock::byName,
                    block -> DataResult.success(block.definition.name()));

    private final MachineDefinition definition;
    private final MachineShapes shapes;
    private final Supplier<? extends MachineRegistration<?>> registration;

    /**
     * Makes the part block of one machine; {@link MachineRegistration#register} calls this.
     *
     * @param properties   the block properties, with the block's registry key
     * @param definition   the machine's definition
     * @param shapes       the machine's shape cache, shared with its master block
     * @param registration gives the machine's registration once registering is done
     */
    public MachinePartBlock(Properties properties, MachineDefinition definition,
            MachineShapes shapes, Supplier<? extends MachineRegistration<?>> registration) {
        super(properties);
        this.definition = Objects.requireNonNull(definition, "definition");
        this.shapes = Objects.requireNonNull(shapes, "shapes");
        this.registration = Objects.requireNonNull(registration, "registration");
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CELL, 1));
    }

    /** Returns the definition of this cell's machine. */
    MachineDefinition definition() {
        return this.definition;
    }

    /**
     * Returns where this cell's master cell stands, worked out from the cell's facing and index
     * with the machine's one turned-offset table ({@link MachineShapes#turnedCellOffset}). The
     * master may be missing; {@link MachineBlock#findMaster} checks it.
     *
     * @param state this block's state at {@code pos}
     * @param pos   the cell's position
     * @return the master cell's position
     * @throws IndexOutOfBoundsException when the state's cell index is outside the footprint
     */
    public BlockPos masterPos(BlockState state, BlockPos pos) {
        return pos.subtract(
                this.shapes.turnedCellOffset(state.getValue(FACING), state.getValue(CELL)));
    }

    /**
     * Returns true when the state's cell index is inside its machine's footprint; only then may a
     * caller ask for {@link #masterPos}.
     */
    public boolean isInFootprint(BlockState state) {
        return state.getValue(CELL) < this.definition.cellCount();
    }

    /**
     * Returns the block state of this cell's master. It never loads a chunk.
     *
     * @return the master's state when the master cell is loaded and holds this machine's master
     *         with the same facing; null when the master cell's chunk is not loaded or the master
     *         is gone, which {@link #isMasterGone} tells apart
     */
    @Nullable BlockState findMasterState(BlockGetter level, BlockPos pos, BlockState state) {
        if (!isInFootprint(state)) {
            return null;
        }
        BlockPos masterPos = masterPos(state, pos);
        if (!isLoaded(level, masterPos)) {
            return null;
        }
        BlockState master = level.getBlockState(masterPos);
        return holdsMaster(master, state) ? master : null;
    }

    /**
     * Returns true when this cell's master is gone for good, so the cell may remove itself: the
     * cell index is outside the footprint, the master cell is outside the world's bounds (a
     * command can place such a cell), or the master cell is loaded and holds no master of this
     * machine with the same facing. A master cell in a chunk that is not loaded is not gone (the
     * master may stand there): this returns false. It never loads a chunk.
     *
     * @param level the level, or any block getter
     * @param pos   the cell's position
     * @param state this block's state at {@code pos}
     * @return true when the master is gone; false when it stands or its chunk is not loaded
     */
    public boolean isMasterGone(BlockGetter level, BlockPos pos, BlockState state) {
        if (!isInFootprint(state)) {
            return true;
        }
        BlockPos masterPos = masterPos(state, pos);
        if (level instanceof Level world && !world.isInValidBounds(masterPos)) {
            return true;
        }
        return isLoaded(level, masterPos) && !holdsMaster(level.getBlockState(masterPos), state);
    }

    /** Returns false only for a level whose chunk at {@code pos} is not loaded. */
    private static boolean isLoaded(BlockGetter level, BlockPos pos) {
        return !(level instanceof Level world) || world.isLoaded(pos);
    }

    private boolean holdsMaster(BlockState candidate, BlockState partState) {
        return candidate.getBlock() instanceof MachineBlock machine
                && machine.definition() == this.definition
                && candidate.getValue(MachineBlock.FACING) == partState.getValue(FACING);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return MachineBlock.rotateCell(state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return MachineBlock.mirrorCell(state, mirror, this.definition,
                () -> this.registration.get().block().get().defaultBlockState());
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected MapCodec<MachinePartBlock> codec() {
        return CODEC;
    }

    private static DataResult<MachinePartBlock> byName(String name) {
        MachineRegistration<?> machine = MachineDefinitions.get(name);
        return machine == null
                ? DataResult.error(() -> "no framework machine named " + name)
                : DataResult.success(machine.partBlock().get());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.registration.get().partType().get().create(pos, state);
    }

    /** Returns this cell's share of the placed parts' shapes; a full cube with no master. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        BlockState master = findMasterState(level, pos, state);
        if (master == null) {
            return Shapes.block();
        }
        return this.shapes.cellShape(master.getValue(MachineBlock.PARTS),
                master.getValue(MachineBlock.FACING), state.getValue(CELL));
    }

    /** A structure can place this cell before its master. Give it one tick to arrive. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level,
            ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, RandomSource random) {
        if (!level.isClientSide() && isMasterGone(level, pos, state)) {
            ticks.scheduleTick(pos, this, 1);
        }
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isMasterGone(level, pos, state)) {
            level.removeBlock(pos, false);
        }
    }

    /**
     * Sends the use to the master. A cell whose master is gone removes itself instead (T2); a
     * cell whose master cell is not loaded does nothing.
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockState master = findMasterState(level, pos, state);
        if (master == null) {
            return useWithNoMaster(state, level, pos, player);
        }
        return ((MachineBlock) master.getBlock()).useOnMaster(hand, master, level,
                masterPos(state, pos), player, hit);
    }

    /**
     * Opens the master's menu: vanilla calls this cell's own empty-hand use, so it forwards it. A
     * cell whose master is gone removes itself instead (T2); a cell whose master cell is not
     * loaded does nothing.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        BlockState master = findMasterState(level, pos, state);
        if (master == null) {
            return useWithNoMaster(state, level, pos, player);
        }
        return ((MachineBlock) master.getBlock()).openOnMaster(master, level,
                masterPos(state, pos), player);
    }

    /**
     * Removes the cell when its master is gone and returns {@code SUCCESS}; returns {@code PASS}
     * and changes nothing when the master cell's chunk is not loaded.
     */
    private InteractionResult useWithNoMaster(BlockState state, Level level, BlockPos pos,
            Player player) {
        if (!isMasterGone(level, pos, state)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.destroyBlock(pos, false, player);
        }
        return InteractionResult.SUCCESS;
    }

    /** Returns the master's pick block item; nothing when no master is found. */
    @Override
    @SuppressWarnings("deprecation") // Only for NeoForge, whose own hook calls this one.
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
            boolean includeData) {
        BlockState master = findMasterState(level, pos, state);
        return master == null
                ? ItemStack.EMPTY
                : master.getCloneItemStack(level, masterPos(state, pos), includeData);
    }

    /** Centres the break effect on the part cell the player hit. */
    @Override
    protected void spawnDestroyParticles(Level level, Player player, BlockPos pos,
            BlockState state) {
        BlockBreakBurst.spawn(level, player, pos, state);
    }

    /** Use the master's loot and keep the origin at the broken cell. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        MachineBlockEntity owner = ownerForDrops(state, params);
        if (owner == null) {
            return List.of();
        }
        return owner.getBlockState().getDrops(
                params.withOptionalParameter(LootContextParams.BLOCK_ENTITY, owner));
    }

    private static @Nullable MachineBlockEntity ownerForDrops(BlockState state,
            LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY)
                instanceof MachinePartBlockEntity part) {
            return part.ownerForDrops();
        }
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        return origin == null ? null : MachinePartBlockEntity.findMaster(
                params.getLevel(), BlockPos.containing(origin), state);
    }

    /**
     * Removes the master after this cell is removed; the master then removes the other cells. A
     * master in a chunk that is not loaded stays; it finds this cell gone when its block entity
     * loads ({@code MachineBlock.checkPartCells}).
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
            boolean movedByPiston) {
        if (findMasterState(level, pos, state) != null) {
            level.setBlock(masterPos(state, pos), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
