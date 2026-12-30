package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.CORE;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.beside;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.place;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorMenuGameTests.clientCopy;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorMenuGameTests.open;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;
import static net.dumbcode.projectnublar.power.rule.LineWait.SETTLE_WAIT_TICKS;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.gametest.machine.CommonSwitchTestEnvironment;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Reading;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Overloads after the level feed, including line prices, mixed sources and grid memory. */
public final class AdvancedGeneratorOverloadGameTests {
    private static final BlockPos PORT = AdvancedGeneratorFixtures.RIGHT;
    private static final BlockPos BEND = PORT.above().east(10).south(8);
    private static final BlockPos END = BEND.west(16).south(4);

    private AdvancedGeneratorOverloadGameTests() {
        throw new AssertionError();
    }

    // Empty Basic Generators carry power to ten loads without adding supply or cable loss.
    // The first load can also touch an independent source one block farther west.
    private static List<TestConsumerBlockEntity> load(AdvancedGeneratorFixtures machine, int draw) {
        List<BlockPos> positions = new ArrayList<>(10);
        positions.add(AdvancedGeneratorFixtures.LEFT.west(3));
        for (int i = 0; i < 3; i++) {
            BlockPos branch = AdvancedGeneratorFixtures.LEFT.west(i);
            placeGenerator(machine.helper(), branch).setSwitchedOn(false);
            positions.add(branch.north());
            positions.add(branch.south());
            positions.add(branch.above());
        }
        return machine.consumers(positions, draw);
    }

    private static void rate(TestConsumerBlockEntity consumer, int draw) {
        consumer.setRatedDrawFePerTick(draw);
        consumer.setDrainFePerTick(draw);
    }

    private static void changeLoad(List<TestConsumerBlockEntity> consumers, int draw) {
        for (var consumer : consumers) {
            rate(consumer, draw);
        }
    }

    private static void assertPaid(
            GameTestHelper helper, List<TestConsumerBlockEntity> consumers, long each) {
        for (var consumer : consumers) {
            helper.assertValueEqual(consumer.receivedFe(), each, "FE at " + consumer.getBlockPos());
        }
    }

    private static long received(List<TestConsumerBlockEntity> consumers) {
        long total = 0;
        for (var consumer : consumers) {
            total += consumer.receivedFe();
        }
        return total;
    }

    private static AdvancedGeneratorFixtures full(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(0);
        machine.fill();
        return machine;
    }

    private static void assertRunning(AdvancedGeneratorFixtures machine, boolean riding) {
        machine.assertState(State.ON);
        machine.helper().assertValueEqual(machine.core().isOverloaded(), riding, "ride flag");
    }

    private static void assertKeptTrip(AdvancedGeneratorFixtures machine, int stored) {
        machine.assertState(State.TRIPPED);
        machine.assertStored(stored);
        machine.helper().assertTrue(machine.core().staysTripped(), "missing kept trip");
    }

    private static void assertTrip(AdvancedGeneratorFixtures machine, int stored) {
        assertKeptTrip(machine, stored);
        machine.helper().assertFalse(machine.core().isOverloaded(), "ride survived trip");
    }

    private static GeneratorBlockEntity basic(GameTestHelper helper, BlockPos pos) {
        var generator = placeGenerator(helper, pos);
        generator.setItem(0, new ItemStack(Items.COAL));
        return generator;
    }

