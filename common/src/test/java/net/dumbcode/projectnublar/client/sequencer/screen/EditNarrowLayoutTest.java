package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Edit tab at the frame boundary, including the panels that replace parts of each view. */
class EditNarrowLayoutTest {
    private static final ScreenRectangle FRAME = new ScreenRectangle(0, 0, 320, 199);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theLineEndsAtThePreview() {
        for (boolean narrow : new boolean[] {true, false}) {
            EditLayout layout = EditLayout.forFrame(narrow);
            assertEquals(layout.preview.left(), 96 + EditPage.subLineWidth(layout));
        }
    }

    @Test
    void bothViewsFitBelowTheTabsWithAndWithoutTheSidePanel() {
        EditLayout layout = EditLayout.forFrame(true);
        assertEquals(new ScreenRectangle(105, 33, 205, 91), layout.preview);
        assertEquals(new ScreenRectangle(201, 33, 109, 91), layout.picker);
        assertEquals(new ScreenRectangle(105, 135, 205, 43), layout.effects);
        assertEquals(new ScreenRectangle(9, 186, 236, 9), layout.risk);
        assertTrue(layout.labels.top() >= 19);
        ScreenRectangle rows = EditLayout.rowColumn();
        checkParts(layout.labels, rows, layout.preview, layout.effects, layout.risk);
        checkParts(
                layout.labels,
                rows,
                layout.besidePanel,
                layout.picker,
                layout.effects,
                layout.risk);
        GeneGrid grid = new GeneGrid(ignored -> {});
        grid.place(0, 0, new TestFont(), ContrastLevel.STANDARD);
        checkParts(layout.labels, grid.getRectangle(), layout.preview, layout.effects, layout.risk);
        checkParts(
                layout.labels,
                grid.getRectangle(),
                layout.besidePanel,
                layout.genePanel,
                layout.effects,
                layout.risk);
        assertEquals(layout.picker.left(), layout.besidePanel.right());
        assertTrue(layout.effects.encompasses(layout.swap));
    }

    @Test
    void phenotypeStaysOnTheLeftAndColourAndInspectKeepTheirOwnRooms() {
        EditLayout layout = EditLayout.forFrame(true);
        assertEquals(new ScreenRectangle(9, 41, 94, 137), layout.layers);
        checkParts(
                layout.labels,
                layout.back,
                layout.layers,
                layout.preview,
                layout.effects,
                layout.risk);
        checkParts(EditLayout.colourWindow(), layout.besideColour);
        checkParts(layout.inspect, layout.risk);
        assertTrue(layout.colourPicture.encompasses(layout.preview));
        assertTrue(layout.colourPicture.encompasses(layout.besideColour));
        assertTrue(FRAME.encompasses(layout.colourPicture));

        // With the colour window closed, a pending try still has a badge and Apply.
        for (int width : new int[] {320, 351}) {
            EditLayout current = EditLayout.forFrame(SequencerFrameLayout.isNarrow(width));
            ScreenRectangle frame = new ScreenRectangle(0, 0, width, SequencerFrameLayout.HEIGHT);
            checkOutside(frame, current.preview, current.outsideRoom(false, false));
            checkOutside(frame, current.besidePanel, current.outsideRoom(false, true));
            checkOutside(frame, current.inspect, current.outsideRoom(true, true));
        }
    }

    private static void checkOutside(
            ScreenRectangle frame, ScreenRectangle expected, ScreenRectangle room) {
        assertEquals(expected, room);
        var apply = new ColourControl.ChipButton(Component.literal("Apply"), 3, () -> {});
        // A long translation uses all the available space beside Apply.
        ScreenRectangle badge = ColourControl.placeOutside(room, 0, 0, apply, frame.width());
        ScreenRectangle button = apply.getRectangle();
        assertEquals(36, button.width());
        assertEquals(11, button.height());
        assertTrue(badge.width() > 0);
        assertEquals(button.height(), badge.height());
        assertTrue(frame.encompasses(button));
        assertTrue(frame.encompasses(badge));
        assertTrue(room.encompasses(button));
        assertTrue(room.encompasses(badge));
        assertFalse(badge.overlaps(button));
    }

