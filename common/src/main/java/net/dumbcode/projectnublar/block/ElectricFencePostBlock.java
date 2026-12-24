package net.dumbcode.projectnublar.block;

import net.dumbcode.projectnublar.block.api.fence.BlockConnectableBase;
import net.dumbcode.projectnublar.block.api.fence.ConnectableBlockEntity;
import net.dumbcode.projectnublar.block.api.fence.Connection;
import net.dumbcode.projectnublar.block.api.fence.ConnectionType;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFenceBase;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.LineUtils;
import net.dumbcode.projectnublar.world.FenceReports;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A fence post column. Each post is {@code type.getHeight()} blocks tall; the
 * {@code indexProperty} value is the block's height within the column (0 = base). The
 * {@code powered} and index blockstate property names are frozen contracts.
 */
public class ElectricFencePostBlock extends BlockConnectableBase implements EntityBlock {

    public final ConnectionType type;
    public final IntegerProperty indexProperty;
    public static final BooleanProperty POWERED_PROPERTY = BooleanProperty.create("powered");

    /** Re-entrancy guard while a column tears itself down */
    private static boolean destroying = false;

    /** Maximum wire run length in blocks. */
    public static final int LIMIT = 15;

    /**
     * Makes a post block. The top block of a powered post gives the light of its type; every other
     * state gives none.
     *
     * @param properties    the block properties
     * @param type          the post's type: its height and its light
     * @param indexProperty the property of the block's height in the column
     */
    public ElectricFencePostBlock(Properties properties, ConnectionType type, IntegerProperty indexProperty) {
        // The Block constructor reads the light of every state before the fields below are set,
        // so the light function reads the parameters.
        super(properties.lightLevel(state -> lightLevel(state, type, indexProperty)));
        this.type = type;
        this.indexProperty = indexProperty;
        this.registerDefaultState(this.stateDefinition.any().setValue(POWERED_PROPERTY, false).setValue(indexProperty,0));
    }

