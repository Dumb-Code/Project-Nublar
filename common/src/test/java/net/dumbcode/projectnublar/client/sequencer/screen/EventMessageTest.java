package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The event message of the Sequence tab (decision 14): the screen writes "+4% Velociraptor DNA"
 * from the drive data before and after a slot update, and one message shows at a time.
 */
class EventMessageTest {
    private static final Identifier FRAME =
            Identifier.fromNamespaceAndPath("projectnublar", "sequencer/message_frame");
    private static final Identifier ACCENT =
            Identifier.fromNamespaceAndPath("projectnublar", "sequencer/message_accent");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    private static DNAData sample(EntityType<?> type, double fraction) {
        DNAData data = new DNAData();
        data.setEntityType(type);
        data.setDnaPercentage(fraction);
        return data;
    }

    @Test
    void anEntryThatGrewByFourPercentMakesAMessage() {
        DriveData before = DriveData.EMPTY.withSample(sample(EntityTypes.COW, 0.25));
        DriveData after = before.withSample(sample(EntityTypes.COW, 0.04));

        SequenceTabRules.DriveGain gain = SequenceTabRules.gain(before, after);

        assertNotNull(gain);
        assertEquals(new DriveData.Entry(EntityTypes.COW, null, 2_900), gain.entry());
        assertEquals(400, gain.gainedHundredths());
        assertEquals("4", SequenceTabRules.percentText(gain.gainedHundredths()));
    }

    @Test
    void aNewEntryMakesAMessage() {
        DriveData before = DriveData.EMPTY.withSample(sample(EntityTypes.COW, 0.25));
        DriveData after = before.withSample(sample(EntityTypes.PIG, 0.125));

        assertEquals(
                new SequenceTabRules.DriveGain(
                        new DriveData.Entry(EntityTypes.PIG, null, 1_250), 1_250),
                SequenceTabRules.gain(before, after));
        assertEquals("12.5", SequenceTabRules.percentText(1_250));
        assertEquals("0.05", SequenceTabRules.percentText(5));
    }

    @Test
    void theMessageNamesTheVariantAsItsRowDoes() {
        DNAData parrot = sample(EntityTypes.PARROT, 0.04);
        parrot.setVariant("red_blue");
        DriveData before =
                DriveData.EMPTY.withSample(sample(EntityTypes.PARROT, 0.5)).withSample(parrot);

        SequenceTabRules.DriveGain gain = SequenceTabRules.gain(before, before.withSample(parrot));

        assertNotNull(gain);
        assertEquals(parrot.getDonorLabel(), SpeciesRow.nameOf(gain.entry()));
        assertEquals(400, gain.gainedHundredths());
    }

    @Test
    void aTubeOfEveryVariantMakesOneMessageForTheAnimal() {
        DNAData red = sample(EntityTypes.PARROT, 0.5);
        red.setVariant("red_blue");
        DNAData all = sample(EntityTypes.PARROT, 0.6);
        all.setAllVariants(List.of("red_blue", "blue", "green"));
        DriveData before =
                DriveData.EMPTY.withSample(sample(EntityTypes.COW, 0.25)).withSample(red);

        SequenceTabRules.DriveGain gain = SequenceTabRules.gain(before, before.withSample(all));

        assertNotNull(gain);
        assertEquals(EntityTypes.PARROT.getDescription(), SpeciesRow.nameOf(gain.entry()));
        assertEquals(DriveData.FULL_HUNDREDTHS, gain.entry().percentHundredths());
        assertEquals(6_000, gain.gainedHundredths(), "red gains 50 %, the others 60 %");
    }

    @Test
    void noChangeGivesNoMessage() {
        DriveData drive = DriveData.EMPTY.withSample(sample(EntityTypes.COW, 0.25));

        assertNull(SequenceTabRules.gain(drive, drive));
        assertNull(SequenceTabRules.gain(DriveData.EMPTY, DriveData.EMPTY));
    }

