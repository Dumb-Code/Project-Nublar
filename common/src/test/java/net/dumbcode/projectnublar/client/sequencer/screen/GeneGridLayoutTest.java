package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.registry.GeneInit;
import org.junit.jupiter.api.Test;

/** Every control has one place in the approved chromosome grid. */
class GeneGridLayoutTest {
    @Test
    void eightyDistinctBarsHoldEachGeneAndLookOnceInsideItsGroup() {
        TestBootstrap.ensure();
        var genes = new HashSet<Genes.Gene>();
        var looks = new HashSet<LookChoice>();
        var places = new HashSet<Integer>();
        assertEquals(80, GeneGridLayout.BARS.size());
        for (var bar : GeneGridLayout.BARS) {
            assertTrue(places.add(bar.index()));
            assertEquals(GeneGroup.values()[bar.index() / 16], bar.group());
            assertEquals(12 + bar.index() % 4 * 21, bar.x());
            assertEquals(40 + bar.index() / 4 * 6, bar.y());
            if (bar.gene() != null) {
                assertTrue(genes.add(bar.gene()));
                assertEquals(bar.gene().group(), bar.group());
            }
            if (bar.look() != null) {
                assertTrue(looks.add(bar.look()));
                assertEquals(GeneGroup.LOOK, bar.group());
                assertNull(bar.gene());
            }
        }
        assertEquals(new HashSet<>(GeneInit.getList()), genes);
        assertEquals(new HashSet<>(List.of(LookChoice.values())), looks);
    }
}