    /** Returns the type's light for the top block of a powered post, else 0. */
    private static int lightLevel(
            BlockState state, ConnectionType type, IntegerProperty indexProperty) {
        boolean top = state.getValue(indexProperty) == type.getHeight() - 1;
        return state.getValue(POWERED_PROPERTY) && top ? type.getLightLevel() : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED_PROPERTY);
        super.createBlockStateDefinition(builder);
    }

    /**
     * The GeckoLib block entity renderer ({@code ElectricFenceRenderer}) draws the post. Not
     * {@code MODEL}: the post blocks have no blockstate or model, so {@code MODEL} would draw the
     * missing-model cube (P81).
     */
    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getDefaultShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        BlockEntity entity = world.getBlockEntity(pos);
        if (entity instanceof BlockEntityElectricFencePole) {
            return ((BlockEntityElectricFencePole) entity).getCachedShape();
        }
        return Shapes.block();
    }


    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        boolean flag = true;
        for (int i = 0; i < this.type.getHeight(); i++) {
            // TODO(BUG): the block above is asked with the post's own state, not its own, so this
            // passes for almost any block above (kept as on 1.20.1; the AT/AW makes the call public, P82).
            flag &= world.getBlockState(pos.above(i)).getBlock().canBeReplaced(state, Fluids.EMPTY);
        }
        return flag;
    }


    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(this.indexProperty, 0);
    }

    @Override
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean p_220082_5_) {
        if (!world.isClientSide() && !state.is(old.getBlock()) && state.getValue(indexProperty) == 0) {
            for (int i = 1; i < this.type.getHeight(); i++) {
                world.setBlock(pos.above(i), this.defaultBlockState().setValue(indexProperty, i), 3);
            }
            this.reportColumn(world, pos);
        }
        super.onPlace(state, world, pos, old, p_220082_5_);
    }


    @Override
    protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult ray) {
        int index = state.getValue(indexProperty);
        if (index == 0) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.isEmpty()) {
                if (world.isClientSide()) {
                    return InteractionResult.SUCCESS;
                }
                BlockEntity te = world.getBlockEntity(pos);
                if (te instanceof BlockEntityElectricFencePole fencePole) {
                    flipPole(world, pos, fencePole);
                    return InteractionResult.SUCCESS;
                }
            } else if (stack.getItem() == ItemInit.WIRE_SPOOL.get()) {
                if (world.isClientSide()) {
                    return InteractionResult.SUCCESS;
                }
                // Pre-existing note: this could live on the wire-spool item class instead.
                handleWireSpoolUse(world, pos, player, stack);
                return InteractionResult.SUCCESS;
            }
        } else if (world.getBlockState(pos.below(index)).getBlock() == this) {
            // Clicks on upper column blocks are redirected to the base block.
            return this.useItemOn(itemStack, world.getBlockState(pos.below(index)), world, pos.below(index), player, hand, ray);
        }
        return super.useItemOn(itemStack, state, world, pos, player, hand, ray);
    }

    /** Empty-hand interaction: flips the pole's facing and refreshes the column's models. */
    private void flipPole(Level world, BlockPos pos, BlockEntityElectricFencePole fencePole) {
        fencePole.setFlippedAround(!fencePole.isFlippedAround());
        fencePole.setChanged();
        for (int y = 0; y < this.type.getHeight(); y++) {
            BlockEntity t = world.getBlockEntity(pos.above(y));
            if (t instanceof BlockEntityElectricFencePole pole) {
                pole.triggerModelUpdate();
            }
        }
    }

    /**
     * Wire-spool interaction: the first click stores this post on the spool; the second click
     * strings wires from the stored post to this one (within {@link #LIMIT}), consuming spools.
     */
    private void handleWireSpoolUse(Level world, BlockPos pos, Player player, ItemStack stack) {
        BlockPos other = stack.get(DataComponentInit.FENCE_POSITION.get());
        if (other != null) {
            double dist = Math.sqrt(other.distSqr(pos));
            if (dist > LIMIT) {
                player.sendOverlayMessage(Component.literal("Fence run is too long (" + Math.round(dist) + "/" + LIMIT + " blocks)"));
                stack.set(DataComponentInit.FENCE_POSITION.get(), pos);
            } else if (world.getBlockState(other).getBlock() == this && !other.equals(pos)) {
                placeWireRun(world, pos, other, player, stack, dist);
                stack.set(DataComponentInit.FENCE_POSITION.get(), pos);
            } else {
                stack.remove(DataComponentInit.FENCE_POSITION.get());
            }
        } else {
            stack.set(DataComponentInit.FENCE_POSITION.get(), pos);
        }
    }

    /** Collects enough spool items across the inventory, then strings every wire of the run. */
    private void placeWireRun(Level world, BlockPos pos, BlockPos other, Player player, ItemStack stack, double dist) {
        int required = Mth.ceil(dist / ElectricFenceBlock.ITEM_FOLD * this.type.getHeight());
        List<WirePlacement> placements = this.createWirePlacements(pos, other);
        if (!hasWirePlacementWork(world, placements)) {
            return;
        }

        SpoolInventoryUse inventoryUse = collectWireSpools(player, stack, required);
        if (!inventoryUse.hasEnough()) {
            player.sendOverlayMessage(Component.translatable("projectnublar.fences.length.notenough", required, inventoryUse.totalFound()));
        } else {
            if (!player.isCreative()) {
                inventoryUse.consume();
            }
            for (WirePlacement placement : placements) {
                placeWireConnection(world, placement);
            }
        }
    }

    private boolean hasWirePlacementWork(Level world, BlockPos pos, BlockPos other) {
        return hasWirePlacementWork(world, this.createWirePlacements(pos, other));
    }

    private boolean hasWirePlacementWork(Level world, List<WirePlacement> placements) {
        for (WirePlacement placement : placements) {
            BlockState targetState = world.getBlockState(placement.position());
            if (canPlaceWireBlock(targetState)) {
                return true;
            }

            BlockEntity blockEntity = world.getBlockEntity(placement.position());
            if (blockEntity instanceof ConnectableBlockEntity connectable) {
                Connection existing = findMatchingConnection(connectable, placement);
                if (existing == null || existing.isBroken()) {
                    return true;
                }
            }
        }
        return false;
    }

    private List<WirePlacement> createWirePlacements(BlockPos pos, BlockPos other) {
        List<WirePlacement> placements = new ArrayList<>();
        for (double offset : this.type.getOffsets()) {
            List<BlockPos> positions = LineUtils.getBlocksInbetween(pos, other, offset);
            for (int y = 0; y < this.type.getHeight(); y++) {
                BlockPos from = pos.above(y);
                BlockPos to = other.above(y);
                for (int index = 0; index < positions.size(); index++) {
                    placements.add(new WirePlacement(
                        offset,
                        from,
                        to,
                        positions.get(Math.max(index - 1, 0)).above(y),
                        positions.get(Math.min(index + 1, positions.size() - 1)).above(y),
                        positions.get(index).above(y)));
                }
            }
        }
        return placements;
    }

    private void placeWireConnection(Level world, WirePlacement placement) {
        BlockState targetState = world.getBlockState(placement.position());
        if (canPlaceWireBlock(targetState)) {
            world.setBlock(placement.position(), BlockInit.ELECTRIC_FENCE.get().defaultBlockState(), 3);
        }

        BlockEntity fenceBlockEntity = world.getBlockEntity(placement.position());
        if (fenceBlockEntity instanceof ConnectableBlockEntity connectable) {
            connectable.addConnection(new Connection(
                fenceBlockEntity,
                this.type,
                placement.offset(),
                placement.from(),
                placement.to(),
                placement.previous(),
                placement.next(),
                placement.position()));
        }
    }

    private static boolean canPlaceWireBlock(BlockState state) {
        return !(state.getBlock() instanceof ElectricFencePostBlock)
            && (state.isAir() || state.canBeReplaced(Fluids.EMPTY));
    }

    @Nullable
    private static Connection findMatchingConnection(ConnectableBlockEntity connectable, WirePlacement placement) {
        for (Connection connection : connectable.getConnections()) {
            if (matchesConnection(connection, placement.from(), placement.to(), placement.offset())) {
                return connection;
            }
        }
        return null;
    }

    private static boolean matchesConnection(Connection connection, BlockPos from, BlockPos to, double offset) {
        return Double.compare(connection.getOffset(), offset) == 0
            && ((connection.getFrom().equals(from) && connection.getTo().equals(to))
                || (connection.getFrom().equals(to) && connection.getTo().equals(from)));
    }

    private static SpoolInventoryUse collectWireSpools(Player player, ItemStack heldStack, int required) {
        int remaining = required;
        int totalFound = 0;
        List<SpoolStackUse> stacks = new ArrayList<>();

        int fromHeld = Math.min(remaining, heldStack.getCount());
        if (fromHeld > 0) {
            stacks.add(new SpoolStackUse(heldStack, fromHeld));
            totalFound += fromHeld;
            remaining -= fromHeld;
        }

        for (ItemStack itemStack : player.getInventory().getNonEquipmentItems()) {
            if (remaining <= 0) {
                break;
            }
            if (itemStack != heldStack && itemStack.getItem() == ItemInit.WIRE_SPOOL.get()) {
                int fromStack = Math.min(remaining, itemStack.getCount());
                if (fromStack > 0) {
                    stacks.add(new SpoolStackUse(itemStack, fromStack));
                    totalFound += fromStack;
                    remaining -= fromStack;
                }
            }
        }

        return new SpoolInventoryUse(required, totalFound, stacks);
    }

    /**
     * Breaks every wire run that ends on this column, then removes the column's other blocks. The
     * post's block entity calls this on the server just before it is removed, when a different block
     * replaces this one (1.20.1 did this in {@code onRemove}). {@link #isDestroying()} keeps the
     * column's own removals from running it again.
     *
     * @param level the level the block is removed from
     * @param pos the position of the removed column block
     * @param state the removed column block's state
     */
    public void onColumnBlockRemoved(Level level, BlockPos pos, BlockState state) {
        if (!destroying) {
            BlockPos base = pos.below(state.getValue(this.indexProperty));
            breakRunsForRemovedColumn(level, base);
            removeColumnBlocks(level, pos, state);
            this.reportColumn(level, base);
        }
    }

    /** Reports the blocks of a post that was placed or removed. Its cut wires report themselves. */
    private void reportColumn(Level level, BlockPos base) {
        if (level instanceof ServerLevel server) {
            for (int y = 0; y < this.type.getHeight(); y++) {
                FenceReports.report(server, base.above(y));
            }
        }
    }

    private void breakRunsForRemovedColumn(Level level, BlockPos base) {
        List<Connection> columnConnections = new ArrayList<>();
        for (int y = 0; y < this.type.getHeight(); y++) {
            BlockEntity blockEntity = level.getBlockEntity(base.above(y));
            if (blockEntity instanceof BlockEntityElectricFencePole fencePole) {
                columnConnections.addAll(fencePole.getConnections());
            }
        }
        for (Connection connection : columnConnections) {
            breakRunForRemovedEndpoint(level, connection);
        }
    }

    private void removeColumnBlocks(Level level, BlockPos pos, BlockState state) {
        if (!destroying) {
            destroying = true;
            try {
                int index = state.getValue(indexProperty);
                BlockPos base = pos.below(index);
                for (int i = 0; i < this.type.getHeight(); i++) {
                    BlockPos columnPos = base.above(i);
                    if (columnPos.equals(pos)) {
                        continue;
                    }
                    BlockState columnState = level.getBlockState(columnPos);
                    if (columnState.getBlock() == this && columnState.getValue(this.indexProperty) == i) {
                        level.setBlock(columnPos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            } finally {
                destroying = false;
            }
        }
    }

    /** Cuts the run. The wires of it that lie in land that is not loaded stay: this loads no chunk. */
    private static void breakRunForRemovedEndpoint(Level level, Connection removedConnection) {
        for (BlockPos blockPos : LineUtils.getBlocksInbetween(removedConnection.getFrom(), removedConnection.getTo(), removedConnection.getOffset())) {
            if (!level.isLoaded(blockPos)) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(blockPos);
            if (!(blockEntity instanceof ConnectableBlockEntity connectableBlockEntity)) {
                continue;
            }

            boolean changed = false;
            boolean hasLiveConnection = false;
            for (Connection connection : connectableBlockEntity.getConnections()) {
                if (removedConnection.lazyEquals(connection)) {
                    changed |= connection.setBrokenSilently(true);
                }
                hasLiveConnection |= !connection.isBroken();
            }

            if (!changed) {
                continue;
            }

            if (blockEntity instanceof BlockEntityElectricFenceBase fence) {
                fence.onConnectionChanged();
            }
            blockEntity.setChanged();

            BlockState state = level.getBlockState(blockPos);
            if (!hasLiveConnection && state.is(BlockInit.ELECTRIC_FENCE.get())) {
                level.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3);
            } else {
                level.sendBlockUpdated(blockPos, state, state, 3);
            }
        }
    }

    @Override
    public void destroy(LevelAccessor world, BlockPos pos, BlockState state) {
        super.destroy(world, pos, state);
    }


    public ConnectionType getType() {
        return type;
    }

    public IntegerProperty getIndexProperty() {
        return indexProperty;
    }

    public static boolean isDestroying() {
        return destroying;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new BlockEntityElectricFencePole(pPos, pState);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
        return createTickerHelper(pBlockEntityType, BlockInit.ELECTRIC_FENCE_POST_BLOCK_ENTITY.get(), (level, pos, state, be) -> be.tick(level, pos, state, be));
    }
    @Nullable
    protected static <E extends BlockEntity, A extends BlockEntity> BlockEntityTicker<A> createTickerHelper(BlockEntityType<A> pServerType, BlockEntityType<E> pClientType, BlockEntityTicker<? super E> pTicker) {
        return pClientType == pServerType ? (BlockEntityTicker<A>)pTicker : null;
    }

    private record SpoolStackUse(ItemStack stack, int amount) {
        private void consume() {
            this.stack.shrink(this.amount);
        }
    }

    private record SpoolInventoryUse(int required, int totalFound, List<SpoolStackUse> stacks) {
        private boolean hasEnough() {
            return this.totalFound >= this.required;
        }

        private void consume() {
            for (SpoolStackUse stack : this.stacks) {
                stack.consume();
            }
        }
    }

    private record WirePlacement(
        double offset,
        BlockPos from,
        BlockPos to,
        BlockPos previous,
        BlockPos next,
        BlockPos position) {}
}
