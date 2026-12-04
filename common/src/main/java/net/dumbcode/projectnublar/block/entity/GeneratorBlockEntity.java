package net.dumbcode.projectnublar.block.entity;

import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.api.sync.SyncingContainerBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.EnergySync;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.power.api.PowerSource;
import net.dumbcode.projectnublar.power.rule.FuelBurn;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/**
 * The Basic Generator and the Creative Generator ({@link GeneratorBlock.Kind}).
 *
 * <p>The Basic Generator burns any furnace fuel at the furnace rate: when no item burns, it lights
 * the next one from its slot ({@link FuelValues#burnDuration}), also with a full buffer and with no
 * load. Each burning tick adds one fuel tick's energy ({@link FuelBurn},
 * {@link NublarConfig#basicOutputFePerTick()}) to its buffer of
 * {@link NublarConfig#basicBufferFe()}. A switched-off or tripped generator lights nothing and
 * keeps the burn time of its lit item. {@link GeneratorBlock#LIT} follows the burn, and changes
 * only on a burning edge. While fuel burns, the Basic Generator puffs vanilla smoke above its
 * block every {@value #SMOKE_INTERVAL_TICKS} ticks, the first at once. The Creative Generator fills
 * its buffer every tick while it is on, and never trips. Edges and loop: {@link GeneratorSounds}.
 *
 * <p>Catch-up burn: each tick of the Basic Generator burns the game time that passed since its last
 * tick ({@code last_burn_game_time}), 1 tick in normal play. After its chunk was away (not loaded,
 * or loaded but not block-ticking), a generator that burned when it went away first burns the burn
 * time of the ticks it was away, item by item through its slot, with no energy (plan decision 1);
 * then the present tick burns and makes energy as usual. A switched-off or tripped generator burns
 * nothing, and switching it on or starting it again ({@link #setSwitchedOn}, {@link #setTripped})
 * starts its burn clock at the present tick, so a save that is older than the switch burns no fuel
 * for the time the generator was off or tripped.
 *
 * <p>Power network: a generator is a source of its power network ({@link PowerSource}). Each tick
 * the network offers what the buffer holds, at most the rated output (the config output for the
 * Basic Generator, {@value #CREATIVE_DISTRIBUTION_LIMIT} FE for the Creative Generator), also
 * while the generator is switched off, until the buffer is empty; its endpoints take their share
 * of it first. A burning edge, a switch, and fuel that comes or goes ({@link #hasFuel()} changes,
 * checked at each tick, also while it is tripped or off) tell the network that the supply changed
 * ({@link PowerHooks#demandChanged}), so
 * the overload rule counts it at once. An overload on the
 * network trips the generator ({@link #setTripped}): it burns nothing, keeps its fuel and burn
 * time, and sends no energy, to the network or to an outside block, until the network starts it
 * again. The network shows the generator its load once a second ({@link #showLoad}).
 *
 * <p>The storage takes no energy from outside and gives up to the rated output per drain (the
 * config output for the Basic Generator), and to a drain from outside no more than the outside
 * share (see "Outside blocks"). A change of the stored energy marks the chunk for saving.
 *
 * <p>Save: the fuel, the burn ticks left, the burn ticks of the lit item, the stored energy (cut
 * to the buffer size on load), the game time of the last tick, the tripped flag and the
 * switch ({@code switched_off}; a save without it loads switched on).
 *
 * <p>Sync: the generator ticks on the server only. Its update tag holds the synced stored energy,
 * the synced burning flag (fuel burned at the last tick), the tripped flag, the switch, the
 * network's load and the fuel time (plan decision 21): while the Basic Generator burns, the game
 * time at which its fuel ends, so the client counts down with no sync; while it does not burn
 * (switched off, tripped or out of fuel), the burn time it holds. Both count the lit item and the
 * fuel in the slot. The update tag never holds the fuel or the burn times themselves. A block
 * update sends the values when the burning flag, a flag, the load or the fuel time changes (fuel
 * added, taken, or paused), and when the energy changes by the {@link EnergySync} rule: at once
 * when it reaches or leaves 0 or full, else at most once a second and only for a change of at
 * least 1 % of the capacity. The hover box shows the synced values.
 *
 * <p>Menu: an open menu's data ({@link GeneratorMenu}) holds the stored energy, the buffer size,
 * the burn times, the switch, the tripped and burning flags, the network's load and the creative
 * flag. The game sends a data slot to the player who has the menu open when it changes.
 *
 * <p>Outside blocks: a block on no power network (another mod's cable) gets only what the network
 * left of its offer at its last feed ({@link #leaveForOutside}), so the network's endpoints come
 * first (plan decision 7); with nothing on the network, that is the full rated output. A cable's
 * drain through a loader's lookup and the generator's own push ({@link #pushToOutside}) share it.
 * Balm 26.2.0.9 has a block lookup ({@code Balm.capabilities().getCapability(level, pos, state,
 * blockEntity, side, CommonCapabilities.ENERGY_STORAGE)}), but the generator's push does not use
 * it: on Fabric it is Balm's own
 * {@code balm:energy_storage} lookup, and Balm's Team Reborn Energy bridge goes one way only (it shows
 * Balm storages to Team Reborn Energy). So it does not find a block that has Team Reborn Energy
 * only, and the 1.20.1 energy library did reach those blocks.
 */
