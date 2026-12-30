package net.dumbcode.projectnublar.machine;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.platform.fluid.BalmFluidTankProvider;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.rule.AddedSave;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.machine.rule.DyeUse;
import net.dumbcode.projectnublar.machine.rule.LabSpeed;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.MachineProgress;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.machine.rule.RunCost;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.power.api.PowerLine;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The block entity of a framework machine's master cell: the one block entity that holds the
 * machine's state. A machine package subclasses it, keeps its own data through
 * {@link #saveMachine} and {@link #loadMachine}, and makes its menu in {@link #createMenu}.
 * <p>
 * The inventory has one slot per entry of the definition's layout. The save holds the slot count,
 * so a save made with another layout loads, fits the layout ({@code MachineLayout.fit}) and logs
 * one warning. Items from slots that no longer exist drop after the first part cell check.
 * If the master is removed first, they drop with the contents of the remaining slots.
 * <p>
 * <b>Outside access.</b> A hopper, a pipe or a cable of another mod reaches the machine at any of
 * its cells: at the master directly, at a part cell through {@link MachinePartBlockEntity}, which
 * hands out this block entity's objects. Balm offers them to each loader's item, fluid and energy
 * lookups. The item rules come from the layout ({@link SlotEntry}): a slot takes an item from
 * outside only when its entry has {@code outsideInsert} and its {@code accepts} test passes, and
 * gives one out only when it has {@code outsideExtract}; both only on the faces of its
 * {@code sideMask}. The faces are world faces, the same for every facing of the machine. The
 * energy buffer ({@link #getEnergyStorage}) takes energy from outside and gives none out. The
 * tank is the subclass's ({@link #machineTank}). An unfinished machine ({@link #isAssembled}
 * false) takes nothing from outside: {@link #canPlaceItem}, which every item insert asks, refuses
 * every item, and the buffer and the tank that outside code gets ({@link #getFluidTank}) take no
 * energy and no fluid. What its rules let out still goes out.
 * <p>
 * <b>Work loop.</b> The machine's jobs are its {@link MachineTask}s ({@link #createTasks}). The
 * server ticks the master ({@link #serverTick}): it checks the rules (each task's
 * {@code canRun}, then {@link #findIssues}) only after a slot change, a tier change, a change of
 * the placed parts, a power event ({@link #markRulesDirty}) or a data reload, and it returns at
 * once when nothing is dirty, the machine is idle or dark, no edge is pending and the machine asks
 * for no tick of its own ({@link #needsTick}), so an idle machine costs a few field accesses per
 * tick. Only a finished machine runs a task: an unfinished
 * one does no work. While a task runs, each tick takes
 * {@link #powerDraw} from the buffer and advances every running task by one tick; a tick that the
 * buffer cannot pay advances nothing. The machine starts to work at its first paid tick and stops
 * when no task can run, or when it has had {@link #POWER_STALL_GRACE_TICKS} unpaid ticks in a
 * row; then it sets {@code NO_POWER}, and the runs keep their progress. So a supply below the
 * draw slows the work and flips nothing. A machine also runs at most
 * {@code power.unpowered_run_ticks} (5 s) on its own charge: it counts its paid ticks of a draw
 * above 0 with no energy coming in, and when the count reaches the limit it stops and sets
 * {@code NO_POWER}. The full-buffer exception applies only off a dark line. Energy that
 * comes in sets the count to 0. The work loop sees it as a rise of the stored energy since its
 * last tick, so a fill that a loader takes back (a simulated fill) does not count. The count is
 * saved. At its first tick after it is made or loaded, the master also checks that every part
 * cell stands, so a cell removed while the master's chunk was not loaded removes the machine by
 * the break rule.
 * <p>
 * <b>Power network.</b> The master is a consumer of each power network that touches one of its
 * cells ({@link PowerConsumer}): its rated draw is {@link #powerDraw} at its last tick, and a
 * change of it tells the networks ({@link PowerHooks#demandChanged}); the network fills the buffer
 * through its own storage, so an unfinished machine takes nothing. On a dark line idle ticks
 * count toward the same limit. A rise from an outside cable lets the machine use its charge
 * as it would with no line.
 * <p>
 * <b>Time away.</b> The machine remembers the last tick that it did ({@link AwayMember}), so that
 * its line can give it the work of the ticks that it missed. A machine that waits for its line
 * does nothing in {@link #serverTick}: it pays nothing, its runs and its counts stand, and it
 * keeps its flags. Only a chunk load brings a saved clock, because it reads the save before the
 * block entity has a level. A save that is read in a level (a structure, a hand-over, a command)
 * brings none, so a copied machine owes no time.
 * <p>
 * <b>Sync.</b> A client sees the machine in two ways. The master's block state holds
 * {@link MachineBlock#ANIMATED}: true while the machine is unfinished, while it works, for
 * {@link #ACTIVE_LOOK_TICKS} after it goes dark or its work stops, and while its
 * screen is open or its door still swings shut ({@link #screenAnimated}). A machine with screens
 * also draws through a power flip and while a powered job holds progress. The block entity
 * renderer draws it then, and the block model at all other times. While the block model draws
 * it, the master's block state also holds {@link MachineBlock#POWERED}, the powered flag,
 * so the block model shows the lit look with power and the unlit look without. The update tag
 * ({@link #writeSync}) holds the flags ({@link #FLAG_ACTIVE}, {@link #FLAG_POWERED}), the issue
 * mask, the dye colours, the power flip time, the upgrade tiers, one {@link RunClock} per task
 * and the screen flag with the game time and door angle of its last flip. It holds no save data.
 * The server sends it when work starts or stops, a run ends or changes its run time, a clock runs
 * {@link #CLOCK_LEAD_LIMIT_TICKS} ahead of the counted progress, the power flag, a colour,
 * an issue, a tier or the screen flag changes, or a slot that shows in the world
 * ({@link #slotShowsInWorld}) changes. The changes of {@link #SYNC_DELAY_TICKS} ticks go out
 * as one block update ({@link #markSyncDirty}).
 * The client works out the progress from the clock and its game time ({@link #progressFraction}).
 * An open menu gets the values that its screen shows through {@link #menuData}. The server
 * decides every edge from the values it reads, never from a count of change callbacks.
 * <p>
 * <b>Upgrades.</b> Each {@link UpgradeSlot} of the definition holds one upgrade item, which a
 * player puts in through its menu slot or with a use on the machine ({@link #installUpgrade}).
 * Both paths end in {@link #setChanged}, which updates the slot's tier ({@link #tier}) and calls
 * {@link #onUpgradeChanged} when the tier changes. Upgrade slots are numbered by their index in
 * {@code definition().upgrades()}, never by their layout slot. A use with any other stack can go
 * to the machine's own hook ({@link #useHeldItem}) before it opens the menu.
 * <p>
 * <b>Fault feedback and sounds.</b> They hang on the edges above, never on a steady tick. On
 * the server, the edge to {@code NO_POWER} makes the machine dark ({@link #isDark}) and sends
 * {@link #POWER_LOSS_PUFFS} smoke puffs, one every {@link #PUFF_INTERVAL_TICKS} ticks
 * ({@link #puffSmoke}). The edge back, when the machine works again, puffs once. Machines with
 * screens play {@code powerDown} on every powered flag fall. Other machines play it on entering
 * {@code NO_POWER}. The work edge plays the {@code start} sound, and each run that ends with a
 * result plays {@link #finishedSound}. A run that calls {@code MachineTask.endWithoutResult}
 * plays nothing. The save keeps the work state and {@code NO_POWER}, so a load replays none of
 * these edges. Each of these sounds goes through {@link #playStateSound}; an added part or
 * upgrade is heard through {@link #playPlaceSound}. On the client, the loop sound
 * starts from the synced {@code ACTIVE} through the client sync listener
 * ({@link #setClientSyncListener}), so this common class names no client class.
 * <p>
 * <b>Screen open.</b> On the server the machine counts the players whose menu of it is open
 * ({@link MachineMenu} reports each open and each removal). The screen flag ({@link #screenOpen})
 * is true while the count is above 0. At each flip the machine keeps the game time and the door
 * angle then ({@link DoorSwing}) and sends one sync at its next tick, not
 * {@link #SYNC_DELAY_TICKS} later; nothing goes out while the flag stays the same. Every client
 * gets the door angle from these three values and its game time, so all show the same angle at the
 * same tick. The values are not saved: a loaded machine has a closed screen.
 * A machine with no door shows nothing of the flag but its {@code ANIMATED} look.
 * <p>
 * <b>Hover box.</b> On the client, the machine gives its hover box lines
 * ({@link #addHoverLines}) from the synced fields only: name, state and installed upgrades.
 * <p>
 * Game-thread only, as every block entity.
 */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity
        implements GeoBlockEntity, WorldlyContainer, BalmContainerProvider,
        BalmEnergyStorageProvider, BalmFluidTankProvider, HoverInfoProvider, PowerConsumer,
        AwayMember, InstantFinish {
    /** The flag bit of a machine that works ({@link #isActive}). */
    public static final int FLAG_ACTIVE = 1;
    /** The flag bit of a machine that shows power ({@link #isPowered}). */
    public static final int FLAG_POWERED = 2;
    /**
     * The unpaid ticks in a row after which a working machine stops for lack of power and sets
     * {@code NO_POWER}. Until then it keeps working: its flags and its look stay as they are,
     * and only the paid ticks add progress; its clocks get a new edge only per
     * {@link #CLOCK_LEAD_LIMIT_TICKS} of lead. So a supply below the draw, which pays some ticks
     * and not others, slows the work but sends no edge on each tick. A technical default: one
     * second.
     */
    public static final int POWER_STALL_GRACE_TICKS = 20;
    /** The most ticks between a sync-worthy change and the block update that sends it. */
    public static final int SYNC_DELAY_TICKS = 2;
    /**
     * The most ticks by which a running task's synced clock may run ahead of its counted
     * progress before the server sends a new clock at the counted progress. Under a supply
     * below the draw, or in a stall within its grace, only the paid ticks add progress while the
     * clock counts every tick, so the hover box and the status panel would run ahead of the
     * menu's bar; with this limit they run ahead by at most a quarter second and step back by at
     * most that much. It syncs once per limit of lead, so only while paid progress lags, never
     * on each tick. A technical default: a quarter second.
     */
    public static final int CLOCK_LEAD_LIMIT_TICKS = 5;
    /**
     * The language key of a machine's progress text, "Working NN %"; its argument is a percent.
     * The hover box and the machine screen share it.
     */
    public static final String WORKING_KEY = "gui.projectnublar.machine.working";
    /** The language key of the hover box state of a machine with no fault and no run, "Idle". */
    public static final String IDLE_KEY = "gui.projectnublar.machine.idle";
    /**
     * The language key of a hover box upgrade line, "%s: tier %s": the kind's name
     * ({@link UpgradeKind#translationKey}) and the tier.
     */
    public static final String UPGRADE_TIER_KEY = "gui.projectnublar.machine.upgrade_tier";
    /** The ticks that a machine keeps its renderer after work stops or it goes dark. */
    public static final int ACTIVE_LOOK_TICKS = 60;
    /** The smoke puffs of one power loss (backlog "Fault effect": 3 puffs over 20 ticks). */
    public static final int POWER_LOSS_PUFFS = 3;
    /** The ticks between two smoke puffs of one power loss. */
    public static final int PUFF_INTERVAL_TICKS = 10;

    /** The save key of the slot count, a frozen save contract. */
    static final String SLOT_COUNT_TAG = "slot_count";
    private static final String PARTS_TAG = "parts";
    /** Items that still need to drop if the chunk saves before the first tick. */
    private static final String LOST_ITEMS_TAG = "lost_items";
    private static final Codec<List<ItemStack>> LOST_ITEMS_CODEC = ItemStack.CODEC.listOf();
    /** The save key of the stored energy in FE, a frozen save contract. */
    private static final String ENERGY_TAG = "energy";
    /** The save key of the tasks' progress ticks, in task order, a frozen save contract. */
    private static final String PROGRESS_TAG = "task_progress";
    /** The duration for each tick count and the exact work at the time of the save. */
    private static final String TASK_RUN_TICKS_TAG = "task_run_ticks";
    private static final String TASK_SHARE_TAG = "task_share";
    /** The save key of the work state ({@link #isActive}), so a load sends no start edge. */
    private static final String WORKING_TAG = "working";
    /** The save key of {@code NO_POWER}, so a load sends no power-loss edge. */
    private static final String NO_POWER_TAG = "no_power";
    /** A job waiting for its first paid tick can be unpowered before it raises NO_POWER. */
    private static final String POWERED_TAG = "powered";
    /**
     * The save key of the paid ticks on the machine's own charge ({@link #unfedTicks}), a frozen
     * save contract.
     */
    private static final String UNFED_TICKS_TAG = "unfed_ticks";
    private static final String POWER_LINE_TAG = "power_line";
    private static final String OUTSIDE_FED_TAG = "outside_fed";
    /** The save key of {@link #awayClock}; absent while the machine has no clock. */
    private static final String AWAY_CLOCK_TAG = "away_clock";
    /** The save key of {@link #energyAtLastTick}; absent while it is the stored energy. */
    private static final String ENERGY_AT_LAST_TICK_TAG = "energy_at_last_tick";
    /** The save key of {@link #networkFilled}; absent while it is false. */
    private static final String NETWORK_FILLED_TAG = "network_filled";
    /** The save key of {@link #unpaidTicks}; absent while it is 0. */
    private static final String UNPAID_TICKS_TAG = "unpaid_ticks";
    /** The update tag key of the sync data; a save never has it. */
    private static final String SYNC_TAG = "sync";
    /** The two colours in an update. Each machine owns its save keys. */
    private static final String DYE_TAG = "dye";
    /** The sync key of the flags. */
    private static final String FLAGS_TAG = "flags";
    /** The sync key of the issue mask. */
    private static final String ISSUES_TAG = "issues";
    /** The sync key of the upgrade tiers, in the order of the definition's upgrade slots. */
    private static final String TIERS_TAG = "tiers";
    /** The sync key of the task clocks, in task order. */
    private static final String CLOCKS_TAG = "clocks";
    /** The sync key of the screen flag ({@link #screenOpen}). */
    private static final String SCREEN_OPEN_TAG = "screen_open";
    /** The sync key of the game time of the screen flag's last flip. */
    private static final String SCREEN_FLIP_TIME_TAG = "screen_flip_time";
    /** The sync key of {@link #settlements}. */
    private static final String SETTLEMENTS_TAG = "settlements";
    /** The sync key of {@link #standingTasks}; absent while it is 0. */
    private static final String STANDING_TASKS_TAG = "standing_tasks";
    /** The sync key of the powered flag's last flip. */
    private static final String POWER_FLIP_TIME_TAG = "power_flip_time";
    /**
     * The power flip time of a machine that has seen no power edge: a new machine, a loaded one
     * and an update tag with no flip time. Game time zero is a valid edge.
     */
    public static final long NO_POWER_FLIP = -1L;
    /** The sync key of the door angle at the screen flag's last flip. */
    private static final String DOOR_ANGLE_AT_FLIP_TAG = "door_angle_at_flip";
    /** The save form of a machine with no task progress. */
    private static final int[] NO_PROGRESS = new int[0];
    private static final long[] NO_SHARES = new long[0];
    /** The sync form of a machine with no upgrade tiers. */
    private static final int[] NO_TIERS = new int[0];
    /** The issue mask bit of {@code NO_POWER}, which the base sets and clears itself. */
    private static final int NO_POWER_BIT = 1 << MachineIssue.NO_POWER.bit();
    /** A saved slot index is an unsigned byte, so a save holds at most this many slots. */
    private static final int MAX_SAVED_SLOTS = 256;
    /** The number of block faces; {@code Direction.get3DDataValue()} counts them from 0. */
    private static final int FACES = 6;
    /** The game time of no pending sync. */
    private static final long NO_SYNC_DUE = Long.MAX_VALUE;
    /** The game time of the last work of a machine that has not worked since it loaded. */
    private static final long NEVER_WORKED = Long.MIN_VALUE;
    /** A new machine's initial charge does not count as a feed. */
    private static final int NO_ENERGY_READING = Integer.MAX_VALUE;
    /**
     * The flags of an {@code ANIMATED} or {@code POWERED} change: tell clients only. Neighbours
     * and shapes do not depend on the look.
     */
    private static final int ANIMATED_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** The volume of a state sound: vanilla's neutral 1. */
    private static final float STATE_SOUND_VOLUME = 1.0F;
    /** The pitch of a state sound: vanilla's neutral 1. */
    private static final float STATE_SOUND_PITCH = 1.0F;
    /** The percent of a whole run, for the "Working NN %" line. */
    private static final int FULL_PERCENT = 100;
    /** The bits of a hover lines key that hold the shown percent, 0 to 100. */
    private static final int PERCENT_BITS = 7;

    /**
     * What the client does after each sync ({@link #setClientSyncListener}); nothing until the
     * client set-up sets it. Set and read on the client thread only.
     */
    private static Consumer<MachineBlockEntity> clientSyncListener = machine -> {
    };

    private final MachineDefinition definition;
    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    private final ContainerData menuData = new MenuData();
    private final MachineEnergyStorage energy;
    /** The slots open to outside code on each face, by {@code Direction.get3DDataValue()}. */
    private final int[][] slotsByFace;
    /** The tier of each upgrade slot: on the server, from its item; on the client, synced. */
    private final int[] tiers;
    /** The clock of each task: on the server, the one to sync; on the client, the synced one. */
    private final RunClock[] clocks;
    /** The stacks of the slots that show in the world, as the last sync had them. */
    private final ItemStack[] shownStacks;
    /** The fault smoke puffs still to come; server only. */
    private final FaultSmoke faultSmoke = new FaultSmoke();
    /** The tank that outside code gets ({@link #getFluidTank}); null until the first call. */
    private @Nullable FluidTank outsideTank;
    private NonNullList<ItemStack> items;
    /** The machine's added keys, including keys that only a newer build knows. */
    private CompoundTag added = new CompoundTag();
    private List<ItemStack> lostStacks = List.of();
    /** Stack components can need the load registries on a save before the level is set. */
    private DynamicOps<Tag> loadOps = NbtOps.INSTANCE;
    /** The tasks, made at the first {@link #tasks()} call; null until then. */
    private @Nullable List<MachineTask> tasks;
    /** True when the rules must be checked at the next tick; a new or loaded machine checks. */
    private boolean rulesDirty = true;
    /** True while no wait has looked at the rules since the last change ({@code showWait}). */
    private boolean shownRulesDirty = true;
    /**
     * The count of data loads and rule reloads ({@link #countRuleLoads}) at the last rules check;
     * a new count, after a {@code /reload} or a change of the server config file, makes the rules
     * dirty once.
     */
    private int ruleLoads = countRuleLoads();
    /**
     * True once the work loop has found every part cell in place since the block entity was
     * made or loaded ({@code MachineBlock.checkPartCells}).
     */
    private boolean cellsChecked;
    private final BlockPos handoverPos;
    private boolean handoverChecked;
    /** The last report for the new location. Even NONE differs from no report. */
    private @Nullable PowerLine lineBeforeHandover;
    /** The tasks whose last {@code canRun} check said yes. */
    private int runningTasks;
    /**
     * True from a paid tick until no task can run or {@link #POWER_STALL_GRACE_TICKS} unpaid ticks
     * in a row.
     */
    private boolean working;
    /** The unpaid ticks in a row of a machine with a task to run, at most the grace. */
    private int unpaidTicks;
    /** Paid ticks on stored energy, plus idle ticks on a dark line. Saved only on the server. */
    private int unfedTicks;
    private PowerLine powerLine = PowerLine.NONE;
    private boolean outsideFed;
    /** Only a fill through PowerConsumer identifies a rise as power from a Nublar line. */
    private boolean networkFilled;
    /**
     * The stored energy that the work loop left at its last tick, so that the next tick sees
     * energy that came in as a rise.
     */
    private int energyAtLastTick = NO_ENERGY_READING;
    /**
     * The draw that the power networks count for this machine: {@link #powerDraw} at its last
     * tick that paid or checked the power; 0 before its first tick.
     */
    private int ratedDraw;
    private int issueMask;
    private int flags;
    private MachineDye dye = MachineDye.NONE;
    private long powerFlipGameTime = NO_POWER_FLIP;
    /** A loaded machine has no turn-off left to show. */
    private long darkSinceGameTime = NO_POWER_FLIP;
    /** The game time at which the pending sync goes out; {@link #NO_SYNC_DUE} for none. */
    private long syncDueAt = NO_SYNC_DUE;
    /** The game time of the last tick that did work. */
    private long lastWorkGameTime = NEVER_WORKED;
    /** True when the next tick must check the edges: a sync, the look or the power flag. */
    private boolean edgesPending;
    private int syncsSent;
    private int edgeChecks;
    /** The update tags that this block entity has read; client only, for the hover box. */
    private int syncsRead;
    /** The players whose menu of this machine is open; server only, never saved. */
    private int screenViewers;
    /** The screen flag ({@link #screenOpen}); synced, never saved. */
    private boolean screenOpen;
    /** The game time of the last flip of {@link #screenOpen}; synced, never saved. */
    private long screenFlipGameTime;
    /** The door angle at the last flip, in degrees ({@link #doorAngleAtFlip}); synced. */
    private float doorAngleAtFlip = DoorSwing.CLOSED_ANGLE;
    /** The game time of the last tick that is done, or {@link #NO_CLOCK}. */
    private long awayClock = NO_CLOCK;
    /** As {@link #awayClock}, but only a tick, live or replayed, sets it; never saved. */
    private long lastDoneTick = NO_CLOCK;
    /** The game time of the last tick that the line allowed, or {@link #NO_CLOCK}; never saved. */
    private long allowedTick = NO_CLOCK;
    private boolean heldForTests;
    /** True from {@link #beginReplay} to {@link #endReplay}, both in one level tick. */
    private boolean replaying;
    /** What the machine held when its wait began; null for a machine that owes no time. */
    private @Nullable AwayCredit credit;
    /**
     * True from a replay to the next live tick. That tick checks the rules, because the slots have
     * their other items back. The next slice of the replay goes on with the rules of the last one.
     */
    private boolean checkAfterReplay;
    /** The replays that ended since the block entity was made; synced, never saved. */
    private int settlements;
    /** True from the first tick of a wait to the next live tick. */
    private boolean waitShown;
    /**
     * A bit for each task whose run stands because the machine waits, so that the hover box still
     * says that it works; 0 outside a wait. Synced, never saved.
     */
    private int standingTasks;

    /**
     * Makes the block entity with empty slots, one per layout entry.
     *
     * @param type       the machine's block entity type
     * @param pos        the master cell
     * @param state      the master's block state
     * @param definition the machine's definition
     */
    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            MachineDefinition definition) {
        super(type, pos, state);
        this.definition = Objects.requireNonNull(definition, "definition");
        this.handoverPos = state.getBlock() instanceof MachineBlock machine
                ? machine.cellPos(this.worldPosition, state.getValue(MachineBlock.FACING),
                        definition.mirroredCell(0))
                : this.worldPosition;
        int slotCount = definition.layout().slots().size();
        this.items = NonNullList.withSize(slotCount, ItemStack.EMPTY);
        this.energy = new MachineEnergyStorage(definition.energyCapacityFe());
        this.slotsByFace = slotsByFace(definition.layout());
        this.tiers = new int[definition.upgrades().size()];
        this.clocks = new RunClock[definition.taskCount()];
        Arrays.fill(this.clocks, RunClock.STOPPED);
        this.shownStacks = new ItemStack[slotCount];
        Arrays.fill(this.shownStacks, ItemStack.EMPTY);
    }

    /** Returns the machine's definition. */
    public MachineDefinition definition() {
        return this.definition;
    }

    /** Returns the placed parts from the master's block state, one bit per part index. */
    public int partsMask() {
        return getBlockState().getValue(MachineBlock.PARTS);
    }

    /**
     * Returns true when every part of the definition is placed. Bits for parts that the
     * definition does not have do not count.
     */
    public boolean isAssembled() {
        return MachineAssembly.isComplete(partsMask(), this.definition.parts().size());
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    /** Takes the given slots, fitted to the layout. */
    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = this.definition.layout().fit(items, this::warnResized);
    }

    private enum HandoverCheck {
        PROBE,
        TAKE
    }

    // A save before the first tick already has the master's keys even if the part has its items.
    private @Nullable MachinePartBlockEntity handoverSource(
            ServerLevel server, HandoverCheck check) {
        if (!this.handoverPos.equals(this.worldPosition)) {
            var chunk = server.getChunkSource().getChunkNow(
                    SectionPos.blockToSectionCoord(this.handoverPos.getX()),
                    SectionPos.blockToSectionCoord(this.handoverPos.getZ()));
            if (chunk == null) {
                return null;
            }
            if (chunk.getBlockEntity(this.handoverPos) instanceof MachinePartBlockEntity part
                    && getBlockState().getBlock() instanceof MachineBlock machine
                    && machine.isPartOf(part.getBlockState(), this.handoverPos,
                            this.worldPosition)) {
                if (part.handover() != null) {
                    return part;
                }
            } else if (check == HandoverCheck.PROBE) {
                // A cable can ask between placements. The first tick must still check for gaps.
                return null;
            }
        }
        finishHandover();
        return null;
    }

    private void finishHandover() {
        this.handoverChecked = true;
        if (this.lineBeforeHandover != null) {
            applyPowerLine(this.lineBeforeHandover);
            this.lineBeforeHandover = null;
        }
    }

    boolean isHandoverPending() {
        if (!this.handoverChecked && this.level instanceof ServerLevel server) {
            handoverSource(server, HandoverCheck.PROBE);
            return !this.handoverChecked;
        }
        return false;
    }

    /** Returns false while the source chunk is missing. A successful transfer runs once. */
    boolean takeHandover() {
        if (this.handoverChecked || !(this.level instanceof ServerLevel server)) {
            return true;
        }
        MachinePartBlockEntity part = handoverSource(server, HandoverCheck.TAKE);
        if (part == null) {
            return this.handoverChecked;
        }
        try (var reporter = new ProblemReporter.ScopedCollector(problemPath(), Constants.LOG)) {
            loadWithComponents(TagValueInput.create(reporter, server.registryAccess(),
                    Objects.requireNonNull(part.handover())));
        }
        part.clearHandover();
        restoreParts(server);
        finishHandover();
        setChanged();
        markSyncDirty();
        return true;
    }

    private void restoreParts(ServerLevel server) {
        int parts = this.added.getIntOr(PARTS_TAG, partsMask());
        if (parts == partsMask() || parts < 1 || parts > this.definition.fullPartsMask()) {
            return;
        }
        BlockState state = getBlockState();
        BlockState restored = state.setValue(MachineBlock.PARTS, parts);
        if (server.getBlockState(this.worldPosition) == state) {
            server.setBlock(this.worldPosition, restored, Block.UPDATE_CLIENTS);
        } else {
            // During removal the world already holds the replacement. Only loot needs the mask.
            setBlockState(restored);
        }
    }

    @Override
    public boolean canOpen(Player player) {
        return !isHandoverPending() && super.canOpen(player);
    }

    /** Drops the slots as usual and any items still waiting for the first tick. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        takeHandover();
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            dropLostStacks(server);
        }
    }

    private void dropLostStacks(ServerLevel level) {
        if (this.lostStacks.isEmpty()) {
            return;
        }
        this.lostStacks.forEach(this::dropAtMachine);
        this.lostStacks = List.of();
        this.added.remove(LOST_ITEMS_TAG);
        level.blockEntityChanged(this.worldPosition);
    }

    private void dropAtMachine(ItemStack stack) {
        BlockPos pos = this.worldPosition;
        if (this.level != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    /**
     * Returns true when the machine is finished ({@link #isAssembled}) and the slot's layout
     * entry lets the item in ({@link SlotEntry#canInsert}): the role is not extract only and the
     * entry's {@code accepts} test passes. Hoppers and the loaders' item wrappers ask this for
     * every insert, directly or through {@link #canPlaceItemThroughFace}, so an unfinished
     * machine takes no item from outside. A player's slot asks the entry only
     * ({@link MachineSlot#mayPlace}); its menu opens on a finished machine only.
     *
     * @return false for a slot outside the layout
     */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        SlotEntry entry = entry(slot);
        return entry != null && isAssembled() && !isHandoverPending() && entry.canInsert(stack);
    }

    /**
     * Returns the slots that outside code may use on a world face: those whose entry has the face
     * in its {@code sideMask} and has {@code outsideInsert} or {@code outsideExtract}. The array
     * is shared; callers must not change it.
     */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return this.slotsByFace[side.get3DDataValue()];
    }

    /**
     * Returns true when outside code may put the item into the slot on this world face: the
     * entry has {@code outsideInsert}, the face is in its {@code sideMask} and
     * {@link #canPlaceItem} is true. A null side (a lookup with no face) skips only the face
     * test.
     */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        SlotEntry entry = entry(slot);
        return entry != null && entry.outsideInsert() && isOpenOn(entry, side)
                && canPlaceItem(slot, stack);
    }

    /**
     * Returns true when outside code may take the item out of the slot on this world face: the
     * entry has {@code outsideExtract} and the face is in its {@code sideMask}.
     */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        SlotEntry entry = entry(slot);
        return entry != null && entry.outsideExtract() && isOpenOn(entry, side);
    }

    /** Returns this block entity: its own slots, with the outside rules above. */
    @Override
    public final Container getContainer() {
        return this;
    }

    /**
     * Returns the buffer that outside cables can fill once the machine has its own data.
     * A dark line can leave room for a one-FE transfer even above the new capacity after
     * a speed cut. Outside code cannot drain the buffer. A fill marks the chunk for saving.
     */
    @Override
    public final EnergyStorage getEnergyStorage() {
        return this.energy;
    }

    /**
     * Returns the machine's tank ({@link #machineTank}) as outside code sees it: the same object
     * at each call. It takes no fluid before assembly and refuses transfers during a handover.
     * It is made at the first call because the subclass creates its tank after this constructor.
     *
     * @return the tank; null when the machine has none
     */
    @Override
    public final @Nullable FluidTank getFluidTank() {
        if (this.outsideTank == null) {
            FluidTank tank = machineTank();
            this.outsideTank = tank == null ? null : new OutsideTank(this, tank);
        }
        return this.outsideTank;
    }

    /**
     * Returns the machine's fluid tank, which outside code reaches through any cell of the
     * machine, through {@link #getFluidTank}. The subclass that has a tank returns the same object
     * at each call, saves it in {@link #saveMachine} and loads it in {@link #loadMachine}.
     *
     * @return the tank; null, the default, for a machine with no tank
     */
    protected @Nullable FluidTank machineTank() {
        return null;
    }

    private @Nullable SlotEntry entry(int slot) {
        List<SlotEntry> slots = this.definition.layout().slots();
        return slot >= 0 && slot < slots.size() ? slots.get(slot) : null;
    }

    private static boolean isOpenOn(SlotEntry entry, @Nullable Direction side) {
        return side == null || (entry.sideMask() & (1 << side.get3DDataValue())) != 0;
    }

    /**
     * Marks the block entity removed (its block broken or its chunk unloaded), refreshes the
     * loader's lookups at the part cells ({@code refreshPartLookups}) and tells the power networks
     * ({@code tellPowerNetworks}). On the client it also clears the colours at this position.
     */
    @Override
    public void setRemoved() {
        super.setRemoved();
        refreshPartLookups();
        tellPowerNetworks();
        if (this.level != null && this.level.isClientSide()) {
            MachineDyeCache.client().remove(this.worldPosition);
        }
    }

    /**
     * Marks the block entity in the level again (its block placed or its chunk loaded), refreshes
     * the loader's lookups at the part cells ({@code refreshPartLookups}) and tells the power
     * networks ({@code tellPowerNetworks}).
     */
    @Override
    public void clearRemoved() {
        super.clearRemoved();
        this.handoverChecked = false;
        this.cellsChecked = false;
        refreshPartLookups();
        tellPowerNetworks();
    }

    /**
     * On the server: notes the master cell and every part cell at the power networks
     * ({@link PowerHooks}). A conductor next to any cell has this master as its endpoint, and a
     * machine can stand across a chunk border, so the cells are noted too: the master may come or
     * go while a cell in the other chunk stays. The cell positions come from this block entity's
     * own state; it reads nothing from the world.
     */
    private void tellPowerNetworks() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        anyCell(pos -> {
            PowerHooks.memberChanged(serverLevel, pos);
            return false;
        });
    }

    /**
     * Tests the master and then its part positions until one matches. Reads no world blocks.
     *
     * @param test the check to make at each position
     * @return true if any cell matches
     */
    public final boolean anyCell(Predicate<BlockPos> test) {
        Objects.requireNonNull(test, "test");
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MachineBlock machine)) {
            return false;
        }
        if (test.test(this.worldPosition)) {
            return true;
        }
        Direction facing = state.getValue(MachineBlock.FACING);
        for (int cell = 1; cell < this.definition.cellCount(); cell++) {
            if (test.test(machine.cellPos(this.worldPosition, facing, cell))) {
                return true;
            }
        }
        return false;
    }

    /**
     * On the server: tells the loader that what each part cell offers may have changed
     * ({@code IPlatformHelper.invalidateCapabilities}). A part cell hands out this block entity's
     * objects, or the empty ones while this block entity is not loaded. A loader refreshes its
     * cached lookups on its own only where a block entity comes or goes, and a machine can stand
     * across a chunk border; without this, a cable at a part cell in the other chunk would keep
     * this block entity's objects after its chunk unloads, or the empty ones after it loads.
     * Vanilla calls {@code setRemoved} and {@code clearRemoved} on the server thread, with the
     * level set. It loads no chunk.
     */
    private void refreshPartLookups() {
        BlockState state = getBlockState();
        if (!(this.level instanceof ServerLevel serverLevel)
                || !(state.getBlock() instanceof MachineBlock machine)) {
            return;
        }
        Direction facing = state.getValue(MachineBlock.FACING);
        for (int cell = 1; cell < this.definition.cellCount(); cell++) {
            Services.PLATFORM.invalidateCapabilities(serverLevel,
                    machine.cellPos(this.worldPosition, facing, cell));
        }
    }

    /**
     * Makes the server menu of this machine, a {@link MachineMenu} of the machine's menu type.
     * The menu opens through a use on any cell of the finished machine.
     *
     * @param containerId the menu id
     * @param inventory   the inventory of the player who opens the menu
     * @return the menu
     */
    @Override
    protected abstract MachineMenu createMenu(int containerId, Inventory inventory);

    /**
     * Returns the values that an open menu sends to the client, at the {@code DATA_} indices of
     * {@link MachineMenu}: the issue mask, the flags, the energy buffer's fill in per-mille of
     * its capacity, then each task's progress in per-mille of its current run time. The server
     * menu reads the values now at each read; the client menu keeps what the server sends. The
     * count comes from the definition ({@code MachineMenu.dataSlotCount}).
     *
     * @return the menu data; game-thread only
     */
    public ContainerData menuData() {
        return this.menuData;
    }

    /**
     * Returns the master cells of the machines on this machine's network, in chain order, this
     * machine included, from {@link MachineNetworks#lookup()}. The menu shows one tab per linked
     * machine. Server only: on the client, and while the block entity has no level, the list is
     * empty.
     *
     * @return an unmodifiable list; empty when the machine is on no network
     */
    public List<BlockPos> linkedMachines() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return List.of();
        }
        return List.copyOf(MachineNetworks.lookup().machinesLinkedTo(serverLevel,
                this.worldPosition));
    }

    /**
     * Makes the machine's tasks, in the order that the save lists them. The base calls it once,
     * at the first {@link #tasks()} call and never from the constructor. That call can come while
     * the block entity loads, before {@link #loadMachine} has read the subclass's saved fields,
     * and on the client, where the status display and the hover box read the tasks' names. So a
     * task reads the machine's fields when it is asked ({@code canRun}, {@code runTimeTicks}),
     * never in its constructor, and making it must be safe on the client.
     *
     * @return the tasks, as many as the definition's {@code taskCount}; never null and with no
     *         null element
     */
    protected abstract List<MachineTask> createTasks();

    /**
     * Returns the machine's tasks, which {@link #createTasks} makes at the first call.
     *
     * @return an unmodifiable list, the same at each call
     * @throws IllegalStateException if {@link #createTasks} made another number of tasks than the
     *                               definition's {@code taskCount}
     */
    public List<MachineTask> tasks() {
        List<MachineTask> made = this.tasks;
        if (made == null) {
            made = checkTaskCount(this.definition, List.copyOf(createTasks()));
            this.tasks = made;
        }
        return made;
    }

    /**
     * Moves every running task to its last tick: the next tick that the machine has power for ends
     * the runs. A task whose rules wait for a check is asked first: after the end of a run it
     * counts as running until the next tick, and a skip then would go to a run that has not begun.
     * The rules stay dirty, so the next tick does its whole check. A machine that owes time gives
     * it up first: the run that ends is one of now.
     */
    @Override
    public int finishRunsNow() {
        if (this.level != null && this.awayClock != NO_CLOCK
                && this.awayClock < this.level.getGameTime()) {
            skipAway(this.level.getGameTime());
        }
        boolean askAgain = this.rulesDirty && isAssembled();
        int moved = 0;
        for (MachineTask task : tasks()) {
            if (askAgain) {
                task.checkRules();
            }
            if (task.skipToLastTick()) {
                moved++;
            }
        }
        if (moved > 0 && this.level != null) {
            // A machine with no power has no energy change that marks its chunk for saving.
            this.level.blockEntityChanged(this.worldPosition);
            markSyncDirty();
        }
        return moved;
    }

    /**
     * Returns the tasks that a machine made, after a check that their number is the definition's
     * {@code taskCount}, which sizes the clocks and the menu data.
     *
     * @param definition the machine's definition
     * @param made       the tasks that {@link #createTasks} made
     * @return {@code made}
     * @throws IllegalStateException that names the machine, if the numbers differ
     */
    static List<MachineTask> checkTaskCount(MachineDefinition definition,
            List<MachineTask> made) {
        if (made.size() != definition.taskCount()) {
            throw new IllegalStateException("Machine " + definition.name() + " made "
                    + made.size() + " tasks; its definition has " + definition.taskCount());
        }
        return made;
    }

    /**
     * Returns the issues that stop the machine now, other than {@code NO_POWER}: one bit
     * ({@code 1 << issue.bit()}) per {@link MachineIssue}. The work loop calls it once at each
     * rules check, after each task's {@code canRun}. It must not change the machine. The base
     * ignores a {@code NO_POWER} bit in the result and sets that bit itself.
     *
     * @return the issue bits
     */
    protected abstract int findIssues();

    /**
     * Returns the issues from the last rules check ({@link #findIssues}) and the power fault.
     * A dark line can raise {@code NO_POWER} at idle even with a full buffer. On the client
     * this is the last synced mask.
     *
     * @return one bit ({@code 1 << issue.bit()}) per {@link MachineIssue}
     */
    public int issueMask() {
        return this.issueMask;
    }

    /** Returns true when no task runs: at the last rules check, no task could run. */
    public boolean isIdle() {
        return this.runningTasks == 0;
    }

    /**
     * Returns true when the machine works: from its first paid tick while a task can run, until
     * no task can run or a power stall lasts {@link #POWER_STALL_GRACE_TICKS}. On the client, the
     * last synced flag. It changes only on those edges, also under a supply below the draw.
     */
    public boolean isActive() {
        return (this.flags & FLAG_ACTIVE) != 0;
    }

    /**
     * Returns the last powered flag. A working machine shows power. A finished machine without
     * {@code NO_POWER} also shows power on a live line or at idle with one base draw in its buffer.
     * On the client this is the last synced flag.
     */
    public boolean isPowered() {
        return (this.flags & FLAG_POWERED) != 0;
    }

    /**
     * Returns the server game time of the last powered flag change, or {@link #NO_POWER_FLIP}
     * before the first. It is not saved, so a loaded machine also holds {@link #NO_POWER_FLIP}. On
     * the client, the last synced value.
     */
    public long powerFlipGameTime() {
        return this.powerFlipGameTime;
    }

    /**
     * Returns true when the machine shows its dark model: its {@code NO_POWER} bit is set
     * ({@link #issueMask}). On the client, the last synced bit.
     */
    public boolean isDark() {
        return (this.issueMask & NO_POWER_BIT) != 0;
    }

    /**
     * Returns how many smoke puffs of a power loss are due by a game time: none before the loss,
     * one at the loss, then one more each {@link #PUFF_INTERVAL_TICKS}, at most
     * {@link #POWER_LOSS_PUFFS}; never fewer than {@code puffsDone}. The caller sends the
     * difference to {@code puffsDone} and keeps the result as its new count.
     *
     * @param gameTime    the game time now
     * @param powerLostAt the game time of the power loss
     * @param puffsDone   the puffs of this loss that have gone out
     * @return the puffs that have gone out once the due ones are sent
     */
    static int puffsDue(long gameTime, long powerLostAt, int puffsDone) {
        if (gameTime < powerLostAt) {
            return puffsDone;
        }
        long sinceLoss = (gameTime - powerLostAt) / PUFF_INTERVAL_TICKS + 1;
        return Math.max(puffsDone, (int) Math.min(POWER_LOSS_PUFFS, sinceLoss));
    }

    /**
     * Sends one fault smoke puff: one {@code sendParticles} of vanilla large smoke, centred over
     * the machine's footprint just above its top row (G11). The work loop calls it on the server
     * at each puff that {@link #puffsDue} gives, and once when the power is back. A subclass may
     * add to it and call {@code super}.
     *
     * @param level the machine's level
     */
    protected void puffSmoke(ServerLevel level) {
        BlockState state = getBlockState();
        if (state.getBlock() instanceof MachineBlock machine) {
            FaultSmoke.send(level, machine, this.worldPosition,
                    state.getValue(MachineBlock.FACING));
        }
    }

    /**
     * Returns the sound for a task that produced a result.
     * Defaults to the machine's finished sound.
     *
     * @param taskIndex index in {@link #createTasks} of the task that finished
     * @return the completion sound, or null for silence
     */
    protected @Nullable Supplier<SoundEvent> finishedSound(int taskIndex) {
        return this.definition.sounds().finished();
    }

    /**
     * Plays one of the definition's state sounds ({@link MachineDefinition#sounds}) at the
     * master, to the players near it: one {@code level.playSound(null, ...)} in
     * {@code SoundSource.BLOCKS}. The work loop calls it on the server on an edge only: the
     * {@code start} sound when the machine starts to work, {@link #finishedSound} when a run ends with a
     * result, and {@code powerDown} when a machine with screens loses power (even at idle) or
     * another machine sets {@code NO_POWER}. A subclass may count or add to it and call
     * {@code super}; in a replay ({@link #replaying}) it returns first.
     *
     * @param event the sound; null plays nothing, as does a call on the client, outside a level or
     *              in a replay
     */
    protected void playStateSound(@Nullable Supplier<SoundEvent> event) {
        if (event == null || this.replaying || this.level == null || this.level.isClientSide()) {
            return;
        }
        this.level.playSound(null, this.worldPosition, event.get(), SoundSource.BLOCKS,
                STATE_SOUND_VOLUME, STATE_SOUND_PITCH);
    }

    /**
     * Plays the sound of a part that went on or of an upgrade that a player put in: the normal
     * place sound of the machine's block, as for its base part, until the machine gets sounds of
     * its own (D470). Every player near the master hears it, also the one who acts. It is called
     * on the server once for each such part ({@link MachinePartItem}) and upgrade, by a use
     * ({@link UpgradeInstaller}) or in the screen ({@link MachineSlot}). A refusal, a load, a
     * removal and a slot that other code fills are silent. A subclass may play its own sound, or
     * count this one and call {@code super}. It does nothing on the client or outside a level.
     */
    protected void playPlaceSound() {
        if (this.level != null && !this.level.isClientSide()) {
            MachinePartItem.playPlaceSound(this.level, this.worldPosition, getBlockState());
        }
    }

    /**
     * Sets what the client does after each sync of any machine: the base calls the listener on
     * the client, with the block entity, once the update tag is read ({@link #readSync}). The
     * client set-up sets it, so this common class names no client class. Call it on the client
     * thread.
     *
     * @param listener what to do after a sync
     */
    public static void setClientSyncListener(Consumer<MachineBlockEntity> listener) {
        clientSyncListener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Returns the clock of a task's run: on the server, the clock that the next sync sends; on the
     * client, the last synced clock. A task that has not run since the machine loaded has a
     * stopped clock at its saved progress.
     *
     * @param task the task's index in {@link #tasks()}
     * @return the clock
     * @throws IndexOutOfBoundsException if the definition has no task at that index
     */
    public RunClock clock(int task) {
        return this.clocks[task];
    }

    /**
     * Returns the share of a task's run that is done at a game time, from its clock
     * ({@link RunClock#fractionAt}), for smooth bars and poses on the client.
     *
     * @param task        the task's index in {@link #tasks()}
     * @param gameTime    the level's game time
     * @param partialTick the part of the next tick that has passed, 0 to 1
     * @return the fraction, 0 to 1
     * @throws IndexOutOfBoundsException if the definition has no task at that index
     */
    public float progressFraction(int task, long gameTime, float partialTick) {
        return this.clocks[task].fractionAt(gameTime, partialTick);
    }

    /** What the floating panel shows for a task. */
    public enum TaskRow {
        /** No row. */
        HIDDEN,
        /** The task's name with its progress, and a bar. */
        BAR,
        /** The task's name with 100 %, and a full bar. */
        DONE,
        /** The words that the task's product died, and an empty bar. */
        FAILED
    }

    /**
     * Returns what the floating panel shows for a task: this method returns a bar for each task.
     * The panel asks on the client once per game tick, so an override reads synced state only and
     * allocates nothing.
     *
     * @param task the task's index in {@link #tasks()}
     */
    public TaskRow taskRow(int task) {
        return TaskRow.BAR;
    }

    /**
     * Gives the hover box lines from the synced fields: the machine's name; its state
     * ({@link #stateKey}): what to place next on an unfinished machine, in the fault colour
     * ({@link MachineBlock#partFirstMessage(int, int)}), the top issue's words in the fault
     * colour, "Working NN %" for the first task whose
     * synced clock runs, or "Idle"; then one line per upgrade slot that holds an upgrade,
     * "Chip: tier 2", in the detail colour.
     *
     * @param lines    takes each line in order
     * @param gameTime the client level's game time, for the progress of the running task
     * @param heldPart the part of this machine that the player holds, or {@link
     *     MachineAssembly#NO_PART}
     */
    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime, int heldPart) {
        lines.accept(getDisplayName());
        int task = firstRunningTask();
        String stateKey = stateKey(isAssembled(), this.issueMask, task >= 0);
        if (MachineBlock.PART_FIRST_KEY.equals(stateKey)
                && getBlockState().getBlock() instanceof MachineBlock machine) {
            lines.accept(machine.partFirstMessage(partsMask(), heldPart).withColor(FAULT_COLOUR));
        } else if (WORKING_KEY.equals(stateKey)) {
            lines.accept(Component.translatable(stateKey, runPercent(task, gameTime)));
        } else if (IDLE_KEY.equals(stateKey)) {
            lines.accept(Component.translatable(stateKey));
        } else {
            lines.accept(Component.translatable(stateKey).withColor(FAULT_COLOUR));
        }
        List<UpgradeSlot> upgrades = this.definition.upgrades();
        for (int i = 0; i < upgrades.size(); i++) {
            int tier = this.tiers[i];
            if (tier > 0) {
                Component kind = Component.translatable(upgrades.get(i).kind().translationKey());
                lines.accept(Component.translatable(UPGRADE_TIER_KEY, kind, tier)
                        .withColor(DETAIL_COLOUR));
            }
        }
    }

    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime) {
        addHoverLines(lines, gameTime, MachineAssembly.NO_PART);
    }

    @Override
    public int heldPart(Player viewer) {
        return getBlockState().getBlock() instanceof MachineBlock machine
                ? machine.heldPart(viewer)
                : MachineAssembly.NO_PART;
    }

    /**
     * Returns the language key of a machine's hover box state: {@link MachineBlock#PART_FIRST_KEY}
     * on an unfinished machine, which does no work, so its missing part is the reason and not an
     * issue such as "No input"; else the top issue's words ({@link MachineIssue#top}) when the
     * mask sets an issue, so a fault wins over work; else {@link #WORKING_KEY} when a task runs;
     * else {@link #IDLE_KEY}.
     *
     * @param assembled whether every part of the machine is placed
     * @param issueMask the machine's issue mask; bits that name no issue are ignored
     * @param running   whether a task of the machine runs
     * @return the language key
     */
    static String stateKey(boolean assembled, int issueMask, boolean running) {
        if (!assembled) {
            return MachineBlock.PART_FIRST_KEY;
        }
        MachineIssue top = MachineIssue.top(issueMask);
        if (top != null) {
            return top.translationKey();
        }
        return running ? WORKING_KEY : IDLE_KEY;
    }

    /**
     * Returns the key of the hover lines: the count of update tags read, which changes with every
     * synced value the lines show (issues, tiers, clocks), with the percent of the "Working NN %"
     * line in the low bits, which changes with game time. Allocates nothing.
     *
     * @param gameTime the client level's game time
     * @return the key of the lines now
     */
    @Override
    public long hoverLinesKey(long gameTime) {
        int task = firstRunningTask();
        int percent = task < 0 ? 0 : runPercent(task, gameTime);
        return ((long) this.syncsRead << PERCENT_BITS) | percent;
    }

    /** Returns the whole percent of a task's run that is done at a game time, 0 to 100. */
    private int runPercent(int task, long gameTime) {
        return (int) (progressFraction(task, gameTime, 0.0F) * FULL_PERCENT);
    }

    /**
     * Returns the index of the first task whose clock runs, or whose run stands in a wait; -1 when
     * there is none.
     */
    private int firstRunningTask() {
        for (int i = 0; i < this.clocks.length; i++) {
            if (this.clocks[i].running() || (this.standingTasks & 1 << i) != 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Returns true while a player has the machine's screen open: on the server while at least
     * one player's menu of this machine is open, on the client the last synced flag. A loaded
     * machine has a closed screen. A machine's door swings open while it is true and shut after
     * ({@link DoorSwing}).
     */
    public boolean screenOpen() {
        return this.screenOpen;
    }

    /**
     * Returns the game time of the last flip of {@link #screenOpen}: on the server the time of
     * the flip, on the client the synced one; 0 before the first flip.
     */
    public long screenFlipGameTime() {
        return this.screenFlipGameTime;
    }

    /**
     * Returns the door angle at the last flip of {@link #screenOpen}, in degrees from 0 (shut) to
     * 90 (open): on the server the angle that the door had then, on the client the synced one.
     * With the flag and {@link #screenFlipGameTime} it gives the door angle at any game time
     * ({@link DoorSwing#angle}), the same on every client.
     */
    public float doorAngleAtFlip() {
        return this.doorAngleAtFlip;
    }

    /**
     * Returns true while a machine's screen is open or its door still swings shut, so that the
     * renderer draws the door (decision 11). With the screen closed and the door shut, the block
     * model may draw the machine. Allocates nothing.
     *
     * @param screenOpen   the screen flag ({@link #screenOpen})
     * @param flipGameTime the game time of the flag's last flip
     * @param angleAtFlip  the door angle at that flip, in degrees
     * @param gameTime     the game time now
     * @return true while the screen is open or the door moves
     */
    static boolean screenAnimated(boolean screenOpen, long flipGameTime, float angleAtFlip,
            long gameTime) {
        return screenOpen || DoorSwing.moving(false, flipGameTime, angleAtFlip, gameTime, 0.0F);
    }

    /**
     * Counts one more player whose menu of this machine is open; {@link MachineMenu} calls it on
     * the server when the menu opens. The first one flips {@link #screenOpen} on.
     */
    void screenOpened() {
        this.screenViewers++;
        if (this.screenViewers == 1) {
            flipScreen(true);
        }
    }

    /**
     * Counts one player fewer whose menu of this machine is open; {@link MachineMenu} calls it on
     * the server once for each menu that it counted, when the menu is removed. The last one flips
     * {@link #screenOpen} off.
     */
    void screenClosed() {
        if (this.screenViewers == 0) {
            return;
        }
        this.screenViewers--;
        if (this.screenViewers == 0) {
            flipScreen(false);
        }
    }

    /**
     * Flips {@link #screenOpen} and keeps the game time and the door angle of the flip, so that
     * the door swings on from where it is, with no jump. It marks the sync dirty and makes it due
     * at once, so the flip goes out at the next tick, also when the look does not change, with
     * the changes pending then in one update; the next tick also checks the {@code ANIMATED} look.
     */
    private void flipScreen(boolean open) {
        long now = this.level == null ? 0L : this.level.getGameTime();
        this.doorAngleAtFlip = DoorSwing.angle(this.screenOpen, this.screenFlipGameTime,
                this.doorAngleAtFlip, now, 0.0F);
        this.screenOpen = open;
        this.screenFlipGameTime = now;
        markSyncDirty();
        // Clients swing the door from the flip's game time: a sync SYNC_DELAY_TICKS late would
        // make every door jump by those ticks of swing.
        if (this.syncDueAt != NO_SYNC_DUE) {
            this.syncDueAt = now;
        }
        screenFlipped(open);
    }

    /**
     * Runs on the server after each flip of {@link #screenOpen}, once the flag, the flip time and
     * the door angle are set: when the first player opens the screen and when the last one closes
     * it. A subclass may play its door sound here ({@link #playStateSound}). The base does nothing.
     *
     * @param open the new value of the flag
     */
    protected void screenFlipped(boolean open) {
    }

    /**
     * Returns how many syncs this machine has sent since it was made or loaded: block updates
     * that carry its update tag, whether for a pending sync or an {@code ANIMATED} change. The
     * GameTests read it.
     */
    public int syncsSent() {
        return this.syncsSent;
    }

    /**
     * Returns the tier of the upgrade in an upgrade slot: on the server, the
     * {@link MachineUpgrade#tier()} of the item there, or 0 when the slot is empty or holds an
     * item that is not an upgrade of the slot's kind (kept up to date at each slot change); on the
     * client, the last synced tier.
     *
     * @param upgradeSlot the index of the upgrade slot in the definition's {@code upgrades()}
     *                    list, not a layout slot index: 0 is the definition's first upgrade slot
     * @return the tier, 0 for none
     * @throws IndexOutOfBoundsException if the definition has no upgrade slot at that index
     */
    public int tier(int upgradeSlot) {
        return this.tiers[Objects.checkIndex(upgradeSlot, this.tiers.length)];
    }

    /**
     * Puts one item of the player's held stack into the first upgrade slot that takes it: a slot
     * whose kind matches ({@link UpgradeSlot#accepts}) and whose layout entry lets the item in
     * ({@link #canPlaceItem}), the same test as its menu slot. The slot's old item goes back to
     * the player's inventory, or drops at the player when the inventory is full. The slot change
     * goes through {@code setItem}, so a tier change calls {@link #onUpgradeChanged}. On the
     * client it changes nothing, so the client's use agrees with the server's. On the server a
     * locked machine that the player cannot open ({@code canOpen}) changes nothing either: the
     * lock guards the upgrade slots as it guards the menu.
     *
     * @param player the player who uses the stack
     * @param hand   the hand that holds the stack
     * @return true when an upgrade slot takes the stack, also when the lock refuses the player;
     *         false, with no change, when no slot takes it
     */
    public boolean installUpgrade(Player player, InteractionHand hand) {
        return UpgradeInstaller.install(this, player, hand);
    }

    /** Returns the machine's colours. The client sees the last sync. */
    public final MachineDye dye() {
        return this.dye;
    }

    /** Restores the colours on load without scheduling a save or sync. */
    protected final void setDye(MachineDye dye) {
        this.dye = Objects.requireNonNull(dye, "dye");
    }

    /** Returns true for a machine that accepts dye and a wet sponge. The default is false. */
    protected boolean takesDye() {
        return false;
    }

    /**
     * Selects the zone at a point relative to the north-facing master. Every point colours
     * the body unless a machine has glass that it can colour separately.
     *
     * @param local the hit in blocks from the lower corner of the master
     */
    protected MachineDye.Zone dyeZone(Vec3 local) {
        return MachineDye.Zone.BODY;
    }

    /**
     * Handles a click on a finished machine when no slot took an upgrade. On a machine that
     * accepts dye, a dye or wet sponge ends the use on both sides even if the colour stays the
     * same or access is denied. Only a player who can build and open the machine can change it.
     * This method checks {@link #takesDye()} and asks {@link #dyeZone} which zone to change.
     *
     * @param player the player who uses the stack
     * @param hand   the hand that holds the stack
     * @param hit    the original hit on the master or a part cell
     * @return true to end the use without opening the menu
     */
    protected boolean useHeldItem(Player player, InteractionHand hand, BlockHitResult hit) {
        if (!takesDye()) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!DyeUse.isTool(held)) {
            return false;
        }
        if (this.level == null || this.level.isClientSide()
                || !player.mayBuild() || !canOpen(player)) {
            return true;
        }
        Direction facing = getBlockState().getValue(MachineBlock.FACING);
        Vec3 local = MachineShapes.toLocal(hit.getLocation(), this.worldPosition, facing);
        MachineDye after = DyeUse.apply(this.dye, dyeZone(local), held, player);
        if (!this.dye.equals(after)) {
            this.dye = after;
            markSyncDirty();
            setChanged();
        }
        return true;
    }

    /**
     * Called on the server when the tier of an upgrade slot changes: an upgrade goes in, comes
     * out or is swapped for another tier, through any path (a menu slot, a use with
     * {@link #installUpgrade}, a shift-click, code that calls {@code setItem}). By then the base
     * has updated {@link #tier}, asked for a rules check and marked the sync dirty. It is not
     * called when a machine loads, nor on the client, where the synced {@link #tier} changes
     * instead. The hook for looks: a machine package changes what its model shows here, such as
     * a block state. The base does nothing here.
     *
     * @param upgradeSlot the index of the upgrade slot in {@code definition().upgrades()}, not a
     *                    layout slot index (the same index as {@link #tier})
     * @param oldTier     the tier before the change; 0 for no upgrade
     * @param newTier     the tier now; 0 for no upgrade
     */
    protected void onUpgradeChanged(int upgradeSlot, int oldTier, int newTier) {
    }

    /** Returns the tier of the item in an upgrade slot's layout slot, 0 for none. */
    private int tierInSlot(UpgradeSlot upgrade) {
        ItemStack stack = getItem(upgrade.slot());
        return stack.getItem() instanceof MachineUpgrade item && item.kind() == upgrade.kind()
                ? item.tier()
                : 0;
    }

    /**
     * Returns the energy that the machine takes per working tick, in FE: 0 while it is idle;
     * else the run-cost draw ({@link RunCost#drawFePerTick}) of its fastest running task, from
     * {@link #baseDraw}, the task's base and current run times, and the run-cost factor
     * ({@code NublarConfig.runCostFactor}) of the highest tier among the upgrade slots whose kind
     * raises the run cost. The lab speed multiplies the draw after this calculation. With turbo
     * on, both run times are the turbo time and the lab speed has no effect on the draw.
     *
     * @return the draw, 0 to the buffer's size
     */
    public int powerDraw() {
        if (isIdle()) {
            return 0;
        }
        int baseDraw = baseDraw();
        double factor = NublarConfig.runCostFactor(runCostTier());
        List<MachineTask> all = tasks();
        int draw = 0;
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            if (task.running()) {
                draw = Math.max(draw, RunCost.drawFePerTick(baseDraw,
                        task.currentBaseRunTimeTicks(), task.currentRunTimeTicks(), factor));
            }
        }
        return limitedDraw(draw);
    }

    /** Returns the speed factor for energy and plant matter use during work. */
    protected final double workSpeed() {
        return MachineTurbo.isOn() ? 1.0 : NublarConfig.labSpeed();
    }

    /** Applies the lab speed to the whole draw after upgrades, then limits it to one buffer. */
    protected final int limitedDraw(int drawFe) {
        return Math.min(LabSpeed.drawFe(drawFe, workSpeed()), bufferCapacityFe());
    }

    /** Returns the highest tier among the upgrade slots whose kind raises the run cost. */
    private int runCostTier() {
        List<UpgradeSlot> upgrades = this.definition.upgrades();
        int highest = 0;
        for (int i = 0; i < upgrades.size(); i++) {
            if (upgrades.get(i).kind().raisesRunCost()) {
                highest = Math.max(highest, tier(i));
            }
        }
        return highest;
    }

    /**
     * Returns the energy that a task draws per working tick at the base tier, in FE. The run-cost
     * rule scales it for faster tiers ({@link #powerDraw}).
     *
     * @return the draw, at least 0; the default is the config's
     *         {@code power.machine_base_draw_fe_per_tick}
     */
    protected int baseDraw() {
        return NublarConfig.machineBaseDrawFePerTick();
    }

    /** Returns true when the buffer holds at least one tick of the base-tier draw. */
    private boolean holdsBaseDraw() {
        return this.energy.getEnergy() >= baseDraw();
    }

    /** Returns the line that sets the power rule while an outside cable can also supply us. */
    private PowerLine line() {
        return this.outsideFed ? PowerLine.NONE : this.powerLine;
    }

    /** An unfinished machine keeps its old charge-only look. */
    private boolean powered() {
        return this.working || (!isDark() && ((line() == PowerLine.LIT && isAssembled())
                || (isIdle() && holdsBaseDraw())));
    }

    /**
     * Asks the work loop to check the rules at its next tick: each task's {@code canRun}, then
     * {@link #findIssues}. The base calls it on every slot change ({@link #setChanged}; a tier
     * change is a slot change), at the end of each run, and on each change of the energy buffer
     * while {@code NO_POWER} is set. A subclass calls it when something else that its rules read
     * changes, such as its tank.
     */
    protected final void markRulesDirty() {
        this.rulesDirty = true;
        this.shownRulesDirty = true;
    }

    /**
     * Asks for a sync: the update tag goes out with a block update at most
     * {@link #SYNC_DELAY_TICKS} ticks later, and every change marked until then goes out with the
     * same update. The base calls it on each edge that its own sync data has; a subclass calls it
     * when a value that its {@link #writeSync} adds changes. It does nothing on the client or
     * outside a level.
     */
    protected final void markSyncDirty() {
        if (this.syncDueAt == NO_SYNC_DUE && this.level != null && !this.level.isClientSide()) {
            this.syncDueAt = ruleTime() + SYNC_DELAY_TICKS;
            this.edgesPending = true;
        }
    }

    /**
     * Returns true when the stack in a slot shows in the world, so that its change needs a sync:
     * its renderer draws it, from data that the subclass's {@link #writeSync} adds. The base
     * compares the stack of each such slot with the one at the last sync after every slot change,
     * also a change in place that only calls {@link #setChanged}.
     *
     * @param slot the layout slot index
     * @return true when the slot shows in the world; false, the default, for every slot
     */
    protected boolean slotShowsInWorld(int slot) {
        return false;
    }

    /**
     * Marks the block entity changed, as vanilla does, and asks the work loop to check the rules
     * ({@link #markRulesDirty}). On the server it also updates the upgrade tiers and checks the
     * slots that show in the world; a change of either marks the sync dirty, and a tier change
     * calls {@link #onUpgradeChanged}. Every slot change ends here: {@code setItem},
     * {@code removeItem}, a menu slot's {@code setChanged} (a partial shift-click out of a slot
     * calls only that), a hopper and the loaders' item wrappers. A
     * change in place of a stack that a subclass holds must call it too. A change of the energy
     * buffer does not come here.
     */
    @Override
    public void setChanged() {
        super.setChanged();
        markRulesDirty();
        if (this.level != null && !this.level.isClientSide()) {
            refreshSyncedSlots();
        }
    }

    /**
     * Takes the new block state, as vanilla does, and asks the next tick to check the edges: a
     * placed part can finish the machine, which ends its unfinished look. A change of the parts
     * mask also asks for a rules check, because only a finished machine runs its tasks: the last
     * part starts a machine that its input and buffer already hold work for. On a dead line a
     * machine with less than one base draw starts dark, with no power loss to play.
     */
    // Deprecated in 26.2, but the chunk still calls it on each state change of the master, also
    // the parts mask that the part-placing code sets.
    @SuppressWarnings("deprecation")
    @Override
    public void setBlockState(BlockState state) {
        int partsBefore = partsMask();
        super.setBlockState(state);
        this.edgesPending = true;
        if (partsMask() != partsBefore) {
            markRulesDirty();
            if (this.level instanceof ServerLevel && line() == PowerLine.DARK && isAssembled()
                    && !MachineAssembly.isComplete(partsBefore, this.definition.parts().size())
                    && !holdsBaseDraw()) {
                // This is the initial state. There was no power to lose.
                this.issueMask |= NO_POWER_BIT;
                makeRoomForOutsidePower();
                markPowerForSave();
                markSyncDirty();
            }
        }
    }

    /**
     * Updates the synced upgrade tiers and the copies of the slots that show in the world; a
     * change of either marks the sync dirty. A tier change also asks for a rules check (the run
     * time and the draw follow the tier) and calls {@link #onUpgradeChanged}.
     */
    private void refreshSyncedSlots() {
        for (int i = 0; i < this.tiers.length; i++) {
            int oldTier = this.tiers[i];
            int tier = readTier(i);
            if (tier != oldTier) {
                markRulesDirty();
                markSyncDirty();
                onUpgradeChanged(i, oldTier, tier);
            }
        }
        refreshShownStacks();
    }

    /**
     * Sets an upgrade slot's tier from the item in its layout slot ({@link #tierInSlot}), with no
     * hook. A slot change ({@link #refreshSyncedSlots}) and a load both read the tiers here.
     *
     * @param upgradeSlot the index of the upgrade slot in {@code definition().upgrades()}
     * @return the tier now
     */
    private int readTier(int upgradeSlot) {
        int tier = tierInSlot(this.definition.upgrades().get(upgradeSlot));
        this.tiers[upgradeSlot] = tier;
        return tier;
    }

    /** Updates the copies of the slots that show in the world; a change marks the sync dirty. */
    private void refreshShownStacks() {
        for (int slot = 0; slot < this.shownStacks.length; slot++) {
            ItemStack stack = this.items.get(slot);
            if (slotShowsInWorld(slot) && !ItemStack.matches(stack, this.shownStacks[slot])) {
                this.shownStacks[slot] = stack.copy();
                markSyncDirty();
            }
        }
    }

    /**
     * Ticks the machine's work; the master block's server ticker calls it every tick. A machine
     * that waits for its line does no work and only sends what a client must see
     * ({@code showWait}). Else, in order:
     * at its first tick after the block entity is made or loaded, it checks that every part cell
     * stands, and a machine with a cell gone (removed while this chunk was not loaded) is removed
     * by the break rule. A data load ({@code /reload}) or a load of the server config file since
     * the last rules check makes the rules dirty. An idle or dark machine returns at once when
     * no rule is dirty and no edge is pending. When the rules are dirty, it asks each task's
     * {@code canRun} (none runs while the machine is unfinished) and then {@link #findIssues},
     * once.
     * When a task runs, it takes {@link #powerDraw} from the buffer and advances each running task
     * by one tick, ending a run at its run time; when the buffer holds less, it advances nothing,
     * and after {@link #POWER_STALL_GRACE_TICKS} such ticks in a row it stops the work and sets
     * {@code NO_POWER}. After {@code power.unpowered_run_ticks} paid ticks with no energy coming
     * in, it stops at once ({@link #payPower}). Then it checks the edges: each task's clock, the
     * flags, the {@code ANIMATED} look, and a pending sync that is due. No stream, boxing or
     * allocation, unless a task's {@code finish} allocates or an edge makes a new clock.
     *
     * @param level   the server level
     * @param pos     the master cell
     * @param state   the master's block state
     * @param machine the master's block entity
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state,
            MachineBlockEntity machine) {
        machine.work(level);
    }

    private void work(Level level) {
        if (waits()) {
            showWait(level);
            return;
        }
        if (!this.cellsChecked && !finishLoad(level)) {
            return;
        }
        if (this.waitShown) {
            this.waitShown = false;
            this.standingTasks = 0;
            markSyncDue();
        }
        long now = level.getGameTime();
        if (this.checkAfterReplay) {
            this.checkAfterReplay = false;
            markRulesDirty();
        }
        doTick(level, now);
        this.awayClock = now;
        this.lastDoneTick = now;
        this.credit = null;
    }

    /**
     * Sends a sync in the first tick of a wait, and later only one that a change asks for, such as
     * an egg that a player puts in or a screen that opens. Each has stopped clocks at the counted
     * progress, so the bars of a client stand. The flags stay as they are.
     * <p>
     * A save keeps no answer of the rules, so a loaded machine asks them once, and again after each
     * change: its screen and its hover box then show the job that stands. That takes no input and
     * pays nothing. The rules stay dirty, so the next tick that is done does its whole check.
     */
    private void showWait(Level level) {
        long now = level.getGameTime();
        if (this.rulesDirty && this.shownRulesDirty) {
            this.shownRulesDirty = false;
            checkRules(tasks());
        }
        if (!this.waitShown) {
            this.waitShown = true;
            this.syncDueAt = now;
        }
        if (this.syncDueAt != NO_SYNC_DUE) {
            stopClocks();
            this.standingTasks = this.working ? standingTaskBits() : 0;
        }
        poseInWait(now);
        showLook(level, now);
    }

    /**
     * Returns a bit for each task whose last {@code canRun} check said yes. A job that came in
     * during the wait has done nothing yet, so it does not hide one that stands half done.
     */
    private int standingTaskBits() {
        List<MachineTask> all = tasks();
        int able = 0;
        int begun = 0;
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            if (task.running()) {
                able |= 1 << i;
                begun |= task.progressTicks() > 0 ? 1 << i : 0;
            }
        }
        return begun != 0 ? begun : able;
    }

    /**
     * Moves what an open screen moves, such as a lid, in each tick of a wait, before the look and a
     * due sync go out. It changes nothing that the machine works with. The base does nothing: it
     * swings the door itself.
     *
     * @param gameTime the game time of the level
     */
    protected void poseInWait(long gameTime) {
    }

    /**
     * Returns the game time at which a client must hold the machine's motions, or
     * {@link #NO_CLOCK} while the machine does not wait.
     */
    protected final long heldAt() {
        return this.waitShown ? this.awayClock : NO_CLOCK;
    }

    /** Returns true while the machine may not tick, because its line did not allow the tick. */
    private boolean waits() {
        return this.heldForTests
                || (PowerHooks.awaitsVerdict(this.level)
                        && this.allowedTick != this.level.getGameTime());
    }

    /**
     * Returns the game time at which the machine's motions stand: that of its last tick while it
     * waits, else {@link #ruleTime}. A motion that a player starts in the wait begins there, and
     * the clock takes it along when the wait ends.
     */
    protected final long motionTime() {
        return waits() ? this.awayClock : ruleTime();
    }

    /**
     * Does what a new or loaded machine needs the world for: takes an open hand-over, checks the
     * part cells and drops the lost stacks.
     *
     * @return false when the machine can do no tick: the source of the hand-over is not loaded, or
     *         the machine is removed
     */
    private boolean finishLoad(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            if (!takeHandover()) {
                return false;
            }
            beforePartCellCheck(serverLevel);
            if (isRemoved()) {
                return false;
            }
        }
        this.cellsChecked = checkPartCells(level);
        if (isRemoved()) {
            return false;
        }
        if (this.cellsChecked && level instanceof ServerLevel server) {
            dropLostStacks(server);
        }
        return true;
    }

    private void doTick(Level level, long now) {
        seeRuleLoads();
        if (!this.rulesDirty && !this.edgesPending && (this.runningTasks == 0 || isDark())) {
            return;
        }
        int endedRuns = doRules();
        List<MachineTask> all = tasks();
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            boolean runEnded = (endedRuns & 1 << i) != 0;
            updateClock(i, task, this.working && task.running(), runEnded, now);
        }
        if (this.working) {
            this.lastWorkGameTime = now;
        }
        updateEdges(level, now);
    }

    /** Makes the rules dirty after a data load or a load of the server config file. */
    private void seeRuleLoads() {
        int loads = countRuleLoads();
        if (loads != this.ruleLoads) {
            this.ruleLoads = loads;
            this.rulesDirty = true;
        }
    }

    /**
     * Does the part of a tick that changes what the machine holds, the same in a live tick and in
     * a replayed one: checks dirty rules, pays the power and advances the running tasks. The rules
     * in {@link #beforeEdges} come after it.
     *
     * @return a bit for each task whose run ended
     */
    private int doRules() {
        List<MachineTask> all = tasks();
        if (this.rulesDirty) {
            prepareInputs();
            this.rulesDirty = false;
            checkRules(all);
        }
        if (!payPower()) {
            return 0;
        }
        int endedRuns = 0;
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            if (!task.running()) {
                continue;
            }
            taskAdvanced(i);
            if (task.advance()) {
                endedRuns |= 1 << i;
                markRulesDirty();
                // A run end with no result (a held run, an input gone) is not a finished run.
                if (task.runHadResult()) {
                    playStateSound(finishedSound(i));
                }
            }
        }
        return endedRuns;
    }

    @Override
    public final long awayClock() {
        return this.awayClock;
    }

    @Override
    public final void raiseAwayClock(long gameTime) {
        if (this.awayClock != NO_CLOCK && gameTime > this.awayClock) {
            moveAwayClock(gameTime);
        }
    }

    @Override
    public final void skipAway(long gameTime) {
        moveAwayClock(gameTime);
        this.credit = null;
    }

    private void moveAwayClock(long gameTime) {
        long before = this.awayClock;
        this.awayClock = gameTime;
        if (before != NO_CLOCK && gameTime > before) {
            // The puffs go by the game time, so all that were still to come would come at once.
            this.faultSmoke.clear();
            awayClockJumped(before, gameTime - before);
        }
    }

    /**
     * Hears that the clock went forward with no tick done: the machine gave up the time, or its
     * line ran without it. A subclass moves the start of each motion that it works out from the
     * game time by the same ticks, so that the motion goes on where it stood. The base does
     * nothing.
     *
     * @param from  the clock before the jump
     * @param ticks the ticks of the jump, at least 1
     */
    protected void awayClockJumped(long from, long ticks) {
    }

    @Override
    public final void allowTick(long gameTime) {
        this.allowedTick = gameTime;
    }

    @Override
    public final boolean didTick(long gameTime) {
        return this.lastDoneTick == gameTime;
    }

    /** {@inheritDoc} A machine with no clock owes nothing and gets none. */
    @Override
    public final void keepBaseline() {
        if (this.awayClock != NO_CLOCK) {
            baseline().keepInSaves();
        }
    }

    /** Returns the baseline, made of what the machine holds now when there is none. */
    private AwayCredit baseline() {
        if (this.credit == null) {
            this.credit = AwayCredit.of(this.items, awayAmounts());
            for (MachineTask task : tasks()) {
                task.setNoPast(false);
            }
        }
        return this.credit;
    }

    private int[] awayAmounts() {
        int[] amounts = new int[awayAmountCount()];
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = awayAmount(i);
        }
        return amounts;
    }

    private IntList tasksWithNoPast() {
        IntList marked = new IntArrayList();
        List<MachineTask> all = tasks();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).hasNoPast()) {
                marked.add(i);
            }
        }
        return marked;
    }

    @Override
    public final boolean takesPart() {
        return !this.outsideFed;
    }

    @Override
    public final int storedFe() {
        return this.energy.getEnergy();
    }

    /**
     * {@inheritDoc}
     * <p>
     * The contents of a hand-over load in a level, and such a load sets the clock to the game
     * time. The first live tick still does its own check, with {@link #beforePartCellCheck}.
     */
    @Override
    public final Readiness prepareReplay() {
        if (!(this.level instanceof ServerLevel server)) {
            return Readiness.READY;
        }
        if (!takeHandover() || !checkPartCells(server)) {
            return Readiness.WAIT;
        }
        if (isRemoved()) {
            return Readiness.GONE;
        }
        dropLostStacks(server);
        return Readiness.READY;
    }

    @Override
    public final void beginReplay() {
        this.replaying = true;
        seeRuleLoads();
        for (MachineTask task : tasks()) {
            task.setInReplay(true);
        }
        AwayCredit open = baseline();
        open.keepInSaves();
        List<SlotEntry> slots = this.definition.layout().slots();
        open.park(this.items, slot -> slots.get(slot).role().extractOnly(), this::isJobSeat);
        for (int i = 0; i < awayAmountCount(); i++) {
            setAwayAmount(i, open.amountInReplay(i, awayAmount(i)));
        }
        seeReplacedSlots();
        if (!this.rulesDirty) {
            // No replayed tick is spent on this, so a turn of one tick still sees a machine at rest.
            checkRules(tasks());
        }
    }

    /**
     * Brings the tiers and what the machine keeps from its slots up to date. It asks for no check
     * of the rules: {@link #beginReplay} and {@link #endReplay} see to that.
     */
    private void seeReplacedSlots() {
        boolean dirtyBefore = this.rulesDirty;
        slotsReplaced();
        refreshSyncedSlots();
        this.rulesDirty = dirtyBefore;
    }

    /** {@inheritDoc} It runs the rules of a live tick and leaves the look to {@link #endReplay}. */
    @Override
    public final void replayTick(long gameTime) {
        if (takesPart()) {
            boolean rests = restTicks() > 0;
            this.awayClock = gameTime;
            if (!rests) {
                doRules();
                beforeEdges(gameTime);
            }
        } else {
            // It gives up the tick, and its motions stand with it.
            moveAwayClock(gameTime);
        }
        this.lastDoneTick = gameTime;
    }

    /**
     * {@inheritDoc} A machine burns no fuel, so it rests for good or not at all. One that takes no
     * part in a replay rests.
     */
    @Override
    public final long restTicks() {
        boolean works = this.rulesDirty || (this.runningTasks > 0 && !isDark()) || countsToDark()
                // An idle machine still has to see that energy came in.
                || this.energy.getEnergy() > this.energyAtLastTick
                || needsTick(this.awayClock);
        return works && takesPart() ? 0 : Long.MAX_VALUE;
    }

    @Override
    public final void passRest(long ticks) {
        if (takesPart()) {
            this.awayClock += ticks;
        } else {
            moveAwayClock(this.awayClock + ticks);
        }
    }

    @Override
    public final void endReplay() {
        this.replaying = false;
        for (MachineTask task : tasks()) {
            task.setInReplay(false);
        }
        AwayCredit open = baseline();
        open.restore(this.items, this::dropAtMachine);
        for (int i = 0; i < awayAmountCount(); i++) {
            setAwayAmount(i, open.amountBack(i, awayAmount(i)));
        }
        seeReplacedSlots();
        this.checkAfterReplay = true;
        this.settlements++;
        stopClocks();
        setFlagsWithNoEdge(powered());
        this.faultSmoke.clear();
        // The next live tick sets the look of the block, in the same update as the sync.
        this.edgesPending = true;
        markSyncDue();
        markPowerForSave();
        if (this.level instanceof ServerLevel server) {
            afterReplay(server);
        }
    }

    /**
     * Returns how often the machine has caught up with the time that it was away. When the count
     * changes, what is new in the machine happened in the past, and an open screen says nothing of
     * it. On a client the last synced count. A menu whose screen compares its slots or readings
     * sends the count with them, because an update tag comes a tick later.
     */
    public final int settlements() {
        return this.settlements;
    }

    /**
     * Hears that a replay is over, with the flags and the clocks set for now. A subclass settles
     * here a pose that it did not move in the replay, and does what belongs to now and not to a
     * tick of the past. The base does nothing.
     *
     * @param level the server level
     */
    protected void afterReplay(ServerLevel level) {
    }

    /**
     * Returns true while the machine does ticks of the past. The rules run as in a live tick. What
     * a player would hear or see of them stays out: a sound, smoke, a particle, and a count that
     * an open screen shows as an event.
     */
    protected final boolean replaying() {
        return this.replaying;
    }

    /** Returns the game time for the rules: the tick that a replay does, else that of the level. */
    protected final long ruleTime() {
        return this.replaying
                ? this.awayClock
                : Objects.requireNonNull(this.level, "level").getGameTime();
    }

    /** Returns how many stores the machine has that are no slot, such as a tank or a gauge. */
    protected int awayAmountCount() {
        return 0;
    }

    /**
     * Returns what one of the stores holds.
     *
     * @param index from 0 to {@link #awayAmountCount} less 1
     */
    protected int awayAmount(int index) {
        throw new IndexOutOfBoundsException(index);
    }

    /**
     * Sets what one of the stores holds. It tells nobody and marks nothing.
     *
     * @param index  from 0 to {@link #awayAmountCount} less 1
     * @param amount what the store holds from now on
     */
    protected void setAwayAmount(int index, int amount) {
        throw new IndexOutOfBoundsException(index);
    }

    /**
     * Returns what came into one of the stores in the wait, such as water from a pipe, while a
     * replay runs and does not see it; else 0. It is back in the store after the replay, so a store
     * that takes something in must count it as full to that part.
     *
     * @param index from 0 to {@link #awayAmountCount} less 1
     */
    protected final int hiddenAwayAmount(int index) {
        return this.credit == null ? 0 : this.credit.hiddenAmount(index);
    }

    /** Returns true for a slot whose stack is the job itself, such as an egg on a bed. */
    protected boolean isJobSeat(int slot) {
        return false;
    }

    /**
     * Builds again what the machine keeps from its slots beside the rules check, with no follower
     * of a slot change. The base keeps nothing.
     */
    protected void slotsReplaced() {
    }

    /**
     * Returns true for a task whose run began in the wait. It gets no tick of the time before.
     *
     * @param taskIndex the task's index in {@link #tasks()}
     */
    protected final boolean taskHasNoPast(int taskIndex) {
        return tasks().get(taskIndex).hasNoPast();
    }

    /**
     * Tells the baseline that the machine itself wrote other data onto a stack in the wait, so that
     * the same item keeps its credit.
     *
     * @param slot the layout slot of the stack
     * @param before a copy of the stack before the write
     */
    protected final void stackRewritten(int slot, ItemStack before) {
        if (this.credit != null && this.credit.held(slot, before)) {
            this.credit.rewrote(slot, getItem(slot));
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
        this.awayClock = gameTime;
    }

    /**
     * Returns the data loads and the rule reloads so far, those of the server config file among
     * them. Both counts only grow, so the sum changes with each of them.
     */
    private static int countRuleLoads() {
        return MachineLookupCache.dataLoadCount() + RuleReloads.count();
    }

    /**
     * Processes pending inventory inputs on the server tick before dirty task rules are checked.
     *
     * <p>{@link #work} calls this once per server tick, only while the task rules are dirty and
     * just before they are checked again. The default does nothing.
     */
    protected void prepareInputs() {
        // Most machines use their inputs directly.
    }

    /**
     * Hears that a task advances by one tick. The work loop calls it on the server, only in a tick
     * that is paid for, once for each task that runs and right before the task's progress rises,
     * so also in the tick in which the run ends. It never comes in an unpaid tick, while
     * {@link #isActive} can still be true ({@link #POWER_STALL_GRACE_TICKS}). All calls of a tick
     * come before {@link #beforeEdges} of that tick, which can read what a subclass noted here.
     * It is a tick path: allocate nothing. The base does nothing.
     *
     * @param taskIndex the task's index in {@link #tasks()}
     */
    protected void taskAdvanced(int taskIndex) {
    }

    /**
     * Runs on the server at the first tick after the block entity is made or loaded, before the
     * part cells are checked, and again on each tick until that check is done. A subclass may
     * remove its block here, for example a cell loaded from a save of before the framework; the
     * work loop then stops. The base does nothing.
     *
     * @param level the server level
     */
    protected void beforePartCellCheck(ServerLevel level) {
    }

    /**
     * Checks once, after a make or a load, that every part cell of the machine stands
     * ({@code MachineBlock.checkPartCells}); a cell gone removes the machine. It loads no chunk.
     *
     * @return true when the check is done; false while a cell's chunk is not loaded, so the next
     *         tick checks again
     */
    private boolean checkPartCells(Level level) {
        BlockState state = getBlockState();
        return !(level instanceof ServerLevel serverLevel)
                || !(state.getBlock() instanceof MachineBlock machine)
                || machine.checkPartCells(serverLevel, this.worldPosition, state);
    }

    /**
     * Updates the upgrade tiers, then asks each task's {@code canRun}, then {@link #findIssues}.
     * An unfinished machine asks no {@code canRun}: none of its tasks runs, so a hopper or a cable
     * cannot start it. A dark line keeps the fault even after the last job ends.
     */
    private void checkRules(List<MachineTask> all) {
        refreshSyncedSlots();
        boolean assembled = isAssembled();
        int running = 0;
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            if (assembled) {
                task.checkRules();
            } else {
                task.clearRunning();
            }
            if (task.running()) {
                running++;
            }
        }
        this.runningTasks = running;
        boolean keepFault = running > 0 || (assembled && line() == PowerLine.DARK);
        int noPower = keepFault ? this.issueMask & NO_POWER_BIT : 0;
        setIssueMask((findIssues() & ~NO_POWER_BIT) | noPower);
    }

    /**
     * Pays one working tick or counts one idle tick on a dark line. Both use the same count.
     * A buffer below the draw still gives the job its separate grace for unpaid ticks.
     *
     * @return true when this tick advances the running tasks
     */
    private boolean payPower() {
        int stored = this.energy.getEnergy();
        // A loader that takes a fill back (NeoForge and the Fabric bridge fill, then set the old
        // value) leaves no rise, so a simulated fill does not count as energy that came in.
        boolean fed = stored > this.energyAtLastTick;
        this.energyAtLastTick = stored;
        if (fed) {
            setOutsideFed(!this.networkFilled && this.powerLine != PowerLine.LIT);
            resetUnfedTicks();
        }
        this.networkFilled = false;
        if (this.runningTasks == 0) {
            this.working = false;
            this.unpaidTicks = 0;
            updateRatedDraw(0);
            if (fed && this.outsideFed) {
                // The rules ran before we knew that an outside cable had restored power.
                setIssueMask(this.issueMask & ~NO_POWER_BIT);
            } else if (!fed && countsToDark()) {
                countUnfedTick(stored);
            }
            return false;
        }
        int draw = powerDraw();
        updateRatedDraw(draw);
        if (stored < draw) {
            if (this.unpaidTicks < POWER_STALL_GRACE_TICKS) {
                this.unpaidTicks++;
            }
            if (this.unpaidTicks == POWER_STALL_GRACE_TICKS) {
                this.working = false;
                setIssueMask(this.issueMask | NO_POWER_BIT);
            }
            return false;
        }
        if (!fed && draw > 0 && !countUnfedTick(stored)) {
            return false;
        }
        this.unpaidTicks = 0;
        this.working = true;
        setIssueMask(this.issueMask & ~NO_POWER_BIT);
        // The buffer's change marks the chunk for saving, which also saves the progress and the
        // count.
        int left = stored - draw;
        this.energy.setEnergy(left);
        this.energyAtLastTick = left;
        return true;
    }

    /**
     * Keeps {@code draw} as the rated draw that the power networks count; a change tells them
     * ({@link PowerHooks#demandChanged}). The draw changes only on an edge: work starts or stops,
     * a tier or a run time changes.
     */
    private void updateRatedDraw(int draw) {
        if (draw != this.ratedDraw) {
            this.ratedDraw = draw;
            PowerHooks.demandChanged(this.level, this.worldPosition);
        }
    }

    /** Returns {@link #powerDraw} at the machine's last tick that checked the power. */
    @Override
    public final int ratedDrawFePerTick() {
        return this.ratedDraw;
    }

    private int bufferCapacityFe() {
        return LabSpeed.bufferFe(this.definition.energyCapacityFe(), NublarConfig.labSpeed());
    }

    /** The network can fill only up to the configured capacity, even after a speed cut. */
    @Override
    public final int roomFe() {
        return this.energy.roomAt(bufferCapacityFe());
    }

    /**
     * Accepts a network payment up to the configured capacity. A real fill resets the
     * five-second count.
     */
    @Override
    public final int fill(int amountFe) {
        int filled = this.energy.accept(amountFe, roomFe(), false);
        if (filled > 0) {
            this.networkFilled = true;
            setOutsideFed(false);
        }
        return filled;
    }

    /** Records the line even when a full buffer prevents a transfer. */
    @Override
    public final void powerLineChanged(PowerLine line) {
        Objects.requireNonNull(line, "line");
        if (isHandoverPending()) {
            // The network may stay quiet after this. Check the edge against the restored machine.
            this.lineBeforeHandover = line;
            return;
        }
        applyPowerLine(line);
    }

    /** Returns true after the power networks said that no cable reaches the machine. */
    public final boolean hasNoCable() {
        return this.powerLine == PowerLine.NONE;
    }

    private void applyPowerLine(PowerLine line) {
        PowerLine previous = this.powerLine;
        boolean hasNothingToEnd = !this.outsideFed && this.unfedTicks == 0 && !isDark();
        if (line == previous && (line != PowerLine.LIT || hasNothingToEnd)) {
            return;
        }
        if (previous != line) {
            this.powerLine = line;
            markPowerForSave();
            // A stalled job can already have NO_POWER when its line goes dark.
            makeRoomForOutsidePower();
        }
        if (line == PowerLine.LIT) {
            setOutsideFed(false);
            resetUnfedTicks();
            // A waiting job clears its fault on the paid tick, with the recovery puff.
            if (isIdle()) {
                setIssueMask(this.issueMask & ~NO_POWER_BIT);
            }
        } else if (previous == PowerLine.NONE && line() == PowerLine.DARK
                && isAssembled() && !this.working && !holdsBaseDraw()) {
            setIssueMask(this.issueMask | NO_POWER_BIT);
        }
        markRulesDirty();
    }

    private void setOutsideFed(boolean fed) {
        if (this.outsideFed != fed) {
            this.outsideFed = fed;
            markPowerForSave();
        }
    }

    private void resetUnfedTicks() {
        if (this.unfedTicks != 0) {
            this.unfedTicks = 0;
            markPowerForSave();
        }
    }

    /** Marks the chunk without asking for another rules check or a comparator update. */
    private void markPowerForSave() {
        if (this.level != null) {
            this.level.blockEntityChanged(this.worldPosition);
        }
    }

    private boolean countsToDark() {
        return line() == PowerLine.DARK && !isDark() && isAssembled();
    }

    /**
     * Leaves room for the first push from an outside cable. A surplus after a capacity change
     * belongs to the machine. Only an exactly full buffer gives up 1 FE.
     */
    private void makeRoomForOutsidePower() {
        if (!isDark() || line() != PowerLine.DARK) {
            return;
        }
        int stored = this.energy.getEnergy();
        if (stored > 0 && stored == bufferCapacityFe()) {
            // A cable can put the FE back before our next tick. Count that fill as a rise.
            this.energyAtLastTick = stored - 1;
            this.energy.setEnergy(this.energyAtLastTick);
        }
    }

    /**
     * Counts a paid tick on stored charge or an idle tick on a dark line. After
     * {@code power.unpowered_run_ticks} such ticks the machine stops and shows {@code NO_POWER}.
     * A full buffer can hide a feed, so it can still pay at the limit on a live line or with
     * no line. On a dark line it gives up 1 FE at power loss so an outside cable can feed it.
     *
     * @param stored the energy in the buffer at the start of the tick
     * @return true when the tick may be paid; false when the machine stopped
     */
    private boolean countUnfedTick(int stored) {
        int limit = NublarConfig.unpoweredRunTicks();
        if (this.unfedTicks < limit) {
            this.unfedTicks++;
            if (this.unfedTicks == limit) {
                setOutsideFed(false);
            }
            if (isIdle()) {
                // A paid tick marks the chunk through the draw. An idle tick moves no energy.
                markPowerForSave();
            }
            return true;
        }
        setOutsideFed(false);
        if (line() != PowerLine.DARK && stored >= bufferCapacityFe()) {
            return true;
        }
        this.working = false;
        setIssueMask(this.issueMask | NO_POWER_BIT);
        return false;
    }

    private void setIssueMask(int mask) {
        if (mask == this.issueMask) {
            return;
        }
        boolean wasDark = isDark();
        this.issueMask = mask;
        markSyncDirty();
        if (isDark() != wasDark) {
            darkChanged();
        }
    }

    /**
     * Acts on an edge of {@code NO_POWER}: to set, it starts the loss puffs and plays the
     * {@code powerDown} sound for machines without screens. On recovery while working,
     * it asks for the one puff of the power back. A clear because no task can run any more (the
     * input was taken out) puffs nothing. The work loop sends the puffs ({@link #puffSmoke}).
     */
    private void darkChanged() {
        markPowerForSave();
        if (!isDark()) {
            if (this.working) {
                this.faultSmoke.powerBack();
            }
            return;
        }
        makeRoomForOutsidePower();
        if (this.level != null) {
            this.darkSinceGameTime = ruleTime();
            this.faultSmoke.powerLost(this.darkSinceGameTime);
        }
        if (!hasScreens()) {
            playStateSound(this.definition.sounds().powerDown());
        }
    }

    /**
     * Gives a task a new clock on an edge of its run: the task starts or stops running (the work
     * starts or stops, or {@code canRun} changes), its run ended, its run time changed (a tier
     * change, turbo), or the clock has run {@link #CLOCK_LEAD_LIMIT_TICKS} ahead of the counted
     * progress. The new clock's edge is now, at the counted progress, so a clock never runs on
     * from a time when the machine was not loaded. Under a supply below the draw, only the paid
     * ticks add progress while the clock counts every tick, so a client's bar runs ahead by at
     * most the limit before a new clock sets it right. A stopped task whose progress changed
     * also gets a new clock.
     */
    private void updateClock(int index, MachineTask task, boolean running, boolean runEnded,
            long now) {
        RunClock clock = this.clocks[index];
        int runTime = task.currentRunTimeTicks();
        boolean restarted = task.takeRestart();
        if (runEnded || needsRestartSync(clock, restarted) || clock.running() != running
                || clock.runTimeTicks() != runTime
                || needsProgressSync(clock, task.progressTicks(), now)) {
            this.clocks[index] = new RunClock(now, task.progressTicks(), runTime, running);
            markSyncDirty();
        }
    }

    static boolean needsRestartSync(RunClock clock, boolean restarted) {
        return restarted && clock.running();
    }

    static boolean needsProgressSync(RunClock clock, int progress, long now) {
        return clock.running()
                ? clock.ticksAt(now) - progress >= CLOCK_LEAD_LIMIT_TICKS
                : clock.ticksAtEdge() != progress;
    }

    /**
     * Returns true when the next tick must check the edges again; else a machine with no dirty
     * rule sleeps if idle or dark.
     *
     * @param syncPending  whether a sync waits for its time
     * @param lookMoves    whether a timed look (the active look, a door swing, the power motion, a
     *                     moving pose) still has to end
     * @param puffsPending whether a fault smoke puff is still to come
     * @param needsTick    whether the machine asks for the tick itself ({@link #needsTick})
     * @param countsToDark whether a dark line still has ticks of grace to check
     */
    static boolean staysAwake(boolean syncPending, boolean lookMoves, boolean puffsPending,
            boolean needsTick, boolean countsToDark) {
        return syncPending || lookMoves || puffsPending || needsTick || countsToDark;
    }

    /**
     * Updates the machine's pose before the renderer and sync decisions for this tick, and runs
     * the rules that count once per tick. A replayed tick calls it too: there a subclass leaves out
     * what is only look and settles it in {@link #afterReplay}.
     */
    protected void beforeEdges(long gameTime) {
    }

    /** Sends the next update at this tick's edge check, together with any pending changes. */
    protected final void markSyncDue() {
        markSyncDirty();
        if (this.syncDueAt != NO_SYNC_DUE && this.level != null) {
            this.syncDueAt = ruleTime();
        }
    }

    /** Returns true for a steady pose that needs the renderer. */
    protected boolean holdsPose() {
        return false;
    }

    /** Returns true while a pose needs another edge check on the next tick. */
    protected boolean poseMoves(long gameTime) {
        return false;
    }

    /**
     * Returns true while the machine needs another edge check on the next tick for a reason that
     * no look shows, such as a count of the ticks in which it only waits. Unlike
     * {@link #poseMoves} it changes no look, and it sends no sync. The base asks at the end of
     * each edge check, with or without a static model, so a machine that sleeps is not asked:
     * when the reason begins outside a tick, wake the work loop with {@link #markRulesDirty}, as
     * every slot change and every load do. It must not change the machine. The default is false.
     *
     * @param gameTime the game time of this tick
     */
    protected boolean needsTick(long gameTime) {
        return false;
    }

    /**
     * Returns the master's block state with the machine's own values, such as a light level. The
     * base calls it at each edge check with the look that it worked out, and sets the result
     * only when it differs from the block's state, as one block change that also sends the update
     * tag. The flags of this tick are set by then, so {@link #isPowered} and {@link #isActive} are
     * right in it. Set only properties that the machine's own block class adds
     * ({@link MachineBlockFactory}): the base owns those of {@link MachineBlock}. Give the same
     * values while nothing changed, and allocate nothing. The default is the look as given.
     *
     * @param look the master's block state with the look of this tick
     * @return the state to set
     */
    protected BlockState adjustLook(BlockState look) {
        return look;
    }

    /** Returns the number of edge checks on this instance for the GameTests. */
    public int edgeChecks() {
        return this.edgeChecks;
    }

    /**
     * Sets the flags from this tick (the work edge plays the {@code start} sound), then the
     * master's {@code ANIMATED} (also while the screen is open or the door swings,
     * {@link #screenAnimated}) and, while the block model draws the machine, its
     * {@code POWERED} ({@link #lookState}) with the machine's own values ({@link #adjustLook}),
     * then sends a sync that is due and the smoke puffs that are due. A change of any of them is
     * one block change, which sends the update tag with it, so it also sends a pending sync early.
     * It asks for the next tick while one is needed ({@link #staysAwake}). A machine with screens
     * ({@link #hasScreens}) plays {@code powerDown} when its powered flag falls, even at idle. It
     * stays {@code ANIMATED} through the power motion after a powered flag change and, with power,
     * while a job that does not run holds progress ({@link #holdsProgress}).
     */
    private void updateEdges(Level level, long now) {
        beforeEdges(now);
        this.edgeChecks++;
        boolean working = this.working;
        int newFlags = (working ? FLAG_ACTIVE : 0) | (powered() ? FLAG_POWERED : 0);
        if (newFlags != this.flags) {
            if (((newFlags ^ this.flags) & FLAG_POWERED) != 0) {
                this.powerFlipGameTime = now;
                // The first frame of the power motion needs this tick, even with no block change.
                this.syncDueAt = now;
                if ((newFlags & FLAG_POWERED) == 0 && hasScreens()) {
                    playStateSound(this.definition.sounds().powerDown());
                }
            }
            if ((newFlags & ~this.flags & FLAG_ACTIVE) != 0) {
                playStateSound(this.definition.sounds().start());
            }
            this.flags = newFlags;
            markSyncDirty();
        }
        boolean lookMoves = showLook(level, now);
        sendDuePuffs(level, now);
        // The next tick must run for a sync that is not due yet, for the end of the look (the
        // active look, door swing or power motion), for a puff still to come or because the
        // machine asks. Held progress keeps the renderer until a change to the job or power wakes
        // the work loop.
        this.edgesPending = staysAwake(this.syncDueAt != NO_SYNC_DUE, lookMoves,
                this.faultSmoke.pending(), needsTick(now), countsToDark());
    }

    /**
     * Sets the block state to the look of this tick, by the flags as they are, or sends a sync that
     * is due.
     *
     * @return true while the active look, a door swing, the power motion or a pose still has to end
     */
    private boolean showLook(Level level, long now) {
        boolean working = this.working;
        BlockState state = getBlockState();
        boolean assembled = isAssembled();
        boolean staticModel = hasStaticModel();
        boolean screens = staticModel && hasScreens();
        boolean showHeldProgress = screens && isPowered() && holdsProgress();
        boolean turningOff = isDark() && this.darkSinceGameTime != NO_POWER_FLIP
                && now - this.darkSinceGameTime < ACTIVE_LOOK_TICKS;
        boolean timedLook = animated(assembled, working || turningOff, now, this.lastWorkGameTime)
                || (screens && ScreenTimes.inPowerMotion(isPowered(), this.powerFlipGameTime, now))
                || poseMoves(now);
        boolean animated = !staticModel || showHeldProgress || timedLook || holdsPose()
                || screenAnimated(this.screenOpen, this.screenFlipGameTime, this.doorAngleAtFlip,
                        now);
        BlockState look = adjustLook(lookState(state, animated, isPowered()));
        if (look != state) {
            countSync();
            level.setBlock(this.worldPosition, look, ANIMATED_FLAGS);
        } else if (now >= this.syncDueAt) {
            sendSync(level);
        }
        return staticModel && assembled && !working
                && (timedLook || DoorSwing.moving(this.screenOpen, this.screenFlipGameTime,
                        this.doorAngleAtFlip, now, 0.0F));
    }

    /** Returns true while a job that does not run has progress. */
    private boolean holdsProgress() {
        List<MachineTask> all = tasks();
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            if (!task.running() && task.progressTicks() > 0) {
                return true;
            }
        }
        return false;
    }

    /** Returns false for a machine whose model does not fit one block model. */
    protected boolean hasStaticModel() {
        return true;
    }

    /**
     * Returns whether the idle block model gives way to screens showing power or held progress.
     * This also enables the {@code powerDown} sound on every fall of the powered flag.
     */
    protected boolean hasScreens() {
        return false;
    }

    /** Sends the fault smoke puffs that are due now ({@link #puffSmoke}). */
    private void sendDuePuffs(Level level, long now) {
        if (!this.faultSmoke.pending() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (int puffs = this.faultSmoke.takeDue(now); puffs > 0; puffs--) {
            puffSmoke(serverLevel);
        }
    }

    private void sendSync(Level level) {
        countSync();
        BlockState state = getBlockState();
        level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    private void countSync() {
        this.syncDueAt = NO_SYNC_DUE;
        this.syncsSent++;
    }

    /**
     * Returns the master's block state with the look of this tick: {@code ANIMATED} as given
     * and, while the block model draws the machine ({@code ANIMATED} false), {@code POWERED} as
     * the powered flag ({@link #isPowered}), so the idle block model shows the lit or the unlit
     * look. While the renderer draws the machine, {@code POWERED} keeps its last value: work
     * changes no block state for it. Allocates nothing.
     *
     * @param state    the master's block state
     * @param animated the {@code ANIMATED} value of this tick ({@link #animated})
     * @param powered  the powered flag of this tick
     * @return the state to set; {@code state} itself when nothing changes
     */
    static BlockState lookState(BlockState state, boolean animated, boolean powered) {
        BlockState look = state.setValue(MachineBlock.ANIMATED, animated);
        return animated ? look : look.setValue(MachineBlock.POWERED, powered);
    }

    /**
     * Returns the master's {@code ANIMATED} value: true while the machine is not fully
     * assembled, while it works or turns off, and for {@link #ACTIVE_LOOK_TICKS} ticks after
     * its last tick of work.
     *
     * @param assembled     whether every part is placed
     * @param active        whether the machine works or turns off
     * @param gameTime      the game time now
     * @param workStoppedAt the game time of the last tick of work; {@code Long.MIN_VALUE} for a
     *                      machine that has not worked
     * @return true when the block entity renderer draws the machine
     */
    static boolean animated(boolean assembled, boolean active, long gameTime,
            long workStoppedAt) {
        return !assembled || active || workStoppedAt > gameTime - ACTIVE_LOOK_TICKS;
    }

    /**
     * Handles a change of the energy buffer: marks the chunk for saving, with no comparator
     * update (the machine gives no comparator signal) and no allocation, since the work loop
     * takes energy every working tick. On the server, when the powered value now and the powered
     * flag disagree, or an idle buffer gains energy, it asks for a tick. While {@code NO_POWER}
     * is set it also marks the rules dirty. The work loop decides about power from the energy it
     * reads itself, so a simulated fill that a loader takes back (NeoForge fills, then sets the
     * old value) costs at most one extra rules check and one edge check, sends nothing, and is
     * not energy that came in for the five-second rule ({@link #payPower}).
     */
    private void energyChanged() {
        markPowerForSave();
        if (this.level != null && !this.level.isClientSide()) {
            boolean idleRise = isIdle() && this.energy.getEnergy() > this.energyAtLastTick;
            if (idleRise || powered() != isPowered()) {
                this.edgesPending = true;
            }
        }
        if ((this.issueMask & NO_POWER_BIT) != 0) {
            markRulesDirty();
        }
    }

    /**
     * Returns the update tag: only the sync data ({@link #writeSync}), under one key that a save
     * never has, so that {@link #loadAdditional} tells the two apart.
     */
    @Override
    public final CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(problemPath(), Constants.LOG)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
            writeSync(output.child(SYNC_TAG));
            return output.buildResult();
        }
    }

    /** Returns the packet that sends the update tag to the clients that see the machine. */
    @Override
    public final ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Writes the flags, issue mask, colours, upgrade tiers, power flip time, one clock per task,
     * the screen flag with the game time and door angle of its last flip, the count of
     * {@link #settlements} and, in a wait, the tasks whose run stands. It writes no save data.
     * <p>
     * A subclass adds what its renderer or screen reads, calls {@code super}, and reads the same
     * in {@link #readSync}. When such a value changes, it calls {@link #markSyncDirty}.
     *
     * @param output where the sync data goes
     */
    protected void writeSync(ValueOutput output) {
        output.putInt(FLAGS_TAG, this.flags);
        output.putLong(POWER_FLIP_TIME_TAG, this.powerFlipGameTime);
        output.putInt(ISSUES_TAG, this.issueMask);
        if (!this.dye.isNone()) {
            output.store(DYE_TAG, MachineDye.CODEC, this.dye);
        }
        // A copy: the tag keeps the array, and the packet may be written later.
        output.putIntArray(TIERS_TAG, this.tiers.clone());
        ValueOutput.TypedOutputList<RunClock> clockList = output.list(CLOCKS_TAG, RunClock.CODEC);
        for (RunClock clock : this.clocks) {
            clockList.add(clock);
        }
        output.putBoolean(SCREEN_OPEN_TAG, this.screenOpen);
        output.putLong(SCREEN_FLIP_TIME_TAG, this.screenFlipGameTime);
        output.putFloat(DOOR_ANGLE_AT_FLIP_TAG, this.doorAngleAtFlip);
        output.putInt(SETTLEMENTS_TAG, this.settlements);
        if (this.standingTasks != 0) {
            output.putInt(STANDING_TASKS_TAG, this.standingTasks);
        }
    }

    /**
     * Reads the data that {@link #writeSync} wrote, on the client. A value that is missing reads
     * as 0, no power flip, a stopped clock, no tier or a closed screen with its door shut.
     * An update without dye clears both colours. Values beyond the definition's tasks and
     * upgrade slots are ignored.
     * <p>
     * A subclass reads what its {@code writeSync} adds and calls {@code super}.
     *
     * @param input the sync data
     */
    protected void readSync(ValueInput input) {
        this.flags = input.getIntOr(FLAGS_TAG, 0);
        this.powerFlipGameTime = input.getLongOr(POWER_FLIP_TIME_TAG, NO_POWER_FLIP);
        this.issueMask = input.getIntOr(ISSUES_TAG, 0);
        int[] syncedTiers = input.getIntArray(TIERS_TAG).orElse(NO_TIERS);
        for (int i = 0; i < this.tiers.length; i++) {
            this.tiers[i] = i < syncedTiers.length ? syncedTiers[i] : 0;
        }
        int task = 0;
        for (RunClock clock : input.listOrEmpty(CLOCKS_TAG, RunClock.CODEC)) {
            if (task == this.clocks.length) {
                break;
            }
            this.clocks[task] = clock;
            task++;
        }
        Arrays.fill(this.clocks, task, this.clocks.length, RunClock.STOPPED);
        this.screenOpen = input.getBooleanOr(SCREEN_OPEN_TAG, false);
        this.screenFlipGameTime = input.getLongOr(SCREEN_FLIP_TIME_TAG, 0L);
        this.doorAngleAtFlip = input.getFloatOr(DOOR_ANGLE_AT_FLIP_TAG, DoorSwing.CLOSED_ANGLE);
        this.settlements = input.getIntOr(SETTLEMENTS_TAG, 0);
        this.standingTasks = input.getIntOr(STANDING_TASKS_TAG, 0);
        setDye(input.read(DYE_TAG, MachineDye.CODEC).orElse(MachineDye.NONE));
        if (this.level != null && this.level.isClientSide()
                && MachineDyeCache.client().put(this.worldPosition, this.dye)) {
            // Rebuild the section so the idle model shows the new colours.
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Writes the slot count, the slots, the stored energy, the progress of each task, whether the
     * machine works, its power flag, {@code NO_POWER} and its count of ticks on its own charge,
     * then the subclass's data ({@link #saveMachine}). It never writes sync data.
     */
    @Override
    protected final void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(SLOT_COUNT_TAG, this.items.size());
        added().putInt(PARTS_TAG, partsMask());
        ContainerHelper.saveAllItems(output, this.items);
        output.putInt(ENERGY_TAG, this.energy.getEnergy());
        List<MachineTask> all = tasks();
        int[] progress = new int[all.size()];
        int[] runTicks = new int[all.size()];
        long[] shares = new long[all.size()];
        for (int i = 0; i < progress.length; i++) {
            MachineTask task = all.get(i);
            progress[i] = task.progressTicks();
            runTicks[i] = task.currentRunTimeTicks();
            shares[i] = task.done();
        }
        output.putIntArray(PROGRESS_TAG, progress);
        added().putIntArray(TASK_RUN_TICKS_TAG, runTicks);
        added().putLongArray(TASK_SHARE_TAG, shares);
        output.putBoolean(WORKING_TAG, this.working);
        output.putBoolean(NO_POWER_TAG, isDark());
        output.putBoolean(POWERED_TAG, isPowered());
        output.putInt(UNFED_TICKS_TAG, this.unfedTicks);
        added().store(POWER_LINE_TAG, PowerLine.CODEC, this.powerLine);
        added().putBoolean(OUTSIDE_FED_TAG, this.outsideFed);
        saveLastTick();
        if (this.lostStacks.isEmpty()) {
            this.added.remove(LOST_ITEMS_TAG);
        } else {
            this.added.store(LOST_ITEMS_TAG, LOST_ITEMS_CODEC, this.loadOps, this.lostStacks);
        }
        saveMachine(output);
        AddedSave.save(output, this.added);
    }

    /**
     * Writes the clock and what the next tick needs of the last one. A save can come after the
     * network has filled the buffer: the next tick must still see that fill as energy from a line.
     */
    private void saveLastTick() {
        CompoundTag added = added();
        if (this.awayClock != NO_CLOCK) {
            added.putLong(AWAY_CLOCK_TAG, this.awayClock);
        }
        if (this.energyAtLastTick == this.energy.getEnergy()) {
            added.remove(ENERGY_AT_LAST_TICK_TAG);
        } else {
            added.putInt(ENERGY_AT_LAST_TICK_TAG, this.energyAtLastTick);
        }
        if (this.networkFilled) {
            added.putBoolean(NETWORK_FILLED_TAG, true);
        } else {
            added.remove(NETWORK_FILLED_TAG);
        }
        if (this.unpaidTicks == 0) {
            added.remove(UNPAID_TICKS_TAG);
        } else {
            added.putInt(UNPAID_TICKS_TAG, this.unpaidTicks);
        }
        if (this.credit == null) {
            added.remove(AwayCredit.SAVE_KEY);
        } else {
            DynamicOps<Tag> ops = this.level == null ? this.loadOps
                    : this.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            this.credit.save(added, ops, this.items, awayAmounts(), tasksWithNoPast());
        }
    }

    /**
     * Reads an update tag through {@link #readSync}, then, on the client, calls the client sync
     * listener ({@link #setClientSyncListener}); or reads a save. From a save it reads the slots at
     * their saved count and fits them to the layout (one warning when the counts differ), the
     * stored energy (including any surplus), the subclass's data ({@link #loadMachine}), the
     * upgrade tiers and then the progress. A save with no slot count has the layout's count and
     * missing energy counts as zero. A task with no saved progress starts at 0. Each task gets a
     * stopped clock at its saved progress, since game time went on during the unload. The saved
     * work and power states restore the flags without playing sounds or puffing smoke. Older
     * saves infer power from work, charge and {@code NO_POWER}. The line, the outside feed
     * and the counts of ticks on stored charge and of unpaid ticks also come back. A load gives no
     * new 5 s and no new grace.
     * The clock of the last tick and the credit of a wait come back only while the block entity has
     * no level; else the clock is the game time now. The rules are checked again at the next tick.
     */
    @Override
    protected final void loadAdditional(ValueInput input) {
        ValueInput sync = input.child(SYNC_TAG).orElse(null);
        if (sync != null) {
            readSync(sync);
            this.syncsRead++;
            if (this.level != null && this.level.isClientSide()) {
                clientSyncListener.accept(this);
            }
            return;
        }
        super.loadAdditional(input);
        this.handoverChecked = false;
        this.cellsChecked = false;
        this.added = AddedSave.load(input);
        int savedCount = Math.clamp(input.getIntOr(SLOT_COUNT_TAG, this.items.size()), 0,
                MAX_SAVED_SLOTS);
        NonNullList<ItemStack> saved = NonNullList.withSize(savedCount, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, saved);
        MachineLayout layout = this.definition.layout();
        this.loadOps = input.lookup().createSerializationContext(NbtOps.INSTANCE);
        loadLostStacks(layout.beyond(saved));
        this.items = layout.fit(saved, this::warnResized);
        this.energy.setEnergy(Math.max(0, input.getIntOr(ENERGY_TAG, 0)));
        loadMachine(input);
        // A load is not an upgrade change: take the tiers without the hook.
        for (int i = 0; i < this.tiers.length; i++) {
            readTier(i);
        }
        refreshShownStacks();
        // A save with only ticks needs the duration of the loaded drive, chip or bulb.
        int[] progress = input.getIntArray(PROGRESS_TAG).orElse(NO_PROGRESS);
        int[] runTicks = added().getIntArray(TASK_RUN_TICKS_TAG).orElse(NO_PROGRESS);
        long[] shares = added().getLongArray(TASK_SHARE_TAG).orElse(NO_SHARES);
        List<MachineTask> all = tasks();
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            int ticks = i < progress.length ? progress[i] : 0;
            int time = i < runTicks.length ? runTicks[i] : 0;
            long share = i < progress.length && i < shares.length ? shares[i] : 0;
            task.loadProgress(ticks, time, share);
            stopClock(i, task);
        }
        this.working = input.getBooleanOr(WORKING_TAG, false);
        this.powerLine = added().read(POWER_LINE_TAG, PowerLine.CODEC).orElse(PowerLine.NONE);
        this.outsideFed = added().getBooleanOr(OUTSIDE_FED_TAG, false);
        this.networkFilled = added().getBooleanOr(NETWORK_FILLED_TAG, false);
        this.issueMask = input.getBooleanOr(NO_POWER_TAG, false) ? NO_POWER_BIT : 0;
        makeRoomForOutsidePower();
        boolean wasPowered = input.getBooleanOr(POWERED_TAG, !isDark() && powered());
        setFlagsWithNoEdge(wasPowered);
        this.unfedTicks = Math.max(0, input.getIntOr(UNFED_TICKS_TAG, 0));
        this.unpaidTicks = Math.clamp(added().getIntOr(UNPAID_TICKS_TAG, 0), 0,
                POWER_STALL_GRACE_TICKS);
        this.energyAtLastTick =
                added().getIntOr(ENERGY_AT_LAST_TICK_TAG, this.energy.getEnergy());
        this.awayClock = this.level == null
                ? added().getLongOr(AWAY_CLOCK_TAG, NO_CLOCK)
                : this.level.getGameTime();
        loadCredit();
        markRulesDirty();
    }

    /**
     * Reads the credit of a machine that owes time, or keeps what it holds now: a hopper can put
     * something in before the first tick.
     */
    private void loadCredit() {
        this.credit = null;
        if (this.level != null || this.awayClock == NO_CLOCK) {
            return;
        }
        this.credit = AwayCredit.load(this.added, this.loadOps);
        IntList marked = baseline().markedTasks();
        List<MachineTask> all = tasks();
        for (int i = 0; i < all.size(); i++) {
            all.get(i).setNoPast(marked.contains(i));
        }
    }

    private void stopClocks() {
        List<MachineTask> all = tasks();
        for (int i = 0; i < all.size(); i++) {
            stopClock(i, all.get(i));
        }
    }

    /** Stops the clock of a task at its counted progress. The next live tick starts it again. */
    private void stopClock(int index, MachineTask task) {
        this.clocks[index] =
                new RunClock(0L, task.progressTicks(), task.currentRunTimeTicks(), false);
    }

    /** Sets the flags as if they had been so for long: no sound, smoke or motion follows. */
    private void setFlagsWithNoEdge(boolean powered) {
        this.flags = (this.working ? FLAG_ACTIVE : 0) | (powered ? FLAG_POWERED : 0);
        this.powerFlipGameTime = NO_POWER_FLIP;
        this.darkSinceGameTime = NO_POWER_FLIP;
        this.lastWorkGameTime = NEVER_WORKED;
    }

    /** A second resize can add items before the first set has dropped. */
    private void loadLostStacks(List<ItemStack> beyond) {
        this.lostStacks = beyond;
        if (beyond.isEmpty() && !this.added.contains(LOST_ITEMS_TAG)) {
            return;
        }
        this.cellsChecked = false;
        List<ItemStack> pending = this.added.read(LOST_ITEMS_TAG, LOST_ITEMS_CODEC,
                this.loadOps).orElse(List.of());
        if (beyond.isEmpty()) {
            this.lostStacks = pending;
        } else if (!pending.isEmpty()) {
            List<ItemStack> combined = new ArrayList<>(beyond.size() + pending.size());
            combined.addAll(beyond);
            combined.addAll(pending);
            this.lostStacks = List.copyOf(combined);
        }
    }

    private void warnResized(String message) {
        Constants.LOG.warn("Machine {} at {}: {}", this.definition.name(), this.worldPosition,
                message);
    }

    /** Returns the shared save compound. A subclass may change only its own keys. */
    protected final CompoundTag added() {
        return this.added;
    }

    /**
     * Writes the subclass's data after the slots. The base owns the {@code projectnublar}
     * compound and saves it after this call. Use {@link #added()} for new keys and remove a key
     * when its value is empty. Keep existing root keys in {@code output}.
     * <p>
     * The base reserves {@code lost_items}, {@code task_run_ticks}, {@code task_share},
     * {@code power_line}, {@code outside_fed}, {@code away_clock}, {@code energy_at_last_tick},
     * {@code network_filled}, {@code unpaid_ticks} and {@code away_credit} in the compound and
     * these keys at the root:
     * {@code slot_count}, {@code energy}, {@code Items}, {@code task_progress}, {@code working},
     * {@code no_power}, {@code powered} and {@code unfed_ticks} in the save, and the top-level
     * {@code sync}, which marks an update tag ({@link #loadAdditional}). The vanilla container keys
     * ({@code CustomName} and the lock) are taken too.
     *
     * @param output where the block entity is saved
     */
    protected void saveMachine(ValueOutput output) {
    }

    /**
     * Reads the subclass's data after the slots. The base owns the {@code projectnublar}
     * compound and has loaded it into {@link #added()}. Read only the subclass's keys there
     * and read its existing root keys from {@code input}.
     *
     * @param input the saved block entity
     */
    protected void loadMachine(ValueInput input) {
    }

    /** Adds no controller: no machine clip exists, and the renderer moves the bones in code. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableCache;
    }

    /**
     * Lists, for each world face, the slots that outside code may use there: the entries whose
     * {@code sideMask} has the face and that have {@code outsideInsert} or
     * {@code outsideExtract}.
     */
    private static int[][] slotsByFace(MachineLayout layout) {
        int[][] byFace = new int[FACES][];
        for (int face = 0; face < FACES; face++) {
            IntArrayList open = new IntArrayList();
            for (SlotEntry entry : layout.slots()) {
                boolean outside = entry.outsideInsert() || entry.outsideExtract();
                if (outside && (entry.sideMask() & (1 << face)) != 0) {
                    open.add(entry.index());
                }
            }
            byFace[face] = open.toIntArray();
        }
        return byFace;
    }

    /**
     * Work uses any surplus from a speed cut. A cable can supply one FE to wake a machine
     * on a dead line and one per paid tick while work spends the surplus. The last tick's
     * reading fixes the limit so repeated offers cannot keep raising it.
     */
    private final class MachineEnergyStorage extends DefaultEnergyStorage {
        MachineEnergyStorage(int capacity) {
            super(capacity, capacity, 0);
        }

        @Override
        public int getCapacity() {
            int capacity = bufferCapacityFe();
            if (powerLine == PowerLine.DARK && energyAtLastTick > capacity
                    && energyAtLastTick != NO_ENERGY_READING && getEnergy() >= energyAtLastTick
                    && (isDark() || (outsideFed && working && ratedDraw > 0))) {
                return energyAtLastTick + 1;
            }
            return capacity;
        }

        private int roomAt(int capacity) {
            return canFill() ? Math.max(0, capacity - getEnergy()) : 0;
        }

        // Balm's fill reads the fixed capacity and transfer limit from its constructor.
        @Override
        public int fill(int maxFill, boolean simulate) {
            return accept(maxFill, roomAt(getCapacity()), simulate);
        }

        private int accept(int offered, int room, boolean simulate) {
            int accepted = Math.clamp(offered, 0, room);
            if (accepted > 0 && !simulate) {
                setEnergy(getEnergy() + accepted);
            }
            return accepted;
        }

        /** A handover would overwrite any FE that entered the temporary buffer. */
        @Override
        public boolean canFill() {
            return isAssembled() && !isHandoverPending() && super.canFill();
        }

        @Override
        public void setChanged() {
            energyChanged();
        }
    }

    /**
     * The server's menu data: it reads the machine's values at each read, so an open menu sends
     * a value only when it changes. It ignores a write; the client menu keeps its own copy.
     */
    private final class MenuData implements ContainerData {
        @Override
        public int get(int index) {
            return switch (index) {
                case MachineMenu.DATA_ISSUES -> MachineBlockEntity.this.issueMask;
                case MachineMenu.DATA_FLAGS -> MachineBlockEntity.this.flags;
                case MachineMenu.DATA_ENERGY_PER_MILLE -> energyPerMille();
                default -> tasks().get(index - MachineMenu.DATA_FIRST_TASK).perMille();
            };
        }

        @Override
        public void set(int index, int value) {
            // The values are the machine's own; only the client menu stores what it is sent.
        }

        @Override
        public int getCount() {
            return MachineMenu.dataSlotCount(MachineBlockEntity.this.definition);
        }

        private int energyPerMille() {
            int capacity = bufferCapacityFe();
            return capacity < 1
                    ? 0
                    : MachineProgress.perMille(MachineBlockEntity.this.energy.getEnergy(),
                            capacity);
        }
    }
}
