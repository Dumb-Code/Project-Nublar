package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisLayout.Tank;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.junit.jupiter.api.Test;

/** The places in the approved picture and the room for the English texts at both widths. */
class SynthesisLayoutTest {
    private static final SynthesisLayout WIDE = new SynthesisLayout(false);
    private static final SynthesisLayout NARROW = new SynthesisLayout(true);
    private static final List<SynthesisLayout> FRAMES = List.of(WIDE, NARROW);

    @Test
    void theWideFrameHasThePlacesOfThePageArt() {
        assertGroup(WIDE, Tank.WATER, 8, 67, 48, 36, 98);
        assertGroup(WIDE, Tank.SUGAR, 8, 137, 48, 106, 98);
        assertGroup(WIDE, Tank.BONE_MATTER, 244, 67, 284, 36, 98);
        assertGroup(WIDE, Tank.PLANT_MATTER, 244, 137, 284, 106, 98);
        assertEquals(new ScreenRectangle(111, 36, 128, 128), WIDE.embryo());
        assertEquals(new ScreenRectangle(140, 20, 70, 12), WIDE.begin());
        assertEquals(new ScreenRectangle(128, 168, 18, 18), WIDE.input());
        assertEquals(new ScreenRectangle(204, 168, 18, 18), WIDE.output());
        assertEquals(new ScreenRectangle(159, 171, 33, 11), WIDE.arrow());
        assertEquals(new ScreenRectangle(4, 21, 343, 162), WIDE.motionArea());
        assertEquals(175, WIDE.centreX());
        assertEquals(343, WIDE.riskRight());
        assertEquals(0, WIDE.riskOffset());
    }

    @Test
    void theNarrowFrameKeepsTheUpgradeWellsAndMovesTheCentreStrip() {
        assertGroup(NARROW, Tank.WATER, 8, 67, 42, 36, 86);
        assertGroup(NARROW, Tank.SUGAR, 8, 137, 42, 106, 86);
        assertGroup(NARROW, Tank.BONE_MATTER, 226, 67, 260, 36, 86);
        assertGroup(NARROW, Tank.PLANT_MATTER, 226, 137, 260, 106, 86);
        assertEquals(new ScreenRectangle(95, 36, 128, 128), NARROW.embryo());
        assertEquals(new ScreenRectangle(132, 20, 70, 12), NARROW.begin());
        assertEquals(new ScreenRectangle(112, 168, 18, 18), NARROW.input());
        assertEquals(new ScreenRectangle(188, 168, 18, 18), NARROW.output());
        assertEquals(new ScreenRectangle(143, 171, 33, 11), NARROW.arrow());
        assertEquals(new ScreenRectangle(4, 21, 312, 162), NARROW.motionArea());
        assertEquals(159, NARROW.centreX());
        assertEquals(312, NARROW.riskRight());
        assertEquals(-31, NARROW.riskOffset());
        for (SynthesisLayout layout : FRAMES) {
            assertEquals(new ScreenRectangle(8, 155, 98, 24), layout.upgrades());
            assertEquals(new ScreenRectangle(64, 158, 18, 18), layout.chipWell());
            assertEquals(new ScreenRectangle(85, 158, 18, 18), layout.tankWell());
            assertEquals(187, layout.countdownTop());
            assertEquals(22, layout.riskTop());
        }
    }

    private static void assertGroup(
            SynthesisLayout layout, Tank tank, int x, int y, int wellX, int wellY, int width) {
        assertEquals(new ScreenRectangle(x, y, width, 10), layout.track(tank));
        assertEquals(new ScreenRectangle(x + 1, y + 1, width - 2, 8), layout.fill(tank));
        assertEquals(new ScreenRectangle(wellX, wellY, 18, 18), layout.well(tank));
        assertEquals(y - 10, layout.nameTop(tank));
        assertEquals(y - 10, layout.amountTop(tank, false));
        assertEquals(y + 13, layout.amountTop(tank, true));
    }

    @Test
    void thePartsThatMustBeApartAreApart() {
        for (SynthesisLayout layout : FRAMES) {
            List<ScreenRectangle> boxes = boxes(layout);
            for (int i = 0; i < boxes.size(); i++) {
                for (int j = i + 1; j < boxes.size(); j++) {
                    ScreenRectangle a = boxes.get(i);
                    ScreenRectangle b = boxes.get(j);
                    assertFalse(a.intersects(b), () -> a + " crosses " + b);
                }
            }
            assertFalse(messageClip(layout).intersects(layout.upgrades()));
        }
    }

