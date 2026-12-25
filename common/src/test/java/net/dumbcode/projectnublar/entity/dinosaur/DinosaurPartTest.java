package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.entity.EntityDimensions;
import org.junit.jupiter.api.Test;

class DinosaurPartTest {
    private static int slicesOf(float height) {
        return DinosaurPart.sliceCount(EntityDimensions.scalable(1, height));
    }

    @Test
    void aBodyHasOneSliceForEachFourBlocksOfItsHeight() {
        assertEquals(1, slicesOf(0.1F));
        assertEquals(1, slicesOf(4));
        assertEquals(2, slicesOf(4.1F));
        assertEquals(4, slicesOf(12.43F), "an adult Brachiosaurus");
    }

    /** Each slice is an entity, and the server would make them all in one tick. */
    @Test
    void aHeightOutOfADamagedSaveMakesNoEndlessRowOfSlices() {
        assertEquals(64, slicesOf(1.0E9F));
        assertEquals(64, slicesOf(Float.MAX_VALUE));
    }
}
