package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.NewcomerLook.Looks;
import org.junit.jupiter.api.Test;

/** The queue of looks of one animal, and which newcomer of a join it gets. */
class NewcomerLookTest {
    /** An animal whose looks begin at once. */
    private static final int AT_ONCE = 40;

    private static final long JOINED = 1_000;

    private final Looks<String> looks = new Looks<>();

    /** Drops what is old and returns the look of this tick, as the animal does. */
    private String lookAt(long gameTime, int ownerId) {
        this.looks.drop(gameTime, newcomer -> false);
        return this.looks.current(gameTime, ownerId, newcomer -> true);
    }

    /** The first five are out of sight and get no look, so a sixth one would get the next. */
    @Test
    void aSixthLookIsNotQueued() {
        for (String newcomer : List.of("1", "2", "3", "4", "5", "6")) {
            this.looks.add(newcomer, JOINED);
        }
        List<String> asked = new ArrayList<>();
        this.looks.current(
                JOINED,
                AT_ONCE,
                newcomer -> {
                    asked.add(newcomer);
                    return false;
                });
        assertEquals(List.of("1", "2", "3", "4", "5"), asked);
    }

    /** It did not look before because it drank, for example. */
    @Test
    void aQueuedLookGoesAfterTwoHundredTicks() {
        this.looks.add("in time", JOINED);
        assertEquals("in time", lookAt(JOINED + 199, AT_ONCE));

        Looks<String> late = new Looks<>();
        late.add("late", JOINED);
        late.drop(JOINED + 200, newcomer -> false);
        assertNull(late.current(JOINED + 200, AT_ONCE, newcomer -> true));
    }

    @Test
    void startsAreSpreadOverTwentyTicksById() {
        assertEquals(0, ticksToStart(40));
        assertEquals(1, ticksToStart(41));
        assertEquals(7, ticksToStart(107));
        assertEquals(19, ticksToStart(59));
        assertEquals(0, ticksToStart(60));
    }

    private static int ticksToStart(int ownerId) {
        Looks<String> looks = new Looks<>();
        looks.add("newcomer", JOINED);
        for (int tick = 0; tick < 100; tick++) {
            if (looks.current(JOINED + tick, ownerId, newcomer -> true) != null) {
                return tick;
            }
        }
        return -1;
    }

    /** The eight nearer ones stand behind a wall. */
    @Test
    void aNinthEntrantOfOneEventIsNotMatched() {
        List<String> near = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9");
        assertNull(NewcomerLook.firstSeen(near, 8, "9"::equals));
        assertEquals("8", NewcomerLook.firstSeen(near, 8, "8"::equals));
    }

    @Test
    void theNearestNewcomerInSightGetsTheLook() {
        List<String> near = List.of("behind a wall", "near", "far");
        assertEquals(
                "near", NewcomerLook.firstSeen(near, 8, seen -> !seen.equals("behind a wall")));
        assertNull(NewcomerLook.firstSeen(near, 0, seen -> true), "0 turns the looks off");
        assertNull(NewcomerLook.firstSeen(List.<String>of(), 8, seen -> true));
    }

    @Test
    void aLookLastsFortyTicksAndTheNextOneFollows() {
        this.looks.add("first", JOINED);
        this.looks.add("second", JOINED);
        assertEquals("first", lookAt(JOINED, AT_ONCE));
        assertEquals("first", lookAt(JOINED + 39, AT_ONCE));
        assertEquals("second", lookAt(JOINED + 40, AT_ONCE));
        assertEquals("second", lookAt(JOINED + 79, AT_ONCE));
        assertNull(lookAt(JOINED + 80, AT_ONCE));
    }

    /** It joins again while the animal looks at it, or before. */
    @Test
    void oneNewcomerGetsOneLook() {
        this.looks.add("newcomer", JOINED);
        this.looks.add("newcomer", JOINED);
        lookAt(JOINED, AT_ONCE);
        this.looks.add("newcomer", JOINED + 5);
        assertEquals("newcomer", lookAt(JOINED + 39, AT_ONCE));
        assertNull(lookAt(JOINED + 40, AT_ONCE));
    }

    /** It is looked for in the ticks whose number and the id of the owner make a round 20. */
    @Test
    void aNewcomerOnItsWayGetsItsLookWhenItHasComeNear() {
        this.looks.expect("newcomer", JOINED);
        this.looks.expect("newcomer", JOINED);
        this.looks.welcome(JOINED, AT_ONCE, newcomer -> false);
        assertNull(lookAt(JOINED, AT_ONCE), "it is far away");

        this.looks.welcome(JOINED + 599, AT_ONCE, newcomer -> true);
        assertNull(lookAt(JOINED + 599, AT_ONCE), "no tick of this owner");
        this.looks.welcome(JOINED + 600, AT_ONCE, newcomer -> true);
        assertEquals("newcomer", lookAt(JOINED + 600, AT_ONCE));

        this.looks.welcome(JOINED + 640, AT_ONCE, newcomer -> true);
        assertNull(lookAt(JOINED + 640, AT_ONCE), "one look");
        assertTrue(this.looks.isEmpty());
    }

    @Test
    void aNewcomerThatDoesNotComeInAMinuteIsForgotten() {
        this.looks.expect("late", JOINED);
        this.looks.drop(JOINED + 1_199, newcomer -> false);
        assertFalse(this.looks.isEmpty());
        this.looks.drop(JOINED + 1_200, newcomer -> false);
        assertTrue(this.looks.isEmpty());

        this.looks.expect("gone", JOINED);
        this.looks.drop(JOINED + 1, "gone"::equals);
        assertTrue(this.looks.isEmpty());
    }

    @Test
    void aNewcomerThatIsGoneGetsNoLook() {
        this.looks.add("gone", JOINED);
        this.looks.add("here", JOINED);
        assertEquals("gone", lookAt(JOINED, AT_ONCE));
        this.looks.drop(JOINED + 10, "gone"::equals);
        assertEquals("here", this.looks.current(JOINED + 10, AT_ONCE, newcomer -> true));
    }

    /**
     * Two adult Gallimimus face each other. Their chests reach 1.23 blocks and the least gap is 1:
     * at 3.56 blocks they keep 1.10, and one more step of the mate could take that.
     */
    @Test
    void aTurnLeavesAMarginForAMateThatTurnsInTheSameTick() {
        Body self = TrunkGapTest.gallimimus(1, 0, 0, 0);
        assertFalse(
                NewcomerLook.keepsGap(
                        Trunk.of(self), self, TrunkGapTest.gallimimus(2, 0, 3.56, 180)));
        assertTrue(
                NewcomerLook.keepsGap(
                        Trunk.of(self), self, TrunkGapTest.gallimimus(2, 0, 3.66, 180)));
        assertTrue(NewcomerLook.keepsGap(Trunk.of(self), self, self), "it is no mate of its own");
    }

    /** Chest to chest: 2 x 3.08 blocks at size 1.5, the least gap of 1 and the margin. */
    @Test
    void theSearchForMatesReachesTheLargestAnimals() {
        Body large = TrunkGapTest.body(1, null, TrunkGapTest.BRACHIOSAURUS, 1.5, 0, 0, 0);
        assertTrue(NewcomerLook.nearBlocks(large) >= 10.39, "" + NewcomerLook.nearBlocks(large));
        Body small = TrunkGapTest.gallimimus(1, 0, 0, 0);
        assertTrue(NewcomerLook.nearBlocks(small) >= 1.23 + 3.08 + 1.15);
    }
}