    @Test
    void thePickerResizesItsScrollAreaAndTheWideLayoutReturnsAt351() {
        AnimalPicker picker = new AnimalPicker(ignored -> {}, () -> {}, () -> {});
        var target = new AnimalPicker.ForNewDonor();
        picker.place(EditLayout.panelBox(), ContrastLevel.STANDARD);
        var donors = new DonorChoices(AnimalPickerTest.pool());
        picker.open(target, new DinoData(), donors, 0, new TestFont());
        for (int width : new int[] {351, 320, 350, 351}) {
            EditLayout layout = EditLayout.forFrame(SequencerFrameLayout.isNarrow(width));
            picker.place(layout.picker, ContrastLevel.STANDARD);
            assertTrue(picker.isOpen());
            assertEquals(target, picker.target());
            assertEquals(width < 351 ? 72 : 79, picker.getHeight());
            assertTrue(layout.picker.encompasses(picker.getRectangle()));
            if (width == 351) {
                assertEquals(EditLayout.previewBox(false), layout.preview);
                assertEquals(EditLayout.panelBox(), layout.picker);
                assertEquals(EditLayout.viewSwitch(), layout.labels);
                assertEquals(EditLayout.colourPreviewBox(), layout.besideColour);
            }
        }
    }

    @Test
    void placingTheAdvancedControlsAgainKeepsThePickAndPendingColours() {
        Font font = new TestFont();
        ViewSwitch views = new ViewSwitch();
        TextButton advanced = (TextButton) views.widgets().getLast();
        Component full = Component.literal("Advanced gene editing");
        advanced.setMessage(full);
        views.setShown(true);
        GeneGrid grid = new GeneGrid(ignored -> {});
        var genome = GeneGridTest.genome();
        var model = GeneGridTest.model(100, genome);
        var gene = GeneGridTest.bar("gender");
        views.place(0, 0, font, EditLayout.forFrame(false));
        views.snapTo(ViewSwitch.View.ADVANCED);
        grid.show(model);
        grid.pick(gene);
        ColourTry pending = new ColourTry();
        var colours = Map.of(new VariantLayer("sorna", "base"), LayerColour.of(0xFF0000));
        pending.set(colours, genome);
        for (boolean narrow : new boolean[] {true, false}) {
            EditLayout layout = EditLayout.forFrame(narrow);
            views.place(0, 0, font, layout);
            grid.place(0, 0, font, ContrastLevel.STANDARD);
            grid.show(model);
            pending.follow(genome);
            assertEquals(ViewSwitch.View.ADVANCED, views.view());
            assertTrue(advanced.text().shown().getString().endsWith("…"));
            assertEquals(full, views.tooltip(advanced.getX() + 4, advanced.getY() + 4));
            assertEquals(gene, grid.picked());
            assertEquals(colours, pending.colours(genome));
            assertTrue(genome.layerColours().isEmpty());
            for (var label : views.widgets()) {
                assertTrue(layout.labels.encompasses(label.getRectangle()));
            }
        }
    }

    @Test
    void thePreviewYieldsThePanelImmediatelyAndRefitsTextOnlyAtTheEnds() {
        EditLayout layout = EditLayout.forFrame(true);
        assertEquals(201, layout.hitRight(false, true, 310));
        assertEquals(310, layout.hitRight(false, false, 310));
        assertEquals(312, layout.hitRight(true, true, 312));
        assertEquals(96, layout.textRoom(false, true, 310));
        assertEquals(96, layout.textRoom(false, false, 309));
        assertEquals(205, layout.textRoom(false, false, 310));
        assertEquals(304, layout.textRoom(true, true, 312));
    }

    private static void checkParts(ScreenRectangle... parts) {
        for (int i = 0; i < parts.length; i++) {
            assertTrue(FRAME.encompasses(parts[i]), parts[i].toString());
            for (int j = 0; j < i; j++) {
                assertFalse(parts[i].overlaps(parts[j]), parts[i] + " crosses " + parts[j]);
            }
        }
    }

    /** Fixed advances for placement without loading the game's glyphs. */
    static final class TestFont extends Font {
        TestFont() {
            super(null);
        }

        @Override
        public int width(FormattedText text) {
            return text.getString().length() * 6;
        }

        @Override
        public int width(String text) {
            return text.length() * 6;
        }
    }
}
