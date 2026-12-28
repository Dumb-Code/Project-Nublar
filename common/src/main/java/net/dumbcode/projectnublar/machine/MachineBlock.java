package net.dumbcode.projectnublar.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.effect.BlockBreakBurst;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The master cell of a framework machine: cell 0 of the footprint, which holds the machine's block
 * entity. The block state holds the placed parts ({@link #PARTS}), so every client knows the
 * machine's shape and look without a block entity packet. The other cells are
 * {@link MachinePartBlock}s.
 * <p>
 * A use on the master cell, or on any part cell, goes to the master: a part item of this machine
 * places its part; on an unfinished machine any other use shows "Add the &lt;part&gt; first" above
 * the hotbar and opens nothing; on a finished machine an upgrade item that an upgrade slot takes
 * goes in ({@code MachineBlockEntity.installUpgrade}), a stack that the machine's own hook takes
 * is used ({@code MachineBlockEntity.useHeldItem}), and any other use opens the machine's menu
 * ({@link MachineMenu}).
 * <p>
 * Removing any cell removes the whole machine once: the master's slots drop in its block entity's
 * {@code preRemoveSideEffects} (vanilla's container drop), the placed parts drop through
 * {@link #getDrops} (so a creative break drops none), and the other cells become air with no drop
 * and no break particles. The machine gives no comparator signal.
 */
public class MachineBlock extends BaseEntityBlock {
    /** The direction the machine's front faces; columns go to its counter-clockwise side. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The placed parts, one bit per part index; part 0 places the machine, so bit 0 is set. */
    public static final IntegerProperty PARTS =
            IntegerProperty.create("parts", 1, (1 << MachineDefinition.MAX_PARTS) - 1);
    /**
     * True while the block entity renderer draws the machine; false when the block model does.
     * The master's block entity sets it, only on its edges: true while the machine is unfinished,
     * while it works or is dark ({@code NO_POWER}), for
     * {@link MachineBlockEntity#ACTIVE_LOOK_TICKS} after work stops, while its screen is open,
     * and while its door swings shut.
     */
    public static final BooleanProperty ANIMATED = BooleanProperty.create("animated");
    /**
     * The power look of the idle block model: true while the machine has power
     * ({@code MachineBlockEntity.isPowered()}), so the block model shows its lit look, and false
     * for its unlit look. The master's block entity sets it only while {@link #ANIMATED} is
     * false, in the same block change as {@code ANIMATED} or on a power edge of the idle machine;
     * while the renderer draws the machine it keeps its last value, so work changes no block
     * state for it.
     */
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    /** The message that names the part a player must place first; its argument is the part. */
    public static final String PART_FIRST_KEY = "message.projectnublar.machine.part_first";

    /** The message for two parts that can both go on now; its arguments are the parts. */
    public static final String TWO_PARTS_KEY = "message.projectnublar.machine.two_parts";

    /** The message for three parts that can all go on now; its arguments are the parts. */
    public static final String THREE_PARTS_KEY = "message.projectnublar.machine.three_parts";

    /**
     * Added to the language key of a part's item: its name without the machine's ("Nest"), for the
     * messages above. They show at a machine, and three full names are wider than a small screen.
     */
    public static final String SHORT_NAME_SUFFIX = ".short";

    /** The message for each count of parts. No build has four that can go on at once. */
    private static final List<String> PART_KEYS =
            List.of(PART_FIRST_KEY, TWO_PARTS_KEY, THREE_PARTS_KEY);

    /**
     * Gives the registered master block of a machine name, so the codec of this block type
     * writes only the name.
     */
    private static final MapCodec<MachineBlock> CODEC = Codec.STRING.fieldOf("machine")
            .flatXmap(MachineBlock::byName, block -> DataResult.success(block.definition.name()));
    /** The flags of the first teardown pass: tell clients, but update no neighbour yet. */
    private static final int SILENT_REMOVAL_FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final MachineDefinition definition;

    /** What each part needs, by part index. Never changed. */
    private final int[] requiresMasks;

    private final MachineShapes shapes;
    private final Supplier<? extends MachineRegistration<?>> registration;

    /**
     * Makes the master block of one machine; {@link MachineRegistration#register} calls this.
     *
     * @param properties   the block properties, with the block's registry key
     * @param definition   the machine's definition
     * @param shapes       the machine's shape cache, shared with its part block
     * @param registration gives the machine's registration once registering is done
     */
    public MachineBlock(Properties properties, MachineDefinition definition, MachineShapes shapes,
            Supplier<? extends MachineRegistration<?>> registration) {
        super(properties);
        this.definition = Objects.requireNonNull(definition, "definition");
        this.requiresMasks = definition.requiresMasks();
        this.shapes = Objects.requireNonNull(shapes, "shapes");
        this.registration = Objects.requireNonNull(registration, "registration");
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PARTS, 1)
                .setValue(ANIMATED, true)
                .setValue(POWERED, false));
    }

    /** Returns the machine's definition. */
    public MachineDefinition definition() {
        return this.definition;
    }

    /** Returns the machine's registration: its blocks, block entity types and part items. */
    public MachineRegistration<?> registration() {
        return this.registration.get();
    }

    /**
     * Finds the master cell of the machine that a cell belongs to. It never loads a chunk.
     * <p>
     * A null result has two causes: the master cell's chunk is not loaded (the master may stand
     * there), or the master is gone. Code that offers nothing without a master (storage, a menu)
     * treats both the same. Code that would remove a part cell must remove it only when
     * {@link MachinePartBlock#isMasterGone} is true.
     *
     * @param level the level, or any block getter
     * @param pos   the cell's position
     * @param state the block state at {@code pos}
     * @return {@code pos} for a master cell; for a part cell, its master cell when that cell is
     *         loaded and holds this machine's master with the same facing; else null
     */
    public static @Nullable BlockPos findMaster(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof MachineBlock) {
            return pos;
        }
        if (state.getBlock() instanceof MachinePartBlock part
                && part.findMasterState(level, pos, state) != null) {
            return part.masterPos(state, pos);
        }
        return null;
    }

    /**
     * Returns where a cell of a machine stands, from the machine's one turned-offset table
     * ({@link MachineShapes#turnedCellOffset}).
     *
     * @param masterPos the master cell
     * @param facing    the machine's facing
     * @param cell      the cell index, from 0 to the definition's {@code cellCount() - 1}
     */
    BlockPos cellPos(BlockPos masterPos, Direction facing, int cell) {
        return masterPos.offset(this.shapes.turnedCellOffset(facing, cell));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotateCell(state, rotation);
    }

    static BlockState rotateCell(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirrorCell(state, mirror, this.definition,
                () -> registration().partBlock().get().defaultBlockState());
    }

    // Only the two ends of the first row can change block type. The parts mask comes
    // from the old master when its saved data arrive.
    static BlockState mirrorCell(BlockState state, Mirror mirror, MachineDefinition definition,
            Supplier<BlockState> otherBlock) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        Direction front = mirror.mirror(state.getValue(FACING));
        int cell = state.getValueOrElse(MachinePartBlock.CELL, 0);
        if (cell >= definition.cellCount()) {
            // A command can place a part outside the footprint. It is still an orphan.
            return state.setValue(FACING, front);
        }
        int reflected = definition.mirroredCell(cell);
        if (reflected == cell) {
            return state.setValue(FACING, front);
        }
        if (reflected == 0) {
            return otherBlock.get().setValue(PARTS, definition.fullPartsMask())
                    .setValue(FACING, front);
        }
        BlockState part = cell == 0 ? otherBlock.get() : state;
        return part.setValue(MachinePartBlock.CELL, reflected).setValue(FACING, front);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected MapCodec<MachineBlock> codec() {
        return CODEC;
    }

    private static DataResult<MachineBlock> byName(String name) {
        MachineRegistration<?> machine = MachineDefinitions.get(name);
        return machine == null
                ? DataResult.error(() -> "no framework machine named " + name)
                : DataResult.success(machine.block().get());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PARTS, ANIMATED, POWERED);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return registration().masterType().get().create(pos, state);
    }

    /**
     * Returns the work loop ({@link MachineBlockEntity#serverTick}) on the server, for the
     * machine's master block entity type; nothing on the client, which shows synced state only.
     */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level,
            BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? null
                : createTickerHelper(type, registration().masterType().get(),
                        MachineBlockEntity::serverTick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return this.shapes.cellShape(state.getValue(PARTS), state.getValue(FACING), 0);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return useOnMaster(hand, state, level, pos, player, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        return openOnMaster(state, level, pos, player);
    }

    /**
     * Handles a use on any cell of this machine, with the master's state. A part item of this
     * machine passes, so the item's own {@code useOn} places its part, unless its part is placed
     * already: then the use asks for the empty-hand use, so a spare part opens a finished
     * machine's menu. The base part always passes, because its item places a new machine. On an
     * unfinished machine the main hand also passes when the off hand holds a part of this machine
     * that can go on now ({@link MachineAssembly#canPlace}), so the off hand gets its turn; any
     * other use names above the hotbar what to place next ({@link #partFirstMessage(int, int)}),
     * as the hover box does, and ends the use (D461). On a
     * finished machine an upgrade that an upgrade slot takes goes in, the slot's old upgrade goes
     * back to the player, and the use ends; else a stack that the machine's own hook takes
     * ({@code MachineBlockEntity.useHeldItem}) ends the use; any other stack asks for the
     * empty-hand use, which opens the menu.
     *
     * @param hand        the hand that uses its stack
     * @param masterState the master's block state
     * @param level       the level
     * @param masterPos   the master cell
     * @param player      the player
     * @param hit         the original hit on the master or a part cell
     * @return {@code PASS} for a part item of this machine that is the base or not placed yet, or
     *         for the main hand with a part that can go on now in the off hand; {@code SUCCESS} on
     *         an unfinished machine, for an upgrade that goes in and for a stack that the machine's
     *         hook takes; else {@code TRY_WITH_EMPTY_HAND}
     */
    InteractionResult useOnMaster(InteractionHand hand, BlockState masterState, Level level,
            BlockPos masterPos, Player player, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (isPartItem(held)) {
            return isSparePart(held, masterState)
                    ? InteractionResult.TRY_WITH_EMPTY_HAND
                    : InteractionResult.PASS;
        }
        if (isAssembled(masterState)) {
            if (!(level.getBlockEntity(masterPos) instanceof MachineBlockEntity machine)) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            if (machine.isHandoverPending()) {
                return InteractionResult.PASS;
            }
            return machine.installUpgrade(player, hand) || machine.useHeldItem(player, hand, hit)
                    ? InteractionResult.SUCCESS
                    : InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (hand == InteractionHand.MAIN_HAND
                && canPlaceNow(player.getOffhandItem(), masterState)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.sendOverlayMessage(
                    partFirstMessage(masterState.getValue(PARTS), heldPart(player)));
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Opens the machine's menu for the player, after an empty-hand use on any cell of a finished
     * machine (D461: an unfinished machine opens nothing). The server opens it through
     * {@link MachineMenu#open}, which sends the master's block and then the menu with the master's
     * position, which the client menu reads.
     *
     * @param masterState the master's block state
     * @param level       the level
     * @param masterPos   the master cell
     * @param player      the player
     * @return {@code SUCCESS} on a finished machine; else {@code PASS}
     */
    InteractionResult openOnMaster(BlockState masterState, Level level, BlockPos masterPos,
            Player player) {
        if (!isAssembled(masterState)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(masterPos) instanceof MachineBlockEntity machine) {
            if (machine.isHandoverPending()) {
                return InteractionResult.PASS;
            }
            MachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Returns true when a click of a player who does not sneak leaves this machine alone and goes
     * on to a held item that starts a new build ({@link #useOnMaster}). Else the machine opens its
     * menu, or names the part that it needs next.
     *
     * @param player      the player, with an item that starts a build in the hand that clicks
     * @param masterState the master's block state
     */
    public boolean passesFirstPiece(Player player, BlockState masterState) {
        return isPartItem(player.getMainHandItem())
                || !isAssembled(masterState) && canPlaceNow(player.getOffhandItem(), masterState);
    }

    private boolean isPartItem(ItemStack stack) {
        return stack.getItem() instanceof MachinePartItem item && item.machine() == this;
    }

    /**
     * Returns true when the stack is a part item of this machine, not the base, whose part the
     * master's {@link #PARTS} already holds.
     */
    private boolean isSparePart(ItemStack stack, BlockState masterState) {
        return stack.getItem() instanceof MachinePartItem item && item.machine() == this
                && item.part() != 0 && (masterState.getValue(PARTS) & (1 << item.part())) != 0;
    }

    /** Returns true when the stack is a part item of this machine that can go on now. */
    private boolean canPlaceNow(ItemStack stack, BlockState masterState) {
        return stack.getItem() instanceof MachinePartItem item
                && item.machine() == this
                && MachineAssembly.canPlace(
                        masterState.getValue(PARTS), item.part(), this.requiresMasks[item.part()]);
    }

    /**
     * Returns the index of the part of this machine that a player holds in the main hand, else in
     * the off hand, or {@link MachineAssembly#NO_PART}.
     */
    public int heldPart(Player player) {
        int inMainHand = partOf(player.getMainHandItem());
        return inMainHand == MachineAssembly.NO_PART ? partOf(player.getOffhandItem()) : inMainHand;
    }

    private int partOf(ItemStack stack) {
        return stack.getItem() instanceof MachinePartItem item && item.machine() == this
                ? item.part()
                : MachineAssembly.NO_PART;
    }

    /** As {@link MachineAssembly#nextToward}, with the needs of this machine's parts. */
    public int nextToward(int placed, int heldPart) {
        return MachineAssembly.nextToward(placed, heldPart, this.requiresMasks);
    }

    private boolean isAssembled(BlockState masterState) {
        return MachineAssembly.isComplete(masterState.getValue(PARTS),
                this.definition.parts().size());
    }

    /**
     * Returns no menu provider. The machine's menu opens only with the master's position
     * ({@link #openOnMaster}); vanilla's spectator use would open it without one, which the
     * client menu cannot read.
     */
    @Override
    protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return null;
    }

    /**
     * Clears the text above the hotbar of the player whose part finished the machine, so an "Add
     * the &lt;part&gt; first" message stays no longer than its reason. On the server only; a
     * player with no connection (a GameTest's mock player) or none at all gets nothing.
     *
     * @param player the player who placed the last part, or null
     */
    static void clearPartFirst(@Nullable Player player) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            serverPlayer.sendOverlayMessage(Component.empty());
        }
    }

    /**
     * Names the part to place next on this machine: the action-bar message of a refused use and the
     * state line of an unfinished machine's hover box ({@link #partFirstMessage(int, int, int[],
     * IntFunction)}).
     *
     * @param placed the machine's placed parts, with at least one missing
     * @param heldPart the part that the player holds, or {@link MachineAssembly#NO_PART}
     * @return the message
     */
    MutableComponent partFirstMessage(int placed, int heldPart) {
        return partFirstMessage(
                placed,
                heldPart,
                this.requiresMasks,
                index -> registration().partItems().get(index).get());
    }

    /**
     * Names the part to place next on an unfinished build, the same for a refused use and for the
     * hover box. For a held part it is the next one on the way to it ({@link
     * MachineAssembly#nextToward}), and for a held part that is placed already the first missing
     * one: "Add the A first". With no part in a hand it is each part that can go on now: "Add the
     * A, B or C".
     *
     * @param placed the placed parts, with at least one missing
     * @param heldPart the part that the player holds, or {@link MachineAssembly#NO_PART}
     * @param requiresMasks for each part of the build, the parts that it needs
     * @param partItem gives the item of a part, whose short name the message shows
     * @return the message
     */
    public static MutableComponent partFirstMessage(
            int placed, int heldPart, int[] requiresMasks, IntFunction<? extends Item> partItem) {
        int named = MachineAssembly.placeableMask(placed, requiresMasks);
        if (heldPart != MachineAssembly.NO_PART) {
            int next = MachineAssembly.nextToward(placed, heldPart, requiresMasks);
            named = next == MachineAssembly.NO_PART ? Integer.lowestOneBit(named) : 1 << next;
        }
        List<Component> names = new ArrayList<>(PART_KEYS.size());
        for (int part = 0; part < requiresMasks.length; part++) {
            if ((named & (1 << part)) != 0) {
                names.add(
                        Component.translatable(
                                partItem.apply(part).getDescriptionId() + SHORT_NAME_SUFFIX));
            }
        }
        return Component.translatable(PART_KEYS.get(names.size() - 1), names.toArray());
    }

    /**
     * Returns the creative item that places this machine finished
     * ({@link MachineRegistration#assembledItem}), for pick block; an unfinished machine gives the
     * same item. No block item maps to this block, so vanilla's own answer is empty. A pick with
     * data (Ctrl) gets its data from the game's pick handler, and the item ignores it.
     */
    @Override
    @SuppressWarnings("deprecation") // Only for NeoForge, whose own hook calls this one.
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
            boolean includeData) {
        return new ItemStack(registration().assembledItem().get());
    }

    /** Limits the break effect to the master cell even when the outline spans the machine. */
    @Override
    protected void spawnDestroyParticles(Level level, Player player, BlockPos pos,
            BlockState state) {
        BlockBreakBurst.spawn(level, player, pos, state);
    }

    /**
     * Returns one item per placed part. Each painted part carries its own paint and the glass part
     * carries the window colour too. A loot query without the master gives plain parts.
     */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<Supplier<MachinePartItem>> items = registration().partItems();
        MachineDye dye;
        int placed;
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY)
                instanceof MachineBlockEntity owner) {
            // Loot can run before removal. If the source is away, use the master's own data.
            owner.takeHandover();
            placed = owner.partsMask();
            dye = owner.dye();
        } else {
            placed = state.getValue(PARTS);
            dye = MachineDye.NONE;
        }
        List<ItemStack> drops = new ArrayList<>(items.size());
        for (int part = 0; part < items.size(); part++) {
            if ((placed & (1 << part)) == 0) {
                continue;
            }
            ItemStack stack = new ItemStack(items.get(part).get());
            // A null colour leaves the stack plain, so it stacks with the plain parts.
            if (this.definition.parts().get(part).painted()) {
                stack.set(MachinePartItem.BODY_DYE, dye.body(part));
            }
            if (part == this.definition.glassPart()) {
                stack.set(MachinePartItem.GLASS_DYE, dye.glass());
            }
            drops.add(stack);
        }
        return drops;
    }

    /**
     * Removes the part cells of the machine after the master cell is removed. No comparator update
     * goes out: the machine gives no comparator signal.
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
            boolean movedByPiston) {
        removePartCells(level, pos, state.getValue(FACING));
    }

    /**
     * Sets every part cell of the machine whose master stood at {@code masterPos} to air, with no
     * drop and no break particles. A cell is removed only when it is this machine's part block and
     * its master position is {@code masterPos}, so a neighbouring machine keeps its cells, and a
     * cell in an unloaded chunk stays (it removes itself when it next updates).
     * <p>
     * The first pass sets the cells to air and updates no neighbour, so no cell sees its master
     * gone while it still stands and removes itself with break particles. The second pass sends
     * the neighbour and shape updates that the first pass held back.
     */
    private void removePartCells(ServerLevel level, BlockPos masterPos, Direction facing) {
        BlockState air = Blocks.AIR.defaultBlockState();
        int cellCount = this.definition.cellCount();
        int removed = 0;
        for (int cell = 1; cell < cellCount; cell++) {
            BlockPos cellPos = cellPos(masterPos, facing, cell);
            if (level.isLoaded(cellPos)
                    && isPartOf(level.getBlockState(cellPos), cellPos, masterPos)) {
                level.setBlock(cellPos, air, SILENT_REMOVAL_FLAGS);
                removed |= 1 << cell;
            }
        }
        Block partBlock = registration().partBlock().get();
        for (int cell = 1; cell < cellCount; cell++) {
            if ((removed & (1 << cell)) != 0) {
                BlockPos cellPos = cellPos(masterPos, facing, cell);
                level.updateNeighborsAt(cellPos, partBlock);
                air.updateNeighbourShapes(level, cellPos, Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * Returns true when no entity that blocks building (a player, a mob) stands in the space that
     * a new parts mask adds to the machine: the shape of {@code newPartsMask} less the shape of
     * the parts that stand now. A part goes on only then, so it never closes around an entity.
     *
     * @param level        the level
     * @param masterPos    the master cell
     * @param masterState  the master's block state now
     * @param newPartsMask the parts mask with the new part
     * @return true when the added space holds no such entity
     */
    public boolean isUnobstructed(Level level, BlockPos masterPos, BlockState masterState,
            int newPartsMask) {
        Direction facing = masterState.getValue(FACING);
        // Cell 0's shape is the whole machine's shape, relative to the master cell.
        VoxelShape added = Shapes.join(this.shapes.cellShape(newPartsMask, facing, 0),
                this.shapes.cellShape(masterState.getValue(PARTS), facing, 0),
                BooleanOp.ONLY_FIRST);
        return added.isEmpty() || level.isUnobstructed(null, added.move(masterPos));
    }

    /**
     * Checks that every part cell of the machine stands, for a master whose block entity was just
     * made or loaded. A part cell removed while the master's chunk was not loaded could not
     * remove the master ({@code MachinePartBlock.affectNeighborsAfterRemoval} loads no chunk), so
     * the master finds the gap here and the machine goes by the break rule: the master breaks
     * with drops, so its slots and its placed parts drop once, and the other cells go with it. A
     * cell outside the world's bounds (a command can place such a master) is gone too. It loads no
     * chunk.
     *
     * @param level       the server level
     * @param masterPos   the master cell
     * @param masterState the master's block state
     * @return true when the check is done: every cell stands, or the machine was removed; false
     *         when a cell's chunk is not loaded, so the caller checks again later
     */
    boolean checkPartCells(ServerLevel level, BlockPos masterPos, BlockState masterState) {
        Direction facing = masterState.getValue(FACING);
        for (int cell = 1; cell < this.definition.cellCount(); cell++) {
            BlockPos cellPos = cellPos(masterPos, facing, cell);
            boolean inBounds = level.isInValidBounds(cellPos);
            if (inBounds && !level.isLoaded(cellPos)) {
                return false;
            }
            if (!inBounds || !isPartOf(level.getBlockState(cellPos), cellPos, masterPos)) {
                level.destroyBlock(masterPos, true);
                return true;
            }
        }
        return true;
    }

    boolean isPartOf(BlockState cellState, BlockPos cellPos, BlockPos masterPos) {
        return cellState.getBlock() instanceof MachinePartBlock part
                && part.definition() == this.definition
                && part.isInFootprint(cellState)
                && part.masterPos(cellState, cellPos).equals(masterPos);
    }
}
