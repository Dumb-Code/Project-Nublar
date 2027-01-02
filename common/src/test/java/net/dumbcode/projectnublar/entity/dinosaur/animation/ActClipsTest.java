package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** What each model can play. The lengths are those of the shipped clip files. */
class ActClipsTest {
    private static final int NO_ACT = AnimationChoice.NO_ACT;

    private static final Identifier DILOPHOSAURUS = Constants.modLoc("dilophosaurus");
    private static final Identifier GALLIMIMUS = Constants.modLoc("gallimimus");
    private static final Identifier PARASAUROLOPHUS = Constants.modLoc("parasaurolophus");
    private static final Identifier TRICERATOPS = Constants.modLoc("triceratops");
    private static final Identifier TYRANNOSAURUS = Constants.modLoc("tyrannosaurus_rex");

    /**
     * A file of this test. Its yawn and its scratch move no bone. It goes up on two legs and comes
     * down, but it has no clip to stand there.
     */
    private static final Identifier MADE_UP =
            Identifier.fromNamespaceAndPath("projectnublar_test", "made_up");

    /** Each choice of a clip is made this often. */
    private static final int PICKS = 200;

    private final RandomSource random = RandomSource.create(5);

    @Test
    void theGallimimusHasThreeActsOfItsOwnAndALookAroundOfTwoClips() {
        assertEquals(
                Set.of(Act.LOOK_LEFT, Act.LOOK_RIGHT, Act.SNIFF_AIR),
                ActClips.playable(GALLIMIMUS));
        assertEquals(53, ActClips.ticks(GALLIMIMUS, Act.LOOK_LEFT));
        assertEquals(53, ActClips.ticks(GALLIMIMUS, Act.LOOK_RIGHT));
        assertEquals(163, ActClips.ticks(GALLIMIMUS, Act.SNIFF_AIR));
        assertEquals(53 + 53, ActClips.ticks(GALLIMIMUS, Act.LOOK_AROUND));
        assertEquals("lookleft", this.nameOf(GALLIMIMUS, Act.LOOK_AROUND), "it begins on the left");

        Set<Act> others = EnumSet.allOf(Act.class);
        others.removeAll(ActClips.playable(GALLIMIMUS));
        others.remove(Act.LOOK_AROUND);
        for (Act act : others) {
            assertEquals(0, ActClips.ticks(GALLIMIMUS, act), act.name());
            assertEquals(NO_ACT, ActClips.candidate(GALLIMIMUS, act, this.random, NO_ACT));
        }
    }

    @Test
    void theVelociraptorHasALookAroundOfItsOwn() {
        for (String model : new String[] {"velociraptor", "velociraptor_sorna"}) {
            Identifier raptor = Constants.modLoc(model);
            assertTrue(ActClips.playable(raptor).contains(Act.LOOK_AROUND), model);
            assertEquals("lookaround", this.nameOf(raptor, Act.LOOK_AROUND), model);
        }
        // 4.6 seconds.
        assertEquals(97, ActClips.ticks(Constants.modLoc("velociraptor"), Act.LOOK_AROUND));
    }

    @Test
    void theTriceratopsShakesItsHeadForAShakeOfTheBody() {
        assertFalse(ActClips.playable(TRICERATOPS).contains(Act.SHAKE_BODY));
        assertEquals("headshake", this.nameOf(TRICERATOPS, Act.SHAKE_BODY));
        assertEquals(65, ActClips.ticks(TRICERATOPS, Act.SHAKE_HEAD));
        assertEquals(65, ActClips.ticks(TRICERATOPS, Act.SHAKE_BODY));
        assertEquals("shakebody", this.nameOf(TYRANNOSAURUS, Act.SHAKE_BODY), "its own");
    }

    @Test
    void twoLegsNeedsBothWaysAndAStoodIdleWithBonesAndNoLength() {
        assertTrue(Double.isNaN(DinoAnimationLengths.clipSeconds(PARASAUROLOPHUS, "stood_idle")));
        assertTrue(ActClips.playable(PARASAUROLOPHUS).contains(Act.TWO_LEGS));

        assertTrue(DinoAnimationLengths.hasBones(MADE_UP, "quadruped_to_stand"));
        assertTrue(DinoAnimationLengths.hasBones(MADE_UP, "drop_to_quadruped"));
        assertFalse(ActClips.playable(MADE_UP).contains(Act.TWO_LEGS));
        assertEquals(0, ActClips.ticks(MADE_UP, Act.TWO_LEGS));
    }

