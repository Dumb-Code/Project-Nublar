package net.dumbcode.projectnublar.power;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.power.api.PowerLine;
import net.dumbcode.projectnublar.power.rule.LineWait;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

/**
 * The power networks of one server level (F1.11): one manager per level, kept in the level's saved
 * data storage ({@link #get}) and made on first use. It saves the records of the lines ({@link
 * LineRecord}) and no network: it builds the networks again from the loaded blocks.
 *
 * <p><b>Membership.</b> A member block entity notes its position at {@link #queue} (through {@link
 * PowerHooks}) when it is placed, broken, loaded or unloaded, and a conduit or a generator notes a
 * neighbour that changed and is no conductor; a hook only notes, it never reads the world. At its
 * tick ({@link #tick}) the manager takes the whole queue once, so every change of a tick, and a
 * whole chunk that loaded, makes one rebuild pass:
 *
 * <ul>
 *   <li>a new conductor floods out to the conductors next to it that are on no network; the group
 *       joins the network next to it, and with several networks next to it the largest one (by
 *       conductors; the lower id on a tie) adopts the others and keeps its id and object;
 *   <li>a known conductor that changed or left marks its network invalid, and so does an endpoint
 *       block that came or went next to a conductor (each network keeps the endpoint blocks that
 *       touch it, its contacts); an invalid network is dropped and one flood fill builds the new
 *       networks from its conductors that are still there;
 *   <li>any other change next to a conductor makes no pass.
 * </ul>
 *
 * {@link #rebuildPasses()} rises by 1 in a tick that ran a pass and by 0 in any other tick.
 *
 * <p><b>Loaded chunks only.</b> The manager reads a position only through the chunk that holds it
 * now ({@code ServerChunkCache.getChunkNow}), so it never loads a chunk. A position whose chunk is
 * still loading stays queued until the chunk is there; a position whose chunk is going away is
 * dropped. A chunk at the edge of the loaded area keeps its block entities in memory, and no hook
 * tells when it is loaded again. So a pass that drops a network keeps the conductors that it cannot
 * read ({@link #sleepingConductors}) and looks at them when their chunk is back. A conductor that
 * reaches toward a position in a chunk that is not loaded gives its network an open end ({@link
 * PowerNetwork#isOpen()}).
 *
 * <p><b>Heartbeat.</b> Every {@value #HEARTBEAT_TICKS} ticks, offset by its id, a network checks
 * one random member (a conductor or an endpoint) against the world and looks at its open ends
 * again; a member whose loaded chunk no longer holds it, or an open end whose chunk has loaded,
 * marks it invalid. This finds a member that left with no hook (a world editor) and a neighbour
 * that loaded with no hook.
 *
 * <p><b>Energy.</b> After the membership pass, the tick runs each network once ({@link
 * PowerNetwork#run}): the generators' offer goes to the endpoints by the split of plan decision 7.
 * The tick runs at the end of the level's tick, after every block entity ticked: a generator has
 * burned and a machine has paid its draw, so the fill lands in the room that the draw left, and the
 * machine sees it as energy that came in at its next tick. A network computes its demand and supply
 * sums only after a membership change or a {@link #demandChanged}, never on a quiet tick, and then
 * applies the overload rule: too much demand trips every generator on it. Each network shows its
 * cached load to its generators every {@value PowerNetwork#LOAD_REFRESH_TICKS} ticks, for their
 * hover box. After every network fed, each network whose flag or members changed tells its
 * consumers the combined state ({@link #lineAt}). A consumer on two networks has power while either
 * does. A consumer on no network keeps its last state until every cell and its neighbours are
 * loaded.
 *
 * <p><b>Grid memory.</b> Before its sums and its feed, each network checks its generators ({@link
 * PowerNetwork#holdsGridMemory}): a network that is open or has a generator that is away (its chunk
 * is not loaded or does not tick), and has no generator that ticks, keeps its last {@code powered}
 * flag and skips its sums, its feed and its consumers' news for that tick. A network that a pass
 * builds from the conductors of a powered network starts powered, so it keeps the flag when the
 * pass ran while a generator was away.
 *
 * <p><b>Lines.</b> The networks that share a lab machine are one line. The generators and the lab
 * machines on it are its members ({@link AwayMember}); every other user is the rest. The manager
 * keeps a {@link LineRecord} for each line with a finished generator: while no network of the line
 * is in grid memory, it makes the record again after each sums pass and notes the time of each feed
 * in it. The record keeps the parts that are not loaded. From the record and the loaded blocks the
 * manager works out what the line may do in the tick that comes ({@link LineWait.Verdict}), before
 * the block entities tick ({@link #beforeTick}). A member does only a tick that its line allowed.
 * While a part of the line is away, the line waits: its members stand still, and its networks keep
 * their state. After the tick a line feeds only when each member that was allowed did its tick, and
 * at most once for a game time. A line that is whole again owes the ticks since its last feed: it
 * replays them one by one, by the rules of a loaded lab ({@link LineSettlement}). All lines of the
 * level share one budget for it in each tick, so a long time away takes some ticks, and between two
 * of them the line is an ordinary one that waits. The manager finds a member by its position at
 * each use and keeps no block entity, because another one can take its place. In play the verdicts
 * are still switched off ({@link #setAwayReplayForTests}): each member ticks, and the catch-up burn
 * of a generator runs.
 *
 * <p><b>Machine tabs.</b> The machines on one network show each other as tabs ({@link
 * #machinesLinkedTo}): the loader entry points set it as the lookup of {@code MachineNetworks},
 * because no class of the machine package may name this package.
 *
 * <p>The tick of a manager with no change and no heartbeat due reads a few fields per network and
 * allocates nothing. Game-thread only: call every method on the server thread.
 */
