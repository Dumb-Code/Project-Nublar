package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import org.junit.jupiter.api.Test;

/**
 * A Gallimimus walks along z and stands at 0. Two of them in line keep 2.63 blocks from middle to
 * middle, and their trunks touch at 1.63.
 */
class PassingMatesTest {
    private static final Body WALKER = MateViewTest.bodyAt(0, 0, 0);

    @Test
    void aWalkerGoesOnOutOfAMateToAnEndWithMoreRoom() {
        assertTrue(goesOn(2, standing(-1.8)), "the end is 3.8 from the mate");
        assertFalse(goesOn(2, standing(-2.7)), "it stands clear here");
        assertFalse(goesOn(2), "nobody is near");
    }

    @Test
    void aWalkerDoesNotGoOnIntoAMateAtTheEnd() {
        assertFalse(goesOn(2, standing(2.5)), "the mate stands near the end");
        assertFalse(goesOn(2, standing(-1.8), standing(2)), "one here, and one on the end");
    }

    @Test
    void theWalkMayEndOneBlockBeforeTheLastPlace() {
        // 1.6 here. At the end 2.4 would be left, but 1 block before it only 1.4.
        assertFalse(goesOn(4, standing(1.6)));
        assertTrue(goesOn(5, standing(1.6)), "2.4 there");
    }

    @Test
    void aMateThatWalksCountsWhereTheWalkerIsNowAndNotAtTheEnd() {
        assertTrue(goesOn(2, walking(-1.5)), "the trunks touch");
        assertTrue(goesOn(2, walking(-1.8)), "its curve out of the way can lead it nearer first");
        assertFalse(goesOn(2, walking(-2.7)), "it stands clear here");
        assertTrue(goesOn(2, standing(-1.8), walking(2)), "it leaves the end");
    }

    private static boolean goesOn(double end, Body... mates) {
        return PassingMates.hasMoreRoomAt(WALKER, List.of(mates), 0, end);
    }

    private static Body standing(double z) {
        return MateViewTest.bodyAt(0, z, 0);
    }

    private static Body walking(double z) {
        return MateViewTest.bodyAt(0, z, 0.1);
    }
}
