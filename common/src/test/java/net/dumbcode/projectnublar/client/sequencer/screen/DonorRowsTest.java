package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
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
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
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
    private static final double TOLERANCE = 1e-9;
    private static final int SLIDER_X = 12;
    private static final int SLIDER_WIDTH = 86;
    private static final int SLIDER_DOWN = 9;

    /**
     * The middle of the base row of an unplaced column (text at y 0), on its slider: the row is 22
     * px high from 2 px above its text, and the slider lies 9 px under the text.
     */
    private static final int ROW_MIDDLE_X = 55;

    private static final int ROW_MIDDLE_Y = 12;
    private static final MouseButtonEvent CLICK =
            new MouseButtonEvent(ROW_MIDDLE_X, ROW_MIDDLE_Y, new MouseButtonInfo(0, 0));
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
        DonorRows.BaseLine baseLine = assertInstanceOf(DonorRows.BaseLine.class, lines.get(0));
        assertTrue(baseLine.moves());
        assertEquals(base.getDescription(), baseLine.label());
        assertEquals(Component.literal("100%"), baseLine.detail());
        DonorRows.AddLine add = assertInstanceOf(DonorRows.AddLine.class, lines.get(1));
        assertEquals(Component.translatable(DonorRows.ADD_KEY, CHOICES), add.label());
        assertTrue(add.canAdd(), "the add row is closed with the base at 100 %");
        assertLocked(lines.get(2), 75);
    }

    @Test
    void atEightyPercentADonorRowShowsItsShareAndTheNextRowsAreOpenAndLocked() {
        DinoData candidate = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);

        List<DonorRows.Line> lines = lines(candidate, 80);

        assertEquals(4, lines.size());
        assertEquals(base.getDescription(), lines.get(0).label());
        assertEquals(Component.literal("90%"), lines.get(0).detail());
        DonorRows.DonorLine donor = assertInstanceOf(DonorRows.DonorLine.class, lines.get(1));
        assertEquals(EntityTypes.TURTLE.getDescription(), donor.label());
        assertEquals(Component.literal("10%"), donor.detail());
        assertEquals(turtle(), donor.donor());
        assertEquals(GATES.donorMaxShare(), donor.maximum());
        assertTrue(donor.moves());
        DonorRows.AddLine add = assertInstanceOf(DonorRows.AddLine.class, lines.get(2));
        assertEquals(Component.translatable(DonorRows.ADD_KEY, CHOICES), add.label());
        assertEquals(Component.empty(), add.detail());
        assertLocked(lines.get(3), 100);
    }

    @Test
    void atOneHundredPercentThreeDonorRowsOpenAndNoRowIsLocked() {
        List<DonorRows.Line> open = lines(baseOnly(), 100);
        assertEquals(2, open.size());
        assertEquals(base.getDescription(), open.get(0).label());
        assertEquals(Component.literal("100%"), open.get(0).detail());
        assertEquals(
                Component.translatable(DonorRows.ADD_KEY, CHOICES),
                assertInstanceOf(DonorRows.AddLine.class, open.get(1)).label());

        DinoData three = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);
        three = EditModel.withDonorShare(three, info(EntityTypes.WOLF), 10, GATES);
        three = EditModel.withDonorShare(three, info(EntityTypes.PIG), 10, GATES);
        List<DonorRows.Line> full = lines(three, 100);
        assertEquals(4, full.size());
        assertEquals(Component.literal("70%"), full.get(0).detail());
        List<EntityType<?>> donors = List.of(EntityTypes.PIG, EntityTypes.TURTLE, EntityTypes.WOLF);
        for (int i = 0; i < donors.size(); i++) {
            DonorRows.Line line = assertInstanceOf(DonorRows.DonorLine.class, full.get(i + 1));
            assertEquals(donors.get(i).getDescription(), line.label());
            assertEquals(Component.literal("10%"), line.detail());
        }
    }

    @Test
    void theAddRowIsClosedWhenTheBaseCannotGiveTenPercent() {
        DinoData fiftyFortyFive = EditModel.withDonorShare(baseOnly(), turtle(), 50, GATES);
        fiftyFortyFive =
                EditModel.withDonorShare(fiftyFortyFive, info(EntityTypes.WOLF), 45, GATES);
        DinoData fiftyFifty =
                EditModel.withDonorShare(fiftyFortyFive, info(EntityTypes.WOLF), 50, GATES);
        DinoData fiftyForty =
                EditModel.withDonorShare(fiftyFortyFive, info(EntityTypes.WOLF), 40, GATES);

        assertFalse(addLine(fiftyFortyFive).canAdd(), "a third donor opens with the base at 5 %");
        assertFalse(addLine(fiftyFifty).canAdd(), "a third donor opens with the base at 0 %");
        assertTrue(
                addLine(fiftyForty).canAdd(), "a third donor stays closed with the base at 10 %");
    }

    @Test
    void aLegacyGenomeWithMoreDonorsThanRowsKeepsItsThreeLargestDonors() {
        DinoData legacy = new DinoData();
        legacy.setBaseDino(base);
        legacy.addEntity(info(base), 40);
        legacy.addEntity(turtle(), 10);
        legacy.addEntity(info(EntityTypes.WOLF), 20);
        legacy.addEntity(info(EntityTypes.PIG), 15);
        legacy.addEntity(info(EntityTypes.CAT), 15);

        DinoData candidate = EditModel.toNewForm(legacy, GATES);

        assertEquals(
                Map.of(
                        info(EntityTypes.WOLF),
                        20.0,
                        info(EntityTypes.PIG),
                        15.0,
                        info(EntityTypes.CAT),
                        15.0),
                candidate.getEntityPercentages());
        assertEquals(50.0, candidate.getBasePercentage(), TOLERANCE);
        List<DonorRows.Line> lines = lines(candidate, 100);
        assertEquals(4, lines.size());
        assertEquals(Component.literal("50%"), lines.get(0).detail());
    }

    @Test
    void aLegacyGenomeRanksItsDonorsBeforeTheHundredPercentIsSharedOut() {
        DinoData legacy = new DinoData();
        legacy.setBaseDino(base);
        legacy.addEntity(info(EntityTypes.CAT), 24.5);
        legacy.addEntity(info(EntityTypes.CHICKEN), 24.5);
        legacy.addEntity(info(EntityTypes.COW), 24.5);
        legacy.addEntity(info(EntityTypes.WOLF), 26.5);

        DinoData candidate = EditModel.toNewForm(legacy, GATES);

        assertEquals(
                Map.of(
                        info(EntityTypes.WOLF),
                        27.0,
                        info(EntityTypes.CAT),
                        25.0,
                        info(EntityTypes.CHICKEN),
                        25.0),
                candidate.getEntityPercentages(),
                "the largest donor was lost");
        assertEquals(23.0, candidate.getBasePercentage(), TOLERANCE);
    }

    @Test
    void aNewDonorNeedsItsWholeFirstShareFromTheBaseOfTheMoment() {
        DinoData fiftyFortyFive = EditModel.withDonorShare(baseOnly(), turtle(), 50, GATES);
        fiftyFortyFive =
                EditModel.withDonorShare(fiftyFortyFive, info(EntityTypes.WOLF), 45, GATES);

        assertSame(
                fiftyFortyFive,
                EditModel.withDonor(fiftyFortyFive, null, info(EntityTypes.PIG), GATES),
                "a donor joined with less than its first share");

        EditGates lowMaximum = withDonorMaxShare(5);
        DinoData baseAtFour =
                EditModel.withDonorShare(fiftyFortyFive, info(EntityTypes.WOLF), 46, GATES);
        assertEquals(5, EditModel.newDonorShare(lowMaximum));
        assertFalse(EditModel.canAddDonor(baseAtFour, lowMaximum), "the base gives 4 of 5 %");
        DinoData added =
                EditModel.withDonor(fiftyFortyFive, null, info(EntityTypes.PIG), lowMaximum);
        assertEquals(5.0, added.getEntityPercentage(info(EntityTypes.PIG)), TOLERANCE);
        assertEquals(0.0, added.getBasePercentage(), TOLERANCE);
    }

    /**
     * A base that the picker holds only to look at reaches the clone threshold, and the player
     * drags the base's slider and lets go: the drag starts from the server's genome, so neither a
     * change of the drag nor the genome that its release sends holds the looked-at base. The host
     * acts as the page does: a change while a look is held drops the look and the change, and a
     * release sends the candidate.
     */
    @Test
    void aBaseDragAfterALookStartsFromTheServersGenome() {
        DinoData server = EditModel.withDonorShare(baseOnly(), turtle(), 20, GATES);
        DinoData look = EditModel.withBase(server, EntityTypes.DONKEY);
        LookingHost host = new LookingHost(server, look);
        DonorRows rows = new DonorRows(host);
        rows.show(host.model(), CHOICES, GATES);
        rows.setShown(true);
        assertTrue(
                assertInstanceOf(
                                DonorRows.BaseLine.class,
                                DonorRows.linesOf(host.model(), CHOICES, GATES).get(0))
                        .moves(),
                "the looked-at base is below the clone threshold");
        ShareSlider slider = assertInstanceOf(ShareSlider.class, rows.widgets().get(0));
        slider.setRectangle(SLIDER_WIDTH, ShareSlider.HEIGHT, SLIDER_X, 0);

        slider.onClick(atPercent(60), false);
        slider.mouseDragged(atPercent(50), 0, 0);
        slider.onRelease(atPercent(50));

        assertFalse(host.changes.isEmpty(), "the drag made no change");
        for (DinoData change : host.changes) {
            assertSame(base, change.getBaseDino(), "a change of the drag holds the looked-at base");
        }
        assertEquals(1, host.sent.size(), "the release sent no genome");
        DinoData sent = host.sent.get(0);
        assertSame(base, sent.getBaseDino(), "the release sent the looked-at base");
        assertEquals(50.0, sent.getBasePercentage(), TOLERANCE);
        assertEquals(50.0, sent.getEntityPercentage(turtle()), TOLERANCE);
    }

    /**
     * The page gives a genome no base only when the drive has no dinosaur DNA: the first row says
     * to sequence a dinosaur (the lead's bug of 2026-12-13 showed a Pig base there).
     */
    @Test
    void withNoBaseTheFirstRowAsksForABase() {
        DinoData empty = new DinoData();
        empty.setBasePercentage(100);

        List<DonorRows.Line> lines = DonorRows.linesOf(model(empty, drive(100)), CHOICES, GATES);

        assertInstanceOf(DonorRows.NoBaseLine.class, lines.get(0));
        assertEquals(Component.translatable(DonorRows.NO_DINOSAUR_KEY), lines.get(0).label());
    }

    /**
     * The no-base row is a text, not a button: no click opens a picker with no dinosaur in it, and
     * it does not glow as the next input.
     */
    @Test
    void theNoBaseRowTakesNoInputAndDoesNotGlow() {
        PickingHost host = new PickingHost(model(new DinoData(), drive(100)));
        DonorRows rows = shownRows(host);

        row(rows, 0).onPress(CLICK);

        assertNull(host.opened, "the no-base row opened a picker");
        assertNull(rows.nextInputRow(), "the no-base row glows as the next input");
    }

    /**
     * The lead's bug of 2026-12-13: the middle of the base row is its slider, which took the click
     * and stayed put. A base slider that cannot move, with no donor share to give back or below the
     * clone threshold, leaves the click to the row, which opens the base picker.
     */
    @Test
    void aBaseSliderThatCannotMoveLeavesTheRowsMiddleToTheBasePicker() {
        for (double basePercent : new double[] {100, 49}) {
            PickingHost host = new PickingHost(model(baseOnly(), drive(basePercent)));
            DonorRows rows = shownRows(host);

            AbstractWidget under = firstUnder(rows, ROW_MIDDLE_X, ROW_MIDDLE_Y);

            DonorRowWidget baseRow =
                    assertInstanceOf(DonorRowWidget.class, under, "at " + basePercent + " %");
            baseRow.onPress(CLICK);
            assertEquals(new AnimalPicker.ForBase(base), host.opened);
        }
    }

    /** A base slider that can move, with a donor share to give back, takes the click itself. */
    @Test
    void aBaseSliderThatCanMoveTakesTheClick() {
        DinoData withTurtle = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);
        DonorRows rows = shownRows(new PickingHost(model(withTurtle, drive(100))));

        assertSame(rows.widgets().get(0), firstUnder(rows, ROW_MIDDLE_X, ROW_MIDDLE_Y));
    }

    /**
     * The lead's note on 0.0.33: the slider handles are hard to grab. A press up to 3 px below the
     * slider moves it and does not open the picker of the row; the name line still opens it.
     */
    @Test
    void aPressJustBelowASliderTakesTheSliderAndTheNameLineTheRow() {
        DinoData withTurtle = EditModel.withDonorShare(baseOnly(), turtle(), 10, GATES);
        DonorRows rows = shownRows(new PickingHost(model(withTurtle, drive(100))));
        AbstractWidget donorSlider = rows.widgets().get(1);
        int donorTop = SLIDER_DOWN + DonorRows.ROW_PITCH;
        donorSlider.setRectangle(SLIDER_WIDTH, ShareSlider.HEIGHT, SLIDER_X, donorTop);

        int below = SLIDER_DOWN + ShareSlider.HEIGHT;
        assertSame(rows.widgets().get(0), firstUnder(rows, ROW_MIDDLE_X, below), "the base");
        int donorBelow = donorTop + ShareSlider.HEIGHT;
        assertSame(donorSlider, firstUnder(rows, ROW_MIDDLE_X, donorBelow + 2), "the donor");
        assertNull(firstUnder(rows, ROW_MIDDLE_X, donorBelow + 3), "past the margin");
        assertInstanceOf(
                DonorRowWidget.class, firstUnder(rows, ROW_MIDDLE_X, SLIDER_DOWN - 1), "the name");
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

        DinoData released = model(atZero, drive(60)).withoutEmptyDonors();

        assertTrue(released.getEntityPercentages().isEmpty());
        assertEquals(100.0, released.getBasePercentage(), TOLERANCE);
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
        assertEquals(0.0, pushed.getBasePercentage(), TOLERANCE);
        assertEquals(50.0, pushed.getEntityPercentage(turtle()), TOLERANCE);
    }

    @Test
    void theBaseSliderChangesTheDonorsInProportion() {
        DinoData start = EditModel.withDonorShare(baseOnly(), turtle(), 20, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.WOLF), 10, GATES);

        DinoData lower = EditModel.withBaseShare(start, 40, GATES);

        assertEquals(40.0, lower.getBasePercentage(), TOLERANCE);
        assertEquals(40.0, lower.getEntityPercentage(turtle()), TOLERANCE);
        assertEquals(20.0, lower.getEntityPercentage(info(EntityTypes.WOLF)), TOLERANCE);
    }

    @Test
    void theBaseSliderStopsWhereTheLargestDonorReachesItsMaximum() {
        DinoData start = EditModel.withDonorShare(baseOnly(), turtle(), 20, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.WOLF), 10, GATES);

        assertEquals(25, EditModel.lowestBaseShare(start, GATES));
        DinoData lowest = EditModel.withBaseShare(start, 0, GATES);

        assertEquals(25.0, lowest.getBasePercentage(), TOLERANCE);
        assertEquals(50.0, lowest.getEntityPercentage(turtle()), TOLERANCE);
        assertEquals(25.0, lowest.getEntityPercentage(info(EntityTypes.WOLF)), TOLERANCE);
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
        assertEquals(100.0, sum, TOLERANCE);
        assertEquals(0.0, moved.getBasePercentage(), TOLERANCE);
    }

    @Test
    void theBaseSliderWithNoDonorStaysAtOneHundred() {
        assertEquals(100, EditModel.lowestBaseShare(baseOnly(), GATES));
        assertEquals(
                100.0,
                EditModel.withBaseShare(baseOnly(), 30, GATES).getBasePercentage(),
                TOLERANCE);
    }

    // Helpers.

    /** A page that only records the picker that a row opens. */
    private static final class PickingHost implements DonorRows.Host {
        private final EditModel model;
        private AnimalPicker.@Nullable Target opened;

        PickingHost(EditModel model) {
            this.model = model;
        }

        @Override
        public EditModel model() {
            return this.model;
        }

        @Override
        public void change(Object control, DinoData next) {
            // The test changes no share.
        }

        @Override
        public void release(Object control) {
            // The test lets go of no slider.
        }

        @Override
        public void dropLook() {
            // The test holds no look.
        }

        @Override
        public void openPicker(AnimalPicker.Target target) {
            this.opened = target;
        }
    }

    /**
     * The shown column of a page's model. A test has no font to place the column, so each row has
     * its text at y 0; the base's slider lies where {@link DonorRows#place} puts it for that row.
     */
    private static DonorRows shownRows(DonorRows.Host host) {
        DonorRows rows = new DonorRows(host);
        rows.show(host.model(), CHOICES, GATES);
        rows.setShown(true);
        rows.widgets().get(0).setRectangle(SLIDER_WIDTH, ShareSlider.HEIGHT, SLIDER_X, SLIDER_DOWN);
        return rows;
    }

    /** The row widget of a slot: the widgets list the sliders first, then the rows. */
    private static DonorRowWidget row(DonorRows rows, int slot) {
        return assertInstanceOf(DonorRowWidget.class, rows.widgets().get(DonorRows.SLOTS + slot));
    }

    /** The first widget in the screen's order that the pointer is over, as a click finds it. */
    private static @Nullable AbstractWidget firstUnder(DonorRows rows, int x, int y) {
        for (AbstractWidget widget : rows.widgets()) {
            if (widget.isMouseOver(x, y)) {
                return widget;
            }
        }
        return null;
    }

    /** A page that holds a looked-at base until a control drops it, as {@link EditPage} does. */
    private static final class LookingHost implements DonorRows.Host {
        private final DinoData server;
        private final List<DinoData> changes = new ArrayList<>();
        private final List<DinoData> sent = new ArrayList<>();
        private final DriveData drive = drive(100).withSample(dna(EntityTypes.DONKEY, 0.6));
        private DinoData candidate;
        private boolean lookHeld = true;

        LookingHost(DinoData server, DinoData look) {
            this.server = server;
            this.candidate = look;
        }

        @Override
        public EditModel model() {
            return DonorRowsTest.model(this.candidate, this.drive);
        }

        @Override
        public void change(Object control, DinoData next) {
            if (this.lookHeld) {
                dropLook();
                return;
            }
            this.changes.add(next);
            this.candidate = next;
        }

        @Override
        public void release(Object control) {
            this.sent.add(this.candidate);
        }

        @Override
        public void dropLook() {
            this.lookHeld = false;
            this.candidate = this.server;
        }

        @Override
        public void openPicker(AnimalPicker.Target target) {
            // The test opens no picker.
        }
    }

    private static MouseButtonEvent atPercent(int percent) {
        return new MouseButtonEvent(
                SLIDER_X + percent * SLIDER_WIDTH / 100.0, 2, new MouseButtonInfo(0, 0));
    }

    private static EditGates withDonorMaxShare(int donorMaxShare) {
        EditGates d = GATES;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                d.donorSlotThresholds(),
                donorMaxShare,
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                d.startingEditSlots(),
                d.specialSlotThresholds(),
                d.variationPercent(),
                d.morphChance(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance());
    }

    private static void assertLocked(DonorRows.Line line, int opensAt) {
        DonorRows.LockedLine locked = assertInstanceOf(DonorRows.LockedLine.class, line);
        assertEquals(opensAt, locked.opensAtPercent());
        assertEquals(Component.translatable(DonorRows.LOCKED_KEY), locked.label());
        assertEquals(Component.translatable(DonorRows.OPENS_AT_KEY, opensAt), locked.detail());
    }

    private static DonorRows.AddLine addLine(DinoData candidate) {
        for (DonorRows.Line line : lines(candidate, 100)) {
            if (line instanceof DonorRows.AddLine add) {
                return add;
            }
        }
        throw new AssertionError("no add row");
    }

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
