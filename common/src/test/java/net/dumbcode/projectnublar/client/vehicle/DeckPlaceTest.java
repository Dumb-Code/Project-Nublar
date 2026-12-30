package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/**
 * Where somebody on a truck's deck is drawn for others. The truck of these tests drives to +x at 20
 * blocks per second, one block per tick. The game has his real place 9 ticks behind it, as the
 * driver sees him.
 */
class DeckPlaceTest {
    private static final double EXACT = 1.0E-9;
    private static final double SPEED = 1.0;
    private static final double LATE_TICKS = 9.0;
    private static final double DECK = 1.94;

    /** Between two frames the picture may move by the way of the truck and this much more. */
    private static final double SMOOTH = 0.5;

    private static final double FRAMES = 4.0;

    private final DeckPlace place = new DeckPlace();

    /** The ticks that have gone by; the truck is at this x at the end of the last one. */
    private int now;

    /** His place on the truck, in blocks ahead of the truck's own place. */
    private double ahead = -5.0;

    private Vec3 drawn = Vec3.ZERO;
    private double largestStep;

    @Test
    void whoStandsOnTheDeckIsDrawnOnItInEachFrame() {
        place.tell(7, true, -5.0, 0.8, DECK);
        ride(25);
        for (float partial = 0.0F; partial <= 1.0F; partial += 0.25F) {
            Vec3 seen = seen(partial);
            Vec3 expected = new Vec3((now - 1 + partial) * SPEED - 5.0, DECK, 0.8);
            assertEquals(0.0, seen.distanceTo(expected), EXACT, "at " + partial);
        }
    }

    @Test
    void steppingOnADrivingTruckIsASmoothWayToTheDeck() {
        place.tell(7, true, -5.0, 0.0, DECK);
        drawn = late();
        ride(20);
        assertTrue(largestStep < (SPEED + 3.0) / FRAMES, "a step of " + largestStep);
        assertEquals(now * SPEED - 5.0, drawn.x, 0.05, "the end of the way");
    }

    @Test
    void whoWalksOffGoesSmoothlyAndStraightBackToHisRealPlace() {
        place.tell(7, true, -5.0, 0.0, DECK);
        ride(20);
        double left = drawn.x;
        Vec3 fell = new Vec3(late().x + 3.0, 0.0, 2.0);
        place.tell(7, false, 0.0, 0.0, 0.0);
        largestStep = 0.0;
        double before = left;
        int ticks = 0;
        while (place.leave(fell)) {
            ticks++;
            assertTrue(ticks < 20, "he never comes to his place");
            look();
            assertTrue(drawn.x <= before + EXACT, "he goes ahead to " + drawn.x);
            before = drawn.x;
        }
        assertTrue(ticks >= 6, "that took only " + ticks + " ticks");
        assertTrue(largestStep < 2.0 / FRAMES + SMOOTH, "a step of " + largestStep);
        assertEquals(0.0, drawn.distanceTo(fell), 0.3, "the last picture");
    }

    /** A jump over the tail edge can tell "on", "off" and "on" again within some ticks. */
    @Test
    void onAndOffInTurnsNeverSnaps() {
        ahead = -9.0;
        place.tell(7, true, -9.0, 0.0, DECK);
        ride(20);
        largestStep = 0.0;
        for (int round = 0; round < 4; round++) {
            place.tell(7, false, 0.0, 0.0, 0.0);
            for (int tick = 0; tick < 3; tick++) {
                now++;
                assertTrue(place.leave(late()), "he has arrived already");
                look();
            }
            place.tell(7, true, -9.0, 0.0, DECK);
            ride(3);
        }
        assertTrue(largestStep < (SPEED + 3.0) / FRAMES, "a step of " + largestStep);
    }

