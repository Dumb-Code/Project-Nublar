package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Answer;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Chip;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Cue;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Held;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Look;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Message;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.MessageQueue;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.SpotCheck;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.TimeText;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.UpgradeText;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import net.dumbcode.projectnublar.incubator.rule.IncubatorFacts;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the Incubator screen against the approved places, looks and texts. */
class IncubatorScreenRulesTest {
    private static final String KEY = "gui.projectnublar.incubator.";
    private static final int PANE_LEFT = 9;
    private static final int PANE_TOP = 9;

    /** A place in the middle of the nest, where every egg fits on an empty bed. */
    private static final int MID_PX = 58;

    private static final int MID_PY = 60;

    /** A place on the way of the egg that the arm turns, and beside the ends of that way. */
    private static final int WAY_PX = 14;

    private static final int WAY_PY = 54;

    private static final int ROUNDS = 5;
    private static final int CALLS = 1000;

    private static final Message EGG_READY = new Message(KEY + "message.egg_ready", Look.OK, 0);
    private static final Message EGG_DIED = new Message(KEY + "chip.egg_died", Look.FAULT, 0);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // The plant matter.

    @Test
    void theBedIsFilledByTheShareOfTheLimit() {
        assertEquals(0, IncubatorScreenRules.filled(0, 100));
        assertEquals(0.65F, IncubatorScreenRules.filled(65, 100));
        assertEquals(0.5F, IncubatorScreenRules.filled(100, 200));
        assertEquals(1, IncubatorScreenRules.filled(200, 200));
        assertEquals(1, IncubatorScreenRules.filled(170, 150));
        // Before the first menu data.
        assertEquals(0, IncubatorScreenRules.filled(0, 0));
    }

    @Test
    void theBarIsSixtyThreePixelsAtTheLimitAndNeverMore() {
        assertEquals(0, IncubatorScreenRules.barPx(0, 100));
        assertEquals(41, IncubatorScreenRules.barPx(65, 100));
        assertEquals(63, IncubatorScreenRules.barPx(100, 100));
        assertEquals(63, IncubatorScreenRules.barPx(170, 150));
    }

    @Test
    void theIntakeIsTheRiseOfTheCountAlsoOverItsWrap() {
        assertEquals(0, IncubatorScreenRules.intake(41, 41));
        assertEquals(64, IncubatorScreenRules.intake(41, 105));
        assertEquals(5, IncubatorScreenRules.intake(29_998, 3));
    }

    @Test
    void aUnitOutAndAUnitInShowsPlusOne() {
        // The gauge reads 100 before and after; only the count tells of the unit that came in.
        assertEquals(1, IncubatorScreenRules.intake(100, 101));
        assertEquals(1, IncubatorScreenRules.intake(29_999, 0));
    }

    // The chip and the messages.

    @Test
    void eachStateHasItsChipTextAndLook() {
        assertChip(IncubatorState.EMPTY, KEY + "chip.empty", Look.OK);
        assertChip(IncubatorState.ADD_EGG, KEY + "chip.add_egg", Look.WARN);
        assertChip(IncubatorState.INCUBATING, KEY + "chip.incubating", Look.RUN);
        assertChip(IncubatorState.DONE, KEY + "chip.done", Look.OK);
        assertChip(
                IncubatorState.NO_PLANT_MATTER, "issue.projectnublar.no_plant_matter", Look.WARN);
        assertChip(IncubatorState.NO_POWER, "issue.projectnublar.no_power", Look.FAULT);
        assertChip(IncubatorState.EGG_DIED, KEY + "chip.egg_died", Look.FAULT);
    }

    private static void assertChip(IncubatorState state, String key, Look look) {
        // The number of eggs on the bed changes nothing while the cursor holds none.
        for (int placesTaken : new int[] {0, 9}) {
            Chip chip = elsewhere(state, Held.NOTHING, placesTaken).chip();
            assertEquals(key, chip.key());
            assertEquals(look, chip.look());
        }
    }

