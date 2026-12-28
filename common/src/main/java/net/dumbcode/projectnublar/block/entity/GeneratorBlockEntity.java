package net.dumbcode.projectnublar.block.entity;

import com.mojang.serialization.DynamicOps;
import it.unimi.dsi.fastutil.ints.IntList;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.api.sync.SyncingContainerBlockEntity;
import net.dumbcode.projectnublar.machine.AwayCredit;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.AddedSave;
import net.dumbcode.projectnublar.machine.rule.DyeUse;
import net.dumbcode.projectnublar.machine.rule.EnergySync;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.power.api.PowerSource;
import net.dumbcode.projectnublar.power.rule.FuelBurn;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Game-thread base for fuel-burning generators and the Creative Generator.
 *
 * <p>Fuel burns in slot order, even with a full buffer and no load. {@link GeneratorRules}
 * supplies the furnace time multiplier, energy per tick and buffer capacity. A switched-off or
 * tripped generator lights nothing and keeps the burn time of its lit item. Where present,
 * {@link GeneratorBlock#LIT} follows the burn and changes only on a burning edge.
 * While fuel burns, the Basic Generator puffs vanilla smoke above its
 * block every {@value #SMOKE_INTERVAL_TICKS} ticks, the first at once. The Creative Generator fills
 * its buffer every tick while it is on, and never trips. Edges and loop: {@link GeneratorSounds}.
 *
 * <p>Each fuel-burning generator tracks the game time of its last tick
 * ({@code last_burn_game_time}). If it burned before its chunk stopped ticking, it uses up
 * the intervening fuel in slot order without making energy. The present tick burns and makes
 * energy as usual. A switched-off or tripped generator burns
 * nothing, and switching it on or starting it again ({@link #setSwitchedOn}, {@link #setTripped})
 * starts its burn clock at the present tick, so a save that is older than the switch burns no fuel
 * for the time the generator was off or tripped.
 *
 * <p>Time away ({@link AwayMember}): a generator that waits for its line stands still and stays
 * lit. It burns nothing, its fuel time stands, and it gives nothing to outside blocks. A replayed
 * tick burns fuel and makes energy by the rules of a live tick, with no sound, no smoke and no
 * change of the block; {@link #endReplay} then sets the look of now. The clock of the generator is
 * {@code last_burn_game_time}. Fuel that comes in the wait burns nothing for the time before it
 * came ({@link AwayCredit}). While its line gives verdicts ({@link PowerHooks#awaitsVerdict}),
 * the generator does only the ticks that the line allows, the replay takes the place of the
 * catch-up burn above, and a save that is read in a level brings no time away.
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
 * switch ({@code switched_off}, default from the rules). Additional slots, the hull colour, the
 * burning flag for a generator without a lit property and the credit of a wait live inside {@code
 * projectnublar}.
 *
 * <p>Sync: the generator ticks on the server only. Its update tag holds the synced stored energy,
 * the synced burning flag (fuel burned at the last tick), the tripped flag, the switch, the
 * hull colour, network's load and two clocks for the lit item and all fuel. The client counts
 * down to synced end times or shows the remaining ticks held while stopped or waiting. The
 * update tag never includes inventory stacks or the save compound. A block update sends the values
 * when a flag, the load or either clock changes. By default {@link EnergySync} sends changes to
 * or from empty or full at once, other changes of at least 1 % at most once a second.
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
        implements WorldlyContainer, BalmContainerProvider, BalmEnergyStorageProvider,
        HoverInfoProvider, PowerSource, AwayMember {
    // The compiler inlines the mod name, keeping this package independent of the root logger field.
    static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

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
     * network's load including line loss and its supply.
     */
    public static final String LOAD_KEY = "gui.projectnublar.generator.load";
    /** The language key of the hover box fuel line, "Fuel: %s", with the formatted time. */
    public static final String FUEL_KEY = "gui.projectnublar.generator.fuel";
    /** The language key of the hover box's whole percent of load lost in transit. */
    public static final String LINE_LOSS_KEY = "gui.projectnublar.generator.line_loss";
    private static final String FUEL_TAG = "fuel";
    private static final String ADDED_TAG = "projectnublar";
    private static final String BURNING_TAG = "burning";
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
    /** The update tag key for line loss as a whole percent. A save never has it. */
    private static final String SYNCED_LINE_LOSS_TAG = "synced_line_loss";
    private static final String DYE_TAG = "dye";
    private static final int OUTSIDE_REFRESH_TICKS = 20;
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

    /** A generator has no store that is no slot. */
    private static final int[] NO_AMOUNTS = {};

    private final GeneratorRules rules;
    private final NonNullList<ItemStack> fuel;
    private final int[] fuelSlots;
    private CompoundTag added = new CompoundTag();
    private MachineDye dye = MachineDye.NONE;
    private boolean checkDyeAfterLoad;
    private final List<OutsideNeighbour> neighbours = new ArrayList<>(DIRECTIONS.length);
    private final List<OutsideNeighbour> outsideTargets = new ArrayList<>();
    private boolean neighboursKnown;
    private long nextOutsideRefresh;

    private EnergyStorage energyStorage;
    /** The burn ticks left of the lit fuel item; 0 when none burns. Saved. */
    private int burnTicksLeft;
    /** The burn ticks of the lit fuel item when it was lit. Saved. */
    private int litItemBurnTicks;
    /**
     * The game time of the generator's last tick, live or replayed, or of the switch-on or restart
     * that started its burn clock again; the catch-up burn counts from it. 0 before the first of
     * them. Saved.
     */
    private long lastBurnGameTime;
    /** The game time of the last tick that is done; unlike the clock, only a tick sets it. */
    private long lastDoneTick = NO_CLOCK;
    /** The game time of the last change of the supply, the switch or the trip; never saved. */
    private long supplyChangeTime = NO_CLOCK;
    /** True from the first tick that the generator may not do to the next one that it does. */
    private boolean waiting;
    private boolean replaying;
    /** The fuel that was there when the wait began; null for a generator that owes no time. */
    private @Nullable AwayCredit credit;
    /** The game time of the last tick that the line allowed; not saved. */
    private long allowedTick = NO_CLOCK;
    private boolean heldForTests;
    /** True while an overload has tripped the generator: it lights no fuel. Saved and synced. */
    private boolean tripped;
    /** True while the player has the generator switched off. Saved and synced. */
    private boolean switchedOff;
    /** True when the tripped flag, the switch or the network's load changed since the last sync. */
    private boolean shownValuesChanged;
    /**
     * The network's load in FE per tick, as the network last showed it ({@link #showLoad});
     * on the client, the synced one.
     */
    private int loadDemandFePerTick;
    /** The network's supply in FE per tick, as for {@link #loadDemandFePerTick}. */
    private int loadSupplyFePerTick;
    /** The percent of the network's load lost in transit, as for {@link #loadDemandFePerTick}. */
    private int lineLossPercent;
    private final GeneratorFuelDisplay fuelDisplay = new GeneratorFuelDisplay();
    /** The saves and update tags read; on the client it changes with each sync. */
    private int syncsRead;
    /** Fuel burned on the previous server tick, even if it used the item's final tick. */
    private boolean burning;
    /**
     * On the server, {@link #hasFuel()} at the Basic Generator's last tick; a change tells the
     * network that the supply changed. Not saved: the first tick after a load tells it once.
     */
    private boolean fuelledAtLastTick;
    /** On the server, the burning flag that the last sync sent; on the client, the synced one. */
    private boolean syncedBurning;
    /** On the server, the stored energy that the last sync sent; on the client, the synced one. */
    private int syncedEnergy;
    /** Every update carries energy, including one sent because another field changed. */
    private long lastEnergySyncTime;
    /** The block updates this generator asked for since it was made or loaded. */
    private int blockUpdatesSent;
    /** The smoke puffs this generator sent since it was made or loaded. */
    private int smokePuffsSent;
    /** The generator's sound state: the last edge event it played ({@link GeneratorSounds}). */
    final GeneratorSounds sounds;
    /** The game time from which a burning Basic Generator puffs smoke again; not saved. */
    private long nextSmokeGameTime;
    /**
     * The stored energy that blocks on no network may not take, in FE ({@link #outsideShareFe}):
     * the stored energy less what the network left at its last feed ({@link #leaveForOutside}),
     * plus all energy made since. Not saved: until the first feed after the generator is made or
     * loaded, blocks on no network get nothing.
     */
    private int keptForNetworkFe = Integer.MAX_VALUE;

    /** Creates a Basic or Creative Generator with the original single fuel slot. */
    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        this(BlockInit.GENERATOR.get(), pos, state, GeneratorRules.BASIC);
    }

    /**
     * Creates a generator of the given type with empty fuel slots and its initial switch state.
     *
     * @implSpec Defers the buffer and outside neighbour lookups until after construction.
     * @throws NullPointerException if the rules are missing
     */
    protected GeneratorBlockEntity(BlockEntityType<? extends GeneratorBlockEntity> type,
            BlockPos pos, BlockState state, GeneratorRules rules) {
        super(type, pos, state);
        this.rules = Objects.requireNonNull(rules);
        this.fuel = NonNullList.withSize(rules.fuelSlots(), ItemStack.EMPTY);
        this.fuelSlots = new int[rules.fuelSlots()];
        for (int slot = 0; slot < this.fuelSlots.length; slot++) {
            this.fuelSlots[slot] = slot;
        }
        this.switchedOff = rules.startsOff();
        this.sounds = new GeneratorSounds(rules.sounds());
    }

    /**
     * The menu's data, with each value in two 16-bit data slots.
     *
     * @implSpec Uses menuValueCount and menuValue. Calls toggleSwitch only for a change
     *     requested through the low half of the switch value.
     */
    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int slot) {
            return GeneratorMenu.dataSlotPart(menuValue(slot / 2), slot);
        }

        @Override
        public void set(int slot, int value) {
            if (slot == GeneratorMenu.lowDataSlot(GeneratorMenu.SWITCHED_ON)
                    && (value != 0) != isSwitchedOn()) {
                toggleSwitch();
            }
        }

        @Override
        public int getCount() {
            return menuValueCount() * 2;
        }
    };

    /**
     * Returns the number of whole values in this generator's menu.
     *
     * @implSpec The base supplies ten. Each value takes two data slots.
     */
    protected int menuValueCount() {
        return GeneratorMenu.VALUE_COUNT;
    }

    /**
     * Returns a value of the generator's menu, on the server: see the value indices of
     * {@link GeneratorMenu}. The load is the one the network last showed ({@link #showLoad}).
     *
     * @implSpec Reads the live buffer and switch. Returns zero for an unknown index.
     */
    protected int menuValue(int index) {
        return switch (index) {
            // The menu can open before the first tick has made the buffer.
            case GeneratorMenu.STORED_ENERGY -> buffer().getEnergy();
            case GeneratorMenu.CAPACITY -> buffer().getCapacity();
            case GeneratorMenu.BURN_TICKS_LEFT -> this.burnTicksLeft;
            case GeneratorMenu.LIT_ITEM_BURN_TICKS -> this.litItemBurnTicks;
            case GeneratorMenu.SWITCHED_ON -> isSwitchedOn() ? 1 : 0;
            case GeneratorMenu.TRIPPED -> this.tripped ? 1 : 0;
            case GeneratorMenu.BURNING -> isCreative() || this.burning ? 1 : 0;
            case GeneratorMenu.LOAD_DEMAND -> this.loadDemandFePerTick;
            case GeneratorMenu.LOAD_SUPPLY -> this.loadSupplyFePerTick;
            case GeneratorMenu.CREATIVE -> isCreative() ? 1 : 0;
            default -> 0;
        };
    }

    /**
     * Returns the mutable, generator-owned copy of the additional save data.
     *
     * @implSpec Loading replaces this copy. Callers must leave unrelated keys alone.
     */
    protected CompoundTag added() {
        return this.added;
    }

    /**
     * Adds the kind's saved fields after the base has updated its fuel data.
     *
     * @implSpec The base adds nothing else. Remove obsolete keys here.
     */
    protected void saveAdded(CompoundTag added) {
    }

    /**
     * Loads the kind's saved fields from the owned compound.
     *
     * @implSpec The base does nothing. The compound can be empty on older saves and syncs.
     */
    protected void loadAdded(CompoundTag added) {
    }

    /**
     * Adds the kind's display fields to the update tag.
     *
     * @implSpec The base adds nothing else. Keep inventory and private save data out.
     */
    protected void writeShown(CompoundTag tag) {
    }

    /**
     * Reads the kind's display fields.
     *
     * @implSpec The base does nothing. Called after loadAdded, also for saves without sync data.
     */
    protected void readShown(ValueInput input) {
    }

    /**
     * Restores the container name and applies the paint from a placed generator item to every part;
     * a part of the Advanced Generator that goes on later brings its own.
     */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        DyeColor body = components.get(DataComponentInit.BODY_DYE.get());
        if (body != null && !isCreative()) {
            setDye(dye().with(MachineDye.Zone.BODY, body));
        }
    }

    /**
     * Supplies the paint alongside the container components for the block loot table. The Advanced
     * Generator drops its parts itself; here it gives the paint of its Chassis.
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponentInit.BODY_DYE.get(), dye().body());
    }

    /** Returns the paint of each part, or the last colours received on the client. */
    public MachineDye dye() {
        return this.dye;
    }

    /**
     * Saves and sends changed paint once on the server game thread.
     *
     * @throws NullPointerException if the dye is null
     */
    public void setDye(MachineDye dye) {
        if (this.dye.equals(Objects.requireNonNull(dye, "dye"))) {
            return;
        }
        this.dye = dye;
        if (this.level != null && !this.level.isClientSide()) {
            markForSave();
            if (!updateDyed(this.level)) {
                // A change from one dye to another keeps the same block model.
                sendUpdate(this.level, this.worldPosition);
            }
        }
    }

    /** A change of model already sends the colour with the new state. */
    private boolean updateDyed(Level level) {
        BlockState state = getBlockState();
        boolean dyed = this.dye.body() != null;
        if (!state.hasProperty(GeneratorBlock.DYED)
                || state.getValue(GeneratorBlock.DYED) == dyed) {
            return false;
        }
        level.setBlock(this.worldPosition, state.setValue(GeneratorBlock.DYED, dyed),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        this.blockUpdatesSent++;
        return true;
    }

    /**
     * Applies the held tool on the server if the player may build and open the lock.
     *
     * @implSpec Passes the result for {@link #dye()} to {@link #setDye}.
     */
    public void useDye(Player player, InteractionHand hand) {
        if (this.level == null || this.level.isClientSide()
                || !player.mayBuild() || !canOpen(player)) {
            return;
        }
        setDye(DyeUse.apply(dye(), MachineDye.Zone.BODY, player.getItemInHand(hand), player));
    }

    /**
     * Saves the F1.11 root fields and any additional data.
     *
     * @implSpec Calls saveAdded once before writing the owned compound.
     */
    @Override
    protected void saveData(ValueOutput output) {
        SaveVersion.write(output);
        if (this.fuel.get(0).isEmpty()) {
            output.discard(FUEL_TAG);
        } else {
            output.store(FUEL_TAG, ItemStack.OPTIONAL_CODEC, this.fuel.get(0));
        }
        output.putInt(BURN_TICKS_LEFT_TAG, this.burnTicksLeft);
        output.putInt(LIT_ITEM_BURN_TICKS_TAG, this.litItemBurnTicks);
        output.putInt(ENERGY_TAG, buffer().getEnergy());
        output.putLong(LAST_BURN_GAME_TIME_TAG, this.lastBurnGameTime);
        output.putBoolean(TRIPPED_TAG, this.tripped);
        output.putBoolean(SWITCHED_OFF_TAG, this.switchedOff);
        if (this.fuel.size() > 1) {
            saveExtraFuel();
        }
        if (!isCreative() && !getBlockState().hasProperty(GeneratorBlock.LIT)) {
            added().putBoolean(BURNING_TAG, this.burning);
        }
        this.dye.save(added());
        if (this.credit == null) {
            added().remove(AwayCredit.SAVE_KEY);
        } else {
            this.credit.save(added(), stackOps(), this.fuel, NO_AMOUNTS, IntList.of());
        }
        saveAdded(added());
        AddedSave.save(output, added());
    }

    private DynamicOps<Tag> stackOps() {
        return this.level == null ? NbtOps.INSTANCE
                : this.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }

    private void saveExtraFuel() {
        DynamicOps<Tag> ops = stackOps();
        for (int slot = 1; slot < this.fuel.size(); slot++) {
            String key = FUEL_TAG + "_" + slot;
            ItemStack stack = this.fuel.get(slot);
            // A failed encode with no partial value must not restore the previous stack.
            added().remove(key);
            if (!stack.isEmpty()) {
                ItemStack.CODEC.encodeStart(ops, stack)
                        .resultOrPartial(error -> LOG.warn(
                                "Failed to encode {} in {} at {}. {}",
                                stack, key, this.worldPosition, error))
                        .ifPresent(value -> added().put(key, value));
            }
        }
    }

    /**
     * Reads either a save or a display update.
     *
     * @implSpec Calls loadAdded after restoring the base and readShown after both fuel clocks.
     */
    @Override
    protected void loadData(ValueInput input) {
        this.added = AddedSave.load(input);
        var syncedEnergy = input.getInt(SYNCED_ENERGY_TAG);
        this.dye = syncedEnergy.isPresent()
                ? input.read(DYE_TAG, MachineDye.CODEC).orElse(MachineDye.NONE)
                : MachineDye.load(added());
        this.fuel.set(0, input.read(FUEL_TAG, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        if (this.fuel.size() > 1) {
            // The input carries registry access for stack components even before setLevel.
            ValueInput extra = input.childOrEmpty(ADDED_TAG);
            for (int slot = 1; slot < this.fuel.size(); slot++) {
                this.fuel.set(slot, extra.read(FUEL_TAG + "_" + slot, ItemStack.CODEC)
                        .orElse(ItemStack.EMPTY));
            }
        }
        this.burnTicksLeft = Math.max(0, input.getIntOr(BURN_TICKS_LEFT_TAG, 0));
        this.litItemBurnTicks = Math.max(0, input.getIntOr(LIT_ITEM_BURN_TICKS_TAG, 0));
        // Only a chunk load brings time that the generator owes: it reads the save with no level.
        this.lastBurnGameTime = PowerHooks.awaitsVerdict(this.level)
                ? this.level.getGameTime()
                : input.getLongOr(LAST_BURN_GAME_TIME_TAG, 0L);
        loadCredit(input);
        this.tripped = !isCreative() && input.getBooleanOr(TRIPPED_TAG, false);
        this.switchedOff = input.getBooleanOr(SWITCHED_OFF_TAG, this.rules.startsOff());
        BlockState state = getBlockState();
        // A save can load before the chunk has installed this block entity.
        this.checkDyeAfterLoad = syncedEnergy.isEmpty() && state.hasProperty(GeneratorBlock.DYED);
        this.burning = state.hasProperty(GeneratorBlock.LIT)
                ? state.getValue(GeneratorBlock.LIT)
                : !isCreative() && added().getBooleanOr(BURNING_TAG, false);
        EnergyStorage storage = buffer();
        storage.setEnergy(Math.clamp(input.getIntOr(ENERGY_TAG, 0), 0, storage.getCapacity()));
        loadAdded(added());
        // The rear door can be visible in a chunk that never gets a first server tick.
        if (this.rules == GeneratorRules.ADVANCED && syncedEnergy.isEmpty()) {
            // A core taking its save keeps the load and loss reported at its new position.
            this.syncedEnergy = storage.getEnergy();
            this.syncedBurning = this.burning;
        } else {
            this.syncedEnergy = syncedEnergy.orElse(0);
            this.syncedBurning = input.getBooleanOr(SYNCED_BURNING_TAG, false);
            this.loadDemandFePerTick = input.getIntOr(SYNCED_LOAD_DEMAND_TAG, 0);
            this.loadSupplyFePerTick = input.getIntOr(SYNCED_LOAD_SUPPLY_TAG, 0);
            this.lineLossPercent = input.getIntOr(SYNCED_LINE_LOSS_TAG, 0);
        }
        // The Advanced Generator's renderer reads the dye itself and has no block tint.
        if (this.rules != GeneratorRules.ADVANCED && this.level != null && this.level.isClientSide()
                && MachineDyeCache.client().put(this.worldPosition, this.dye)) {
            // Rebuild the section so the frame shows the new colour.
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
        this.fuelDisplay.read(input);
        readShown(input);
        this.syncsRead++;
        GeneratorSounds.afterRead(this);
    }

    /**
     * Reads the credit of a generator that owes time, or keeps the fuel that it holds now: a hopper
     * can put something in before the first tick.
     */
    private void loadCredit(ValueInput input) {
        this.credit = null;
        if (this.level == null && awayClock() != NO_CLOCK) {
            this.credit = AwayCredit.load(added(),
                    input.lookup().createSerializationContext(NbtOps.INSTANCE));
            baseline();
        }
    }

    /**
     * Returns the sync data, which {@link #loadData} reads on the client: the synced stored
     * energy and burning flag, the trip, switch, load, two fuel clocks and any paint.
     *
     * @implSpec Calls writeShown after the base fields. Never copies the save.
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
        tag.putInt(SYNCED_LINE_LOSS_TAG, this.lineLossPercent);
        this.fuelDisplay.write(tag);
        if (!this.dye.isNone()) {
            tag.store(DYE_TAG, MachineDye.CODEC, this.dye);
        }
        writeShown(tag);
        return tag;
    }

    /**
     * Returns the generator's buffer. Fuel generators read the capacity and drain limit from
     * the rules when the buffer is made. The Creative Generator holds
     * {@value #CREATIVE_CAPACITY_FE} FE. Neither accepts energy from outside.
     */
    public final EnergyStorage buffer() {
        if (this.energyStorage == null) {
            this.energyStorage = isCreative()
                    ? new GeneratorEnergyStorage(CREATIVE_CAPACITY_FE, CREATIVE_CAPACITY_FE)
                    : new GeneratorEnergyStorage(this.rules.bufferFe().getAsInt(),
                            this.rules.outputFePerTick().getAsInt());
        }
        return this.energyStorage;
    }

    @Override
    public EnergyStorage getEnergyStorage() {
        return buffer();
    }

    /**
     * Runs one generator tick on the server: makes energy (the Basic Generator burns the game time
     * since its last tick, see the class note), gives what the network left at its last feed to
     * the neighbours that are on no power network ({@link #pushToOutside}), then sends the synced
     * values when they changed ({@link #syncShownState}). The power network takes its share later
     * in the level's tick. A generator that waits only sends changed values, with a fuel time that
     * stands.
     *
     * @implSpec Enumerates outside positions on the first tick. Calls beforeBurn, soundPos on a
     * burning edge, and shownEnergyFe and energySyncDue for the display update. A generator that
     * waits calls only the last two.
     */
    public void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity be) {
        if (this.checkDyeAfterLoad) {
            this.checkDyeAfterLoad = false;
            updateDyed(level);
            state = getBlockState();
        }
        this.waiting = !mayTick();
        if (!this.waiting) {
            doTick(level, pos, state);
        }
        syncShownState(level, pos);
    }

    private void doTick(Level level, BlockPos pos, BlockState state) {
        long gameTime = level.getGameTime();
        beforeBurn(gameTime);
        long elapsedTicks = gameTime - this.lastBurnGameTime;
        this.lastBurnGameTime = gameTime;
        if (isCreative()) {
            tickCreativeGenerator();
        } else {
            tickFuelGenerator(level, pos, state, elapsedTicks);
        }
        pushToOutside(level);
        this.lastDoneTick = gameTime;
        this.credit = null;
    }

    /**
     * Hears that a tick, live or replayed, is about to burn fuel.
     *
     * @implSpec The base does nothing.
     * @param gameTime the game time of that tick
     */
    protected void beforeBurn(long gameTime) {
    }

    /**
     * Returns whether the generator may do its own tick now. While it may not, it waits for its
     * line, and outside blocks get nothing from it.
     */
    protected final boolean mayTick() {
        return !this.heldForTests
                && (!PowerHooks.awaitsVerdict(this.level)
                        || this.allowedTick == this.level.getGameTime());
    }

    /** Returns true while the generator waits, and so what it shows stands. */
    protected final boolean isWaiting() {
        return this.waiting;
    }

    /** Returns true while the generator does ticks of the past, which make no effects. */
    protected final boolean replaying() {
        return this.replaying;
    }

    /**
     * Returns the game time that the generator's rules go by: that of the tick which it replays,
     * else the level's; 0 with no level.
     */
    protected final long ruleTime() {
        if (this.replaying) {
            return this.lastBurnGameTime;
        }
        return this.level == null ? 0L : this.level.getGameTime();
    }

    /** {@inheritDoc} A generator that never ticked has the saved value 0. */
    @Override
    public final long awayClock() {
        return this.lastBurnGameTime == 0L ? NO_CLOCK : this.lastBurnGameTime;
    }

    /** {@inheritDoc} A generator with no clock keeps none: it owes nothing. */
    @Override
    public final void raiseAwayClock(long gameTime) {
        long clock = awayClock();
        if (clock != NO_CLOCK && gameTime > clock) {
            moveAwayClock(gameTime);
        }
    }

    @Override
    public final void skipAway(long gameTime) {
        moveAwayClock(gameTime);
        this.credit = null;
    }

    private void moveAwayClock(long gameTime) {
        long before = awayClock();
        this.lastBurnGameTime = gameTime;
        if (before != NO_CLOCK && gameTime > before) {
            awayClockJumped(gameTime - before);
        }
    }

    /**
     * Hears that the clock went forward with no tick done: the generator gave up the time, or its
     * line ran without it. A subclass moves the start of what it counts from the game time by the
     * same ticks.
     *
     * @implSpec The base does nothing.
     * @param ticks the ticks of the jump, at least 1
     */
    protected void awayClockJumped(long ticks) {
    }

    @Override
    public final void allowTick(long gameTime) {
        this.allowedTick = gameTime;
    }

    @Override
    public final boolean didTick(long gameTime) {
        return this.lastDoneTick == gameTime;
    }

    /** {@inheritDoc} A generator with no clock owes nothing and gets none. */
    @Override
    public final void keepBaseline() {
        if (awayClock() != NO_CLOCK) {
            baseline().keepInSaves();
        }
    }

    /** Returns the baseline, made of the fuel that is here now when there is none. */
    private AwayCredit baseline() {
        if (this.credit == null) {
            this.credit = AwayCredit.of(this.fuel, NO_AMOUNTS);
        }
        return this.credit;
    }

    @Override
    public final boolean takesPart() {
        return true;
    }

    /**
     * {@inheritDoc}
     *
     * @implSpec The base is one block, so it is always ready.
     */
    @Override
    public Readiness prepareReplay() {
        return Readiness.READY;
    }

    /** {@inheritDoc} Outside blocks then get nothing until the first live feed. */
    @Override
    public final void beginReplay() {
        this.replaying = true;
        this.keptForNetworkFe = Integer.MAX_VALUE;
        AwayCredit open = baseline();
        open.keepInSaves();
        // Tasks take from every slot, and none of them is a job itself.
        open.park(this.fuel, slot -> false, slot -> false);
    }

    /**
     * {@inheritDoc}
     *
     * @implSpec Calls beforeBurn, then burns one tick. The block's lit property is not read or set.
     */
    @Override
    public void replayTick(long gameTime) {
        this.lastBurnGameTime = gameTime;
        beforeBurn(gameTime);
        if (isCreative()) {
            tickCreativeGenerator();
        } else {
            burnTick(this.level, ONE_TICK, this.burning);
        }
        this.lastDoneTick = gameTime;
    }

    @Override
    public final int storedFe() {
        return buffer().getEnergy();
    }

    /**
     * {@inheritDoc} The answer holds right after a tick, live or replayed.
     *
     * @implSpec Counts the lit item and the fuel in the slots, less the tick that burns the last.
     */
    @Override
    public long restTicks() {
        if (this.supplyChangeTime == awayClock()) {
            return 0L;
        }
        long ticks = burnsNothing() ? 0L : fuelTicks(this.level.fuelValues());
        return ticks == 0L ? Long.MAX_VALUE : ticks - ONE_TICK;
    }

    @Override
    public final void passRest(long ticks) {
        if (!burnsNothing()) {
            burnWhileAway(this.level.fuelValues(), ticks);
        }
        this.lastBurnGameTime += ticks;
    }

    private boolean burnsNothing() {
        return isCreative() || this.switchedOff || this.tripped;
    }

    /** {@inheritDoc} The fuel time that it sends stands until the generator ticks again. */
    @Override
    public final void endReplay() {
        this.replaying = false;
        this.waiting = true;
        baseline().restore(this.fuel, this::dropAtGenerator);
        BlockState state = getBlockState();
        if (state.hasProperty(GeneratorBlock.LIT)
                && state.getValue(GeneratorBlock.LIT) != this.burning) {
            showBurning(this.level, this.worldPosition, state);
        }
        markForSave();
        markShown();
        syncShownState(this.level, this.worldPosition);
    }

    private void dropAtGenerator(ItemStack stack) {
        BlockPos pos = this.worldPosition;
        if (this.level != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    @Override
    public final boolean isHeldForTests() {
        return this.heldForTests;
    }

    @Override
    public final void setHeldForTests(boolean held) {
        this.heldForTests = held;
    }

    /** GameTest seam: sets only the clock, to any game time, also an earlier one. */
    public final void setAwayClockForTests(long gameTime) {
        this.lastBurnGameTime = gameTime;
    }

    /** Returns true while the player has the generator switched on. */
    @Override
    public boolean isSwitchedOn() {
        return !this.switchedOff;
    }

    /**
     * Returns the rules' output for fuel generators and
     * {@value #CREATIVE_DISTRIBUTION_LIMIT} FE for the Creative Generator.
     */
    @Override
    public int ratedOutputFePerTick() {
        return isCreative() ? CREATIVE_DISTRIBUTION_LIMIT : this.rules.outputFePerTick().getAsInt();
    }

    /**
     * Returns what the buffer holds, at most the rated output; also while the generator is
     * switched off.
     */
    @Override
    public int energyOnOfferFe() {
        return Math.min(buffer().getEnergy(), ratedOutputFePerTick());
    }

    /**
     * Keeps all stored energy for the network except {@code amountFe}, which blocks on no network
     * may take until the next feed ({@link #outsideShareFe}).
     */
    @Override
    public void leaveForOutside(int amountFe) {
        this.keptForNetworkFe = Math.max(0, buffer().getEnergy() - Math.max(0, amountFe));
    }

    /** Takes the energy out of the buffer; the change marks the chunk for saving. */
    @Override
    public void sendFe(int amountFe) {
        EnergyStorage storage = buffer();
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

    /** Returns true for creative supply, a lit item, or fuel waiting in any slot. */
    @Override
    public boolean hasFuel() {
        return isCreative() || this.burnTicksLeft > 0
                || (this.level != null && firstFuelSlot(this.level.fuelValues()) >= 0);
    }

    private int firstFuelSlot(FuelValues fuelValues) {
        for (int slot = 0; slot < this.fuel.size(); slot++) {
            if (fuelValues.isFuel(this.fuel.get(slot))) {
                return slot;
            }
        }
        return -1;
    }

    /** Returns the game time of the generator's last tick ({@code last_burn_game_time}). */
    @Override
    public long lastTickGameTime() {
        return this.lastBurnGameTime;
    }

    /**
     * Handles a player's click on the switch.
     *
     * @implSpec Passes the opposite of isSwitchedOn to setSwitchedOn.
     * @throws IllegalStateException if called on the client
     */
    public void toggleSwitch() {
        setSwitchedOn(!isSwitchedOn());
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
            restartBurnClock();
        }
        markShown();
        markForSave();
        tellSupplyChanged();
    }

    /** Tells the network that the supply changed: the line is not at rest in this tick. */
    private void tellSupplyChanged() {
        this.supplyChangeTime = ruleTime();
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
        this.supplyChangeTime = ruleTime();
        if (!tripped) {
            restartBurnClock();
        }
        markShown();
        markForSave();
    }

    /**
     * Sets {@code last_burn_game_time} to the present game time: the next tick burns only itself.
     * A save written while the generator was off or tripped holds an old time, and a load must not
     * turn that time into a catch-up burn. In a replay the present is the replayed tick.
     *
     * @implSpec Sets the clock only when the generator has a level.
     */
    protected final void restartBurnClock() {
        if (this.level != null) {
            this.lastBurnGameTime = ruleTime();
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
        markShown();
    }

    @Override
    public void showLineLoss(int percent) {
        if (this.lineLossPercent != percent) {
            this.lineLossPercent = percent;
            markShown();
        }
    }

    /** Returns the burn ticks left of the lit fuel item; 0 when none burns. */
    public int burnTicksLeft() {
        return this.burnTicksLeft;
    }

    /** Returns the duration assigned to the fuel item when it was lit. */
    public int litItemBurnTicks() {
        return this.litItemBurnTicks;
    }

    /** Returns the lit item's synced countdown or the ticks held while paused. */
    public int litItemTicksLeft(long gameTime) {
        return this.fuelDisplay.litItemTicksLeft(gameTime);
    }

    /** Returns the full duration of the synced lit item in ticks. */
    public int syncedLitItemBurnTicks() {
        return this.fuelDisplay.litItemBurnTicks();
    }

    /** Returns whether fuel burned at the last synced tick. */
    public boolean isSyncedBurning() {
        return this.syncedBurning;
    }

    /** Returns the stored FE sent in the last update. */
    public int syncedEnergy() {
        return this.syncedEnergy;
    }

    /** Returns the demand in FE per tick last shown by the network, synced on the client. */
    public int loadDemandFePerTick() {
        return this.loadDemandFePerTick;
    }

    /** Returns the supply in FE per tick last shown by the network, synced on the client. */
    public int loadSupplyFePerTick() {
        return this.loadSupplyFePerTick;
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
     * Gives the hover box the name, state, load, optional line loss, fuel time for a fuel
     * generator and stored energy. The clocks and energy come from the last sync.
     *
     * @implSpec Calls hoverStateLine once and hoverFuelTimeText for a fuel generator.
     *     The overload and the tripped line use the fault colour.
     * @param lines    takes each line in order
     * @param gameTime the client level's game time, for the fuel time of a burning generator
     */
    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime) {
        lines.accept(getBlockState().getBlock().getName());
        lines.accept(hoverStateLine(gameTime));
        lines.accept(Component.translatable(LOAD_KEY, this.loadDemandFePerTick,
                this.loadSupplyFePerTick).withColor(DETAIL_COLOUR));
        if (this.lineLossPercent > 0) {
            lines.accept(Component.translatable(LINE_LOSS_KEY, this.lineLossPercent)
                    .withColor(DETAIL_COLOUR));
        }
        if (!isCreative()) {
            lines.accept(Component.translatable(FUEL_KEY,
                    hoverFuelTimeText(this.fuelDisplay.fuelTicksLeft(gameTime)))
                    .withColor(DETAIL_COLOUR));
        }
        lines.accept(Component.translatable(ENERGY_KEY, this.syncedEnergy)
                .withColor(DETAIL_COLOUR));
    }

    /**
     * Returns the state line at the hover box's display time.
     *
     * @implSpec Uses the F1.11 priority of off, overload, burning and idle.
     */
    protected Component hoverStateLine(long gameTime) {
        String state = stateKey(this.switchedOff, this.tripped, isBurning());
        MutableComponent line = Component.translatable(state);
        return OVERLOAD_KEY.equals(state) ? line.withColor(FAULT_COLOUR) : line;
    }

    /**
     * Formats the remaining fuel time for the hover box.
     *
     * @implSpec Uses the Basic Generator's minutes and seconds for any duration.
     */
    protected String hoverFuelTimeText(long ticks) {
        return fuelTimeText(ticks);
    }

    /**
     * Returns the number of saves and updates read by this instance.
     *
     * @implSpec Advances once per loadData call, including a client update.
     */
    protected final int syncsRead() {
        return this.syncsRead;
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
        if (isCreative() || !this.fuelDisplay.isCounting()) {
            return this.syncsRead;
        }
        return this.fuelDisplay.countdownKey(gameTime);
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
        return GeneratorFuelDisplay.fuelTimeText(ticks);
    }

    /** Returns true for the Creative Generator or while the synced fuel burns. */
    private boolean isBurning() {
        return isCreative() || this.syncedBurning;
    }

    private boolean isCreative() {
        return getBlockState().getBlock() == BlockInit.CREATIVE_GENERATOR.get();
    }

    /**
     * Requests a single update on the next server tick.
     *
     * @implSpec Coalesces changes until the next display sync.
     */
    protected final void markShown() {
        this.shownValuesChanged = true;
    }

    /**
     * Returns the FE value to compare and send for the display.
     *
     * @implSpec Reads the live buffer at the sync check.
     */
    protected int shownEnergyFe() {
        return buffer().getEnergy();
    }

    /**
     * Returns whether the energy change needs a display update.
     *
     * @implSpec Uses EnergySync for a positive capacity. A zero-capacity buffer never changes.
     */
    protected boolean energySyncDue(int syncedFe, int storedFe, int capacityFe,
            long ticksSinceSync) {
        return capacityFe > 0 && EnergySync.isDue(syncedFe, storedFe, capacityFe,
                ticksSinceSync >= EnergySync.INTERVAL_TICKS);
    }

    /**
     * Sends one update when a flag, either clock or the load changes, or energy is due.
     * Samples the shown energy once so the comparison and the packet agree.
     */
    private void syncShownState(Level level, BlockPos pos) {
        int stored = shownEnergyFe();
        long gameTime = level.getGameTime();
        boolean energyDue = energySyncDue(this.syncedEnergy, stored,
                buffer().getCapacity(), gameTime - this.lastEnergySyncTime);
        boolean fuelDue = !isCreative() && this.fuelDisplay.refresh(
                fuelTicks(level.fuelValues()), this.burnTicksLeft, this.litItemBurnTicks,
                this.burning && !this.waiting, gameTime);
        if (!energyDue && !fuelDue && this.burning == this.syncedBurning
                && !this.shownValuesChanged) {
            return;
        }
        this.syncedEnergy = stored;
        this.syncedBurning = this.burning;
        this.shownValuesChanged = false;
        this.lastEnergySyncTime = gameTime;
        sendUpdate(level, pos);
    }

    private void sendUpdate(Level level, BlockPos pos) {
        BlockState state = getBlockState();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        this.blockUpdatesSent++;
    }

    /**
     * Marks the chunk for saving without a comparator update.
     *
     * @implSpec Only marks the owning level, if attached. Does not request a sync.
     */
    protected final void markForSave() {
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
        if (this.level != null && this.level.isClientSide()) {
            MachineDyeCache.client().remove(this.worldPosition);
        }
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
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int pContainerId, Inventory pInventory) {
        return new GeneratorMenu(pContainerId, pInventory, this, dataAccess);
    }

    @Override
    public int getContainerSize() {
        return this.fuel.size();
    }

    @Override
    public boolean isEmpty() {
        for (int slot = 0; slot < this.fuel.size(); slot++) {
            if (!this.fuel.get(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int pSlot) {
        return this.fuel.get(pSlot);
    }

    @Override
    public ItemStack removeItem(int pSlot, int pAmount) {
        return ContainerHelper.removeItem(this.fuel, pSlot, pAmount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int pSlot) {
        return ContainerHelper.takeItem(this.fuel, pSlot);
    }

    @Override
    public void setItem(int pSlot, ItemStack pStack) {
        this.fuel.set(pSlot, pStack);
    }

    /**
     * Writes a fuel slot for NeoForge transfers, including snapshots and rollbacks. NeoForge's
     * inherited setter writes to the empty pick-block list. Only NeoForge declares this overload,
     * so common code cannot mark it {@code @Override}.
     *
     * @implSpec Calls {@link #setItem(int, ItemStack)} and leaves {@code setChanged()} to the
     *     wrapper at commit when a transaction is open.
     * @param slot index in this generator's fuel inventory
     * @param stack new contents
     * @param insideTransaction whether the caller defers notification until commit
     * @throws IndexOutOfBoundsException if the slot is outside the fuel inventory
     */
    public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
        setItem(slot, stack);
        if (!insideTransaction) {
            setChanged();
        }
    }

    @Override
    public final Container getContainer() {
        return this;
    }

    /** Returns the same slots on every face. Callers must leave the shared array unchanged. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return this.fuelSlots;
    }

    /** Accepts furnace fuel only in a generator that burns it. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return this.level != null && !isCreative() && this.level.fuelValues().isFuel(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    /** Keeps fuel in the generator. A pipe can take the bucket as soon as the lava lights. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return this.level != null && !this.level.fuelValues().isFuel(stack);
    }

    /** Returns true while the generator stands and the player is in the vanilla reach of it. */
    @Override
    public boolean stillValid(Player pPlayer) {
        return Container.stillValidBlockEntity(this, pPlayer);
    }

    @Override
    public void clearContent() {
        this.fuel.clear();
    }

    private void tickCreativeGenerator() {
        if (!this.switchedOff) {
            generate(CREATIVE_ENERGY_INSERT_AMOUNT);
        }
    }

    /**
     * Returns the shared origin of the server edge sounds and the client loop.
     *
     * @implSpec Uses the centre of the generator block.
     */
    protected Vec3 soundPos() {
        return Vec3.atCenterOf(this.worldPosition);
    }

    /**
     * Burns the elapsed fuel, mirrors an edge to the lit property when present, and makes the
     * sound and the smoke.
     *
     * @param elapsedTicks the game time since the last tick; 1 in normal play
     */
    private void tickFuelGenerator(Level level, BlockPos pos, BlockState state,
            long elapsedTicks) {
        boolean hasLit = state.hasProperty(GeneratorBlock.LIT);
        boolean burnedBefore = hasLit ? state.getValue(GeneratorBlock.LIT) : this.burning;
        if (burnTick(level, elapsedTicks, burnedBefore)) {
            if (hasLit) {
                showBurning(level, pos, state);
            } else {
                markForSave();
            }
            this.sounds.playEdge(level, soundPos(), burnedBefore, this.burning);
        }
        if (this.burning && this.rules.vanillaSmoke() && level instanceof ServerLevel server) {
            puffSmoke(server, pos);
        }
    }

    private void showBurning(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(GeneratorBlock.LIT, this.burning), Block.UPDATE_ALL);
        this.blockUpdatesSent++;
    }

    /**
     * Burns the elapsed fuel and tells the network when the supply changed: on a burning edge, and
     * when the generator gets fuel or loses it ({@link #hasFuel()}). A tripped or switched-off
     * generator burns nothing, so fuel put in or taken out makes no burning edge, but it changes
     * the supply that the overload rule counts.
     *
     * @return true on a burning edge
     */
    private boolean burnTick(Level level, long elapsedTicks, boolean burnedBefore) {
        this.burning = burn(level.fuelValues(), elapsedTicks, burnedBefore);
        boolean edge = burnedBefore != this.burning;
        boolean fuelled = hasFuel();
        if (edge || fuelled != this.fuelledAtLastTick) {
            this.fuelledAtLastTick = fuelled;
            tellSupplyChanged();
        }
        return edge;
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
     * Burns the ticks spent away without energy, then the present tick with energy. The saved
     * edge covers the gap between two fuel items when the first one's counter just reached zero.
     *
     * @param elapsedTicks the game time since the last tick
     * @param lit whether fuel burned at the last tick, including a saved last-item edge
     * @return true when fuel burned at the present tick
     */
    private boolean burn(FuelValues fuelValues, long elapsedTicks, boolean lit) {
        if (this.switchedOff || this.tripped) {
            return false;
        }
        // A line replays the time away tick by tick, so nothing is left to catch up with.
        if ((lit || this.burnTicksLeft > 0) && !PowerHooks.awaitsVerdict(this.level)) {
            burnWhileAway(fuelValues, elapsedTicks - ONE_TICK);
        }
        if (this.burnTicksLeft == 0 && !lightNextItem(fuelValues)) {
            return false;
        }
        int left = FuelBurn.burnTicksLeftAfter(this.burnTicksLeft, ONE_TICK);
        generate(FuelBurn.energyFor(this.burnTicksLeft - left,
                this.rules.outputFePerTick().getAsInt()));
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

    /** Returns the burn ticks of the lit item and of all fuel in the slots. */
    private long fuelTicks(FuelValues fuelValues) {
        long ticks = this.burnTicksLeft;
        for (int slot = 0; slot < this.fuel.size(); slot++) {
            ItemStack stack = this.fuel.get(slot);
            if (!stack.isEmpty()) {
                ticks += (long) this.rules.burnTicks(fuelValues, stack) * stack.getCount();
            }
        }
        return ticks;
    }

    /**
     * Lights one item from the first slot with fuel for its scaled furnace duration. When the
     * slot empties, it holds the item's remainder, as a furnace's does (a lava bucket leaves its
     * bucket).
     *
     * @return true when an item was lit; false when the slot holds no fuel
     */
    // Common code cannot call NeoForge's stack-aware crafting remainder extension.
    @SuppressWarnings("deprecation")
    private boolean lightNextItem(FuelValues fuelValues) {
        int slot = firstFuelSlot(fuelValues);
        if (slot < 0) {
            return false;
        }
        ItemStack fuelStack = this.fuel.get(slot);
        int burnTicks = this.rules.burnTicks(fuelValues, fuelStack);
        if (burnTicks <= 0) {
            return false;
        }
        Item fuelItem = fuelStack.getItem();
        fuelStack.shrink(1);
        if (fuelStack.isEmpty()) {
            ItemStackTemplate remainder = fuelItem.getCraftingRemainder();
            this.fuel.set(slot, remainder == null ? ItemStack.EMPTY : remainder.create());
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
        EnergyStorage storage = buffer();
        int stored = storage.getEnergy();
        int after = (int) Math.min(storage.getCapacity(), stored + amount);
        storage.setEnergy(after);
        this.keptForNetworkFe =
                (int) Math.min(Integer.MAX_VALUE, (long) this.keptForNetworkFe + (after - stored));
    }

    /**
     * Returns the energy that blocks on no network may take now, in FE: what the network left at
     * its last feed ({@link #leaveForOutside}), less what they took since; 0 while tripped and
     * while the generator waits. It is the stored energy above {@link #keptForNetworkFe}, so an
     * amount that a loader puts back (a simulated extract) comes back to the share too.
     */
    private int outsideShareFe() {
        return this.tripped || !mayTick()
                ? 0
                : Math.max(0, buffer().getEnergy() - this.keptForNetworkFe);
    }

    /** One position outside the generator and the face of that block towards the generator. */
    private record OutsideNeighbour(BlockPos pos, Direction face) {
        boolean acceptsOutsidePower(Level level) {
            if (level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                    SectionPos.blockToSectionCoord(pos.getZ())) == null) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            return !state.isAir() && !PowerHooks.connects(level, pos, state);
        }
    }

    /**
     * Supplies the outside positions and their faces towards this generator, in push order.
     *
     * @implSpec Called once on the first server tick. The base visits all six adjacent blocks.
     */
    protected void forEachOutsideNeighbour(BiConsumer<BlockPos, Direction> sink) {
        for (Direction side : DIRECTIONS) {
            sink.accept(this.worldPosition.relative(side), side.getOpposite());
        }
    }

    /**
     * Requests a fresh check of the cached positions at the next tick.
     *
     * @implSpec Invalidates only the target list. The footprint stays fixed.
     */
    public void outsideNeighbourChanged() {
        this.nextOutsideRefresh = Long.MIN_VALUE;
    }

    /** Returns whether the last outside scan selected this position for energy pushes. */
    public final boolean hasOutsideTarget(BlockPos pos) {
        for (int i = 0; i < this.outsideTargets.size(); i++) {
            if (this.outsideTargets.get(i).pos().equals(pos)) {
                return true;
            }
        }
        return false;
    }

    private void refreshOutsideTargets(Level level) {
        long gameTime = level.getGameTime();
        if (!this.neighboursKnown) {
            forEachOutsideNeighbour((pos, face) ->
                    this.neighbours.add(new OutsideNeighbour(pos.immutable(), face)));
            this.neighboursKnown = true;
        } else if (gameTime < this.nextOutsideRefresh) {
            return;
        }
        this.nextOutsideRefresh = gameTime + OUTSIDE_REFRESH_TICKS;
        this.outsideTargets.clear();
        for (int i = 0; i < this.neighbours.size(); i++) {
            OutsideNeighbour neighbour = this.neighbours.get(i);
            if (neighbour.acceptsOutsidePower(level)) {
                this.outsideTargets.add(neighbour);
            }
        }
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
        refreshOutsideTargets(level);
        int left = outsideShareFe();
        for (int i = 0; i < this.outsideTargets.size() && left > 0; i++) {
            OutsideNeighbour target = this.outsideTargets.get(i);
            // A chunk can unload or a cable become a network block between scans.
            if (!target.acceptsOutsidePower(level)) {
                continue;
            }
            int accepted = Math.clamp(Services.PLATFORM.insertEnergy(level, target.pos(),
                    target.face(), left, false), 0, left);
            if (accepted > 0) {
                EnergyStorage storage = buffer();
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
