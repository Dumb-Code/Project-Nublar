package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The rows of the Edit tab's Basic view (F1.5 Task 16): the base row, the donor rows, the "+ Add
 * donor" row and the locked row with their texts, for drives with 49, 60, 80 and 100 % of the base
 * dinosaur, and the share rules of the sliders. A unit test has no dinosaur of the mod, so the
 * horse stands in as the base species.
 */
class DonorRowsTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e016");
    private static final int CHOICES = 3;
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
        Genes.Gene speed = Genes.byName("speed");
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE, new GeneData(Map.of(speed, 10.0), Map.of()),
                        EntityTypes.WOLF, new GeneData(Map.of(speed, 25.0), Map.of()),
                        EntityTypes.PIG, new GeneData(Map.of(speed, -10.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    // The rows of each drive.

    @Test
    void atFortyNinePercentTheBaseRowDoesNotMoveAndTheFirstDonorRowIsLockedAtFifty() {
        List<DonorRows.Line> lines = lines(baseOnly(), 49);

        assertEquals(2, lines.size());
        DonorRows.BaseLine baseLine = assertInstanceOf(DonorRows.BaseLine.class, lines.get(0));
        assertFalse(baseLine.moves(), "the base slider moves below the clone threshold");
        assertEquals(base.getDescription(), baseLine.label());
        assertEquals(Component.literal("100%"), baseLine.detail());
        DonorRows.LockedLine locked = assertInstanceOf(DonorRows.LockedLine.class, lines.get(1));
        assertEquals(50, locked.opensAtPercent());
        assertEquals(Component.translatable(DonorRows.LOCKED_KEY), locked.label());
        assertEquals(Component.translatable(DonorRows.OPENS_AT_KEY, 50), locked.detail());
    }

    @Test
    void atSixtyPercentOneAddRowShowsAndTheNextRowIsLockedAtSeventyFive() {
        List<DonorRows.Line> lines = lines(baseOnly(), 60);

        assertEquals(3, lines.size());
        assertTrue(assertInstanceOf(DonorRows.BaseLine.class, lines.get(0)).moves());
        DonorRows.AddLine add = assertInstanceOf(DonorRows.AddLine.class, lines.get(1));
        assertEquals(Component.translatable(DonorRows.ADD_KEY, CHOICES), add.label());
        assertEquals(
                75, assertInstanceOf(DonorRows.LockedLine.class, lines.get(2)).opensAtPercent());
    }

    @Test
    void atEightyPercentADonorRowShowsItsShareAndTheNextRowsAreOpenAndLocked() {
        DinoData candidate = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);

        List<DonorRows.Line> lines = lines(candidate, 80);

        assertEquals(4, lines.size());
        assertEquals(Component.literal("90%"), lines.get(0).detail());
        DonorRows.DonorLine donor = assertInstanceOf(DonorRows.DonorLine.class, lines.get(1));
        assertEquals(EntityTypes.TURTLE.getDescription(), donor.label());
        assertEquals(Component.literal("10%"), donor.detail());
        assertEquals(GATES.donorMaxShare(), donor.maximum());
        assertTrue(donor.moves());
        assertInstanceOf(DonorRows.AddLine.class, lines.get(2));
        assertEquals(
                100, assertInstanceOf(DonorRows.LockedLine.class, lines.get(3)).opensAtPercent());
    }

    @Test
    void atOneHundredPercentThreeDonorRowsOpenAndNoRowIsLocked() {
        List<DonorRows.Line> open = lines(baseOnly(), 100);
        assertEquals(2, open.size());
        assertInstanceOf(DonorRows.AddLine.class, open.get(1));

        DinoData three = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);
        three = EditModel.withDonorShare(three, info(EntityTypes.WOLF), 10, GATES);
        three = EditModel.withDonorShare(three, info(EntityTypes.PIG), 10, GATES);
        List<DonorRows.Line> full = lines(three, 100);
        assertEquals(4, full.size());
        for (DonorRows.Line line : full.subList(1, 4)) {
            assertInstanceOf(DonorRows.DonorLine.class, line);
        }
    }

    @Test
    void withNoBaseTheFirstRowAsksForABase() {
        DinoData empty = new DinoData();
        empty.setBasePercentage(100);

        List<DonorRows.Line> lines = DonorRows.linesOf(model(empty, drive(100)), CHOICES, GATES);

        assertInstanceOf(DonorRows.NoBaseLine.class, lines.get(0));
        assertEquals(Component.translatable(DonorRows.PICK_BASE_KEY), lines.get(0).label());
    }

    // The share rules.

    @Test
    void noSliderMovesBelowFiftyPercent() {
        DinoData candidate = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);

        for (DonorRows.Line line : lines(candidate, 49)) {
            if (line instanceof DonorRows.BaseLine row) {
                assertFalse(row.moves(), "the base slider moves at 49 %");
            } else if (line instanceof DonorRows.DonorLine row) {
                assertFalse(row.moves(), "a donor slider moves at 49 %");
            }
        }
    }

    @Test
    void aDonorAtZeroPercentLeavesTheMixWhenThePlayerLetsGo() {
        DinoData withTurtle = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);
        DinoData atZero = EditModel.withDonorShare(withTurtle, turtle(), 0, GATES);
        assertEquals(1, atZero.getEntityPercentages().size(), "the donor leaves while held");

        DinoData released = EditModel.withoutEmptyDonors(atZero);

        assertTrue(released.getEntityPercentages().isEmpty());
        assertEquals(100.0, released.getBasePercentage());
        List<DonorRows.Line> lines = lines(released, 60);
        assertInstanceOf(DonorRows.AddLine.class, lines.get(1));
    }

    @Test
    void aDonorSliderStopsAtWhatTheBaseCanGive() {
        DinoData candidate = EditModel.withDonorShare(baseOnly(), turtle(), 40, GATES);
        candidate = EditModel.withDonorShare(candidate, info(EntityTypes.WOLF), 50, GATES);

        DonorRows.DonorLine turtleRow = null;
        for (DonorRows.Line line : lines(candidate, 100)) {
            if (line instanceof DonorRows.DonorLine row
                    && row.row().animal() == EntityTypes.TURTLE) {
                turtleRow = row;
            }
        }

        assertEquals(50, turtleRow == null ? -1 : turtleRow.maximum());
        DinoData pushed = EditModel.withDonorShare(candidate, turtle(), 50, GATES);
        assertEquals(0.0, pushed.getBasePercentage());
        assertEquals(50.0, pushed.getEntityPercentage(turtle()));
    }

    @Test
    void theBaseSliderChangesTheDonorsInProportion() {
        DinoData start = EditModel.withDonorShare(baseOnly(), turtle(), 20, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.WOLF), 10, GATES);

        DinoData lower = EditModel.withBaseShare(start, 40, GATES);

        assertEquals(40.0, lower.getBasePercentage());
        assertEquals(40.0, lower.getEntityPercentage(turtle()));
        assertEquals(20.0, lower.getEntityPercentage(info(EntityTypes.WOLF)));
    }

    @Test
    void theBaseSliderStopsWhereTheLargestDonorReachesItsMaximum() {
        DinoData start = EditModel.withDonorShare(baseOnly(), turtle(), 20, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.WOLF), 10, GATES);

        assertEquals(25, EditModel.lowestBaseShare(start, GATES));
        DinoData lowest = EditModel.withBaseShare(start, 0, GATES);

        assertEquals(25.0, lowest.getBasePercentage());
        assertEquals(50.0, lowest.getEntityPercentage(turtle()));
        assertEquals(25.0, lowest.getEntityPercentage(info(EntityTypes.WOLF)));
    }

    @Test
    void theBaseSliderKeepsTheSumAtOneHundredWhenTheSharesDoNotDivide() {
        DinoData start = EditModel.withDonorShare(baseOnly(), turtle(), 1, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.WOLF), 1, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.PIG), 1, GATES);

        DinoData moved = EditModel.withBaseShare(start, 0, GATES);

        double sum = moved.getBasePercentage();
        for (double share : moved.getEntityPercentages().values()) {
            assertTrue(share <= GATES.donorMaxShare(), "a donor passes its maximum: " + share);
            sum += share;
        }
        assertEquals(100.0, sum);
        assertEquals(0.0, moved.getBasePercentage());
    }

    @Test
    void theBaseSliderWithNoDonorStaysAtOneHundred() {
        assertEquals(100, EditModel.lowestBaseShare(baseOnly(), GATES));
        assertEquals(100.0, EditModel.withBaseShare(baseOnly(), 30, GATES).getBasePercentage());
    }

    // Helpers.

    private static List<DonorRows.Line> lines(DinoData candidate, double basePercent) {
        return DonorRows.linesOf(model(candidate, drive(basePercent)), CHOICES, GATES);
    }

    private static EditModel model(DinoData candidate, DriveData drive) {
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        DINOSAUR,
                        type -> GREY));
    }

    private static DinoData baseOnly() {
        DinoData genome = new DinoData();
        genome.setBaseDino(base);
        genome.setBasePercentage(100);
        return genome;
    }

    private static DinoData.EntityInfo turtle() {
        return info(EntityTypes.TURTLE);
    }

    private static DinoData.EntityInfo info(EntityType<?> type) {
        return new DinoData.EntityInfo(type, null);
    }

    private static DriveData drive(double basePercent) {
        return DriveData.EMPTY
                .withSample(dna(base, basePercent / 100))
                .withSample(dna(EntityTypes.TURTLE, 1.0))
                .withSample(dna(EntityTypes.WOLF, 1.0))
                .withSample(dna(EntityTypes.PIG, 0.5))
                .withId(DRIVE_ID);
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }
}