    @Test
    void theNewChipsHaveTheirTextAndLook() {
        assertEquals(KEY + "chip.place_egg", Chip.PLACE_EGG.key());
        assertEquals(Look.OK, Chip.PLACE_EGG.look());
        assertEquals(KEY + "chip.bed_full", Chip.BED_FULL.key());
        assertEquals(Look.WARN, Chip.BED_FULL.look());
        assertEquals(KEY + "chip.no_room", Chip.NO_ROOM.key());
        assertEquals(Look.WARN, Chip.NO_ROOM.look());
        assertEquals(KEY + "chip.already_incubated", Chip.ALREADY_INCUBATED.key());
        assertEquals(Look.FAULT, Chip.ALREADY_INCUBATED.look());
        assertEquals(KEY + "chip.dead_egg", Chip.DEAD_EGG.key());
        assertEquals(Look.FAULT, Chip.DEAD_EGG.look());
        assertEquals(KEY + "chip.unknown_egg", Chip.UNKNOWN_EGG.key());
        assertEquals(Look.FAULT, Chip.UNKNOWN_EGG.look());
    }

    @Test
    void aPlaceThatTurnsReadyOrDeadGivesItsMessageOnceAlsoUnderAFault() {
        var messages = new MessageQueue();
        look(messages, EggKind.INCUBATING, EggKind.INCUBATING, EggKind.INCUBATING);
        assertNull(messages.next(false), "the first look");

        // Two eggs end in one tick, and the power is out: the chip has only the fault.
        var facts = new IncubatorFacts(1, 1, 1, false, 50, 0);
        IncubatorState state = IncubatorRules.state(true, facts);
        assertEquals(Chip.NO_POWER, elsewhere(state, Held.NOTHING, 3).chip());
        look(messages, EggKind.READY, EggKind.DEAD, EggKind.INCUBATING);
        assertEquals(EGG_READY, messages.next(false));
        assertNull(messages.next(true), "the first message still shows");
        look(messages, EggKind.READY, EggKind.DEAD, EggKind.INCUBATING);
        assertEquals(EGG_DIED, messages.next(false));
        assertNull(messages.next(false), "each egg has its message once");
    }

    @Test
    void equalEggMessagesShowOneAfterTheOther() {
        var messages = new MessageQueue();
        look(messages, EggKind.INCUBATING, EggKind.INCUBATING, EggKind.INCUBATING);
        look(messages, EggKind.READY, EggKind.READY, EggKind.READY);
        for (int egg = 0; egg < 3; egg++) {
            assertEquals(EGG_READY, messages.next(false));
            assertNull(messages.next(true));
        }
        assertNull(messages.next(false));
    }

    @Test
    void whatBecameOfTheEggsWhileTheIncubatorWasAwayGivesNoMessage() {
        var messages = new MessageQueue();
        look(messages, EggKind.INCUBATING, EggKind.INCUBATING, EggKind.INCUBATING);
        messages.forgetEggs();
        look(messages, EggKind.READY, EggKind.DEAD, EggKind.INCUBATING);
        assertNull(messages.next(false));

        look(messages, EggKind.READY, EggKind.DEAD, EggKind.READY);
        assertEquals(EGG_READY, messages.next(false), "the next egg is news again");
    }

    @Test
    void anEggThatIsPutInOrTakenGivesNoMessage() {
        var messages = new MessageQueue();
        // The screen opens on a bed with a ready egg and a dead one.
        look(messages, EggKind.READY, EggKind.DEAD, EggKind.NONE);
        assertNull(messages.next(false));
        look(messages, EggKind.NONE, EggKind.NONE, EggKind.INCUBATING);
        assertNull(messages.next(false));
    }

    @Test
    void plantMatterWaitsForTheEggMessagesAndAddsUp() {
        var messages = new MessageQueue();
        look(messages, EggKind.INCUBATING, EggKind.NONE, EggKind.NONE);
        messages.addUnits(5, 0);
        assertEquals(plantMatter(5), messages.next(false));
        messages.addUnits(3, 0);
        assertEquals(plantMatter(3), messages.next(true), "in place of the one before");

        look(messages, EggKind.READY, EggKind.NONE, EggKind.NONE);
        messages.addUnits(1, 0);
        assertEquals(EGG_READY, messages.next(true), "in place of the plant matter");
        messages.addUnits(1, 0);
        assertNull(messages.next(true), "the egg message keeps its time");
        assertEquals(plantMatter(2), messages.next(false));
        assertNull(messages.next(false));
    }

