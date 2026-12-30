package net.dumbcode.projectnublar.block.entity;

import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.api.fence.ConnectableBlockEntity;
import net.dumbcode.projectnublar.block.api.fence.Connection;
import net.dumbcode.projectnublar.block.api.fence.ConnectionType;
import net.dumbcode.projectnublar.block.api.fence.FencePowerService;
import net.dumbcode.projectnublar.power.api.PowerKeeper;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.util.LineUtils;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Block entity of a fence-post column base. Holds the pole's energy buffer, distributes power to
 * connected poles, and caches the rendered rotation/shape. NBT keys {@code rotation_flipped} and
 * {@code energy} are frozen save contracts.
 */
public class BlockEntityElectricFencePole extends BlockEntityElectricFence implements ConnectableBlockEntity, GeoBlockEntity, BalmEnergyStorageProvider, PowerKeeper {

    private static final String ROTATION_FLIPPED_TAG = "rotation_flipped";
    private static final String ENERGY_TAG = "energy";

    // Behavioral constants
    private static final int ENERGY_CAPACITY = 350;
    private static final int ENERGY_MAX_TRANSFER = 350;
    private static final int POWERED_DRAIN_PER_TICK = 10;
    /** Above this stored energy the pole shares a 300-energy budget with connected poles. */
    private static final int DISTRIBUTION_THRESHOLD = 300;
    private static final int DISTRIBUTION_BUDGET = 300;
    /** The most poles that live on the charge of one: itself and those that its shares pay for. */
    private static final int MOST_POLES_FED = 1 + DISTRIBUTION_BUDGET / POWERED_DRAIN_PER_TICK;
    private static final double HALF_TURN_DEGREES = 180D;
    private static final double FULL_TURN_DEGREES = 360D;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public boolean flippedAround;

    public VoxelShape cachedShape = Shapes.block();

    private double cachedRotation = 0;

    public boolean shouldRefreshNextTick = true;

    public boolean isFlippedAround() {
        return flippedAround;
    }

    public VoxelShape getCachedShape() {
        return cachedShape;
    }

    public double getCachedRotation() {
        return cachedRotation;
    }

    public boolean isShouldRefreshNextTick() {
        return shouldRefreshNextTick;
    }

    private NotifyingInsertOnlyEnergyStorage energyStorage;

    /** The last game time in which the pole spends nothing ({@link #keepChargeUntil}); not saved. */
    private long keepsChargeUntil = Long.MIN_VALUE;

    public BlockEntityElectricFencePole(BlockPos pos, BlockState state) {
        super(BlockInit.ELECTRIC_FENCE_POST_BLOCK_ENTITY.get(),pos, state);
    }

    @Override
    public void saveData(ValueOutput output) {
        SaveVersion.write(output);
        output.putBoolean(ROTATION_FLIPPED_TAG, this.flippedAround);
        output.putInt(ENERGY_TAG, this.getEnergyStorage().getEnergy());
        super.saveData(output);
    }

    @Override
    public void loadData(ValueInput input) {
        this.flippedAround = input.getBooleanOr(ROTATION_FLIPPED_TAG, false);
        this.getEnergyStorage().setEnergy(input.getIntOr(ENERGY_TAG, 0));
        super.loadData(input);
    }

    @Override
    public boolean removedByFenceRemovers() {
        return false;
    }


