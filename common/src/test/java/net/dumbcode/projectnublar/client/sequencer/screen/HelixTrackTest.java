package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.sequencer.screen.HelixTrack.Run;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The DNA helix of the Sequence tab: its fill, the light on it, its read head and its sweep. */
class HelixTrackTest {
    private static final double FRAME = 1 / 60.0;

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    private static HelixTrack track(double progress, Run run) {
        HelixTrack track = new HelixTrack();
        track.step(0, progress, run);
        return track;
    }

    private static List<Slice> light(HelixTrack track) {
        List<Slice> slices = new ArrayList<>();
        track.forEachLight((x, width, alpha) -> slices.add(new Slice(x, width, alpha)));
        return slices;
    }

    @Test
    void theFillFollowsTheProgress() {
        assertEquals(0, track(0, Run.NONE).litWidth());
        assertEquals(101, track(0.42, Run.RUNNING).litWidth());
        assertEquals(241, track(1, Run.RUNNING).litWidth());
    }

    @Test
    void aNewValueMovesInAShortTime() {
        HelixTrack track = track(0.4, Run.RUNNING);

        track.step(0.02, 0.6, Run.RUNNING);
        assertTrue(track.litWidth() > 96 && track.litWidth() < 144, "width " + track.litWidth());
        track.step(0.3, 0.6, Run.RUNNING);
        assertEquals(144, track.litWidth());
    }

    @Test
    void theLightIsInFivePixelSlicesInsideTheLitPart() {
        HelixTrack track = track(0.42, Run.RUNNING);
        boolean flows = false;
        for (int frame = 1; frame <= 120; frame++) {
            track.step(frame * FRAME, 0.42, Run.RUNNING);
            for (Slice slice : light(track)) {
                boolean cutAtTheEdge = slice.x() + slice.width() == 101;
                assertTrue(slice.width() == 5 || cutAtTheEdge, slice.toString());
                assertTrue(slice.x() >= 0 && slice.x() + slice.width() <= 101, slice.toString());
                assertTrue(slice.alpha() > 0 && slice.alpha() <= 0.6F, slice.toString());
                flows |= slice.x() < 80;
            }
        }
        assertTrue(flows, "light flows along the lit part");
    }

    @Test
    void theNewestRungsFlashAndTheReadHeadSitsAtTheFillEdge() {
        HelixTrack track = track(0.42, Run.RUNNING);

        List<Slice> slices = light(track);
        assertTrue(slices.contains(new Slice(96, 5, 0.6F)), slices.toString());
        assertTrue(slices.contains(new Slice(91, 5, 0.4F)), slices.toString());
        assertTrue(slices.contains(new Slice(86, 5, 0.2F)), slices.toString());
        assertTrue(track.showsReadHead());
        assertEquals(101, track.readHeadX());
        assertFalse(track(1, Run.RUNNING).showsReadHead(), "a full helix has no edge to read");
        assertFalse(track(0, Run.RUNNING).showsReadHead(), "nothing is lit yet");
    }

    @Test
    void theHelixIsDarkWithoutASampleAndKeepsItsProgress() {
        HelixTrack track = track(0.42, Run.RUNNING);
        assertEquals(101, track.litWidth());
        assertFalse(light(track).isEmpty());
        track.finish(0);
        track.step(FRAME, 0.42, Run.EMPTY);
        assertEquals(0, track.litWidth());
        assertFalse(track.showsReadHead());
        assertEquals(List.of(), light(track));
        track.step(2 * FRAME, 0.42, Run.RUNNING);
        assertEquals(101, track.litWidth());
        assertFalse(light(track).isEmpty());
    }

    @Test
    void withNoRunThereIsNoLight() {
        assertEquals(List.of(), light(track(0.42, Run.NONE)));
        assertFalse(track(0.42, Run.NONE).showsReadHead());
        assertEquals(List.of(), light(track(1, Run.EMPTY)), "an old result does not sweep");
    }

    @Test
    void theEndOfARunSweepsOnceOverTheFullHelix() {
        HelixTrack track = track(0.99, Run.RUNNING);
        track.finish(10);

        int reached = 0;
        for (int frame = 1; frame < 48; frame++) {
            // The next sample runs already: the sweep still crosses a full helix.
            track.step(10 + frame * FRAME, 0.02, Run.RUNNING);
            assertEquals(241, track.litWidth());
            assertFalse(track.showsReadHead());
            for (Slice slice : light(track)) {
                assertTrue(slice.x() >= 0 && slice.x() + slice.width() <= 241, slice.toString());
                reached = Math.max(reached, slice.x());
            }
        }
        assertTrue(reached > 230, "the sweep reached " + reached);

        track.step(10.9, 1, Run.NONE);
        assertEquals(List.of(), light(track), "one sweep, then it ends");
    }

    @Test
    void withReducedMotionTheHelixFillsWithNoLightAndNoSweep() {
        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        HelixTrack track = track(0.4, Run.RUNNING);

        track.step(0.1, 0.42, Run.RUNNING);
        assertEquals(101, track.litWidth(), "a new value shows at once");
        assertEquals(List.of(), light(track));
        assertTrue(track.showsReadHead(), "the read head marks the edge with no motion");
        track.finish(1);
        track.step(1.1, 0, Run.NONE);
        assertEquals(0, track.litWidth());
        assertEquals(List.of(), light(track));
    }

    @Test
    void theTipGivesTheSecondsLeftAndThePercent() {
        assertEquals(13, HelixTrack.percent(130));
        assertEquals(13, HelixTrack.percent(139), "rounded down");
        assertEquals(100, HelixTrack.percent(1_000));
        HelixTrack track = new HelixTrack();

        assertEquals(List.of(9, 13), tipNumbers(track.tooltip(0, 0, 130, 9)));
        assertEquals(List.of(0, 100), tipNumbers(track.tooltip(0, 0, 1_000, 0)), "a held run");
        assertEquals(
                List.of(60, 0, 0),
                tipNumbers(track.tooltip(0, 0, 0, 3_600)),
                "the first seconds of a run of one hour");
    }

    /** Returns the numbers that a text under the pointer shows. */
    private static List<Object> tipNumbers(Component tip) {
        assertNotNull(tip);
        return List.of(((TranslatableContents) tip.getContents()).getArgs());
    }

    @Test
    void theTextUnderThePointerIsTheSameObjectUntilANumberChanges() {
        HelixTrack track = new HelixTrack();
        track.place(56, 152);

        Component text = track.tooltip(60, 160, 130, 9);
        assertNotNull(text);
        assertSame(text, track.tooltip(70, 155, 135, 9), "still 9 s and 13 %");
        assertNotSame(text, track.tooltip(60, 160, 140, 9), "14 %");
        assertNull(track.tooltip(55, 160, 130, 9), "left of the helix");
        assertNull(track.tooltip(60, 171, 130, 9), "below the helix");
        assertNull(track.tooltip(60, 160, 0, 0), "no run");
    }

    /** One drawn slice of light, from the left edge of the helix. */
    private record Slice(int x, int width, float alpha) {}
}
