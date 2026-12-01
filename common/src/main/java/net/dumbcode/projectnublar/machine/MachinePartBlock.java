package net.dumbcode.projectnublar.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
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
 * other cells. A cell whose master is gone (a command or a world edit removed
 * it) removes itself, with no drop, at its next shape update or use. A cell with no master, or a
 * cell index outside its machine's footprint, has a full cube shape.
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
    /** Each cell's offset from the master, turned to each facing. */
    private final Vec3i[] cellOffsets;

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
        this.cellOffsets = MachineBlock.turnedCellOffsets(definition);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CELL, 1));
    }

    /** Returns the definition of this cell's machine. */
    MachineDefinition definition() {
        return this.definition;
    }

    /**
     * Returns where this cell's master cell stands, worked out from the cell's facing and index.
     * The master may be missing; {@link MachineBlock#findMaster} checks it.
     *
     * @param state this block's state at {@code pos}
     * @param pos   the cell's position
     * @return the master cell's position
     * @throws IndexOutOfBoundsException when the state's cell index is outside the footprint
     */
    public BlockPos masterPos(BlockState state, BlockPos pos) {
        int cell = state.getValue(CELL);
        if (!isInFootprint(state)) {
            throw new IndexOutOfBoundsException("machine " + this.definition.name() + ": cell "
                    + cell + " is not one of its " + this.definition.cellCount() + " cells");
        }
        return pos.subtract(this.cellOffsets[
                MachineBlock.offsetIndex(this.definition, state.getValue(FACING), cell)]);
    }

    /** Returns true when the state's cell index is inside its machine's footprint. */
    boolean isInFootprint(BlockState state) {
        return state.getValue(CELL) < this.definition.cellCount();
    }

    /**
     * Returns the block state of this cell's master. It never loads a chunk.
     *
     * @return the master's state when the master cell is loaded and holds this machine's master
     *         with the same facing; else null
     */
    @Nullable BlockState findMasterState(BlockGetter level, BlockPos pos, BlockState state) {
        if (!isInFootprint(state)) {
            return null;
        }
        BlockPos masterPos = masterPos(state, pos);
        if (level instanceof Level world && !world.isLoaded(masterPos)) {
            return null;
        }
        BlockState master = level.getBlockState(masterPos);
        boolean isMaster = master.getBlock() instanceof MachineBlock machine
                && machine.definition() == this.definition
                && master.getValue(MachineBlock.FACING) == state.getValue(FACING);
        return isMaster ? master : null;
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

    /** Turns the cell to air when its master is gone (T2); the air then drops nothing. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level,
            ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, RandomSource random) {
        return findMasterState(level, pos, state) == null ? Blocks.AIR.defaultBlockState() : state;
    }

    /** Sends the use to the master; a cell with no master removes itself instead (T2). */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockState master = findMasterState(level, pos, state);
        if (master == null) {
            return removeOrphan(level, pos, player);
        }
        return ((MachineBlock) master.getBlock()).useOnMaster(hand, master, level, player);
    }

    /**
     * Opens the master's menu: vanilla calls this cell's own empty-hand use, so it forwards it. A
     * cell with no master removes itself instead (T2).
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        BlockState master = findMasterState(level, pos, state);
        if (master == null) {
            return removeOrphan(level, pos, player);
        }
        return ((MachineBlock) master.getBlock()).openOnMaster(master, level,
                masterPos(state, pos), player);
    }

    private static InteractionResult removeOrphan(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide()) {
            level.destroyBlock(pos, false, player);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Drops the machine's placed parts through the master's {@code getDrops} when a player who
     * gets drops breaks this cell. It must happen here: by the time vanilla asks this cell for its
     * drops, removing the cell has already removed the master.
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state,
            Player player) {
        if (level instanceof ServerLevel && !player.preventsBlockDrops()
                && player.hasCorrectToolForDrops(state)) {
            BlockState master = findMasterState(level, pos, state);
            if (master != null) {
                BlockPos masterPos = masterPos(state, pos);
                Block.dropResources(master, level, masterPos, level.getBlockEntity(masterPos),
                        player, player.getMainHandItem());
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Returns the master's drops while the master still stands (an explosion or a
     * {@code destroyBlock} that drops asks before it removes the cell); else nothing.
     */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        if (origin == null) {
            return List.of();
        }
        BlockState master = findMasterState(params.getLevel(), BlockPos.containing(origin), state);
        return master == null ? List.of() : master.getDrops(params);
    }

    /** Removes the master after this cell is removed; the master then removes the other cells. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
            boolean movedByPiston) {
        if (findMasterState(level, pos, state) != null) {
            level.setBlock(masterPos(state, pos), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
