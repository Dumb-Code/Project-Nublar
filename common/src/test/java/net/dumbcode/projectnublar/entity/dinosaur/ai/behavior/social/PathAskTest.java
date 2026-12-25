package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.PathAsk.State;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

class PathAskTest {
    @Test
    void aRefusedAskIsPending() {
        assertSame(State.PENDING, PathAsk.next(SearchResult.REFUSED, false, false));
        assertSame(State.PENDING, PathAsk.next(SearchResult.REFUSED, false, true));
    }

    @Test
    void aPathThatReachesIsTaken() {
        assertSame(State.TAKEN, PathAsk.next(SearchResult.PATH, true, true));
        assertSame(State.TAKEN, PathAsk.next(SearchResult.PATH, true, false));
        assertSame(State.FAILED, PathAsk.next(SearchResult.FAILED, false, false));
    }

    @Test
    void withMustReachAPathThatEndsBeforeTheGoalIsFailed() {
        assertSame(State.FAILED, PathAsk.next(SearchResult.PATH, false, true));
    }

    @Test
    void withoutMustReachAPathThatEndsBeforeTheGoalIsTaken() {
        assertSame(State.TAKEN, PathAsk.next(SearchResult.PATH, false, false));
    }

    @Test
    void aCancelledAskIsIdle() {
        LineOfSearches line = new LineOfSearches();
        PathAsk ask = new PathAsk();
        ask.settle(PathAsk.next(SearchResult.REFUSED, false, false), line);
        assertSame(State.PENDING, ask.state());
        ask.cancel();
        assertSame(State.IDLE, ask.state());
        assertEquals(1, line.withdrawn, "it leaves the line");
        ask.cancel();
        assertEquals(1, line.withdrawn, "only a pending ask has a place in a line");
        ask.settle(PathAsk.next(SearchResult.PATH, true, false), line);
        ask.cancel();
        assertEquals(1, line.withdrawn, "a taken path left the line already");
    }

    /** The land of the goal unloads before the next ask, so no search runs. */
    @Test
    void aPendingAskThatFailsLeavesTheLineWithItsGoal() {
        LineOfSearches line = new LineOfSearches();
        BlockPos goal = new BlockPos(4, 64, 9);
        PathAsk ask = new PathAsk();
        ask.settle(State.FAILED, line, goal);
        assertNull(line.withdrawnGoal, "it never waited");
        ask.settle(State.PENDING, line, goal);
        assertNull(line.withdrawnGoal, "it still waits");
        ask.settle(State.FAILED, line, goal);
        assertEquals(goal, line.withdrawnGoal);
        assertEquals(0, line.withdrawn, "it gave up the request of another asker too");
        assertSame(State.FAILED, ask.state());
    }

    /** At the end of a journey a mate can take the slot to which a member waits for a path. */
    @Test
    void anAskForASlotThatTheMemberGaveAwayLeavesTheLine() {
        LineOfSearches line = new LineOfSearches();
        PathAsk ask = new PathAsk();
        TravelFollow member = new TravelFollow(new FollowFormation.Headway(ask));
        member.noteRank(2, false, 100);
        ask.settle(State.PENDING, line);
        member.noteRank(2, true, 101);
        assertSame(State.PENDING, ask.state(), "it still goes to that slot");
        member.noteRank(5, true, 102);
        assertSame(State.IDLE, ask.state());
        assertEquals(1, line.withdrawn, "it leaves the line");

        ask.settle(State.PENDING, line);
        member.noteRank(4, false, 103);
        assertSame(State.PENDING, ask.state(), "on the way the goal is a place of the trail");
    }

    /** Counts the requests that are given up; it searches nothing. */
    private static final class LineOfSearches implements SearchControl {
        private int withdrawn;
        private @Nullable BlockPos withdrawnGoal;

        @Override
        public SearchResult lastResult() {
            return SearchResult.REFUSED;
        }

        @Override
        public void withdrawRequest() {
            this.withdrawn++;
        }

        @Override
        public void withdrawRequestTo(BlockPos goal) {
            this.withdrawnGoal = goal;
        }

        @Override
        public void setJourneyLimits(
                BlockPos goal, double jumpRiseBlocks, double stepRiseBlocks, boolean swimAllowed) {
            throw new AssertionError("an ask sets no limits");
        }

        @Override
        public void clearJourneyLimits() {
            throw new AssertionError("an ask sets no limits");
        }

        @Override
        public double jumpRiseBlocks() {
            return 0;
        }

        @Override
        public @Nullable Path searchAvoiding(BlockPos target, BlockPos blocked) {
            return null;
        }

        @Override
        public boolean requestReplacement() {
            throw new UnsupportedOperationException();
        }

        @Override
        public RouteReport inspect(BlockPos target) {
            throw new UnsupportedOperationException();
        }

        @Override
        public @Nullable BlockPos lastCutCorner() {
            throw new UnsupportedOperationException();
        }

        @Override
        public int ticksSinceCutCorner() {
            throw new UnsupportedOperationException();
        }
    }
}