    @Test
    void anotherDriveGivesNoMessage() {
        DriveData cows = DriveData.EMPTY.withSample(sample(EntityTypes.COW, 0.25));
        DriveData pigs = DriveData.EMPTY.withSample(sample(EntityTypes.PIG, 0.25));
        DriveData both =
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.COW, 0.25))
                        .withSample(sample(EntityTypes.PIG, 0.25));

        assertNull(SequenceTabRules.gain(cows, pigs), "an entry went: not the same drive");
        assertNull(SequenceTabRules.gain(DriveData.EMPTY, both), "two entries grew");
    }

    @Test
    void aSwappedDriveWithMoreOfEveryVariantGivesNoMessage() {
        DNAData parrots = sample(EntityTypes.PARROT, 0.4);
        parrots.setAllVariants(List.of("red_blue", "blue"));
        DriveData noId = DriveData.EMPTY.withSample(parrots);
        DriveData first = noId.withId(new UUID(0, 1));
        DriveData second = noId.withSample(parrots).withId(new UUID(0, 2));

        assertNull(SequenceTabRules.gain(first, second), "two ids: another drive");
        assertNull(SequenceTabRules.gain(first, noId.withSample(parrots)), "no id: another drive");
        assertNotNull(SequenceTabRules.gain(first, first.withSample(parrots)), "the same drive");
        assertNotNull(SequenceTabRules.gain(noId, second), "the drive got its id");
    }

    @Test
    void aSecondMessageReplacesTheFirst() {
        EventMessage message = new EventMessage(FRAME, SequencerWidgetLooks.MESSAGE);
        Component first = Component.literal("+4% Cow DNA");
        Component second = Component.literal("+2% Pig DNA");

        message.show(first, ACCENT, 1.0);
        message.show(second, ACCENT, 1.5);

        assertSame(second, message.text());
        assertTrue(message.isShowing(1.6));
    }

    /**
     * The Edit tab gives its slot reason again when it shows (F8, review #7) and shows it at the
     * screen's time, which runs on while another tab shows: the message shows on the tab's first
     * frame. At the time of the page's last frame, 3 s back, it was gone before that frame.
     */
    @Test
    void aMessageAtTheScreenTimeShowsOnTheFirstFrameAfterTheTabShows() {
        double lastEditFrame = 1.0;
        double tabShown = lastEditFrame + 3.0;
        double firstFrame = tabShown + 0.05;
        EventMessage message = new EventMessage(FRAME, SequencerWidgetLooks.MESSAGE);
        Component reason = ColourRules.refusal(EditVerdict.TOO_MANY_EDITS);
        assertNotNull(reason);

        message.show(reason, ACCENT, tabShown);
        assertTrue(message.isShowing(firstFrame));
        assertTrue(message.uncoveredHeight(firstFrame) > 0, "covered on the first frame");

        message.show(reason, ACCENT, lastEditFrame);
        assertFalse(message.isShowing(firstFrame), "the page's own time stops on another tab");
    }

    @Test
    void aSequencerMessageIsUncoveredInItsPlace() {
        EventMessage message = new EventMessage(FRAME, SequencerWidgetLooks.MESSAGE);
        message.show(Component.literal("+4% Cow DNA"), ACCENT, 0);

        assertEquals(
                new EventMessage.Uncover(0.25, 1.9, 0.25), SequencerWidgetLooks.MESSAGE.motion());
        assertEquals(0, message.uncoveredHeight(0), "starts covered");
        int partWay = message.uncoveredHeight(0.01);
        assertTrue(partWay > 0 && partWay < EventMessage.HEIGHT, "part way: " + partWay);
        assertEquals(EventMessage.HEIGHT, message.uncoveredHeight(0.25), "in after 0.25 s");
        assertEquals(EventMessage.HEIGHT, message.uncoveredHeight(2.15), "stays until 2.15 s");
        partWay = message.uncoveredHeight(2.35);
        assertTrue(partWay > 0 && partWay < EventMessage.HEIGHT, "part way out: " + partWay);
        assertEquals(0, message.uncoveredHeight(2.4), "covered at 2.4 s");
        assertTrue(message.isShowing(2.39));
        assertFalse(message.isShowing(2.41), "gone after 2.4 s");
        for (double now = 0; now < 2.4; now += 0.05) {
            assertEquals(0, message.slideOffset(now), "an uncovered message never moves");
        }
    }

    @Test
    void aProcessorMessageSlidesWithNoCover() {
        // The Processor's message: in 0.3 s, out 0.2 s, 2.4 s in all, 8 px of travel.
        EventMessage.Motion motion = new EventMessage.Slide(0.3, 1.9, 0.2, 8);
        EventMessage message =
                new EventMessage(
                        FRAME,
                        new EventMessage.Look(EventMessage.FrameInsets.NONE, 0xFFFFFFFF, motion));
        message.show(Component.literal("+1000 mB water"), ACCENT, 10);

        assertEquals(2.4, motion.lifeSeconds(), 1.0e-9);
        assertEquals(8, message.slideOffset(10), "starts 8 px below its place");
        assertEquals(0, message.slideOffset(10.31), "in after 0.3 s");
        assertEquals(0, message.slideOffset(12.19), "stays until 2.2 s");
        assertEquals(8, message.slideOffset(12.399), "out 8 px at 2.4 s");
        assertEquals(EventMessage.HEIGHT, message.uncoveredHeight(10), "never covered");
        assertTrue(message.isShowing(12.39));
        assertFalse(message.isShowing(12.41), "gone after 2.4 s");
    }

    @Test
    void withReducedMotionAMessageShowsAtOnce() {
        MotionSettings.setSource(
                new MotionSettings.Fixed(true, MotionSettings.DEFAULTS.contrast()));
        EventMessage message = new EventMessage(FRAME, SequencerWidgetLooks.MESSAGE);
        message.show(Component.literal("+4% Cow DNA"), ACCENT, 0);

        assertEquals(EventMessage.HEIGHT, message.uncoveredHeight(0));
        assertEquals(EventMessage.HEIGHT, message.uncoveredHeight(2.39));
        assertTrue(message.isShowing(0));
        assertTrue(message.isShowing(2.39), "shows as long as with full motion");
        assertFalse(message.isShowing(2.41));
    }
}
