package net.dumbcode.projectnublar.block.entity;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.item.GeneratorPartItem;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.power.rule.BreakerRule;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The Advanced Generator's power source, inventory, menu and smoke outlets. Game thread only. */
public final class AdvancedGeneratorBlockEntity extends GeneratorBlockEntity
        implements GeoBlockEntity {
    /** Start value for the shortest interval between energy-only ride updates, in ticks. */
    private static final int RIDE_SYNC_TICKS = 4;

    /** A shift of at most half a second keeps the displayed trip time. */
    private static final int TRIP_TIME_SLACK_TICKS = 10;

    /** Start value for the interval between overload warnings, in ticks. */
    private static final int OVERLOAD_WARNING_TICKS = 50;

    private static final String STARTING = "starting";
    private static final String OFF_AFTER_TRIP = "off_after_trip";
    private static final String STATE_TIME = "state_game_time";
    private static final String LIT_TIME = "lit_change_game_time";
    private static final String OVERLOADED = "synced_overloaded";
    private static final String TRIP_TIME = "trip_at_game_time";
    private static final String CAPACITY = "synced_capacity";
    // A new machine has no off stroke to finish, even at world tick zero.
    private static final long INITIAL_TIME = -BreakerRule.STROKE_TICKS;

    private final BlockPos[] cells = new BlockPos[AdvancedGeneratorCells.CELLS];
    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    private final Vec3 centre;
    @Nullable private AdvancedGeneratorSmoke smoke;
    private boolean cellsChecked;
    private boolean handoverChecked;
    private boolean starting;
    private boolean offAfterTrip;
    private long stateGameTime = INITIAL_TIME;
    private long litChangeGameTime = INITIAL_TIME;
    private boolean previouslyLit;
    private boolean riding;
    private long tripAtGameTime;
    private int ticksToWarning;
    private boolean held;
    private int energyBeforeBurn;
    private int syncedCapacity = -1;

    /** Creates an initially switched-off generator with four fuel slots. */
    public AdvancedGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.ADVANCED_GENERATOR_BLOCK_ENTITY.get(), pos, state, GeneratorRules.ADVANCED);
        Direction facing = state.getValue(AdvancedGeneratorBlock.FACING);
        centre = AdvancedGeneratorCells.footprint(worldPosition, facing).getCenter();
        for (int i = 0; i < cells.length; i++) {
            cells[i] = AdvancedGeneratorCells.cellPos(worldPosition, facing, i);
        }
    }

    @Override
    protected AdvancedGeneratorMenu createMenu(int containerId, Inventory inventory) {
        return new AdvancedGeneratorMenu(containerId, inventory, this, dataAccess);
    }

    /** Measures reach from the whole footprint's centre and requires the same loaded core. */
    @Override
    public boolean stillValid(Player player) {
        return AdvancedGeneratorBlock.isComplete(getBlockState())
                && level == player.level()
                && centre.distanceToSqr(player.getX(), player.getEyeY(), player.getZ())
                        <= MachineMenu.TAB_REACH_BLOCKS * MachineMenu.TAB_REACH_BLOCKS
                && AdvancedGeneratorBlock.findCore(level, worldPosition, getBlockState()) == this;
    }

    @Override
    protected int menuValueCount() {
        return AdvancedGeneratorMenu.VALUE_COUNT;
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case AdvancedGeneratorMenu.FUEL_MULTIPLIER ->
                    GeneratorRules.ADVANCED.fuelMultiplier().getAsInt();
            case AdvancedGeneratorMenu.OVERLOADED -> isOverloaded() ? 1 : 0;
            case AdvancedGeneratorMenu.STARTING -> starting ? 1 : 0;
            case AdvancedGeneratorMenu.HELD -> held ? 1 : 0;
            case AdvancedGeneratorMenu.TRIP_SECONDS ->
                    riding ? AdvancedGeneratorDisplay.tripSeconds(tripAtGameTime, ruleTime()) : 0;
            default -> super.menuValue(index);
        };
    }

    @Override
    protected Vec3 soundPos() {
        return centre;
    }

    /** Advances the vents on the core's client ticker. */
    public void particleTick(Level level, BlockState state) {
        clientSmoke().tick(this, level, state);
    }

    // Only the client ticker requests this state. Server cores never allocate it.
    private AdvancedGeneratorSmoke clientSmoke() {
        if (smoke == null) {
            smoke = new AdvancedGeneratorSmoke();
        }
        return smoke;
    }

    @Override
    public void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity be) {
        // An unfinished generator is on no line, so it never waits for one.
        if (AdvancedGeneratorBlock.isComplete(state) && !mayTick()) {
            super.tick(level, pos, state, be);
            return;
        }
        boolean handoverReady = cellsChecked || takeHandover();
        if (handoverReady && !cellsChecked && level instanceof ServerLevel server) {
            cellsChecked = checkPartCells(server, state);
            if (isRemoved()) {
                return;
            }
        }
        if (!AdvancedGeneratorBlock.isComplete(state)) {
            // The network reads the burn clock to distinguish a ticking source from an absent one.
            restartBurnClock();
            return;
        }
        if (!handoverReady) {
            return;
        }
        long now = level.getGameTime();
        // A chunk save can be newer than the restored world clock.
        if (stateGameTime > now || litChangeGameTime > now) {
            stateGameTime = Math.min(stateGameTime, now);
            litChangeGameTime = Math.min(litChangeGameTime, now);
            markForSave();
            markShown();
        }
        super.tick(level, pos, state, be);
        warnIfDue(level);
        // A push during the base tick can empty the pre-burn sample. The next sample will
        // carry zero, even if the last transfer was smaller than the normal sync threshold.
        if (energyBeforeBurn > 0 && buffer().getEnergy() == 0) {
            trackLight(now, isLit());
        }
    }

    @Override
    protected void beforeBurn(long gameTime) {
        if (starting && BreakerRule.engineStarts(gameTime - stateGameTime)) {
            changeBreaker(State.ON, gameTime);
        }
        energyBeforeBurn = buffer().getEnergy();
    }

    @Override
    public void replayTick(long gameTime) {
        super.replayTick(gameTime);
        // A live tick does this when it samples the energy to show.
        trackLight(gameTime, energyBeforeBurn > 0 || isLit());
    }

    @Override
    public long restTicks() {
        return starting ? 0L : super.restTicks();
    }

    /** The engine start goes on where it stood: the click that it counts from moves too. */
    @Override
    protected void awayClockJumped(long ticks) {
        if (starting) {
            stateGameTime += ticks;
            markForSave();
            markShown();
        }
    }

    @Override
    public Readiness prepareReplay() {
        var server = (ServerLevel) level;
        if (!handoverChecked) {
            var part = handoverSource(server);
            if (part != null) {
                takeSave(server, part);
                // The contents are those of another core, which owed its time to another line.
                skipAway(server.getGameTime());
            } else if (!handoverChecked) {
                return Readiness.WAIT;
            }
        }
        cellsChecked = checkPartCells(server, getBlockState());
        if (isRemoved()) {
            return Readiness.GONE;
        }
        return cellsChecked ? Readiness.READY : Readiness.WAIT;
    }

    // The feed that starts a ride can also trip it. Wait for the next burn before warning.
    private void warnIfDue(Level level) {
        if (!riding || breakerState() != State.ON || !hasFuel()) {
            ticksToWarning = 0;
            return;
        }
        if (ticksToWarning == 0) {
            sounds.playWarning(level, soundPos());
            ticksToWarning = OVERLOAD_WARNING_TICKS;
        }
        ticksToWarning--;
    }

    // During removal the world can already hold air. The part entity still has its old state.
    private @Nullable AdvancedGeneratorPartBlockEntity handoverSource(ServerLevel server) {
        int cell = AdvancedGeneratorCells.mirroredCell(0);
        BlockPos pos = cells[cell];
        var blocks = AdvancedGeneratorBlock.loadedAt(server, pos);
        if (blocks == null) {
            return null;
        }
        if (blocks.getBlockEntity(pos) instanceof AdvancedGeneratorPartBlockEntity part
                && part.getBlockState()
                        == getBlockState().setValue(AdvancedGeneratorBlock.CELL, cell)
                && part.handover() != null) {
            return part;
        }
        handoverChecked = true;
        return null;
    }

    /** Returns true while the source chunk is absent or the old core's save waits there. */
    public boolean isHandoverPending() {
        if (!handoverChecked && level instanceof ServerLevel server) {
            handoverSource(server);
            return !handoverChecked;
        }
        return false;
    }

    /** Restores the core before work, loot or removal. Returns false if the source is away. */
    public boolean takeHandover() {
        if (handoverChecked || !(level instanceof ServerLevel server)) {
            return true;
        }
        var part = handoverSource(server);
        if (part != null) {
            takeSave(server, part);
        }
        return handoverChecked;
    }

    private void takeSave(ServerLevel server, AdvancedGeneratorPartBlockEntity part) {
        // The network counted no supply from the empty core. Keep its hold until the
        // first fuel tick asks the network to count the restored engine too.
        boolean networkHold = held;
        boolean networkRide = riding;
        long networkTripTime = tripAtGameTime;
        try (var reporter = new ProblemReporter.ScopedCollector(problemPath(), LOG)) {
            loadWithComponents(
                    TagValueInput.create(
                            reporter,
                            server.registryAccess(),
                            Objects.requireNonNull(part.handover())));
        }
        part.clearHandover();
        handoverChecked = true;
        // The last feed saw an empty buffer. It released none of the restored charge.
        leaveForOutside(0);
        riding = networkRide;
        tripAtGameTime = networkTripTime;
        held = networkHold;
        setChanged();
        markShown();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        takeHandover();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return AdvancedGeneratorBlock.isComplete(getBlockState())
                && !isHandoverPending()
                && super.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canOpen(Player player) {
        return AdvancedGeneratorBlock.isComplete(getBlockState())
                && !isHandoverPending()
                && super.canOpen(player);
    }

    @Override
    public void useDye(Player player, InteractionHand hand) {
        if (AdvancedGeneratorBlock.isComplete(getBlockState())) {
            super.useDye(player, hand);
        } else {
            sendPartFirst(player);
        }
    }

    /** Tells the player which part to add before using or painting the generator. */
    public void sendPartFirst(Player player) {
        if (level instanceof ServerLevel) {
            player.sendOverlayMessage(
                    GeneratorPartItem.partFirstMessage(
                            getBlockState().getValue(AdvancedGeneratorBlock.PARTS),
                            GeneratorPartItem.heldPart(player)));
        }
    }

    // A missing chunk defers the check. A known gap breaks the machine even if another chunk waits.
    private boolean checkPartCells(ServerLevel level, BlockState state) {
        boolean complete = true;
        for (int i = 1; i < cells.length; i++) {
            BlockPos pos = cells[i];
            var blocks = AdvancedGeneratorBlock.loadedAt(level, pos);
            if (blocks == null) {
                complete = false;
                continue;
            }
            BlockState part = blocks.getBlockState(pos);
            if (part != state.setValue(AdvancedGeneratorBlock.CELL, i)) {
                level.destroyBlock(worldPosition, true);
                return true;
            }
        }
        return complete;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        handoverChecked = false;
        cellsChecked = false;
        refreshPartLookups();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        refreshPartLookups();
    }

    // Item handlers still hold the core's inventory. A kept energy view finds its own core.
    private void refreshPartLookups() {
        if (level instanceof ServerLevel server) {
            for (int i = 1; i < cells.length; i++) {
                Services.PLATFORM.invalidateCapabilities(server, cells[i]);
            }
        }
    }

    @Override
    public EnergyStorage getEnergyStorage() {
        // Balm also uses this answer for every sided lookup at the core.
        return SocketEnergy.EMPTY;
    }

    @Override
    protected void forEachOutsideNeighbour(BiConsumer<BlockPos, Direction> sink) {
        Direction facing = getBlockState().getValue(AdvancedGeneratorBlock.FACING);
        // The base keeps these positions. Only tick decides when the generator can push.
        for (int cell = 0; cell < cells.length; cell++) {
            Direction side = AdvancedGeneratorCells.socketFace(facing, cell);
            if (side != null) {
                sink.accept(cells[cell].relative(side), side.getOpposite());
            }
        }
    }

    /** Returns the breaker position, independent of fuel and the network's temporary hold. */
    public State breakerState() {
        return BreakerRule.state(!isSwitchedOn(), starting, isTripped());
    }

    @Override
    public void toggleSwitch() {
        if (level == null || level.isClientSide()) {
            throw new IllegalStateException("No server for generator switch at " + worldPosition);
        }
        if (!AdvancedGeneratorBlock.isComplete(getBlockState())) {
            return;
        }
        long now = level.getGameTime();
        switch (BreakerRule.onClick(breakerState(), now - stateGameTime)) {
            case START -> {
                changeBreaker(State.STARTING, now);
                // The generator was off before this click, so it burns nothing for that time.
                restartBurnClock();
            }
            case STOP, CLEAR_TRIP -> changeBreaker(State.OFF, now);
            case NONE -> {}
        }
    }

    @Override
    public void setSwitchedOn(boolean switchedOn) {
        if (switchedOn != isSwitchedOn()) {
            toggleSwitch();
        }
    }

    @Override
    public void setTripped(boolean tripped) {
        if (!tripped) {
            held = false;
            return;
        }
        switch (breakerState()) {
            case ON -> changeBreaker(State.TRIPPED, ruleTime());
            case OFF, STARTING -> held = true;
            case TRIPPED -> {}
        }
    }

    private void changeBreaker(State next, long now) {
        State previous = breakerState();
        if (previous == next) {
            return;
        }
        starting = next == State.STARTING;
        offAfterTrip = next == State.OFF && previous == State.TRIPPED;
        setRiding(false);
        if (next == State.ON) {
            held = false;
        } else {
            stateGameTime = now;
        }

        super.setTripped(next == State.TRIPPED);
        if (next == State.TRIPPED && level != null && !replaying()) {
            sounds.playTrip(level, soundPos());
        }
        boolean on = next == State.ON || next == State.TRIPPED;
        if (on != isSwitchedOn()) {
            // The base marks both changes, notifies the network and resets the clock on start.
            super.setSwitchedOn(on);
        } else {
            // A trip already marked its save and sync in the base. A start click changed neither
            // base flag, so the pending stroke needs its own marks.
            if (starting) {
                markForSave();
                markShown();
            }
            PowerHooks.demandChanged(level, worldPosition);
        }
        trackLight(now, isLit());
    }

    @Override
    public boolean staysTripped() {
        return isTripped();
    }

    @Override
    public boolean hasFuel() {
        return AdvancedGeneratorBlock.isComplete(getBlockState()) && super.hasFuel();
    }

    @Override
    public int energyOnOfferFe() {
        return held || !AdvancedGeneratorBlock.isComplete(getBlockState())
                ? 0
                : super.energyOnOfferFe();
    }

    @Override
    public int rideReserveFe() {
        if (breakerState() != State.ON || !hasFuel()) {
            return 0;
        }
        return buffer().getEnergy() - energyOnOfferFe();
    }

    @Override
    public void setRiding(boolean riding) {
        if (this.riding != riding) {
            this.riding = riding;
            if (!riding) {
                tripAtGameTime = 0;
                ticksToWarning = 0;
            }
            markShown();
        }
    }

    @Override
    public void showTripIn(int ticks) {
        long trip = ruleTime() + ticks;
        if (tripAtGameTime == 0 || Math.abs(trip - tripAtGameTime) > TRIP_TIME_SLACK_TICKS) {
            tripAtGameTime = trip;
            markShown();
        }
    }

    /** Returns the network's ride flag, even if this engine itself has no fuel. */
    public boolean isOverloaded() {
        return riding;
    }

    /** Returns whether stored energy, a burning item or a kept trip lights the generator. */
    public boolean isLit() {
        if (level == null || level.isClientSide()) {
            return shownLit();
        }
        return isTripped() || buffer().getEnergy() > 0 || menuValue(GeneratorMenu.BURNING) != 0;
    }

    private boolean shownLit() {
        return isTripped() || isSyncedBurning() || syncedEnergy() > 0;
    }

    private void trackLight(long now, boolean lit) {
        if (lit != previouslyLit) {
            previouslyLit = lit;
            litChangeGameTime = now;
            markForSave();
            markShown();
        }
    }

    @Override
    public void sendFe(int amountFe) {
        super.sendFe(amountFe);
        if (buffer().getEnergy() == 0) {
            trackLight(ruleTime(), isLit());
        }
    }

    @Override
    protected int shownEnergyFe() {
        if (isWaiting()) {
            return super.shownEnergyFe();
        }
        // The base samples here after burning and before deciding whether to send this tick.
        trackLight(ruleTime(), energyBeforeBurn > 0 || isLit());
        return energyBeforeBurn;
    }

    @Override
    protected boolean energySyncDue(
            int syncedFe, int storedFe, int capacityFe, long ticksSinceSync) {
        return riding
                ? storedFe != syncedFe && ticksSinceSync >= RIDE_SYNC_TICKS
                : super.energySyncDue(syncedFe, storedFe, capacityFe, ticksSinceSync);
    }

    @Override
    protected void saveAdded(CompoundTag added) {
        writeBreaker(added);
    }

    private void writeBreaker(CompoundTag tag) {
        tag.putBoolean(STARTING, starting);
        tag.putBoolean(OFF_AFTER_TRIP, offAfterTrip);
        tag.putLong(STATE_TIME, stateGameTime);
        tag.putLong(LIT_TIME, litChangeGameTime);
    }

    @Override
    protected void loadAdded(CompoundTag added) {
        handoverChecked = false;
        cellsChecked = false;
        starting = added.getBooleanOr(STARTING, false);
        offAfterTrip = added.getBooleanOr(OFF_AFTER_TRIP, false);
        stateGameTime = added.getLongOr(STATE_TIME, INITIAL_TIME);
        litChangeGameTime = added.getLongOr(LIT_TIME, INITIAL_TIME);
        held = false;
        riding = false;
        ticksToWarning = 0;
        previouslyLit =
                isTripped() || buffer().getEnergy() > 0 || added.getBooleanOr("burning", false);
    }

    @Override
    protected void writeShown(CompoundTag tag) {
        writeBreaker(tag);
        tag.putBoolean(OVERLOADED, riding);
        if (riding) {
            tag.putLong(TRIP_TIME, tripAtGameTime);
        }
        tag.putInt(CAPACITY, buffer().getCapacity());
    }

    @Override
    protected void readShown(ValueInput input) {
        // The base also calls this for saves. In that case keep the nested breaker data.
        starting = input.getBooleanOr(STARTING, starting);
        offAfterTrip = input.getBooleanOr(OFF_AFTER_TRIP, offAfterTrip);
        stateGameTime = input.getLongOr(STATE_TIME, stateGameTime);
        litChangeGameTime = input.getLongOr(LIT_TIME, litChangeGameTime);
        riding = input.getBooleanOr(OVERLOADED, false);
        tripAtGameTime = input.getLongOr(TRIP_TIME, 0L);
        syncedCapacity = input.getIntOr(CAPACITY, -1);
    }

    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime) {
        addHoverLines(lines, gameTime, MachineAssembly.NO_PART);
    }

    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime, int heldPart) {
        var state = getBlockState();
        if (AdvancedGeneratorBlock.isComplete(state)) {
            super.addHoverLines(lines, gameTime);
            return;
        }
        lines.accept(state.getBlock().getName());
        lines.accept(
                GeneratorPartItem.partFirstMessage(
                                state.getValue(AdvancedGeneratorBlock.PARTS), heldPart)
                        .withColor(FAULT_COLOUR));
    }

    @Override
    public int heldPart(Player viewer) {
        return GeneratorPartItem.heldPart(viewer);
    }

    @Override
    protected Component hoverStateLine(long gameTime) {
        String state =
                AdvancedGeneratorDisplay.stateKey(
                        breakerState(), isSyncedBurning(), riding, loadDemandFePerTick());
        if (OVERLOAD_KEY.equals(state)) {
            int seconds = AdvancedGeneratorDisplay.tripSeconds(tripAtGameTime, gameTime);
            return Component.translatable(
                            AdvancedGeneratorDisplay.OVERLOAD_TRIP_KEY,
                            new Object[] {Integer.toString(seconds)})
                    .withColor(FAULT_COLOUR);
        }
        var line = Component.translatable(state);
        return AdvancedGeneratorDisplay.TRIPPED_KEY.equals(state)
                ? line.withColor(FAULT_COLOUR)
                : line;
    }

    /** Uses the screen's hour format for fuel lasting at least an hour. */
    @Override
    protected String hoverFuelTimeText(long ticks) {
        return AdvancedGeneratorDisplay.fuelTimeText(ticks);
    }

    @Override
    public long hoverLinesKey(long gameTime) {
        if (!AdvancedGeneratorBlock.isComplete(getBlockState())) {
            return -1L - getBlockState().getValue(AdvancedGeneratorBlock.PARTS);
        }
        long key = super.hoverLinesKey(gameTime);
        if (riding) {
            // Both clocks count down. Adding them preserves a change even when both tick over.
            key += AdvancedGeneratorDisplay.tripSeconds(tripAtGameTime, gameTime);
        }
        return key ^ ((long) syncsRead() << Integer.SIZE);
    }

    /**
     * Fills the caller's reusable display snapshot from the last update and the two clocks.
     *
     * @throws NullPointerException if the destination is null
     */
    public void read(AdvancedGeneratorDisplay.Reading into, float partialTick) {
        Objects.requireNonNull(into);
        double now = level == null ? partialTick : ClientClock.now(level, partialTick);
        into.set(
                breakerState(),
                isSyncedBurning(),
                riding,
                shownLit(),
                offAfterTrip,
                syncedEnergy(),
                syncedCapacity >= 0 ? syncedCapacity : buffer().getCapacity(),
                loadDemandFePerTick(),
                loadSupplyFePerTick(),
                litItemTicksLeft((long) now),
                syncedLitItemBurnTicks(),
                (float) (now - stateGameTime),
                (float) (now - litChangeGameTime));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animatableCache;
    }
}
