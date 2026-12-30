package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.Arrays;
import java.util.List;
import java.util.function.LongPredicate;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.dumbcode.projectnublar.power.api.PowerKeeper;
import net.dumbcode.projectnublar.power.api.PowerLine;
import net.dumbcode.projectnublar.power.api.PowerSource;
import net.dumbcode.projectnublar.power.rule.CappedShares;
import net.dumbcode.projectnublar.power.rule.ConduitLoss;
import net.dumbcode.projectnublar.power.rule.FlickerGuard;
import net.dumbcode.projectnublar.power.rule.LineLossSplit;
import net.dumbcode.projectnublar.power.rule.OverloadRule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * One power network: a connected group of conductors (conduits and generators), the generators
 * among them (its sources), the endpoints that its conductors touch (machine masters, the cores of
 * the old machines, feeders, fence posts, the GameTest consumer) with the endpoint blocks that
 * touch a conductor (its contacts), and its open ends. An open end is a position in a chunk that is
 * not loaded which a conductor reaches toward; a network with one is open. Positions are packed
 * ({@link BlockPos#asLong()}).
 *
 * <p>Only {@link PowerNetworkManager} builds and changes a network. Nothing saves it: the manager
 * builds the networks again from the loaded blocks. An endpoint that touches two networks is an
 * endpoint of both: each network feeds it and counts its demand.
 *
 * <p><b>Energy.</b> Once per level tick the manager runs the network ({@link #run}) and it feeds:
 * each source that is not tripped makes a normal offer up to its rated output. The network adds any
 * ride shares described below. {@link LineLossSplit} pays each running consumer's rated draw, then
 * other energy blocks, then consumer buffers. Each endpoint has its own storage, and the sources
 * pay in even shares for what the endpoints took, including line loss. If the offer cannot pay for
 * even one wanted FE, it is lost and the network goes dark in that feed. Each source then hears
 * what is left of its normal offer ({@link PowerSource#leaveForOutside}). Only that may go to
 * blocks on no network (other mods' cables) before the next feed. The network is {@link
 * #isPowered() powered} while the offer is usable and its {@link FlickerGuard} does not hold it; a
 * change of the flag raises {@link #version()} and tells each consumer once, after every network of
 * the level fed ({@link #tellConsumersIfDue}): a consumer is powered while any network that feeds
 * it is. The demand and supply sums are computed after a membership change, a {@code demandChanged}
 * or a path pass, and at each heartbeat of a network that feeds a fence ({@link #markSumsDirty}). A
 * quiet feed allocates nothing.
 *
 * <p><b>Line loss.</b> A change of conductors, contacts, offering sources or loss settings runs
 * {@link ConduitPaths} before the split. Each endpoint keeps the loss of its cheapest line. The
 * first sums and restart checks price paths from sources with supply or stored charge. Later sums
 * use current offers, so a generator's first burn can shorten a line before the overload check. If
 * no other source can start a line, sources with a kept trip price the lines, even after a rebuild.
 * A feed with no offers keeps the last giver's line loss. New paths found in a feed change the next
 * tick's sums. A ride also prices its load on those paths before using reserves.
 *
 * <p><b>Overload.</b> Each sums pass applies {@link OverloadRule}. Supply counts the rated output
 * of sources that are switched on, have fuel and keep no trip. A Basic Generator's trip counts
 * toward a network trip and its supply counts toward restart. A Advanced Generator that keeps a
 * trip waits for the player. With trips enabled and zero supply, a loaded source that keeps its
 * trip holds the other buffers too. An open network or one with a generator away shares a short
 * supply without starting a trip. A tripped network can restart even while open or partly away.
 *
 * <p>With {@code power.overload_trips} on, a closed network with every generator present and a load
 * above positive supply can ride on reserves unless already tripped. Without a reserve it trips
 * immediately. A Creative Generator never trips. During a ride each feed adds just enough to the
 * normal offers to cover the current load, in even shares capped by each reserve. If the reserves
 * fall short, the ride ends. If trips are still enabled the network trips before delivery and reads
 * the offers again. Each sums pass tells every loaded source both decisions, including after a
 * rebuild. Sources save their trips. A ride lasts only in this network.
 *
 * <p><b>Load.</b> Every {@value #LOAD_REFRESH_TICKS} ticks, offset by its id, the network shows its
 * load, loss and supply to each source that is loaded ({@link PowerSource#showLoad}), for the hover
 * box. The numbers are the cached sums, so the refresh computes nothing.
 *
 * <p><b>Grid memory.</b> A generator is away while its chunk is not loaded, or while its chunk is
 * loaded but ticks no block (its last tick is older than the level's game time). A network that is
 * open or has a generator that is away, and has no generator that ticks, keeps its last {@code
 * powered} flag ({@link #holdsGridMemory()}): it computes no sums, moves no energy and tells no
 * consumer, so a consumer with a saved flag keeps it. It reads its sources each tick for this, and
 * computes its sums again when it leaves grid memory, and when it becomes open or partly away or
 * stops being so (the overload rule changes). A network built from the conductors of a powered
 * network starts powered, so a network built again while its generator is away keeps the flag too.
 * A machine saves the last line state. Work still needs energy, so without a feed it runs on its
 * own charge for at most {@code power.unpowered_run_ticks}. A network whose line waits for a part
 * keeps its state in the same way ({@link #hold}), and its machines wait with it. In both cases a
 * fence post spends no charge while a line with a generator knows the network ({@link
 * #keepCharges}), so a fence stays as it is.
 *
 * <p><b>Steps.</b> A tick of the network is a {@link NetworkStep}: it says which game time it is,
 * and which generators and users take part. So a tick of the past runs by the rules of a live one.
 *
 * <p>Game-thread only.
 */
public final class PowerNetwork {
    /** Ticks between two refreshes of the load that the sources show in their hover box. */
    public static final int LOAD_REFRESH_TICKS = 20;

    /** Ticks between two calls of a network in grid memory to its fence posts. */
    private static final int KEEP_CHARGE_TICKS = 20;

    private static final PowerConsumer[] NO_CONSUMERS = new PowerConsumer[0];
    private static final EnergyStorage[] NO_STORAGES = new EnergyStorage[0];
    private static final PowerSource[] NO_SOURCES = new PowerSource[0];
    private static final ConduitPaths.Start[] NO_STARTS = new ConduitPaths.Start[0];
    private static final int[] NO_AMOUNTS = new int[0];

    private final int id;
    private final LongArrayList conductors = new LongArrayList();
    private final ByteArrayList tiers = new ByteArrayList();
    private final ByteArrayList links = new ByteArrayList();
    private final LongArrayList sources = new LongArrayList();
    private final BooleanArrayList starts = new BooleanArrayList();
    private ConduitPaths.Start[] startCandidates = NO_STARTS;

    /** The endpoints in the order they joined, for a pick by index. */
    private final LongArrayList endpoints = new LongArrayList();

    /** Also serves as the endpoint set, so a join finds a duplicate at once. */
    private final Long2IntOpenHashMap lineLosses = new Long2IntOpenHashMap();

    /**
     * Maps each touching cell to its endpoint. Another cell of a known machine can shorten its line
     * without changing membership.
     */
    private final Long2LongOpenHashMap contacts = new Long2LongOpenHashMap();

    private boolean pathsDirty = true;
    private long pathsComputed;
    private @Nullable ConduitPaths.Rates lastRates;

    private final LongArrayList openEnds = new LongArrayList();
    private int membershipVersion;

    /**
     * True while the network is not tripped, a source has usable energy and the flicker guard does
     * not hold the network; set by a feed.
     */
    private boolean powered;

    /** Rises each time {@link #powered} changes. */
    private int version;

    /**
     * True while the network keeps its last {@link #powered} flag; see {@link #holdsGridMemory}.
     */
    private boolean gridMemory;

    /** Ticks of grid memory since the last call to the users that keep their charge. */
    private int heldTicks;

    /**
     * True while the network is open or a generator of it is away, whether or not another one
     * ticks: it does not trip (plan decision 29).
     */
    private boolean partlyAway;

    /** Whether a loaded source began this tick with a trip the network can clear. */
    private boolean trippedAtTickStart;

    /** Whether any loaded source keeps a trip until the player clears it. */
    private boolean hasKeptTrip;

    /** True while the network may draw on reserves to cover an overload. */
    private boolean riding;

    /** Holds the network unpowered after too many flips of {@link #powered}. */
    private final FlickerGuard flickerGuard = new FlickerGuard();

    /** True when the next tick computes the sums: a new network, a join or a demand change. */
    private boolean sumsDirty = true;

    /**
     * True when the consumers must hear the flag: a new network, a join or a change of the flag; it
     * waits while the network is in grid memory ({@link #tellConsumersIfDue}).
     */
    private boolean consumersToTell = true;

    private long demandFePerTick;
    private long loadFePerTick;
    private long supplyFePerTick;
    private int lineLossPercent;
    private long sumsComputed;

    /** Whether a loaded endpoint was a {@link PowerKeeper} at the last sums. */
    private boolean feedsKeeper;

    /**
     * The framework machine masters among the endpoints, in chain order, that {@link
     * PowerNetworkManager#machinesLinkedTo} last found; null until it keeps a list.
     */
    private @Nullable List<BlockPos> keptMachines;

    /** The {@link #membershipVersion} at which {@link #keptMachines} was found. */
    private int keptMachinesVersion;

    /**
     * The scratch of one feed, sized to the endpoints and the sources; it allocates only after a
     * membership change, and keeps no block entity between two feeds.
     */
    private @Nullable LineLossSplit split;

    private PowerConsumer[] tickConsumers = NO_CONSUMERS;
    private EnergyStorage[] tickStorages = NO_STORAGES;
    private PowerSource[] tickSources = NO_SOURCES;
    private int[] normalOffers = NO_AMOUNTS;
    private int[] offers = NO_AMOUNTS;
    private int[] reserves = NO_AMOUNTS;
    private int[] extras = NO_AMOUNTS;
    private int[] sent = NO_AMOUNTS;

    /**
     * Makes an empty network.
     *
     * @param id the network's id, unique in its level while the server runs
     */
    PowerNetwork(int id) {
        this.id = id;
    }

    /** Returns the network's id; it also sets the tick of the network's heartbeat. */
    public int id() {
        return this.id;
    }

    /** Returns the number of conductors, generators included. */
    public int conductorCount() {
        return this.conductors.size();
    }

    /** Returns the number of generators. */
    public int sourceCount() {
        return this.sources.size();
    }

    /** Returns the number of endpoints. */
    public int endpointCount() {
        return this.endpoints.size();
    }

    /**
     * Returns true when the block at {@code pos} is an endpoint of this network: a machine master,
     * an old machine's core, a feeder, a fence post block or the GameTest consumer.
     *
     * @param pos the endpoint's position: for a machine, its master cell or core
     */
    public boolean hasEndpoint(BlockPos pos) {
        return hasEndpoint(pos.asLong());
    }

    /** Returns true when the packed position {@code pos} is an endpoint of this network. */
    boolean hasEndpoint(long pos) {
        return this.lineLosses.containsKey(pos);
    }

    /** Returns true when an endpoint block of this network stood at {@code pos}, next to it. */
    boolean touches(long pos) {
        return this.contacts.containsKey(pos);
    }

    /** A different master at the same contact can leave the old master without a line. */
    boolean contactMoved(long pos, long endpoint) {
        return this.contacts.getOrDefault(pos, endpoint) != endpoint;
    }

    /** Returns true while a conductor reaches toward a position in a chunk that is not loaded. */
    public boolean isOpen() {
        return !this.openEnds.isEmpty();
    }

    /** Returns a number that rises each time conductors or endpoints join this network object. */
    public int membershipVersion() {
        return this.membershipVersion;
    }

    /**
     * Returns true while the network is not tripped, a generator on it has usable energy and its
     * flicker guard does not hold it unpowered.
     */
    public boolean isPowered() {
        return this.powered;
    }

    /** Returns a number that rises each time {@link #isPowered()} changes. */
    public int version() {
        return this.version;
    }

    /**
     * Returns true while the network keeps its last {@code powered} flag (grid memory): it is open
     * or a generator of it is away, and none of its generators ticks. Also true while its line
     * waits ({@link #hold}).
     */
    public boolean holdsGridMemory() {
        return this.gridMemory;
    }

    /** Returns the rated draw of the network's consumers in FE per tick, as last computed. */
    public int demandFePerTick() {
        return (int) Math.min(this.demandFePerTick, Integer.MAX_VALUE);
    }

    /**
     * Returns the rated output in FE per tick of the network's generators that are switched on and
     * have fuel, as last computed. A tripped generator counts only if the network can restart it.
     */
    public int supplyFePerTick() {
        return (int) Math.min(this.supplyFePerTick, Integer.MAX_VALUE);
    }

    /** Returns how many times this network computed its demand and supply sums; for tests. */
    public long sumsComputed() {
        return this.sumsComputed;
    }

    /** Returns the last line loss in ten-thousandths, or zero before a pass or off this network. */
    public int lineLossOf(BlockPos endpoint) {
        return this.lineLosses.get(endpoint.asLong());
    }

    /** Returns how many times this network computed its line losses. */
    public long pathsComputed() {
        return this.pathsComputed;
    }

    /** Returns the packed position of the conductor at {@code index}, from 0. */
    long conductorAt(int index) {
        return this.conductors.getLong(index);
    }

    /** Returns the packed position of the endpoint at {@code index}, from 0. */
    long endpointAt(int index) {
        return this.endpoints.getLong(index);
    }

    /** Returns the packed positions of the conductors; the manager must not change the list. */
    LongList conductors() {
        return this.conductors;
    }

    /** Returns the packed positions of the generators; the manager must not change the list. */
    LongList sources() {
        return this.sources;
    }

    /** Returns the packed positions of the endpoints; the manager must not change the list. */
    LongList endpoints() {
        return this.endpoints;
    }

    /** Returns the packed open ends; the manager must not change the list. */
    LongList openEnds() {
        return this.openEnds;
    }

    /** Adds a conductor and returns its slot. Only the core of a generator is a source. */
    int addConductor(long pos, byte tier) {
        int slot = this.conductors.size();
        this.conductors.add(pos);
        this.tiers.add(tier);
        this.links.add((byte) 0);
        this.pathsDirty = true;
        if (tier == ConduitPaths.GENERATOR) {
            this.sources.add(pos);
            this.starts.add(false);
        }
        return slot;
    }

    /** Adds a loaded link. Removing a conductor or contact rebuilds the affected network. */
    void link(int slot, Direction side) {
        byte old = this.links.getByte(slot);
        byte updated = (byte) (old | ConduitPaths.bit(side));
        if (old != updated) {
            this.links.set(slot, updated);
            this.pathsDirty = true;
            this.sumsDirty = true;
        }
    }

    /** Adds an endpoint, unless the network has it already. */
    void addEndpoint(long pos) {
        if (!this.lineLosses.containsKey(pos)) {
            this.lineLosses.put(pos, 0);
            this.endpoints.add(pos);
        }
    }

    /** Notes that the endpoint block at {@code pos} touches a conductor of this network. */
    void addContact(long pos, long endpoint) {
        if (!this.contacts.containsKey(pos) || this.contacts.get(pos) != endpoint) {
            this.contacts.put(pos, endpoint);
            this.pathsDirty = true;
            this.sumsDirty = true;
        }
    }

    /** Adds an open end, unless the network has it already. */
    void addOpenEnd(long pos) {
        if (!this.openEnds.contains(pos)) {
            this.openEnds.add(pos);
        }
    }

    /** Removes each open end that {@code test} accepts. */
    void removeOpenEndsIf(LongPredicate test) {
        this.openEnds.removeIf(test);
    }

    /**
     * Takes every conductor, source, endpoint, contact and open end of {@code other}; the manager
     * then drops {@code other}.
     */
    void adopt(PowerNetwork other) {
        this.conductors.addAll(other.conductors);
        this.tiers.addAll(other.tiers);
        this.links.addAll(other.links);
        this.sources.addAll(other.sources);
        this.starts.addAll(other.starts);
        for (int i = 0; i < other.endpoints.size(); i++) {
            addEndpoint(other.endpoints.getLong(i));
        }
        this.contacts.putAll(other.contacts);
        this.pathsDirty = true;
        for (int i = 0; i < other.openEnds.size(); i++) {
            addOpenEnd(other.openEnds.getLong(i));
        }
    }

    /**
     * Raises {@link #membershipVersion()}: conductors or endpoints joined. The next tick computes
     * the sums again and tells each consumer the flag.
     */
    void markMembershipChanged() {
        this.membershipVersion++;
        this.sumsDirty = true;
        this.consumersToTell = true;
    }

    /**
     * Returns the machine masters that {@link #keepMachines} kept, while no conductor or endpoint
     * has joined since; null when no list is kept.
     */
    @Nullable
    List<BlockPos> keptMachines() {
        return this.keptMachinesVersion == this.membershipVersion ? this.keptMachines : null;
    }

    /**
     * Keeps the framework machine masters of this network, in chain order, until the next
     * membership change ({@link #markMembershipChanged}).
     *
     * @param masters an unmodifiable list
     */
    void keepMachines(List<BlockPos> masters) {
        this.keptMachines = masters;
        this.keptMachinesVersion = this.membershipVersion;
    }

    /** Notes that a consumer's draw or a source's supply changed: the next tick computes sums. */
    void markSumsDirty() {
        this.sumsDirty = true;
    }

    /** Returns true when the network feeds a fence, whose wires change with no word to it. */
    boolean feedsKeeper() {
        return this.feedsKeeper;
    }

    /**
     * Starts the network powered: the manager built it from conductors of a network that was
     * powered, so a network built again while its generator is away keeps the flag (grid memory). A
     * network that is not in grid memory sets its flag again at its first feed.
     */
    void inheritPowered() {
        this.powered = true;
    }

    /**
     * Does one tick: checks grid memory, computes the sums when they are due and feeds once. A
     * network in grid memory does nothing. The consumers hear of a change later ({@link
     * #tellConsumersIfDue}).
     *
     * @param step the tick, of the level or of the past
     * @return true when it computed the sums
     */
    boolean run(NetworkStep step) {
        if (updateGridMemory(step)) {
            return false;
        }
        boolean sumsDue = this.sumsDirty;
        if (sumsDue) {
            computeSums(step);
        }
        feed(step);
        return sumsDue;
    }

    /**
     * Returns true when a tick after that of {@code gameTime} runs as it did, while the members of
     * the line stay as they are: nothing is left to compute or to tell, and neither a ride nor a
     * flicker hold comes to its end.
     */
    boolean isAtRest(long gameTime) {
        return this.gridMemory
                || (!this.sumsDirty
                        && !this.consumersToTell
                        && !this.riding
                        && !this.flickerGuard.isHolding(gameTime));
    }

    /** Lets the network wait with its line: it keeps its last state, as in grid memory. */
    void hold() {
        this.gridMemory = true;
    }

    /**
     * Counts a tick of the network. Returns true in the first tick in which it keeps its last
     * state, and again every {@value #KEEP_CHARGE_TICKS} such ticks: {@link #keepCharges} is due.
     */
    boolean isKeepChargesDue() {
        if (!this.gridMemory) {
            this.heldTicks = 0;
            return false;
        }
        boolean due = this.heldTicks == 0;
        this.heldTicks = (this.heldTicks + 1) % KEEP_CHARGE_TICKS;
        return due;
    }

    /** Lets the users that spend their charge by themselves keep it up to the next such call. */
    void keepCharges(NetworkStep step) {
        long until = step.gameTime() + KEEP_CHARGE_TICKS;
        for (int i = 0; i < this.endpoints.size(); i++) {
            if (step.receiver(this.endpoints.getLong(i)) instanceof PowerKeeper keeper) {
                keeper.keepChargeUntil(until);
            }
        }
    }

    /**
     * Updates grid memory before the network's sums and feed, and returns it (see the class note):
     * true while the network is open or a generator of it is away, and none of its generators
     * ticks. A source is away while its chunk is not loaded, while the line runs without it, or
     * while its last tick is older than the step; a loaded chunk with no source block entity at the
     * position (a broken generator that the manager has not handled yet) counts as neither. This
     * scan also records trips the network can clear and trips only the player can clear. The
     * network computes fresh sums when it leaves grid memory, its partly-away state changes, or it
     * gains its first kept trip or loses its last.
     *
     * @param step the tick
     * @return true when the network keeps its last state this tick: no sums, no feed, no event
     */
    private boolean updateGridMemory(NetworkStep step) {
        long gameTime = step.gameTime();
        boolean away = step.lacksSource(this);
        boolean ticking = false;
        boolean keptTrip = false;
        this.trippedAtTickStart = false;
        for (int i = 0; i < this.sources.size(); i++) {
            PowerSource source = step.source(this.sources.getLong(i));
            if (source == null) {
                continue;
            }
            boolean kept = source.staysTripped();
            keptTrip |= kept;
            this.trippedAtTickStart |= source.isTripped() && !kept;
            if (source.lastTickGameTime() >= gameTime) {
                ticking = true;
            } else {
                away = true;
            }
        }
        boolean holds = (away || isOpen()) && !ticking;
        // The past of a line trips as that of a loaded line, whatever part is still not loaded.
        boolean partly = away || (isOpen() && !step.replays());
        if (partly != this.partlyAway
                || (this.gridMemory && !holds)
                || keptTrip != this.hasKeptTrip) {
            this.sumsDirty = true;
        }
        this.hasKeptTrip = keptTrip;
        this.partlyAway = partly;
        this.gridMemory = holds;
        return holds;
    }

    /**
     * Prices the rated demand on the current lines and sums the supply before deciding whether the
     * network rides or trips. Only loaded endpoints and sources count.
     *
     * <p>On a new network or a restart, fuelled sources can start lines before their first burn.
     * Otherwise the starts must match the feed, even if a fuelled generator's chunk is loaded but
     * does not tick. Kept trips are a fallback for pricing only.
     *
     * @param step the tick
     */
    private void computeSums(NetworkStep step) {
        boolean restart = this.pathsComputed == 0 || this.trippedAtTickStart;
        boolean hasStart = false;
        if (this.startCandidates.length != this.sources.size()) {
            this.startCandidates = new ConduitPaths.Start[this.sources.size()];
        }
        boolean hasReserve = false;
        long supply = 0;
        for (int i = 0; i < this.sources.size(); i++) {
            ConduitPaths.Start start = ConduitPaths.Start.NONE;
            PowerSource source = step.source(this.sources.getLong(i));
            if (source != null) {
                hasReserve |= rideReserveFe(source) > 0;
                boolean keptTrip = source.staysTripped();
                boolean supplies = !keptTrip && source.isSwitchedOn() && source.hasFuel();
                if (supplies) {
                    supply += Math.max(0, source.ratedOutputFePerTick());
                }
                if (keptTrip) {
                    start = ConduitPaths.Start.KEPT_TRIP;
                } else {
                    start = ConduitPaths.startFor(restart, supplies, source.energyOnOfferFe());
                }
            }
            this.startCandidates[i] = start;
            hasStart |= start != ConduitPaths.Start.NONE;
        }
        // As in readOffers, an empty feed alone cannot erase the last giver's line loss.
        if (restart || hasStart) {
            this.pathsDirty |= ConduitPaths.selectStarts(this.startCandidates, this.starts);
        }
        updatePaths();
        computeLoad(step);
        this.supplyFePerTick = supply;
        this.sumsDirty = false;
        this.sumsComputed++;
        OverloadRule.State state =
                OverloadRule.state(
                        this.loadFePerTick, supply, this.hasKeptTrip, NublarConfig.overloadTrips());
        boolean overloaded = isOverloaded(state);
        this.riding = overloaded && !this.trippedAtTickStart && hasReserve;
        boolean trip = state == OverloadRule.State.HOLD || (overloaded && !this.riding);
        tellSources(step, trip);
    }

    /**
     * Prices the consumers at the loss of their current lines, and each remembered load at its own.
     * A fence counts in neither: it takes only what is left.
     */
    private void computeLoad(NetworkStep step) {
        long demand = 0;
        long price = 0;
        boolean keeper = false;
        for (int i = 0; i < this.endpoints.size(); i++) {
            long pos = this.endpoints.getLong(i);
            BlockEntity receiver = step.receiver(pos);
            keeper |= receiver instanceof PowerKeeper;
            if (receiver instanceof PowerConsumer consumer) {
                int draw = Math.max(0, consumer.ratedDrawFePerTick());
                demand += draw;
                price += ConduitLoss.price(draw, this.lineLosses.get(pos));
            }
        }
        this.feedsKeeper = keeper;
        List<LineRecord.RestLoad> loads = step.restLoads(this);
        for (int i = 0; i < loads.size(); i++) {
            LineRecord.RestLoad load = loads.get(i);
            if (!load.surplus()) {
                demand += load.drawFePerTick();
                price += ConduitLoss.price(load.drawFePerTick(), load.lossTenThousandths());
            }
        }
        this.demandFePerTick = demand;
        this.loadFePerTick = ConduitLoss.wholeFe(price);
        this.lineLossPercent = ConduitLoss.percent(demand, price);
    }

    /**
     * Returns whether the network must handle an overload. Open ends and absent generators prevent
     * a new trip. A trip the network can clear still uses the normal restart rule even while the
     * network is open or partly away.
     */
    private boolean isOverloaded(OverloadRule.State state) {
        return state == OverloadRule.State.OVERLOAD
                && (this.trippedAtTickStart || !this.partlyAway);
    }

    /** A rebuilt network must also clear old ride flags and buffer holds on its first sums. */
    private void tellSources(NetworkStep step, boolean tripped) {
        for (int i = 0; i < this.sources.size(); i++) {
            PowerSource source = step.source(this.sources.getLong(i));
            if (source != null) {
                source.setRiding(this.riding);
                source.setTripped(tripped);
            }
        }
    }

    /**
     * Moves one tick's energy from the sources to the endpoints (see the class note), sets the
     * {@code powered} flag, and shows the load to the sources when the refresh is due. An offer too
     * small to pay any receiver is lost. Consumers hear of a change after every network fed ({@link
     * #tellConsumersIfDue}).
     *
     * @param step the tick
     */
    private void feed(NetworkStep step) {
        long gameTime = step.gameTime();
        long offer = this.sources.isEmpty() ? 0L : readOffers(step);
        boolean pathsChanged = updatePaths();
        if (this.riding && pathsChanged) {
            computeLoad(step);
            if (!OverloadRule.trips(
                    this.loadFePerTick, this.supplyFePerTick, NublarConfig.overloadTrips())) {
                this.riding = false;
                tellSources(step, false);
            }
        }
        if (this.riding) {
            offer = addRideOffer(step, offer);
        }
        boolean hasReceivers = !this.endpoints.isEmpty() || !step.restLoads(this).isEmpty();
        LineLossSplit shares = offer > 0 && hasReceivers ? splitOffer(step, offer) : null;
        boolean discard = shares != null && shares.isUnpayable();
        setPowered(offer > 0 && !discard, gameTime);
        if (!step.replays() && Math.floorMod(gameTime + this.id, LOAD_REFRESH_TICKS) == 0) {
            showLoad();
        }
        if (shares != null) {
            if (this.powered) {
                takeFromSources(fillEndpoints(shares));
            } else if (discard) {
                takeFromSources(offer);
            }
            Arrays.fill(this.tickConsumers, null);
            Arrays.fill(this.tickStorages, null);
        }
        if (!step.replays()) {
            leaveRestForOutside();
        }
        Arrays.fill(this.tickSources, null);
    }

    /**
     * Leaves outside blocks only the unused normal offer. Extra FE from a ride belong to the
     * network even when an endpoint accepts less than its draw.
     */
    private void leaveRestForOutside() {
        for (int i = 0; i < this.tickSources.length; i++) {
            PowerSource source = this.tickSources[i];
            if (source != null) {
                source.leaveForOutside(Math.max(0, this.normalOffers[i] - this.sent[i]));
            }
        }
    }

    /**
     * Sets the {@code powered} flag to {@code offered} unless the flicker guard holds the network
     * unpowered. Each change records a flip in the guard, raises {@link #version} and tells the
     * consumers after this tick's feeds. A flip to powered that starts a hold is recorded but not
     * made: the network stays unpowered for the hold.
     */
    private void setPowered(boolean offered, long gameTime) {
        boolean wanted = offered && !this.flickerGuard.isHolding(gameTime);
        if (wanted == this.powered) {
            return;
        }
        this.flickerGuard.recordFlip(gameTime);
        if (wanted && this.flickerGuard.isHolding(gameTime)) {
            return;
        }
        this.powered = wanted;
        this.version++;
        this.consumersToTell = true;
    }

    /** Shows the cached demand and supply to each source that {@link #readOffers} found loaded. */
    private void showLoad() {
        int load = (int) Math.min(this.loadFePerTick, Integer.MAX_VALUE);
        int supply = supplyFePerTick();
        for (PowerSource source : this.tickSources) {
            if (source != null) {
                source.showLoad(load, supply);
                source.showLineLoss(this.lineLossPercent);
            }
        }
    }

    /**
     * Records each normal offer before any ride and resets the amount sent to zero. Tripped and
     * unloaded sources offer nothing. Outside a restart, a nonzero offer sets the line starts.
     */
    private long readOffers(NetworkStep step) {
        int count = this.sources.size();
        if (this.tickSources.length != count) {
            this.tickSources = new PowerSource[count];
            this.normalOffers = new int[count];
            this.offers = new int[count];
            this.reserves = new int[count];
            this.extras = new int[count];
            this.sent = new int[count];
        }
        long offer = 0L;
        boolean startsChanged = false;
        for (int i = 0; i < count; i++) {
            PowerSource source = step.source(this.sources.getLong(i));
            int given =
                    source == null || source.isTripped()
                            ? 0
                            : Math.max(0, source.energyOnOfferFe());
            this.tickSources[i] = source;
            this.normalOffers[i] = given;
            this.offers[i] = given;
            this.sent[i] = 0;
            offer += given;
            startsChanged |= (given > 0) != this.starts.getBoolean(i);
        }
        // A newly restarted generator cannot fill its empty buffer until its next burn.
        if (!this.trippedAtTickStart && offer > 0 && startsChanged) {
            for (int i = 0; i < count; i++) {
                this.starts.set(i, this.offers[i] > 0);
            }
            this.pathsDirty = true;
        }
        return offer;
    }

    private static int rideReserveFe(@Nullable PowerSource source) {
        return source == null || source.isTripped() ? 0 : Math.max(0, source.rideReserveFe());
    }

    /** Covers this feed's shortfall or ends the ride before delivery. */
    private long addRideOffer(NetworkStep step, long offer) {
        long need = OverloadRule.rideNeedFe(this.loadFePerTick, offer);
        long reserve = 0;
        for (int i = 0; i < this.tickSources.length; i++) {
            this.reserves[i] = rideReserveFe(this.tickSources[i]);
            reserve += this.reserves[i];
        }
        if (CappedShares.split(need, this.reserves, this.extras) > 0) {
            this.riding = false;
            boolean trip = NublarConfig.overloadTrips();
            tellSources(step, trip);
            if (!trip) {
                return offer;
            }
            // A Creative Generator can still feed the network over its own lines.
            long remaining = readOffers(step);
            updatePaths();
            return remaining;
        }

        // This feed is paid. Each further full deficit buys one more tick before the trip.
        // A stopped buffer can cover this feed, but it adds nothing to the rated supply.
        long deficit = this.loadFePerTick - this.supplyFePerTick;
        int ticks = (int) Math.min(Integer.MAX_VALUE, 1 + (reserve - need) / deficit);
        for (int i = 0; i < this.offers.length; i++) {
            this.offers[i] += this.extras[i];
            PowerSource source = this.tickSources[i];
            if (source != null) {
                source.showTripIn(ticks);
            }
        }
        return offer + need;
    }

    /** Checks the live config because a reload sends no event. Returns true after a path pass. */
    private boolean updatePaths() {
        int copper = NublarConfig.copperConduitLoss();
        int gold = NublarConfig.goldConduitLoss();
        int cap = NublarConfig.conduitLossCap();
        ConduitPaths.Rates rates = this.lastRates;
        if (rates == null
                || rates.copper() != copper
                || rates.gold() != gold
                || rates.cap() != cap) {
            rates = new ConduitPaths.Rates(copper, gold, cap);
            this.lastRates = rates;
        } else if (!this.pathsDirty) {
            return false;
        }
        computeLineLosses(this.lineLosses);
        this.pathsDirty = false;
        this.pathsComputed++;
        markSumsDirty();
        return true;
    }

    /**
     * Computes losses from the current path inputs into a map keyed by this network's endpoints.
     * This method is public as a test hook so the GameTest can time a pass with a separate result
     * map without changing the network's cached losses or pass count.
     *
     * @param results the packed endpoint positions with their previous values
     * @throws IllegalStateException before the first path pass
     */
    public void computeLineLosses(Long2IntMap results) {
        if (this.lastRates == null) {
            throw new IllegalStateException("No path pass yet on network " + this.id);
        }
        ConduitPaths.compute(
                this.conductors,
                this.tiers,
                this.links,
                this.sources,
                this.starts,
                this.contacts,
                this.lastRates,
                results);
    }

    /** Another line dropped a shared endpoint. Report the combined state after the feed. */
    void requestConsumerUpdate() {
        this.consumersToTell = true;
    }

    /**
     * Tells each consumer the state of its lines when power or membership changes. A network in
     * grid memory tells nothing and keeps the news for later. The manager calls it after every
     * network fed.
     *
     * @param step the tick
     * @param manager the level's manager, which knows the other networks
     */
    void tellConsumersIfDue(NetworkStep step, PowerNetworkManager manager) {
        if (!this.consumersToTell || this.gridMemory) {
            return;
        }
        this.consumersToTell = false;
        for (int i = 0; i < this.endpoints.size(); i++) {
            long pos = this.endpoints.getLong(i);
            if (step.receiver(pos) instanceof PowerConsumer consumer) {
                consumer.powerLineChanged(this.powered ? PowerLine.LIT : manager.lineAt(pos));
            }
        }
    }

    /** Plans the feed before the powered flag is set, including the last FE of a buffer. */
    private LineLossSplit splitOffer(NetworkStep step, long offer) {
        int count = this.endpoints.size();
        List<LineRecord.RestLoad> loads = step.restLoads(this);
        LineLossSplit tickSplit = splitFor(count + loads.size());
        int otherOffer = (int) Math.min(offer, Integer.MAX_VALUE);
        for (int i = 0; i < count; i++) {
            long pos = this.endpoints.getLong(i);
            setReceiver(tickSplit, i, step.receiver(pos), otherOffer, this.lineLosses.get(pos));
        }
        for (int i = 0; i < loads.size(); i++) {
            LineRecord.RestLoad load = loads.get(i);
            int draw = load.drawFePerTick();
            if (load.surplus()) {
                tickSplit.setOther(count + i, draw, load.lossTenThousandths());
            } else {
                tickSplit.setConsumer(count + i, draw, 0, load.lossTenThousandths());
            }
        }
        tickSplit.split(offer);
        return tickSplit;
    }

    /**
     * Charges the actual deliveries, rounding once across all endpoints. A remembered load, after
     * the endpoints, takes its whole share.
     */
    private long fillEndpoints(LineLossSplit shares) {
        long price = 0;
        for (int i = 0; i < this.tickConsumers.length; i++) {
            int amount = shares.amount(i);
            if (amount > 0) {
                boolean remembered = i >= this.endpoints.size();
                price += shares.price(i, remembered ? amount : fillReceiver(i, amount));
            }
        }
        return ConduitLoss.wholeFe(price);
    }

    /** Returns the split for {@code count} endpoints; a new count makes new scratch arrays. */
    private LineLossSplit splitFor(int count) {
        if (this.split == null || this.tickConsumers.length != count) {
            this.split = new LineLossSplit(count);
            this.tickConsumers = new PowerConsumer[count];
            this.tickStorages = new EnergyStorage[count];
        }
        return this.split;
    }

    /**
     * Sets one endpoint's values in the split: a consumer's rated draw and buffer room; another
     * energy block's room, as a simulated fill of the whole offer; nothing for any other block.
     */
    private void setReceiver(
            LineLossSplit tickSplit,
            int index,
            @Nullable BlockEntity blockEntity,
            int otherOffer,
            int loss) {
        if (blockEntity instanceof PowerConsumer consumer) {
            this.tickConsumers[index] = consumer;
            tickSplit.setConsumer(
                    index,
                    Math.max(0, consumer.ratedDrawFePerTick()),
                    Math.max(0, consumer.roomFe()),
                    loss);
            return;
        }
        EnergyStorage storage =
                blockEntity instanceof BalmEnergyStorageProvider provider
                        ? provider.getEnergyStorage()
                        : null;
        this.tickStorages[index] = storage;
        int room = storage == null ? 0 : Math.max(0, storage.fill(otherOffer, true));
        tickSplit.setOther(index, room, loss);
    }

    /**
     * Fills one endpoint with its amount of the split. A consumer gets its rated draw even when its
     * buffer room is smaller; what its storage refuses is not counted as taken, so it stays in the
     * sources.
     *
     * @return the energy that the endpoint took
     */
    private int fillReceiver(int index, int amount) {
        PowerConsumer consumer = this.tickConsumers[index];
        if (consumer != null) {
            return Math.clamp(consumer.fill(amount), 0, amount);
        }
        EnergyStorage storage = this.tickStorages[index];
        return storage == null ? 0 : Math.clamp(storage.fill(amount, false), 0, amount);
    }

    /**
     * Takes {@code taken} from the sources of this tick in even shares, each at most its offer;
     * what one cannot give goes to the others. {@code taken} is never above the summed offers.
     */
    private void takeFromSources(long taken) {
        CappedShares.split(taken, this.offers, this.sent);
        for (int i = 0; i < this.tickSources.length; i++) {
            if (this.sent[i] > 0) {
                this.tickSources[i].sendFe(this.sent[i]);
            }
        }
    }

    @Override
    public String toString() {
        return "PowerNetwork[id="
                + this.id
                + ", conductors="
                + this.conductors.size()
                + ", sources="
                + this.sources.size()
                + ", endpoints="
                + this.endpoints.size()
                + ", openEnds="
                + this.openEnds.size()
                + ", powered="
                + this.powered
                + ", gridMemory="
                + this.gridMemory
                + "]";
    }
}