public final class PowerNetworkManager extends SavedData {
    /** Ticks between two heartbeats of one network. */
    public static final int HEARTBEAT_TICKS = 60;

    /**
     * The member ticks that all lines of the level together may replay in one level tick, where one
     * member that does one replayed tick is 1. It is 10 ms of a level tick at the largest measured
     * cost: 1,235 ns for a member tick of a generator and an Incubator with nine eggs.
     */
    public static final int REPLAY_MEMBER_TICKS_PER_LEVEL_TICK = 8_000;

    /** The saved form: the records of the level's lines. */
    public static final Codec<PowerNetworkManager> CODEC =
            LineRecord.CODEC
                    .sizeLimitedListOf(LineRecord.MAX_ENTRIES)
                    .fieldOf("lines")
                    .codec()
                    .xmap(PowerNetworkManager::new, manager -> manager.lines.records());

    private static final SavedDataType<PowerNetworkManager> TYPE =
            new SavedDataType<>(
                    Constants.modLoc("power_networks"),
                    () -> new PowerNetworkManager(List.of()),
                    CODEC,
                    null);

    private static final Direction[] DIRECTIONS = Direction.values();

    /** The tab order of linked machines (plan decision 13). */
    private static final Comparator<LinkedMachine> CHAIN_ORDER =
            Comparator.comparingInt(LinkedMachine::rank)
                    .thenComparingInt(machine -> machine.master().getX())
                    .thenComparingInt(machine -> machine.master().getY())
                    .thenComparingInt(machine -> machine.master().getZ());

    /**
     * The noted positions in the order they came, each once ({@link #queuedSet}); {@link
     * #takeQueue} swaps it with {@link #taking}, so taking the queue allocates nothing.
     */
    private LongArrayList queued = new LongArrayList();

    private LongArrayList taking = new LongArrayList();
    private final LongOpenHashSet queuedSet = new LongOpenHashSet();

    /** The conductors to flood from in this tick's pass; empty between ticks. */
    private final LongArrayList seeds = new LongArrayList();

    /** Endpoints to check after this pass, including blocks that loaded without their cable. */
    private final LongArrayList droppedEndpoints = new LongArrayList();

    /** A missing chunk can hide the last connection. Check again at the heartbeat. */
    private final LongOpenHashSet deferredEndpoints = new LongOpenHashSet();

    private final Long2ObjectOpenHashMap<PowerNetwork> networkByConductor =
            new Long2ObjectOpenHashMap<>();
    // The slot in the owner's tier and link lists. A new neighbour can update it in place.
    private final Long2IntOpenHashMap conductorSlots = new Long2IntOpenHashMap();
    private final List<PowerNetwork> networks = new ArrayList<>();
    private final Set<PowerNetwork> invalid = new ReferenceOpenHashSet<>();

    /**
     * By chunk, the conductors of dropped networks that are in memory while their chunk is not
     * loaded. A conductor that leaves the memory too goes from here: its load notes it again.
     */
    private final Long2ObjectOpenHashMap<LongOpenHashSet> sleepingConductors =
            new Long2ObjectOpenHashMap<>();

    /** The conductors whose own hook ran in this pass while their chunk was not there. */
    private final LongOpenHashSet unloadedConductors = new LongOpenHashSet();

    /** Whether the lines get a verdict before each tick; see {@link #setAwayReplayForTests}. */
    private boolean awayReplay;

    /** The lines that the networks make, with their records. */
    private final PowerLines lines;

    /** The level of this manager, from {@link #get}; null in a manager that a codec made. */
    private @Nullable ServerLevel ownLevel;

    /** The position that the current read uses; never kept past one read. */
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private int nextNetworkId;
    private int rebuildPasses;
    private long sumsComputed;

    private PowerNetworkManager(List<LineRecord> saved) {
        this.lines = new PowerLines(this, saved);
    }

    /**
     * Returns the manager of {@code level}, made on the first call.
     *
     * @param level the server level
     * @return the level's one manager
     */
    public static PowerNetworkManager get(ServerLevel level) {
        PowerNetworkManager manager = level.getDataStorage().computeIfAbsent(TYPE);
        manager.ownLevel = level;
        return manager;
    }

    /**
     * Installs the managers' handler in {@link PowerHooks}: a member change goes to the manager of
     * its level, and a conduit's arms follow {@link PowerMembers}. The NeoForge and Fabric entry
     * points call it once at start-up, on both sides.
     */
    public static void installHooks() {
        PowerHooks.install(new Hooks());
    }