    @Test
    void aStepOnTheDeckIsDrawnOverSomeTicks() {
        place.tell(7, true, -5.0, 0.0, DECK);
        ride(20);
        place.tell(7, true, -4.0, 0.0, DECK);
        ride(1);
        double first = drawn.x - now * SPEED;
        assertTrue(first > -5.0 && first < -4.2, "after one tick he is at " + first);
        ride(8);
        assertEquals(-4.0, drawn.x - now * SPEED, 0.01);
    }

    @Test
    void aWordOfTwoSecondsAgoCountsNoMore() {
        place.tell(7, true, -5.0, 0.0, DECK);
        ride(39);
        assertTrue(place.rides());
        ride(1);
        assertFalse(place.rides(), "his client has said nothing for 40 ticks");
        place.tell(7, true, -5.0, 0.0, DECK);
        assertTrue(place.rides());
    }

    /**
     * He walks from truck 7 onto truck 8, and the server sends the two words in the wrong order.
     */
    @Test
    void thatHeHasLeftTheOldTruckDoesNotTakeHimOffTheNewOne() {
        place.tell(7, true, -5.0, 0.0, DECK);
        ride(5);
        place.tell(8, true, -4.0, 0.0, DECK);
        place.tell(7, false, 0.0, 0.0, 0.0);
        assertTrue(place.rides(), "he is off the new truck");
        assertEquals(8, place.vehicleId());
        ride(39);
        assertTrue(place.rides());
        ride(1);
        assertFalse(place.rides(), "his client has said nothing for 40 ticks");
    }

    @Test
    void inTheRightOrderHeChangesTheTruckTooAndThenLeavesIt() {
        place.tell(7, true, -5.0, 0.0, DECK);
        place.tell(7, false, 0.0, 0.0, 0.0);
        assertFalse(place.rides());
        place.tell(8, true, -4.0, 0.0, DECK);
        assertTrue(place.rides());
        place.tell(8, false, 0.0, 0.0, 0.0);
        assertFalse(place.rides(), "he stays on the truck that he has left");
    }

    @Test
    void aTeleportIsNoFlightThroughTheAir() {
        place.tell(7, true, -5.0, 0.0, DECK);
        ride(10);
        place.tell(7, false, 0.0, 0.0, 0.0);
        assertFalse(place.leave(new Vec3(500.0, 80.0, 0.0)), "he flies there");
    }

    @Test
    void whoStandsOnTheDeckHasStillLegsAndWhoWalksOnItDoesNot() {
        place.tell(7, true, -8.0, 0.0, DECK);
        ride(20);
        assertEquals(0.0F, place.legSpeed(1.0F), 0.001F);
        double forward = -8.0;
        for (int tick = 0; tick < 10; tick++) {
            forward += 0.2;
            place.tell(7, true, forward, 0.0, DECK);
            ride(1);
        }
        // Vanilla: 4 times the way of a tick, 0.8 for 0.2 blocks.
        assertEquals(0.8F, place.legSpeed(1.0F), 0.05F);
        assertTrue(place.legSwing(1.0F) > place.legSwing(0.0F), "the legs do not swing");
    }

    /** The clips of a dinosaur take their pace from these steps, and the truck's way is in none. */
    @Test
    void onlyHisOwnStepsOnTheTruckCount() {
        place.tell(7, true, -8.0, 0.5, DECK);
        ride(20);
        assertEquals(0.0, place.stepAhead(), EXACT);
        assertEquals(0.0, place.stepLeft(), EXACT);
        double forward = -8.0;
        double left = 0.5;
        for (int tick = 0; tick < 10; tick++) {
            forward += 0.1;
            left -= 0.05;
            place.tell(7, true, forward, left, DECK);
            ride(1);
        }
        assertEquals(0.1, place.stepAhead(), 0.001);
        assertEquals(-0.05, place.stepLeft(), 0.001);
    }

