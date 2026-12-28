package net.dumbcode.projectnublar.power;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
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
import net.dumbcode.projectnublar.power.api.PowerSource;
import net.dumbcode.projectnublar.power.rule.LineWait;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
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
 * dropped. A conductor that reaches toward a position in a chunk that is not loaded gives its
 * network an open end ({@link PowerNetwork#isOpen()}).
 *
 * <p><b>Heartbeat.</b> Every {@value #HEARTBEAT_TICKS} ticks, offset by its id, a network checks
 * one random member (a conductor or an endpoint) against the world and looks at its open ends
 * again; a member whose loaded chunk no longer holds it, or an open end whose chunk has loaded,
 * marks it invalid. This finds a member that left with no hook (a world editor) and a neighbour
 * that loaded with no hook.
 *
 * <p><b>Energy.</b> After the membership pass, the tick feeds each network once ({@link
 * PowerNetwork#feed}): the generators' offer goes to the endpoints by the split of plan decision 7.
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
 * PowerNetwork#updateGridMemory}): a network that is open or has a generator that is away (its
 * chunk is not loaded or does not tick), and has no generator that ticks, keeps its last {@code
 * powered} flag and skips its sums, its feed and its consumers' news for that tick. A network that
 * a pass builds from the conductors of a powered network starts powered, so it keeps the flag when
 * the pass ran while a generator was away.
 *
 * <p><b>Lines.</b> The networks that share a lab machine are one line. The generators and the lab
 * machines on it are its members ({@link AwayMember}); every other user is the rest. The manager
 * keeps a {@link LineRecord} for each line with a finished generator: while no network of the line
 * is in grid memory, it makes the record again after each sums pass and notes the time of each feed
 * in it. The record keeps the parts that are not loaded. From the record and the loaded blocks the
 * manager works out what the line may do in the tick that comes ({@link LineWait.Verdict}). Nothing
 * acts on that verdict yet. The manager finds a member by its position at each use and keeps no
 * block entity, because another one can take its place.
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

    /** The saved form: the records of the level's lines. */
    public static final Codec<PowerNetworkManager> CODEC =
            LineRecord.CODEC
                    .sizeLimitedListOf(LineRecord.MAX_ENTRIES)
                    .fieldOf("lines")
                    .codec()
                    .xmap(PowerNetworkManager::new, manager -> manager.records);

    private static final SavedDataType<PowerNetworkManager> TYPE =
            new SavedDataType<>(
                    Constants.modLoc("power_networks"),
                    () -> new PowerNetworkManager(List.of()),
                    CODEC,
                    null);

    /** How far from a generator a test's remembered load lies: no test loads a chunk there. */
    private static final int TEST_LOAD_BLOCKS_AWAY = 1_000_000;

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

    /** The positions of the members that are loaded, on a network or not. */
    private final LongOpenHashSet loadedMembers = new LongOpenHashSet();

    private final List<Line> lines = new ArrayList<>();
    private final Long2ObjectOpenHashMap<Line> lineByMember = new Long2ObjectOpenHashMap<>();

    /** True when a network or a member came or went since the last {@link #groupLines}. */
    private boolean linesStale;

    /** True when the lines were grouped again since the last {@link #updateRecords}. */
    private boolean linesChanged;

    private final List<LineRecord> records;
    private final Long2ObjectOpenHashMap<LineRecord> recordByMember =
            new Long2ObjectOpenHashMap<>();

    /** The level of this manager, from {@link #get}; null in a manager that a codec made. */
    private @Nullable ServerLevel ownLevel;

    /** The position that the current read uses; never kept past one read. */
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private int nextNetworkId;
    private int rebuildPasses;
    private long sumsComputed;

    private PowerNetworkManager(List<LineRecord> saved) {
        this.records = new ArrayList<>(saved);
        for (LineRecord record : saved) {
            indexRecord(record);
        }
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
        if (!this.queued.isEmpty() || !this.invalid.isEmpty()) {
            updateMembership(level);
        }
        moveEnergy(level);
        updateRecords(level);
    }

    /** Takes the queue once and runs one rebuild pass when anything changed. */
    private void updateMembership(ServerLevel level) {
        takeQueue(level);
        if (!this.seeds.isEmpty() || !this.invalid.isEmpty()) {
            rebuild(level);
            this.seeds.clear();
            this.rebuildPasses++;
            this.linesStale = true;
        }
        tellOrphans(level);
        if (this.linesStale) {
            groupLines();
        }
    }

    /**
     * Computes the sums of each network that needs them and feeds each network once, except a
     * network in grid memory; then tells the consumers of each network whose flag or members
     * changed.
     */
    private void moveEnergy(ServerLevel level) {
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            if (network.updateGridMemory(level, this.cursor)) {
                continue;
            }
            if (network.needsSums()) {
                network.computeSums(level, this.cursor);
                this.sumsComputed++;
            }
            network.feed(level, this.cursor);
        }
        for (int i = 0; i < this.networks.size(); i++) {
            this.networks.get(i).tellConsumersIfDue(level, this.cursor, this);
        }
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
        noteMember(chunk, pos);
        PowerNetwork known = this.networkByConductor.get(pos);
        if (known != null) {
            this.invalid.add(known);
            return;
        }
        if (chunk == null) {
            // Level.isLoaded follows the chunk's ticket: true while the chunk is on its way.
            if (level.isLoaded(this.cursor.set(pos))) {
                queue(pos);
            } else {
                invalidateAround(pos);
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

    /** Notes whether a member stands at {@code pos}, in its chunk or in none that is loaded. */
    private void noteMember(@Nullable LevelChunk chunk, long pos) {
        boolean stands =
                chunk != null && chunk.getBlockEntity(this.cursor.set(pos)) instanceof AwayMember;
        this.linesStale |= stands ? this.loadedMembers.add(pos) : this.loadedMembers.remove(pos);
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
            if (this.networkByConductor.containsKey(seed)
                    || !visited.add(seed)
                    || !isConductorAt(level, seed)) {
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

    // The lines, their records and their verdicts.

    /** Groups the networks into lines: two networks with one lab machine are on one line. */
    private void groupLines() {
        this.linesStale = false;
        this.linesChanged = true;
        this.lines.clear();
        this.lineByMember.clear();
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            Line line = new Line(network);
            this.lines.add(line);
            for (int j = 0; j < line.generators.size(); j++) {
                this.lineByMember.put(line.generators.getLong(j), line);
            }
            LongList endpoints = network.endpoints();
            for (int j = 0; j < endpoints.size(); j++) {
                long pos = endpoints.getLong(j);
                if (!this.loadedMembers.contains(pos)) {
                    continue;
                }
                Line other = this.lineByMember.putIfAbsent(pos, line);
                if (other == null) {
                    line.machines.add(pos);
                } else if (other != line) {
                    joinLines(other, line);
                    line = other;
                }
            }
        }
    }

    private void joinLines(Line kept, Line joining) {
        kept.networks.addAll(joining.networks);
        kept.generators.addAll(joining.generators);
        kept.machines.addAll(joining.machines);
        for (int i = 0; i < joining.generators.size(); i++) {
            this.lineByMember.put(joining.generators.getLong(i), kept);
        }
        for (int i = 0; i < joining.machines.size(); i++) {
            this.lineByMember.put(joining.machines.getLong(i), kept);
        }
        this.lines.remove(joining);
    }

    /**
     * Notes this tick's feed in the record of each line that ran, and makes the record again when a
     * network of the line computed its sums. A line with a network in grid memory did not run: its
     * record stays. After a change of the lines, a record with no generator left goes.
     */
    private void updateRecords(ServerLevel level) {
        for (int i = 0; i < this.lines.size(); i++) {
            Line line = this.lines.get(i);
            if (line.generators.isEmpty() || line.holdsGridMemory()) {
                continue;
            }
            LineRecord record = this.recordByMember.get(line.generators.getLong(0));
            long sums = line.sumsComputed();
            // Another part of a line that was split may have taken the record of both.
            if (record == null || line.recordedSums != sums) {
                record = makeRecordAgain(level, line);
                line.recordedSums = sums;
            }
            record.setFedTo(level.getGameTime());
            setDirty();
        }
        if (this.linesChanged) {
            this.linesChanged = false;
            dropRecordsWithNoGenerator(level);
        }
    }

    private void dropRecordsWithNoGenerator(ServerLevel level) {
        for (int i = this.records.size() - 1; i >= 0; i--) {
            LineRecord record = this.records.get(i);
            if (!hasGenerator(level, record)) {
                removeRecord(record);
                setDirty();
            }
        }
    }

    /** Returns true while a generator of the record is on a line or in a chunk not loaded. */
    private boolean hasGenerator(ServerLevel level, LineRecord record) {
        for (LineRecord.Member member : record.members()) {
            if (member.generator()
                    && (this.lineByMember.containsKey(member.pos())
                            || chunkAt(level, member.pos()) == null)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Replaces the records that know a member of {@code line} by one new record: the members and
     * the users that are on the line now, and from the old records what is not loaded, as it was.
     */
    private LineRecord makeRecordAgain(ServerLevel level, Line line) {
        List<LineRecord> replaced = recordsOf(line);
        LongOpenHashSet behind = new LongOpenHashSet();
        List<LineRecord.Member> absent = new ArrayList<>();
        for (LineRecord record : replaced) {
            for (LineRecord.Member member : record.members()) {
                if (this.lineByMember.get(member.pos()) != line) {
                    if (canComeBack(level, line, member)) {
                        absent.add(member);
                    }
                } else if (member.behind()) {
                    behind.add(member.pos());
                }
            }
        }

        List<LineRecord.Member> members = new ArrayList<>();
        for (int i = 0; i < line.generators.size(); i++) {
            long pos = line.generators.getLong(i);
            members.add(new LineRecord.Member(pos, true, behind.contains(pos)));
        }
        for (int i = 0; i < line.machines.size(); i++) {
            long pos = line.machines.getLong(i);
            members.add(new LineRecord.Member(pos, false, behind.contains(pos)));
        }
        members.addAll(absent);

        LineRecord made =
                new LineRecord(
                        members, readNetworks(level, line, replaced, absent), level.getGameTime());
        for (LineRecord record : replaced) {
            made.keepCountsOf(record);
            removeRecord(record);
        }
        addRecord(made);
        return made;
    }

    /** Returns the records that know a member of {@code line}, each once. */
    private List<LineRecord> recordsOf(Line line) {
        List<LineRecord> found = new ArrayList<>();
        for (LongList members : List.of(line.generators, line.machines)) {
            for (int i = 0; i < members.size(); i++) {
                LineRecord record = this.recordByMember.get(members.getLong(i));
                if (record != null && !found.contains(record)) {
                    found.add(record);
                }
            }
        }
        return found;
    }

    /**
     * Returns true when a member that is not on {@code line} can still join it: its chunk is not
     * loaded, or it stands there and the part between them may be in a chunk that is not loaded.
     */
    private boolean canComeBack(ServerLevel level, Line line, LineRecord.Member member) {
        LevelChunk chunk = chunkAt(level, member.pos());
        return chunk == null || (line.isOpen() && memberAt(chunk, member) != null);
    }

    /**
     * Reads the generators and the loads of each network of {@code line}, and adds what the old
     * records know of the generators in {@code absent} and of the users that are not loaded.
     */
    private List<LineRecord.Network> readNetworks(
            ServerLevel level,
            Line line,
            List<LineRecord> replaced,
            List<LineRecord.Member> absent) {
        LongOpenHashSet absentPositions = new LongOpenHashSet();
        for (LineRecord.Member member : absent) {
            absentPositions.add(member.pos());
        }
        List<LineRecord.Network> networks = new ArrayList<>();
        for (PowerNetwork network : line.networks) {
            networks.add(readNetwork(level, network));
        }
        for (LineRecord record : replaced) {
            for (LineRecord.Network remembered : record.networks()) {
                LongList generators = new LongArrayList(remembered.generators());
                generators.removeIf(pos -> !absentPositions.contains(pos));
                List<LineRecord.RestLoad> loads = new ArrayList<>(remembered.restLoads());
                loads.removeIf(load -> chunkAt(level, load.pos()) != null);
                if (generators.isEmpty() && loads.isEmpty()) {
                    continue;
                }
                LineRecord.Network kept = new LineRecord.Network(generators, loads);
                int index = indexOfSameNetwork(line, remembered);
                if (index < 0) {
                    networks.add(kept);
                } else {
                    networks.set(index, networks.get(index).with(kept));
                }
            }
        }
        return networks;
    }

    /** Reads one network. A user whose chunk is not loaded is left out: its last reading counts. */
    private LineRecord.Network readNetwork(ServerLevel level, PowerNetwork network) {
        List<LineRecord.RestLoad> loads = new ArrayList<>();
        LongList endpoints = network.endpoints();
        for (int i = 0; i < endpoints.size(); i++) {
            long pos = endpoints.getLong(i);
            LevelChunk chunk = chunkAt(level, pos);
            if (chunk == null || this.loadedMembers.contains(pos)) {
                continue;
            }
            BlockPos at = this.cursor.set(pos);
            int draw =
                    chunk.getBlockEntity(at) instanceof PowerConsumer consumer
                            ? Math.max(0, consumer.ratedDrawFePerTick())
                            : 0;
            loads.add(new LineRecord.RestLoad(pos, draw, network.lineLossOf(at)));
        }
        return new LineRecord.Network(network.sources(), loads);
    }

    /**
     * Returns the index of the network of {@code line} that has a generator or a user of {@code
     * remembered}; -1 for none.
     */
    private int indexOfSameNetwork(Line line, LineRecord.Network remembered) {
        for (int i = 0; i < line.networks.size(); i++) {
            PowerNetwork network = line.networks.get(i);
            for (int j = 0; j < remembered.generators().size(); j++) {
                if (this.networkByConductor.get(remembered.generators().getLong(j)) == network) {
                    return i;
                }
            }
            for (LineRecord.RestLoad load : remembered.restLoads()) {
                if (network.hasEndpoint(load.pos())) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void addRecord(LineRecord record) {
        this.records.add(record);
        indexRecord(record);
    }

    private void indexRecord(LineRecord record) {
        for (LineRecord.Member member : record.members()) {
            this.recordByMember.put(member.pos(), record);
        }
    }

    private void removeRecord(LineRecord record) {
        this.records.remove(record);
        for (LineRecord.Member member : record.members()) {
            this.recordByMember.remove(member.pos(), record);
        }
    }

    /**
     * Returns the record that knows the generator or lab machine at {@code member}.
     *
     * @param member a generator's position (for an Advanced Generator, its core) or a machine's
     *     master cell
     * @return the record; null for a member of a line with no finished generator, and for one that
     *     is new on its line
     */
    public @Nullable LineRecord recordAt(BlockPos member) {
        return this.recordByMember.get(member.asLong());
    }

    /**
     * Works out what each line may do in the tick that comes. For the start of a level tick, before
     * its block entities tick. Nothing acts on the verdicts yet, and no loader calls this method.
     *
     * @param level this manager's level
     */
    public void beforeTick(ServerLevel level) {
        if (!level.tickRateManager().runsNormally()) {
            return;
        }
        long comingTick = comingTick(level);
        for (int i = 0; i < this.records.size(); i++) {
            verdictOf(level, this.records.get(i), comingTick);
        }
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
        LineRecord record = recordAt(member);
        ServerLevel own = ownLevel();
        return record == null ? LineWait.Verdict.RUN : verdictOf(own, record, comingTick(own));
    }

    private ServerLevel ownLevel() {
        return Objects.requireNonNull(this.ownLevel, "a manager with no level");
    }

    private LineWait.Verdict verdictOf(ServerLevel level, LineRecord record, long comingTick) {
        List<Line> recordLines = linesOf(record);
        Line main = mainLineOf(level, record, recordLines);
        boolean open = false;
        boolean changed = false;
        for (Line line : recordLines) {
            open |= line.isOpen();
            changed |= hasMemberNotIn(line, record);
        }

        int absent = 0;
        int owed = 0;
        boolean generatorTicks = false;
        boolean userNear = main != null && hasLoadedUser(level, main);
        for (LineRecord.Member member : record.members()) {
            MemberState state = stateOf(level, member, main, open);
            if (state == MemberState.HERE) {
                generatorTicks |= member.generator();
                userNear |= !member.generator();
                owed += owesTime(level, member, record.fedTo(), comingTick) ? 1 : 0;
            } else if (!member.behind()) {
                absent += state == MemberState.AWAY ? 1 : 0;
                changed |= state == MemberState.GONE;
            }
        }
        // The count of the wait comes with the first line that waits.
        return LineWait.verdict(
                new LineWait.LineState(changed, absent, owed, generatorTicks, userNear, 0));
    }

    /** Returns the lines that the members of {@code record} are on, each once. */
    private List<Line> linesOf(LineRecord record) {
        List<Line> found = new ArrayList<>();
        for (LineRecord.Member member : record.members()) {
            Line line = this.lineByMember.get(member.pos());
            if (line != null && !found.contains(line)) {
                found.add(line);
            }
        }
        return found;
    }

    /**
     * Returns the line whose members count as here: the one with the most members of {@code record}
     * that are loaded and tick, the first of them on a tie. Null when no such member is on a line.
     */
    private @Nullable Line mainLineOf(
            ServerLevel level, LineRecord record, List<Line> recordLines) {
        Line main = null;
        int most = 0;
        for (Line line : recordLines) {
            int count = 0;
            for (LineRecord.Member member : record.members()) {
                if (!member.behind()
                        && this.lineByMember.get(member.pos()) == line
                        && stateOf(level, member, line, false) == MemberState.HERE) {
                    count++;
                }
            }
            if (count > most) {
                main = line;
                most = count;
            }
        }
        return main;
    }

    /** Returns true when a member is on {@code line} that {@code record} does not have. */
    private boolean hasMemberNotIn(Line line, LineRecord record) {
        for (int i = 0; i < line.generators.size(); i++) {
            if (this.recordByMember.get(line.generators.getLong(i)) != record) {
                return true;
            }
        }
        for (int i = 0; i < line.machines.size(); i++) {
            if (this.recordByMember.get(line.machines.getLong(i)) != record) {
                return true;
            }
        }
        return false;
    }

    /** Returns true when a user that is no member is loaded on {@code line}. */
    private boolean hasLoadedUser(ServerLevel level, Line line) {
        for (PowerNetwork network : line.networks) {
            LongList endpoints = network.endpoints();
            for (int i = 0; i < endpoints.size(); i++) {
                long pos = endpoints.getLong(i);
                if (!this.loadedMembers.contains(pos) && chunkAt(level, pos) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns how the manager finds a member now.
     *
     * @param main the line of the members that are here; null when no member that ticks is on a
     *     line, and then each one that ticks counts as here
     * @param open whether a network of the record's lines has an open end, so that a part between
     *     two loaded members can still load
     */
    private MemberState stateOf(
            ServerLevel level, LineRecord.Member member, @Nullable Line main, boolean open) {
        LevelChunk chunk = chunkAt(level, member.pos());
        if (chunk == null) {
            return MemberState.AWAY;
        }
        if (memberAt(chunk, member) == null) {
            return MemberState.GONE;
        }
        if (!ticksBlocks(level, chunk)) {
            return MemberState.AWAY;
        }
        Line line = this.lineByMember.get(member.pos());
        if (line == null && this.queuedSet.contains(member.pos())) {
            // It loaded after the last membership pass, so no network can have it yet.
            return MemberState.AWAY;
        }
        if (line == main) {
            return MemberState.HERE;
        }
        return open ? MemberState.AWAY : MemberState.GONE;
    }

    /** Returns the block entity of {@code member} in its chunk; null when no such member stands. */
    private @Nullable AwayMember memberAt(LevelChunk chunk, LineRecord.Member member) {
        BlockEntity found = chunk.getBlockEntity(this.cursor.set(member.pos()));
        return found instanceof AwayMember away
                        && (found instanceof PowerSource) == member.generator()
                ? away
                : null;
    }

    /** Asks what vanilla asks before it ticks a block entity in {@code chunk}. */
    private static boolean ticksBlocks(ServerLevel level, LevelChunk chunk) {
        long pos = chunk.getPos().pack();
        return level.shouldTickBlocksAt(pos)
                && chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)
                && level.areEntitiesLoaded(pos);
    }

    /**
     * Returns true when a member that is here missed a tick before {@code comingTick}. The line ran
     * up to {@code fedTo}, so an older clock counts from there. A block with no clock is new on its
     * place and owes nothing, whatever stood there before.
     */
    private boolean owesTime(
            ServerLevel level, LineRecord.Member member, long fedTo, long comingTick) {
        AwayMember found = memberAt(chunkAt(level, member.pos()), member);
        long clock = found.awayClock();
        return clock != AwayMember.NO_CLOCK && Math.max(clock, fedTo) < comingTick - 1;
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
        LineRecord record = recordForTests(member);
        for (LineRecord.Member known : record.members()) {
            LevelChunk chunk = chunkAt(ownLevel(), known.pos());
            AwayMember found = chunk == null ? null : memberAt(chunk, known);
            if (found != null && found.awayClock() != AwayMember.NO_CLOCK) {
                found.skipAway(found.awayClock() - ticks);
                chunk.markUnsaved();
            }
        }
        record.setFedTo(record.fedTo() - ticks);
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
        LineRecord record = recordForTests(generator);
        BlockPos user = generator.east(TEST_LOAD_BLOCKS_AWAY + record.restLoads().size());
        LineRecord.Network added =
                new LineRecord.Network(
                        LongList.of(),
                        List.of(
                                new LineRecord.RestLoad(
                                        user.asLong(), drawFePerTick, lossTenThousandths)));
        List<LineRecord.Network> networks = new ArrayList<>(record.networks());
        networks.replaceAll(network ->
                network.generators().contains(generator.asLong()) ? network.with(added) : network);
        LineRecord made = new LineRecord(record.members(), networks, record.fedTo());
        made.keepCountsOf(record);
        removeRecord(record);
        addRecord(made);
        setDirty();
    }

    private LineRecord recordForTests(BlockPos member) {
        LineRecord record = recordAt(member);
        if (record == null) {
            throw new IllegalStateException("No record knows a member at " + member);
        }
        return record;
    }

    /**
     * One line: the networks that share a lab machine, with its members. {@link #groupLines} makes
     * the lines after each membership change; nothing saves them.
     */
    private static final class Line {
        private final List<PowerNetwork> networks = new ArrayList<>();
        private final LongArrayList generators = new LongArrayList();
        private final LongArrayList machines = new LongArrayList();

        /** The {@link #sumsComputed} at which the line's record was last made; -1 before that. */
        private long recordedSums = -1;

        private Line(PowerNetwork network) {
            this.networks.add(network);
            this.generators.addAll(network.sources());
        }

        /** Returns true while a part of the line can still be in a chunk that is not loaded. */
        private boolean isOpen() {
            for (int i = 0; i < this.networks.size(); i++) {
                if (this.networks.get(i).isOpen()) {
                    return true;
                }
            }
            return false;
        }

        private boolean holdsGridMemory() {
            for (int i = 0; i < this.networks.size(); i++) {
                if (this.networks.get(i).holdsGridMemory()) {
                    return true;
                }
            }
            return false;
        }

        /** Returns how often the networks of the line computed their sums, together. */
        private long sumsComputed() {
            long sums = 0;
            for (int i = 0; i < this.networks.size(); i++) {
                sums += this.networks.get(i).sumsComputed();
            }
            return sums;
        }
    }

    /** How the manager finds a member of a record. */
    private enum MemberState {
        /** It ticks, on the line of the others that tick. */
        HERE,
        /** It is not loaded, does not tick, or can still join the others. */
        AWAY,
        /** No such member stands there, or the line is split for certain. */
        GONE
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
        public boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
            return PowerMembers.connects(level, pos, state);
        }

        @Override
        public boolean connects(BlockGetter level, BlockPos pos, BlockState state, Direction face) {
            return PowerMembers.connects(level, pos, state, face);
        }
    }
}
