package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HoldRing.Held;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Tests of {@link HoldRing}: who is in a ring, which one goes, and what is free for the animals of
 * one.
 */
class HoldRingTest {
    private static final DinoGroup WEST = new DinoGroup(20);
    private static final DinoGroup EAST = new DinoGroup(20);

    /**
     * Four Triceratops of two herds that stood like this for 1,700 ticks at a gap in a fence (the
     * GameTest log of 2026-12-24). The first two want to go east, the others west.
     */
    private static final List<Body> LOGGED =
            List.of(
                    triceratops(1, WEST, 71.8, 49.5, -84),
                    triceratops(2, WEST, 72.9, 55.4, -150),
                    triceratops(3, EAST, 71.2, 53.2, -150),
                    triceratops(4, EAST, 75.7, 52.5, 120));

    @Test
    void holdersThatLeadBackAreARing() {
        assertEquals(List.of(1, 2, 3), ring(held(1, 2), held(2, 3), held(3, 1)));
        assertEquals(List.of(1, 2), ring(held(1, 2), held(2, 1)), "two that hold each other");
    }

    @Test
    void anAnimalBehindARingIsNotInIt() {
        assertEquals(List.of(2, 3), ring(held(1, 2), held(2, 3), held(3, 2)));
    }

    @Test
    void aQueueIsNoRing() {
        // The first one waits for its turn, so nobody holds it.
        Held first = new Held(id(3), 3, null, true, false, false, 0);
        assertEquals(List.of(), ring(held(1, 2), held(2, 3), first));
        assertEquals(List.of(), ring(held(1, 2)), "the holder is not loaded");
    }

    @Test
    void aRingHasAtMostEightAnimals() {
        assertEquals(8, ring(circleOf(8)).size());
        assertEquals(List.of(), ring(circleOf(9)));
    }

    @Test
    void anAnimalThatHasMovedOpensTheRing() {
        Held moved = new Held(id(2), 2, id(1), false, false, false, 0);
        assertEquals(List.of(), ring(held(1, 2), moved));
    }

    @Test
    void anAnimalThatHopsOnTheSpotHasNotMoved() {
        Vec3 place = new Vec3(71.8, 64, 49.5);
        assertFalse(HoldRing.hasMoved(place, place.add(0.3, 1.25, 0.3)));
        assertFalse(HoldRing.hasMoved(place, place.add(0, -3, 0)), "it fell straight down");
        assertTrue(HoldRing.hasMoved(place, place.add(0.4, 0, 0.4)));
    }

    @Test
    void whileOneWalksBackNoOtherOneGoes() {
        // It has made its try, and in the first ticks it has not come half a block far yet.
        Held walksBack = new Held(id(2), 2, id(3), true, true, false, 1);
        assertEquals(List.of(), ring(held(3, 2), walksBack));
        Held stands = new Held(id(2), 2, id(3), true, false, false, 1);
        assertEquals(List.of(3, 2), ring(held(3, 2), stands), "after its walk");
    }

    @Test
    void theOneWithTheFewestTriesGoesAndThenTheLowestId() {
        assertEquals(2, whoGoes(tried(4, 1, false), tried(2, 1, false), tried(3, 1, false)));
        assertEquals(4, whoGoes(tried(4, 0, false), tried(2, 1, false), tried(3, 1, false)));
        assertNull(HoldRing.whoGoesBack(List.of()));
    }

    @Test
    void anAnimalOnALeadIsNeverTheOneToGo() {
        assertEquals(3, whoGoes(tried(2, 0, true), tried(3, 5, false)));
        assertNull(HoldRing.whoGoesBack(List.of(tried(2, 0, true), tried(3, 0, true))));
    }

    @Test
    void eachAnimalOfTheLoggedRingIsHeldAheadAndMayGoStraightBack() {
        LevelBodies bodies = snapshot(LOGGED);
        for (Body body : LOGGED) {
            Body self = bodies.bodyOf(body.id());
            Vec3 facing = Vec3.directionFromRotation(0, self.yaw());
            assertNotNull(
                    bodies.blockerAt(self, facing.x, facing.z, HerdMoveControl.GUARD_AHEAD, false),
                    () -> "ahead of " + self.entityId());
            assertTrue(ReverseMove.mayGoBack(bodies, self), () -> "behind " + self.entityId());
        }
    }

    @Test
    void anAnimalWithATrunkRightBehindItMayNotGoBack() {
        // The trunk of a Triceratops reaches 1.35 back and 2.0 ahead: the gap here is 1.05.
        Body walker = triceratops(1, WEST, 10, 10, 0);
        Body behind = triceratops(2, EAST, 10, 5.6, 0);
        LevelBodies near = snapshot(List.of(walker, behind));
        assertFalse(ReverseMove.mayGoBack(near, near.bodyOf(walker.id())));
        Body farBehind = triceratops(2, EAST, 10, 4, 0);
        LevelBodies far = snapshot(List.of(walker, farBehind));
        assertTrue(ReverseMove.mayGoBack(far, far.bodyOf(walker.id())));
    }

    /** The entity ids of the ring that the first animal finds. */
    private static List<Integer> ring(Held... animals) {
        Map<UUID, Held> byId = new HashMap<>();
        for (Held animal : animals) {
            byId.put(animal.id(), animal);
        }
        return HoldRing.ringFrom(animals[0], byId::get).stream().map(Held::entityId).toList();
    }

    private static int whoGoes(Held... ring) {
        return HoldRing.whoGoesBack(List.of(ring)).entityId();
    }

    /** An animal that has not moved and that another one holds. */
    private static Held held(int entityId, int holder) {
        return new Held(id(entityId), entityId, id(holder), true, false, false, 0);
    }

    private static Held tried(int entityId, int tries, boolean isOnLead) {
        return new Held(id(entityId), entityId, id(1), true, false, isOnLead, tries);
    }

    private static Held[] circleOf(int animals) {
        return IntStream.range(0, animals)
                .mapToObj(i -> held(i, (i + 1) % animals))
                .toArray(Held[]::new);
    }

    private static UUID id(int entityId) {
        return new UUID(0, entityId);
    }

    private static Body triceratops(int id, DinoGroup herd, double x, double z, float yaw) {
        return TrunkGapTest.body(id, herd, TrunkGapTest.TRICERATOPS, 1, x, z, yaw);
    }

    private static LevelBodies snapshot(List<Body> all) {
        LevelBodies bodies = new LevelBodies();
        bodies.begin(1);
        all.forEach(bodies::add);
        return bodies;
    }
}
