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

    @Test
    void oneWayBackPerAward() {
        OrderProgress order = order();
        assertTrue(order.beginBackOut(B));
        assertFalse(order.beginBackOut(B));
        assertFalse(order.beginBackOut(D));
        order.noteWayLeft(19, 1, 1);
        assertTrue(order.beginBackOut(D));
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
}
