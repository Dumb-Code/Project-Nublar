package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.dumbcode.projectnublar.power.api.PowerSource;
import net.dumbcode.projectnublar.power.rule.LineWait;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * The power lines of one level: the groups of networks that share a lab machine, a {@link
 * LineRecord} for each group with a finished generator, and what each line may do in the tick that
 * comes ({@link LineWait.Verdict}).
 *
 * <p>It finds a member by its position at each use and keeps no block entity, because another one
 * can take its place. It loads no chunk. Game-thread only; {@link PowerNetworkManager} owns it.
 */
final class PowerLines {
    /** How far from a generator a test's remembered load lies: no test loads a chunk there. */
    private static final int TEST_LOAD_BLOCKS_AWAY = 1_000_000;

    private final PowerNetworkManager manager;

    /** The positions of the members that are loaded, on a network or not. */
    private final LongOpenHashSet loadedMembers = new LongOpenHashSet();

    private final List<Line> lines = new ArrayList<>();
    private final Long2ObjectOpenHashMap<Line> lineByMember = new Long2ObjectOpenHashMap<>();

    /** True when a network or a member came or went since the last {@link #groupLines}. */
    private boolean stale;

    /** True when the lines were grouped again since the last {@link #updateRecords}. */
    private boolean changed;

    private final List<LineRecord> records;
    private final Long2ObjectOpenHashMap<LineRecord> recordByMember =
            new Long2ObjectOpenHashMap<>();

    /** The position that the current read uses; never kept past one read. */
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    /**
     * Makes the lines of a level that has no network yet.
     *
     * @param manager the manager of the level
     * @param saved the records of the save
     */
    PowerLines(PowerNetworkManager manager, List<LineRecord> saved) {
        this.manager = manager;
        this.records = new ArrayList<>(saved);
        for (LineRecord record : saved) {
            indexRecord(record);
        }
    }

    /** Returns the records of the level's lines, for the save. */
    List<LineRecord> records() {
        return this.records;
    }

    /** Returns the record that knows the member at the packed position {@code member}, or null. */
    @Nullable
    LineRecord recordAt(long member) {
        return this.recordByMember.get(member);
    }

    /** Works out the verdict of each line for the tick of the game time {@code comingTick}. */
    void beforeTick(ServerLevel level, long comingTick) {
        for (int i = 0; i < this.records.size(); i++) {
            verdictOf(level, this.records.get(i), comingTick);
        }
    }

    /** Returns the verdict of a member's line; {@code RUN} for a member that no record knows. */
    LineWait.Verdict verdictAt(ServerLevel level, long member, long comingTick) {
        LineRecord record = recordAt(member);
        return record == null ? LineWait.Verdict.RUN : verdictOf(level, record, comingTick);
    }

    /** Notes that a network came or went. */
    void markStale() {
        this.stale = true;
    }

    /** Notes whether a member stands at {@code pos}, in its chunk or in none that is loaded. */
    void noteMember(@Nullable LevelChunk chunk, long pos) {
        boolean stands =
                chunk != null && chunk.getBlockEntity(this.cursor.set(pos)) instanceof AwayMember;
        this.stale |= stands ? this.loadedMembers.add(pos) : this.loadedMembers.remove(pos);
    }

    /** Groups the lines again when a network or a member came or went. */
    void groupIfStale() {
        if (this.stale) {
            groupLines();
        }
    }

