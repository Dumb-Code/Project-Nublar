package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.dumbcode.projectnublar.power.api.PowerKeeper;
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
 * <p>Before a tick of the level each line gets its verdict ({@link #beforeTick}), and only a member
 * that was allowed does its tick. After the block entities ticked, the networks of a line run once
 * for that game time, when each member that was allowed did its tick; else the line waits ({@link
 * #runNetworks}). So the clocks of the members and the time of the last feed always say which ticks
 * the line still owes.
 *
 * <p>It finds a member by its position at each use and keeps no block entity, because another one
 * can take its place. It loads no chunk. Game-thread only; {@link PowerNetworkManager} owns it.
 */
final class PowerLines {
    /** How far from a generator a test's remembered load lies: no test loads a chunk there. */
    private static final int TEST_LOAD_BLOCKS_AWAY = 1_000_000;

    private static final Comparator<OwingLine> LONGEST_WAIT_FIRST =
            Comparator.comparingLong(line -> line.record().waitsSince());

    private final PowerNetworkManager manager;

    /** The positions of the members that are loaded, on a network or not. */
    private final LongOpenHashSet loadedMembers = new LongOpenHashSet();

    private final List<Line> lines = new ArrayList<>();
    private final Long2ObjectOpenHashMap<Line> lineByMember = new Long2ObjectOpenHashMap<>();
    private final Reference2ObjectOpenHashMap<PowerNetwork, Line> lineByNetwork =
            new Reference2ObjectOpenHashMap<>();

    /** True when a network or a member came or went since the last {@link #groupLines}. */
    private boolean stale;

    /** True when the lines were grouped again since the last {@link #updateRecords}. */
    private boolean changed;

    private final List<LineRecord> records;
    private final Long2ObjectOpenHashMap<LineRecord> recordByMember =
            new Long2ObjectOpenHashMap<>();

    /** The loaded members that no record knows. */
    private final LongArrayList membersWithNoRecord = new LongArrayList();

    /** True when a member or a record came or went since {@link #membersWithNoRecord} was made. */
    private boolean membersChanged = true;

    /** The lines that owe time in the tick that comes; empty between two calls. */
    private final List<OwingLine> owing = new ArrayList<>();

    /** The member ticks that all lines together may replay in one tick of the level. */
    private int replayBudget = PowerNetworkManager.REPLAY_MEMBER_TICKS_PER_LEVEL_TICK;

    private final NetworkStep.Live liveStep = new NetworkStep.Live();

    /** The result of {@link #linesOf}: a line that waits is looked at in each tick. */
    private final List<Line> linesOfRecord = new ArrayList<>();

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

    /** GameTest seam ({@link PowerNetworkManager#setReplayBudgetForTests}). */
    void setReplayBudgetForTests(int memberTicks) {
        this.replayBudget = memberTicks;
    }

    /** Returns the verdict of a member's line; {@code RUN} for a member that no record knows. */
    LineWait.Verdict verdictAt(ServerLevel level, long member, long comingTick) {
        LineRecord record = recordAt(member);
        return record == null
                ? LineWait.Verdict.RUN
                : LineWait.verdict(find(level, record, comingTick).state());
    }

    // Before a tick of the level: the verdicts.

    /**
     * Gives each line its verdict for the tick of the game time {@code comingTick}: allows the
     * members that may tick, replays the time that lines owe, and lets the others wait. A line of
     * which a GameTest holds a member gets nothing. A line at work, and one that is not loaded at
     * all, costs a few reads for each member and makes no object.
     */
    void beforeTick(ServerLevel level, long comingTick) {
        if (this.membersChanged) {
            findMembersWithNoRecord();
        }
        for (int i = 0; i < this.membersWithNoRecord.size(); i++) {
            AwayMember member = tickingMember(level, this.membersWithNoRecord.getLong(i));
            if (member != null && !member.isHeldForTests()) {
                allowAlone(member, comingTick);
            }
        }
        for (int i = 0; i < this.records.size(); i++) {
            LineRecord record = this.records.get(i);
            if (record.hasBehind() && !hasTickingMember(level, record)) {
                record = forgetBehind(record);
            }
            if (!hasLoadedMember(level, record)) {
                record.waitTick(comingTick, false);
            } else if (isAtWork(level, record, comingTick - 1)) {
                allow(level, record, comingTick);
            } else if (!isHeldForTests(level, record)) {
                decide(level, record, comingTick);
            }
        }
        if (!this.owing.isEmpty()) {
            settleInTurns(level, comingTick);
            this.owing.clear();
        }
    }

    private static boolean hasLoadedMember(ServerLevel level, LineRecord record) {
        List<LineRecord.Member> members = record.members();
        for (int i = 0; i < members.size(); i++) {
            if (PowerNetworkManager.chunkAt(level, members.get(i).pos()) != null) {
                return true;
            }
        }
        return false;
    }

    private boolean hasTickingMember(ServerLevel level, LineRecord record) {
        List<LineRecord.Member> members = record.members();
        for (int i = 0; i < members.size(); i++) {
            if (tickingMember(level, members.get(i).pos()) != null) {
                return true;
            }
        }
        return false;
    }

    private void findMembersWithNoRecord() {
        this.membersChanged = false;
        this.membersWithNoRecord.clear();
        LongIterator members = this.loadedMembers.iterator();
        while (members.hasNext()) {
            long pos = members.nextLong();
            if (!this.recordByMember.containsKey(pos)) {
                this.membersWithNoRecord.add(pos);
            }
        }
    }

    /** Returns the member at {@code pos} when its chunk ticks blocks; else null. */
    private @Nullable AwayMember tickingMember(ServerLevel level, long pos) {
        LevelChunk chunk = PowerNetworkManager.chunkAt(level, pos);
        return chunk != null
                        && ticksBlockAt(level, chunk, pos)
                        && chunk.getBlockEntity(this.cursor.set(pos)) instanceof AwayMember member
                ? member
                : null;
    }

    /** Lets a member tick for which no line waits. It gives up the time that it owes. */
    private static void allowAlone(AwayMember member, long comingTick) {
        if (member.awayClock() != comingTick - 1) {
            member.skipAway(comingTick - 1);
        }
        member.allowTick(comingTick);
    }

    /**
     * Returns true for a line that only goes on: it fed in the last tick, each member that is not
     * behind ticks and did the last tick, all of them are on one line, and nobody else is on it.
     */
    private boolean isAtWork(ServerLevel level, LineRecord record, long lastTick) {
        if (record.fedTo() != lastTick) {
            return false;
        }
        Line line = null;
        List<LineRecord.Member> members = record.members();
        for (int i = 0; i < members.size(); i++) {
            LineRecord.Member member = members.get(i);
            LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
            boolean ticks = chunk != null && ticksBlockAt(level, chunk, member.pos());
            if (member.behind()) {
                if (ticks) {
                    return false;
                }
                continue;
            }
            Line own = this.lineByMember.get(member.pos());
            AwayMember found = ticks ? memberAt(chunk, member) : null;
            if (found == null
                    || found.awayClock() != lastTick
                    || found.isHeldForTests()
                    || own == null
                    || (line != null && line != own)) {
                return false;
            }
            line = own;
        }
        return line != null && !hasMemberNotIn(line, record);
    }

    private boolean isHeldForTests(ServerLevel level, LineRecord record) {
        for (LineRecord.Member member : record.members()) {
            AwayMember found = loadedMember(level, member);
            if (found != null && found.isHeldForTests()) {
                return true;
            }
        }
        return false;
    }

    /** Allows the tick of each member that is not behind; all of them must be here. */
    private void allow(ServerLevel level, LineRecord record, long comingTick) {
        List<LineRecord.Member> members = record.members();
        for (int i = 0; i < members.size(); i++) {
            LineRecord.Member member = members.get(i);
            AwayMember found = member.behind() ? null : loadedMember(level, member);
            if (found != null) {
                found.allowTick(comingTick);
            }
        }
        record.allowTick(comingTick);
    }

    /** Works out the verdict of a line and does what it says, but for a settlement. */
    private void decide(ServerLevel level, LineRecord known, long comingTick) {
        long lastTick = comingTick - 1;
        Found found = find(level, known, comingTick);
        LineWait.Verdict verdict = LineWait.verdict(found.state());
        if (verdict == LineWait.Verdict.DROP) {
            drop(level, known, comingTick);
            return;
        }
        LineRecord record = takeBack(level, known, found, comingTick);
        switch (verdict) {
            case RUN -> run(level, record, comingTick);
            case SETTLE -> settleLater(level, record, found, comingTick);
            case SETTLE_WITHOUT_ABSENT -> {
                record = leaveAbsentBehind(level, record, found);
                if (found.state().owed() == 0) {
                    run(level, record, comingTick);
                } else {
                    settleLater(level, record, found, comingTick);
                }
            }
            default -> waitForLine(level, record, found.state().waitHasLimit(), comingTick);
        }
    }

    private void run(ServerLevel level, LineRecord record, long comingTick) {
        repairClocks(level, record, comingTick - 1);
        record.setFedTo(comingTick - 1);
        allow(level, record, comingTick);
    }

    /**
     * Gives each member that is here a clock that the line can go on from: a block with no clock,
     * or with one in the future, owes nothing, and nobody owes a tick in which the line fed.
     */
    private void repairClocks(ServerLevel level, LineRecord record, long lastTick) {
        if (record.fedTo() > lastTick) {
            record.setFedTo(lastTick);
        }
        for (LineRecord.Member member : record.members()) {
            AwayMember found = member.behind() ? null : loadedMember(level, member);
            if (found == null) {
                continue;
            }
            if (found.awayClock() == AwayMember.NO_CLOCK || found.awayClock() > lastTick) {
                found.skipAway(lastTick);
            } else {
                found.raiseAwayClock(record.fedTo());
            }
        }
    }

    private void waitForLine(
            ServerLevel level, LineRecord record, boolean hasLimit, long comingTick) {
        record.waitTick(comingTick, hasLimit);
        for (LineRecord.Member member : record.members()) {
            AwayMember found = member.behind() ? null : loadedMember(level, member);
            if (found == null) {
                continue;
            }
            if (found.takesPart()) {
                found.keepBaseline();
            } else if (tickingMember(level, member.pos()) != null) {
                // The cable of another mod feeds it, so it does not need the line.
                allowAlone(found, comingTick);
            }
        }
    }

    /**
     * Gives up the time that the loaded members owe, and lets those that tick go on. The end of the
     * tick makes the record again.
     */
    private void drop(ServerLevel level, LineRecord record, long comingTick) {
        for (LineRecord.Member member : record.members()) {
            AwayMember found = loadedMember(level, member);
            if (found == null) {
                continue;
            }
            found.skipAway(comingTick - 1);
            if (tickingMember(level, member.pos()) != null) {
                found.allowTick(comingTick);
            }
        }
        record.drop(comingTick);
        this.changed = true;
    }

    /**
     * Takes back each member that was left behind and is on the line again: the line ran without
     * it, so it owes nothing up to the last feed. One that ticks beside the line, or has lost its
     * cable for certain, runs alone. With nobody on the line, one that can still join it waits.
     *
     * <p>When one with a generator of its own ticks beside the line, the line makes its record
     * again at its next feed, without that one ({@link #livesApart}).
     *
     * @return the record with those members taken back
     */
    private LineRecord takeBack(
            ServerLevel level, LineRecord record, Found found, long comingTick) {
        if (!record.hasBehind()) {
            return record;
        }
        List<LineRecord.Member> members = new ArrayList<>(record.members());
        boolean anyBack = false;
        for (int i = 0; i < members.size(); i++) {
            LineRecord.Member member = members.get(i);
            AwayMember ticking = member.behind() ? tickingMember(level, member.pos()) : null;
            if (ticking == null) {
                continue;
            }
            MemberState state = stateOf(level, member, found.main(), found.open());
            if (state == MemberState.HERE) {
                ticking.raiseAwayClock(record.fedTo());
                members.set(i, member.withBehind(false));
                anyBack = true;
            } else if (found.main() != null || state == MemberState.GONE || !ticking.takesPart()) {
                allowAlone(ticking, comingTick);
                if (found.main() != null
                        && hasTickingGenerator(level, this.lineByMember.get(member.pos()))) {
                    countAnew(found.main());
                }
            }
        }
        return anyBack ? replaceMembers(record, members, found.main()) : record;
    }

    /** Marks each member that is away as behind: the line goes on without it. */
    private LineRecord leaveAbsentBehind(ServerLevel level, LineRecord record, Found found) {
        List<LineRecord.Member> members = new ArrayList<>(record.members());
        members.replaceAll(member ->
                stateOf(level, member, found.main(), found.open()) == MemberState.HERE
                        ? member
                        : member.withBehind(true));
        return replaceMembers(record, members, found.main());
    }

    /**
     * Takes the marks off a line of which nothing ticks. When the player comes back, the line waits
     * for each member again, so a part that was left behind in the last visit gets its time of this
     * trip. A clock that is older than the last feed is raised to it as in any wait.
     */
    private LineRecord forgetBehind(LineRecord record) {
        List<LineRecord.Member> members = new ArrayList<>(record.members());
        members.replaceAll(member -> member.withBehind(false));
        return replaceMembers(record, members, null);
    }

    /**
     * Puts a record with other marks in place of {@code record}; the networks of {@code main}, the
     * line of the members that are here, count anew.
     */
    private LineRecord replaceMembers(
            LineRecord record, List<LineRecord.Member> members, @Nullable Line main) {
        LineRecord made = record.withMembers(members);
        this.records.set(this.records.indexOf(record), made);
        indexRecord(made);
        if (main != null) {
            countAnew(main);
        }
        this.manager.setDirty();
        return made;
    }

    private static void countAnew(Line line) {
        for (PowerNetwork network : line.networks) {
            network.markSumsDirty();
            network.requestConsumerUpdate();
        }
    }

    private boolean hasTickingGenerator(ServerLevel level, @Nullable Line line) {
        if (line == null) {
            return false;
        }
        for (int i = 0; i < line.generators.size(); i++) {
            if (tickingMember(level, line.generators.getLong(i)) != null) {
                return true;
            }
        }
        return false;
    }

    /** Asks each member of a line that owes time whether it is whole, and notes the line. */
    private void settleLater(ServerLevel level, LineRecord record, Found found, long comingTick) {
        AwayMember.Readiness readiness = prepareReplay(level, record);
        if (readiness == AwayMember.Readiness.GONE) {
            drop(level, record, comingTick);
        } else if (readiness == AwayMember.Readiness.WAIT) {
            waitForLine(level, record, false, comingTick);
        } else {
            record.owesFrom(comingTick);
            this.owing.add(new OwingLine(record, found.main()));
        }
    }

    private AwayMember.Readiness prepareReplay(ServerLevel level, LineRecord record) {
        AwayMember.Readiness line = AwayMember.Readiness.READY;
        for (LineRecord.Member member : record.members()) {
            AwayMember found = member.behind() ? null : loadedMember(level, member);
            if (found == null || !found.takesPart()) {
                continue;
            }
            AwayMember.Readiness own = found.prepareReplay();
            if (own == AwayMember.Readiness.GONE) {
                return own;
            }
            if (own == AwayMember.Readiness.WAIT) {
                line = own;
            }
        }
        return line;
    }

    /**
     * Shares the budget of this tick out among the lines that owe time, the one that waits longest
     * first. A line that owes nothing after its turn does the coming tick; each other one waits.
     */
    private void settleInTurns(ServerLevel level, long comingTick) {
        this.owing.sort(LONGEST_WAIT_FIRST);
        int lines = this.owing.size();
        int turns = LineWait.turns(this.replayBudget, lines);
        for (int i = 0; i < lines; i++) {
            OwingLine line = this.owing.get(i);
            LineRecord record = line.record();
            if (i < turns) {
                int ticks =
                        LineWait.sliceTicks(this.replayBudget, lines, record.membersNotBehind());
                settle(level, record, line.line(), comingTick - 1, ticks);
                if (record.fedTo() == comingTick - 1) {
                    allow(level, record, comingTick);
                    continue;
                }
                record.hadTurn(comingTick);
            }
            waitForLine(level, record, false, comingTick);
        }
    }

    /** Replays what a line owes up to {@code target}, but at most {@code maxTicks} exact ticks. */
    private void settle(
            ServerLevel level, LineRecord record, Line line, long target, long maxTicks) {
        repairClocks(level, record, target);
        List<LineRecord.Network> remembered = new ArrayList<>();
        for (int i = 0; i < line.networks.size(); i++) {
            remembered.add(new LineRecord.Network(LongList.of(), List.of()));
        }
        for (LineRecord.Network network : record.networks()) {
            int index = indexOfSameNetwork(line, network);
            if (index >= 0) {
                remembered.set(index, remembered.get(index).with(network));
            }
        }
        remembered.replaceAll(LineRecord.Network::forReplay);
        LineSettlement settlement =
                new LineSettlement(this.manager, record, line.networks, remembered);
        for (LineRecord.Member member : record.members()) {
            AwayMember found = member.behind() ? null : loadedMember(level, member);
            if (found != null) {
                settlement.add(member.pos(), found);
            }
        }
        settlement.replay(target, maxTicks);
        this.manager.setDirty();
    }

    // The tick of the level: the networks run.

    /**
     * Runs each network whose line may run in this tick, then lets each of them tell its consumers
     * a change. The networks of a line that waits keep their state, as in grid memory. A line that
     * ran for this game time already does nothing.
     *
     * @return how many networks computed their sums
     */
    int runNetworks(ServerLevel level) {
        startTick(level);
        List<PowerNetwork> networks = this.manager.networks();
        int sums = 0;
        for (int i = 0; i < networks.size(); i++) {
            PowerNetwork network = networks.get(i);
            Line line = this.lineByNetwork.get(network);
            this.liveStep.start(level, line.record);
            if (line.turn == LineTurn.WAITS) {
                network.hold();
            } else if (line.turn == LineTurn.RUNS) {
                sums += network.run(this.liveStep) ? 1 : 0;
            }
            if (network.isKeepChargesDue() && isOfLineWithGenerator(level, network)) {
                network.keepCharges(this.liveStep);
            }
        }
        for (int i = 0; i < networks.size(); i++) {
            PowerNetwork network = networks.get(i);
            Line line = this.lineByNetwork.get(network);
            if (line.turn == LineTurn.RUNS) {
                this.liveStep.start(level, line.record);
                network.tellConsumersIfDue(this.liveStep, this.manager);
            }
        }
        return sums;
    }

    /**
     * Returns true when a line that still has a generator knows {@code network} as one that a
     * generator feeds. A cable with a loose end that no generator can feed is no such network, also
     * when it shares a machine or a fence post with one.
     */
    private boolean isOfLineWithGenerator(ServerLevel level, PowerNetwork network) {
        for (LineRecord record : this.records) {
            if (!hasGenerator(level, record)) {
                continue;
            }
            for (LineRecord.Network remembered : record.networks()) {
                if (!remembered.generators().isEmpty() && isSameNetwork(network, remembered)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void startTick(ServerLevel level) {
        long gameTime = level.getGameTime();
        for (int i = 0; i < this.records.size(); i++) {
            LineRecord record = this.records.get(i);
            if (record.isAllowed(gameTime) && !haveTicked(level, record, gameTime)) {
                record.takeBackLeave();
            }
        }
        for (int i = 0; i < this.lines.size(); i++) {
            Line line = this.lines.get(i);
            line.turn = LineTurn.RUNS;
            line.record = null;
            line.dropped = false;
            line.runsAlone = false;
            startTick(line, gameTime);
        }
    }

    /**
     * Returns true when each member that was allowed did the tick of {@code gameTime}. A chunk can
     * stop to tick after the verdict. A member that is gone since then counts as nobody.
     */
    private boolean haveTicked(ServerLevel level, LineRecord record, long gameTime) {
        List<LineRecord.Member> members = record.members();
        for (int i = 0; i < members.size(); i++) {
            LineRecord.Member member = members.get(i);
            if (member.behind()) {
                continue;
            }
            LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
            if (chunk == null) {
                return false;
            }
            AwayMember found = memberAt(chunk, member);
            if (found != null && !found.didTick(gameTime)) {
                return false;
            }
        }
        return true;
    }

    /** Finds what a line may do in this tick, from the records that know its members. */
    private void startTick(Line line, long gameTime) {
        boolean waits = false;
        boolean ran = false;
        boolean hasBehind = false;
        int generators = line.generators.size();
        for (int i = 0; i < generators + line.machines.size(); i++) {
            long pos =
                    i < generators
                            ? line.generators.getLong(i)
                            : line.machines.getLong(i - generators);
            LineRecord record = this.recordByMember.get(pos);
            if (record == null) {
                continue;
            }
            if (record.isDropped(gameTime)) {
                line.dropped = true;
            } else if (record.isBehind(pos)) {
                hasBehind = true;
            } else {
                line.record = record;
                ran |= record.fedTo() == gameTime;
                waits |= record.fedTo() != gameTime && !record.isAllowed(gameTime);
            }
        }
        line.runsAlone = hasBehind && line.record == null && !line.dropped;
        if (waits || ran) {
            line.turn = waits ? LineTurn.WAITS : LineTurn.RAN;
        }
    }

    // The lines and their records.

    /** Notes that a network came or went. */
    void markStale() {
        this.stale = true;
    }

    /** Notes whether a member stands at {@code pos}, in its chunk or in none that is loaded. */
    void noteMember(@Nullable LevelChunk chunk, long pos) {
        boolean stands =
                chunk != null && chunk.getBlockEntity(this.cursor.set(pos)) instanceof AwayMember;
        boolean isNew = stands ? this.loadedMembers.add(pos) : this.loadedMembers.remove(pos);
        this.stale |= isNew;
        this.membersChanged |= isNew;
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
        this.lineByNetwork.clear();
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
        for (Line line : this.lines) {
            for (PowerNetwork network : line.networks) {
                this.lineByNetwork.put(network, line);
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
     * network of the line computed its sums, or when the line got the verdict {@code DROP}. A line
     * fed when one of its networks fed from a generator; its other networks may be in grid memory.
     * After a change of the lines, a record with no generator left goes.
     */
    void updateRecords(ServerLevel level) {
        long gameTime = level.getGameTime();
        for (int i = 0; i < this.lines.size(); i++) {
            Line line = this.lines.get(i);
            // The members that were left behind must not take the record away from their old line.
            if (line.turn != LineTurn.RUNS || line.runsAlone) {
                continue;
            }
            boolean fed = line.hasFed();
            LineRecord record = line.record;
            if (record == null && fed) {
                record = this.recordByMember.get(line.generators.getLong(0));
            }
            long sums = line.sumsComputed();
            // Another part of a line that was split may have taken the record of both.
            if (line.dropped || (fed && (record == null || line.recordedSums != sums))) {
                record = makeRecordAgain(level, line);
                line.recordedSums = sums;
            }
            if (record != null) {
                record.setFedTo(gameTime);
                this.manager.setDirty();
            }
        }
        if (this.changed) {
            this.changed = false;
            for (int i = 0; i < this.records.size(); i++) {
                if (this.records.get(i).isDropped(gameTime)) {
                    forgetGoneMembers(level, this.records.get(i), gameTime);
                }
            }
            dropRecordsWithNoGenerator(level);
        }
    }

    /**
     * Makes a dropped record again when none of its members is on a line: without those that are
     * gone or have lost their cable.
     */
    private void forgetGoneMembers(ServerLevel level, LineRecord record, long gameTime) {
        List<LineRecord.Member> members = new ArrayList<>(record.members());
        members.removeIf(member -> stateOf(level, member, null, false) == MemberState.GONE);
        LineRecord made = new LineRecord(members, record.networks(), gameTime);
        made.keepCountsOf(record);
        this.records.set(this.records.indexOf(record), made);
        unindexRecord(record);
        indexRecord(made);
        this.manager.setDirty();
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
     * Another line that lives apart from this one makes a record of its own at its next feed.
     */
    private LineRecord makeRecordAgain(ServerLevel level, Line line) {
        List<LineRecord> replaced = recordsOf(line);
        LongOpenHashSet behind = new LongOpenHashSet();
        List<LineRecord.Member> absent = new ArrayList<>();
        for (LineRecord record : replaced) {
            for (LineRecord.Member member : record.members()) {
                if (this.lineByMember.get(member.pos()) != line) {
                    if (!livesApart(level, line, record, member)
                            && canComeBack(level, line, member)) {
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
     * Returns true when one of the two, {@code line} or a member that is on another line, was left
     * behind and the other one ran on, and the member's line has a generator that ticks. Then each
     * has its own time away. While the chunks of one lab load, neither is behind the other.
     */
    private boolean livesApart(
            ServerLevel level, Line line, LineRecord record, LineRecord.Member member) {
        if (!hasTickingGenerator(level, this.lineByMember.get(member.pos()))) {
            return false;
        }
        for (LineRecord.Member known : record.members()) {
            if (!known.behind() && this.lineByMember.get(known.pos()) == line) {
                return member.behind();
            }
        }
        return !member.behind();
    }

    /**
     * Returns true when a member that is not on {@code line} can still join it: its chunk is not
     * loaded, or it stands there and the part between them may be in a chunk that is not loaded. A
     * machine that lost its cable cannot, or each new record would take it in and be dropped again.
     */
    private boolean canComeBack(ServerLevel level, Line line, LineRecord.Member member) {
        LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
        if (chunk == null) {
            return true;
        }
        AwayMember found = line.isOpen() ? memberAt(chunk, member) : null;
        return found != null && !isCutOff(found, member.pos());
    }

    /**
     * Reads the generators and the loads of each network of {@code line}, and adds what the old
     * records know of the generators in {@code absent} and of the users that are not loaded. A
     * network in grid memory did not feed, so what the old records know of its loads counts. Each
     * pole of a fence counts once, also when two cables of the line reach its fence.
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
        LongOpenHashSet countedPoles = new LongOpenHashSet();
        List<LineRecord.Network> networks = new ArrayList<>();
        for (PowerNetwork network : line.networks) {
            networks.add(
                    network.holdsGridMemory() && isRemembered(replaced, network)
                            ? new LineRecord.Network(network.sources(), List.of())
                            : readNetwork(level, network, countedPoles));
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
                        !lastReadingCounts(level, load, held)
                                || (load.surplus() && !countedPoles.add(load.pos())));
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

    /**
     * Returns true when what an old record knows of a user still counts, because the user could not
     * be read now.
     *
     * @param held the network of the user when it is in grid memory; else null
     */
    private static boolean lastReadingCounts(
            ServerLevel level, LineRecord.RestLoad load, @Nullable PowerNetwork held) {
        if (load.surplus()) {
            return held != null
                    || !level.isPositionTickingWithEntitiesLoaded(
                            PowerNetworkManager.chunkKey(load.pos()));
        }
        return PowerNetworkManager.chunkAt(level, load.pos()) == null
                || (held != null && held.hasEndpoint(load.pos()));
    }

    /**
     * Reads one network. A user whose chunk is not loaded is left out: its last reading counts. A
     * fence post is in the list as a user that draws nothing, by which the network is known again,
     * and each pole that gets its charge through it is there with what it spends.
     *
     * @param countedPoles the poles that a network of this line has counted; the new ones join them
     */
    private LineRecord.Network readNetwork(
            ServerLevel level, PowerNetwork network, LongOpenHashSet countedPoles) {
        List<LineRecord.RestLoad> loads = new ArrayList<>();
        LongList endpoints = network.endpoints();
        for (int i = 0; i < endpoints.size(); i++) {
            long pos = endpoints.getLong(i);
            LevelChunk chunk = PowerNetworkManager.chunkAt(level, pos);
            if (chunk == null || this.loadedMembers.contains(pos)) {
                continue;
            }
            BlockPos at = this.cursor.set(pos);
            BlockEntity user = chunk.getBlockEntity(at);
            int loss = network.lineLossOf(at);
            int draw =
                    user instanceof PowerConsumer consumer
                            ? Math.max(0, consumer.ratedDrawFePerTick())
                            : 0;
            loads.add(new LineRecord.RestLoad(pos, draw, loss, false));
            if (user instanceof PowerKeeper keeper && network.sourceCount() > 0) {
                LongList poles = keeper.findFed(countedPoles);
                for (int j = 0; j < poles.size(); j++) {
                    loads.add(
                            new LineRecord.RestLoad(
                                    poles.getLong(j), keeper.drainFePerTick(), loss, true));
                }
            }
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

    /**
     * Returns true when {@code network} has a generator of {@code remembered}, or a user of it that
     * is not on the cable of such a generator: a fence post can stand between two cables.
     */
    private boolean isSameNetwork(PowerNetwork network, LineRecord.Network remembered) {
        LongList generators = remembered.generators();
        for (int i = 0; i < generators.size(); i++) {
            if (this.manager.networkOf(generators.getLong(i)) == network) {
                return true;
            }
        }
        for (LineRecord.RestLoad load : remembered.restLoads()) {
            if (!load.surplus()
                    && network.hasEndpoint(load.pos())
                    && !isUserOfAny(load.pos(), generators)) {
                return true;
            }
        }
        return false;
    }

    /** Returns true when the user at {@code user} is on a network of one of {@code generators}. */
    private boolean isUserOfAny(long user, LongList generators) {
        for (int i = 0; i < generators.size(); i++) {
            PowerNetwork network = this.manager.networkOf(generators.getLong(i));
            if (network != null && network.hasEndpoint(user)) {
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
        this.membersChanged = true;
        for (LineRecord.Member member : record.members()) {
            this.recordByMember.put(member.pos(), record);
        }
    }

    private void removeRecord(LineRecord record) {
        this.records.remove(record);
        unindexRecord(record);
    }

    private void unindexRecord(LineRecord record) {
        this.membersChanged = true;
        for (LineRecord.Member member : record.members()) {
            this.recordByMember.remove(member.pos(), record);
        }
    }

    /** Looks for the members of {@code record} and counts what the verdict goes by. */
    private Found find(ServerLevel level, LineRecord record, long comingTick) {
        List<Line> recordLines = linesOf(record);
        Line main = mainLineOf(level, record, recordLines, false);
        if (main == null) {
            // The part that the line ran without is back, and the other part is away.
            main = mainLineOf(level, record, recordLines, true);
        }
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
        if (main == null && absent == 0) {
            // Each member is behind and none is here: the line waits for the first one.
            absent = 1;
        }
        return new Found(
                main,
                open,
                new LineWait.LineState(
                        changed, absent, owed, generatorTicks, userNear, record.waitedTicks()));
    }

    /**
     * Returns the lines that the members of {@code record} are on, each once, up to the next call.
     */
    private List<Line> linesOf(LineRecord record) {
        List<Line> found = this.linesOfRecord;
        found.clear();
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
     *
     * @param behind whether to look at the members that the line ran without, or at the others
     */
    private @Nullable Line mainLineOf(
            ServerLevel level, LineRecord record, List<Line> recordLines, boolean behind) {
        Line main = null;
        int most = 0;
        boolean mainHasGenerator = false;
        for (Line line : recordLines) {
            int count = 0;
            boolean hasGenerator = false;
            for (LineRecord.Member member : record.members()) {
                if (member.behind() == behind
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
     *     line
     * @param open whether a network of the record's lines has an open end, so that a part between
     *     two loaded members can still load
     */
    private MemberState stateOf(
            ServerLevel level, LineRecord.Member member, @Nullable Line main, boolean open) {
        LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
        if (chunk == null) {
            return MemberState.AWAY;
        }
        AwayMember found = memberAt(chunk, member);
        if (found == null) {
            return MemberState.GONE;
        }
        if (!ticksBlockAt(level, chunk, member.pos())) {
            return MemberState.AWAY;
        }
        Line line = this.lineByMember.get(member.pos());
        if (line == null) {
            return isCutOff(found, member.pos()) ? MemberState.GONE : MemberState.AWAY;
        }
        if (line == main) {
            return MemberState.HERE;
        }
        return open ? MemberState.AWAY : MemberState.GONE;
    }

    /**
     * Returns true when no cable reaches a member that is on no line. The manager tells a machine
     * so when it has read each block around it. A finished generator is always on a line once the
     * manager has looked at it, and a block that loaded after the last membership pass is on none
     * yet.
     */
    private boolean isCutOff(AwayMember member, long pos) {
        return member instanceof MachineBlockEntity machine
                && machine.hasNoCable()
                && !this.manager.isQueued(pos);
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

    /**
     * Returns {@code member} when it stands in a chunk that is loaded, also in one with no tick.
     */
    private @Nullable AwayMember loadedMember(ServerLevel level, LineRecord.Member member) {
        LevelChunk chunk = PowerNetworkManager.chunkAt(level, member.pos());
        return chunk == null ? null : memberAt(chunk, member);
    }

    /** Asks what vanilla asks before it ticks the block entity at {@code pos} in its chunk. */
    private boolean ticksBlockAt(ServerLevel level, LevelChunk chunk, long pos) {
        long chunkPos = chunk.getPos().pack();
        return level.shouldTickBlocksAt(chunkPos)
                && level.getWorldBorder().isWithinBounds(this.cursor.set(pos))
                && chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)
                && level.areEntitiesLoaded(chunkPos);
    }

    /**
     * Returns true when a member that is here missed a tick before {@code comingTick}. The line ran
     * up to {@code fedTo}, so an older clock counts from there. A block with no clock is new on its
     * place and owes nothing, whatever stood there before.
     */
    private boolean owesTime(
            ServerLevel level, LineRecord.Member member, long fedTo, long comingTick) {
        AwayMember found = loadedMember(level, member);
        long clock = found.awayClock();
        return clock != AwayMember.NO_CLOCK && Math.max(clock, fedTo) < comingTick - 1;
    }

    /** GameTest seam ({@link PowerNetworkManager#forgetLinesForTests}). */
    void forgetRecordsForTests() {
        this.records.clear();
        this.recordByMember.clear();
        this.membersChanged = true;
    }

    /** GameTest seam ({@link PowerNetworkManager#setBackForTests}). */
    void setBackForTests(ServerLevel level, BlockPos member, long ticks) {
        LineRecord record = recordForTests(member);
        for (LineRecord.Member known : record.members()) {
            AwayMember found = loadedMember(level, known);
            if (found != null && found.awayClock() != AwayMember.NO_CLOCK) {
                found.skipAway(found.awayClock() - ticks);
                PowerNetworkManager.chunkAt(level, known.pos()).markUnsaved();
            }
        }
        record.setFedTo(record.fedTo() - ticks);
        this.manager.setDirty();
    }

    /** GameTest seam ({@link PowerNetworkManager#settleForTests}). */
    void settleForTests(ServerLevel level, BlockPos member, long upTo) {
        LineRecord record = recordForTests(member);
        Found found = find(level, record, upTo + 1);
        if (found.main() == null || found.state().membersChanged() || found.state().absent() > 0) {
            throw new IllegalStateException("The line of " + member + " is not whole: " + found);
        }
        if (prepareReplay(level, record) != AwayMember.Readiness.READY) {
            throw new IllegalStateException("A member of the line of " + member + " is not whole");
        }
        settle(level, record, found.main(), upTo, Long.MAX_VALUE);
        for (LineRecord.Member known : record.members()) {
            AwayMember held = loadedMember(level, known);
            if (held != null) {
                held.setHeldForTests(true);
            }
        }
    }

    /** GameTest seam ({@link PowerNetworkManager#addRestLoadForTests}). */
    void addRestLoadForTests(
            BlockPos generator, int drawFePerTick, int lossTenThousandths, boolean surplus) {
        LineRecord record = recordForTests(generator);
        BlockPos user = generator.east(TEST_LOAD_BLOCKS_AWAY + record.restLoads().size());
        LineRecord.Network added =
                new LineRecord.Network(
                        LongList.of(),
                        List.of(
                                new LineRecord.RestLoad(
                                        user.asLong(),
                                        drawFePerTick,
                                        lossTenThousandths,
                                        surplus)));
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

        // What startTick found for the present tick.
        private LineTurn turn = LineTurn.RUNS;

        /** The record whose members the line has, but for those that are behind or dropped. */
        private @Nullable LineRecord record;

        /** True when the record of a member got the verdict {@code DROP} for this tick. */
        private boolean dropped;

        /** True when each recorded member of the line was left behind by its own line. */
        private boolean runsAlone;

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

    /** What a line does in the present tick. */
    private enum LineTurn {
        RUNS,
        WAITS,
        /** It ran for this game time already. */
        RAN
    }

    /** A line that owes time, with the networks that its members are on. */
    private record OwingLine(LineRecord record, Line line) {}

    /**
     * How a line stands before a tick.
     *
     * @param main the line of the members that are here, or null
     * @param open whether a part between two members can still load
     */
    private record Found(@Nullable Line main, boolean open, LineWait.LineState state) {}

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