    /** Eighty post loads fit the rating. One more draws ten extra FE. */
    public static void advancedGeneratorRuns80PostsAndRidesAt81(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 80);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> assertPaid(helper, consumers, 80))
                .thenExecute(() -> changeLoad(consumers, 81))
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> assertPaid(helper, consumers, 161))
                .thenExecute(() -> machine.assertStored(79_190))
                .thenSucceed();
    }

    /** Checks every feed including the unpaid 397th and its dark endpoints. */
    public static void advancedGeneratorPays396FeedsThenTrips(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        long start = helper.getTick();
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        396,
                        () -> {
                            assertRunning(machine, true);
                            assertPaid(helper, consumers, 100 * (helper.getTick() - start));
                        })
                .thenExecute(() -> assertTrip(machine, 800))
                .thenExecute(() -> assertPaid(helper, consumers, 39_600))
                .thenExecute(() -> assertDark(helper, consumers))
                .thenSucceed();
    }

    /** Measures the time from the first paid feed to the first unpaid one. */
    public static void
            oneFullAdvancedGeneratorAt1000FeShows20SecondsAtTheStart10After200TicksAndTripsAfter396(
                    GameTestHelper helper) {
        var machine = full(helper);
        load(machine, 100);
        var menu = open(machine);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 396, 20))
                .thenExecuteAfter(200, () -> assertCountdown(machine, menu, 196, 10))
                .thenExecuteAfter(195, () -> assertCountdown(machine, menu, 1, 1))
                .thenExecuteAfter(1, () -> assertTrip(machine, 800))
                .thenExecute(() ->
                        assertNoCountdown(
                                machine, menu, "gui.projectnublar.advanced_generator.tripped"))
                .thenSucceed();
    }

    /** Both engines show the same time, even after the smaller reserve runs out. */
    public static void twoGeneratorsShowTheirCommonTime(GameTestHelper helper) {
        var first = place(helper);
        var second = beside(helper);
        first.running(60_000);
        second.running(20_000);
        load(first, 200);
        var firstMenu = open(first);
        var secondMenu = open(second);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertCountdown(first, firstMenu, 200, 10))
                .thenExecute(() -> assertCountdown(second, secondMenu, 200, 10))
                .thenExecuteAfter(100, () -> assertCountdown(first, firstMenu, 100, 5))
                .thenExecute(() -> assertCountdown(second, secondMenu, 100, 5))
                .thenSucceed();
    }

    /** The menu and hover box both leave the overload state in the first normal feed. */
    public static void whenTheLoadFallsBelowTheSupplyTheTextGoes(GameTestHelper helper) {
        var machine = full(helper);
        machine.core().showLoad(1000, 800);
        var consumers = load(machine, 100);
        var menu = open(machine);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 396, 20))
                .thenExecute(() -> changeLoad(consumers, 50))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() ->
                        assertNoCountdown(
                                machine, menu, "gui.projectnublar.advanced_generator.working"))
                .thenSucceed();
    }

    /** A stopped, empty neighbour gets the same deadline without the door's energy updates. */
    public static void aSteadyLoadSyncsTheTripTimeOnce(GameTestHelper helper) {
        var machine = full(helper);
        var observer = beside(helper);
        load(machine, 100);
        // Send the load before the ride so its periodic refresh cannot cause an update.
        observer.core().showLoad(1000, 800);
        long trip = helper.getLevel().getGameTime() + 397;
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertUpdates(observer, 1, trip))
                .thenExecuteAfter(1, () -> assertUpdates(observer, 2, trip))
                .thenExecuteAfter(100, () -> assertUpdates(observer, 2, trip))
                .thenExecute(() -> observer.core().showTripIn(305))
                .thenExecuteAfter(1, () -> assertUpdates(observer, 2, trip))
                .thenExecute(() -> observer.core().showTripIn(305))
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertValueEqual(
                                        observer.core().blockUpdatesSent(), 3, "11 ticks of drift"))
                .thenSucceed();
    }

    private static void assertUpdates(AdvancedGeneratorFixtures machine, int updates, long trip) {
        var helper = machine.helper();
        helper.assertValueEqual(machine.core().blockUpdatesSent(), updates, "display updates");
        helper.assertValueEqual(machine.update().getLongOr("trip_at_game_time", -1), trip, "trip");
    }

    /** The two reserves total ten million FE in this test's advanced buffer batch. */
    public static void aDeficitOf1FeShowsMoreThan32767SecondsOnTheScreenAndInTheHoverBox(
            GameTestHelper helper) {
        var machine = full(helper);
        machine.assertStored(10_000_000);
        beside(helper).running(800);
        var consumers = load(machine, 160);
        rate(consumers.getFirst(), 161);
        var menu = open(machine);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 10_000_000, 500_000))
                .thenSucceed();
    }

    /** A single update counts down on the hover clock between the fuel clock's changes. */
    public static void theHoverLinesKeyChangesWithEachShownSecond(GameTestHelper helper) {
        var machine = full(helper);
        load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            var client = machine.copy(machine.update());
                            long now = helper.getLevel().getGameTime();
                            for (int elapsed = 16; elapsed <= 396; elapsed += 20) {
                                long time = now + elapsed;
                                helper.assertTrue(
                                        client.hoverLinesKey(time - 1)
                                                != client.hoverLinesKey(time),
                                        "stale hover at " + elapsed);
                                assertHover(helper, client, time, 19 - (elapsed - 16) / 20);
                            }
                        })
                .thenSucceed();
    }

    /** The deficit rises from 200 to 500 with 79,000 FE left for the next ride feeds. */
    public static void aChangedLoadMovesTheTripTimeOnBothTheScreenAndTheHoverBox(
            GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        var menu = open(machine);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 396, 20))
                .thenExecute(() -> changeLoad(consumers, 130))
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 158, 8))
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 157, 8))
                .thenSucceed();
    }

    private static void assertCountdown(
            AdvancedGeneratorFixtures machine, AdvancedGeneratorMenu menu, int ticks, int seconds) {
        assertRunning(machine, true);
        var helper = machine.helper();
        long now = helper.getLevel().getGameTime();
        var tag = machine.update();
        helper.assertValueEqual(tag.getLongOr("trip_at_game_time", -1), now + ticks, "trip time");
        var screen = clientCopy(machine, menu);
        helper.assertValueEqual(screen.value(AdvancedGeneratorMenu.OVERLOADED), 1, "ride sent");
        helper.assertValueEqual(
                screen.value(AdvancedGeneratorMenu.TRIP_SECONDS), seconds, "screen");
        assertHover(helper, machine.copy(tag), now, seconds);
    }

    private static void assertHover(
            GameTestHelper helper, GeneratorBlockEntity client, long now, int seconds) {
        Component line = hoverState(client, now);
        helper.assertTrue(
                line.getContents() instanceof TranslatableContents text
                        && text.getKey()
                                .equals("gui.projectnublar.advanced_generator.overload_trip")
                        && text.getArgs().length == 1
                        && Integer.toString(seconds).equals(text.getArgs()[0]),
                "expected " + seconds + " s in " + line);
        var colour = line.getStyle().getColor();
        helper.assertTrue(
                colour != null && colour.getValue() == (HoverInfoProvider.FAULT_COLOUR & 0xFF_FFFF),
                "overload colour " + colour);
    }

    private static Component hoverState(GeneratorBlockEntity client, long now) {
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, now);
        return lines.get(1);
    }

    private static void assertNoCountdown(
            AdvancedGeneratorFixtures machine, AdvancedGeneratorMenu menu, String state) {
        var helper = machine.helper();
        var screen = clientCopy(machine, menu);
        helper.assertValueEqual(screen.value(AdvancedGeneratorMenu.OVERLOADED), 0, "ride left");
        helper.assertValueEqual(screen.value(AdvancedGeneratorMenu.TRIP_SECONDS), 0, "time left");
        var tag = machine.update();
        helper.assertValueEqual(tag.getLongOr("trip_at_game_time", 0), 0L, "old trip time");
        Component line = hoverState(machine.copy(tag), helper.getLevel().getGameTime());
        helper.assertTrue(
                line.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(state)
                        && text.getArgs().length == 0,
                "state " + line);
    }

    private static void assertDark(GameTestHelper helper, List<TestConsumerBlockEntity> consumers) {
        helper.assertFalse(networkAt(helper, CORE).isPowered(), "network still powered");
        for (var consumer : consumers) {
            helper.assertFalse(
                    consumer.isPowered(), "powered after trip at " + consumer.getBlockPos());
        }
    }

    /** Lowering demand cannot clear the breaker. Reset, wait one stroke, then pump. */
    public static void advancedGeneratorStaysTrippedUntilTwoPumpClicks(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(200);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertTrip(machine, 800))
                .thenExecute(() -> changeLoad(consumers, 80))
                .thenExecuteAfter(100, () -> assertTrip(machine, 800))
                .thenExecute(() -> assertPaid(helper, consumers, 100))
                .thenExecute(() -> machine.click(State.OFF))
                .thenExecuteAfter(15, () -> machine.click(State.STARTING))
                .thenExecuteAfter(62, () -> machine.assertState(State.STARTING))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> assertPaid(helper, consumers, 260))
                .thenSucceed();
    }

    /** Dropping to 500 FE clears the flag and lets the generator refill. */
    public static void advancedGeneratorDoesNotTripWhenTheLoadFallsInTime(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertRunning(machine, true))
                .thenExecute(() -> machine.assertStored(78_800))
                .thenExecute(() -> changeLoad(consumers, 50))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecuteAfter(12, () -> machine.assertStored(79_500))
                .thenExecute(() -> assertRunning(machine, false))
                .thenSucceed();
    }

    /** Breaks two loads, connects a branch, splits it off, then joins it again. */
    public static void advancedGeneratorDropsItsRideFlagWhenTheNetworkIsBuiltAgain(
            GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> breakAt(machine, consumers.get(8).getBlockPos()))
                .thenExecute(() -> breakAt(machine, consumers.get(9).getBlockPos()))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> rate(placeConsumer(helper, PORT.east()), 200))
                .thenExecute(() -> helper.setBlock(PORT, BlockInit.POWER_CONDUIT.get()))
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> breakAt(machine, helper.absolutePos(PORT)))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> helper.setBlock(PORT, BlockInit.POWER_CONDUIT.get()))
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenSucceed();
    }

    private static void breakAt(AdvancedGeneratorFixtures machine, BlockPos pos) {
        var helper = machine.helper();
        helper.assertTrue(machine.player().gameMode.destroyBlock(pos), "break refused at " + pos);
        helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "block stayed at " + pos);
    }

    /** A larger shortfall takes effect on the very next feed. */
    public static void advancedGeneratorRideFollowsARisingLoad(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 90);
        helper.startSequence()
                .thenExecuteAfter(1, () -> machine.assertStored(79_100))
                .thenExecute(() -> assertRunning(machine, true))
                .thenExecute(() -> changeLoad(consumers, 130))
                .thenExecuteAfter(1, () -> machine.assertStored(78_600))
                .thenExecute(() -> assertPaid(helper, consumers, 220))
                .thenExecute(() -> assertRunning(machine, true))
                .thenSucceed();
    }

    /** Full endpoints keep their ratings but take no more FE for the rest of 600 feeds. */
    public static void advancedGeneratorRideLastsWhileTheConsumersTakeLittle(
            GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        for (var consumer : consumers) {
            consumer.setDrainFePerTick(0);
        }
        helper.startSequence()
                .thenExecuteAfter(4, () -> assertPaid(helper, consumers, 350))
                .thenExecute(() -> machine.assertStored(78_900))
                .thenExecuteAfter(2, () -> machine.assertStored(80_000))
                .thenExecuteAfter(594, () -> assertRunning(machine, true))
                .thenExecute(() -> machine.assertStored(80_000))
                .thenExecute(() -> assertPaid(helper, consumers, 350))
                .thenSucceed();
    }

    /** Even ten FE of loss per feed refreshes the door on the fourth tick. */
    public static void advancedGeneratorSyncsItsEnergyEvery4TicksOnARide(GameTestHelper helper) {
        var machine = full(helper);
        load(machine, 81);
        var watch = new EnergyWatch(machine);
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(25, watch::checkRide)
                .thenExecute(
                        () -> helper.assertTrue(watch.fourTickIntervals >= 4, "sync intervals"))
                .thenSucceed();
    }

    private static final class EnergyWatch {
        private final AdvancedGeneratorFixtures machine;
        private int updates;
        private long lastSync = -1;
        private int fourTickIntervals;

        private EnergyWatch(AdvancedGeneratorFixtures machine) {
            this.machine = machine;
        }

        private void checkRide() {
            var helper = machine.helper();
            var core = machine.core();
            assertRunning(machine, true);
            long tick = helper.getTick();
            if (updates != core.blockUpdatesSent()) {
                if (lastSync >= 0 && tick - lastSync == 4) {
                    fourTickIntervals++;
                }
                lastSync = tick;
                updates = core.blockUpdatesSent();
                helper.assertValueEqual(core.syncedEnergy(), machine.stored() + 10, "last feed");
            }
            helper.assertTrue(tick - lastSync < 4, "stale sync at " + tick);
            helper.assertTrue(core.syncedEnergy() - machine.stored() <= 40, "over four feeds old");
        }
    }

    /** Reads real menu data after the feed and the door value at every update. */
    public static void advancedGeneratorDoorAndMenuAgreeOnTheStoredEnergy(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(40_000);
        load(machine, 80);
        helper.assertTrue(machine.useAt(CORE, Direction.SOUTH).consumesAction(), "menu use");
        helper.assertTrue(machine.player().containerMenu instanceof GeneratorMenu, "no menu");
        var menu = (GeneratorMenu) machine.player().containerMenu;
        helper.startSequence()
                .thenIdle(1)
                .thenExecute(() -> checkMenu(machine, menu))
                .thenExecute(() -> machine.fuel(1))
                .thenExecuteFor(3, () -> checkMenu(machine, menu))
                .thenExecute(
                        () -> helper.assertTrue(machine.core().blockUpdatesSent() >= 2, "updates"))
                .thenSucceed();
    }

    private static void checkMenu(AdvancedGeneratorFixtures machine, GeneratorMenu menu) {
        machine.assertStored(40_000);
        var helper = machine.helper();
        helper.assertValueEqual(menu.value(GeneratorMenu.STORED_ENERGY), 40_000, "menu FE");
        var reading = new Reading();
        machine.copy(machine.update()).read(reading, 0);
        helper.assertValueEqual(reading.storedFe(), 40_000, "door FE");
    }

    /** Two riders split 400 extra FE until one runs dry, then trip on the same unpaid feed. */
    public static void advancedGeneratorExtrasEqualTheNeedWithTwoRiders(GameTestHelper helper) {
        var first = place(helper);
        var second = beside(helper);
        first.running(60_000);
        second.running(20_000);
        var consumers = load(first, 200);
        long start = helper.getTick();
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        200, () -> checkPair(first, second, consumers, helper.getTick() - start))
                .thenExecute(() -> assertTrip(first, 800))
                .thenExecute(() -> assertTrip(second, 800))
                .thenExecute(() -> assertPaid(helper, consumers, 40_000))
                .thenExecute(() -> assertDark(helper, consumers))
                .thenSucceed();
    }

    private static void checkPair(
            AdvancedGeneratorFixtures first,
            AdvancedGeneratorFixtures second,
            List<TestConsumerBlockEntity> consumers,
            long feed) {
        assertRunning(first, true);
        assertRunning(second, true);
        int smaller = Math.max(0, 20_000 - 200 * (int) feed);
        second.assertStored(smaller);
        first.assertStored(80_000 - 400 * (int) feed - smaller);
        assertPaid(first.helper(), consumers, 200 * feed);
    }

    /** Only 900 FE are accepted. The unspent 100 FE of reserve cannot reach a part cable. */
    public static void advancedGeneratorRideGivesNoExtraToAnOutsideCable(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        var idle = consumers.getFirst();
        idle.setDrainFePerTick(0);
        idle.fill(350);
        BlockPos pos = PORT;
        helper.setBlock(pos, PowerTestInit.CABLE.get());
        var cable = helper.getBlockEntity(pos, TestCableBlockEntity.class);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> helper.assertValueEqual(received(consumers) - 350, 900L, "paid"))
                .thenExecute(() -> machine.assertStored(79_100))
                .thenExecuteAfter(1, () -> helper.assertValueEqual(cable.takenFe(), 0L, "extra FE"))
                .thenExecute(() -> {
                    changeLoad(consumers, 0);
                    consumers.forEach(consumer -> consumer.fill(350));
                })
                .thenExecuteAfter(2, () -> helper.assertTrue(cable.takenFe() > 0, "inactive cable"))
                .thenSucceed();
    }

    /** The Basic pays 200 and the Advanced Generator 1000. Only the Basic restarts at 150. */
    public static void advancedGeneratorAndBasicPay1000And200AndTripTogether(
            GameTestHelper helper) {
        var machine = full(helper);
        var basic = basic(helper, PORT);
        var consumers = load(machine, 120);
        long start = helper.getTick();
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        396,
                        () -> {
                            long feed = helper.getTick() - start;
                            assertMixedFeed(machine, basic, consumers, feed);
                        })
                .thenExecute(() -> assertTrip(machine, 800))
                .thenExecute(() -> assertBasicTrip(helper, basic))
                .thenExecute(() -> assertPaid(helper, consumers, 47_520))
                .thenExecute(() -> changeLoad(consumers, 25))
                .thenExecuteAfter(1, () -> assertBasicTrip(helper, basic))
                .thenExecute(() -> assertTrip(machine, 800))
                .thenExecute(() -> changeLoad(consumers, 15))
                .thenExecuteAfter(1, () -> assertTrip(machine, 800))
                .thenExecute(() -> helper.assertFalse(basic.isTripped(), "Basic stayed tripped"))
                .thenExecute(() -> assertPaid(helper, consumers, 47_540))
                .thenSucceed();
    }

    private static void assertMixedFeed(
            AdvancedGeneratorFixtures machine,
            GeneratorBlockEntity basic,
            List<TestConsumerBlockEntity> consumers,
            long feed) {
        var helper = machine.helper();
        assertRunning(machine, true);
        machine.assertStored(79_200 - 200 * (int) feed);
        helper.assertFalse(basic.isTripped(), "Basic tripped during ride");
        helper.assertValueEqual(basic.buffer().getEnergy(), 0, "Basic retained FE");
        assertPaid(helper, consumers, 120 * feed);
    }

    private static void assertBasicTrip(GameTestHelper helper, GeneratorBlockEntity basic) {
        helper.assertTrue(basic.isTripped(), "Basic did not hold its trip");
        helper.assertFalse(networkAt(helper, CORE).isPowered(), "tripped pair lit");
    }

    /** The first tick after the feed warns. The next warning is due 50 ticks later. */
    public static void theWarningPlaysWithinOneTickAndThenEvery50Ticks(GameTestHelper helper) {
        var machine = full(helper);
        load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> assertEvents(machine, 0, 0))
                .thenIdle(1)
                .thenExecuteFor(50, () -> assertEvents(machine, 1, 0))
                .thenExecuteFor(50, () -> assertEvents(machine, 2, 0))
                .thenExecute(() -> assertEvents(machine, 3, 0))
                .thenSucceed();
    }

    /** Two paid feeds give one warning before the breaker trips and stays tripped. */
    public static void theBreakerPlaysOnceAtTheTrip(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(400);
        load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertEvents(machine, 1, 0))
                .thenExecuteAfter(1, () -> assertTrip(machine, 800))
                .thenExecute(() -> assertEvents(machine, 1, 1))
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertValueEqual(
                                        GeneratorSounds.lastEdgeEvent(machine.core()),
                                        GeneratorSounds.ADVANCED.fuelOut(),
                                        "burning stopped"))
                .thenExecuteAfter(50, () -> assertEvents(machine, 1, 1))
                .thenSucceed();
    }

    /** A light load ends the warning. A new ride warns again without waiting 50 ticks. */
    public static void aLoadThatDropsEarlyGivesNoBreaker(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertEvents(machine, 1, 0))
                .thenExecute(() -> changeLoad(consumers, 50))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> assertEvents(machine, 1, 0))
                .thenExecute(() -> changeLoad(consumers, 100))
                .thenExecuteAfter(2, () -> assertEvents(machine, 2, 0))
                .thenExecute(() -> changeLoad(consumers, 50))
                .thenExecuteAfter(55, () -> assertEvents(machine, 2, 0))
                .thenSucceed();
    }

    /** The sums find a reserve, but the same feed cannot pay even once. */
    public static void anAlmostEmptyReserveGivesTheBreakerWithNoWarningFirst(
            GameTestHelper helper) {
        var machine = place(helper);
        machine.running(1);
        load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertTrip(machine, 801))
                .thenExecute(() -> assertEvents(machine, 0, 1))
                .thenExecuteAfter(1, () -> assertEvents(machine, 0, 1))
                .thenSucceed();
    }

    /** The last burn consumes the last fuel on the tick that would give the first warning. */
    public static void theEndOfTheFuelGivesNeither(GameTestHelper helper) {
        var machine = full(helper);
        machine.core().clearContent();
        var tag = machine.save();
        tag.putInt("burn_ticks_left", 2);
        tag.putInt("lit_item_burn_ticks", 3200);
        tag.putLong("last_burn_game_time", helper.getLevel().getGameTime());
        GridMemoryFixtures.load(helper, machine.core(), tag);
        load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> helper.assertFalse(machine.core().hasFuel(), "fuel left"))
                .thenExecuteAfter(1, () -> assertEvents(machine, 0, 0))
                .thenSucceed();
    }

    /** The stopped engine has coal and can cover the first deficit from its ordinary offer. */
    public static void aSwitchedOffGeneratorOfARidingLineGivesNoWarning(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(20_000);
        var off = beside(helper);
        off.fuel(1);
        off.core().buffer().setEnergy(800);
        load(machine, 100);
        var menu = open(machine);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 101, 6))
                .thenExecuteAfter(1, () -> assertCountdown(machine, menu, 100, 5))
                .thenExecute(() -> off.assertState(State.OFF))
                .thenExecute(() -> helper.assertTrue(off.core().isOverloaded(), "no ride"))
                .thenExecute(() -> assertEvents(machine, 1, 0))
                .thenExecute(() -> assertEvents(off, 0, 0))
                .thenSucceed();
    }

    private static void assertEvents(AdvancedGeneratorFixtures machine, int warnings, int trips) {
        var helper = machine.helper();
        var core = machine.core();
        helper.assertValueEqual(GeneratorSounds.warningEvents(core), warnings, "warnings");
        helper.assertValueEqual(GeneratorSounds.tripEvents(core), trips, "breaker trips");
    }

    /** An unfuelled engine on a riding network contributes its offer, never its reserve. */
    public static void advancedGeneratorRiderWithoutFuelGivesNoReserveAndShowsNoFuel(
            GameTestHelper helper) {
        var machine = full(helper);
        var empty = beside(helper);
        empty.running(5000);
        empty.core().clearContent();
        var consumers = load(machine, 180);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertRunning(machine, true))
                .thenExecute(() -> assertRunning(empty, true))
                .thenExecute(() -> assertEvents(machine, 1, 0))
                .thenExecute(() -> assertEvents(empty, 0, 0))
                .thenExecute(() -> empty.assertStored(3400))
                .thenExecute(() -> machine.assertStored(78_800))
                .thenExecute(() -> assertPaid(helper, consumers, 360))
                .thenExecute(
                        () -> helper.assertValueEqual(empty.core().rideReserveFe(), 0, "reserve"))
                .thenExecute(
                        () -> checkRideState(empty, "gui.projectnublar.advanced_generator.no_fuel"))
                .thenSucceed();
    }

    private static Component checkRideState(AdvancedGeneratorFixtures machine, String key) {
        var helper = machine.helper();
        var client = machine.copy(machine.update());
        var reading = new Reading();
        client.read(reading, 0);
        helper.assertTrue(reading.overloaded() && !reading.burning(), "client ride and fire");
        Component line = hoverState(client, helper.getLevel().getGameTime());
        helper.assertTrue(
                line.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(key),
                "expected " + key + " on the riding network, got " + line);
        return line;
    }

    /** The last burn removes supply, leaving the switch on and the buffer draining at 800. */
    public static void advancedGeneratorDoesNotTripAtTheEndOfItsFuel(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> machine.burnTicksLeft(1))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> helper.assertFalse(machine.core().hasFuel(), "coal left"))
                .thenExecute(() -> assertPaid(helper, consumers, 180))
                .thenExecuteAfter(1, () -> assertPaid(helper, consumers, 260))
                .thenExecute(() -> machine.assertStored(78_200))
                .thenExecute(() -> assertRunning(machine, false))
                .thenSucceed();
    }

    /** A trip from the Basic holds a stopped buffer but leaves the first click free. */
    public static void advancedGeneratorThatIsOffIsNotTrippedAndItsBufferIsHeld(
            GameTestHelper helper) {
        var machine = place(helper);
        machine.fill();
        var basic = basic(helper, PORT);
        var consumers = load(machine, 90);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertBasicTrip(helper, basic))
                .thenExecute(() -> assertHeld(machine, State.OFF))
                .thenExecute(() -> checkUnsavedHold(machine))
                .thenExecute(() -> assertPaid(helper, consumers, 0))
                .thenExecute(() -> machine.click(State.STARTING))
                .thenExecuteAfter(1, () -> assertHeld(machine, State.STARTING))
                .thenSucceed();
    }

    private static void assertHeld(AdvancedGeneratorFixtures machine, State state) {
        machine.assertState(state);
        machine.assertStored(80_000);
        machine.helper().assertValueEqual(machine.core().energyOnOfferFe(), 0, "held offer");
    }

    private static void checkUnsavedHold(AdvancedGeneratorFixtures machine) {
        var copy = machine.copy(machine.save());
        machine.helper().assertValueEqual(copy.energyOnOfferFe(), 800, "saved hold");
    }

    /** At tick 63 the new 800 and the Basic's 200 reach the consumers together. */
    public static void advancedGeneratorThatStartsJoinsATrippedNetwork(GameTestHelper helper) {
        var machine = place(helper);
        machine.fill();
        machine.fuel(1);
        var basic = basic(helper, PORT);
        var consumers = load(machine, 90);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertBasicTrip(helper, basic))
                .thenExecute(() -> machine.click(State.STARTING))
                .thenExecuteFor(
                        63,
                        () -> {
                            assertHeld(machine, State.STARTING);
                            assertPaid(helper, consumers, 0);
                        })
                .thenExecute(() -> assertRunning(machine, false))
                .thenExecute(() -> helper.assertFalse(basic.isTripped(), "Basic still tripped"))
                .thenExecute(() -> machine.assertStored(79_200))
                .thenExecute(() -> assertPaid(helper, consumers, 100))
                .thenSucceed();
    }

    /** A load added at 5600 FE gets 28 paid feeds, even during the power-on show. */
    public static void advancedGeneratorRidesAnOverloadInItsPowerOnShow(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        List<TestConsumerBlockEntity> consumers = new ArrayList<>(10);
        machine.startAndRun()
                .thenExecuteAfter(6, () -> machine.assertStored(5600))
                .thenExecute(() -> consumers.addAll(load(machine, 100)))
                .thenExecuteAfter(1, () -> machine.assertStored(5400))
                .thenExecuteFor(28, () -> assertRunning(machine, true))
                .thenExecute(() -> assertTrip(machine, 800))
                .thenExecute(() -> assertPaid(helper, consumers, 2800))
                .thenSucceed();
    }

    /** A new core has no saved ride. The rebuilt network starts one only while still needed. */
    public static void advancedGeneratorReloadInARideDecidesAgain(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        var restored = new AdvancedGeneratorFixtures[1];
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> restored[0] = machine.reload())
                .thenExecute(() -> assertRunning(restored[0], false))
                .thenExecuteAfter(1, () -> assertRunning(restored[0], true))
                .thenExecute(() -> restored[0].assertStored(78_800))
                .thenExecute(() -> restored[0] = restored[0].reload())
                .thenExecute(() -> changeLoad(consumers, 80))
                .thenExecuteAfter(1, () -> assertRunning(restored[0], false))
                .thenSucceed();
    }

    /** The Creative Generator still gives 256 FE per tick when the Advanced Generator trips. */
    public static void advancedGeneratorCreativeKeepsTheNetworkPowered(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(144);
        helper.setBlock(PORT, BlockInit.CREATIVE_GENERATOR.get());
        var consumers = load(machine, 120);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> assertPaid(helper, consumers, 120))
                .thenExecuteAfter(1, () -> assertTrip(machine, 800))
                .thenExecute(() -> helper.assertValueEqual(received(consumers), 1456L, "trip feed"))
                .thenExecuteAfter(
                        1, () -> helper.assertValueEqual(received(consumers), 1712L, "next"))
                .thenExecute(() -> helper.assertTrue(networkAt(helper, CORE).isPowered(), "dark"))
                .thenSucceed();
    }

    /** Its own batch restores the original switch even on a failed assertion or timeout. */
    public static void advancedGeneratorTripsDisabledDuringRideSharesSupply(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(400);
        var consumers = load(machine, 100);
        var disabled = new CommonSwitchTestEnvironment("power.overload_trips", false);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> machine.assertStored(200))
                .thenExecute(() -> disabled.setup(helper.getLevel()))
                .thenExecuteAfter(1, () -> machine.assertStored(0))
                .thenExecute(() -> assertPaid(helper, consumers, 200))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> assertPaid(helper, consumers, 280))
                .thenExecuteAfter(1, () -> assertPaid(helper, consumers, 360))
                .thenExecute(() -> assertRunning(machine, false))
                .thenSucceed();
    }

    // Four faces of the final conduit. Each costs 222.23 FE through 40 copper blocks.
    private static List<TestConsumerBlockEntity> line(AdvancedGeneratorFixtures machine) {
        var helper = machine.helper();
        helper.setBlock(PORT, BlockInit.POWER_CONDUIT.get());
        PowerNetworkGameTests.placeRun(helper, PORT.above(), 11);
        for (int i = 1; i <= 8; i++) {
            helper.setBlock(BEND.north(8 - i), BlockInit.POWER_CONDUIT.get());
        }
        PowerNetworkGameTests.placeRun(helper, BEND.west(16), 16);
        for (int i = 1; i <= 4; i++) {
            helper.setBlock(END.north(4 - i), BlockInit.POWER_CONDUIT.get());
        }
        return machine.consumers(List.of(END.west(), END.south(), END.above(), END.east()), 200);
    }

    /** One gold replacement cuts the price from 889 to 888 without reducing delivery. */
    public static void advancedGeneratorRidePaysForCopperAndGold(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(40_000);
        var consumers = line(machine);
        var middle = BEND;
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> assertPaid(helper, consumers, 200))
                .thenExecute(() -> machine.assertStored(39_911))
                .thenExecute(() -> breakAt(machine, helper.absolutePos(middle)))
                .thenExecute(() -> helper.setBlock(middle, BlockInit.GOLD_POWER_CONDUIT.get()))
                .thenExecuteAfter(1, () -> machine.assertStored(39_823))
                .thenExecute(() -> assertPaid(helper, consumers, 400))
                .thenExecuteAfter(1, () -> machine.assertStored(39_735))
                .thenExecute(() -> assertRunning(machine, true))
                .thenExecute(() -> assertPaid(helper, consumers, 600))
                .thenSucceed();
    }

    /** A kept trip prices the forty blocks until an active Basic can price the last one. */
    public static void advancedGeneratorTripKeepsItsLinePriceUntilAnotherSourceJoins(
            GameTestHelper helper) {
        var machine = place(helper);
        machine.running(0);
        var consumers = line(machine);
        helper.startSequence()
                .thenExecuteAfter(21, () -> assertTrip(machine, 800))
                .thenExecute(() -> assertShownLoad(machine, 889))
                .thenExecute(() -> changeLoad(consumers, 40))
                .thenExecute(() -> basic(helper, END.below()))
                .thenExecuteAfter(21, () -> assertShownLoad(machine, 161))
                .thenExecute(() -> assertTrip(machine, 800))
                .thenExecute(
                        () -> helper.assertTrue(networkAt(helper, CORE).isPowered(), "Basic off"))
                .thenSucceed();
    }

    private static void assertShownLoad(AdvancedGeneratorFixtures machine, int expected) {
        int shown = machine.copy(machine.update()).loadDemandFePerTick();
        machine.helper().assertValueEqual(shown, expected, "load with loss");
    }

    /** A positive reserve of 199 cannot meet a need of 200. No partial feed is made. */
    public static void advancedGeneratorSmallReserveTripsWithoutPaying(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(199);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertTrip(machine, 999))
                .thenExecute(() -> assertDark(helper, consumers))
                .thenExecuteAfter(1, () -> assertTrip(machine, 999))
                .thenExecute(() -> assertPaid(helper, consumers, 0))
                .thenSucceed();
    }

    /** A kept trip contributes neither supply nor FE to its neighbour's ride. */
    public static void advancedGeneratorKeptTripLetsAnotherRide(GameTestHelper helper) {
        var trip = full(helper);
        trip.core().setTripped(true);
        var other = beside(helper);
        other.running(20_000);
        var consumers = load(trip, 100);
        helper.startSequence()
                .thenExecuteAfter(3, () -> assertRunning(other, true))
                .thenExecute(() -> other.assertStored(19_400))
                .thenExecute(() -> assertKeptTrip(trip, 80_000))
                .thenExecute(() -> checkTrippedHover(trip))
                .thenExecute(() -> assertPaid(helper, consumers, 300))
                .thenSucceed();
    }

    private static void checkTrippedHover(AdvancedGeneratorFixtures trip) {
        var helper = trip.helper();
        Component state = checkRideState(trip, "gui.projectnublar.advanced_generator.tripped");
        var colour = state.getStyle().getColor();
        helper.assertTrue(
                colour != null && colour.getValue() == (HoverInfoProvider.FAULT_COLOUR & 0xFF_FFFF),
                "tripped state colour " + colour);
    }

    /** With no supply a kept trip holds a full stopped neighbour until reset. */
    public static void advancedGeneratorKeptTripHoldsAnOffNeighbour(GameTestHelper helper) {
        var trip = place(helper);
        trip.running(0);
        trip.core().setTripped(true);
        var off = beside(helper);
        off.fill();
        var consumers = load(trip, 80);
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(200, () -> assertHeld(off, State.OFF))
                .thenExecute(() -> assertPaid(helper, consumers, 0))
                .thenExecute(() -> assertTrip(trip, 0))
                .thenExecute(() -> trip.click(State.OFF))
                .thenExecuteAfter(1, () -> off.assertStored(79_200))
                .thenExecute(() -> assertPaid(helper, consumers, 80))
                .thenSucceed();
    }

    /** Joining a tripped Basic rules out another ride even with ample reserve. */
    public static void advancedGeneratorJoinsATrippedBasicAndTripsAtOnce(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        var basic = basic(helper, PORT.east());
        rate(placeConsumer(helper, PORT.east(2)), 300);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> helper.assertTrue(basic.isTripped(), "Basic never tripped"))
                .thenExecute(() -> helper.setBlock(PORT, BlockInit.POWER_CONDUIT.get()))
                .thenExecuteAfter(1, () -> assertTrip(machine, 79_800))
                .thenExecute(() -> assertBasicTrip(helper, basic))
                .thenExecute(() -> assertPaid(helper, consumers, 100))
                .thenSucceed();
    }

    /** Ordinary offers cover the first two feeds. Only the third draws an extra 200. */
    public static void advancedGeneratorOffBufferDelaysReserveUse(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(20_000);
        var off = beside(helper);
        off.core().buffer().setEnergy(1600);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> machine.assertStored(20_000))
                .thenExecute(() -> off.assertStored(800))
                .thenExecute(() -> helper.assertTrue(off.core().isLit(), "charged source dark"))
                .thenExecute(() -> assertPaid(helper, consumers, 160))
                .thenExecuteAfter(1, () -> machine.assertStored(20_000))
                .thenExecute(() -> off.assertStored(0))
                .thenExecute(() -> helper.assertFalse(off.core().isLit(), "empty source lit"))
                .thenExecute(() -> assertPaid(helper, consumers, 320))
                .thenExecuteAfter(1, () -> machine.assertStored(19_800))
                .thenExecute(() -> checkLightsOut(off))
                .thenExecute(() -> assertPaid(helper, consumers, 420))
                .thenExecute(() -> assertRunning(machine, true))
                .thenSucceed();
    }

    private static void checkLightsOut(AdvancedGeneratorFixtures off) {
        var helper = off.helper();
        var reading = new Reading();
        off.copy(off.update()).read(reading, 0);
        helper.assertFalse(reading.lit(), "empty source stayed lit on the client");
        helper.assertTrue(Math.abs(reading.litChangeAge() - 1) < 0.001f, "last feed's light edge");
        helper.assertValueEqual(
                off.save()
                        .getCompoundOrEmpty("projectnublar")
                        .getLongOr("lit_change_game_time", -1),
                helper.getLevel().getGameTime() - 1,
                "saved light edge");
    }

    /** Switching off the sole source ends the ride and leaves its ordinary offer. */
    public static void advancedGeneratorStoppedRiderDrainsAlone(GameTestHelper helper) {
        var machine = full(helper);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> machine.click(State.OFF))
                .thenExecuteAfter(1, () -> machine.assertState(State.OFF))
                .thenExecute(
                        () -> helper.assertFalse(machine.core().isOverloaded(), "still riding"))
                .thenExecute(() -> machine.assertStored(78_200))
                .thenExecute(() -> assertPaid(helper, consumers, 180))
                .thenSucceed();
    }

    /** A remaining Basic trips and holds the stopped rider's buffer. */
    public static void advancedGeneratorStoppedRiderIsHeldByTheBasic(GameTestHelper helper) {
        var machine = full(helper);
        var basic = basic(helper, PORT);
        var consumers = load(machine, 120);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> machine.click(State.OFF))
                .thenExecuteAfter(1, () -> assertBasicTrip(helper, basic))
                .thenExecute(() -> machine.assertState(State.OFF))
                .thenExecute(() -> machine.assertStored(79_000))
                .thenExecute(
                        () -> helper.assertValueEqual(machine.core().energyOnOfferFe(), 0, "held"))
                .thenExecute(() -> assertPaid(helper, consumers, 120))
                .thenSucceed();
    }

    /** A second engine's first burn covers the overload without a trip. */
    public static void advancedGeneratorSecondStartEndsTheRide(GameTestHelper helper) {
        var machine = full(helper);
        var second = beside(helper);
        second.fuel(1);
        var consumers = load(machine, 100);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> second.click(State.STARTING))
                .thenExecuteAfter(62, () -> assertRunning(machine, true))
                .thenExecute(() -> assertPaid(helper, consumers, 6300))
                .thenExecuteAfter(1, () -> assertRunning(machine, false))
                .thenExecute(() -> assertRunning(second, false))
                .thenExecute(() -> assertPaid(helper, consumers, 6460))
                .thenSucceed();
    }

    /** The first burn removes the copper loss and covers all 800 FE without a reserve. */
    public static void advancedGeneratorStartsOnTheDirectLine(GameTestHelper helper) {
        var run = new StartOnCopper(helper, 80);
        run.start(803)
                .thenExecute(() -> assertRunning(run.machine, false))
                .thenExecute(() -> run.machine.assertStored(0))
                .thenExecute(() -> run.assertDelivery(1600))
                .thenSucceed();
    }

    /** Even on the direct line, 810 FE must trip the engine on tick 63 before delivery. */
    public static void advancedGeneratorTripsOnStartAbove800(GameTestHelper helper) {
        var run = new StartOnCopper(helper, 81);
        run.start(813)
                .thenExecute(() -> assertTrip(run.machine, 800))
                .thenExecute(() -> assertDark(helper, run.consumers))
                .thenExecute(() -> run.assertDelivery(0))
                .thenSucceed();
    }

    // A stopped generator feeds through one copper block until the local engine starts.
    private static final class StartOnCopper {
        private final GameTestHelper helper;
        private final AdvancedGeneratorFixtures machine;
        private final List<TestConsumerBlockEntity> consumers;
        private PowerNetwork network;
        private long paths;
        private long paid;

        private StartOnCopper(GameTestHelper helper, int draw) {
            this.helper = helper;
            machine = place(helper);
            machine.fuel(1);
            BlockPos far = PORT.east().south();
            var off = place(helper, makeMenuPlayer(helper, far), far, Direction.NORTH);
            off.fill();
            off.assertState(State.OFF);
            helper.setBlock(PORT, BlockInit.POWER_CONDUIT.get());
            consumers = load(machine, draw);
        }

        private GameTestSequence start(int copperLoad) {
            machine.click(State.STARTING);
            return helper.startSequence()
                    .thenExecuteAfter(62, () -> checkCopperLine(copperLoad))
                    .thenExecuteAfter(1, this::checkDirectLine);
        }

        private void checkCopperLine(int copperLoad) {
            machine.assertState(State.STARTING);
            machine.assertStored(0);
            assertShownLoad(machine, copperLoad);
            network = networkAt(helper, CORE);
            helper.assertValueEqual(network.supplyFePerTick(), 0, "supply before start");
            helper.assertTrue(network.isPowered(), "stopped generator did not feed");
            paths = network.pathsComputed();
            paid = received(consumers);
            helper.assertTrue(paid > 0, "no energy crossed the copper line");
        }

        private void checkDirectLine() {
            helper.assertTrue(networkAt(helper, CORE) == network, "network rebuilt at start");
            helper.assertValueEqual(network.supplyFePerTick(), 800, "first burn");
            helper.assertValueEqual(network.pathsComputed(), paths + 1, "path passes at start");
            for (var consumer : consumers) {
                int loss = network.lineLossOf(consumer.getBlockPos());
                helper.assertValueEqual(loss, 0, "line loss at start");
            }
        }

        private void assertDelivery(long expected) {
            helper.assertValueEqual(received(consumers) - paid, expected, "FE on tick 63");
        }
    }

    /** A shared consumer keeps power from the network beyond it when this one trips. */
    public static void advancedGeneratorSharedConsumerStaysPowered(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(200);
        var consumers = load(machine, 100);
        var shared = consumers.getFirst();
        var other = AdvancedGeneratorFixtures.LEFT.west(4);
        basic(helper, other);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRunning(machine, true))
                .thenExecute(() -> helper.assertTrue(shared.isPowered(), "shared load dark"))
                .thenExecuteAfter(1, () -> assertTrip(machine, 800))
                .thenExecute(
                        () -> helper.assertFalse(networkAt(helper, CORE).isPowered(), "ride lit"))
                .thenExecute(
                        () -> helper.assertTrue(networkAt(helper, other).isPowered(), "other off"))
                .thenExecute(() -> helper.assertTrue(shared.isPowered(), "lost second supply"))
                .thenExecute(() -> helper.assertFalse(consumers.get(1).isPowered(), "unshared lit"))
                .thenSucceed();
    }

    /** Rebuilding across an unloaded chunk opens the line and shares only ordinary output. */
    public static void advancedGeneratorRideEndsWithNoTripOnAnOpenNetwork(GameTestHelper helper) {
        var grid = new Grid(helper, 10, GridMemoryFixtures.UNLOADED_CHUNKS_APART);
        var run = grid.run;
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(grid::homeRide)
                .thenExecuteAfter(1, () -> assertRunning(grid.machine, true))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> rate(run.placeConsumer(4), 240))
                .thenWaitUntil(() -> helper.assertTrue(run.assertNetwork().isOpen(), "line closed"))
                .thenExecute(grid::checkOpen)
                .thenExecuteAfter(1, grid::checkShortFeed)
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> grid.clear(5))
                .thenSucceed();
    }

    /** With no ticking source the line waits and the grid moves nothing, then it goes on. */
    public static void advancedGeneratorRideWaitsInGridMemory(GameTestHelper helper) {
        var grid = new Grid(helper, 11, GridMemoryFixtures.NOT_TICKING_CHUNKS_APART);
        var run = grid.run;
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(grid::awayRide)
                .thenExecuteAfter(1, () -> assertRunning(grid.machine, true))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, grid::assertPaused))
                .thenExecute(grid::recordPause)
                .thenExecuteFor(20, grid::assertUnpaid)
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, grid::assertResumed))
                .thenExecute(() -> grid.clear(4))
                .thenSucceed();
    }

    /**
     * The line waits 400 ticks for a source that does not tick, then runs without it: that source
     * keeps its energy and its fuel, and cannot restart the line search every feed.
     */
    public static void advancedGeneratorQuietMixedGridKeepsItsPathsAndSums(GameTestHelper helper) {
        var grid = new Grid(helper, 12, GridMemoryFixtures.NOT_TICKING_CHUNKS_APART);
        var run = grid.run;
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(grid::mixed)
                .thenExecuteAfter(2, grid::checkMixed)
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, grid::recordAway))
                .thenWaitUntil(grid::assertFedAgain)
                .thenExecute(grid::assertWaited)
                .thenExecuteAfter(2, grid::recordPasses)
                .thenIdle(1)
                .thenExecuteFor(20, grid::assertQuiet)
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> grid.clear(4))
                .thenSucceed();
    }

    // Each remote test owns its region. All placements and cleanup run with both chunks ready.
    private static final class Grid {
        private final GameTestHelper helper;
        private final SplitRun run;
        private final List<TestConsumerBlockEntity> consumers = new ArrayList<>(5);
        private AdvancedGeneratorFixtures machine;
        private AdvancedGeneratorFixtures tripped;
        private GeneratorBlockEntity away;
        private int stored;
        private int burnTicks;
        private long stoppedAt;
        private long paid;
        private long paths;
        private long sums;

        private Grid(GameTestHelper helper, int region, int distance) {
            this.helper = helper;
            run = SplitRun.forceLoad(helper, region, distance);
        }

        private void prepare(BlockPos pos, int draw) {
            run.placeRun();
            machine = AdvancedGeneratorFixtures.placeInRun(helper, pos);
            machine.running(0);
            machine.fill();
            for (int i = 0; i < 4; i++) {
                var consumer = run.placeConsumer(i);
                rate(consumer, draw);
                consumers.add(consumer);
            }
        }

        private void homeRide() {
            prepare(run.runStart.west(2).south(), 240);
        }

        private void awayRide() {
            prepare(run.generatorPos.south(), 240);
        }

        private void checkOpen() {
            assertRunning(machine, false);
            helper.assertTrue(run.assertNetwork().isPowered(), "open line dark");
            paid = received(consumers);
        }

        private void checkShortFeed() {
            assertRunning(machine, false);
            long delivered = received(consumers) - paid;
            helper.assertTrue(delivered > 0 && delivered < 800, "open share " + delivered);
        }

        private void assertPaused() {
            run.assertAllLoaded();
            helper.assertTrue(run.assertNetwork().holdsGridMemory(), "not in grid memory");
            helper.assertTrue(machine.core().lastTickGameTime() < run.level.getGameTime(), "tick");
        }

        private void recordPause() {
            AwayLineFixtures.assertVerdict(helper, machine.core().getBlockPos(), Verdict.WAIT);
            stored = machine.stored();
            paid = received(consumers);
            sums = run.assertNetwork().sumsComputed();
        }

        private void assertUnpaid() {
            assertPaused();
            machine.assertStored(stored);
            helper.assertValueEqual(received(consumers), paid, "paid while away");
            helper.assertValueEqual(run.assertNetwork().sumsComputed(), sums, "sums while away");
        }

        private void assertResumed() {
            run.assertReadyForPlacement();
            helper.assertFalse(run.assertNetwork().holdsGridMemory(), "still in grid memory");
            helper.assertTrue(run.assertNetwork().sumsComputed() > sums, "no fresh sums");
            helper.assertTrue(received(consumers) > paid, "no new feed");
            assertRunning(machine, true);
        }

        private void mixed() {
            prepare(run.runStart.west(2).south(), 180);
            tripped = AdvancedGeneratorFixtures.placeInRun(helper, run.runStart.west(4).south());
            tripped.running(1000);
            tripped.core().setTripped(true);
            away = run.placeGenerator();
            away.setItem(0, new ItemStack(Items.COAL));
            away.buffer().setEnergy(1200);
        }

        private void checkMixed() {
            helper.assertValueEqual(run.assertNetwork().sourceCount(), 3, "mixed sources");
            helper.assertTrue(run.assertNetwork().isPowered(), "mixed line dark");
            assertTrip(tripped, 1000);
            assertRunning(machine, false);
            helper.assertTrue(away.hasFuel(), "away source lost fuel");
        }

        /** Reads the far source in the first tick that it does not do. */
        private void recordAway() {
            run.assertAllLoaded();
            stoppedAt = away.lastTickGameTime();
            helper.assertTrue(stoppedAt < run.level.getGameTime(), "away ticks");
            stored = away.storedFe();
            burnTicks = away.burnTicksLeft();
            paid = received(consumers);
            helper.assertTrue(stored > 0 && burnTicks > 0, "away has nothing to keep");
        }

        private void assertFedAgain() {
            helper.assertTrue(received(consumers) > paid, "the near consumers wait");
        }

        private void assertWaited() {
            long waited = run.level.getGameTime() - stoppedAt;
            helper.assertTrue(waited > SETTLE_WAIT_TICKS, "the line waited " + waited + " ticks");
        }

        private void assertAwayKept() {
            run.assertAllLoaded();
            helper.assertValueEqual(away.lastTickGameTime(), stoppedAt, "away clock");
            helper.assertValueEqual(away.storedFe(), stored, "away buffer");
            helper.assertValueEqual(away.burnTicksLeft(), burnTicks, "away fuel");
        }

        private void recordPasses() {
            paths = run.assertNetwork().pathsComputed();
            sums = run.assertNetwork().sumsComputed();
        }

        private void assertQuiet() {
            checkMixed();
            assertAwayKept();
            helper.assertValueEqual(run.assertNetwork().pathsComputed(), paths, "new paths");
            helper.assertValueEqual(run.assertNetwork().sumsComputed(), sums, "new sums");
        }

        private void clear(int count) {
            if (tripped != null) {
                remove(tripped);
            }
            remove(machine);
            run.clear(count, null);
        }

        private void remove(AdvancedGeneratorFixtures generator) {
            generator.core().clearContent();
            run.level.setBlockAndUpdate(
                    generator.core().getBlockPos(), Blocks.AIR.defaultBlockState());
        }
    }
}