    /** On the way down his body goes on from the yaw with which it was drawn. */
    /** The game drew him with the rounded yaw of a packet, and the word has the exact one. */
    @Test
    void theFirstWordTurnsNobodyByTheStepOfAPacket() {
        place.tell(7, true, -8.0, 0.0, DECK);
        place.tellYaw(37.9F);
        place.startBody(36.5625F);
        for (int tick = 0; tick < 5; tick++) {
            place.turnWith(0.0F);
            assertEquals(36.5625F, place.bodyYaw(), 0.001F, "tick " + tick);
            ride(1);
        }
    }

    @Test
    void whoLeavesTurnsSmoothlyToHisRealYaw() {
        place.tell(7, true, -8.0, 0.0, DECK);
        place.tellYaw(-30.0F);
        place.startBody(140.0F);
        place.turnWith(170.0F);
        ride(1);
        assertEquals(140.0F, place.bodyYaw(), 0.001F, "on the truck");
        float real = 130.0F;
        float before = place.bodyYaw();
        while (place.leave(late())) {
            place.turnBack(real);
            assertEquals(before, place.oldBodyYaw(), "the yaw before");
            assertTrue(place.bodyYaw() < before && place.bodyYaw() >= real, "no way back");
            assertTrue(before - place.bodyYaw() < 4.0F, "it jumps to " + place.bodyYaw());
            before = place.bodyYaw();
        }
        assertEquals(real, before, 0.1F);
    }

    /** Whoever has just got on takes no part in the turns before. */
    @Test
    void theTurnOfTheTruckCountsFromTheSecondTickOnIt() {
        place.tell(7, true, -8.0, 0.0, DECK);
        assertEquals(0.0F, place.turnWith(170.0F));
        ride(1);
        assertEquals(3.0F, place.turnWith(173.0F));
        ride(1);
        assertEquals(10.0F, place.turnWith(-177.0F));
        ride(1);
        assertEquals(0.0F, place.turnWith(-177.0F), "a truck that stands");
        place.tell(8, true, -8.0, 0.0, DECK);
        assertEquals(0.0F, place.turnWith(20.0F), "another truck");
    }

    @Test
    void theLegsOfACalfSwingThreeTimesAsFar() {
        DeckPlace calf = new DeckPlace();
        place.startLegs(0.0F, 0.0F, 1.0F);
        calf.startLegs(0.0F, 0.0F, 3.0F);
        for (int tick = 0; tick < 5; tick++) {
            place.tell(7, true, -8.0 + 0.1 * tick, 0.0, DECK);
            calf.tell(7, true, -8.0 + 0.1 * tick, 0.0, DECK);
            calf.ride(late(), this, DeckPlaceTest::onTheTruck);
            ride(1);
        }
        assertTrue(place.legSwing(0.5F) > 0.0F, "the legs do not swing");
        assertEquals(3.0F * place.legSwing(0.5F), calf.legSwing(0.5F), 0.001F);
    }

    private void ride(int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            Vec3 before = late();
            now++;
            place.ride(before, this, DeckPlaceTest::onTheTruck);
            look();
        }
    }

    /** Draws the frames of one tick and notes the largest step between two. */
    private void look() {
        for (int frame = 1; frame <= FRAMES; frame++) {
            Vec3 next = seen((float) (frame / FRAMES));
            if (!drawn.equals(Vec3.ZERO)) {
                largestStep = Math.max(largestStep, next.distanceTo(drawn));
            }
            drawn = next;
        }
    }

    private Vec3 seen(float partialTick) {
        Vector3d at = place.at(partialTick, this, DeckPlaceTest::onTheTruck, new Vector3d());
        return new Vec3(at.x, at.y, at.z);
    }

    private void onTheTruck(
            double forward, double left, double up, float partialTick, Vector3d out) {
        out.set((now - 1 + partialTick) * SPEED + forward, up, left);
    }

    /** Where the game has him. */
    private Vec3 late() {
        return new Vec3((now - LATE_TICKS) * SPEED + ahead, DECK, 0.0);
    }
}
