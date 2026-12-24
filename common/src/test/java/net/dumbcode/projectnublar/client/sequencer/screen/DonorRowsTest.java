package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditForm;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationThunk;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

/**
 * The rows of the Edit tab's Basic view (F1.5 Task 16): the base row, the donor rows, the "+ Add
 * donor" row and the locked row with their texts, for drives with 49, 60, 80 and 100 % of the base
 * dinosaur, the share rules of the sliders, and the names, the percents and the × of the rows
 * (F1.5b Task 2). A unit test has no dinosaur of the mod, so the horse stands in as the base
 * species.
 */
class DonorRowsTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e016");
    private static final int CHOICES = 3;
    private static final double TOLERANCE = 1e-9;
    private static final int SLIDER_X = 12;
    private static final int SLIDER_WIDTH = 58;
    private static final int SLIDER_DOWN = 9;

    /** The tops of the base's name and of the first donor's, in a column placed at 0, 0. */
    private static final int BASE_Y = 32;

    private static final int DONOR_Y = 60;
    private static final int NAME_X = 21;
    private static final int BASE_MARK_WIDTH = 24;

    /** The width of "100%" in the vanilla font. */
    private static final int FULL_SHARE_WIDTH = 24;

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
        DinoData atTheFloor = mix(30, 20);
        DinoData tenAboveTheFloor = mix(30, 10);

        assertFalse(addLine(atTheFloor).canAdd(), "a third donor opens with the base at 50 %");
        assertTrue(
                addLine(tenAboveTheFloor).canAdd(),
                "a third donor stays closed with the base at 60 %");
    }

    /** One percent above the floor is enough for a new donor ({@link EditModel#withDonor}). */
    @Test
    void theAddRowStaysOpenWhileTheBaseIsAboveTheFloor() {
        assertTrue(addLine(mix(30, 19)).canAdd(), "the add row is closed with the base at 51 %");
        assertFalse(addLine(mix(30, 20)).canAdd(), "the add row is open with the base at 50 %");
    }

    /** Base 50, A 30, B 20: neither donor can grow, because the base is at its floor. */
    @Test
    void aDonorLineStopsWhereTheBaseReachesTheFloor() {
        List<DonorRows.Line> lines = lines(mix(30, 20), 100);

        assertEquals(30, donorLine(lines, EntityTypes.TURTLE).maximum());
        assertEquals(20, donorLine(lines, EntityTypes.WOLF).maximum());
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

        DinoData candidate = EditForm.of(legacy, GATES);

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

        DinoData candidate = EditForm.of(legacy, GATES);

        assertEquals(
                Map.of(
                        info(EntityTypes.WOLF),
                        18.0,
                        info(EntityTypes.CAT),
                        16.0,
                        info(EntityTypes.CHICKEN),
                        16.0),
                candidate.getEntityPercentages(),
                "the largest donor was lost");
        assertEquals(50.0, candidate.getBasePercentage(), TOLERANCE);
    }

    @Test
    void aNewDonorNeedsItsWholeFirstShareFromTheBaseOfTheMoment() {
        DinoData atTheFloor = mix(30, 20);
        assertSame(
                atTheFloor,
                EditModel.withDonor(atTheFloor, null, info(EntityTypes.PIG), GATES),
                "a donor joined with the base at its floor");

        EditGates lowMaximum = withDonorMaxShare(5);
        assertEquals(5, EditModel.newDonorShare(lowMaximum));
        DinoData added = EditModel.withDonor(mix(30, 15), null, info(EntityTypes.PIG), lowMaximum);
        assertEquals(5.0, added.getEntityPercentage(info(EntityTypes.PIG)), TOLERANCE);
        assertEquals(50.0, added.getBasePercentage(), TOLERANCE);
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
        DinoData candidate = mix(20, 20);

        assertEquals(30, donorLine(lines(candidate, 100), EntityTypes.TURTLE).maximum());
        DinoData pushed = EditModel.withDonorShare(candidate, turtle(), 50, GATES);
        assertEquals(50.0, pushed.getBasePercentage(), TOLERANCE);
        assertEquals(30.0, pushed.getEntityPercentage(turtle()), TOLERANCE);
    }

    @Test
    void theBaseSliderChangesTheDonorsInProportion() {
        DinoData start = EditModel.withDonorShare(baseOnly(), turtle(), 20, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.WOLF), 10, GATES);

        DinoData lower = EditModel.withBaseShare(start, 55, GATES);

        assertEquals(55.0, lower.getBasePercentage(), TOLERANCE);
        assertEquals(30.0, lower.getEntityPercentage(turtle()), TOLERANCE);
        assertEquals(15.0, lower.getEntityPercentage(info(EntityTypes.WOLF)), TOLERANCE);
    }

    @Test
    void theBaseSliderStopsWhereTheLargestDonorReachesItsMaximum() {
        DinoData start = EditModel.withDonorShare(baseOnly(), turtle(), 20, GATES);
        start = EditModel.withDonorShare(start, info(EntityTypes.WOLF), 10, GATES);

        EditGates mostThirty = withDonorMaxShare(30);
        assertEquals(55, EditModel.lowestBaseShare(start, mostThirty));
        DinoData lowest = EditModel.withBaseShare(start, 0, mostThirty);

        assertEquals(55.0, lowest.getBasePercentage(), TOLERANCE);
        assertEquals(30.0, lowest.getEntityPercentage(turtle()), TOLERANCE);
        assertEquals(15.0, lowest.getEntityPercentage(info(EntityTypes.WOLF)), TOLERANCE);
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
        assertEquals(50.0, moved.getBasePercentage(), TOLERANCE);
    }

    @Test
    void theBaseSliderWithNoDonorStaysAtOneHundred() {
        assertEquals(100, EditModel.lowestBaseShare(baseOnly(), GATES));
        assertEquals(
                100.0,
                EditModel.withBaseShare(baseOnly(), 30, GATES).getBasePercentage(),
                TOLERANCE);
    }

    // The place of the names and the percents (D926).

    @Test
    void noDinosaurAndNoDonorNameIsCut() {
        Map<String, Integer> dinosaurs =
                Map.of(
                        "Tyrannosaurus", 78,
                        "Brachiosaurus", 74,
                        "Dilophosaurus", 71,
                        "Velociraptor", 63,
                        "Triceratops", 60,
                        "Gallimimus", 46);
        Map<String, Integer> longestDonors =
                Map.of(
                        "Tropical Fish", 65,
                        "Cave Spider", 60,
                        "Polar Bear", 55,
                        "Mooshroom", 54,
                        "Pufferfish", 53,
                        "Glow Squid", 51);
        String baseName = base.getDescription().getString();
        String donorName = EntityTypes.TURTLE.getDescription().getString();

        dinosaurs.forEach((name, width) -> {
            DonorRows rows = placedRows(baseOnly(), Map.of(baseName, width));
            assertTrue(draw(rows, 0).texts.contains(new Text(baseName, NAME_X, BASE_Y)), name);
        });
        longestDonors.forEach((name, width) -> {
            DonorRows rows = placedRows(mix(10, 0), Map.of(donorName, width));
            assertTrue(draw(rows, 1).texts.contains(new Text(donorName, NAME_X, DONOR_Y)), name);
            assertNull(rows.tooltip(NAME_X, DONOR_Y), name + " shows a tooltip");
        });
    }

    /** The widest names that fit are 78 px for the base and 70 px for a donor. */
    @Test
    void aFocusedDonorRowWithALongNameGivesItsFullName() {
        String name = EntityTypes.TURTLE.getDescription().getString();
        DonorRows rows = placedRows(mix(10, 0), Map.of(name, 71));
        DonorRowWidget donor = row(rows, 1);
        donor.setFocused(true);
        assertTrue(donor.focusTip().text().getString().startsWith(name));
        assertSame(rows.tooltip(NAME_X, DONOR_Y), donor.focusTip().text());
        assertEquals(donor.getRectangle(), donor.focusTip().row());
        donor.setFocused(false);
        assertNull(donor.focusTip());
    }

    @Test
    void aNameThatIsTooLongIsCutAndShowsWholeInTheTooltip() {
        String baseName = base.getDescription().getString();
        String donorName = EntityTypes.TURTLE.getDescription().getString();
        DonorRows whole = placedRows(mix(10, 0), Map.of(baseName, 78, donorName, 70));
        assertTrue(draw(whole, 0).texts.contains(new Text(baseName, NAME_X, BASE_Y)));
        assertTrue(draw(whole, 1).texts.contains(new Text(donorName, NAME_X, DONOR_Y)));

        DonorRows rows = placedRows(mix(10, 0), Map.of(baseName, 79, donorName, 71));
        assertFalse(draw(rows, 0).texts.contains(new Text(baseName, NAME_X, BASE_Y)));
        assertFalse(draw(rows, 1).texts.contains(new Text(donorName, NAME_X, DONOR_Y)));
        assertTrue(rows.tooltip(NAME_X, BASE_Y).getString().startsWith(baseName));
        assertTrue(rows.tooltip(NAME_X, DONOR_Y).getString().startsWith(donorName));
    }

    @Test
    void theBaseMarkShowsOnlyWhenItFitsWhole() {
        Component name = base.getDescription();
        Component mark = Component.translatable(DonorRows.BASE_KEY);

        DonorRows gallimimus = placedRows(baseOnly(), Map.of(name.getString(), 46));
        Text shownMark = new Text(mark.getString(), NAME_X + 46 + 4, BASE_Y);
        assertTrue(draw(gallimimus, 0).texts.contains(shownMark), "Gallimimus has no mark");
        assertNull(gallimimus.tooltip(NAME_X, BASE_Y));

        DonorRows tyrannosaurus = placedRows(baseOnly(), Map.of(name.getString(), 78));
        assertTrue(
                draw(tyrannosaurus, 0).texts.stream()
                        .noneMatch(text -> text.value().startsWith(mark.getString())),
                "Tyrannosaurus has a mark");
        assertEquals(
                CommonComponents.joinForNarration(name, mark).getString(),
                tyrannosaurus.tooltip(NAME_X, BASE_Y).getString());

        assertTrue(DonorRowWidget.baseMarkFits(50, BASE_MARK_WIDTH));
        assertFalse(DonorRowWidget.baseMarkFits(51, BASE_MARK_WIDTH));
    }

    @Test
    void thePercentStandsAfterTheSliderAndNeverOnIt() {
        DonorRows rows = placedRows(baseOnly(), Map.of());
        AbstractWidget slider = rows.widgets().getFirst();

        assertEquals(SLIDER_X, slider.getX());
        assertEquals(86, slider.getWidth() + 4 + FULL_SHARE_WIDTH);
        int shareX = slider.getRight() + 4;
        assertEquals(shareX, DonorRowWidget.shareX(FULL_SHARE_WIDTH));
        assertTrue(draw(rows, 0).texts.contains(new Text("100%", shareX, BASE_Y + 10)));
        AbstractWidget under = firstUnder(placedRows(mix(10, 0), Map.of()), shareX, BASE_Y + 10);
        assertInstanceOf(DonorRowWidget.class, under, "the slider takes a press on the percent");
    }

    /** A font pack can draw a wider percent: it is cut before it reaches the slider's margin. */
    @Test
    void aWidePercentNeverReachesIntoTheGrabMarginOfTheSlider() {
        for (int width : new int[] {24, 25, 26, 28, 30}) {
            DonorRows rows = placedRows(mix(10, 0), Map.of("90%", width));
            Text percent =
                    draw(rows, 0).texts.stream()
                            .filter(text -> text.y() == BASE_Y + 10)
                            .findFirst()
                            .orElseThrow();

            assertInstanceOf(
                    DonorRowWidget.class,
                    firstUnder(rows, percent.x(), percent.y()),
                    "the slider takes a press on a percent of " + width + " px");
        }
    }

    // The × of a donor row (D926).

    @Test
    void theCrossBoxIsAtTheRightEndOfTheNameLine() {
        for (int x : new int[] {90, 99}) {
            for (int y : new int[] {-2, 0, 8}) {
                assertTrue(DonorRowWidget.isInCrossBox(x, y), x + ", " + y);
            }
        }
        assertFalse(DonorRowWidget.isInCrossBox(89, 0), "left of the box");
        assertFalse(DonorRowWidget.isInCrossBox(100, 0), "right of the row");
        assertFalse(DonorRowWidget.isInCrossBox(95, -3), "above the row");
        assertFalse(DonorRowWidget.isInCrossBox(95, SLIDER_DOWN), "on the slider's line");
    }

    @Test
    void theCrossIsDrawnOnEveryDonorRowWithNoPointer() {
        DonorRows rows = placedRows(mix(20, 10), Map.of());
        assertInstanceOf(DonorRows.AddLine.class, lines(mix(20, 10), 100).get(3));

        for (int slot : new int[] {1, 2}) {
            assertFalse(row(rows, slot).isHoveredOrFocused());
            int y = BASE_Y + slot * DonorRows.ROW_PITCH + 1;
            assertEquals(
                    List.of(
                            new Sprite(
                                    SequencerSprites.EDIT_ICON_CLOSE,
                                    93,
                                    y,
                                    5,
                                    5,
                                    ContrastLevel.STANDARD.dimText())),
                    crosses(rows, slot));
        }
        assertEquals(List.of(), crosses(rows, 0), "the base row has a cross");
        assertEquals(List.of(), crosses(rows, 3), "the add row has a cross");
    }

    @Test
    void thePointerOnTheCrossShowsRemoveInTheTooltip() {
        DonorRows rows = placedRows(mix(10, 0), Map.of());

        assertEquals(
                Component.translatable(DonorRows.REMOVE_KEY, EntityTypes.TURTLE.getDescription()),
                rows.tooltip(95, DONOR_Y));
        assertNull(rows.tooltip(89, DONOR_Y), "the name shows the tooltip of the cross");
    }

    @Test
    void theCrossChangesAndReleasesWithOneControl() {
        DinoData withWolf = EditModel.withDonorShare(baseOnly(), info(EntityTypes.WOLF), 40, GATES);
        RecordingHost host = new RecordingHost(withWolf);
        DonorRowWidget wolfRow = row(placedRows(host, Map.of()), 1);

        assertTrue(wolfRow.mouseClicked(pressAt(95, DONOR_Y), false));

        assertRemovedOnce(host, wolfRow);
    }

    @Test
    void deleteAndBackspaceRemoveTheDonorOfTheRow() {
        DinoData withWolf = EditModel.withDonorShare(baseOnly(), info(EntityTypes.WOLF), 40, GATES);
        for (int key : new int[] {InputConstants.KEY_DELETE, InputConstants.KEY_BACKSPACE}) {
            RecordingHost host = new RecordingHost(withWolf);
            DonorRows rows = placedRows(host, Map.of());

            assertFalse(row(rows, 0).keyPressed(new KeyEvent(key, 0, 0)), "the base row");
            assertEquals(List.of(), host.calls);
            assertTrue(row(rows, 1).keyPressed(new KeyEvent(key, 0, 0)));

            assertRemovedOnce(host, row(rows, 1));
        }
    }

    /** The game sends a held key as more presses: the second donor moves up and must stay. */
    @Test
    void aHeldKeyRemovesOneDonorUntilItIsLetGo() {
        for (int key : new int[] {InputConstants.KEY_DELETE, InputConstants.KEY_BACKSPACE}) {
            RecordingHost host = new RecordingHost(mix(20, 10));
            DonorRows rows = placedRows(host, Map.of());
            DonorRowWidget first = row(rows, 1);
            KeyEvent event = new KeyEvent(key, 0, 0);

            first.keyPressed(event);
            rows.show(host.model(), CHOICES, GATES);
            assertTrue(first.keyPressed(event), "the row lets a repeat through");
            assertTrue(first.keyPressed(event), "the row lets a repeat through");
            assertEquals(1, host.candidate.getEntityPercentages().size(), "after the hold");

            first.keyReleased(event);
            first.keyPressed(event);
            assertEquals(0, host.candidate.getEntityPercentages().size(), "after a new press");
        }
    }

    /** The release goes to the widget with the focus, so a row that lost it may miss it. */
    @Test
    void aRowThatLostTheFocusTakesTheNextPress() {
        RecordingHost host = new RecordingHost(mix(20, 10));
        DonorRows rows = placedRows(host, Map.of());
        DonorRowWidget first = row(rows, 1);
        KeyEvent event = new KeyEvent(InputConstants.KEY_DELETE, 0, 0);
        first.setFocused(true);
        first.keyPressed(event);
        rows.show(host.model(), CHOICES, GATES);

        first.setFocused(false);
        first.setFocused(true);
        first.keyPressed(event);

        assertEquals(0, host.candidate.getEntityPercentages().size());
    }

    /**
     * A press on the name opens the picker, and one on the × does not. The × goes through the mouse
     * dispatch; the name goes in after it, because the button's press sound needs a running client
     * ({@code F14dSequencerClientGameTest} clicks a donor's name in the game).
     */
    @Test
    void aPressOnTheNameOfADonorStillOpensThePicker() {
        RecordingHost named = new RecordingHost(mix(10, 0));
        row(placedRows(named, Map.of()), 1).onClick(pressAt(89, DONOR_Y), false);
        assertEquals(List.of(new AnimalPicker.ForSwap(turtle())), named.calls);

        RecordingHost crossed = new RecordingHost(mix(10, 0));
        assertTrue(row(placedRows(crossed, Map.of()), 1).mouseClicked(pressAt(90, DONOR_Y), false));
        assertEquals(List.of("dropLook", "change", "release"), crossed.calls);
    }

    @Test
    void theNarrationOfADonorRowNamesTheRemoval() {
        DonorRows rows = placedRows(mix(10, 0), Map.of());

        assertEquals(
                Component.translatable(DonorRows.REMOVE_KEY, EntityTypes.TURTLE.getDescription()),
                narration(row(rows, 1)).get(NarratedElementType.HINT));
        assertNull(narration(row(rows, 0)).get(NarratedElementType.HINT), "the base row");
    }

    // Helpers.

    /** Checks that the host got the three calls in order, with one control, and no donor stays. */
    private static void assertRemovedOnce(RecordingHost host, DonorRowWidget control) {
        assertEquals(List.of("dropLook", "change", "release"), host.calls);
        assertEquals(2, host.controls.size());
        assertSame(control, host.controls.get(0), "the control of the change");
        assertSame(control, host.controls.get(1), "the control of the release");
        assertTrue(host.candidate.getEntityPercentages().isEmpty());
        assertEquals(100.0, host.candidate.getBasePercentage(), TOLERANCE);
    }

    private static MouseButtonEvent pressAt(int x, int y) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0));
    }

    /** A mix of the base with turtle and wolf at these shares; a share of 0 adds no donor. */
    private static DinoData mix(int turtleShare, int wolfShare) {
        DinoData mix = EditModel.withDonorShare(baseOnly(), turtle(), turtleShare, GATES);
        return wolfShare == 0
                ? mix
                : EditModel.withDonorShare(mix, info(EntityTypes.WOLF), wolfShare, GATES);
    }

    private static DonorRows.DonorLine donorLine(List<DonorRows.Line> lines, EntityType<?> animal) {
        for (DonorRows.Line line : lines) {
            if (line instanceof DonorRows.DonorLine donor && donor.row().animal() == animal) {
                return donor;
            }
        }
        throw new AssertionError("no row of " + animal);
    }

    /** The shown column at 0, 0 with a drive of 100 %, in a font with these text widths. */
    private static DonorRows placedRows(DinoData candidate, Map<String, Integer> widths) {
        return placedRows(new RecordingHost(candidate), widths);
    }

    private static DonorRows placedRows(DonorRows.Host host, Map<String, Integer> widths) {
        DonorRows rows = new DonorRows(host);
        rows.place(0, 0, new RowFont(widths), ContrastLevel.STANDARD);
        rows.show(host.model(), CHOICES, GATES);
        rows.setShown(true);
        return rows;
    }

    /** Draws one row with no pointer on it. */
    private static RecordedDraw draw(DonorRows rows, int slot) {
        RecordedDraw draw = RecordedDraw.create();
        row(rows, slot).extractContents(draw, -1, -1, 0);
        return draw;
    }

    private static List<Sprite> crosses(DonorRows rows, int slot) {
        return draw(rows, slot).sprites.stream()
                .filter(sprite -> sprite.id().equals(SequencerSprites.EDIT_ICON_CLOSE))
                .toList();
    }

    private static Map<NarratedElementType, Component> narration(DonorRowWidget row) {
        Map<NarratedElementType, Component> parts = new EnumMap<>(NarratedElementType.class);
        row.updateWidgetNarration(
                new NarrationElementOutput() {
                    @Override
                    public void add(NarratedElementType type, Component contents) {
                        parts.put(type, contents);
                    }

                    @Override
                    public void add(NarratedElementType type, NarrationThunk<?> contents) {
                        throw new AssertionError("a row narrates components only");
                    }

                    @Override
                    public NarrationElementOutput nest() {
                        return this;
                    }
                });
        return parts;
    }

    /** A drawn text with its top left corner. */
    private record Text(String value, int x, int y) {}

    /** A whole drawn sprite. */
    private record Sprite(Identifier id, int x, int y, int width, int height, int colour) {}

    /** A font with given text widths: "Base" 24 wide, any other text 6 px for each letter. */
    private static final class RowFont extends Font {
        private final Map<String, Integer> widths;

        RowFont(Map<String, Integer> widths) {
            super(null);
            this.widths = widths;
        }

        @Override
        public int width(FormattedText text) {
            return width(text.getString());
        }

        @Override
        public int width(String text) {
            if (text.equals(Component.translatable(DonorRows.BASE_KEY).getString())) {
                return BASE_MARK_WIDTH;
            }
            return this.widths.getOrDefault(text, text.length() * 6);
        }
    }

    /** Graphics that keep the texts and the whole sprites in lists and draw nothing. */
    private static final class RecordedDraw extends GuiGraphicsExtractor {
        private List<Text> texts;
        private List<Sprite> sprites;

        /** Never runs: the vanilla constructor needs a running client. See {@link #create}. */
        private RecordedDraw(Minecraft minecraft, GuiRenderState state) {
            super(minecraft, state, 0, 0);
        }

        /** Returns graphics with no draw yet, made without the vanilla constructor. */
        static RecordedDraw create() {
            try {
                RecordedDraw draw =
                        (RecordedDraw)
                                ReflectionFactory.getReflectionFactory()
                                        .newConstructorForSerialization(
                                                RecordedDraw.class,
                                                Object.class.getDeclaredConstructor())
                                        .newInstance();
                draw.texts = new ArrayList<>();
                draw.sprites = new ArrayList<>();
                return draw;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("no recording graphics", e);
            }
        }

        @Override
        public void text(Font font, Component text, int x, int y, int colour, boolean shadow) {
            this.texts.add(new Text(text.getString(), x, y));
        }

        @Override
        public void blitSprite(
                RenderPipeline pipeline,
                Identifier sprite,
                int x,
                int y,
                int width,
                int height,
                int colour) {
            this.sprites.add(new Sprite(sprite, x, y, width, height, colour));
        }

        @Override
        public void blitSprite(
                RenderPipeline pipeline,
                Identifier sprite,
                int spriteWidth,
                int spriteHeight,
                int textureX,
                int textureY,
                int x,
                int y,
                int width,
                int height,
                int colour) {
            // A cut sprite, such as a row of the swatch: no test of the rows looks at it.
        }
    }

    /** A page that records each call of the column, and takes each changed candidate. */
    private static final class RecordingHost implements DonorRows.Host {
        private final List<Object> calls = new ArrayList<>();
        private final List<Object> controls = new ArrayList<>();
        private DinoData candidate;

        RecordingHost(DinoData candidate) {
            this.candidate = candidate;
        }

        @Override
        public EditModel model() {
            return DonorRowsTest.model(this.candidate, drive(100));
        }

        @Override
        public void change(Object control, DinoData next) {
            this.calls.add("change");
            this.controls.add(control);
            this.candidate = next;
        }

        @Override
        public void release(Object control) {
            this.calls.add("release");
            this.controls.add(control);
        }

        @Override
        public void dropLook() {
            this.calls.add("dropLook");
        }

        @Override
        public void openPicker(AnimalPicker.Target target) {
            this.calls.add(target);
        }
    }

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
