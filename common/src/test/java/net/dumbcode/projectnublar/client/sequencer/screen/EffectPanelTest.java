package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The effect rows of the Edit tab (F1.5 Task 18): one row per gene whose percent is not 0, the
 * largest effect first; the sign and the colour of the value; the bar parts in the donors' colours
 * that never pass the bar; the scroll to the rows after the sixth; the picked gene's mark; and the
 * "Random" rows of a villager donor (D578). A unit test has no dinosaur of the mod, so the horse
 * stands in as the base species.
 */
class EffectPanelTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e018");
    private static final ColourSwatch TURTLE_COLOURS =
            new ColourSwatch(0xFF4E9E40, 0xFF8FA84A, 0xFFC9BC86);
    private static final ColourSwatch WOLF_COLOURS =
            new ColourSwatch(0xFFEDEDED, 0xFFB8B0A4, 0xFF7E6E5A);
    private static final ColourSwatch GREY = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);
    private static final BaseSpecies DINOSAUR =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null)));

    private static EntityType<?> base;
    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(
                                        gene("immunity"), 50.0,
                                        gene("underwater_capacity"), 50.0,
                                        gene("defense"), 20.0,
                                        gene("speed"), -20.0,
                                        gene("health"), -10.0),
                                Map.of()),
                        EntityTypes.WOLF,
                        new GeneData(
                                Map.of(gene("tamability"), 70.0, gene("speed"), 10.0), Map.of()),
                        EntityTypes.PIG,
                        new GeneData(
                                Map.of(
                                        gene("intelligence"), 5.0,
                                        gene("eat_rate"), 4.0,
                                        gene("stomach_capacity"), 3.0),
                                Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void theRowsOfATurtleAndWolfMixComeLargestFirst() {
        EditModel model = model(turtleAndWolf());

        List<EffectPanel.Row> rows = EffectPanel.rowsOf(model, type -> false);

        Set<Genes.Gene> expected = new HashSet<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER && model.geneValues().percent(gene) != 0) {
                expected.add(gene);
            }
        }
        Set<Genes.Gene> shown = new HashSet<>();
        for (EffectPanel.Row row : rows) {
            shown.add(row.gene());
        }
        assertEquals(expected, shown, "one row per gene whose percent is not 0");
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(
                    Math.abs(rows.get(i - 1).percent()) >= Math.abs(rows.get(i).percent()),
                    "row " + i + " is larger than the one before it: " + rows);
        }
        assertEquals(
                Set.of(gene("immunity"), gene("underwater_capacity")),
                Set.of(rows.get(0).gene(), rows.get(1).gene()),
                "the two +50% rows do not come first");
        EffectPanel.Row tamability = rowOf(rows, "tamability");
        assertEquals(35.0, tamability.percent(), 1e-9);
        assertEquals(WOLF_COLOURS, tamability.parts().get(0).colours());
        EffectPanel.Row immunity = rowOf(rows, "immunity");
        assertEquals(TURTLE_COLOURS, immunity.parts().get(0).colours());
    }

    @Test
    void aTradeOffCostIsAPartOfTheRowThatItLowers() {
        List<EffectPanel.Row> rows = EffectPanel.rowsOf(model(turtleAndWolf()), type -> false);

        // The turtle's defense gain lowers speed (TradeOffPairs).
        EffectPanel.Row speed = rowOf(rows, "speed");
        EffectPanel.BarPart last = speed.parts().get(speed.parts().size() - 1);
        assertEquals(EffectPanel.COST_COLOURS, last.colours());
        assertTrue(last.percent() < 0, "the cost does not lower speed: " + last);
        assertEquals(TURTLE_COLOURS, speed.parts().get(0).colours());
        assertEquals(WOLF_COLOURS, speed.parts().get(1).colours());
    }

    @Test
    void thePlusIsGreenTheMinusIsRedAndZeroIsWhite() {
        assertEquals("+50%", EffectPanel.signedPercent(50.2));
        assertEquals("-15%", EffectPanel.signedPercent(-14.6));
        assertEquals("0%", EffectPanel.signedPercent(0.3));
        assertEquals(SequencerWidgetLooks.GAIN, EffectPanel.valueColour(50.2));
        assertEquals(SequencerWidgetLooks.LOSS, EffectPanel.valueColour(-14.6));
        assertEquals(EffectPanel.ZERO_COLOUR, EffectPanel.valueColour(0.3));
        assertEquals(EffectPanel.ZERO_COLOUR, EffectPanel.valueColour(-0.4));
    }

    @Test
    void thePartsNeverPassTheBar() {
        int bar = 106;
        List<EffectPanel.BarPart> parts =
                List.of(
                        new EffectPanel.BarPart("a", TURTLE_COLOURS, 125),
                        new EffectPanel.BarPart("b", WOLF_COLOURS, 60),
                        new EffectPanel.BarPart("c", EffectPanel.COST_COLOURS, -40));

        int[] widths = EffectPanel.partWidths(parts, bar);

        int used = 0;
        for (int i = 0; i < widths.length; i++) {
            assertTrue(widths[i] >= 0, "a part has a width below 0");
            used += widths[i] + (widths[i] > 0 && i > 0 ? 1 : 0);
        }
        assertTrue(used <= bar, "the parts take " + used + " of " + bar + " px");
        assertEquals(bar, widths[0], "the first part does not stop at the bar's end");

        int[] small =
                EffectPanel.partWidths(
                        List.of(
                                new EffectPanel.BarPart("a", TURTLE_COLOURS, 35),
                                new EffectPanel.BarPart("b", WOLF_COLOURS, -7)),
                        bar);
        assertEquals(53, small[0], "70% fills the bar, so 35% fills half of it");
        assertEquals(11, small[1]);
    }

    @Test
    void theSeventhRowIsReachedByAScroll() {
        EffectPanel panel = new EffectPanel();
        List<EffectPanel.Row> rows = EffectPanel.rowsOf(model(threeDonors()), type -> false);
        assertTrue(rows.size() >= 7, "the test mix has fewer than seven rows: " + rows.size());
        panel.show(rows);

        assertEquals(EffectPanel.SHOWN_ROWS, panel.shownRows().size());
        assertFalse(panel.shownRows().contains(rows.get(6)), "the seventh row shows at once");

        panel.scroll(-1);

        assertTrue(panel.shownRows().contains(rows.get(6)), "a scroll does not reach row 7");
        panel.scroll(1);
        assertEquals(rows.subList(0, EffectPanel.SHOWN_ROWS), panel.shownRows());
    }

    @Test
    void thePickedGenesRowIsMarked() {
        EffectPanel panel = new EffectPanel();
        List<EffectPanel.Row> rows = EffectPanel.rowsOf(model(turtleAndWolf()), type -> false);
        panel.show(rows);
        assertFalse(panel.isMarked(gene("speed")), "a row is marked with no gene picked");

        panel.setPicked(gene("speed"));

        assertTrue(panel.isMarked(gene("speed")));
        assertFalse(panel.isMarked(gene("immunity")));
        panel.setPicked(null);
        assertFalse(panel.isMarked(gene("speed")));
    }

    @Test
    void aVillagerDonorsRowsReadRandom() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.VILLAGER), 20, GATES);
        candidate = EditModel.withDonorShare(candidate, info(EntityTypes.WOLF), 50, GATES);

        List<EffectPanel.Row> rows =
                EffectPanel.rowsOf(model(candidate), type -> type == EntityTypes.VILLAGER);

        List<Genes.Gene> numberGenes = new ArrayList<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER) {
                numberGenes.add(gene);
            }
        }
        assertEquals(numberGenes.size(), rows.size(), "not every number gene has a row");
        for (EffectPanel.Row row : rows) {
            assertTrue(row.random(), row.gene().name() + " does not read Random");
            assertEquals(
                    Component.translatable(EffectPanel.RANDOM_KEY), EffectPanel.valueText(row));
        }
        assertEquals(gene("tamability"), rows.get(0).gene(), "the known effect is not first");

        List<EffectPanel.Row> noVillager = EffectPanel.rowsOf(model(candidate), type -> false);
        assertNotEquals(rows.size(), noVillager.size());
        for (EffectPanel.Row row : noVillager) {
            assertFalse(row.random());
            assertEquals(
                    Component.literal(EffectPanel.signedPercent(row.percent())),
                    EffectPanel.valueText(row));
        }
    }

    // Helpers.

    private static Genes.Gene gene(String name) {
        return Genes.byName(name);
    }

    private static EffectPanel.Row rowOf(List<EffectPanel.Row> rows, String name) {
        for (EffectPanel.Row row : rows) {
            if (row.gene().name().equals(name)) {
                return row;
            }
        }
        throw new AssertionError("no row of " + name + " in " + rows);
    }

    private static DinoData turtleAndWolf() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 50, GATES);
        return EditModel.withDonorShare(candidate, info(EntityTypes.WOLF), 25, GATES);
    }

    private static DinoData threeDonors() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 30, GATES);
        candidate = EditModel.withDonorShare(candidate, info(EntityTypes.WOLF), 30, GATES);
        return EditModel.withDonorShare(candidate, info(EntityTypes.PIG), 30, GATES);
    }

    private static EditModel model(DinoData candidate) {
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        drive(),
                        GeneTable.current(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        DINOSAUR,
                        EffectPanelTest::coloursOf));
    }

    private static ColourSwatch coloursOf(EntityType<?> type) {
        if (type == EntityTypes.TURTLE) {
            return TURTLE_COLOURS;
        }
        return type == EntityTypes.WOLF ? WOLF_COLOURS : GREY;
    }

    private static DinoData baseOnly() {
        DinoData genome = new DinoData();
        genome.setBaseDino(base);
        genome.setBasePercentage(100);
        return genome;
    }

    private static DinoData.EntityInfo info(EntityType<?> type) {
        return new DinoData.EntityInfo(type, null);
    }

    private static DriveData drive() {
        return DriveData.EMPTY
                .withSample(dna(base, 1.0))
                .withSample(dna(EntityTypes.TURTLE, 1.0))
                .withSample(dna(EntityTypes.WOLF, 1.0))
                .withSample(dna(EntityTypes.PIG, 1.0))
                .withSample(dna(EntityTypes.VILLAGER, 1.0))
                .withId(DRIVE_ID);
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }
}