    private static List<ScreenRectangle> boxes(SynthesisLayout layout) {
        List<ScreenRectangle> boxes = new ArrayList<>();
        for (Tank tank : Tank.values()) {
            ScreenRectangle bar = layout.track(tank);
            int width =
                    switch (tank) {
                        case WATER -> 28;
                        case SUGAR -> 30;
                        case BONE_MATTER -> 60;
                        case PLANT_MATTER -> 61;
                    };
            boolean below = layout.amountBelow(tank, width, tank == Tank.WATER ? 28 : 35);
            int bottom = Math.max(bar.bottom() + 1, layout.amountTop(tank, below) + 9);
            int top = layout.well(tank).top();
            ScreenRectangle group = new ScreenRectangle(bar.left(), top, bar.width(), bottom - top);
            assertTrue(group.encompasses(layout.well(tank)));
            assertTrue(group.encompasses(bar));
            boxes.add(group);
        }
        boxes.add(new ScreenRectangle(layout.status().left(), layout.status().top(), 124, 11));
        boxes.add(layout.begin());
        boxes.add(new ScreenRectangle(layout.riskRight() - 93, layout.riskTop() - 2, 93, 16));
        boxes.add(layout.upgrades());
        ScreenRectangle input = layout.input();
        ScreenRectangle syringes =
                new ScreenRectangle(
                        input.left(),
                        input.top(),
                        layout.output().right() - input.left(),
                        layout.countdownTop() + 9 - input.top());
        assertTrue(syringes.encompasses(layout.arrow()));
        assertTrue(syringes.encompasses(layout.output()));
        assertTrue(
                syringes.encompasses(
                        new ScreenRectangle(layout.centreX() - 17, layout.countdownTop(), 34, 9)));
        boxes.add(syringes);
        return boxes;
    }

    @Test
    void everyPartIsInsideItsFrame() {
        for (SynthesisLayout layout : FRAMES) {
            ScreenRectangle frame = new ScreenRectangle(0, 0, layout.narrow() ? 320 : 351, 199);
            for (ScreenRectangle part : boxes(layout)) {
                assertTrue(frame.encompasses(part), part::toString);
            }
            assertTrue(frame.encompasses(layout.embryo()));
            assertTrue(frame.encompasses(layout.motionArea()));
            assertTrue(frame.encompasses(messageClip(layout)));
            assertTrue(layout.upgrades().encompasses(layout.chipWell()));
            assertTrue(layout.upgrades().encompasses(layout.tankWell()));
        }
    }

    @Test
    void theLongestEnglishStatusTextEndsBeforeBeginInBothFrames() {
        for (SynthesisLayout layout : FRAMES) {
            assertEquals(6, layout.status().left());
            assertEquals(20, layout.status().top());
            assertEquals(layout.narrow() ? 106 : 114, layout.statusTextWidth());
            assertTrue(layout.status().left() + 18 + 106 <= layout.begin().left() - 2);
        }
    }

    @Test
    void theAmountsOfPlantMatterAndBoneMatterGoUnderTheirBars() {
        for (SynthesisLayout layout : FRAMES) {
            assertTrue(layout.amountBelow(Tank.PLANT_MATTER, 61, 35));
            assertTrue(layout.amountBelow(Tank.BONE_MATTER, 60, 35));
        }
    }

    @Test
    void anAmountStaysBesideANameThatLeavesFourPixels() {
        assertFalse(WIDE.amountBelow(Tank.PLANT_MATTER, 57, 35));
        assertTrue(WIDE.amountBelow(Tank.PLANT_MATTER, 58, 35));
        assertFalse(NARROW.amountBelow(Tank.BONE_MATTER, 45, 35));
        assertTrue(NARROW.amountBelow(Tank.BONE_MATTER, 46, 35));
    }

    @Test
    void waterAndSugarNeverGoUnderTheirBars() {
        for (SynthesisLayout layout : FRAMES) {
            assertFalse(layout.amountBelow(Tank.WATER, 100, 28));
            assertFalse(layout.amountBelow(Tank.SUGAR, 100, 35));
        }
    }

    @Test
    void theRiskSummaryHasRoomForTheLongestEnglishText() {
        assertEquals(108, NARROW.riskRight() - NARROW.begin().right() - 2);
        for (SynthesisLayout layout : FRAMES) {
            assertTrue(layout.riskRight() - 93 >= layout.begin().right() + 2);
        }
    }

    @Test
    void theUpgradesTextHasFortyNinePixels() {
        assertEquals(new ScreenRectangle(13, 163, 49, 9), WIDE.upgradesText());
        assertEquals(WIDE.upgradesText(), NARROW.upgradesText());
        assertEquals(2, WIDE.chipWell().left() - WIDE.upgradesText().right());
    }

    @Test
    void theMessageClipEndsAtTheTopOfTheUpgradesBox() {
        for (SynthesisLayout layout : FRAMES) {
            assertEquals(136, layout.messageTop());
            assertEquals(155, messageClip(layout).bottom());
            assertEquals(layout.upgrades().top(), messageClip(layout).bottom());
        }
    }

    private static ScreenRectangle messageClip(SynthesisLayout layout) {
        int width = EventMessage.bodyWidth(112) + 4;
        return new ScreenRectangle(
                layout.centreX() - width / 2, layout.messageTop(), width, EventMessage.HEIGHT + 5);
    }
}
