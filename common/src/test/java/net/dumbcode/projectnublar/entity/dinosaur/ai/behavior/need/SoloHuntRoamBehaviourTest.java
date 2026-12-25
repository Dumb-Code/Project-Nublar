package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** How far a hunter near land that is not loaded may look for prey (F2.2). */
class SoloHuntRoamBehaviourTest {
    private static final int CHUNK_BLOCKS = 16;

    @Test
    void theShortReachStaysInTheTwoChunksThatAreLoadedRoundAnAnimalThatTicks() {
        int reach = SoloHuntRoamBehaviour.NEAR_REACH;
        assertEquals(2, chunksAway(reach));
        assertEquals(3, chunksAway(reach + 1), "one block more loads a chunk");
    }

    @Test
    void withAHomeTheMoveTowardItIsInTheShortReachToo() {
        int reach = SoloHuntRoamBehaviour.NEAR_REACH_WITH_HOME;
        assertEquals(2, chunksAway(reach + Math.ceilDiv(reach, 2)));
        assertEquals(3, chunksAway(reach + 1 + Math.ceilDiv(reach + 1, 2)));
    }

    /** The farthest chunk that a look so far out reads, from any place in the hunter's chunk. */
    private static int chunksAway(int blocks) {
        int read = blocks + SoloHuntRoamBehaviour.READ_BESIDE_BLOCKS;
        int farthest = 0;
        for (int place = 0; place < CHUNK_BLOCKS; place++) {
            int ahead = Math.floorDiv(place + read, CHUNK_BLOCKS);
            int back = -Math.floorDiv(place - read, CHUNK_BLOCKS);
            farthest = Math.max(farthest, Math.max(ahead, back));
        }
        return farthest;
    }
}
