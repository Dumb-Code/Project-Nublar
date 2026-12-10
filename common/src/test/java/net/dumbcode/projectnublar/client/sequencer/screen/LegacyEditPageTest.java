package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.CommonClientClass;
import net.dumbcode.projectnublar.client.widget.GeneButton;
import net.dumbcode.projectnublar.client.widget.GeneSlider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The sliders of the Edit tab's Basic view, and the gene buttons and the gene slider of its
 * Advanced view.
 */
class LegacyEditPageTest {
    private static final double TOLERANCE = 1e-9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theBasePickerShowsWithNoDnaOfTheBaseDinosaur() {
        assertEquals(1, LegacyEditPage.sliderCount(0));
        assertEquals(1, LegacyEditPage.sliderCount(0.3));
    }

    @Test
    void moreDnaOfTheBaseDinosaurShowsMoreSliders() {
        assertEquals(2, LegacyEditPage.sliderCount(0.45));
        assertEquals(3, LegacyEditPage.sliderCount(0.5));
        assertEquals(9, LegacyEditPage.sliderCount(1));
    }

    /**
     * Cat and sheep DNA make stress tolerance unlockable, and the old page has no control for it: a
     * click on its button opens nothing and writes nothing, instead of a crash. Health keeps its
     * old slider.
     */
    @Test
    void aClickOnAGeneWithNoOldControlOpensNothing() {
        CommonClientClass.registerGeneWidgets();

        assertTrue(GeneButton.opensControl(number("health")));
        assertFalse(GeneButton.opensControl(number("stress_tolerance")));
        assertFalse(GeneButton.opensControl(null));
    }

    /**
     * The gene slider shows the edit alone and writes its value back as the edit, as the old page
     * does. Let go at the shown value, it leaves the edit as it was, so a donor's value is not
     * counted twice.
     */
    @Test
    void aGeneSliderLetGoAtTheShownValueLeavesTheEdit() {
        Genes.Gene health = number("health");
        Map<EntityType<?>, GeneData> before = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(EntityTypes.TURTLE, new GeneData(Map.of(health, 75.0), Map.of())));
        try {
            DinoData genome = new DinoData();
            genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 50);
            genome.setGeneValue(health, 5);
            LetGoSlider slider = new LetGoSlider(genome, health);

            slider.setGene(health, genome);
            slider.letGo();

            assertEquals(5, slider.getValue(), TOLERANCE);
            assertEquals(5, genome.getAdvancedGenes().get(health), TOLERANCE);
            assertEquals(80, genome.getGeneValue(health), TOLERANCE);
        } finally {
            GeneTable.publishLoaded(before);
        }
    }

    private static Genes.Gene number(String name) {
        return new Genes.Gene(name, GeneGroup.CORE, GeneKind.NUMBER);
    }

    /**
     * The old page's gene slider with its callback ({@code CommonClientClass}: the value becomes
     * the edit), and a let-go that sends the shown value as a drag does.
     */
    private static final class LetGoSlider extends GeneSlider {
        private LetGoSlider(DinoData genome, Genes.Gene gene) {
            super(
                    0,
                    0,
                    100,
                    20,
                    Component.empty(),
                    Component.literal("%"),
                    -100,
                    100,
                    0,
                    true,
                    (slider, value) -> genome.setGeneValue(gene, value));
        }

        private void letGo() {
            applyValue();
        }
    }
}
