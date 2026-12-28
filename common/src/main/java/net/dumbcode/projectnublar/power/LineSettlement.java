package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * One slice of the time that a whole line owes, replayed inside one tick of the level. For each
 * tick of the past it does what a loaded line does, in the same order: each member does its tick,
 * the networks run, and the line has fed up to that tick.
 *
 * <p>A member whose clock is later than the replayed tick gave up its time before that clock. It
 * does no tick, gives nothing and gets nothing until the replay reaches its clock. The users of the
 * line that are no members count with their last draw ({@link LineRecord.RestLoad}).
 *
 * <p><b>Rest.</b> When a tick changed nothing but burning fuel, and says that the next ones cannot
 * either, the replay passes all of them at once. It stops before the tick in which a generator runs
 * out of fuel, and before a member comes in that gave up its time.
 *
 * <p>Game-thread only. {@link PowerLines} makes one for each slice; it keeps nothing for the next.
 */
final class LineSettlement implements NetworkStep {
    private final PowerNetworkManager manager;
    private final LineRecord record;
    private final List<PowerNetwork> networks;
    private final List<LineRecord.Network> remembered;
    private final List<AwayMember> members = new ArrayList<>();
    private final Long2ObjectOpenHashMap<AwayMember> memberAt = new Long2ObjectOpenHashMap<>();
    private final IntArrayList storedBefore = new IntArrayList();

    /** The game time of the replayed tick. */
    private long gameTime;

    /**
     * Starts a slice with no member.
     *
     * @param manager the manager of the level
     * @param record the record of the line; its feed time is where the replay goes on
     * @param networks the networks that the members are on
     * @param remembered for each of {@code networks}, in the same order, what the record knows of
     *     it
     */
    LineSettlement(
            PowerNetworkManager manager,
            LineRecord record,
            List<PowerNetwork> networks,
            List<LineRecord.Network> remembered) {
        this.manager = manager;
        this.record = record;
        this.networks = networks;
        this.remembered = remembered;
    }

    /**
     * Adds a member that is here and whole. Its clock must not be before the last feed of the line.
     */
    void add(long pos, AwayMember member) {
        this.members.add(member);
        this.memberAt.put(pos, member);
        this.storedBefore.add(0);
    }

    /**
     * Replays the ticks after the line's last feed, and leaves every member in a state that a save,
     * a break or a hopper may meet.
     *
     * @param target the last game time to replay
     * @param maxTicks the most ticks to replay one by one; ticks passed at rest do not count
     */
    void replay(long target, long maxTicks) {
        for (AwayMember member : this.members) {
            member.beginReplay();
        }
        // The loads of the past are the remembered ones, and those of now come back at the end.
        countAgain();
        long exactTicks = 0;
        while (this.record.fedTo() < target && exactTicks < maxTicks) {
            boolean rests = replayTick(this.record.fedTo() + 1);
            exactTicks++;
            this.record.setFedTo(this.gameTime);
            if (rests) {
                passRest(target);
            }
        }
        for (AwayMember member : this.members) {
            member.endReplay();
        }
        countAgain();
        this.record.countSlice(exactTicks);
    }

    private void countAgain() {
        for (PowerNetwork network : this.networks) {
            network.markSumsDirty();
            network.requestConsumerUpdate();
        }
    }

    /** Replays one tick and returns true when the line is at rest after it. */
    private boolean replayTick(long tick) {
        this.gameTime = tick;
        boolean rests = true;
        for (int i = 0; i < this.members.size(); i++) {
            AwayMember member = this.members.get(i);
            this.storedBefore.set(i, member.storedFe());
            if (member.awayClock() == tick - 1) {
                member.replayTick(tick);
            } else if (member.awayClock() == tick) {
                // It did this tick live, before its line stopped: nothing to compare with.
                rests = false;
            }
        }
        for (int i = 0; i < this.networks.size(); i++) {
            this.networks.get(i).run(this);
        }
        for (int i = 0; i < this.networks.size(); i++) {
            PowerNetwork network = this.networks.get(i);
            network.tellConsumersIfDue(this, this.manager);
            rests &= network.isAtRest(tick);
        }
        for (int i = 0; i < this.members.size() && rests; i++) {
            AwayMember member = this.members.get(i);
            rests =
                    member.awayClock() != tick
                            || (member.storedFe() == this.storedBefore.getInt(i)
                                    && member.restTicks() > 0);
        }
        return rests;
    }

    /** Passes the ticks after the replayed one that are equal to it, up to {@code target}. */
    private void passRest(long target) {
        long ticks = target - this.gameTime;
        for (int i = 0; i < this.members.size(); i++) {
            AwayMember member = this.members.get(i);
            long clock = member.awayClock();
            ticks =
                    Math.min(
                            ticks,
                            clock == this.gameTime
                                    ? member.restTicks()
                                    : clock - 1 - this.gameTime);
        }
        if (ticks <= 0) {
            return;
        }
        for (int i = 0; i < this.members.size(); i++) {
            AwayMember member = this.members.get(i);
            if (member.awayClock() == this.gameTime) {
                member.passRest(ticks);
            }
        }
        this.record.setFedTo(this.gameTime + ticks);
    }

    /** Returns the member at {@code pos} when it takes part in the replayed tick; else null. */
    private @Nullable AwayMember partaker(long pos) {
        AwayMember member = this.memberAt.get(pos);
        return member != null && member.awayClock() == this.gameTime && member.takesPart()
                ? member
                : null;
    }

    @Override
    public long gameTime() {
        return this.gameTime;
    }

    @Override
    public boolean replays() {
        return true;
    }

    @Override
    public @Nullable PowerSource source(long pos) {
        return partaker(pos) instanceof PowerSource source ? source : null;
    }

    @Override
    public boolean lacksSource(PowerNetwork network) {
        LongList generators = rememberedOf(network).generators();
        for (int i = 0; i < generators.size(); i++) {
            if (this.record.isBehind(generators.getLong(i))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public @Nullable BlockEntity receiver(long pos) {
        return partaker(pos) instanceof BlockEntity blockEntity ? blockEntity : null;
    }

    @Override
    public List<LineRecord.RestLoad> restLoads(PowerNetwork network) {
        return rememberedOf(network).restLoads();
    }

    private LineRecord.Network rememberedOf(PowerNetwork network) {
        return this.remembered.get(this.networks.indexOf(network));
    }
}
