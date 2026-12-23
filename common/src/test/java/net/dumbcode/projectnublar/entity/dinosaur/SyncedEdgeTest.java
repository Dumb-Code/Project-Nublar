package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks which updates of a synced value {@link SyncedEdge} gives to its listeners. */
class SyncedEdgeTest {
    @Test
    void pairingDataIsStateAndLaterChangesFire() {
        SyncedEdge<Integer> edge = new SyncedEdge<>(0);
        List<Integer> heard = new ArrayList<>();
        edge.listen(heard::add);

        edge.onUpdate(1);
        edge.endPairing();
        edge.onUpdate(1);
        edge.onUpdate(2);
        edge.onUpdate(2);
        edge.onUpdate(3);

        assertEquals(List.of(2, 3), heard);
    }

    @Test
    void aChangeAfterPairingWithNoPairingDataFiresOnce() {
        SyncedEdge<Boolean> edge = new SyncedEdge<>(false);
        List<Boolean> heard = new ArrayList<>();
        edge.listen(heard::add);

        edge.endPairing();
        edge.onUpdate(true);

        assertEquals(List.of(true), heard);
    }
}
