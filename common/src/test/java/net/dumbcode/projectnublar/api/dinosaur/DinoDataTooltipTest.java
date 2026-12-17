package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The gene lines of a test tube's and an egg's tooltip ({@link DinoData#createToolTip}): the {@link
 * GeneValues} percents that the Edit tab's effect panel shows, trade-off costs included. The test
 * JVM has no text of the mod, so a gene shows as its language key.
 */
class DinoDataTooltipTest {
    private static final Genes.Gene SPEED = Objects.requireNonNull(Genes.byName("speed"), "speed");

    private static final String HEALTH_NAME = "gene.projectnublar.health";
    private static final String SPEED_NAME = "gene.projectnublar.speed";

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void loadNoGeneData() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(Map.of());
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void aSpeedEditShowsItsHealthCost() {
        // Speed +30 % lowers health by the trade-off strength (25 %) of the gain: -7.5 %.
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, 30);

        assertEquals(List.of(HEALTH_NAME + ": -7%", SPEED_NAME + ": 30%"), linesOf(genome));
    }

    @Test
    void aLineRoundsAsTheEffectPanelDoes() {
        // Speed +15 % costs health 3.75 %: the panel's Math.round shows -4 %, not a cut -3 %.
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, 15);

        assertEquals(List.of(HEALTH_NAME + ": -4%", SPEED_NAME + ": 15%"), linesOf(genome));
    }

    @Test
    void anUneditedGenomeShowsNoGeneLine() {
        assertEquals(List.of(), linesOf(new DinoData()));
    }

    private static List<String> linesOf(DinoData genome) {
        List<String> lines = new ArrayList<>();
        genome.createToolTip(line -> lines.add(line.getString()));
        return lines;
    }
}