    /**
     * Notes a member change at {@code pos}; the next {@link #tick} handles it. It reads nothing.
     *
     * @param pos the position of a member that was placed, broken, loaded or unloaded
     */
    public void queue(BlockPos pos) {
        queue(pos.asLong());
    }

    private void queue(long pos) {
        if (this.queuedSet.add(pos)) {
            this.queued.add(pos);
        }
    }

    /**
     * Notes that the rated draw of the consumer at {@code pos} or the supply of the generator at
     * {@code pos} changed: the network of that generator, and each network that has that consumer
     * as an endpoint, computes its sums again at the next tick. It reads nothing.
     *
     * @param pos a generator's position, or a consumer's (for a machine, its master cell)
     */
    public void demandChanged(BlockPos pos) {
        long packed = pos.asLong();
        PowerNetwork own = this.networkByConductor.get(packed);
        if (own != null) {
            own.markSumsDirty();
        }
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            if (network.hasEndpoint(packed)) {
                network.markSumsDirty();
            }
        }
    }

    /**
     * Runs the manager once; the level tick hook of each loader calls it at the end of the level's
     * tick. It checks the networks whose heartbeat is due, takes the queue and runs one rebuild
     * pass when anything changed, then feeds each network and brings the records up to date.
     *
     * @param level this manager's level
     */
    public void tick(ServerLevel level) {
        if (!level.tickRateManager().runsNormally()) {
            return;
        }
        checkHeartbeats(level);
        if (!this.sleepingConductors.isEmpty()) {
            wakeConductors(level);
        }
        if (!this.queued.isEmpty() || !this.invalid.isEmpty()) {
            updateMembership(level);
        }
        this.sumsComputed += this.lines.runNetworks(level, this.awayReplay);
        this.lines.updateRecords(level);
    }

    /** Queues the sleeping conductors whose chunk is loaded again. */
    private void wakeConductors(ServerLevel level) {
        ObjectIterator<LongOpenHashSet> chunks = this.sleepingConductors.values().iterator();
        while (chunks.hasNext()) {
            LongIterator conductors = chunks.next().iterator();
            long first = conductors.nextLong();
            if (chunkAt(level, first) != null) {
                queue(first);
                while (conductors.hasNext()) {
                    queue(conductors.nextLong());
                }
                chunks.remove();
            }
        }
    }

    private void letSleep(long conductor) {
        this.sleepingConductors
                .computeIfAbsent(chunkKey(conductor), key -> new LongOpenHashSet())
                .add(conductor);
    }

    /** Forgets a sleeping conductor whose chunk left the memory. */
    private void forgetSleeping(long conductor) {
        long key = chunkKey(conductor);
        LongOpenHashSet conductors = this.sleepingConductors.get(key);
        if (conductors != null && conductors.remove(conductor) && conductors.isEmpty()) {
            this.sleepingConductors.remove(key);
        }
    }

    private static long chunkKey(long pos) {
        return ChunkPos.pack(
                SectionPos.blockToSectionCoord(BlockPos.getX(pos)),
                SectionPos.blockToSectionCoord(BlockPos.getZ(pos)));
    }

    /** Takes the queue once and runs one rebuild pass when anything changed. */
    private void updateMembership(ServerLevel level) {
        takeQueue(level);
        if (!this.seeds.isEmpty() || !this.invalid.isEmpty()) {
            rebuild(level);
            this.seeds.clear();
            this.rebuildPasses++;
            this.lines.markStale();
        }
        this.unloadedConductors.clear();
        tellOrphans(level);
        this.lines.groupIfStale();
    }

    /**
     * Returns the combined state without reading a block. A network in grid memory counts with its
     * last flag.
     *
     * @param endpoint the packed position of a consumer or a machine's master cell
     */
    PowerLine lineAt(long endpoint) {
        PowerLine line = PowerLine.NONE;
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            if (network.hasEndpoint(endpoint)) {
                if (network.isPowered()) {
                    return PowerLine.LIT;
                }
                line = PowerLine.DARK;
            }
        }
        return line;
    }

    /**
     * Returns the master cells of the framework machines on every network that has the machine at
     * {@code master} as an endpoint (a cell of it touches a conductor), that machine included, in
     * chain order: the order of {@link MachineDefinitions#all()}, then x, then y, then z (plan
     * decision 13). The loader entry points set it as the machines' lookup ({@code
     * MachineNetworks.setLookup}), so it sets which machines show as tabs. A network keeps its list
     * until its membership version changes, because an open menu asks every {@code
     * MachineMenu.TAB_CHECK_TICKS} ticks; a list found while an endpoint's chunk was not loaded is
     * not kept, and the joined list of a machine on two networks is found at each call. It reads
     * each endpoint through the chunk that holds it now, so it loads no chunk.
     *
     * @param level this manager's level
     * @param master the asking machine's master cell
     * @return an unmodifiable list; empty when the machine touches no network
     */
    public List<BlockPos> machinesLinkedTo(ServerLevel level, BlockPos master) {
        long packed = master.asLong();
        PowerNetwork first = null;
        LongOpenHashSet joinedEndpoints = null;
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            if (!network.hasEndpoint(packed)) {
                continue;
            }
            if (first == null) {
                first = network;
                continue;
            }
            if (joinedEndpoints == null) {
                joinedEndpoints = new LongOpenHashSet(first.endpoints());
            }
            joinedEndpoints.addAll(network.endpoints());
        }
        if (first == null) {
            return List.of();
        }
        if (joinedEndpoints != null) {
            return findMachines(level, joinedEndpoints).masters();
        }
        List<BlockPos> kept = first.keptMachines();
        if (kept != null) {
            return kept;
        }
        FoundMachines found = findMachines(level, first.endpoints());
        if (found.complete()) {
            first.keepMachines(found.masters());
        }
        return found.masters();
    }

    /**
     * Finds the framework machine masters among {@code endpoints}, in chain order. An endpoint
     * whose chunk is not loaded is left out and makes the result incomplete.
     */
    private FoundMachines findMachines(ServerLevel level, LongCollection endpoints) {
        List<LinkedMachine> machines = new ArrayList<>();
        boolean complete = true;
        LongIterator iterator = endpoints.iterator();
        while (iterator.hasNext()) {
            long pos = iterator.nextLong();
            LevelChunk chunk = chunkAt(level, pos);
            if (chunk == null) {
                complete = false;
            } else if (chunk.getBlockEntity(this.cursor.set(pos))
                    instanceof MachineBlockEntity machine) {
                machines.add(
                        new LinkedMachine(chainRank(machine.definition()), machine.getBlockPos()));
            }
        }
        machines.sort(CHAIN_ORDER);
        List<BlockPos> masters = new ArrayList<>(machines.size());
        for (LinkedMachine machine : machines) {
            masters.add(machine.master());
        }
        return new FoundMachines(List.copyOf(masters), complete);
    }

    /** Returns the place of {@code definition} in {@link MachineDefinitions#all()}, from 0. */
    private static int chainRank(MachineDefinition definition) {
        int rank = 0;
        for (MachineRegistration<?> registration : MachineDefinitions.all()) {
            if (registration.definition().name().equals(definition.name())) {
                return rank;
            }
            rank++;
        }
        return rank;
    }

    /**
     * Returns the network of the conductor at {@code pos}.
     *
     * @param pos a conduit's or a generator's position
     * @return the network; null when no conductor of a network stands there
     */
    public @Nullable PowerNetwork networkOf(BlockPos pos) {
        return this.networkByConductor.get(pos.asLong());
    }

    /** Returns how many ticks ran a rebuild pass since the manager was made; for tests. */
    public int rebuildPasses() {
        return this.rebuildPasses;
    }

    /**
     * Returns how many times the manager computed a network's demand and supply sums since it was
     * made, over all the level's networks; for tests. A test that runs beside others watches its
     * own network's count ({@link PowerNetwork#sumsComputed()}).
     */
    public long sumsComputed() {
        return this.sumsComputed;
    }

    private void checkHeartbeats(ServerLevel level) {
        long gameTime = level.getGameTime();
        if (!this.deferredEndpoints.isEmpty() && gameTime % HEARTBEAT_TICKS == 0) {
            LongIterator iterator = this.deferredEndpoints.iterator();
            while (iterator.hasNext()) {
                queue(iterator.nextLong());
            }
            this.deferredEndpoints.clear();
        }
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            if (Math.floorMod(gameTime + network.id(), HEARTBEAT_TICKS) == 0
                    && !this.invalid.contains(network)
                    && (isRandomMemberGone(level, network) || hasLoadedOpenEnd(level, network))) {
                this.invalid.add(network);
            }
        }
    }

    /**
     * Returns true when one member, picked at random, is gone: its chunk is loaded and holds no
     * such member. A member in a chunk that is not loaded counts as there: a chunk at the edge of
     * the view keeps its block entities while it is not loaded and may come back with no hook, and
     * a chunk that unloads runs each member's own hook.
     */
    private boolean isRandomMemberGone(ServerLevel level, PowerNetwork network) {
        int conductors = network.conductorCount();
        int pick = level.getRandom().nextInt(conductors + network.endpointCount());
        long pos =
                pick < conductors
                        ? network.conductorAt(pick)
                        : network.endpointAt(pick - conductors);
        LevelChunk chunk = chunkAt(level, pos);
        if (chunk == null) {
            return false;
        }
        BlockPos at = this.cursor.set(pos);
        BlockState state = chunk.getBlockState(at);
        return pick < conductors
                ? !PowerMembers.isConductor(state)
                : !PowerMembers.holdsEndpoint(chunk, at, state);
    }

    private boolean hasLoadedOpenEnd(ServerLevel level, PowerNetwork network) {
        LongList openEnds = network.openEnds();
        for (int i = 0; i < openEnds.size(); i++) {
            if (chunkAt(level, openEnds.getLong(i)) != null) {
                return true;
            }
        }
        return false;
    }

    /** Takes the queue once; a position noted again while it is taken waits for the next tick. */
    private void takeQueue(ServerLevel level) {
        LongArrayList taken = this.queued;
        this.queued = this.taking;
        this.taking = taken;
        this.queuedSet.clear();
        for (int i = 0; i < taken.size(); i++) {
            take(level, taken.getLong(i));
        }
        taken.clear();
    }

    /**
     * Handles one noted position: a known conductor marks its network invalid; a new conductor
     * becomes a seed of the flood fill; another block is checked against the networks next to it
     * ({@link #checkContacts}). A position whose chunk is still loading waits in the queue for the
     * next tick; one whose chunk has gone marks the networks of the conductors around it invalid.
     */
    private void take(ServerLevel level, long pos) {
        LevelChunk chunk = chunkAt(level, pos);
        this.lines.noteMember(chunk, pos);
        // Level.isLoaded follows the chunk's ticket: true while the chunk is on its way.
        boolean unloaded = chunk == null && !level.isLoaded(this.cursor.set(pos));
        if (unloaded) {
            this.unloadedConductors.add(pos);
            forgetSleeping(pos);
        }
        PowerNetwork known = this.networkByConductor.get(pos);
        if (known != null) {
            this.invalid.add(known);
            return;
        }
        if (chunk == null) {
            if (unloaded) {
                invalidateAround(pos);
            } else {
                queue(pos);
            }
            return;
        }
        BlockState state = chunk.getBlockState(this.cursor.set(pos));
        if (PowerMembers.isConductor(state)) {
            this.seeds.add(pos);
            // A conductor can replace a contact before the removal hook is processed.
            checkContacts(level, pos, state, null);
        } else {
            BlockPos endpoint = PowerMembers.endpointOf(level, this.cursor.set(pos), state);
            checkContacts(level, pos, state, endpoint);
        }
    }

    /**
     * Checks for a new contact or a contact that disappeared or changed master. A new contact for a
     * known endpoint needs only a link. A lost contact needs a fresh flood.
     */
    private void checkContacts(
            ServerLevel level, long pos, BlockState state, @Nullable BlockPos endpoint) {
        long endpointPos = endpoint == null ? 0L : endpoint.asLong();
        boolean hasNeighbour = false;
        for (Direction side : DIRECTIONS) {
            long adjacent = BlockPos.offset(pos, side);
            PowerNetwork network = this.networkByConductor.get(adjacent);
            if (network == null) {
                continue;
            }
            if (endpoint == null) {
                if (network.touches(pos)) {
                    this.invalid.add(network);
                }
                continue;
            }
            Direction face = side.getOpposite();
            if (!joinsAt(level, adjacent, face, state)) {
                continue;
            }
            hasNeighbour = true;
            if (!network.hasEndpoint(endpointPos) || network.contactMoved(pos, endpointPos)) {
                this.invalid.add(network);
            } else {
                network.link(this.conductorSlots.get(adjacent), face);
                network.addContact(pos, endpointPos);
            }
        }
        // The master also loads when its last cable was removed while it was away.
        if (!hasNeighbour && endpoint != null && endpointPos == pos) {
            this.droppedEndpoints.add(pos);
        }
    }

    /** Checks the loaded conductor beside a changed contact or a newly loaded end. */
    private boolean joinsAt(ServerLevel level, long pos, Direction side, BlockState neighbour) {
        LevelChunk chunk = chunkAt(level, pos);
        if (chunk == null) {
            return false;
        }
        BlockState state = chunk.getBlockState(this.cursor.set(pos));
        return PowerMembers.isConductor(state) && PowerMembers.joins(state, side, neighbour);
    }

    private void invalidateAround(long pos) {
        for (Direction side : DIRECTIONS) {
            PowerNetwork network = this.networkByConductor.get(BlockPos.offset(pos, side));
            if (network != null) {
                this.invalid.add(network);
            }
        }
    }

    /**
     * Drops the invalid networks, then floods out from every seed that is on no network yet: each
     * connected group of conductors joins the networks it touches, or becomes a new network. A new
     * network that holds a conductor of a dropped network that was powered starts powered.
     */
    private void rebuild(ServerLevel level) {
        LongArrayList seeds = this.seeds;
        LongOpenHashSet poweredConductors = new LongOpenHashSet();
        for (PowerNetwork network : this.invalid) {
            if (network.isPowered()) {
                poweredConductors.addAll(network.conductors());
            }
            this.droppedEndpoints.addAll(network.endpoints());
            dissolve(network, seeds);
        }
        this.invalid.clear();
        LongOpenHashSet visited = new LongOpenHashSet();
        // A join may add seeds (a conductor at a loaded open end), so the size is read each time.
        for (int i = 0; i < seeds.size(); i++) {
            long seed = seeds.getLong(i);
            if (this.networkByConductor.containsKey(seed) || !visited.add(seed)) {
                continue;
            }
            if (!isConductorAt(level, seed)) {
                if (chunkAt(level, seed) == null && !this.unloadedConductors.contains(seed)) {
                    letSleep(seed);
                }
                continue;
            }
            Flood flood =
                    new Flood(
                            level,
                            visited,
                            new PowerNetwork(this.nextNetworkId++),
                            poweredConductors);
            flood.fill(seed);
            join(level, flood, seeds);
        }
    }

    /**
     * Reports a lost connection only after every network has had a chance to join. If any line
     * remains, let it report after the feed. A missing chunk can hide a cable at any cell.
     */
    private void tellOrphans(ServerLevel level) {
        for (int i = 0; i < this.droppedEndpoints.size(); i++) {
            long pos = this.droppedEndpoints.getLong(i);
            if (hasRemainingLine(pos)) {
                continue;
            }
            LevelChunk chunk = chunkAt(level, pos);
            if (chunk == null
                    || !(chunk.getBlockEntity(this.cursor.set(pos))
                            instanceof PowerConsumer consumer)) {
                continue;
            }
            boolean missing =
                    consumer instanceof MachineBlockEntity machine
                            ? machine.anyCell(cell -> isNextToMissingChunk(level, cell.asLong()))
                            : isNextToMissingChunk(level, pos);
            if (missing) {
                this.deferredEndpoints.add(pos);
            } else {
                consumer.powerLineChanged(PowerLine.NONE);
            }
        }
        this.droppedEndpoints.clear();
    }

    /** Returns true when a block next to {@code pos} lies in a chunk that is not loaded. */
    private static boolean isNextToMissingChunk(ServerLevel level, long pos) {
        for (Direction side : DIRECTIONS) {
            if (chunkAt(level, BlockPos.offset(pos, side)) == null) {
                return true;
            }
        }
        return false;
    }

    /** Asks each remaining line to report, since one of them may be in grid memory. */
    private boolean hasRemainingLine(long pos) {
        boolean found = false;
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            if (network.hasEndpoint(pos)) {
                network.requestConsumerUpdate();
                found = true;
            }
        }
        return found;
    }

    /** Drops {@code network}; its conductors become seeds of the flood fill. */
    private void dissolve(PowerNetwork network, LongArrayList seeds) {
        this.networks.remove(network);
        LongList conductors = network.conductors();
        for (int i = 0; i < conductors.size(); i++) {
            long pos = conductors.getLong(i);
            this.networkByConductor.remove(pos);
            this.conductorSlots.remove(pos);
            seeds.add(pos);
        }
    }

    /**
     * Puts a flooded group on a network: a new network when it touches none; else the largest
     * network that it touches adopts the group and the other networks.
     */
    private void join(ServerLevel level, Flood flood, LongArrayList seeds) {
        PowerNetwork adopter = largestOf(flood.touched);
        if (adopter == null) {
            this.networks.add(flood.piece);
            index(flood.piece, flood.piece);
            return;
        }
        for (PowerNetwork other : flood.touched) {
            if (other != adopter) {
                adopter.adopt(other);
                index(other, adopter);
                this.networks.remove(other);
                // A dropped network must not be dissolved later; its rebuild passes to the adopter.
                if (this.invalid.remove(other)) {
                    this.invalid.add(adopter);
                }
            }
        }
        adopter.adopt(flood.piece);
        index(flood.piece, adopter);
        adopter.markMembershipChanged();
        resolveLoadedOpenEnds(level, adopter, seeds);
    }

    /** Returns the network with the most conductors, the lower id on a tie; null for none. */
    private static @Nullable PowerNetwork largestOf(Set<PowerNetwork> candidates) {
        PowerNetwork largest = null;
        for (PowerNetwork candidate : candidates) {
            if (largest == null
                    || candidate.conductorCount() > largest.conductorCount()
                    || (candidate.conductorCount() == largest.conductorCount()
                            && candidate.id() < largest.id())) {
                largest = candidate;
            }
        }
        return largest;
    }

    /** Indexes the conductors just appended to the owner, including their new link slots. */
    private void index(PowerNetwork from, PowerNetwork owner) {
        LongList conductors = from.conductors();
        int first = owner.conductorCount() - conductors.size();
        for (int i = 0; i < conductors.size(); i++) {
            long pos = conductors.getLong(i);
            this.networkByConductor.put(pos, owner);
            this.conductorSlots.put(pos, first + i);
        }
    }

    /**
     * Looks at the open ends of an adopting network whose chunks have loaded since: a conductor on
     * no network there becomes a seed of this pass, an endpoint block there joins, and the open end
     * goes. A conductor of another network there marks both networks invalid for the next pass.
     */
    private void resolveLoadedOpenEnds(
            ServerLevel level, PowerNetwork network, LongArrayList seeds) {
        LongList openEnds = network.openEnds();
        for (int i = 0; i < openEnds.size(); i++) {
            long pos = openEnds.getLong(i);
            LevelChunk chunk = chunkAt(level, pos);
            if (chunk == null) {
                continue;
            }
            BlockPos at = this.cursor.set(pos);
            BlockState state = chunk.getBlockState(at);
            boolean conductor = PowerMembers.isConductor(state);
            BlockPos endpoint = conductor ? null : PowerMembers.endpointOf(level, at, state);
            if (!conductor && endpoint == null) {
                continue;
            }
            // endpointOf may return the cursor itself. Pack it before the next chunk read.
            long endpointPos = endpoint == null ? 0L : endpoint.asLong();
            for (Direction side : DIRECTIONS) {
                long adjacent = BlockPos.offset(pos, side);
                Direction face = side.getOpposite();
                if (this.networkByConductor.get(adjacent) != network
                        || !joinsAt(level, adjacent, face, state)) {
                    continue;
                }
                if (conductor) {
                    PowerNetwork owner = this.networkByConductor.get(pos);
                    if (owner == null) {
                        seeds.add(pos);
                        break;
                    }
                    if (owner != network) {
                        this.invalid.add(owner);
                        this.invalid.add(network);
                        break;
                    }
                    network.link(this.conductorSlots.get(pos), side);
                } else {
                    network.addEndpoint(endpointPos);
                    network.addContact(pos, endpointPos);
                }
                network.link(this.conductorSlots.get(adjacent), face);
            }
        }
        network.removeOpenEndsIf(pos -> chunkAt(level, pos) != null);
    }

    private boolean isConductorAt(ServerLevel level, long pos) {
        LevelChunk chunk = chunkAt(level, pos);
        return chunk != null && PowerMembers.isConductor(chunk.getBlockState(this.cursor.set(pos)));
    }

    /** Returns the loaded chunk that holds {@code pos}; null when it is not loaded. Never loads. */
    static @Nullable LevelChunk chunkAt(ServerLevel level, long pos) {
        return level.getChunkSource()
                .getChunkNow(
                        SectionPos.blockToSectionCoord(BlockPos.getX(pos)),
                        SectionPos.blockToSectionCoord(BlockPos.getZ(pos)));
    }

    // The lines, their records and their verdicts (PowerLines).

    /**
     * Returns the record that knows the generator or lab machine at {@code member}.
     *
     * @param member a generator's position (for an Advanced Generator, its core) or a machine's
     *     master cell
     * @return the record; null for a member of a line with no finished generator, and for one that
     *     is new on its line
     */
    public @Nullable LineRecord recordAt(BlockPos member) {
        return this.lines.recordAt(member.asLong());
    }

    /**
     * Gives each line its verdict for the tick that comes; the level tick hook of each loader calls
     * it at the start of the level's tick, before its block entities tick. It allows the generators
     * and lab machines that may tick, replays the time that a line owes, and lets the other lines
     * wait. It does nothing in frozen time, and nothing while the time away is switched off ({@link
     * #setAwayReplayForTests}).
     *
     * @param level this manager's level
     */
    public void beforeTick(ServerLevel level) {
        if (!this.awayReplay || !level.tickRateManager().runsNormally()) {
            return;
        }
        // A block that came since the last tick is on no network yet, but it may tick.
        for (int i = 0; i < this.queued.size(); i++) {
            long pos = this.queued.getLong(i);
            this.lines.noteMember(chunkAt(level, pos), pos);
        }
        this.lines.beforeTick(level, comingTick(level));
    }

    /**
     * GameTest switch: with it off (the default) the manager gives no verdict, every member ticks
     * as it did before, and the generator's catch-up burn runs.
     */
    public void setAwayReplayForTests(boolean on) {
        this.awayReplay = on;
    }

    /**
     * GameTest seam: the budget of one level tick in member ticks, in place of {@link
     * #REPLAY_MEMBER_TICKS_PER_LEVEL_TICK}.
     */
    public void setReplayBudgetForTests(int memberTicks) {
        this.lines.setReplayBudgetForTests(memberTicks);
    }

    /**
     * GameTest seam: replays all that the line of a member owes, up to the game time {@code upTo},
     * in one call, and holds its members.
     *
     * @param member a member's position, as for {@link #recordAt}
     * @param upTo the last game time to replay
     * @throws IllegalStateException if no record knows the member, or a part of the line is away
     */
    public void settleForTests(BlockPos member, long upTo) {
        this.lines.settleForTests(ownLevel(), member, upTo);
    }

    /**
     * Returns the game time of the tick that comes, for a caller at the start of the tick of {@code
     * level}. Only the Overworld moves the game time, in its own tick, and it ticks first.
     *
     * @param level this manager's level
     */
    public long comingTick(ServerLevel level) {
        long gameTime = level.getGameTime();
        return level.dimension() == Level.OVERWORLD ? gameTime + 1 : gameTime;
    }

    /**
     * Returns the verdict that the line of {@code member} would get now; changes nothing. For
     * tests.
     *
     * @param member a member's position, as for {@link #recordAt}
     * @return the verdict; {@code RUN} for a member that no record knows, because nobody waits for
     *     it
     */
    public LineWait.Verdict verdictAt(BlockPos member) {
        ServerLevel level = ownLevel();
        return this.lines.verdictAt(level, member.asLong(), comingTick(level));
    }

    /**
     * GameTest seam: moves the clocks of the loaded members of a line, and the time of its last
     * feed, back, and marks the members' chunks for saving. A member with no clock keeps none.
     *
     * @param member a member's position, as for {@link #recordAt}
     * @param ticks how far back
     * @throws IllegalStateException if no record knows the member
     */
    public void setBackForTests(BlockPos member, long ticks) {
        this.lines.setBackForTests(ownLevel(), member, ticks);
    }

    /**
     * GameTest seam: forgets the record of every line, so no line owes time. A line that feeds gets
     * a new one. The labs of earlier tests stay in the level: one of them that loads again would
     * take a part of the budget.
     */
    public void forgetLinesForTests() {
        this.lines.forgetRecordsForTests();
        setDirty();
    }

    /**
     * GameTest seam: adds a remembered load to the network of a generator in its record, as of a
     * user far away in a chunk that is not loaded.
     *
     * @param generator the generator's position
     * @param drawFePerTick the load's rated draw
     * @param lossTenThousandths the loss of its line
     * @throws IllegalStateException if no record knows the generator
     */
    public void addRestLoadForTests(BlockPos generator, int drawFePerTick, int lossTenThousandths) {
        this.lines.addRestLoadForTests(generator, drawFePerTick, lossTenThousandths);
    }

    private ServerLevel ownLevel() {
        return Objects.requireNonNull(this.ownLevel, "a manager with no level");
    }

    /** Returns the networks of the level; the caller must not change the list. */
    List<PowerNetwork> networks() {
        return this.networks;
    }

    /** Returns the network of the conductor at the packed position {@code pos}, or null. */
    @Nullable
    PowerNetwork networkOf(long pos) {
        return this.networkByConductor.get(pos);
    }

    /** Returns true while a change at {@code pos} waits for the next membership pass. */
    boolean isQueued(long pos) {
        return this.queuedSet.contains(pos);
    }

    /**
     * One flood fill: from a seed conductor through the conductors next to it that are on no
     * network, into a new network object ({@link #piece}), noting the networks it touches. The
     * piece starts powered when it takes a conductor of a dropped network that was powered.
     */
    private final class Flood {
        private final ServerLevel level;
        private final LongOpenHashSet visited;
        private final PowerNetwork piece;
        private final LongOpenHashSet poweredConductors;
        private final Set<PowerNetwork> touched = new ReferenceOpenHashSet<>();
        private final LongArrayList stack = new LongArrayList();

        private Flood(
                ServerLevel level,
                LongOpenHashSet visited,
                PowerNetwork piece,
                LongOpenHashSet poweredConductors) {
            this.level = level;
            this.visited = visited;
            this.piece = piece;
            this.poweredConductors = poweredConductors;
        }

        /** Floods from {@code seed}, a conductor in a loaded chunk that the caller has visited. */
        private void fill(long seed) {
            this.stack.add(seed);
            while (!this.stack.isEmpty()) {
                long pos = this.stack.popLong();
                // Every pushed conductor stands in a loaded chunk: visit checked it.
                LevelChunk chunk = chunkAt(this.level, pos);
                BlockState state = chunk.getBlockState(cursor.set(pos));
                int slot = this.piece.addConductor(pos, PowerMembers.conductorTier(state));
                if (this.poweredConductors.contains(pos)) {
                    this.piece.inheritPowered();
                }
                for (Direction side : DIRECTIONS) {
                    if (visit(pos, state, side)) {
                        this.piece.link(slot, side);
                    }
                }
            }
        }

        /** Returns whether this side has a loaded link. The other end records its own bit. */
        private boolean visit(long pos, BlockState state, Direction side) {
            long next = BlockPos.offset(pos, side);
            LevelChunk chunk = chunkAt(this.level, next);
            if (chunk == null) {
                if (PowerMembers.joins(state, side, null)) {
                    this.piece.addOpenEnd(next);
                }
                return false;
            }
            BlockPos at = cursor.set(next);
            BlockState nextState = chunk.getBlockState(at);
            if (!PowerMembers.joins(state, side, nextState)) {
                return false;
            }
            if (PowerMembers.isConductor(nextState)) {
                PowerNetwork other = networkByConductor.get(next);
                if (other != null) {
                    // An existing network will be adopted without visiting its conductors.
                    other.link(conductorSlots.get(next), side.getOpposite());
                    this.touched.add(other);
                } else if (this.visited.add(next)) {
                    this.stack.add(next);
                }
                return true;
            }
            BlockPos endpoint = PowerMembers.endpointOf(this.level, at, nextState);
            if (endpoint != null) {
                this.piece.addEndpoint(endpoint.asLong());
                this.piece.addContact(next, endpoint.asLong());
                return true;
            }
            return false;
        }
    }

    /**
     * One framework machine of a network, for the tab order.
     *
     * @param rank the place of the machine's definition in {@link MachineDefinitions#all()}
     * @param master the machine's master cell
     */
    private record LinkedMachine(int rank, BlockPos master) {}

    /**
     * The framework machine masters that {@link #findMachines} found.
     *
     * @param masters the masters in chain order, unmodifiable
     * @param complete false when an endpoint's chunk was not loaded, so a master may be missing
     */
    private record FoundMachines(List<BlockPos> masters, boolean complete) {}

    /** The handler that {@link #installHooks} puts in {@link PowerHooks}. */
    private static final class Hooks implements PowerHooks.Handler {
        @Override
        public void memberChanged(ServerLevel level, BlockPos pos) {
            get(level).queue(pos);
        }

        @Override
        public void demandChanged(ServerLevel level, BlockPos pos) {
            get(level).demandChanged(pos);
        }

        @Override
        public boolean awaitsVerdict(ServerLevel level) {
            return get(level).awayReplay;
        }

        @Override
        public boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
            return PowerMembers.connects(level, pos, state);
        }

        @Override
        public boolean connects(BlockGetter level, BlockPos pos, BlockState state, Direction face) {
            return PowerMembers.connects(level, pos, state, face);
        }
    }
}
