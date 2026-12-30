package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Closure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class OrderProgressTest {
    private static final BlockPos GOAL = new BlockPos(20, 64, 0);
    private static final BlockPos A = new BlockPos(0, 64, 0);
    private static final BlockPos B = new BlockPos(1, 64, 0);
    private static final BlockPos C = new BlockPos(1, 64, 1);
    private static final BlockPos D = new BlockPos(1, 64, 2);
    private static final BlockPos E = new BlockPos(2, 64, 1);
    private static final AABB SPACE = new AABB(0, 64, 0, 3, 66, 3);
    private static final int SOUTH = 0;
    private static final int WEST = 2;

    /** An order that began at tick 0, with 20 blocks to go. */
    private static OrderProgress order() {
        OrderProgress order = new OrderProgress();
        order.begin("target", "food", GOAL, 0);
        order.noteWayLeft(20, 0, 0);
        return order;
    }

    private static Path path(BlockPos... places) {
        List<Node> nodes = new ArrayList<>();
        for (BlockPos place : places) {
            nodes.add(new Node(place.getX(), place.getY(), place.getZ()));
        }
        return new Path(nodes, places[places.length - 1], true);
    }

    private static Closure corner() {
        return new Closure(A, SOUTH, B, C, SPACE);
    }

    /** Returns the first tick in which an order is overdue, when no more happens to it. */
    private static int overdueFrom(OrderProgress order, int now) {
        int tick = now;
        while (!order.isOverdue(tick)) {
            tick++;
        }
        return tick;
    }

    @Test
    void threeTriesAndThenNoWay() {
        OrderProgress order = order();
        int now = 0;
        for (int left = 3; left > 0; left--) {
            assertEquals(left, order.triesLeft());
            // Each try has a time of its own.
            assertEquals(now + 100, overdueFrom(order, now));
            now += 100;
            assertTrue(order.useTry(now));
        }
        assertFalse(order.useTry(now + 100));

        order.end(Answer.NO_WAY);
        assertEquals(Answer.NO_WAY, order.answer());
        assertEquals("food", order.kind());
        assertFalse(order.isOverdue(now + 1000));
    }

    @Test
    void aBlockNearerGivesTheTriesBack() {
        OrderProgress order = order();
        order.useTry(1);
        order.useTry(2);
        order.noteWayLeft(19.1, 0.9, 3);
        assertEquals(1, order.triesLeft());
        order.noteWayLeft(19, 0.1, 4);
        assertEquals(3, order.triesLeft());
        assertEquals(104, overdueFrom(order, 4));
    }

    @Test
    void tenStepsOfATenthOfABlockDoToo() {
        OrderProgress order = order();
        order.useTry(0);
        for (int tick = 1; tick <= 10; tick++) {
            assertEquals(2, order.triesLeft());
            order.noteWayLeft(20 - 0.1 * tick, 0.1, tick);
        }
        assertEquals(3, order.triesLeft());

        // The mark is that award: what was seen on the way to it earns nothing again.
        order.useTry(11);
        order.noteWayLeft(20, -1, 12);
        order.noteWayLeft(19, 1, 13);
        assertEquals(2, order.triesLeft());
    }

    @Test
    void aNewPathAloneGivesNothing() {
        OrderProgress order = order();
        order.useTry(1);
        // Longer, and then walked down again to where the animal was.
        order.noteWayLeft(30, 0, 2);
        for (int tick = 3; tick <= 12; tick++) {
            order.noteWayLeft(32 - tick, 1, tick);
        }
        assertEquals(2, order.triesLeft());
        assertTrue(order.isOverdue(101));
    }

    @Test
    void aShorterPathWithNoMoveGivesNothing() {
        OrderProgress order = order();
        order.useTry(1);
        order.noteWayLeft(8, 0, 2);
        order.noteWayLeft(8, -3, 3);
        assertEquals(2, order.triesLeft());
        assertTrue(order.isOverdue(101));
    }

    @Test
    void aPushTowardTheGoalGivesNothing() {
        OrderProgress order = order();
        order.useTry(1);
        for (int tick = 2; tick < 12; tick++) {
            order.noteWayLeft(20 - tick, 0.05, tick);
        }
        assertEquals(2, order.triesLeft());
        assertTrue(order.isOverdue(101));
    }

    @Test
    void repeatedCheckedTurnsWithNoAwardUseATry() {
        OrderProgress order = order();
        assertTrue(order.grantTime(50, 1));
        assertFalse(order.grantTime(50, 60));
        assertTrue(order.useTry(60));
        assertFalse(order.grantTime(50, 61));

        order.noteWayLeft(19, 1, 62);
        assertTrue(order.grantTime(50, 63));
    }

    @Test
    void aMoveOperationGetsOnlyItsGrantedTime() {
        OrderProgress backsOut = order();
        backsOut.grantTime(50, 0);
        int tick = 1;
        while (!backsOut.isOverdue(tick)) {
            backsOut.noteWayLeft(25, -0.1, tick);
            tick++;
        }
        assertEquals(150, tick);

        // One that stands does not use its time, and gets none.
        OrderProgress stands = order();
        stands.grantTime(50, 0);
        tick = 1;
        while (!stands.isOverdue(tick)) {
            stands.noteWayLeft(20, 0, tick);
            tick++;
        }
        assertEquals(100, tick);
    }

    @Test
    void anAwardInsideAWayBackStartsNoSecondOne() {
        OrderProgress order = order();
        assertTrue(order.beginBackOut(B));
        order.noteWayLeft(19, 1, 1);
        assertFalse(order.beginBackOut(B));
        assertTrue(order.beginBackOut(D));
    }

    /** The animal is still on its way back for the last order. */
    @Test
    void anOrderThatBeginsOnAWayBackHasUsedItsOwn() {
        OrderProgress order = order();
        assertTrue(order.beginBackOut(B));
        order.begin("next target", null, GOAL.east(9), 5);
        order.noteWentBack();
        assertFalse(order.beginBackOut(D));
        order.noteWayLeft(20, 0, 5);
        order.noteWayLeft(19, 1, 6);
        assertTrue(order.beginBackOut(D), "the next stretch has its own");
    }

    @Test
    void oneWayBackPerAward() {
        OrderProgress order = order();
        assertTrue(order.beginBackOut(B));
        assertFalse(order.beginBackOut(B));
        assertFalse(order.beginBackOut(D));
        order.noteWayLeft(19, 1, 1);
        assertTrue(order.beginBackOut(D));
    }

    /** A free run straight back is the one way back of its award, as a way out is. */
    @Test
    void aBodyThatWentBackGoesBackNoMoreUntilTheNextAward() {
        OrderProgress order = order();
        assertTrue(order.beginBackOut(B));
        assertFalse(order.hasGoneBack(), "the body has not moved yet");
        order.noteWayLeft(19, 1, 1);

        order.noteWentBack();
        assertTrue(order.hasGoneBack());
        assertFalse(order.beginBackOut(D));
        order.noteWayLeft(18, 1, 2);
        assertFalse(order.hasGoneBack());
        assertTrue(order.beginBackOut(D));
    }

    /** It comes in again from elsewhere, so it may try all poses at its food once more. */
    @Test
    void aWayOutGivesTheWholeTimeAtTheFoodAgain() {
        OrderProgress order = order();
        int tick = 1;
        while (order.pauseAtRing(tick)) {
            tick++;
        }
        assertTrue(order.beginBackOut(B));
        int second = 0;
        while (order.pauseAtRing(tick)) {
            tick++;
            second++;
        }
        assertEquals(500, second);
        assertFalse(order.beginBackOut(D));
        assertFalse(order.pauseAtRing(tick), "once per award");
    }

    /** Another animal held it on its way back from there: no block closes that way. */
    @Test
    void aWayThatIsOpenedAgainIsNotClosed() {
        OrderProgress order = order();
        order.close(corner());
        assertTrue(order.isClosed(A, SOUTH, B, C));
        order.open(corner());
        assertFalse(order.isClosed(A, SOUTH, B, C));
    }

    @Test
    void theSameGoalAgainGoesOn() {
        OrderProgress order = order();
        int number = order.order();
        order.close(corner());
        order.useTry(10);
        order.begin("new target", "food", GOAL.east(), 40);
        assertEquals("new target", order.owner());
        assertEquals(2, order.triesLeft());
        assertTrue(order.isClosed(A, SOUTH, B, C));
        assertEquals(number, order.order());
        assertEquals(110, overdueFrom(order, 40));

        // Also after the walk was broken off. The time between does not count.
        order.end(Answer.NONE);
        order.begin("third target", "food", GOAL, 1040);
        assertEquals(2, order.triesLeft());
        assertTrue(order.isClosed(A, SOUTH, B, C));
        assertEquals(1110, overdueFrom(order, 1040));

        // Another goal starts new, and so does the same one after a refusal.
        order.begin("fourth target", "food", GOAL.east(2), 1041);
        assertEquals(3, order.triesLeft());
        assertFalse(order.isClosed(A, SOUTH, B, C));
        order.useTry(1042);
        order.end(Answer.NO_WAY);
        order.begin("fifth target", "food", GOAL.east(2), 1043);
        assertEquals(3, order.triesLeft());
        assertEquals(number + 2, order.order());
    }

    @Test
    void aPausedClockDoesNotRun() {
        OrderProgress order = order();
        for (int tick = 1; tick <= 500; tick++) {
            order.pause(tick);
            // A second reason in the same tick counts once.
            order.pause(tick);
            order.noteWayLeft(20, 0, tick);
            assertEquals(Answer.WAITING, order.answer());
            assertFalse(order.isOverdue(tick));
        }
        assertEquals(600, overdueFrom(order, 500));
        order.noteWayLeft(20, 0, 501);
        assertEquals(Answer.WALKING, order.answer());
        assertEquals(3, order.triesLeft());
    }

    @Test
    void aClosureStaysWhenFiftyMoreAreAdded() {
        OrderProgress order = order();
        order.close(corner());
        for (int i = 0; i < 50; i++) {
            BlockPos place = new BlockPos(100 + i, 64, 0);
            order.close(new Closure(place, SOUTH, place.east(), place.east(2), SPACE));
        }
        assertTrue(order.isClosed(A, SOUTH, B, C));
        assertTrue(order.hasClosureAt(B));
        // The corner itself is open from another side and to another side.
        assertFalse(order.isClosed(D, WEST, B, C));
        assertFalse(order.isClosed(A, SOUTH, B, D));
    }

    @Test
    void aChangedBlockInItsSpaceOpensIt() {
        OrderProgress order = order();
        order.useTry(1);
        order.close(corner());
        order.noteChange(new BlockPos(2, 65, 2));
        assertFalse(order.isClosed(A, SOUTH, B, C));
        assertEquals(2, order.triesLeft());
    }

    @Test
    void oneOutsideItDoesNot() {
        OrderProgress order = order();
        order.close(corner());
        order.noteChange(new BlockPos(3, 65, 2));
        order.noteChange(new BlockPos(2, 66, 2));
        order.noteChange(new BlockPos(-1, 64, 0));
        assertTrue(order.isClosed(A, SOUTH, B, C));
    }

    @Test
    void aPathWithAClosedTripleIsNotAllowed() {
        OrderProgress order = order();
        order.noteHeading(WEST);
        Path path = path(D, A, B, C, E);
        assertTrue(order.allows(path, 0));
        order.close(corner());
        assertFalse(order.allows(path, 0));
        // Its approach counts: from the place behind the corner the way still came through it.
        assertFalse(order.allows(path, 3));
        assertTrue(order.allows(path, 4));
        assertTrue(order.allows(path(D, B, C, E), 0));
        assertTrue(order.allows(path(A, B, E, C), 0));
    }

    @Test
    void theFirstStepAndTheLastStepCanBeClosed() {
        OrderProgress order = order();
        order.close(new Closure(null, WEST, B, C, SPACE));
        Path path = path(B, C, D);
        order.noteHeading(WEST);
        assertFalse(order.allows(path, 0));
        assertFalse(order.allows(path, 1));
        order.noteHeading(SOUTH);
        assertTrue(order.allows(path, 0));

        order.close(new Closure(C, -1, D, null, SPACE));
        assertFalse(order.allows(path, 0));
        assertTrue(order.allows(path(B, E, D), 0));
        // The goal of that way is a place on the way here.
        assertTrue(order.allows(path(B, C, D, E), 0));
    }

    @Test
    void aBodyThatFailedAtACornerFindsItClosedFromThereToo() {
        OrderProgress order = order();
        order.close(new Closure(A, WEST, B, C, SPACE));
        assertTrue(order.isClosed(null, WEST, B, C));
        assertFalse(order.isClosed(null, SOUTH, B, C));
    }

    @Test
    void aHeadingIsOneOfEight() {
        for (int heading = 0; heading < 8; heading++) {
            double yaw = heading * Math.PI / 4;
            assertEquals(heading, OrderProgress.headingOf(yaw + 0.3));
            assertEquals(heading, OrderProgress.headingOf(yaw - 0.3 - 4 * Math.PI));
        }
    }

    @Test
    void aCompleteSecondPathIsEligible() {
        OrderProgress order = order();
        assertTrue(order.mayWalk(true, 0));
        assertTrue(order.useTry(1));
        assertTrue(order.mayWalk(true, 0));
        // Also behind one that ended short.
        assertTrue(order.mayWalk(false, 5));
        assertTrue(order.mayWalk(true, 0));
    }

    @Test
    void aPartialPathThatEndsNoNearerUsesATry() {
        OrderProgress order = order();
        assertTrue(order.mayWalk(false, 9));
        assertFalse(order.mayWalk(false, 9));
        assertFalse(order.mayWalk(false, 8.5));
        assertTrue(order.mayWalk(false, 8));
        // The last end that it walked to counts, and not that of a path that it refused.
        assertFalse(order.mayWalk(false, 7.5));
        assertFalse(order.mayWalk(false, 7.1));
        assertTrue(order.mayWalk(false, 7));

        order.begin("target", "food", GOAL.offset(50, 0, 0), 1);
        assertTrue(order.mayWalk(false, 40), "another goal");
    }

    @Test
    void aFailedWayMakesTheNextTryDueAtOnce() {
        OrderProgress order = order();
        order.grantTime(50, 1);
        assertFalse(order.isOverdue(2));
        order.wayFailed(2);
        assertTrue(order.isOverdue(2));
        order.useTry(2);
        assertFalse(order.isOverdue(3));
    }

    @Test
    void theTriesAreUsedUpUntilTheOrderGetsOn() {
        OrderProgress order = order();
        for (int now = 1; now <= 3; now++) {
            order.useTry(now);
        }
        assertFalse(order.areTriesUsedUp());
        assertFalse(order.useTry(4));
        assertTrue(order.areTriesUsedUp());
        order.noteWayLeft(19, 1, 5);
        assertFalse(order.areTriesUsedUp());
    }

    /** The clock stands for 500 ticks at the food, and after an award for as many again. */
    @Test
    void theWaitAtTheFoodHasABudgetForEachAward() {
        OrderProgress order = order();
        int tick = 1;
        while (order.pauseAtRing(tick)) {
            assertFalse(order.isOverdue(tick), "tick " + tick);
            tick++;
        }
        assertEquals(501, tick);
        assertEquals(600, overdueFrom(order, tick));

        order.noteWayLeft(19, 1, tick);
        assertTrue(order.pauseAtRing(tick));
    }

    @Test
    void aRingThatFailedIsNotTriedAgainFromItsPlace() {
        OrderProgress order = order();
        Vec3 place = new Vec3(3, 0, 3);
        assertTrue(order.mayTryRing(place));
        order.ringFailed(place);
        assertFalse(order.mayTryRing(place.add(0.9, 0, 0)));
        assertTrue(order.mayTryRing(place.add(1.1, 0, 0)));
        // A failure beside it does not move the place on.
        order.ringFailed(place.add(0.9, 0, 0));
        assertTrue(order.mayTryRing(place.add(1.1, 0, 0)));

        order.noteChange(new BlockPos(40, 0, 40));
        assertTrue(order.mayTryRing(place), "a block changed");
        order.ringFailed(place);
        order.begin("other", null, new BlockPos(90, 0, 90), 5);
        assertTrue(order.mayTryRing(place), "another order");
    }

    /** With no try left an animal that ducks sets off on its low way, and not at once. */
    @Test
    void theLastSearchHasTheTimeOfATry() {
        OrderProgress order = order();
        for (int now = 100; now <= 300; now += 100) {
            assertTrue(order.useTry(now));
        }
        assertFalse(order.useTry(400));
        assertFalse(order.isOverdue(401));
        assertEquals(500, overdueFrom(order, 401));
    }

    /** A curve of 700 ticks. Something is in the way for a tick, and later for 25 ticks. */
    @Test
    void aTickOfStandingInAGrantedTurnUsesNoTry() {
        OrderProgress order = order();
        assertTrue(order.isOverdue(100));
        assertTrue(order.grantTime(700, 100));
        for (int tick = 101; tick <= 600; tick++) {
            order.noteWayLeft(20, tick == 101 || tick == 150 || tick == 300 ? 0 : 0.1, tick);
            assertFalse(order.isOverdue(tick), "tick " + tick);
        }
        int tick = 601;
        while (!order.isOverdue(tick) && tick < 700) {
            order.noteWayLeft(20, 0, tick);
            tick++;
        }
        assertTrue(tick < 625, "it stands until tick " + tick);
    }

    /** 20 blocks to go at the last award, and a detour of 60: 40 more, at 2 ticks for a block. */
    @Test
    void aLongerNewPathGetsItsExtraWayAsTimeOnce() {
        OrderProgress order = order();
        order.grantDetour(60, 2, 0);
        for (int tick = 1; tick <= 80; tick++) {
            order.noteWayLeft(60 - 0.5 * tick, 0.5, tick);
        }
        assertEquals(180, overdueFrom(order, 80));

        // One that is as long gives nothing more, and one of 65 blocks gives the time of 5.
        order.grantDetour(60, 2, 81);
        assertEquals(180, overdueFrom(order, 81));
        order.grantDetour(65, 2, 81);
        for (int tick = 81; tick <= 95; tick++) {
            order.noteWayLeft(65, 0.5, tick);
        }
        assertEquals(190, overdueFrom(order, 95));
    }

    /** 10 of its 80 ticks are used when a corner fails: the next path gets the other 70. */
    @Test
    void aDetourThatFailsLeavesItsTimeToTheNextOne() {
        OrderProgress order = order();
        order.grantDetour(60, 2, 0);
        for (int tick = 1; tick <= 10; tick++) {
            order.noteWayLeft(60, 0.5, tick);
        }
        order.wayFailed(10);
        assertTrue(order.useTry(10));
        order.grantDetour(60, 2, 10);
        for (int tick = 11; tick <= 100; tick++) {
            order.noteWayLeft(60, 0.5, tick);
        }
        assertEquals(180, overdueFrom(order, 100));
    }

    /** A turn at the start of the detour does not cost it its time. */
    @Test
    void aGrantedTurnLeavesTheTimeOfADetour() {
        OrderProgress order = order();
        assertTrue(order.grantTime(10, 0));
        order.grantDetour(30, 2, 0);
        for (int tick = 1; tick <= 40; tick++) {
            order.noteWayLeft(30, 0.5, tick);
        }
        assertEquals(130, overdueFrom(order, 40));
    }
}
