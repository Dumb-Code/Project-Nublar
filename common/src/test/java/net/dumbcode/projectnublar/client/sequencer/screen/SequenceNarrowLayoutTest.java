package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The Sequence tab in the narrow frame (D317): the places of its parts, the list and the card in
 * one place, and what a resize keeps. The texts are measured as if every character was 6 px wide,
 * which is the width of most characters of the game's font.
 *
 * <p>The tests that compare the parts with each other leave out three parts on purpose:
 *
 * <ul>
 *   <li>The slot pop-up: it covers the dimmed page, and the parts under it take no input.
 *   <li>The linked-machine tabs: they are above the frame, where the page has no part.
 *   <li>The corner brackets of the card: in the mock-up they are 1 px around the card's panel, so
 *       they belong to its edge.
 * </ul>
 */
class SequenceNarrowLayoutTest {
    private static final double TOLERANCE = 1e-6;
    private static final ToIntFunction<String> SIX_PIXELS = text -> 6 * text.length();

    /** The width of "Isolated" in the game's font, and the room around it in its click box. */
    private static final int ISOLATED_WIDTH = 41;

    private static final int VIEW_LABEL_ROOM = 4;

    /** The smallest warning tab ("!…") in the game's font, and its height. */
    private static final int WARNING_TAB_WIDTH = 20;

    private static final int WARNING_TAB_HEIGHT = 20;

    /** The event message of the longest name of an animal and its variant. */
    private static final String LONGEST_MESSAGE = "+12.5% British Shorthair Cat DNA";

    /** The room of the event message's frame beside its text. */
    private static final int MESSAGE_ROOM = 16;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    private static DriveData drive(EntityType<?>... species) {
        DriveData drive = DriveData.EMPTY;
        for (EntityType<?> type : species) {
            DNAData sample = new DNAData();
            sample.setEntityType(type);
            sample.setDnaPercentage(0.5);
            drive = drive.withSample(sample);
        }
        return drive;
    }

    private static DriveData tenSpecies() {
        return drive(
                EntityTypes.BAT,
                EntityTypes.BEE,
                EntityTypes.CAT,
                EntityTypes.COW,
                EntityTypes.FOX,
                EntityTypes.FROG,
                EntityTypes.GOAT,
                EntityTypes.HORSE,
                EntityTypes.PIG,
                EntityTypes.WOLF);
    }

    private static void place(SpeciesList list, boolean narrow) {
        ScreenRectangle panel = new SequenceLayout(narrow).listPanel();
        list.place(panel.left() + 1, panel.top() + 1, narrow, ContrastLevel.STANDARD, SIX_PIXELS);
    }