    @Test
    void aStackThatGoesInUnitByUnitGivesOneMessage() {
        var messages = new MessageQueue();
        messages.addUnits(1, 63);
        assertEquals(plantMatter(64), messages.next(false));
        for (int toCome = 62; toCome >= 0; toCome--) {
            messages.addUnits(1, toCome);
            assertNull(messages.next(true), "at " + toCome);
        }
        messages.addUnits(1, 0);
        assertEquals(plantMatter(1), messages.next(false), "the refill after a unit was used");
    }

    @Test
    void itemsPutInOrTakenOutOnTheWayAreCounted() {
        var messages = new MessageQueue();
        messages.addUnits(1, 9);
        assertEquals(plantMatter(10), messages.next(false));
        // The player takes the rest out and puts in 4 later.
        messages.addUnits(0, 0);
        assertNull(messages.next(false));
        messages.addUnits(1, 3);
        assertEquals(plantMatter(4), messages.next(false));
        // 5 more go in on the way: they get a message of their own when their turn comes.
        messages.addUnits(1, 7);
        messages.addUnits(2, 5);
        assertNull(messages.next(false));
        messages.addUnits(1, 4);
        assertEquals(plantMatter(5), messages.next(false));
    }

    private static Message plantMatter(int units) {
        return new Message(KEY + "message.plant_matter", Look.OK, units);
    }

    private static void look(MessageQueue messages, EggKind... kinds) {
        for (int place = 0; place < kinds.length; place++) {
            messages.look(place, kinds[place]);
        }
    }

    // The cue and the drag.

    @Test
    void withNoEggThereIsNoSquareAndTheChipOfTheState() {
        for (IncubatorState state : IncubatorState.values()) {
            Chip chip = elsewhere(state, Held.NOTHING, 3).chip();
            assertAnswer(Cue.NONE, chip, state, Held.NOTHING, true, true, 3);
            assertAnswer(Cue.NONE, chip, state, Held.NOTHING, true, false, 9);
            assertAnswer(Cue.NONE, chip, state, Held.NOTHING, false, false, 3);
        }
    }

    @Test
    void aDraggedEggKeepsTheChipOfTheStateWhereItFits() {
        for (IncubatorState state : IncubatorState.values()) {
            Chip chip = elsewhere(state, Held.NOTHING, 3).chip();
            assertEquals(new Answer(Cue.OK, chip), drag(state, true, true, true, 3));
            assertEquals(new Answer(Cue.NONE, chip), drag(state, false, false, false, 3));
        }
    }

    @Test
    void aDraggedEggIsRedWithNoRoomHereWhereItDoesNotFit() {
        var noRoom = new Answer(Cue.FULL, Chip.NO_ROOM);
        assertEquals(noRoom, drag(IncubatorState.INCUBATING, true, true, false, 3));
        assertEquals(noRoom, drag(IncubatorState.INCUBATING, true, false, false, 3));
    }

    @Test
    void aDragOnAFullBedIsNotBedFull() {
        var green = new Answer(Cue.OK, Chip.INCUBATING);
        assertEquals(green, drag(IncubatorState.INCUBATING, true, true, true, 9));
        var noRoom = new Answer(Cue.FULL, Chip.NO_ROOM);
        assertEquals(noRoom, drag(IncubatorState.INCUBATING, true, true, false, 9));
    }

    @Test
    void anEggForAFullBedSaysBedFullEverywhere() {
        for (IncubatorState state : IncubatorState.values()) {
            assertAnswer(Cue.FULL, Chip.BED_FULL, state, Held.CAN_INCUBATE, true, true, 9);
            assertAnswer(Cue.FULL, Chip.BED_FULL, state, Held.CAN_INCUBATE, true, false, 9);
            assertAnswer(Cue.NONE, Chip.BED_FULL, state, Held.CAN_INCUBATE, false, false, 9);
        }
    }