    @Test
    void theSornaBrachiosaurusHasNoYawnSneezeOrScratch() {
        for (Act act : new Act[] {Act.YAWN, Act.SNEEZE, Act.SCRATCH}) {
            assertEquals(0, ActClips.ticks(Constants.modLoc("brachiosaurus_sorna"), act));
            assertTrue(ActClips.ticks(Constants.modLoc("brachiosaurus"), act) > 0, act.name());
        }
    }

    @Test
    void aClipWithNoBonesIsNoAct() {
        assertEquals(Set.of(Act.SNEEZE), ActClips.playable(MADE_UP));
        assertEquals(45, ActClips.ticks(MADE_UP, Act.SNEEZE));
        assertEquals(0, ActClips.ticks(MADE_UP, Act.YAWN), "an empty list of bones");
        assertEquals(0, ActClips.ticks(MADE_UP, Act.SCRATCH), "no list of bones");
    }

    @Test
    void aHoldClipCountsAtLeast40Ticks() {
        // 0.46 seconds, which hold, and 2.24 seconds, which do not.
        assertEquals(5 + 40, ActClips.ticks(DILOPHOSAURUS, Act.LOOK_LEFT));
        assertEquals(5 + 45, ActClips.ticks(DILOPHOSAURUS, Act.SNEEZE));
        // 1.5 seconds, which do not hold: shorter than 40 ticks.
        assertEquals(5 + 30, ActClips.ticks(TYRANNOSAURUS, Act.SNORT));
        // 2.5 seconds, which hold.
        assertEquals(5 + 50, ActClips.ticks(TYRANNOSAURUS, Act.LOOK_LEFT));
    }

    @Test
    void aBrachiosaurusLookIs198TicksAndATriceratopsLook69() {
        assertEquals(198, ActClips.ticks(Constants.modLoc("brachiosaurus"), Act.LOOK_LEFT));
        assertEquals(69, ActClips.ticks(TRICERATOPS, Act.LOOK_LEFT));
        // The blend of the sniff at the ground is longer.
        assertEquals(10 + 120, ActClips.ticks(TRICERATOPS, Act.SNIFF_GROUND));
    }

    @Test
    void theTwoLegsActIsUp100AndDown() {
        int expected = 5 + 34 + 100 + 32;
        int candidate = ActClips.candidate(PARASAUROLOPHUS, Act.TWO_LEGS, this.random, NO_ACT);

        assertEquals(AnimationChoice.RISE, AnimationChoice.IDLE.name(candidate));
        assertEquals(expected, ActClips.ticks(PARASAUROLOPHUS, candidate));
        assertEquals(expected, ActClips.ticks(PARASAUROLOPHUS, Act.TWO_LEGS));
    }

    @Test
    void aModelWithTwoScratchClipsDoesNotRepeatOne() {
        Set<Integer> ticks = new HashSet<>();
        Set<Integer> free = new HashSet<>();
        int last = NO_ACT;
        for (int i = 0; i < PICKS; i++) {
            free.add(ActClips.candidate(TYRANNOSAURUS, Act.SCRATCH, this.random, NO_ACT));
            int next = ActClips.candidate(TYRANNOSAURUS, Act.SCRATCH, this.random, last);
            assertNotEquals(last, next);
            ticks.add(ActClips.ticks(TYRANNOSAURUS, next));
            last = next;
        }
        assertEquals(2, free.size(), "both come by chance");
        // 5.63 and 4.58 seconds.
        assertEquals(Set.of(5 + 113, 5 + 92), ticks);
        assertEquals(5 + 113, ActClips.ticks(TYRANNOSAURUS, Act.SCRATCH), "the longer one");

        // A model with one scratch clip plays it again.
        int only = ActClips.candidate(DILOPHOSAURUS, Act.SCRATCH, this.random, NO_ACT);
        assertEquals(only, ActClips.candidate(DILOPHOSAURUS, Act.SCRATCH, this.random, only));
    }

    @Test
    void anUnreadableFileGivesNoAct() {
        Identifier missing = Constants.modLoc("no_such_model");
        assertEquals(Set.of(), ActClips.playable(missing));
        for (Act act : Act.values()) {
            assertEquals(0, ActClips.ticks(missing, act), act.name());
        }
    }

    private String nameOf(Identifier model, Act act) {
        return AnimationChoice.IDLE.name(ActClips.candidate(model, act, this.random, NO_ACT));
    }
}
