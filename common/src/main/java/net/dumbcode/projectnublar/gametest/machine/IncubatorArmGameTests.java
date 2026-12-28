package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.RIGHT_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.SECOND;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertKind;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.client;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.count;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.drawOf;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.editSave;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBed;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.halfTurnsInPlace;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.offerEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.open;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.plantMatter;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.powered;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.progress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.putEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.rexEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setCount;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setSpots;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setTurnInterval;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setTurnWaits;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.tick;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.REST;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.RETURN;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.TURN;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorSounds;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The turns of the Incubator's arm on the server: which egg gets its turn and when, the chain, and
 * how a turn ends. {@link IncubatorLidAndSaveGameTests} has the lid, the updates and the save. The
 * eggs lie at the spots of the mixed bed of nine, so the first five are one of each egg model.
 *
 * <p>The normal time between two turns is 6,000 ticks. A test with another one says so in its first
 * line and has a batch of its own ({@link IncubatorFixtures#setTurnInterval}).
 */
public final class IncubatorArmGameTests {
    /** The normal ticks of incubation between two turns of an egg. */
    static final int DUE = 6000;

    /** The ticks of a first turn, of each next one, and from a return to the next search. */
    static final int FIRST_TURN = 155;

    static final int NEXT_TURN = 110;
    private static final int SEARCH_AGAIN = 75;

    /** The short time between two turns that three of the tests set. */
    private static final int SHORT_INTERVAL = 100;

    private static final int FULL_BUFFER = 1000;
    private static final String TURN_WAIT = "turn_wait";
    private static final double TOLERANCE = 0.01;

    /** The place of the one egg of {@link #withRex}. */
    static final int REX = 4;

    /** Two draws that give that egg a pitch of 47 degrees and a yaw of 60 to the front. */
    private static final float NEW_PITCH = 0.4F;

    private static final float NEW_YAW = 0;

    private IncubatorArmGameTests() {
        throw new AssertionError("No instances");
    }

    // What the tests share.

    /** Places an Incubator that runs, with one egg for each wait. */
    static IncubatorBlockEntity withEggs(GameTestHelper helper, BlockPos master, int... waitTicks) {
        return laid(helper, powered(helper, master), waitTicks);
    }

    /** Gives a placed Incubator plant matter and one egg for each wait. */
    static IncubatorBlockEntity laid(
            GameTestHelper helper, IncubatorBlockEntity incubator, int... waitTicks) {
        plantMatter(incubator, 64);
        fillBed(helper, incubator, waitTicks.length);
        setTurnWaits(helper, incubator, waitTicks);
        return incubator;
    }

    static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    /** Fails until this many ticks of a move of the arm are over. */
    static void reach(
            GameTestHelper helper,
            IncubatorBlockEntity incubator,
            ArmEvent.Kind kind,
            int chainStep,
            int ticks) {
        ArmEvent event = incubator.armEvent();
        helper.assertTrue(
                event.kind() == kind
                        && event.chainStep() == chainStep
                        && now(helper) - event.startGameTime() >= ticks,
                "not at tick " + ticks + " of " + kind + " " + chainStep + ": " + event);
    }

    static void assertRests(GameTestHelper helper, IncubatorBlockEntity incubator) {
        helper.assertValueEqual(incubator.armEvent().kind(), REST, "the arm");
    }

    /** Checks a return that began in this tick out of a turn. */
    static void assertReturnsNow(GameTestHelper helper, ArmEvent back, ArmEvent turn) {
        helper.assertValueEqual(back.kind(), RETURN, "the arm");
        helper.assertValueEqual(back.startGameTime(), now(helper), "the start of the return");
        helper.assertValueEqual(back.place(), turn.place(), "the place of the return");
        helper.assertValueEqual(back.turnedMask(), 0, "the mask of the return");
    }

    static void assertSpin(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place, float degrees) {
        helper.assertValueEqual(incubator.eggSpin(place), degrees, "the spin of place " + place);
    }

    static void assertWait(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place, int ticks) {
        helper.assertValueEqual(
                count(helper, incubator, place, TURN_WAIT), ticks, "the wait of place " + place);
    }

    /** Checks that an egg lies at one of its four turns about its long axis. */
    static void assertQuarterSpin(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place) {
        float spin = incubator.eggSpin(place);
        helper.assertTrue(
                spin == 0 || spin == 90 || spin == 180 || spin == 270,
                "the spin of place " + place + " at rest is " + spin);
    }

    /**
     * Places an Incubator that runs, with one Tyrannosaurus egg in the middle of the bed that is
     * due. It lies in place 4 of the full bed ({@link #REX}).
     */
    static IncubatorBlockEntity withRex(GameTestHelper helper, BlockPos master) {
        var incubator = withEggs(helper, master, 0, 0, 0, 0, DUE);
        for (int place = 0; place < REX; place++) {
            incubator.removeItem(place, 1);
        }
        return incubator;
    }

    /** Lets the arm swing the egg of {@link #withRex} to a new direction in its next turn. */
    static void drawNewDirection(IncubatorBlockEntity incubator, int quarterTurns) {
        incubator.queueArmRolls(new float[] {NEW_PITCH, NEW_YAW, drawOf(quarterTurns)});
    }

    static ArmFrame pose(ArmEvent event, long gameTime) {
        ArmFrame frame = new ArmFrame();
        ArmTimeline.pose(event, gameTime, 0, frame);
        return frame;
    }

    static void assertNear(GameTestHelper helper, double value, double expected, String what) {
        helper.assertTrue(
                Math.abs(value - expected) <= TOLERANCE,
                what + " is " + value + ", not " + expected);
    }

    /** Returns a list that gets each turn and each return of the arm from now on. */
    private static List<ArmEvent> record(GameTestHelper helper, IncubatorBlockEntity incubator) {
        List<ArmEvent> events = new ArrayList<>();
        helper.onEachTick(() -> {
            ArmEvent event = incubator.armEvent();
            if (event.kind() != REST && (events.isEmpty() || !events.getLast().equals(event))) {
                events.add(event);
            }
        });
        return events;
    }

    /**
     * Checks a hand at the grip point of an egg.
     *
     * @param grip the grip point, from the event of that egg's turn
     * @param roll the roll about the long axis of the hand, in degrees
     * @param claw the opening of each finger, in degrees
     */
    private static void assertHandAt(
            GameTestHelper helper, HandPose hand, HandPose grip, double roll, double claw) {
        assertNear(helper, hand.x(), grip.x(), "the hand's x");
        assertNear(helper, hand.y(), grip.y(), "the hand's y");
        assertNear(helper, hand.z(), grip.z(), "the hand's z");
        assertNear(helper, hand.dirX(), grip.dirX(), "the hand's direction x");
        assertNear(helper, hand.dirY(), grip.dirY(), "the hand's direction y");
        assertNear(helper, hand.dirZ(), grip.dirZ(), "the hand's direction z");
        assertNear(helper, hand.roll(), roll, "the roll");
        assertNear(helper, hand.claw(), claw, "the claw");
    }

    /**
     * Checks that a move begins where the turn before it ended: at the egg of that turn in its new
     * direction, with the claw open. The claw came down with a quarter turn and rolled on with the
     * egg.
     */
    private static void assertStartsAtTheEndOf(
            GameTestHelper helper, ArmEvent turn, ArmEvent next) {
        HandPose grip = turn.turnTo() == null ? turn.to() : ArmSolver.grip(turn.turnTo());
        double rolled = turn.spinAtEnd() - turn.spinAtStart();
        double roll = Math.IEEEremainder(rolled + (turn.chainStep() % 2 == 0 ? -90 : 90), 360);
        double from = next.from().roll();
        assertHandAt(helper, next.from(), grip, from + Math.IEEEremainder(roll - from, 360), 40);
    }

    /** Checks that the recorded moves are one turn for each place, in this order, and a return. */
    private static void assertChain(GameTestHelper helper, List<ArmEvent> events, int... places) {
        helper.assertValueEqual(events.size(), places.length + 1, "the moves " + events);
        helper.assertValueEqual(events.getFirst().from(), HandPose.REST, "the first hand");
        for (int i = 1; i < events.size(); i++) {
            assertStartsAtTheEndOf(helper, events.get(i - 1), events.get(i));
        }
        int turnedMask = 0;
        for (int i = 0; i < places.length; i++) {
            ArmEvent turn = events.get(i);
            helper.assertValueEqual(turn.kind(), TURN, "move " + i);
            helper.assertValueEqual(turn.place(), places[i], "the place of move " + i);
            helper.assertValueEqual(turn.chainStep(), i + 1, "the chain step of move " + i);
            helper.assertValueEqual(turn.turnedMask(), turnedMask, "the mask of move " + i);
            helper.assertValueEqual(
                    turn.startGameTime() - events.getFirst().startGameTime(),
                    i == 0 ? 0L : FIRST_TURN + (i - 1) * (long) NEXT_TURN,
                    "the start of move " + i);
            turnedMask |= 1 << places[i];
        }
        ArmEvent back = events.getLast();
        helper.assertValueEqual(back.kind(), RETURN, "the last move");
        helper.assertValueEqual(back.turnedMask(), 0, "the mask of the return");
        helper.assertValueEqual(
                back.startGameTime() - events.getFirst().startGameTime(),
                FIRST_TURN + (places.length - 1) * (long) NEXT_TURN,
                "the start of the return");
    }

    /** The power of one Incubator: its buffer is full at each tick, or empty while it is off. */
    private static final class Supply {
        private final IncubatorBlockEntity incubator;
        private boolean on = true;

        Supply(GameTestHelper helper, IncubatorBlockEntity incubator) {
            this.incubator = incubator;
            helper.onEachTick(this::feed);
        }

        void set(boolean nowOn) {
            on = nowOn;
            feed();
        }

        private void feed() {
            incubator.getEnergyStorage().setEnergy(on ? FULL_BUFFER : 0);
        }
    }

    // The wait and the pick.

    /** Interval 100 ticks: all three are due at once, and the waits give the order. */
    public static void theIncubatorArmTurnsTheEggThatWaitedLongestFirst(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, 130, 110, 120);
        var events = record(helper, incubator);
        Runnable resetInterval = setTurnInterval(helper, SHORT_INTERVAL);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 3, 0))
                .thenExecute(() -> {
                    resetInterval.run();
                    assertChain(helper, events, 0, 2, 1);
                })
                .thenSucceed();
    }

    /**
     * Interval 100 ticks: a new egg gets its first turn at its hundredth tick, and the second one
     * 100 paid ticks after the end of the first. The 40 ticks with no power do not count.
     */
    public static void anIncubatorEggIsDueAfterItsIntervalOfIncubatedTicks(GameTestHelper helper) {
        var incubator = laid(helper, place(helper, MASTER), 0);
        var supply = new Supply(helper, incubator);
        int[] paidTicks = new int[2];
        long[] times = new long[2];
        Runnable resetInterval = setTurnInterval(helper, SHORT_INTERVAL);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() -> {
                    paidTicks[0] = progress(incubator, 0);
                    times[0] = now(helper) - incubator.armEvent().startGameTime();
                })
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 1, 0))
                .thenExecute(() -> {
                    paidTicks[1] = progress(incubator, 0);
                    times[1] = now(helper);
                    supply.set(false);
                })
                .thenExecuteAfter(40, () -> supply.set(true))
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() -> {
                    resetInterval.run();
                    helper.assertValueEqual(paidTicks[0], 100, "the tick of the first turn");
                    helper.assertValueEqual(times[0], 0L, "the first turn's age when it is seen");
                    helper.assertValueEqual(
                            progress(incubator, 0) - paidTicks[1],
                            100,
                            "paid ticks from the end of the first turn to the second");
                    helper.assertTrue(now(helper) - times[1] >= 140, "the power did not go");
                })
                .thenSucceed();
    }

    /** 5,000 paid ticks, then 1,000 with no power, then 1,000 paid ones: only then it is due. */
    public static void aStalledEggComesNoNearerToItsTurn(GameTestHelper helper) {
        var incubator = laid(helper, place(helper, MASTER), 4990);
        var supply = new Supply(helper, incubator);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertValueEqual(progress(incubator, 0), 10, "the paid ticks"))
                .thenExecute(() -> {
                    assertWait(helper, incubator, 0, 5000);
                    supply.set(false);
                })
                .thenExecuteAfter(
                        1000,
                        () -> {
                            assertWait(helper, incubator, 0, 5000);
                            assertRests(helper, incubator);
                            supply.set(true);
                        })
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                progress(incubator, 0), 1010, "the paid ticks at the turn"))
                .thenSucceed();
    }

    /** Two eggs waited as long as each other: the first draw of the level's random decides. */
    public static void equalWaitsArePickedByTheLevelsRandom(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, 0, 0);
        assertPick(helper, incubator, 42, 0);
        assertPick(helper, incubator, 5000, 1);
        assertPick(helper, incubator, 10_000, 0);
        assertPick(helper, incubator, 20_000, 1);
        assertPick(helper, incubator, 50_000, 1);
        assertPick(helper, incubator, 100_000, 0);
        helper.succeed();
    }

    /** Lets the arm at rest pick one of the two eggs in one tick, on a seed. */
    private static void assertPick(
            GameTestHelper helper, IncubatorBlockEntity incubator, long seed, int place) {
        editSave(helper, incubator, save -> save.getCompoundOrEmpty("projectnublar").remove("arm"));
        setTurnWaits(helper, incubator, DUE, DUE);
        assertRests(helper, incubator);
        fillBuffer(incubator);
        helper.getLevel().getRandom().setSeed(seed);
        tick(helper, incubator);
        helper.assertValueEqual(incubator.armEvent().kind(), TURN, "the arm on seed " + seed);
        helper.assertValueEqual(incubator.armEvent().place(), place, "the place on seed " + seed);
    }

    /** Four eggs that waited long enough and do not incubate, and what the arm turns after that. */
    public static void anEggThatDoesNotIncubateIsNotDue(GameTestHelper helper) {
        var noPower = laid(helper, place(helper, MASTER), DUE);
        var supply = new Supply(helper, noPower);
        supply.set(false);
        var noLeaves = withEggs(helper, SECOND, DUE);
        noLeaves.setItem(SLOT_PLANT_MATTER, ItemStack.EMPTY);
        var ready = withFirstItem(helper, MASTER.south(8), ItemInit.INCUBATED_EGG.get());
        var dead = withFirstItem(helper, SECOND.south(8), ItemInit.CRACKED_ARTIFICIAL_EGG.get());
        var all = List.of(noPower, noLeaves, ready, dead);
        helper.startSequence()
                .thenExecuteFor(100, () -> all.forEach(incubator -> assertRests(helper, incubator)))
                .thenExecute(() -> {
                    assertKind(helper, ready, 0, EggKind.READY);
                    assertKind(helper, dead, 0, EggKind.DEAD);
                    supply.set(true);
                    plantMatter(noLeaves, 64);
                    // Now the eggs beside the ready and the dead one are due too.
                    setTurnWaits(helper, ready, DUE + 1, DUE);
                    setTurnWaits(helper, dead, DUE + 1, DUE);
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            int[] places = {0, 0, 1, 1};
                            for (int i = 0; i < places.length; i++) {
                                ArmEvent event = all.get(i).armEvent();
                                helper.assertValueEqual(event.kind(), TURN, "the arm of " + i);
                                helper.assertValueEqual(event.place(), places[i], "place of " + i);
                            }
                        })
                .thenSucceed();
    }

    /** Places an Incubator with this item and a long wait at place 0, and a new egg beside it. */
    private static IncubatorBlockEntity withFirstItem(
            GameTestHelper helper, BlockPos master, Item item) {
        var incubator = withEggs(helper, master, 0, 0);
        incubator.setItem(0, new ItemStack(item));
        setSpots(helper, incubator, 2);
        setTurnWaits(helper, incubator, DUE, 0);
        return incubator;
    }

    /** The second egg is due 30 ticks after the return began, and the arm comes for it at 75. */
    public static void theArmSearchesAgain75TicksAfterAReturnBegan(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE, DUE - FIRST_TURN - 30);
        var events = record(helper, incubator);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 1, 0))
                .thenExecuteAfter(
                        SEARCH_AGAIN - 1,
                        () -> {
                            assertRests(helper, incubator);
                            helper.assertTrue(
                                    count(helper, incubator, 1, TURN_WAIT) > DUE,
                                    "the second egg is not due");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(events.size(), 3, "the moves " + events);
                            helper.assertValueEqual(events.get(2).place(), 1, "the second egg");
                            helper.assertValueEqual(
                                    events.get(2).startGameTime() - events.get(1).startGameTime(),
                                    (long) SEARCH_AGAIN,
                                    "ticks from the return to the next turn");
                        })
                .thenSucceed();
    }

    // The chain.

    /** The whole bed: 155 ticks for the first egg and 110 for each of the other eight. */
    public static void nineDueIncubatorEggsTakeOneChainOf1035Ticks(GameTestHelper helper) {
        int[] waits = new int[EGG_PLACES];
        Arrays.fill(waits, DUE);
        var incubator = withEggs(helper, MASTER, waits);
        var events = record(helper, incubator);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                incubator.armEvent().startGameTime(),
                                now(helper),
                                "the start of the chain"))
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, EGG_PLACES, 0))
                .thenExecute(() -> {
                    int[] places = new int[EGG_PLACES];
                    for (int i = 0; i < EGG_PLACES; i++) {
                        places[i] = events.get(i).place();
                    }
                    assertChain(helper, events, places);
                    helper.assertValueEqual(
                            now(helper) - events.getFirst().startGameTime(),
                            1035L,
                            "the ticks of the chain");
                    Arrays.sort(places);
                    for (int place = 0; place < EGG_PLACES; place++) {
                        helper.assertValueEqual(places[place], place, "a place with one turn");
                    }
                })
                .thenSucceed();
    }

    /** Interval 100 ticks: the first egg is due again before the chain ends, and it waits. */
    public static void aChainTurnsEachEggOnceAlsoWithAShortInterval(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, 130, 120, 110);
        var events = record(helper, incubator);
        int[] firstWait = new int[1];
        Runnable resetInterval = setTurnInterval(helper, SHORT_INTERVAL);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    reach(helper, incubator, RETURN, 3, 0);
                    firstWait[0] = count(helper, incubator, 0, TURN_WAIT);
                })
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() -> {
                    resetInterval.run();
                    assertChain(helper, events.subList(0, 4), 0, 1, 2);
                    helper.assertValueEqual(
                            firstWait[0], 2 * NEXT_TURN, "the first egg's wait at the return");
                    ArmEvent next = incubator.armEvent();
                    helper.assertValueEqual(next.place(), 0, "the place of the next chain");
                    helper.assertValueEqual(next.turnedMask(), 0, "the mask of the next chain");
                })
                .thenSucceed();
    }

    /** The claw rolls the first and the third egg to one side and the second to the other. */
    public static void theRollSignFlipsInAChain(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE + 2, DUE + 1, DUE);
        halfTurnsInPlace(incubator, 3);
        var events = record(helper, incubator);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 3, 0))
                .thenExecute(() -> {
                    assertChain(helper, events, 0, 1, 2);
                    int[] gripped = {95, 50, 50};
                    int[] degrees = {180, -180, 180};
                    for (int i = 0; i < gripped.length; i++) {
                        ArmEvent turn = events.get(i);
                        long from = turn.startGameTime() + gripped[i];
                        assertNear(
                                helper,
                                pose(turn, from + 50).roll - pose(turn, from).roll,
                                degrees[i],
                                "the roll with egg " + i);
                        assertNear(
                                helper,
                                ArmTimeline.eggSpin(turn, from + 50, 0) - turn.spinAtStart(),
                                degrees[i],
                                "the turn of egg " + i);
                    }
                })
                .thenSucceed();
    }

    // The end of a turn.

    /** One egg goes from 0 to 180 degrees and one from 180 to 0, each at the end of its turn. */
    public static void aTurnAdds180DegreesToTheEggsSpinAndSetsItsWaitToZero(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE + 1, DUE);
        setSpin(helper, incubator, 1, 180);
        halfTurnsInPlace(incubator, 2);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, FIRST_TURN - 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            incubator.armEvent().spinAtStart(), 0F, "the first egg's first spin");
                    assertSpin(helper, incubator, 0, 0);
                    helper.assertTrue(
                            count(helper, incubator, 0, TURN_WAIT) > DUE, "the wait ended early");
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            reach(helper, incubator, TURN, 2, 0);
                            helper.assertValueEqual(
                                    incubator.armEvent().spinAtStart(),
                                    180F,
                                    "the second egg's first spin");
                            assertSpin(helper, incubator, 0, 180);
                            assertWait(helper, incubator, 0, 0);
                            assertSpin(helper, incubator, 1, 180);
                        })
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 2, 0))
                .thenExecute(() -> {
                    assertSpin(helper, incubator, 0, 180);
                    assertSpin(helper, incubator, 1, 0);
                    assertWait(helper, incubator, 0, NEXT_TURN);
                    assertWait(helper, incubator, 1, 0);
                })
                .thenSucceed();
    }

    /** Taken in the middle of the half turn: the claw has rolled by 90 and 90 degrees. */
    public static void anIncubatorEggTakenOutDuringItsTurnMakesTheArmReturnAtOnce(
            GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE);
        halfTurnsInPlace(incubator, 1);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 120))
                .thenExecute(() -> {
                    ArmEvent turn = incubator.armEvent();
                    helper.assertFalse(incubator.removeItem(0, 1).isEmpty(), "no egg to take");
                    ArmEvent back = incubator.armEvent();
                    assertReturnsNow(helper, back, turn);
                    assertHandAt(helper, back.from(), turn.to(), 180, turn.gripDegrees());
                    assertSpin(helper, incubator, 0, 0);
                })
                .thenWaitUntil(() -> assertRests(helper, incubator))
                .thenExecute(() -> assertSpin(helper, incubator, 0, 0))
                .thenSucceed();
    }

    /** One egg is swapped while the claw closes on it, one in the middle of its half turn. */
    public static void anEggPutIntoThePlaceOfATakenEggInTheSameTickGetsNoTurn(
            GameTestHelper helper) {
        var gripped = withEggs(helper, MASTER, DUE);
        var spinning = withEggs(helper, SECOND, DUE);
        setSpin(helper, gripped, 0, 45);
        setSpin(helper, spinning, 0, 45);
        float[] newSpins = new float[2];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, gripped, TURN, 1, 90))
                .thenExecute(() -> {
                    assertSwappedEggGetsNoTurn(helper, gripped);
                    newSpins[0] = gripped.eggSpin(0);
                })
                .thenWaitUntil(() -> reach(helper, spinning, TURN, 1, 120))
                .thenExecute(() -> {
                    assertSwappedEggGetsNoTurn(helper, spinning);
                    newSpins[1] = spinning.eggSpin(0);
                })
                .thenExecuteAfter(
                        100,
                        () -> {
                            assertRests(helper, gripped);
                            assertRests(helper, spinning);
                            assertSpin(helper, gripped, 0, newSpins[0]);
                            assertSpin(helper, spinning, 0, newSpins[1]);
                        })
                .thenSucceed();
    }

    private static void assertSwappedEggGetsNoTurn(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        ArmEvent turn = incubator.armEvent();
        incubator.removeItem(0, 1);
        putEgg(helper, incubator);
        assertReturnsNow(helper, incubator.armEvent(), turn);
        assertQuarterSpin(helper, incubator, 0);
        assertWait(helper, incubator, 0, 0);
    }

    /** A drag keeps the shown spin in the update tag. Taking the egg out clears it at once. */
    public static void aMoveDuringATurnSendsTheShownAngleAndARemovalDoesNot(GameTestHelper helper) {
        var moved = withEggs(helper, MASTER, DUE);
        var taken = withEggs(helper, SECOND, DUE);
        halfTurnsInPlace(moved, 5);
        var player = makeMenuPlayer(helper, MASTER);
        var sequence = helper.startSequence();
        // Round the two quarter turns up to the next whole server tick.
        int[] ticks = {100, 108, 120, 133, 140};
        double[] shown = {18, 46.8, 90, 136.8, 162};
        for (int i = 0; i < ticks.length; i++) {
            int tick = ticks[i];
            double degrees = shown[i];
            int x = i % 2 == 0 ? RIGHT_PX : MID_PX;
            sequence.thenWaitUntil(() -> reach(helper, moved, TURN, 1, tick))
                    .thenExecute(() -> {
                        ArmEvent turn = moved.armEvent();
                        double shownSpin = turn.spinAtStart() + degrees;
                        helper.assertTrue(moved.moveEgg(player, 0, x, MID_PY), "drag failed");
                        var copy = client(helper, moved);
                        ArmEvent back = copy.armEvent();
                        assertReturnsNow(helper, back, turn);
                        helper.assertTrue(back.movedEgg(), "the move was lost");
                        helper.assertValueEqual(back.to(), turn.to(), "the old grip");
                        helper.assertFalse(
                                ArmSolver.grip(copy.eggSpot(0)).equals(turn.to()), "same grip");
                        assertNear(helper, back.spinAtStart(), shownSpin, "shown spin");
                        assertQuarterSpin(helper, copy, 0);
                        checkSettlingEgg(helper, copy, shownSpin);
                        if (tick == 100) {
                            helper.assertValueEqual(taken.armEvent().kind(), TURN, "other arm");
                            checkRemoval(helper, taken);
                        }
                    });
        }
        sequence.thenExecute(() -> checkRemoval(helper, moved)).thenSucceed();
    }

    /** Sample the update at each tick, with the direction that this drag actually got. */
    private static void checkSettlingEgg(
            GameTestHelper helper, IncubatorBlockEntity copy, double shownSpin) {
        ArmEvent back = copy.armEvent();
        double way = Math.IEEEremainder(shownSpin - copy.eggSpin(0), 360);
        var spot = copy.eggSpot(0);
        var lean = new ArmTimeline.EggLean();
        double lastTilt = Math.acos(-back.to().dirY());
        double lastSide = Math.atan2(back.to().dirX(), -back.to().dirZ());
        for (int tick = 0; tick <= 65; tick++) {
            long time = back.startGameTime() + tick;
            double spin = ArmTimeline.returnSpin(back, copy.eggSpin(0), time, 0);
            double left = Math.copySign(Math.max(0, Math.abs(way) - tick * 3.6), way);
            assertNear(helper, spin, copy.eggSpin(0) + left, "spin at " + tick);
            lean.set(spot, back, 0, time, 0);
            double yaw = Math.IEEEremainder(lean.sideRadians() - lastSide, 2 * Math.PI);
            double step = Math.hypot(yaw, lean.tiltRadians() - lastTilt);
            helper.assertTrue(
                    Math.toDegrees(step) <= (tick == 0 ? 0.01 : 3.601), "lean at " + tick);
            lastSide = lean.sideRadians();
            lastTilt = lean.tiltRadians();
        }
        assertNear(helper, Math.cos(lastTilt), spot.dirY(), "tilt at rest");
        assertNear(helper, -Math.sin(lastSide) * Math.sin(lastTilt), spot.dirX(), "x at rest");
        assertNear(helper, Math.cos(lastSide) * Math.sin(lastTilt), spot.dirZ(), "z at rest");
    }

    private static void checkRemoval(GameTestHelper helper, IncubatorBlockEntity incubator) {
        helper.assertFalse(incubator.removeItem(0, 1).isEmpty(), "no egg to take");
        helper.assertTrue(incubator.getItem(0).isEmpty(), "the old egg stayed");
        ArmEvent back = client(helper, incubator).armEvent();
        helper.assertValueEqual(back.kind(), RETURN, "return after removal");
        helper.assertFalse(back.movedEgg(), "the removed egg still turns");
        assertNear(helper, back.spinAtStart(), 0, "removed spin");
        putEgg(helper, incubator);
        var copy = client(helper, incubator);
        assertKind(helper, copy, 0, EggKind.INCUBATING);
        assertQuarterSpin(helper, copy, 0);
        helper.assertFalse(copy.armEvent().movedEgg(), "the new egg inherited a turn");
    }

    /** The moved egg keeps its wait, so the arm comes again for it, to the new spot. */
    public static void aMovedEggEndsItsTurn(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE);
        var player = makeMenuPlayer(helper, MASTER);
        ArmEvent[] moves = new ArmEvent[2];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 100))
                .thenExecute(() -> {
                    moves[0] = incubator.armEvent();
                    helper.assertTrue(
                            incubator.moveEgg(player, 0, RIGHT_PX, MID_PY), "the egg did not move");
                    moves[1] = incubator.armEvent();
                    assertReturnsNow(helper, moves[1], moves[0]);
                    assertQuarterSpin(helper, incubator, 0);
                    helper.assertTrue(
                            count(helper, incubator, 0, TURN_WAIT) > DUE, "the wait is lost");
                })
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() -> {
                    ArmEvent again = incubator.armEvent();
                    helper.assertValueEqual(
                            again.startGameTime() - moves[1].startGameTime(),
                            (long) SEARCH_AGAIN,
                            "ticks from the return to the next turn");
                    helper.assertValueEqual(
                            again.to(), ArmSolver.grip(incubator.eggSpot(0)), "the new grip");
                    helper.assertFalse(again.to().equals(moves[0].to()), "the old spot");
                })
                .thenSucceed();
    }

    /** The egg dies of its stall under the claw. */
    public static void anEggThatDiesDuringItsTurnMakesTheArmReturn(GameTestHelper helper) {
        var incubator = laid(helper, place(helper, MASTER), DUE);
        var supply = new Supply(helper, incubator);
        ArmEvent[] turn = new ArmEvent[1];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 100))
                .thenExecute(() -> {
                    turn[0] = incubator.armEvent();
                    supply.set(false);
                    setCount(helper, incubator, 0, "stall", 5995);
                    helper.assertValueEqual(incubator.armEvent(), turn[0], "the turn");
                })
                .thenWaitUntil(() -> assertKind(helper, incubator, 0, EggKind.DEAD))
                .thenExecute(() -> {
                    assertReturnsNow(helper, incubator.armEvent(), turn[0]);
                    assertSpin(helper, incubator, 0, 0);
                })
                .thenSucceed();
    }

    /** The power goes at tick 50: the egg still gets its turn, and the next one gets none. */
    public static void aTurnThatBeganRunsOnWithNoPower(GameTestHelper helper) {
        var incubator = laid(helper, place(helper, MASTER), DUE + 1, DUE);
        halfTurnsInPlace(incubator, 1);
        var supply = new Supply(helper, incubator);
        var events = record(helper, incubator);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 50))
                .thenExecute(() -> supply.set(false))
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 1, 0))
                .thenExecute(() -> {
                    assertChain(helper, events, 0);
                    assertSpin(helper, incubator, 0, 180);
                    assertWait(helper, incubator, 0, 0);
                })
                .thenExecuteAfter(
                        150,
                        () -> {
                            assertRests(helper, incubator);
                            helper.assertValueEqual(events.size(), 2, "the moves " + events);
                            helper.assertFalse(incubator.lid().up(), "the lid is still up");
                            supply.set(true);
                        })
                .thenExecuteAfter(
                        2,
                        () ->
                                helper.assertValueEqual(
                                        incubator.armEvent().place(), 1, "the turn with power"))
                .thenSucceed();
    }

    // The sounds.

    /** One sound of the arm and the tick in which it played. */
    private record ArmSound(Identifier event, long tick) {}

    /** Returns a list that gets each sound of the arm from now on, with its game tick. */
    private static List<ArmSound> recordSounds(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        var events =
                List.of(
                        IncubatorSounds.ARM_SWING_ID,
                        IncubatorSounds.ARM_REACH_ID,
                        IncubatorSounds.ARM_GRIP_ID,
                        IncubatorSounds.ARM_TURN_ID);
        int[] counts = new int[events.size()];
        List<ArmSound> heard = new ArrayList<>();
        helper.onEachTick(() -> {
            for (int i = 0; i < counts.length; i++) {
                int count = incubator.armSounds(events.get(i));
                for (; counts[i] < count; counts[i]++) {
                    heard.add(new ArmSound(events.get(i), now(helper)));
                }
            }
        });
        return heard;
    }

    /** Checks all sounds of the arm, each with its ticks from the start of the first turn. */
    private static void assertSounds(
            GameTestHelper helper, List<ArmSound> heard, long start, ArmSound... expected) {
        List<ArmSound> fromStart = new ArrayList<>();
        for (ArmSound sound : heard) {
            fromStart.add(new ArmSound(sound.event(), sound.tick() - start));
        }
        helper.assertValueEqual(fromStart, List.of(expected), "the sounds of the arm");
    }

    /** The first turn takes 155 ticks, the next one 110, and then the arm goes back. */
    public static void eachPhaseSoundsOnceAtItsFirstTick(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE + 1, DUE);
        var heard = recordSounds(helper, incubator);
        long[] start = new long[1];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() -> start[0] = incubator.armEvent().startGameTime())
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 2, 0))
                .thenWaitUntil(() -> assertRests(helper, incubator))
                .thenExecute(() ->
                        assertSounds(
                                helper,
                                heard,
                                start[0],
                                new ArmSound(IncubatorSounds.ARM_SWING_ID, 20),
                                new ArmSound(IncubatorSounds.ARM_REACH_ID, 55),
                                new ArmSound(IncubatorSounds.ARM_GRIP_ID, 85),
                                new ArmSound(IncubatorSounds.ARM_TURN_ID, 95),
                                new ArmSound(IncubatorSounds.ARM_GRIP_ID, 145),
                                new ArmSound(IncubatorSounds.ARM_REACH_ID, 165),
                                new ArmSound(IncubatorSounds.ARM_GRIP_ID, 195),
                                new ArmSound(IncubatorSounds.ARM_TURN_ID, 205),
                                new ArmSound(IncubatorSounds.ARM_GRIP_ID, 255),
                                new ArmSound(IncubatorSounds.ARM_REACH_ID, 275),
                                new ArmSound(IncubatorSounds.ARM_SWING_ID, 295)))
                .thenSucceed();
    }

    /** The screen holds the lid up, so the turn starts 20 ticks in the past, with its swing. */
    public static void aTurnThatStartsWithTheLidUpPlaysNoPastSound(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE - 40);
        var heard = recordSounds(helper, incubator);
        long[] start = new long[1];
        open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() -> {
                    start[0] = incubator.armEvent().startGameTime();
                    helper.assertValueEqual(now(helper) - start[0], 20L, "the turn's age");
                })
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 1, 0))
                .thenWaitUntil(() -> assertRests(helper, incubator))
                .thenExecute(() ->
                        assertSounds(
                                helper,
                                heard,
                                start[0],
                                new ArmSound(IncubatorSounds.ARM_SWING_ID, 20),
                                new ArmSound(IncubatorSounds.ARM_REACH_ID, 55),
                                new ArmSound(IncubatorSounds.ARM_GRIP_ID, 85),
                                new ArmSound(IncubatorSounds.ARM_TURN_ID, 95),
                                new ArmSound(IncubatorSounds.ARM_GRIP_ID, 145),
                                new ArmSound(IncubatorSounds.ARM_REACH_ID, 165),
                                new ArmSound(IncubatorSounds.ARM_SWING_ID, 185)))
                .thenSucceed();
    }

    // The directions and the faces.

    /** Twenty new eggs and twenty drags of one: each gets one of four faces, and all four come. */
    public static void aNewEggGetsAQuarterTurnSpin(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        helper.getLevel().getRandom().setSeed(7);
        List<Float> laid = new ArrayList<>();
        List<Float> dragged = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            incubator.removeItem(0, 1);
            putEgg(helper, incubator);
            assertQuarterSpin(helper, incubator, 0);
            laid.add(incubator.eggSpin(0));
            helper.assertTrue(incubator.moveEgg(player, 0, RIGHT_PX, MID_PY), "drag failed");
            assertQuarterSpin(helper, incubator, 0);
            dragged.add(incubator.eggSpin(0));
        }
        helper.assertValueEqual(laid.stream().distinct().count(), 4L, "the faces of new eggs");
        helper.assertValueEqual(dragged.stream().distinct().count(), 4L, "the faces after a drag");
        helper.succeed();
    }

    /** The egg keeps its foot. It lies at its old spot until the end of the turn. */
    public static void aTurnChangesTheDirectionAndTheFace(GameTestHelper helper) {
        var incubator = withRex(helper, MASTER);
        drawNewDirection(incubator, 1);
        EggSpot old = incubator.eggSpot(REX);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecute(() -> {
                    ArmEvent turn = incubator.armEvent();
                    assertNewSpot(helper, turn.turnTo(), old);
                    helper.assertValueEqual(turn.spinAtEnd(), 90F, "the spin at the end");
                })
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, FIRST_TURN - 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(incubator.eggSpot(REX), old, "the spot in the turn");
                    assertSpin(helper, incubator, REX, 0);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            reach(helper, incubator, RETURN, 1, 0);
                            assertNewSpot(helper, incubator.eggSpot(REX), old);
                            assertSpin(helper, incubator, REX, 90);
                        })
                .thenSucceed();
    }

    /** Checks the direction that {@link #drawNewDirection} gives. */
    private static void assertNewSpot(GameTestHelper helper, @Nullable EggSpot spot, EggSpot old) {
        EggSpot expected = EggSpot.of(old.x(), old.z(), 47, -60, old.shape());
        helper.assertTrue(spot != null, "the egg gets no new direction");
        helper.assertValueEqual(spot.x(), expected.x(), "the foot's x");
        helper.assertValueEqual(spot.z(), expected.z(), "the foot's z");
        assertNear(helper, spot.dirX(), expected.dirX(), "the direction x");
        assertNear(helper, spot.dirY(), expected.dirY(), "the direction y");
        assertNear(helper, spot.dirZ(), expected.dirZ(), "the direction z");
    }

    /** Both arms try the same direction. The egg that lies alone gets it. */
    public static void aFullBedTurnsInPlaceAndStillChangesTheFace(GameTestHelper helper) {
        var full = withEggs(helper, MASTER, 0, 0, 0, 0, DUE, 0, 0, 0, 0);
        var alone = withRex(helper, SECOND);
        float[] draws = new float[2 * ArmClearance.RANDOM_TRIES + 1];
        for (int i = 0; i < draws.length - 1; i += 2) {
            draws[i] = NEW_PITCH;
            draws[i + 1] = 0.75F;
        }
        draws[draws.length - 1] = drawOf(3);
        full.queueArmRolls(draws);
        alone.queueArmRolls(draws);
        EggSpot old = full.eggSpot(REX);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, full, TURN, 1, 0))
                .thenExecute(() -> {
                    helper.assertValueEqual(full.armEvent().place(), REX, "the egg of the turn");
                    helper.assertTrue(alone.armEvent().turnTo() != null, "no way for one egg");
                    helper.assertTrue(full.armEvent().turnTo() == null, "a way in a full bed");
                })
                .thenWaitUntil(() -> reach(helper, full, RETURN, 1, 0))
                .thenExecute(() -> {
                    helper.assertValueEqual(full.eggSpot(REX), old, "the spot");
                    assertSpin(helper, full, REX, 270);
                })
                .thenSucceed();
    }

    /** The new egg would fit beside the old spot of the egg in the claw, but not beside its new. */
    public static void noEggIsPlacedOnTheTargetOfATurn(GameTestHelper helper) {
        var incubator = withRex(helper, MASTER);
        drawNewDirection(incubator, 2);
        int px = 20;
        int py = 81;
        EggSpot old = incubator.eggSpot(REX);
        helper.assertTrue(rexFits(px, py, old), "no room beside the old spot");
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 10))
                .thenExecute(() -> {
                    helper.assertFalse(
                            rexFits(px, py, incubator.armEvent().turnTo()),
                            "there is room beside the new spot");
                    helper.assertFalse(
                            offerEgg(helper, incubator, rexEgg(), px, py),
                            "an egg lies on the target");
                    // Far from the way, the bed takes an egg in the turn.
                    helper.assertTrue(
                            offerEgg(helper, incubator, rexEgg(), RIGHT_PX, 81), "no egg at all");
                })
                .thenSucceed();
    }

    private static boolean rexFits(int px, int py, EggSpot... others) {
        return ArmClearance.spotFits(
                IncubatorRules.nestX(px),
                IncubatorRules.nestZ(py),
                EggShapes.TYRANNOSAURUS,
                others,
                others.length);
    }

    /** The new egg would fit beside the old and the new spot, but the turning egg cuts it. */
    public static void noEggIsPlacedIntoThePathOfATurn(GameTestHelper helper) {
        var incubator = withRex(helper, MASTER);
        drawNewDirection(incubator, 2);
        int px = 14;
        int py = 54;
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 10))
                .thenExecute(() -> {
                    helper.assertTrue(
                            rexFits(px, py, incubator.eggSpot(REX), incubator.armEvent().turnTo()),
                            "no room beside the two spots");
                    helper.assertFalse(
                            offerEgg(helper, incubator, rexEgg(), px, py), "an egg in the path");
                })
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 1, 0))
                .thenExecute(() ->
                        helper.assertTrue(
                                offerEgg(helper, incubator, rexEgg(), px, py),
                                "no egg after the turn"))
                .thenSucceed();
    }

    /**
     * One egg gets ready while the claw swings it, and settles at its new spot from where it is.
     * The other one gets ready before the claw is there, and stays at its old spot.
     */
    public static void anEggThatGetsReadyInMidTurnSettlesAtASpotThatFits(GameTestHelper helper) {
        var early = withRex(helper, MASTER);
        var swinging = withRex(helper, SECOND);
        drawNewDirection(early, 2);
        drawNewDirection(swinging, 2);
        EggSpot old = swinging.eggSpot(REX);
        ArmEvent[] turns = new ArmEvent[2];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, early, TURN, 1, 60))
                .thenExecute(() -> {
                    turns[0] = early.armEvent();
                    early.finishRunsNow();
                })
                .thenWaitUntil(() -> assertKind(helper, early, REX, EggKind.READY))
                .thenExecute(() -> checkSettles(helper, early, turns[0], old))
                .thenWaitUntil(() -> reach(helper, swinging, TURN, 1, 119))
                .thenExecute(() -> {
                    turns[1] = swinging.armEvent();
                    swinging.finishRunsNow();
                })
                .thenWaitUntil(() -> assertKind(helper, swinging, REX, EggKind.READY))
                .thenExecute(() -> {
                    assertNewSpot(helper, swinging.eggSpot(REX), old);
                    checkSettles(helper, swinging, turns[1], turns[1].turnTo());
                })
                .thenWaitUntil(() -> assertRests(helper, swinging))
                .thenExecute(() -> {
                    assertNewSpot(helper, swinging.eggSpot(REX), old);
                    helper.assertTrue(
                            ArmClearance.fits(swinging.eggSpot(REX), new EggSpot[0], 0),
                            "the ready egg does not fit");
                })
                .thenSucceed();
    }

    /** Checks an egg that got ready in this tick: it starts where the claw let go of it. */
    private static void checkSettles(
            GameTestHelper helper, IncubatorBlockEntity incubator, ArmEvent turn, EggSpot spot) {
        ArmEvent back = incubator.armEvent();
        assertReturnsNow(helper, back, turn);
        helper.assertTrue(back.movedEgg(), "the egg does not settle");
        helper.assertValueEqual(incubator.eggSpot(REX), spot, "the spot of the ready egg");
        var before = new ArmTimeline.EggLean();
        before.set(spot, turn, REX, now(helper), 0);
        var after = new ArmTimeline.EggLean();
        after.set(spot, back, REX, now(helper), 0);
        assertNear(helper, after.sideRadians(), before.sideRadians(), "the side of the lean");
        assertNear(helper, after.tiltRadians(), before.tiltRadians(), "the tilt of the lean");
        assertNear(
                helper,
                back.spinAtStart(),
                ArmTimeline.eggSpin(turn, now(helper), 0),
                "the spin of the lean");
    }

    /** Three eggs with the same wait: the picks, the ways and the faces come from the queue. */
    public static void twoIncubatorsWithTheSameQueuedRollsTurnAlike(GameTestHelper helper) {
        var first = withEggs(helper, MASTER, DUE, DUE, DUE);
        var second = withEggs(helper, SECOND, DUE, DUE, DUE);
        Random random = new Random(7);
        float[] draws = new float[200];
        for (int i = 0; i < draws.length; i++) {
            draws[i] = random.nextFloat();
        }
        first.queueArmRolls(draws);
        second.queueArmRolls(draws);
        var firstMoves = record(helper, first);
        var secondMoves = record(helper, second);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, first, RETURN, 3, 0))
                .thenExecute(() -> {
                    helper.assertValueEqual(secondMoves, firstMoves, "the moves");
                    for (int place = 0; place < 3; place++) {
                        helper.assertValueEqual(
                                second.eggSpot(place), first.eggSpot(place), "spot " + place);
                        assertSpin(helper, second, place, first.eggSpin(place));
                    }
                })
                .thenSucceed();
    }
}