    @Test
    void aGreenSquareForAnEggOnTheCursorSaysPlaceEgg() {
        for (IncubatorState state : IncubatorState.values()) {
            assertAnswer(Cue.OK, Chip.PLACE_EGG, state, Held.CAN_INCUBATE, true, true, 0);
            assertAnswer(Cue.OK, Chip.PLACE_EGG, state, Held.CAN_INCUBATE, true, true, 8);
            assertAnswer(Cue.NONE, Chip.PLACE_EGG, state, Held.CAN_INCUBATE, false, false, 8);
        }
    }

    @Test
    void aRedSquareOnABedWithAFreePlaceSaysNoRoomHere() {
        for (IncubatorState state : IncubatorState.values()) {
            assertAnswer(Cue.FULL, Chip.NO_ROOM, state, Held.CAN_INCUBATE, true, false, 8);
            var notUsable =
                    IncubatorScreenRules.answer(
                            state, Held.CAN_INCUBATE, false, true, false, true, 8);
            assertEquals(new Answer(Cue.FULL, Chip.NO_ROOM), notUsable);
        }
    }

    @Test
    void anIncubatedEggIsRefusedWithItsReason() {
        assertRefused(Held.ALREADY_INCUBATED, Chip.ALREADY_INCUBATED);
    }

    @Test
    void aCrackedEggIsRefusedWithItsReason() {
        assertRefused(Held.DEAD, Chip.DEAD_EGG);
    }

    @Test
    void anUnknownEggIsRefusedWithItsReason() {
        assertRefused(Held.UNKNOWN, Chip.UNKNOWN_EGG);
    }

    private static void assertRefused(Held held, Chip reason) {
        for (IncubatorState state : IncubatorState.values()) {
            for (int placesTaken : new int[] {0, 9}) {
                assertAnswer(Cue.FULL, reason, state, held, true, true, placesTaken);
                assertAnswer(Cue.FULL, reason, state, held, true, false, placesTaken);
                assertAnswer(Cue.NONE, reason, state, held, false, false, placesTaken);
            }
        }
    }

    private static void assertAnswer(
            Cue cue,
            Chip chip,
            IncubatorState state,
            Held held,
            boolean overPane,
            boolean fits,
            int placesTaken) {
        assertEquals(
                new Answer(cue, chip),
                IncubatorScreenRules.answer(
                        state, held, false, overPane, overPane, fits, placesTaken));
    }

    private static Answer elsewhere(IncubatorState state, Held held, int placesTaken) {
        return IncubatorScreenRules.answer(state, held, false, false, false, false, placesTaken);
    }

    private static Answer drag(
            IncubatorState state, boolean overPane, boolean usable, boolean fits, int placesTaken) {
        return IncubatorScreenRules.answer(
                state, Held.NOTHING, true, overPane, usable, fits, placesTaken);
    }