    /** Every part of the tab with its box in a frame that starts at x 0, without the card. */
    private static Map<String, ScreenRectangle> parts(SequenceLayout layout) {
        boolean narrow = layout.narrow();
        Map<String, ScreenRectangle> parts = new LinkedHashMap<>();
        parts.put("drive slot", layout.driveBox());
        parts.put("input slot", layout.sampleBox());
        parts.put("helix", layout.helix());
        parts.put("leftover slot", layout.leftoverBox());
        int messageWidth = SIX_PIXELS.applyAsInt(LONGEST_MESSAGE) + MESSAGE_ROOM;
        parts.put(
                "event message",
                new ScreenRectangle(
                        layout.messageCentreX() - messageWidth / 2,
                        SequencePage.MESSAGE_TOP,
                        messageWidth,
                        EventMessage.HEIGHT));
        parts.put("list", layout.listPanel());
        parts.put(
                "Regular",
                new ScreenRectangle(
                        layout.regularRight() - 40 - VIEW_LABEL_ROOM,
                        19,
                        40 + VIEW_LABEL_ROOM,
                        TextButton.HEIGHT));
        int isolatedRight = layout.isolatedLeft() + ISOLATED_WIDTH + VIEW_LABEL_ROOM;
        parts.put(
                "Isolated",
                new ScreenRectangle(
                        layout.isolatedLeft(),
                        19,
                        isolatedRight - layout.isolatedLeft(),
                        TextButton.HEIGHT));
        parts.put(
                "status chip",
                new ScreenRectangle(
                        isolatedRight, 21, layout.chipRight() - isolatedRight, StatusChip.HEIGHT));
        for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
            parts.put(
                    "tab " + tab,
                    new ScreenRectangle(
                            SequencerFrameLayout.tabHitX(tab, narrow),
                            SequencerFrameLayout.TAB_HIT_TOP,
                            SequencerFrameLayout.TAB_HIT_WIDTH,
                            SequencerFrameLayout.TAB_HIT_HEIGHT));
        }
        return parts;
    }

    /** The labels under the three slots, "Drive", "DNA in" and "Leftover", each when it shows. */
    private static Map<String, ScreenRectangle> labels(SequenceLayout layout, int frameLeft) {
        Map<String, ScreenRectangle> labels = new LinkedHashMap<>();
        labels.put("Drive", label(layout, layout.driveBox(), 26, frameLeft));
        labels.put("DNA in", label(layout, layout.sampleBox(), 34, frameLeft));
        labels.put("Leftover", label(layout, layout.leftoverBox(), 45, frameLeft));
        return labels;
    }

    private static ScreenRectangle label(
            SequenceLayout layout, ScreenRectangle slot, int width, int frameLeft) {
        int middle = layout.labelMiddle(slot, width, frameLeft);
        return new ScreenRectangle(middle - width / 2, slot.top() + 24, width, 9);
    }

    private static void assertNoneCross(String window, Map<String, ScreenRectangle> parts) {
        List<String> crossings = new ArrayList<>();
        List<String> names = List.copyOf(parts.keySet());
        for (int i = 0; i < names.size(); i++) {
            for (int j = i + 1; j < names.size(); j++) {
                ScreenRectangle one = parts.get(names.get(i));
                ScreenRectangle other = parts.get(names.get(j));
                if (one.overlaps(other)) {
                    crossings.add(names.get(i) + " " + one + " x " + names.get(j) + " " + other);
                }
            }
        }
        assertEquals(List.of(), crossings, window);
    }

    @Test
    void thePlacesAreThoseOfTheMockUp() {
        SequenceLayout narrow = new SequenceLayout(true);

        assertEquals(new ScreenRectangle(8, 42, 21, 21), narrow.driveBox());
        assertEquals(new ScreenRectangle(8, 150, 21, 21), narrow.sampleBox());
        assertEquals(new ScreenRectangle(36, 152, 241, 19), narrow.helix());
        assertEquals(new ScreenRectangle(283, 150, 21, 21), narrow.leftoverBox());
        assertEquals(new ScreenRectangle(36, 42, 264, 102), narrow.listPanel());
        assertEquals(new ScreenRectangle(36, 37, 264, 108), narrow.cardPanel());
        assertEquals(309, narrow.chipRight());
        assertEquals(160, narrow.messageCentreX());
    }

    @Test
    void theWideLayoutIsBackAt351Pixels() {
        assertTrue(SequencerFrameLayout.isNarrow(350));
        SequenceLayout wide = new SequenceLayout(SequencerFrameLayout.isNarrow(351));

        assertFalse(wide.narrow());
        assertEquals(new ScreenRectangle(24, 150, 21, 21), wide.sampleBox());
        assertEquals(new ScreenRectangle(305, 150, 21, 21), wide.leftoverBox());
        assertEquals(new ScreenRectangle(36, 42, 150, 102), wide.listPanel());
        assertEquals(new ScreenRectangle(197, 37, 142, 108), wide.cardPanel());
        assertFalse(wide.listPanel().overlaps(wide.cardPanel()));
        assertEquals(340, wide.chipRight());
    }

    @Test
    void everyPartIsInsideTheNarrowFrame() {
        SequenceLayout narrow = new SequenceLayout(true);
        ScreenRectangle frame =
                new ScreenRectangle(
                        0, 0, SequencerFrameLayout.NARROW_WIDTH, SequencerFrameLayout.HEIGHT);
        Map<String, ScreenRectangle> parts = parts(narrow);
        parts.put("card", narrow.cardPanel());
        parts.putAll(labels(narrow, 0));

        parts.forEach((name, box) -> assertTrue(frame.encompasses(box), name + " " + box));
    }

    /** From the narrowest window to one with room for the bar and the tab beside the frame. */
    @Test
    void noTwoPartsCrossInAnyWindow() {
        for (int window = 320; window <= 420; window++) {
            boolean narrow = SequencerFrameLayout.isNarrow(window);
            SequenceLayout layout = new SequenceLayout(narrow);
            int screenLeft = (window - SequencerFrameLayout.WIDE_WIDTH) / 2;
            int frameLeft = SequencerFrameLayout.frameLeft(screenLeft, window);
            int frameRight = frameLeft + SequencerFrameLayout.frameWidth(window);
            Map<String, ScreenRectangle> parts = parts(layout);
            parts.putAll(labels(layout, frameLeft));
            parts.put(
                    "status bar",
                    new ScreenRectangle(
                            MachineScreen.statusBarLeft(frameLeft) - frameLeft,
                            0,
                            StatusBarWidget.WIDTH,
                            SequencerFrameLayout.HEIGHT));
            int tabLeft = MachineScreen.warningTabLeft(frameRight, window, WARNING_TAB_WIDTH);
            if (tabLeft < frameRight) {
                parts.put(
                        "warning tab",
                        new ScreenRectangle(
                                tabLeft - frameLeft,
                                SequencerFrameLayout.warningTabTop(narrow),
                                WARNING_TAB_WIDTH,
                                WARNING_TAB_HEIGHT));
            }

            assertNoneCross("window " + window + " with the list", parts);
            if (narrow) {
                // The card is 5 px higher than the list, and shows in its place.
                parts.remove("list");
            }
            parts.put("card", layout.cardPanel());
            assertNoneCross("window " + window + " with the card", parts);
        }
    }

    @Test
    void aLabelStaysUnderItsSlotWhenNothingIsInTheWay() {
        SequenceLayout wide = new SequenceLayout(false);

        assertEquals(19, wide.labelMiddle(wide.driveBox(), 26, 40));
        assertEquals(316, wide.labelMiddle(wide.leftoverBox(), 45, 40));
        assertEquals(22, wide.labelMiddle(wide.driveBox(), 26, 0), "right of the status bar");
    }

    @Test
    void theListFillsTheWidthAndTheCardTakesItsPlace() {
        SequenceLayout narrow = new SequenceLayout(true);
        SpeciesList list = new SpeciesList(() -> {});
        place(list, true);
        assertEquals(narrow.listPanel().width() - 2, list.getWidth());

        ListCardSwitch panels = new ListCardSwitch();
        panels.setNarrow(true);
        assertTrue(panels.showsList());
        assertFalse(panels.showsCard());

        panels.openCard(3);
        assertFalse(panels.showsList());
        assertTrue(panels.showsCard());
        assertEquals(narrow.listPanel().left(), narrow.cardPanel().left());
        assertEquals(narrow.listPanel().right(), narrow.cardPanel().right());
    }

    @Test
    void backGivesTheListAgainWithTheSamePlaceAndRow() {
        SpeciesList list = new SpeciesList(() -> {});
        place(list, true);
        list.show(tenSpecies(), SIX_PIXELS);
        list.select(list.rows().get(4));
        assertTrue(list.mouseScrolled(0, 0, 0, -2));
        ListCardSwitch panels = new ListCardSwitch();
        panels.setNarrow(true);

        panels.openCard(1);
        list.show(tenSpecies().withHatch(EntityTypes.FOX), SIX_PIXELS);
        panels.closeCard(2);

        assertTrue(panels.showsList());
        assertEquals(32, list.scroll().target(), TOLERANCE);
        assertSame(list.rows().get(4), list.selected());
    }

    /** {@code drawSeqN}: 12 px in 220 ms on the decelerate curve, in steps of half a pixel. */
    @Test
    void theCardSlidesInFromTheRightAndTheListFromTheLeft() {
        ListCardSwitch panels = new ListCardSwitch();
        panels.setNarrow(true);
        assertEquals(0, panels.slideOffset(9), "the list does not slide in with the screen");

        panels.openCard(10);
        assertEquals(12, panels.slideOffset(10));
        double part = Easing.EMPHASIZED_DECELERATE.apply(0.05 / 0.22);
        assertEquals((1 - part) * 12, panels.slideOffset(10.05), 0.25);
        assertEquals(0, panels.slideOffset(10.23));

        panels.closeCard(20);
        assertEquals(-12, panels.slideOffset(20));
        assertEquals(0, panels.slideOffset(20.23));
    }

    @Test
    void withReducedMotionTheCardAndTheListSwapAtOnce() {
        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        ListCardSwitch panels = new ListCardSwitch();
        panels.setNarrow(true);

        panels.openCard(10);
        assertTrue(panels.showsCard());
        assertEquals(0, panels.slideOffset(10));
        panels.closeCard(11);
        assertTrue(panels.showsList());
        assertEquals(0, panels.slideOffset(11));
    }

    @Test
    void aResizeAcross351PixelsKeepsTheRowAndTheScrollPlace() {
        SpeciesList list = new SpeciesList(() -> {});
        place(list, false);
        list.show(tenSpecies(), SIX_PIXELS);
        SpeciesRow fox = list.rows().get(4);
        list.select(fox);
        assertTrue(list.mouseScrolled(0, 0, 0, -3));

        place(list, true);
        assertSame(fox, list.selected());
        assertEquals(48, list.scroll().target(), TOLERANCE);
        place(list, false);
        assertEquals(148, list.getWidth());
        assertSame(fox, list.selected());
        assertEquals(48, list.scroll().target(), TOLERANCE);
    }

    @Test
    void theWideFrameShowsBothPanelsAndClosesTheCard() {
        ListCardSwitch panels = new ListCardSwitch();
        panels.setNarrow(true);
        panels.openCard(1);
        panels.setNarrow(true);
        assertTrue(panels.isCardOpen(), "a resize within the narrow widths keeps the card");

        panels.setNarrow(false);
        assertTrue(panels.showsList() && panels.showsCard());
        assertFalse(panels.isCardOpen());
        panels.openCard(2);
        assertFalse(panels.isCardOpen(), "the wide frame has no card in the place of the list");
    }

    @Test
    void aLongNameIsCutAndKeepsItsWholeText() {
        SpeciesRow row = new SpeciesRow("x", entry(EntityTypes.GLOW_SQUID));
        row.setPlaces(SpeciesRow.Places.NARROW);

        row.fit(SIX_PIXELS);
        assertNull(row.cutText(), "Glow Squid and Modern fit");
        row.fit(text -> 10 * text.length());
        Component cut = row.cutText();
        assertNotNull(cut);
        assertEquals("Glow Squid", cut.getString());
        assertSame(cut, row.cutText());
        row.fit(text -> 14 * text.length());
        assertEquals("Glow Squid\nModern", String.valueOf(text(row)));
    }

    private static String text(SpeciesRow row) {
        Component cut = row.cutText();
        return cut == null ? "" : cut.getString();
    }

    private static DriveData.Entry entry(EntityType<?> species) {
        DriveData drive = drive(species);
        DriveData.Entry entry = drive.entry(drive.ids().iterator().next());
        assertNotNull(entry);
        return entry;
    }

    /** D353: the squares leave their place of the mock-up only for a name that needs the room. */
    @Test
    void theSquaresOfALongGeneNameMoveRight() {
        assertEquals(82, rowOf("heat", 2, GeneRow.Places.WIDE).grid().x());

        // 16 characters: 4 + 96 + 2. The count "0/2" starts at 121.
        GeneRow moved = rowOf("stomach_capacity", 1, GeneRow.Places.WIDE);
        assertEquals(102, moved.grid().x());
        assertNull(moved.cutText());

        GeneRow full = rowOf("a_name_that_is_far_too_long", 2, GeneRow.Places.WIDE);
        assertEquals(139 - 18 - 4 - 10, full.grid().x(), "as far as the count allows");
        assertNotNull(full.cutText());

        assertEquals(162, rowOf("stomach_capacity", 2, GeneRow.Places.NARROW).grid().x());
    }

    /** Makes the fitted row of a gene, whose name has the length of its id. */
    private static GeneRow rowOf(String gene, int animals, GeneRow.Places places) {
        List<GeneProgress.Need> needs = new ArrayList<>();
        for (int i = 0; i < animals; i++) {
            needs.add(new GeneProgress.Need(Component.literal("Pig"), 0xFFFFFFFF, 0, 0));
        }
        Genes.Gene named = new Genes.Gene(gene, GeneGroup.CORE, GeneKind.NUMBER);
        GeneRow row = new GeneRow(new GeneProgress(named, needs));
        row.setPlaces(places);
        row.fit(SIX_PIXELS);
        return row;
    }
}