public class GeneratorBlockEntity extends SyncingContainerBlockEntity
        implements BalmEnergyStorageProvider, HoverInfoProvider, PowerSource {
    /** The language key of the hover box state of a generator that makes energy, "Burning". */
    public static final String BURNING_KEY = "gui.projectnublar.generator.burning";
    /** The language key of the hover box energy line, "Energy: %s FE"; its argument is the FE. */
    public static final String ENERGY_KEY = "gui.projectnublar.generator.energy";
    /** The language key of the hover box state of a tripped generator, "Overload". */
    public static final String OVERLOAD_KEY = "gui.projectnublar.generator.overload";
    /** The language key of the hover box state of a switched-off generator, "Off". */
    public static final String OFF_KEY = "gui.projectnublar.generator.off";
    /**
     * The language key of the hover box load line, "Load: %s / %s FE/t"; its arguments are the
     * network's rated demand and its supply.
     */
    public static final String LOAD_KEY = "gui.projectnublar.generator.load";
    /** The language key of the hover box fuel line, "Fuel: %s"; its argument is the "m:ss" text. */
    public static final String FUEL_KEY = "gui.projectnublar.generator.fuel";
    private static final String FUEL_TAG = "fuel";
    private static final String BURN_TICKS_LEFT_TAG = "burn_ticks_left";
    private static final String LIT_ITEM_BURN_TICKS_TAG = "lit_item_burn_ticks";
    private static final String ENERGY_TAG = "energy";
    private static final String LAST_BURN_GAME_TIME_TAG = "last_burn_game_time";
    /** The key of the tripped flag, in the save and in the update tag. */
    private static final String TRIPPED_TAG = "tripped";
    /** The key of the switch, in the save and in the update tag. */
    private static final String SWITCHED_OFF_TAG = "switched_off";
    /** The update tag key of the synced stored energy in FE; a save never has it. */
    private static final String SYNCED_ENERGY_TAG = "synced_energy";
    /** The update tag key of the synced burning flag; a save never has it. */
    private static final String SYNCED_BURNING_TAG = "synced_burning";
    /** The update tag key of the network's rated demand in FE per tick; a save never has it. */
    private static final String SYNCED_LOAD_DEMAND_TAG = "synced_load_demand";
    /** The update tag key of the network's supply in FE per tick; a save never has it. */
    private static final String SYNCED_LOAD_SUPPLY_TAG = "synced_load_supply";
    /** The update tag key of the game time at which the burning fuel ends; a save never has it. */
    private static final String SYNCED_FUEL_END_TAG = "synced_fuel_end_game_time";
    /** The update tag key of the burn time held while nothing burns; a save never has it. */
    private static final String SYNCED_FUEL_TICKS_LEFT_TAG = "synced_fuel_ticks_left";
    private static final int SECONDS_PER_MINUTE = 60;
    /** Seconds below this get a leading 0 in the fuel line's "m:ss" text. */
    private static final int TWO_DIGIT_SECONDS = 10;
    /**
     * The bit that marks the hover lines key of a burning Basic Generator, its fuel seconds left,
     * so it never equals the key of another state, the count of syncs read.
     */
    private static final long COUNTDOWN_KEY_BIT = Long.MIN_VALUE;
    private static final int CONTAINER_SIZE = 1;
    private static final int CREATIVE_ENERGY_INSERT_AMOUNT = 999999;
    /** The most energy that the Creative Generator gives per tick, its rated output, in FE. */
    private static final int CREATIVE_DISTRIBUTION_LIMIT = 256;
    /** The Creative Generator's buffer and the most one drain gives, in FE. */
    private static final int CREATIVE_CAPACITY_FE = 99_999;
    /** The game time one burn step covers. */
    private static final long ONE_TICK = 1L;
    private static final Direction[] DIRECTIONS = Direction.values();
    /** The game time between two smoke puffs of a burning Basic Generator (plan decision 18). */
    private static final long SMOKE_INTERVAL_TICKS = 40L;
    /** The smoke particles of one puff; a start value, as the machines' fault smoke puff. */
    private static final int SMOKE_PARTICLES_PER_PUFF = 8;
    /**
     * The spread of a puff's particles around its centre, in blocks, across the two horizontal
     * axes; a start value, as the machines' fault smoke puff.
     */
    private static final double SMOKE_SPREAD_BLOCKS = 0.25;
    /**
     * How far above the top of the block a puff starts, in blocks; a start value, as the
     * machines' fault smoke puff.
     */
    private static final double SMOKE_HEIGHT_BLOCKS = 0.2;
    /** The particles' speed: none; smoke rises on its own. */
    private static final double SMOKE_SPEED = 0.0;

    /** The six blocks next to the generator, by {@link Direction#get3DDataValue()}. */
    private final BlockPos[] neighbours = new BlockPos[DIRECTIONS.length];

    private EnergyStorage energyStorage;
    private ItemStack fuelStack = ItemStack.EMPTY;
    /** The burn ticks left of the lit fuel item; 0 when none burns. Saved. */
    private int burnTicksLeft;
    /** The burn ticks of the lit fuel item when it was lit. Saved. */
    private int litItemBurnTicks;
    /**
     * The game time of the generator's last tick, or of the switch-on or restart that started its
     * burn clock again; the catch-up burn counts from it. Saved.
     */
    private long lastBurnGameTime;
    /** True while an overload has tripped the generator: it lights no fuel. Saved and synced. */
    private boolean tripped;
    /** True while the player has the generator switched off. Saved and synced. */
    private boolean switchedOff;
    /** True when the tripped flag, the switch or the network's load changed since the last sync. */
    private boolean shownValuesChanged;
    /**
     * The network's rated demand in FE per tick, as the network last showed it ({@link #showLoad});
     * on the client, the synced one.
     */
    private int loadDemandFePerTick;
    /** The network's supply in FE per tick, as for {@link #loadDemandFePerTick}. */
    private int loadSupplyFePerTick;
    /**
     * While the Basic Generator burns: the game time at which its fuel ends, as the last sync sent
     * it; 0 while it does not burn. On the client, the synced one.
     */
    private long syncedFuelEndGameTime;
    /**
     * While the Basic Generator does not burn: the burn time it holds, as the last sync sent it; 0
     * while it burns. On the client, the synced one.
     */
    private long syncedFuelTicksLeft;
    /** The saves and update tags read; on the client it changes with each sync. */
    private int syncsRead;
    /** On the server, true while the Basic Generator burns: fuel burned at its last tick. */
    private boolean burning;
    /**
     * On the server, {@link #hasFuel()} at the Basic Generator's last tick; a change tells the
     * network that the supply changed. Not saved: the first tick after a load tells it once.
     */
    private boolean fuelledAtLastTick;
    /** On the server, the burning flag that the last sync sent; on the client, the synced one. */
    boolean syncedBurning;
    /** On the server, the stored energy that the last sync sent; on the client, the synced one. */
    private int syncedEnergy;
    /** The game time from which a small energy change may sync again ({@link EnergySync}). */
    private long nextEnergySyncTick;
    /** The block updates this generator asked for since it was made or loaded. */
    private int blockUpdatesSent;
    /** The smoke puffs this generator sent since it was made or loaded. */
    private int smokePuffsSent;
    /** The generator's sound state: the last edge event it played ({@link GeneratorSounds}). */
    final GeneratorSounds sounds = new GeneratorSounds();
    /** The game time from which a burning Basic Generator puffs smoke again; not saved. */
    private long nextSmokeGameTime;
    /**
     * The stored energy that blocks on no network may not take, in FE ({@link #outsideShareFe}):
     * the stored energy less what the network left at its last feed ({@link #leaveForOutside}),
     * plus all energy made since. Not saved: until the first feed after the generator is made or
     * loaded, blocks on no network get nothing.
     */
    private int keptForNetworkFe = Integer.MAX_VALUE;

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.GENERATOR.get(), pos, state);
        for (Direction side : DIRECTIONS) {
            this.neighbours[side.get3DDataValue()] = pos.relative(side);
        }
    }

    /**
     * The menu's data ({@link GeneratorMenu}): each value in two 16-bit data slots. A set of the
     * switch slot, which the menu's button click makes on the server, switches the generator.
     */
    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int slot) {
            return GeneratorMenu.dataSlotPart(menuValue(slot / 2), slot);
        }

        @Override
        public void set(int slot, int value) {
            if (slot == GeneratorMenu.lowDataSlot(GeneratorMenu.SWITCHED_ON)) {
                setSwitchedOn(value != 0);
            }
        }

        @Override
        public int getCount() {
            return GeneratorMenu.DATA_SLOT_COUNT;
        }
    };

    /**
     * Returns a value of the generator's menu, on the server: see the value indices of
     * {@link GeneratorMenu}. The load is the one the network last showed ({@link #showLoad}).
     */
    private int menuValue(int index) {
        return switch (index) {
            // The menu can open before the first tick has made the buffer.
            case GeneratorMenu.STORED_ENERGY -> getEnergyStorage().getEnergy();
            case GeneratorMenu.CAPACITY -> getEnergyStorage().getCapacity();
            case GeneratorMenu.BURN_TICKS_LEFT -> this.burnTicksLeft;
            case GeneratorMenu.LIT_ITEM_BURN_TICKS -> this.litItemBurnTicks;
            case GeneratorMenu.SWITCHED_ON -> this.switchedOff ? 0 : 1;
            case GeneratorMenu.TRIPPED -> this.tripped ? 1 : 0;
            case GeneratorMenu.BURNING -> isCreative() || this.burning ? 1 : 0;
            case GeneratorMenu.LOAD_DEMAND -> this.loadDemandFePerTick;
            case GeneratorMenu.LOAD_SUPPLY -> this.loadSupplyFePerTick;
            case GeneratorMenu.CREATIVE -> isCreative() ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    protected void saveData(ValueOutput output) {
        SaveVersion.write(output);
        output.store(FUEL_TAG, ItemStack.OPTIONAL_CODEC, fuelStack);
        output.putInt(BURN_TICKS_LEFT_TAG, this.burnTicksLeft);
        output.putInt(LIT_ITEM_BURN_TICKS_TAG, this.litItemBurnTicks);
        output.putInt(ENERGY_TAG, getEnergyStorage().getEnergy());
        output.putLong(LAST_BURN_GAME_TIME_TAG, this.lastBurnGameTime);
        output.putBoolean(TRIPPED_TAG, this.tripped);
        output.putBoolean(SWITCHED_OFF_TAG, this.switchedOff);
    }

    @Override
    protected void loadData(ValueInput input) {
        fuelStack = input.read(FUEL_TAG, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.burnTicksLeft = Math.max(0, input.getIntOr(BURN_TICKS_LEFT_TAG, 0));
        this.litItemBurnTicks = Math.max(0, input.getIntOr(LIT_ITEM_BURN_TICKS_TAG, 0));
        this.lastBurnGameTime = input.getLongOr(LAST_BURN_GAME_TIME_TAG, 0L);
        this.tripped = !isCreative() && input.getBooleanOr(TRIPPED_TAG, false);
        this.switchedOff = input.getBooleanOr(SWITCHED_OFF_TAG, false);
        EnergyStorage storage = getEnergyStorage();
        storage.setEnergy(Math.clamp(input.getIntOr(ENERGY_TAG, 0), 0, storage.getCapacity()));
        // Only an update tag holds these; a loaded save has synced nothing yet.
        this.syncedEnergy = input.getIntOr(SYNCED_ENERGY_TAG, 0);
        this.syncedBurning = input.getBooleanOr(SYNCED_BURNING_TAG, false);
        this.loadDemandFePerTick = input.getIntOr(SYNCED_LOAD_DEMAND_TAG, 0);
        this.loadSupplyFePerTick = input.getIntOr(SYNCED_LOAD_SUPPLY_TAG, 0);
        this.syncedFuelEndGameTime = input.getLongOr(SYNCED_FUEL_END_TAG, 0L);
        this.syncedFuelTicksLeft = input.getLongOr(SYNCED_FUEL_TICKS_LEFT_TAG, 0L);
        this.syncsRead++;
        GeneratorSounds.afterRead(this);
    }

    /**
     * Returns the sync data, which {@link #loadData} reads on the client: the synced stored
     * energy and burning flag, the tripped flag, the switch, the network's load and the fuel time
     * (an end game time while it burns, else the burn time held). It holds no fuel and no burn
     * time of its own.
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SYNCED_ENERGY_TAG, this.syncedEnergy);
        tag.putBoolean(SYNCED_BURNING_TAG, this.syncedBurning);
        tag.putBoolean(TRIPPED_TAG, this.tripped);
        tag.putBoolean(SWITCHED_OFF_TAG, this.switchedOff);
        tag.putInt(SYNCED_LOAD_DEMAND_TAG, this.loadDemandFePerTick);
        tag.putInt(SYNCED_LOAD_SUPPLY_TAG, this.loadSupplyFePerTick);
        tag.putLong(SYNCED_FUEL_END_TAG, this.syncedFuelEndGameTime);
        tag.putLong(SYNCED_FUEL_TICKS_LEFT_TAG, this.syncedFuelTicksLeft);
        return tag;
    }

    /**
     * Returns the generator's buffer: for the Basic Generator {@link NublarConfig#basicBufferFe()}
     * that gives up to {@link NublarConfig#basicOutputFePerTick()} per drain, read when the buffer
     * is made; for the Creative Generator {@value #CREATIVE_CAPACITY_FE} FE. It takes no energy
     * from outside.
     */
    @Override
    public EnergyStorage getEnergyStorage() {
        if (this.energyStorage == null) {
            this.energyStorage = isCreative()
                    ? new GeneratorEnergyStorage(CREATIVE_CAPACITY_FE, CREATIVE_CAPACITY_FE)
                    : new GeneratorEnergyStorage(NublarConfig.basicBufferFe(),
                            NublarConfig.basicOutputFePerTick());
        }
        return this.energyStorage;
    }

    /**
     * Runs one generator tick on the server: makes energy (the Basic Generator burns the game time
     * since its last tick, see the class note), gives what the network left at its last feed to
     * the neighbours that are on no power network ({@link #pushToOutside}), then sends the synced
     * values when they changed ({@link #syncShownState}). The power network takes its share later
     * in the level's tick.
     * Allocates nothing, unless a block update, an outside push or a smoke puff does.
     */
    public void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity be) {
        long gameTime = level.getGameTime();
        long elapsedTicks = gameTime - this.lastBurnGameTime;
        this.lastBurnGameTime = gameTime;
        if (isCreative()) {
            tickCreativeGenerator();
        } else {
            tickBasicGenerator(level, pos, state, elapsedTicks);
        }
        pushToOutside(level);
        syncShownState(level, pos);
    }

    /** Returns true while the player has the generator switched on; a new generator is on. */
    @Override
    public boolean isSwitchedOn() {
        return !this.switchedOff;
    }

    /**
     * Returns {@link NublarConfig#basicOutputFePerTick()} for the Basic Generator and
     * {@value #CREATIVE_DISTRIBUTION_LIMIT} FE for the Creative Generator.
     */
    @Override
    public int ratedOutputFePerTick() {
        return isCreative() ? CREATIVE_DISTRIBUTION_LIMIT : NublarConfig.basicOutputFePerTick();
    }

    /**
     * Returns what the buffer holds, at most the rated output; also while the generator is
     * switched off.
     */
    @Override
    public int energyOnOfferFe() {
        return Math.min(getEnergyStorage().getEnergy(), ratedOutputFePerTick());
    }

    /**
     * Keeps all stored energy for the network except {@code amountFe}, which blocks on no network
     * may take until the next feed ({@link #outsideShareFe}).
     */
    @Override
    public void leaveForOutside(int amountFe) {
        this.keptForNetworkFe = Math.max(0, getEnergyStorage().getEnergy() - Math.max(0, amountFe));
    }

    /** Takes the energy out of the buffer; the change marks the chunk for saving. */
    @Override
    public void sendFe(int amountFe) {
        EnergyStorage storage = getEnergyStorage();
        int stored = storage.getEnergy();
        if (amountFe < 0 || amountFe > stored) {
            throw new IllegalArgumentException("the generator at " + this.worldPosition
                    + " cannot send " + amountFe + " FE of the " + stored + " FE it holds");
        }
        if (amountFe > 0) {
            storage.setEnergy(stored - amountFe);
        }
    }

    /** Returns true while an overload has tripped the generator; the flag is saved and synced. */
    @Override
    public boolean isTripped() {
        return this.tripped;
    }

    /**
     * Returns true for the Creative Generator, and for the Basic Generator while an item burns or
     * its slot holds fuel.
     */
    @Override
    public boolean hasFuel() {
        return isCreative()
                || this.burnTicksLeft > 0
                || (this.level != null && this.level.fuelValues().isFuel(this.fuelStack));
    }

    /** Returns the game time of the generator's last tick ({@code last_burn_game_time}). */
    @Override
    public long lastTickGameTime() {
        return this.lastBurnGameTime;
    }

    /**
     * Switches the generator on or off; the block's sneak use calls it. An off generator lights no
     * fuel and keeps the burn time of its lit item; it still gives what its buffer holds. Switching
     * it on starts its burn clock at the present tick, so no catch-up burn covers the time it was
     * off. The switch is saved, and the next tick syncs it.
     *
     * @param switchedOn true to switch the generator on
     * @throws IllegalStateException on a client level: the server owns the switch
     */
    public void setSwitchedOn(boolean switchedOn) {
        if (this.level != null && this.level.isClientSide()) {
            throw new IllegalStateException("generator switch at " + this.worldPosition
                    + " set on the client");
        }
        boolean off = !switchedOn;
        if (this.switchedOff == off) {
            return;
        }
        this.switchedOff = off;
        if (switchedOn) {
            startBurnClock();
        }
        this.shownValuesChanged = true;
        markForSave();
        PowerHooks.demandChanged(this.level, this.worldPosition);
    }

    /**
     * Trips the Basic Generator or starts it again (overload rule); the Creative Generator never
     * trips. A start sets the burn clock to the present tick, so no catch-up burn covers the time
     * it was tripped. The flag is saved, and the next tick syncs it.
     */
    @Override
    public void setTripped(boolean tripped) {
        if (this.tripped == tripped || (tripped && isCreative())) {
            return;
        }
        this.tripped = tripped;
        if (!tripped) {
            startBurnClock();
        }
        this.shownValuesChanged = true;
        markForSave();
    }

    /**
     * Sets {@code last_burn_game_time} to the present game time: the next tick burns only itself.
     * A save written while the generator was off or tripped holds an old time, and a load must not
     * turn that time into a catch-up burn.
     */
    private void startBurnClock() {
        if (this.level != null) {
            this.lastBurnGameTime = this.level.getGameTime();
        }
    }

    /** Keeps the network's load for the hover box; the next tick syncs it when it changed. */
    @Override
    public void showLoad(int demandFePerTick, int supplyFePerTick) {
        if (demandFePerTick == this.loadDemandFePerTick
                && supplyFePerTick == this.loadSupplyFePerTick) {
            return;
        }
        this.loadDemandFePerTick = demandFePerTick;
        this.loadSupplyFePerTick = supplyFePerTick;
        this.shownValuesChanged = true;
    }

    /** Returns the burn ticks left of the lit fuel item; 0 when none burns. */
    public int burnTicksLeft() {
        return this.burnTicksLeft;
    }

    /** Returns the burn ticks of the lit fuel item when it was lit (its furnace burn time). */
    public int litItemBurnTicks() {
        return this.litItemBurnTicks;
    }

    /**
     * Returns how many block updates this generator asked for since it was made or loaded: syncs
     * and {@link GeneratorBlock#LIT} changes. The GameTests read it.
     */
    public int blockUpdatesSent() {
        return this.blockUpdatesSent;
    }

    /**
     * Returns how many smoke puffs this generator sent since it was made or loaded. The GameTests
     * read it.
     */
    public int smokePuffsSent() {
        return this.smokePuffsSent;
    }

    /**
     * Gives the hover box lines from the synced fields, in this order: the block's name; the state
     * ({@link #stateKey}), "Overload" in the fault colour; the network's load, "Load: 180 / 200
     * FE/t"; for the Basic Generator, the burn time left, "Fuel: 1:20" ({@link #fuelTimeText});
     * then the stored energy. The load, fuel and energy lines are details.
     *
     * @param lines    takes each line in order
     * @param gameTime the client level's game time, for the fuel time of a burning generator
     */
    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime) {
        lines.accept(getBlockState().getBlock().getName());
        String state = stateKey(this.switchedOff, this.tripped, isBurning());
        MutableComponent stateLine = Component.translatable(state);
        lines.accept(OVERLOAD_KEY.equals(state) ? stateLine.withColor(FAULT_COLOUR) : stateLine);
        lines.accept(Component.translatable(LOAD_KEY, this.loadDemandFePerTick,
                this.loadSupplyFePerTick).withColor(DETAIL_COLOUR));
        if (!isCreative()) {
            lines.accept(Component.translatable(FUEL_KEY,
                    fuelTimeText(shownFuelTicksLeft(gameTime))).withColor(DETAIL_COLOUR));
        }
        lines.accept(Component.translatable(ENERGY_KEY, this.syncedEnergy)
                .withColor(DETAIL_COLOUR));
    }

    /**
     * Returns the key of the lines, which changes once a second at most in steady use. While the
     * Basic Generator burns, its fuel line counts down, so the key is the whole seconds of fuel
     * left: it changes once a second, and a sync that comes in the middle of a second (the stored
     * energy, the load) shows when that second ends. A sync that moves the fuel end (fuel put in
     * or taken out) or ends the burn changes the key at once. In every other state nothing counts
     * down, and the key is the count of syncs read, which changes only with a sync; the energy
     * syncs at most once a second ({@link EnergySync}). Allocates nothing.
     *
     * @param gameTime the client level's game time
     * @return the key of the lines now
     */
    @Override
    public long hoverLinesKey(long gameTime) {
        if (isCreative() || !this.syncedBurning) {
            return this.syncsRead;
        }
        return COUNTDOWN_KEY_BIT
                | (shownFuelTicksLeft(gameTime) / SharedConstants.TICKS_PER_SECOND);
    }

    /**
     * Returns the language key of a generator's hover box state: {@link #OFF_KEY} while it is
     * switched off, also while it is tripped; else {@link #OVERLOAD_KEY} while an overload has
     * tripped it; else {@link #BURNING_KEY} while it burns, or {@link MachineBlockEntity#IDLE_KEY}.
     *
     * @param switchedOff whether the player has switched the generator off
     * @param tripped     whether an overload has tripped the generator
     * @param burning     whether the generator burns (always for the Creative Generator)
     * @return the language key
     */
    public static String stateKey(boolean switchedOff, boolean tripped, boolean burning) {
        if (switchedOff) {
            return OFF_KEY;
        }
        if (tripped) {
            return OVERLOAD_KEY;
        }
        return burning ? BURNING_KEY : MachineBlockEntity.IDLE_KEY;
    }

    /**
     * Returns a burn time as minutes and whole seconds, "m:ss", rounded down: 1,600 ticks is
     * "1:20". The minutes have no upper limit.
     *
     * @param ticks the burn time in ticks; a value below 0 counts as 0
     * @return the text
     */
    public static String fuelTimeText(long ticks) {
        long seconds = Math.max(0L, ticks) / SharedConstants.TICKS_PER_SECOND;
        long rest = seconds % SECONDS_PER_MINUTE;
        return (seconds / SECONDS_PER_MINUTE) + (rest < TWO_DIGIT_SECONDS ? ":0" : ":") + rest;
    }

    /**
     * Returns the synced burn time left at {@code gameTime}: counted down from the synced end
     * while the generator burns, else the burn time held.
     */
    private long shownFuelTicksLeft(long gameTime) {
        return isBurning()
                ? Math.max(0L, this.syncedFuelEndGameTime - gameTime)
                : this.syncedFuelTicksLeft;
    }

    /** Returns true for the creative generator, or while the Basic Generator burns (synced). */
    private boolean isBurning() {
        return isCreative() || this.syncedBurning;
    }

    private boolean isCreative() {
        return getBlockState().getBlock() == BlockInit.CREATIVE_GENERATOR.get();
    }

    /**
     * Sends a block update with the synced values when the burning flag, the tripped flag, the
     * switch, the network's load or the Basic Generator's fuel time changed or the energy change
     * is due by the {@link EnergySync} rule (never for a buffer of 0 FE, which holds nothing), and
     * keeps the energy and the burning flag as the synced values.
     */
    private void syncShownState(Level level, BlockPos pos) {
        EnergyStorage storage = getEnergyStorage();
        int stored = storage.getEnergy();
        long gameTime = level.getGameTime();
        boolean energyDue = storage.getCapacity() > 0 && EnergySync.isDue(this.syncedEnergy,
                stored, storage.getCapacity(), gameTime >= this.nextEnergySyncTick);
        boolean fuelDue = !isCreative() && refreshShownFuel(level.fuelValues(), gameTime);
        if (!energyDue && !fuelDue && this.burning == this.syncedBurning
                && !this.shownValuesChanged) {
            return;
        }
        this.syncedEnergy = stored;
        this.syncedBurning = this.burning;
        this.shownValuesChanged = false;
        this.nextEnergySyncTick = gameTime + EnergySync.INTERVAL_TICKS;
        BlockState state = getBlockState();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        this.blockUpdatesSent++;
    }

    /**
     * Sets the synced fuel time from the Basic Generator's state after its tick: while it burns,
     * the game time at which its fuel ends; else the burn time it holds. Both count the lit item
     * and the fuel in the slot. A steady burn keeps the end time, so it syncs nothing; fuel that
     * comes or goes, or a pause, changes a value. The sync follows at once when this returns true.
     *
     * @return true when a value changed
     */
    // NeoForge deprecates burnDuration in favour of its stack-aware extension, which common code
    // cannot call; for vanilla fuels both give the furnace's value.
    @SuppressWarnings("deprecation")
    private boolean refreshShownFuel(FuelValues fuelValues, long gameTime) {
        long ticks = this.burnTicksLeft
                + (long) fuelValues.burnDuration(this.fuelStack) * this.fuelStack.getCount();
        long endGameTime = this.burning ? gameTime + ticks : 0L;
        long ticksLeft = this.burning ? 0L : ticks;
        if (endGameTime == this.syncedFuelEndGameTime && ticksLeft == this.syncedFuelTicksLeft) {
            return false;
        }
        this.syncedFuelEndGameTime = endGameTime;
        this.syncedFuelTicksLeft = ticksLeft;
        return true;
    }

    /** Marks the chunk for saving, with no comparator update: the generator gives no signal. */
    private void markForSave() {
        if (this.level != null) {
            this.level.blockEntityChanged(this.worldPosition);
        }
    }

    /**
     * Marks the block entity removed (its block broken or its chunk unloaded) and tells the power
     * networks, where a generator is a conductor ({@link PowerHooks}).
     */
    @Override
    public void setRemoved() {
        super.setRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }

    /**
     * Marks the block entity in the level again (its block placed or its chunk loaded) and tells
     * the power networks ({@link PowerHooks}).
     */
    @Override
    public void clearRemoved() {
        super.clearRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }

    @Override
    protected Component getDefaultName() {
        return Component.literal("Generator");
    }

    @Override
    protected AbstractContainerMenu createMenu(int pContainerId, Inventory pInventory) {
        return new GeneratorMenu(pContainerId, pInventory, this, dataAccess);
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    public boolean isEmpty() {
        return fuelStack.isEmpty();
    }

    @Override
    public ItemStack getItem(int pSlot) {
        return fuelStack;
    }

    @Override
    public ItemStack removeItem(int pSlot, int pAmount) {
        return fuelStack.split(pAmount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int pSlot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int pSlot, ItemStack pStack) {
        fuelStack = pStack;
    }

    /** Returns true for fuel only ({@link FuelValues#isFuel}); hoppers obey it too. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return this.level != null && this.level.fuelValues().isFuel(stack);
    }

    /** Returns true while the generator stands and the player is in the vanilla reach of it. */
    @Override
    public boolean stillValid(Player pPlayer) {
        return Container.stillValidBlockEntity(this, pPlayer);
    }

    @Override
    public void clearContent() {
        fuelStack = ItemStack.EMPTY;
    }

    private void tickCreativeGenerator() {
        if (!this.switchedOff) {
            generate(CREATIVE_ENERGY_INSERT_AMOUNT);
        }
    }

    /**
     * Burns the fuel of the ticks since the last tick ({@link #burn}), and on a burning edge sets
     * {@link GeneratorBlock#LIT} and tells the power network that the supply changed. It tells the
     * network too when the generator gets fuel or loses it ({@link #hasFuel()}): a tripped or
     * switched-off generator burns nothing, so fuel put in or taken out makes no burning edge, but
     * it changes the supply that the overload rule counts.
     *
     * @param elapsedTicks the game time since the last tick; 1 in normal play
     */
    private void tickBasicGenerator(Level level, BlockPos pos, BlockState state,
            long elapsedTicks) {
        this.burning = burn(level.fuelValues(), elapsedTicks, state.getValue(GeneratorBlock.LIT));
        boolean fuelled = hasFuel();
        boolean supplyChanged = fuelled != this.fuelledAtLastTick;
        this.fuelledAtLastTick = fuelled;
        if (state.getValue(GeneratorBlock.LIT) != this.burning) {
            level.setBlock(pos, state.setValue(GeneratorBlock.LIT, this.burning), Block.UPDATE_ALL);
            this.sounds.playEdge(level, pos, !this.burning, this.burning);
            this.blockUpdatesSent++;
            supplyChanged = true;
        }
        if (supplyChanged) {
            PowerHooks.demandChanged(level, pos);
        }
        if (this.burning && level instanceof ServerLevel server) {
            puffSmoke(server, pos);
        }
    }

    /**
     * Sends one puff of vanilla smoke above the block to the players who see it, when the last
     * puff was {@value #SMOKE_INTERVAL_TICKS} ticks ago or more. The Basic Generator calls it at
     * each tick that burns fuel.
     */
    private void puffSmoke(ServerLevel level, BlockPos pos) {
        long gameTime = level.getGameTime();
        if (gameTime < this.nextSmokeGameTime) {
            return;
        }
        this.nextSmokeGameTime = gameTime + SMOKE_INTERVAL_TICKS;
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5,
                pos.getY() + 1 + SMOKE_HEIGHT_BLOCKS, pos.getZ() + 0.5,
                SMOKE_PARTICLES_PER_PUFF, SMOKE_SPREAD_BLOCKS, 0.0, SMOKE_SPREAD_BLOCKS,
                SMOKE_SPEED);
        this.smokePuffsSent++;
    }

    /**
     * Burns the fuel of {@code elapsedTicks}: when the generator burned at its last tick (it has a
     * lit item, or it is {@link GeneratorBlock#LIT}, which the save keeps, so an item that ran out
     * at the last tick before a save still counts), first the ticks before the present one, with
     * no energy ({@link #burnWhileAway}); then the present tick, which lights the next fuel item
     * when none burns and adds one fuel tick's energy ({@link FuelBurn}) to the buffer, up to its
     * size. A normal tick has 1 elapsed tick and burns only the present tick. A switched-off or
     * tripped generator burns nothing.
     *
     * @param elapsedTicks the game time since the last tick
     * @param lit whether the block is {@link GeneratorBlock#LIT}: fuel burned at the last tick
     * @return true when fuel burned at the present tick
     */
    private boolean burn(FuelValues fuelValues, long elapsedTicks, boolean lit) {
        if (this.switchedOff || this.tripped) {
            return false;
        }
        if (lit || this.burnTicksLeft > 0) {
            burnWhileAway(fuelValues, elapsedTicks - ONE_TICK);
        }
        if (this.burnTicksLeft == 0 && !lightNextItem(fuelValues)) {
            return false;
        }
        int left = FuelBurn.burnTicksLeftAfter(this.burnTicksLeft, ONE_TICK);
        generate(FuelBurn.energyFor(this.burnTicksLeft - left,
                NublarConfig.basicOutputFePerTick()));
        this.burnTicksLeft = left;
        markForSave();
        return true;
    }

    /**
     * Burns {@code awayTicks} of burn time with no energy: the lit item first, then each next fuel
     * item of the slot, until the time is used or the fuel ends. It does nothing for 0 ticks or
     * fewer, so a normal tick costs one comparison.
     *
     * @param awayTicks the ticks the generator was away, before the present tick
     */
    private void burnWhileAway(FuelValues fuelValues, long awayTicks) {
        if (awayTicks <= 0L) {
            return;
        }
        long left = awayTicks;
        while (left > 0L && (this.burnTicksLeft > 0 || lightNextItem(fuelValues))) {
            int after = FuelBurn.burnTicksLeftAfter(this.burnTicksLeft, left);
            left -= this.burnTicksLeft - after;
            this.burnTicksLeft = after;
        }
        markForSave();
    }

    /**
     * Lights the next fuel item: takes one from the slot and starts its furnace burn time. When the
     * slot empties, it holds the item's remainder, as a furnace's does (a lava bucket leaves its
     * bucket).
     *
     * @return true when an item was lit; false when the slot holds no fuel
     */
    // NeoForge deprecates burnDuration and getCraftingRemainder in favour of its stack-aware
    // extensions, which common code cannot call; for vanilla fuels both give the furnace's values.
    @SuppressWarnings("deprecation")
    private boolean lightNextItem(FuelValues fuelValues) {
        int burnTicks = fuelValues.burnDuration(fuelStack);
        if (burnTicks <= 0) {
            return false;
        }
        Item fuelItem = fuelStack.getItem();
        fuelStack.shrink(1);
        if (fuelStack.isEmpty()) {
            ItemStackTemplate remainder = fuelItem.getCraftingRemainder();
            fuelStack = remainder == null ? ItemStack.EMPTY : remainder.create();
        }
        this.burnTicksLeft = burnTicks;
        this.litItemBurnTicks = burnTicks;
        setChanged();
        return true;
    }

    /**
     * Adds energy the generator made itself. It skips the storage's fill limit (0 for both
     * generators) and stops at the capacity, as the internal insert did on 1.20.1. The energy is
     * kept for the network's next feed ({@link #keptForNetworkFe}).
     */
    private void generate(long amount) {
        EnergyStorage storage = getEnergyStorage();
        int stored = storage.getEnergy();
        int after = (int) Math.min(storage.getCapacity(), stored + amount);
        storage.setEnergy(after);
        this.keptForNetworkFe =
                (int) Math.min(Integer.MAX_VALUE, (long) this.keptForNetworkFe + (after - stored));
    }

    /**
     * Returns the energy that blocks on no network may take now, in FE: what the network left at
     * its last feed ({@link #leaveForOutside}), less what they took since; 0 while tripped. It is
     * the stored energy above {@link #keptForNetworkFe}, so an amount that a loader puts back (a
     * simulated extract) comes back to the share too.
     */
    private int outsideShareFe() {
        return this.tripped
                ? 0
                : Math.max(0, getEnergyStorage().getEnergy() - this.keptForNetworkFe);
    }

    /**
     * Gives energy to the neighbours that are on no power network, blocks of other mods, through
     * the loader's energy lookup ({@code IPlatformHelper.insertEnergy}): up to what the network
     * left for them ({@link #outsideShareFe}), the neighbours in {@link Direction} order, each
     * taking what it accepts of what is left. Air and the blocks that a conduit joins ({@link
     * PowerHooks#connects}) are left out: the power network feeds those. It inserts for real and
     * takes from the buffer only what the neighbour accepted. A tripped generator gives nothing.
     * Its own code allocates nothing (the neighbour positions are made once); a loader's lookup at
     * a block of another mod may.
     */
    private void pushToOutside(Level level) {
        EnergyStorage storage = getEnergyStorage();
        int left = outsideShareFe();
        for (int i = 0; i < DIRECTIONS.length && left > 0; i++) {
            Direction side = DIRECTIONS[i];
            BlockPos at = this.neighbours[side.get3DDataValue()];
            BlockState neighbour = level.getBlockState(at);
            if (neighbour.isAir() || PowerHooks.connects(level, at, neighbour)) {
                continue;
            }
            int accepted = Math.clamp(
                    Services.PLATFORM.insertEnergy(level, at, side.getOpposite(), left, false),
                    0, left);
            if (accepted > 0) {
                storage.setEnergy(storage.getEnergy() - accepted);
                left -= accepted;
            }
        }
    }

    /**
     * The generator's buffer: it takes no energy from outside; a drain from outside (a cable of
     * another mod, through a loader's energy lookup) gives at most the drain limit and what the
     * network left for blocks on no network ({@link #outsideShareFe}). Each change marks the chunk
     * for saving ({@link #markForSave}).
     */
    private final class GeneratorEnergyStorage extends DefaultEnergyStorage {
        GeneratorEnergyStorage(int capacity, int maxDrain) {
            super(capacity, 0, maxDrain);
        }

        @Override
        public int drain(int maxDrain, boolean simulate) {
            return super.drain(Math.min(Math.max(0, maxDrain), outsideShareFe()), simulate);
        }

        @Override
        public void setChanged() {
            markForSave();
        }
    }
}
