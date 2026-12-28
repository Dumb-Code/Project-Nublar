package net.dumbcode.projectnublar.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongImmutableList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.power.api.AwayMember;

/**
 * What a power line remembers of itself for the time in which a part of it is not loaded: its
 * members, for each of its networks the generators and the last draw of each other user, and the
 * game time of its last feed. A line is a group of networks that share a lab machine; a member is a
 * generator or a lab machine ({@link AwayMember}). Positions are packed ({@code BlockPos.asLong}).
 *
 * <p>{@link PowerNetworkManager} makes the record again while the line runs, and saves it with the
 * level. The lists of a record never change; its feed time and its counts do.
 *
 * <p>Game-thread only.
 */
public final class LineRecord {
    /** The most entries that a saved list may have; the codecs refuse a longer list. */
    static final int MAX_ENTRIES = 65_536;

    /** The highest line loss that {@code ConduitLoss} can price. */
    private static final int MAX_LOSS_TEN_THOUSANDTHS = 9_000;

    /** The saved form. The counts for the tests are not in it. */
    public static final Codec<LineRecord> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Member.CODEC
                                            .sizeLimitedListOf(MAX_ENTRIES)
                                            .fieldOf("members")
                                            .forGetter(LineRecord::members),
                                    Network.CODEC
                                            .sizeLimitedListOf(MAX_ENTRIES)
                                            .fieldOf("networks")
                                            .forGetter(LineRecord::networks),
                                    Codec.LONG.fieldOf("fed_to").forGetter(LineRecord::fedTo))
                            .apply(instance, LineRecord::new));

    /**
     * One generator or lab machine of the line.
     *
     * @param pos the position of its block entity: a machine's master cell, a generator's core
     * @param generator true for a generator, false for a lab machine
     * @param behind true when the line ran on without it after a wait that ran out; it then counts
     *     for nothing until it is back
     */
    public record Member(long pos, boolean generator, boolean behind) {
        private static final Codec<Member> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        Codec.LONG.fieldOf("pos").forGetter(Member::pos),
                                        Codec.BOOL
                                                .optionalFieldOf("generator", false)
                                                .forGetter(Member::generator),
                                        Codec.BOOL
                                                .optionalFieldOf("behind", false)
                                                .forGetter(Member::behind))
                                .apply(instance, Member::new));
    }

    /**
     * The last reading of a user that is no member, such as a fence post or a feeder.
     *
     * @param pos the user's position
     * @param drawFePerTick its rated draw; 0 for a user that has none
     * @param lossTenThousandths the loss of its line
     */
    public record RestLoad(long pos, int drawFePerTick, int lossTenThousandths) {
        private static final Codec<RestLoad> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        Codec.LONG.fieldOf("pos").forGetter(RestLoad::pos),
                                        Codec.intRange(0, Integer.MAX_VALUE)
                                                .fieldOf("draw")
                                                .forGetter(RestLoad::drawFePerTick),
                                        Codec.intRange(0, MAX_LOSS_TEN_THOUSANDTHS)
                                                .fieldOf("loss")
                                                .forGetter(RestLoad::lossTenThousandths))
                                .apply(instance, RestLoad::new));
    }

    /**
     * One network of the line.
     *
     * @param generators the packed positions of its generators, unmodifiable
     * @param restLoads the last readings of its users that are no members, unmodifiable; the
     *     generators of this network pay them
     */
    public record Network(LongList generators, List<RestLoad> restLoads) {
        private static final Codec<LongList> POSITIONS =
                Codec.LONG
                        .sizeLimitedListOf(MAX_ENTRIES)
                        .xmap(LongImmutableList::new, Function.identity());

        private static final Codec<Network> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        POSITIONS
                                                .fieldOf("generators")
                                                .forGetter(Network::generators),
                                        RestLoad.CODEC
                                                .sizeLimitedListOf(MAX_ENTRIES)
                                                .fieldOf("rest_loads")
                                                .forGetter(Network::restLoads))
                                .apply(instance, Network::new));

        /** Copies both lists. */
        public Network {
            generators = new LongImmutableList(generators);
            restLoads = List.copyOf(restLoads);
        }

        /** Returns a network with the generators and the loads of both. */
        Network with(Network other) {
            LongList allGenerators = new LongArrayList(this.generators);
            allGenerators.addAll(other.generators);
            List<RestLoad> allLoads = new ArrayList<>(this.restLoads);
            allLoads.addAll(other.restLoads);
            return new Network(allGenerators, allLoads);
        }
    }

    private final List<Member> members;
    private final List<Network> networks;
    private final List<RestLoad> restLoads;
    private long fedTo;
    private long settlements;
    private long replayedTicks;

    /**
     * Makes a record.
     *
     * @param members the members of the line, each once
     * @param networks the networks of the line
     * @param fedTo the game time of the last feed
     */
    LineRecord(List<Member> members, List<Network> networks, long fedTo) {
        this.members = List.copyOf(members);
        this.networks = List.copyOf(networks);
        List<RestLoad> loads = new ArrayList<>();
        for (Network network : this.networks) {
            loads.addAll(network.restLoads());
        }
        this.restLoads = List.copyOf(loads);
        this.fedTo = fedTo;
    }

    /** Returns the generators and lab machines of the line, unmodifiable. */
    public List<Member> members() {
        return this.members;
    }

    /** Returns the networks of the line, unmodifiable. */
    public List<Network> networks() {
        return this.networks;
    }

    /** Returns the last readings of all users that are no members, unmodifiable. */
    public List<RestLoad> restLoads() {
        return this.restLoads;
    }

    /** Returns the game time of the line's last feed, live or replayed. */
    public long fedTo() {
        return this.fedTo;
    }

    /** Sets the game time of the line's last feed. */
    void setFedTo(long gameTime) {
        this.fedTo = gameTime;
    }

    /** Returns how many slices of a replay ended on this line; not saved; for tests. */
    public long settlements() {
        return this.settlements;
    }

    /** Returns how many ticks this line replayed one by one; not saved; for tests. */
    public long replayedTicks() {
        return this.replayedTicks;
    }

    /** Counts one slice that ended after {@code ticks} exact ticks. */
    void countSlice(long ticks) {
        this.settlements++;
        this.replayedTicks += ticks;
    }

    /** Goes on with the counts of the record that this one replaces. */
    void keepCountsOf(LineRecord replaced) {
        this.settlements = replaced.settlements;
        this.replayedTicks = replaced.replayedTicks;
    }

    @Override
    public String toString() {
        return "LineRecord[members="
                + this.members
                + ", networks="
                + this.networks
                + ", fedTo="
                + this.fedTo
                + "]";
    }
}
