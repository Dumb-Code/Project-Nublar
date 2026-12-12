package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.junit.jupiter.api.Test;

/** The boxes of the wide Edit page ({@code drawEB} and {@code drawEA} of the approved mock-up). */
class EditLayoutTest {
    private static final ScreenRectangle FRAME =
            new ScreenRectangle(0, 0, SequencerFrameLayout.WIDE_WIDTH, SequencerFrameLayout.HEIGHT);

    @Test
    void everyBoxIsInsideTheWideFrame() {
        for (Map.Entry<String, ScreenRectangle> box : boxes().entrySet()) {
            assertTrue(
                    FRAME.encompasses(box.getValue()),
                    box.getKey() + " at " + box.getValue() + " is outside the 351 px frame");
        }
    }

    @Test
    void noTwoPartsOfThePageCross() {
        List<ScreenRectangle> parts =
                List.of(
                        EditLayout.rowColumn(),
                        EditLayout.previewBox(false),
                        EditLayout.effectPanel(),
                        EditLayout.riskStrip());
        for (int i = 0; i < parts.size(); i++) {
            for (int j = i + 1; j < parts.size(); j++) {
                assertFalse(
                        parts.get(i).overlaps(parts.get(j)),
                        parts.get(i) + " crosses " + parts.get(j));
            }
        }
    }

    @Test
    void thePreviewTakesThePanelsSpaceWhenNoPanelIsOpen() {
        ScreenRectangle panel = EditLayout.panelBox();
        ScreenRectangle narrowPreview = EditLayout.previewBox(true);
        ScreenRectangle widePreview = EditLayout.previewBox(false);

        assertEquals(118, narrowPreview.width());
        assertEquals(236, widePreview.width());
        assertFalse(narrowPreview.overlaps(panel), "the preview lies under the open panel");
        assertEquals(panel.right(), widePreview.right());
        assertEquals(narrowPreview.left(), widePreview.left());
    }

    private static Map<String, ScreenRectangle> boxes() {
        Map<String, ScreenRectangle> boxes = new LinkedHashMap<>();
        boxes.put("view switch", EditLayout.viewSwitch());
        boxes.put("row column", EditLayout.rowColumn());
        boxes.put("preview with a panel", EditLayout.previewBox(true));
        boxes.put("preview", EditLayout.previewBox(false));
        boxes.put("panel", EditLayout.panelBox());
        boxes.put("effect panel", EditLayout.effectPanel());
        boxes.put("risk strip", EditLayout.riskStrip());
        return boxes;
    }
}
