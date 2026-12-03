package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.function.LongPredicate;
import net.minecraft.core.BlockPos;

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
 * endpoint of both.
 *
 * <p>Game-thread only.
 */
public final class PowerNetwork {
    private final int id;
    private final LongArrayList conductors = new LongArrayList();
    private final LongArrayList sources = new LongArrayList();

    /** The endpoints in the order they joined, for a pick by index. */
    private final LongArrayList endpoints = new LongArrayList();

    /** The same endpoints, so a join finds a duplicate at once. */
    private final LongOpenHashSet endpointSet = new LongOpenHashSet();

    /**
     * The endpoint blocks next to a conductor (a machine's touching cell, not its master), so the
     * manager sees when one of them goes.
     */
    private final LongOpenHashSet contacts = new LongOpenHashSet();

    private final LongArrayList openEnds = new LongArrayList();
    private int membershipVersion;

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
        return this.endpointSet.contains(pos);
    }

    /** Returns true when an endpoint block of this network stood at {@code pos}, next to it. */
    boolean touches(long pos) {
        return this.contacts.contains(pos);
    }

    /** Returns true while a conductor reaches toward a position in a chunk that is not loaded. */
    public boolean isOpen() {
        return !this.openEnds.isEmpty();
    }

    /** Returns a number that rises each time conductors or endpoints join this network object. */
    public int membershipVersion() {
        return this.membershipVersion;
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

    /** Returns the packed open ends; the manager must not change the list. */
    LongList openEnds() {
        return this.openEnds;
    }

    /** Adds a conductor; a generator is also a source. */
    void addConductor(long pos, boolean source) {
        this.conductors.add(pos);
        if (source) {
            this.sources.add(pos);
        }
    }

    /** Adds an endpoint, unless the network has it already. */
    void addEndpoint(long pos) {
        if (this.endpointSet.add(pos)) {
            this.endpoints.add(pos);
        }
    }

    /** Notes that the endpoint block at {@code pos} touches a conductor of this network. */
    void addContact(long pos) {
        this.contacts.add(pos);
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
        this.sources.addAll(other.sources);
        for (int i = 0; i < other.endpoints.size(); i++) {
            addEndpoint(other.endpoints.getLong(i));
        }
        this.contacts.addAll(other.contacts);
        for (int i = 0; i < other.openEnds.size(); i++) {
            addOpenEnd(other.openEnds.getLong(i));
        }
    }

    /** Raises {@link #membershipVersion()}: conductors or endpoints joined. */
    void markMembershipChanged() {
        this.membershipVersion++;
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
                + "]";
    }
}