    @Test
    void theAnswerMakesNoObject() {
        var threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long made = Long.MAX_VALUE;
        // The JVM makes objects of its own in some rounds, as when it loads a class. What the
        // code makes is there in each round.
        for (int round = 0; round < ROUNDS; round++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int call = 0; call < CALLS; call++) {
                Held held = (call & 1) == 0 ? Held.CAN_INCUBATE : Held.DEAD;
                IncubatorScreenRules.answer(
                        IncubatorState.INCUBATING,
                        held,
                        (call & 2) == 0,
                        (call & 4) == 0,
                        true,
                        (call & 8) == 0,
                        3);
            }
            made = Math.min(made, threads.getCurrentThreadAllocatedBytes() - before);
        }
        assertEquals(0, made, "bytes in " + CALLS + " answers");
    }

    @Test
    void anEggFitsOnlyBesideTheOtherEggs() {
        var check = new SpotCheck(ArmClearance::spotFits);
        var bed = new EggSpot[9];
        assertTrue(fitsAtRest(check, MID_PX, EggShapes.ROUND, bed, 0));
        assertFalse(fitsAtRest(check, MID_PX, -1, bed, 0), "an egg that the bed refuses");
        bed[0] = uprightEgg(MID_PX, MID_PY);
        assertFalse(fitsAtRest(check, MID_PX, EggShapes.ROUND, bed, 1), "an egg lies there");
        assertTrue(fitsAtRest(check, MID_PX + 60, EggShapes.ROUND, bed, 1), "far beside it");
    }

    private static boolean fitsAtRest(SpotCheck check, int px, int shape, EggSpot[] bed, int eggs) {
        return check.fits(px, MID_PY, shape, bed, eggs, ArmEvent.AT_REST, ArmEvent.NO_PLACE);
    }

    /**
     * The server refuses an egg on the way of an egg that the arm swings to a new direction, so the
     * square is red and the chip says "No room here" until the end of the turn.
     */
    @Test
    void anEggOnTheWayOfATurnHasNoRoomUntilTheTurnEnds() {
        EggSpot old = EggSpot.of(13.5F, 0, 80, 0, EggShapes.TYRANNOSAURUS);
        EggSpot next = EggSpot.of(old.x(), old.z(), 47, -60, old.shape());
        ArmEvent turn = turn(old).endingAt(next, 2);
        var check = new SpotCheck(ArmClearance::spotFits);
        EggSpot[] both = {old, next};
        int none = ArmEvent.NO_PLACE;
        assertTrue(check.fits(WAY_PX, WAY_PY, old.shape(), both, 2, ArmEvent.AT_REST, none));

        EggSpot[] bed = {old};
        // The same place and the same bed: a turn that starts under a still pointer.
        assertTrue(check.fits(WAY_PX, WAY_PY, old.shape(), bed, 1, ArmEvent.AT_REST, none));
        assertFalse(check.fits(WAY_PX, WAY_PY, old.shape(), bed, 1, turn, none), "on the way");
        assertTrue(check.fits(WAY_PX, WAY_PY, old.shape(), bed, 0, turn, turn.place()), "a drag");
        assertTrue(check.fits(WAY_PX, WAY_PY, old.shape(), bed, 1, turn(old), none), "in place");
        ArmEvent back = turn.startReturn(155, HandPose.REST, false);
        EggSpot[] turned = {next};
        assertTrue(check.fits(WAY_PX, WAY_PY, old.shape(), turned, 1, back, none), "after it");

        // Nine eggs and a way are more than the rule has room for, so it is not asked.
        var full = new EggSpot[IncubatorRules.EGG_PLACES];
        Arrays.fill(full, old);
        var yes = new SpotCheck((x, z, shape, others, count) -> true);
        assertFalse(yes.fits(WAY_PX, WAY_PY, old.shape(), full, full.length, turn, none));
    }

    private static ArmEvent turn(EggSpot egg) {
        HandPose grip = ArmSolver.grip(egg);
        float degrees = EggShapes.gripDegrees(egg.shape());
        return new ArmEvent(ArmEvent.Kind.TURN, 4, 0, 1, HandPose.REST, grip, degrees, 0, 0);
    }

    @Test
    void theCueScanStartsAgainWhenThePanePlaceChanges() {
        var scans = new Scans();
        var bed = new EggSpot[9];
        scans.look(1, MID_PX, MID_PY, EggShapes.ROUND, bed, 0);
        scans.look(1, MID_PX, MID_PY, EggShapes.ROUND, bed, 0);
        scans.look(2, MID_PX + 1, MID_PY, EggShapes.ROUND, bed, 0);
        scans.look(3, MID_PX + 1, MID_PY + 1, EggShapes.ROUND, bed, 0);
        scans.look(3, MID_PX + 1, MID_PY + 1, EggShapes.ROUND, bed, 0);
    }

    @Test
    void theCueScanStartsAgainWhenTheEggOrTheBedChanges() {
        var scans = new Scans();
        var bed = new EggSpot[9];
        scans.look(1, MID_PX, MID_PY, EggShapes.ROUND, bed, 0);
        scans.look(2, MID_PX, MID_PY, EggShapes.TALL_3, bed, 0);
        bed[0] = uprightEgg(20, 40);
        scans.look(3, MID_PX, MID_PY, EggShapes.TALL_3, bed, 1);
        // A sync makes new objects for the same bed.
        bed[0] = uprightEgg(20, 40);
        scans.look(3, MID_PX, MID_PY, EggShapes.TALL_3, bed, 1);
        // A moved egg, then a taken one.
        bed[0] = uprightEgg(21, 40);
        scans.look(4, MID_PX, MID_PY, EggShapes.TALL_3, bed, 1);
        scans.look(5, MID_PX, MID_PY, EggShapes.TALL_3, bed, 0);
    }

    /** Counts how often the cue asks the clearance rule. The answer changes with each scan. */
    private static final class Scans {
        private int count;
        private final SpotCheck check =
                new SpotCheck((x, z, shape, others, eggs) -> ++count % 2 == 1);

        private void look(int expectedScans, int px, int py, int shape, EggSpot[] bed, int eggs) {
            boolean fits =
                    check.fits(px, py, shape, bed, eggs, ArmEvent.AT_REST, ArmEvent.NO_PLACE);
            assertEquals(expectedScans, count, "scans");
            assertEquals(expectedScans % 2 == 1, fits, "the answer of scan " + expectedScans);
        }
    }

    private static EggSpot uprightEgg(int px, int py) {
        return EggSpot.of(
                IncubatorRules.nestX(px), IncubatorRules.nestZ(py), 80, 0, EggShapes.ROUND);
    }

    @Test
    void theCueIsRedOverTheSlotsAndTheChip() {
        assertNoGreen("the chip", 15, 18, 145, 11);
        assertNoGreen("the plant matter slot", 7, 110, 16, 16);
        assertNoGreen("the plant matter bar", 28, 111, 63, 14);
        assertNoGreen("the bulb slot", 128, 109, 16, 16);
        assertNoGreen("the container slot", 148, 109, 16, 16);
    }

    /** Looks at each pixel of a part that lies over the bed, with room for an egg everywhere. */
    private static void assertNoGreen(String part, int left, int top, int width, int height) {
        int red = 0;
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                Cue cue = cueWithRoom(x - PANE_LEFT, y - PANE_TOP);
                assertTrue(cue != Cue.OK, part + " at " + x + ", " + y);
                red += cue == Cue.FULL ? 1 : 0;
            }
        }
        assertTrue(red > 0, part + " is not over the bed");
    }

    private static Cue cueWithRoom(int px, int py) {
        boolean usable = IncubatorRules.inPane(px, py);
        boolean overPane = IncubatorScreenRules.overPane(px, py);
        return IncubatorScreenRules.answer(
                        IncubatorState.ADD_EGG, Held.CAN_INCUBATE, false, overPane, usable, true, 0)
                .cue();
    }

    @Test
    void theWholeCueStaysInThePane() {
        assertEquals(8, IncubatorScreenRules.cueX(0));
        assertEquals(58, IncubatorScreenRules.cueX(58));
        assertEquals(150, IncubatorScreenRules.cueX(157));
        assertEquals(8, IncubatorScreenRules.cueY(0));
        assertEquals(60, IncubatorScreenRules.cueY(60));
        assertEquals(107, IncubatorScreenRules.cueY(114));
    }

    @Test
    void theMarkOfACueKeepsClearOfThePlantMatterNumber() {
        // Over the plant matter slot the usual place of the cross runs into the "100".
        assertTrue(IncubatorScreenRules.markTouchesUnits(25, 111, 7, 30, 111, 18));
        assertTrue(IncubatorScreenRules.markTouchesUnits(48, 104, 7, 30, 111, 18));
        assertFalse(IncubatorScreenRules.markTouchesUnits(49, 111, 7, 30, 111, 18));
        assertFalse(IncubatorScreenRules.markTouchesUnits(25, 103, 7, 30, 111, 18));
        assertFalse(IncubatorScreenRules.markTouchesUnits(22, 111, 7, 30, 111, 18));
    }

    @Test
    void theCueIsRedInTheSideMargins() {
        assertEquals(Cue.FULL, cueWithRoom(0, 60));
        assertEquals(Cue.FULL, cueWithRoom(7, 60));
        assertEquals(Cue.OK, cueWithRoom(8, 60));
        assertEquals(Cue.OK, cueWithRoom(149, 60));
        assertEquals(Cue.FULL, cueWithRoom(150, 60));
        assertEquals(Cue.FULL, cueWithRoom(157, 60));
    }

    @Test
    void noCueShowsOutsideThePane() {
        assertEquals(Cue.NONE, cueWithRoom(-1, 60));
        assertEquals(Cue.NONE, cueWithRoom(158, 60));
        assertEquals(Cue.NONE, cueWithRoom(60, -1));
        assertEquals(Cue.NONE, cueWithRoom(60, 115));
    }

    @Test
    void aDragStartsAfterThreePixels() {
        assertFalse(IncubatorScreenRules.drag(50, 60, 50, 60));
        assertFalse(IncubatorScreenRules.drag(50, 60, 53, 60));
        assertFalse(IncubatorScreenRules.drag(50, 60, 48, 58));
        assertTrue(IncubatorScreenRules.drag(50, 60, 53.5, 60));
        assertTrue(IncubatorScreenRules.drag(50, 60, 50, 56.5));
        assertTrue(IncubatorScreenRules.drag(50, 60, 47.5, 57.5));
    }

    // The texts.

    @Test
    void theTimeTextCountsDownAndStopsAtZero() {
        assertEquals(new TimeText(0, 30, 0), IncubatorScreenRules.timeText(0, 36_000));
        assertEquals(new TimeText(40, 18, 0), IncubatorScreenRules.timeText(14_400, 36_000));
        assertEquals(new TimeText(100, 0, 0), IncubatorScreenRules.timeText(36_500, 36_000));
        assertEquals(new TimeText(99, 0, 1), IncubatorScreenRules.timeText(35_999, 36_000));
        assertEquals(new TimeText(0, 0, 0), IncubatorScreenRules.timeText(0, 0));
    }

    @Test
    void theTimeTextIsRightForOneSecond() {
        var text = IncubatorScreenRules.timeText(14_400, 36_000);
        assertEquals(21_600, text.ticksLeft());
        assertTrue(text.matches(14_400, 36_000));
        assertTrue(text.matches(14_419, 36_000));
        assertFalse(text.matches(14_420, 36_000), "a second later");
        assertFalse(text.matches(2_400, 24_000), "the same time with another percent");
    }

    @Test
    void theUpgradeTextsNameTheTimeAndTheLimit() {
        assertEquals(
                new UpgradeText(KEY + "tooltip.bulb.empty", null),
                IncubatorScreenRules.emptyBulbText());
        assertEquals(
                new UpgradeText(KEY + "tooltip.bulb.installed", "25"),
                IncubatorScreenRules.bulbText(30_000));
        assertEquals(
                new UpgradeText(KEY + "tooltip.bulb.installed", "7.5"),
                IncubatorScreenRules.bulbText(9_000));
        assertNull(IncubatorScreenRules.bulbText(0), "no clock yet");
        assertEquals(
                new UpgradeText(KEY + "tooltip.container.empty", null),
                IncubatorScreenRules.emptyContainerText());
        assertEquals(
                new UpgradeText(KEY + "tooltip.container.installed", "150"),
                IncubatorScreenRules.containerText(150));
        assertNull(IncubatorScreenRules.containerText(0), "no menu data yet");
    }

    @Test
    void theUpgradeSlotsAreAtTheBottomRight() {
        assertSlot(IncubatorMachine.SLOT_BULB, 128, 109);
        assertSlot(IncubatorMachine.SLOT_CONTAINER, 148, 109);
    }

    private static void assertSlot(int index, int x, int y) {
        var slot = IncubatorMachine.LAYOUT.slots().get(index);
        assertEquals(index, slot.index());
        assertEquals(x, slot.x());
        assertEquals(y, slot.y());
    }
}
