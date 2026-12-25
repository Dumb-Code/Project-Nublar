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
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.editSave;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBed;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.plantMatter;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.powered;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.progress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.putEgg;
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
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
     * Checks that a move begins where the turn before it ended: at the egg of that turn, with the
     * claw open. The claw came down with a quarter turn and turned the egg by a half one: from 0 to
     * 270 degrees in an odd step of the chain, and from 360 back to 90 in an even one.
     */
    private static void assertStartsAtTheEndOf(
            GameTestHelper helper, ArmEvent turn, ArmEvent next) {
        assertHandAt(helper, next.from(), turn.to(), turn.chainStep() % 2 == 0 ? 90 : 270, 40);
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
        setSpin(helper, gripped, 0, 180);
        setSpin(helper, spinning, 0, 180);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, gripped, TURN, 1, 90))
                .thenExecute(() -> assertSwappedEggGetsNoTurn(helper, gripped))
                .thenWaitUntil(() -> reach(helper, spinning, TURN, 1, 120))
                .thenExecute(() -> assertSwappedEggGetsNoTurn(helper, spinning))
                .thenExecuteAfter(
                        100,
                        () -> {
                            assertRests(helper, gripped);
                            assertRests(helper, spinning);
                            assertSpin(helper, gripped, 0, 0);
                            assertSpin(helper, spinning, 0, 0);
                        })
                .thenSucceed();
    }

    private static void assertSwappedEggGetsNoTurn(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        ArmEvent turn = incubator.armEvent();
        incubator.removeItem(0, 1);
        putEgg(helper, incubator);
        assertReturnsNow(helper, incubator.armEvent(), turn);
        assertSpin(helper, incubator, 0, 0);
        assertWait(helper, incubator, 0, 0);
    }

    /** A drag keeps the shown spin in the update tag. Taking the egg out clears it at once. */
    public static void aMoveDuringATurnSendsTheShownAngleAndARemovalDoesNot(GameTestHelper helper) {
        var moved = withEggs(helper, MASTER, DUE);
        var taken = withEggs(helper, SECOND, DUE);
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
                        helper.assertTrue(moved.moveEgg(player, 0, x, MID_PY), "drag failed");
                        var copy = client(helper, moved);
                        ArmEvent back = copy.armEvent();
                        assertReturnsNow(helper, back, turn);
                        helper.assertTrue(back.movedEgg(), "the move was lost");
                        helper.assertValueEqual(back.to(), turn.to(), "the old grip");
                        helper.assertFalse(
                                ArmSolver.grip(copy.eggSpot(0)).equals(turn.to()), "same grip");
                        assertNear(helper, back.spinAtStart(), degrees, "shown spin");
                        assertSpin(helper, copy, 0, 0);
                        checkSettlingEgg(helper, copy, degrees);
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
            GameTestHelper helper, IncubatorBlockEntity copy, double degrees) {
        ArmEvent back = copy.armEvent();
        var spot = copy.eggSpot(0);
        var lean = new ArmTimeline.EggLean();
        double lastTilt = Math.acos(-back.to().dirY());
        double lastSide = Math.atan2(back.to().dirX(), -back.to().dirZ());
        for (int tick = 0; tick <= 65; tick++) {
            long time = back.startGameTime() + tick;
            double spin = ArmTimeline.returnSpin(back, copy.eggSpin(0), time, 0);
            assertNear(helper, spin, Math.max(0, degrees - tick * 3.6), "spin at " + tick);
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
        assertSpin(helper, copy, 0, 0);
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
                    assertSpin(helper, incubator, 0, 0);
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
}