    public void setFlippedAround(boolean flippedAround) {
        this.flippedAround = flippedAround;
        this.triggerModelUpdate();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), Blocks.AIR.defaultBlockState(), this.getBlockState(), 3);
        }
    }

    /**
     * Recomputes the cached rotation and the post's hit box, then sends the block update. The hit
     * box is a post-sized box that sits {@link ConnectionType#getRadius()} from the block centre,
     * turned with the rotation.
     */
    @Override
    public void triggerModelUpdate() {
        this.cachedRotation = this.computeRotation();

        BlockState state = this.getBlockState();
        if (state.getBlock() instanceof ElectricFencePostBlock post) {
            ConnectionType type = post.getType();

            float t = type.getHalfSize();
            double x = Math.sin(Math.toRadians(this.cachedRotation + 90F - type.getRotationOffset())) * type.getRadius();
            double z = Math.cos(Math.toRadians(this.cachedRotation + 90F - type.getRotationOffset())) * type.getRadius();
            this.cachedShape = Shapes.box(x - t, 0, z - t, x + t, 1, z + t).move(0.5, 0, 0.5);
        }

        super.triggerModelUpdate();
    }

    /**
     * Re-arms the shape refresh when the pole joins a level, so the next tick recomputes it (the
     * 1.20.1 Forge {@code onLoad}).
     */
    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        this.shouldRefreshNextTick = true;
    }

    protected static final VoxelShape DEFAULT_SHAPE = Shapes.create(.875 -.03125 * 3,0,.5 - .0625, 1-.03125 * 3,1,.5 + .0625);


    public void tick(Level world, BlockPos blockPos, BlockState pState, BlockEntityElectricFencePole be) {
        if (this.shouldRefreshNextTick) {
            this.shouldRefreshNextTick = false;
            this.triggerModelUpdate();
        }
        double rotation = this.computeRotation();
        if (Double.compare(this.cachedRotation, rotation) != 0) {
            this.cachedRotation = rotation;
            world.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
        if (!world.isClientSide()) {
            tickEnergy(world, blockPos);
        }
    }

    /**
     * Breaks the column's wire runs and removes its other blocks before this block entity goes.
     * 26.2 removed {@code Block.onRemove}; the block keeps the logic in
     * {@link ElectricFencePostBlock#onColumnBlockRemoved}.
     */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null && state.getBlock() instanceof ElectricFencePostBlock post) {
            post.onColumnBlockRemoved(this.level, pos, state);
        }
    }

    private void tickEnergy(Level world, BlockPos blockPos) {
        BlockState state = world.getBlockState(blockPos);
        if (!(state.getBlock() instanceof ElectricFencePostBlock post)
            || state.getValue(post.getIndexProperty()) != 0) {
            return;
        }

        if (this.getEnergyStorage().getEnergy() > 0
                && world.getGameTime() > this.keepsChargeUntil) {
            consume(POWERED_DRAIN_PER_TICK);
        }

        syncPoweredBlockstates(state);
        if (this.getEnergyStorage().getEnergy() > DISTRIBUTION_THRESHOLD) {
            distributePowerToConnectedPoles(post.getType().getHeight());
        }
    }

    /**
     * {@inheritDoc} The poles that get their power from this one over the wires do the same. They
     * still share their charge, so another line that runs can light the fence. A pole whose chunk
     * does not tick spends nothing, and the walk ends there: a wire is shorter than a chunk, so the
     * walk reads only chunks beside one that ticks, and those are loaded.
     */
    @Override
    public void keepChargeUntil(long gameTime) {
        this.walkFence(pole -> {
            if (pole.keepsChargeUntil >= gameTime) {
                return false;
            }
            pole.keepsChargeUntil = gameTime;
            return true;
        });
    }

    @Override
    public int drainFePerTick() {
        return POWERED_DRAIN_PER_TICK;
    }

    /**
     * {@inheritDoc} A post is found as its lowest block, which holds the charge of the column. The
     * walk ends at the poles that the shares of this one can pay for: a longer fence takes no more.
     * It goes on through the poles that another cable has counted, to those behind them.
     */
    @Override
    public LongList findFed(LongSet counted) {
        LongList found = new LongArrayList();
        LongSet walked = new LongOpenHashSet();
        this.walkFence(pole -> {
            long pos = pole.getBlockPos().asLong();
            if (found.size() >= MOST_POLES_FED || !walked.add(pos)) {
                return false;
            }
            if (counted.add(pos)) {
                found.add(pos);
            }
            return true;
        });
        return found;
    }

    /**
     * Walks from the base of this column over the complete wire runs to each pole that shares its
     * charge.
     *
     * @param takes hears of each pole that the walk reaches; false ends the walk there
     */
    private void walkFence(Predicate<BlockEntityElectricFencePole> takes) {
        if (!(this.level instanceof ServerLevel server)) {
            return;
        }
        Deque<BlockEntityElectricFencePole> open = new ArrayDeque<>();
        open.add(this.getBasePoleForEnergyStorage());
        while (!open.isEmpty()) {
            BlockEntityElectricFencePole pole = open.remove();
            if (pole.getBlockState().getBlock() instanceof ElectricFencePostBlock post
                    && server.isPositionTickingWithEntitiesLoaded(ChunkPos.pack(pole.getBlockPos()))
                    && takes.test(pole)) {
                open.addAll(pole.findConnectedPoles(post.getType().getHeight()));
            }
        }
    }

    /** Mirrors the powered flag onto every block of the column. */
    private void updatePoweredBlockstates(BlockState state, boolean powered) {
        for (int y = 0; y < ((ElectricFencePostBlock) state.getBlock()).getType().getHeight(); y++) {
            BlockPos pos = this.getBlockPos().above(y);
            BlockState s = this.level.getBlockState(pos);
            if (s.getBlock() == state.getBlock() && s.getValue(ElectricFencePostBlock.POWERED_PROPERTY) != powered) {
                this.level.setBlock(pos, s.setValue(ElectricFencePostBlock.POWERED_PROPERTY, powered), 3);
            }
        }
    }

    private void syncPoweredBlockstates(BlockState state) {
        boolean powered = this.getEnergyStorage().getEnergy() > 0;
        if (state.getBlock() instanceof ElectricFencePostBlock post
            && state.getValue(ElectricFencePostBlock.POWERED_PROPERTY) != powered) {
            updatePoweredBlockstates(state, powered);
            announcePowerChange(post.getType().getHeight());
        }
    }

    /**
     * Returns the poles at the other ends of the column's complete wire runs. Each column block
     * holds the wires of its own row, so a run cut on one row still counts over the other rows.
     */
    private Set<BlockEntityElectricFencePole> findConnectedPoles(int columnHeight) {
        Set<BlockEntityElectricFencePole> poles = new LinkedHashSet<>();
        BlockPos.MutableBlockPos columnPos = this.getBlockPos().mutable();
        for (int row = 0; row < columnHeight; row++) {
            if (this.level.getBlockEntity(columnPos)
                    instanceof BlockEntityElectricFencePole columnBlock) {
                addPolesOfCompleteRuns(columnBlock, poles);
            }
            columnPos.move(Direction.UP);
        }
        return poles;
    }

    /** Shares a fixed energy budget evenly with the connected poles. */
    private void distributePowerToConnectedPoles(int columnHeight) {
        Set<BlockEntityElectricFencePole> poles = findConnectedPoles(columnHeight);
        if (poles.isEmpty()) {
            return;
        }

        List<BlockEntityElectricFencePole> list = new ArrayList<>(poles);
        list.sort(Comparator.comparingInt(pole -> pole.getEnergyStorage().getEnergy()));
        int share = DISTRIBUTION_BUDGET / list.size();
        if (share <= 0) {
            return;
        }
        for (BlockEntityElectricFencePole pole : list) {
            EnergyStorage storage = pole.getEnergyStorage();
            int sendEnergy = storage.fill(Math.min(share, this.getEnergyStorage().getEnergy()), true);
            consume(sendEnergy);
            storage.fill(sendEnergy, false);
            pole.updateBlock();
        }
    }

    /**
     * Adds the base poles at both ends of each complete run of {@code columnBlock}, except this
     * pole. A run whose ends add no new pole is not checked, because the check walks every cell of
     * the run: on an intact fence only the first complete run to each neighbour pole is walked.
     */
    private void addPolesOfCompleteRuns(BlockEntityElectricFencePole columnBlock,
            Set<BlockEntityElectricFencePole> poles) {
        for (Connection connection : columnBlock.getConnections()) {
            BlockEntityElectricFencePole fromPole =
                    FencePowerService.getBasePole(this.level, connection.getFrom());
            BlockEntityElectricFencePole toPole =
                    FencePowerService.getBasePole(this.level, connection.getTo());
            boolean addsFrom = isNewPole(fromPole, poles);
            boolean addsTo = isNewPole(toPole, poles);
            if ((!addsFrom && !addsTo)
                    || !FencePowerService.isRunComplete(this.level, connection)) {
                continue;
            }
            if (addsFrom) {
                poles.add(fromPole);
            }
            if (addsTo) {
                poles.add(toPole);
            }
        }
    }

    private boolean isNewPole(@Nullable BlockEntityElectricFencePole pole,
            Set<BlockEntityElectricFencePole> poles) {
        return pole != null && pole != this && !poles.contains(pole);
    }

    /**
     * Takes up to {@code amount} out of this pole's insert-only storage (its own drain and its
     * share to other poles), then sends a block update, as the internal extract did on 1.20.1.
     */
    private void consume(int amount) {
        EnergyStorage storage = this.getEnergyStorage();
        storage.setEnergy(storage.getEnergy() - Math.min(amount, storage.getEnergy()));
        this.updateBlock();
    }

    /**
     * The power of this pole went on or off. Each wire of the runs that it feeds forgets its power, and
     * a run whose power changed with it is reported. Each column block holds the wires of its own row, so
     * this goes through every row.
     */
    private void announcePowerChange(int columnHeight) {
        this.invalidatePowerCache();
        if (this.level == null) {
            return;
        }
        BlockPos.MutableBlockPos columnPos = this.getBlockPos().mutable();
        for (int row = 0; row < columnHeight; row++) {
            if (this.level.getBlockEntity(columnPos)
                    instanceof BlockEntityElectricFencePole columnBlock) {
                columnBlock.getConnections().forEach(this::announcePowerChange);
            }
            columnPos.move(Direction.UP);
        }
    }

    private void announcePowerChange(Connection connection) {
        for (BlockPos pos : LineUtils.getBlocksInbetween(connection.getFrom(), connection.getTo(), connection.getOffset())) {
            if (this.level.isLoaded(pos)
                    && this.level.getBlockEntity(pos) instanceof BlockEntityElectricFenceBase fence) {
                fence.invalidatePowerCache();
            }
        }
        if (!this.isFedByOtherEnd(connection)) {
            connection.reportRun(this.level);
        }
    }

    /**
     * Whether the pole at the other end of a run has energy, so the run has power with this pole or
     * without it. In a long fence some poles run empty for a moment and fill again all the time. A pole
     * in land that is not loaded counts as empty.
     */
    private boolean isFedByOtherEnd(Connection connection) {
        BlockEntityElectricFencePole from = FencePowerService.getBasePole(this.level, connection.getFrom());
        BlockEntityElectricFencePole to = FencePowerService.getBasePole(this.level, connection.getTo());
        BlockEntityElectricFencePole other = from == this ? to : from;
        return other != null && other != this && other.getEnergyStorage().getEnergy() > 0;
    }

    @Override
    public VoxelShape getOrCreateCollision() {
        VoxelShape shape = super.getOrCreateCollision();
        if (shape.isEmpty()) {
            shape = Shapes.or(shape,DEFAULT_SHAPE);
        }
        return shape;
    }


    public double computeRotation() {
        RotationContext context = this.getRotationContext();
        if (context == null) {
            return this.getDefaultRotation();
        }

        double rotation = this.computeConnectionRotation(context.basePole(), context.basePos())
            + context.post().getType().getRotationOffset();
        if (context.basePole().isFlippedAround()) {
            rotation += HALF_TURN_DEGREES;
        }
        return normalizeFullTurn(rotation);
    }

    private RotationContext getRotationContext() {
        BlockState state = this.level != null && this.level.isLoaded(this.getBlockPos())
            ? this.level.getBlockState(this.getBlockPos())
            : this.getBlockState();
        if (!(state.getBlock() instanceof ElectricFencePostBlock post)) {
            return null;
        }

        int index = state.getValue(post.getIndexProperty());
        BlockPos basePos = this.getBlockPos().below(index);
        if (index == 0) {
            return new RotationContext(post, this, basePos);
        }
        if (this.level == null || !this.level.isLoaded(basePos)) {
            return null;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(basePos);
        if (blockEntity instanceof BlockEntityElectricFencePole pole) {
            return new RotationContext(post, pole, basePos);
        }
        return null;
    }

    private double getDefaultRotation() {
        BlockState state = this.getBlockState();
        double rotation = state.getBlock() instanceof ElectricFencePostBlock post
            ? post.getType().getRotationOffset()
            : 0D;
        if (this.flippedAround) {
            rotation += HALF_TURN_DEGREES;
        }
        return normalizeFullTurn(rotation);
    }

    private double computeConnectionRotation(BlockEntityElectricFencePole basePole, BlockPos basePos) {
        List<RunRotation> runs = new ArrayList<>();
        for (Connection connection : basePole.getConnections()) {
            RunRotation run = this.createRunRotation(basePos, connection);
            if (run != null && !containsRun(runs, run)) {
                runs.add(run);
            }
        }

        if (runs.isEmpty()) {
            return 0D;
        }
        if (runs.size() == 1) {
            return runs.get(0).angle();
        }
        return averageLineAngles(runs.get(0).angle(), runs.get(1).angle());
    }

    private RunRotation createRunRotation(BlockPos basePos, Connection connection) {
        if (this.level == null) {
            return null;
        }

        BlockPos fromBase = FencePowerService.getBasePos(this.level, connection.getFrom());
        BlockPos toBase = FencePowerService.getBasePos(this.level, connection.getTo());
        BlockPos otherBase;
        if (fromBase.equals(basePos)) {
            otherBase = toBase;
        } else if (toBase.equals(basePos)) {
            otherBase = fromBase;
        } else {
            return null;
        }

        int dx = otherBase.getX() - basePos.getX();
        int dz = otherBase.getZ() - basePos.getZ();
        if (dx == 0 && dz == 0) {
            return null;
        }

        double angle = normalizeHalfTurn(90D - Math.toDegrees(Math.atan2(dz, dx)));
        return new RunRotation(fromBase, toBase, angle);
    }

    private static boolean containsRun(List<RunRotation> runs, RunRotation candidate) {
        for (RunRotation run : runs) {
            if (run.matches(candidate)) {
                return true;
            }
        }
        return false;
    }

    private static double averageLineAngles(double first, double second) {
        double delta = wrapDegrees(second - first);
        if (delta > 90D) {
            delta -= HALF_TURN_DEGREES;
        } else if (delta < -90D) {
            delta += HALF_TURN_DEGREES;
        }
        return normalizeHalfTurn(first + delta / 2D);
    }

    private static double wrapDegrees(double degrees) {
        double wrapped = degrees % FULL_TURN_DEGREES;
        if (wrapped >= HALF_TURN_DEGREES) {
            wrapped -= FULL_TURN_DEGREES;
        } else if (wrapped < -HALF_TURN_DEGREES) {
            wrapped += FULL_TURN_DEGREES;
        }
        return wrapped;
    }

    private static double normalizeHalfTurn(double degrees) {
        double normalized = degrees % HALF_TURN_DEGREES;
        return normalized < 0D ? normalized + HALF_TURN_DEGREES : normalized;
    }

    private static double normalizeFullTurn(double degrees) {
        double normalized = degrees % FULL_TURN_DEGREES;
        return normalized < 0D ? normalized + FULL_TURN_DEGREES : normalized;
    }

    private record RotationContext(ElectricFencePostBlock post, BlockEntityElectricFencePole basePole, BlockPos basePos) {
    }

    private record RunRotation(BlockPos fromBase, BlockPos toBase, double angle) {
        private boolean matches(RunRotation other) {
            return this.fromBase.equals(other.fromBase) && this.toBase.equals(other.toBase)
                || this.fromBase.equals(other.toBase) && this.toBase.equals(other.fromBase);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }


    @Override
    public EnergyStorage getEnergyStorage() {
        BlockEntityElectricFencePole basePole = this.getBasePoleForEnergyStorage();
        if (basePole != null && basePole != this) {
            return basePole.getEnergyStorage();
        }
        return energyStorage == null
                ? this.energyStorage = new NotifyingInsertOnlyEnergyStorage(
                        ENERGY_CAPACITY, ENERGY_MAX_TRANSFER, this::onEnergyChanged)
                : this.energyStorage;
    }

    /**
     * Returns null: a fence post offers no storage to other mods' cables (spec F1.11, "Outside
     * cables"). Balm 26.2.0.9 answers each loader's energy lookup that names a side (NeoForge's
     * {@code Capabilities.Energy.BLOCK}, Team Reborn Energy's {@code EnergyStorage.SIDED} on
     * Fabric) with this accessor, so such a lookup finds nothing here. The mod's own code, the
     * power network and the poles, uses {@link #getEnergyStorage()}.
     */
    @Override
    public @Nullable EnergyStorage getEnergyStorage(Direction side) {
        return null;
    }

    private BlockEntityElectricFencePole getBasePoleForEnergyStorage() {
        // A chunk is saved after it left the level, and the save asks for the energy: a read of the
        // level would then load the chunk again. All posts of a pole lie in one chunk.
        if (this.level == null || !this.level.isLoaded(this.getBlockPos())) {
            return this;
        }
        BlockState state = this.level.getBlockState(this.getBlockPos());
        if (state.getBlock() instanceof ElectricFencePostBlock post) {
            int index = state.getValue(post.getIndexProperty());
            if (index > 0) {
                BlockEntity blockEntity = this.level.getBlockEntity(this.getBlockPos().below(index));
                if (blockEntity instanceof BlockEntityElectricFencePole pole) {
                    return pole;
                }
            }
        }
        return this;
    }

    private void onEnergyChanged() {
        this.invalidatePowerCache();
        this.setChanged();
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        BlockState state = this.level.getBlockState(this.getBlockPos());
        if (state.getBlock() instanceof ElectricFencePostBlock post
            && state.getValue(post.getIndexProperty()) == 0) {
            syncPoweredBlockstates(state);
        }
    }

    /**
     * An insert-only storage that runs {@code onChange} whenever the stored amount changes: on a
     * fill from a generator or another pole, on the pole's own drain, and on load.
     */
    private static class NotifyingInsertOnlyEnergyStorage extends DefaultEnergyStorage {
        private final Runnable onChange;

        private NotifyingInsertOnlyEnergyStorage(int energyCapacity, int maxInsert, Runnable onChange) {
            super(energyCapacity, maxInsert, 0);
            this.onChange = onChange;
        }

        @Override
        public int fill(int maxFill, boolean simulate) {
            int previous = this.getEnergy();
            int filled = super.fill(maxFill, simulate);
            if (previous != this.getEnergy()) {
                this.onChange.run();
            }
            return filled;
        }

        @Override
        public void setEnergy(int energy) {
            int previous = this.getEnergy();
            super.setEnergy(energy);
            if (previous != this.getEnergy()) {
                this.onChange.run();
            }
        }
    }
}
