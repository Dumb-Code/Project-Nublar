package net.dumbcode.projectnublar.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongImmutableList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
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
 * level. The lists of a record never change; its feed time, its counts and what is noted of its
 * wait do.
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

        /** Returns this member with the mark {@code left}. */
        Member withBehind(boolean left) {
            return new Member(this.pos, this.generator, left);
        }
    }

    /**
     * The last reading of a user that is no member, such as a feeder or a pole of a fence.
     *
     * @param pos the user's position; for a pole of a fence, its lowest block
     * @param drawFePerTick its rated draw; 0 for a user that has none
     * @param lossTenThousandths the loss of its line
     * @param surplus true for a pole of a fence, which spends its charge by itself: it takes only
     *     what is left after the machines, so it never trips the line. A network is not known again
     *     by it, because the wires can lead to the cable of another network
     */
    public record RestLoad(long pos, int drawFePerTick, int lossTenThousandths, boolean surplus) {
        private static final Codec<RestLoad> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        Codec.LONG.fieldOf("pos").forGetter(RestLoad::pos),
                                        Codec.intRange(0, Integer.MAX_VALUE)
                                                .fieldOf("draw")
                                                .forGetter(RestLoad::drawFePerTick),
                                        Codec.intRange(0, MAX_LOSS_TEN_THOUSANDTHS)
                                                .fieldOf("loss")
                                                .forGetter(RestLoad::lossTenThousandths),
                                        Codec.BOOL
                                                .optionalFieldOf("surplus", false)
                                                .forGetter(RestLoad::surplus))
                                .apply(instance, RestLoad::new));

        /** Returns this load with the draw of both. */
        private RestLoad with(RestLoad other) {
            long draw = (long) this.drawFePerTick + other.drawFePerTick;
            return new RestLoad(
                    this.pos,
                    (int) Math.min(draw, Integer.MAX_VALUE),
                    this.lossTenThousandths,
                    this.surplus);
        }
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

        /**
         * Returns this network with a short list of loads, because a replay reads the list in each
         * tick: the poles on one line loss are one load, and a user that draws nothing is left out.
         */
        Network forReplay() {
            List<RestLoad> loads = new ArrayList<>();
            Int2ObjectLinkedOpenHashMap<RestLoad> polesByLoss = new Int2ObjectLinkedOpenHashMap<>();
            for (RestLoad load : this.restLoads) {
                if (load.surplus()) {
                    polesByLoss.merge(load.lossTenThousandths(), load, RestLoad::with);
                } else if (load.drawFePerTick() > 0) {
                    loads.add(load);
                }
            }
            loads.addAll(polesByLoss.values());
            return new Network(this.generators, loads);
        }
    }

    private final List<Member> members;
    private final List<Network> networks;
    private final List<RestLoad> restLoads;
    private final LongSet behind;
    private long fedTo;
    private long settlements;
    private long replayedTicks;

    // The wait of the line. Not saved: a loaded line starts its wait again.
    private long allowedTick = AwayMember.NO_CLOCK;
    private long droppedTick = AwayMember.NO_CLOCK;
    private int waitedTicks;
    private long waitsSince = AwayMember.NO_CLOCK;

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
        this.behind = new LongOpenHashSet();
        for (Member member : this.members) {
            if (member.behind()) {
                this.behind.add(member.pos());
            }
        }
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

    /** Returns true when the line runs without the member at {@code pos}. */
    boolean isBehind(long pos) {
        return this.behind.contains(pos);
    }

    /** Returns true when the line runs without one of its members. */
    boolean hasBehind() {
        return !this.behind.isEmpty();
    }

    /** Returns how many members the line does not run without. */
    int membersNotBehind() {
        return this.members.size() - this.behind.size();
    }

    /** Returns this record with other marks on its members. */
    LineRecord withMembers(List<Member> marked) {
        LineRecord made = new LineRecord(marked, this.networks, this.fedTo);
        made.keepCountsOf(this);
        made.waitedTicks = this.waitedTicks;
        made.waitsSince = this.waitsSince;
        return made;
    }

    /** Notes that the line may do the tick of {@code gameTime}; that ends its wait. */
    void allowTick(long gameTime) {
        this.allowedTick = gameTime;
        endWait();
    }

    /** Returns true when the line may run in the tick of {@code gameTime}. */
    boolean isAllowed(long gameTime) {
        return this.allowedTick == gameTime;
    }

    /** Notes that a member did not do the tick that it was allowed: the line does not feed. */
    void takeBackLeave() {
        this.allowedTick = AwayMember.NO_CLOCK;
    }

    /** Notes the verdict {@code DROP} for the tick of {@code gameTime}. */
    void drop(long gameTime) {
        this.droppedTick = gameTime;
        endWait();
    }

    /** Returns true when the line got the verdict {@code DROP} for the tick of {@code gameTime}. */
    boolean isDropped(long gameTime) {
        return this.droppedTick == gameTime;
    }

    private void endWait() {
        this.waitedTicks = 0;
        this.waitsSince = AwayMember.NO_CLOCK;
    }

    /**
     * Notes that the line waits in the tick of {@code gameTime}. Only the ticks of a wait that has
     * a limit count towards it, so a lab that comes back part by part has the whole limit.
     */
    void waitTick(long gameTime, boolean hasLimit) {
        owesFrom(gameTime);
        this.waitedTicks = hasLimit ? this.waitedTicks + 1 : 0;
    }

    /** Returns the ticks in a row of a wait that has a limit. */
    int waitedTicks() {
        return this.waitedTicks;
    }

    /** Notes that the line stands still from {@code gameTime} on, unless it did so before. */
    void owesFrom(long gameTime) {
        if (this.waitsSince == AwayMember.NO_CLOCK) {
            this.waitsSince = gameTime;
        }
    }

    /** Notes a turn in the tick of {@code gameTime}: the line goes behind all that wait now. */
    void hadTurn(long gameTime) {
        this.waitsSince = gameTime + 1;
    }

    /** Returns since when the line waits for its turn. */
    long waitsSince() {
        return this.waitsSince;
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