    /** Groups the networks into lines: two networks with one lab machine are on one line. */
    private void groupLines() {
        this.stale = false;
        this.changed = true;
        this.lines.clear();
        this.lineByMember.clear();
        for (int i = 0; i < this.manager.networks().size(); i++) {
            PowerNetwork network = this.manager.networks().get(i);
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
     * network of the line computed its sums. A line ran when one of its networks fed from a
     * generator; its other networks may be in grid memory. After a change of the lines, a record
     * with no generator left goes.
     */
    void updateRecords(ServerLevel level) {
        for (int i = 0; i < this.lines.size(); i++) {
            Line line = this.lines.get(i);
            if (!line.hasFed()) {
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
            this.manager.setDirty();
        }
        if (this.changed) {
            this.changed = false;
            dropRecordsWithNoGenerator(level);
        }
    }

    private void dropRecordsWithNoGenerator(ServerLevel level) {
        for (int i = this.records.size() - 1; i >= 0; i--) {
            LineRecord record = this.records.get(i);
            if (!hasGenerator(level, record)) {
                removeRecord(record);
                this.manager.setDirty();
            }
        }
    }

    /** Returns true while a finished generator of the record stands or is in a chunk not loaded. */
    private boolean hasGenerator(ServerLevel level, LineRecord record) {
        for (LineRecord.Member member : record.members()) {
            if (member.generator()) {
                LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
                if (chunk == null || memberAt(chunk, member) != null) {
                    return true;
                }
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
        LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
        return chunk == null || (line.isOpen() && memberAt(chunk, member) != null);
    }

    /**
     * Reads the generators and the loads of each network of {@code line}, and adds what the old
     * records know of the generators in {@code absent} and of the users that are not loaded. A
     * network in grid memory did not feed, so what the old records know of its loads counts.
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
            networks.add(
                    network.holdsGridMemory() && isRemembered(replaced, network)
                            ? new LineRecord.Network(network.sources(), List.of())
                            : readNetwork(level, network));
        }
        for (LineRecord record : replaced) {
            for (LineRecord.Network remembered : record.networks()) {
                int index = indexOfSameNetwork(line, remembered);
                PowerNetwork held =
                        index >= 0 && line.networks.get(index).holdsGridMemory()
                                ? line.networks.get(index)
                                : null;
                LongList generators = new LongArrayList(remembered.generators());
                generators.removeIf(pos -> !absentPositions.contains(pos));
                List<LineRecord.RestLoad> loads = new ArrayList<>(remembered.restLoads());
                loads.removeIf(load ->
                        PowerNetworkManager.chunkAt(level, load.pos()) != null
                                && (held == null || !held.hasEndpoint(load.pos())));
                if (generators.isEmpty() && loads.isEmpty()) {
                    continue;
                }
                LineRecord.Network kept = new LineRecord.Network(generators, loads);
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
            LevelChunk chunk = PowerNetworkManager.chunkAt(level, pos);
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
            if (isSameNetwork(line.networks.get(i), remembered)) {
                return i;
            }
        }
        return -1;
    }

    /** Returns true when one of {@code records} knows {@code network}. */
    private boolean isRemembered(List<LineRecord> records, PowerNetwork network) {
        for (LineRecord record : records) {
            for (LineRecord.Network remembered : record.networks()) {
                if (isSameNetwork(network, remembered)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isSameNetwork(PowerNetwork network, LineRecord.Network remembered) {
        for (int i = 0; i < remembered.generators().size(); i++) {
            if (this.manager.networkOf(remembered.generators().getLong(i)) == network) {
                return true;
            }
        }
        for (LineRecord.RestLoad load : remembered.restLoads()) {
            if (network.hasEndpoint(load.pos())) {
                return true;
            }
        }
        return false;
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
     * Returns the line whose members count as here: one with a generator that ticks before one with
     * none, then the one with the most members of {@code record} that are loaded and tick, then the
     * first. Null when no such member is on a line.
     */
    private @Nullable Line mainLineOf(
            ServerLevel level, LineRecord record, List<Line> recordLines) {
        Line main = null;
        int most = 0;
        boolean mainHasGenerator = false;
        for (Line line : recordLines) {
            int count = 0;
            boolean hasGenerator = false;
            for (LineRecord.Member member : record.members()) {
                if (!member.behind()
                        && this.lineByMember.get(member.pos()) == line
                        && stateOf(level, member, line, false) == MemberState.HERE) {
                    count++;
                    hasGenerator |= member.generator();
                }
            }
            if (count > 0 && (hasGenerator == mainHasGenerator ? count > most : hasGenerator)) {
                main = line;
                most = count;
                mainHasGenerator = hasGenerator;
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
                if (!this.loadedMembers.contains(pos)
                        && PowerNetworkManager.chunkAt(level, pos) != null) {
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
        LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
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
        if (line == null && (member.generator() || this.manager.isQueued(member.pos()))) {
            // A finished generator is always on a line once the manager has looked at it, and a
            // block that loaded after the last membership pass is on none yet.
            return MemberState.AWAY;
        }
        if (line == main) {
            return MemberState.HERE;
        }
        return open ? MemberState.AWAY : MemberState.GONE;
    }

    /**
     * Returns the block entity of {@code member} in its chunk; null when no such member stands. A
     * generator that is not finished is no member.
     */
    private @Nullable AwayMember memberAt(LevelChunk chunk, LineRecord.Member member) {
        BlockEntity found = chunk.getBlockEntity(this.cursor.set(member.pos()));
        return found instanceof AwayMember away
                        && (found instanceof PowerSource) == member.generator()
                        && (!member.generator() || PowerMembers.isConductor(found.getBlockState()))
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
        AwayMember found = memberAt(PowerNetworkManager.chunkAt(level, member.pos()), member);
        long clock = found.awayClock();
        return clock != AwayMember.NO_CLOCK && Math.max(clock, fedTo) < comingTick - 1;
    }

    /** GameTest seam ({@link PowerNetworkManager#setBackForTests}). */
    void setBackForTests(ServerLevel level, BlockPos member, long ticks) {
        LineRecord record = recordForTests(member);
        for (LineRecord.Member known : record.members()) {
            LevelChunk chunk = PowerNetworkManager.chunkAt(level, known.pos());
            AwayMember found = chunk == null ? null : memberAt(chunk, known);
            if (found != null && found.awayClock() != AwayMember.NO_CLOCK) {
                found.skipAway(found.awayClock() - ticks);
                chunk.markUnsaved();
            }
        }
        record.setFedTo(record.fedTo() - ticks);
        this.manager.setDirty();
    }

    /** GameTest seam ({@link PowerNetworkManager#addRestLoadForTests}). */
    void addRestLoadForTests(BlockPos generator, int drawFePerTick, int lossTenThousandths) {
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
        this.manager.setDirty();
    }

    private LineRecord recordForTests(BlockPos member) {
        LineRecord record = recordAt(member.asLong());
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

        /** Returns true when a network of the line fed from a generator at the last feed. */
        private boolean hasFed() {
            for (int i = 0; i < this.networks.size(); i++) {
                PowerNetwork network = this.networks.get(i);
                if (network.sourceCount() > 0 && !network.holdsGridMemory()) {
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
}
