package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.CORE;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.place;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Reading;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Server pump timing, furnace clock, saves and the fields sent to a new observer. */
public final class AdvancedGeneratorBreakerGameTests {
    private AdvancedGeneratorBreakerGameTests() {
        throw new AssertionError();
    }

    /** Starts dark and accepts the very first stroke even with no fuel. */
    public static void advancedGeneratorStartsOff(GameTestHelper helper) {
        var machine = place(helper);
        machine.assertState(State.OFF);
        machine.assertStored(0);
        helper.assertFalse(machine.core().isLit(), "new generator lit");
        helper.assertFalse(machine.core().isOverloaded(), "new generator riding");
        machine.click(State.STARTING);
        helper.succeed();
    }

    /** Counts from the click through the first burn, including every tick of the delay. */
    public static void advancedGeneratorPumpClickStartsItAtTick63(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        long click = helper.getLevel().getGameTime();
        machine.click(State.STARTING);
        helper.startSequence()
                .thenExecuteFor(63, () -> assertWaiting(machine))
                .thenExecute(() -> assertFirstBurn(machine, click))
                .thenSucceed();
    }

    private static void assertWaiting(AdvancedGeneratorFixtures machine) {
        machine.assertState(State.STARTING);
        machine.assertStored(0);
        machine.helper().assertValueEqual(machine.core().countItem(Items.COAL), 1, "waiting coal");
        machine.helper().assertValueEqual(machine.core().burnTicksLeft(), 0, "premature fire");
    }

    private static void assertFirstBurn(AdvancedGeneratorFixtures machine, long click) {
        var helper = machine.helper();
        machine.assertState(State.ON);
        machine.assertStored(800);
        helper.assertTrue(machine.core().isEmpty(), "first coal still in slot");
        helper.assertTrue(machine.core().isSyncedBurning(), "no fire on start");
        helper.assertValueEqual(machine.core().burnTicksLeft(), 3199, "first coal");
        var tag = machine.update();
        helper.assertValueEqual(tag.getLongOr("state_game_time", -1), click, "start click");
        helper.assertValueEqual(tag.getLongOr("lit_change_game_time", -1), click + 63, "lit edge");
    }

    /** Ignores another pump stroke without postponing the first burn. */
    public static void advancedGeneratorIgnoresAClickWhileStarting(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        long click = helper.getLevel().getGameTime();
        machine.click(State.STARTING);
        helper.startSequence()
                .thenExecuteAfter(62, () -> machine.click(State.STARTING))
                .thenExecuteAfter(1, () -> assertFirstBurn(machine, click))
                .thenSucceed();
    }

    /** Stops on the tick of the first burn and preserves that item's time. */
    public static void advancedGeneratorSecondClickSwitchesItOff(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        long firstBurn = helper.getLevel().getGameTime() + 63;
        var restored = new AdvancedGeneratorFixtures[1];
        machine.startAndRun()
                .thenExecute(() -> machine.click(State.OFF))
                .thenExecuteAfter(1, () -> assertStopped(machine))
                .thenExecute(() -> assertLitTime(machine, firstBurn))
                .thenExecute(() -> restored[0] = machine.reload())
                .thenExecute(() -> assertFirstPacket(restored[0], 800, false))
                .thenExecuteAfter(1, () -> assertLitTime(restored[0], firstBurn))
                .thenSucceed();
    }

    private static void assertLitTime(AdvancedGeneratorFixtures machine, long expected) {
        machine.assertStored(800);
        long stamp = added(machine).getLongOr("lit_change_game_time", -1);
        machine.helper().assertValueEqual(stamp, expected, "charged light");
    }

    private static void assertStopped(AdvancedGeneratorFixtures machine) {
        var helper = machine.helper();
        machine.assertState(State.OFF);
        machine.assertStored(800);
        helper.assertValueEqual(machine.core().energyOnOfferFe(), 800, "off offer");
        helper.assertValueEqual(machine.core().burnTicksLeft(), 3199, "held burn ticks");
        helper.assertFalse(machine.core().isSyncedBurning(), "still burning");
        helper.assertFalse(machine.update().getBooleanOr("off_after_trip", true), "trip stroke");
    }

    /** Locks a stopped handle for fourteen ticks and accepts a start on the fifteenth. */
    public static void advancedGeneratorIgnoresAClickInTheOffStroke(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(0);
        machine.click(State.OFF);
        helper.startSequence()
                .thenExecuteAfter(14, () -> machine.click(State.OFF))
                .thenExecuteAfter(1, () -> machine.click(State.STARTING))
                .thenSucceed();
    }

    /** An OFF save ahead of world time finishes the light fade and unlocks after one stroke. */
    public static void advancedGeneratorRepairsFutureOffClocks(GameTestHelper helper) {
        var machine = place(helper);
        long firstTick = loadFutureClocks(machine);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRepairedClocks(machine, firstTick))
                .thenExecuteAfter(14, () -> machine.click(State.OFF))
                .thenExecute(() -> assertFadeEnded(machine))
                .thenExecuteAfter(1, () -> machine.click(State.STARTING))
                .thenSucceed();
    }

    /** A STARTING save ahead of world time burns its first coal 63 ticks after repair. */
    public static void advancedGeneratorRepairsFutureStartingClocks(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        machine.click(State.STARTING);
        long firstTick = loadFutureClocks(machine);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertRepairedClocks(machine, firstTick))
                .thenExecuteAfter(62, () -> assertWaiting(machine))
                .thenExecuteAfter(1, () -> assertFirstBurn(machine, firstTick))
                .thenSucceed();
    }

    private static long loadFutureClocks(AdvancedGeneratorFixtures machine) {
        var helper = machine.helper();
        long now = helper.getLevel().getGameTime();
        var save = machine.save();
        var extra = save.getCompoundOrEmpty("projectnublar");
        extra.putLong("state_game_time", now + 6000);
        extra.putLong("lit_change_game_time", now + 6000);
        GridMemoryFixtures.load(helper, machine.core(), save);
        return now + 1;
    }

    private static void assertRepairedClocks(AdvancedGeneratorFixtures machine, long firstTick) {
        var helper = machine.helper();
        helper.assertValueEqual(machine.core().blockUpdatesSent(), 1, "clock repair updates");
        var saved = added(machine);
        var shown = machine.update();
        helper.assertValueEqual(saved.getLongOr("state_game_time", -1), firstTick, "saved stroke");
        helper.assertValueEqual(
                saved.getLongOr("lit_change_game_time", -1), firstTick, "saved light");
        helper.assertValueEqual(shown.getLongOr("state_game_time", -1), firstTick, "shown stroke");
        helper.assertValueEqual(
                shown.getLongOr("lit_change_game_time", -1), firstTick, "shown light");
    }

    private static void assertFadeEnded(AdvancedGeneratorFixtures machine) {
        var reading = new Reading();
        machine.copy(machine.update()).read(reading, 0);
        machine.helper()
                .assertFalse(AdvancedGeneratorDisplay.powered(reading), "empty machine glows");
    }

    /** Sneaking on a non-pump face starts the engine without opening a menu. */
    public static void advancedGeneratorSneakClickPumps(GameTestHelper helper) {
        var machine = place(helper);
        var menu = machine.player().containerMenu;
        machine.player().setShiftKeyDown(true);
        var result = machine.useAt(CORE.north(3), Direction.NORTH);
        helper.assertTrue(result.consumesAction(), "sneak click refused");
        helper.assertTrue(menu == machine.player().containerMenu, "sneak opened a menu");
        machine.assertState(State.STARTING);
        helper.succeed();
    }

    /** Round-trips all four states, including the instant between two burning coals. */
    public static void advancedGeneratorKeepsEachStateAcrossAReload(GameTestHelper helper) {
        var off = place(helper);
        off.fuel(2);
        var machine = off.reload();
        machine.assertState(State.OFF);
        machine.click(State.STARTING);
        var starting = machine.reload();
        starting.assertState(State.STARTING);
        var boundary = new AdvancedGeneratorFixtures[1];
        helper.startSequence()
                .thenExecuteAfter(63, () -> starting.ageBurnClock(3198))
                .thenExecuteAfter(1, () -> boundary[0] = checkBoundary(starting))
                .thenExecuteAfter(1, () -> checkTripReload(boundary[0]))
                .thenSucceed();
    }

    private static AdvancedGeneratorFixtures checkBoundary(AdvancedGeneratorFixtures machine) {
        var helper = machine.helper();
        var running = machine.reload();
        running.assertState(State.ON);
        helper.assertValueEqual(running.core().burnTicksLeft(), 0, "first item finished");
        helper.assertValueEqual(running.core().countItem(Items.COAL), 1, "second coal waiting");
        helper.assertTrue(added(running).getBooleanOr("burning", false), "lost last burning tick");
        running.ageBurnClock(10);
        return running;
    }

    private static void checkTripReload(AdvancedGeneratorFixtures running) {
        var helper = running.helper();
        helper.assertValueEqual(running.core().burnTicksLeft(), 3189, "next item after a replay");
        running.assertStored(80_000);
        running.core().setTripped(true);
        var trip = running.reload();
        trip.core().setTripped(false);
        trip.assertState(State.TRIPPED);
        trip.assertStored(80_000);
        helper.assertValueEqual(trip.core().burnTicksLeft(), 3189, "held item");
        helper.assertValueEqual(
                added(trip).getLongOr("state_game_time", -1),
                helper.getLevel().getGameTime(),
                "trip time");
        trip.click(State.OFF);
        var cleared = trip.reload();
        cleared.assertState(State.OFF);
        helper.assertTrue(added(cleared).getBooleanOr("off_after_trip", false), "reset stroke");
        var reading = new Reading();
        cleared.copy(cleared.update()).read(reading, 0);
        helper.assertTrue(reading.offAfterTrip(), "fresh client lost the reset stroke");
        cleared.click(State.OFF);
    }

    private static CompoundTag added(AdvancedGeneratorFixtures machine) {
        return machine.save().getCompoundOrEmpty("projectnublar");
    }

    /** A saved start finishes on schedule or on its first late tick with no catch-up. */
    public static void advancedGeneratorEndsASavedStartAtItsOwnTick(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        machine.click(State.STARTING);
        long click = helper.getLevel().getGameTime();
        var restored = machine.reload();
        var late = AdvancedGeneratorFixtures.beside(helper);
        late.running(0);
        var save = late.save();
        save.putBoolean("switched_off", true);
        save.putInt("burn_ticks_left", 700);
        save.putInt("lit_item_burn_ticks", 3200);
        save.putLong("last_burn_game_time", click - 500);
        var extra = save.getCompoundOrEmpty("projectnublar");
        extra.putBoolean("starting", true);
        extra.putLong("state_game_time", click - 100);
        GridMemoryFixtures.load(helper, late.core(), save);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertLateStart(late))
                .thenExecuteAfter(61, () -> assertWaiting(restored))
                .thenExecuteAfter(1, () -> assertFirstBurn(restored, click))
                .thenSucceed();
    }

    private static void assertLateStart(AdvancedGeneratorFixtures late) {
        late.assertState(State.ON);
        late.assertStored(800);
        late.helper().assertValueEqual(late.core().burnTicksLeft(), 699, "only current tick");
    }

    /** The chunk packet shows the saved charge and fire even if the chunk never ticks again. */
    public static void advancedGeneratorShowsChargeBeforeFirstTick(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(39_200);
        machine.fuel(2);
        machine.core().setItem(3, new ItemStack(Items.COAL));
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertFirstPacket(machine.reload(), 40_000, true))
                .thenSucceed();
    }

    private static void assertFirstPacket(
            AdvancedGeneratorFixtures restored, int storedFe, boolean burning) {
        var helper = restored.helper();
        var tag = restored.update();
        assertNoInventory(helper, tag);
        helper.assertValueEqual(tag.getIntOr("synced_energy", -1), storedFe, "first packet FE");
        helper.assertValueEqual(
                tag.getBooleanOr("synced_burning", !burning), burning, "first packet fire");
        var reading = new Reading();
        restored.copy(tag).read(reading, 0);
        helper.assertValueEqual(reading.storedFe(), storedFe, "door FE before first tick");
        helper.assertValueEqual(reading.burning(), burning, "door fire before first tick");
        helper.assertTrue(reading.lit(), "charged door dark before first tick");
    }

    private static void assertNoInventory(GameTestHelper helper, CompoundTag tag) {
        helper.assertFalse(tag.contains("projectnublar") || tag.contains("fuel"), "private data");
        for (int slot = 1; slot <= 3; slot++) {
            helper.assertFalse(tag.contains("fuel_" + slot), "leaked slot " + slot);
        }
    }

    /** The hover box shows tenths of hours for three stacks of coal and whole hours for four. */
    public static void advancedGeneratorHoverUsesHours(GameTestHelper helper) {
        var machine = place(helper);
        for (int slot = 0; slot < 3; slot++) {
            machine.core().setItem(slot, new ItemStack(Items.COAL, 64));
        }
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertHoverFuel(machine, "8.5 h"))
                .thenExecute(() -> machine.core().setItem(3, new ItemStack(Items.COAL, 64)))
                .thenExecuteAfter(1, () -> assertHoverFuel(machine, "11 h"))
                .thenSucceed();
    }

    private static void assertHoverFuel(AdvancedGeneratorFixtures machine, String expected) {
        var helper = machine.helper();
        var client = machine.copy(machine.update());
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, helper.getLevel().getGameTime());
        Component fuel = lines.get(lines.size() - 2);
        helper.assertTrue(
                fuel.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(GeneratorBlockEntity.FUEL_KEY)
                        && text.getArgs().length == 1
                        && expected.equals(text.getArgs()[0]),
                "expected fuel time " + expected + ", got " + fuel);
    }

    /** A client can read the clocks, capacity and fire without receiving inventory data. */
    public static void advancedGeneratorUpdateTagServesAFreshClient(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(2);
        machine.core().setItem(3, new ItemStack(Items.COAL));
        long click = helper.getLevel().getGameTime();
        machine.startAndRun().thenExecuteAfter(2, () -> checkUpdate(machine, click)).thenSucceed();
    }

    private static void checkUpdate(AdvancedGeneratorFixtures machine, long click) {
        var helper = machine.helper();
        var tag = machine.update();
        assertNoInventory(helper, tag);
        helper.assertValueEqual(tag.getLongOr("state_game_time", -1), click, "click stamp");
        helper.assertValueEqual(tag.getLongOr("lit_change_game_time", -1), click + 63, "lit stamp");
        helper.assertValueEqual(tag.getIntOr("synced_capacity", -1), 80_000, "sent capacity");
        // The receiving side must use the server's capacity even when its local config differs.
        tag.putInt("synced_capacity", 40_000);
        var client = machine.copy(tag);
        var reading = new Reading();
        client.read(reading, 0.5f);
        helper.assertTrue(client.isEmpty(), "client got a stack");
        helper.assertValueEqual(reading.state(), State.ON, "client breaker");
        helper.assertTrue(reading.lit() && reading.burning(), "client fire");
        helper.assertValueEqual(reading.bufferFe(), 40_000, "client capacity");
        helper.assertValueEqual(reading.litItemTicksLeft(), 3197, "client burn ticks");
        helper.assertValueEqual(reading.litItemBurnTicks(), 3200, "client coal time");
        helper.assertTrue(Math.abs(reading.stateAge() - 65.5f) < 0.001f, "client stroke age");
        helper.assertTrue(Math.abs(reading.litChangeAge() - 2.5f) < 0.001f, "client light age");

        // A ride can start in the same displayed fuel second.
        long now = helper.getLevel().getGameTime();
        long before = client.hoverLinesKey(now);
        machine.core().setRiding(true);
        GridMemoryFixtures.load(helper, client, machine.update());
        client.read(reading, 0);
        helper.assertTrue(reading.overloaded(), "missing client ride");
        helper.assertTrue(client.hoverLinesKey(now) != before, "cached state survived ride");
    }

    /** A pump edge and repeated holds make just one update at the next tick. */
    public static void advancedGeneratorSyncsAStateEdgeOnceAtTheNextTick(GameTestHelper helper) {
        var machine = place(helper);
        var off = AdvancedGeneratorFixtures.beside(helper);
        off.core().buffer().setEnergy(300);
        var pos = CORE.east(4).north();
        helper.setBlock(pos, PowerTestInit.CABLE.get());
        var cable = helper.getBlockEntity(pos, TestCableBlockEntity.class);
        cable.receiveOnly();
        machine.click(State.STARTING);
        var core = machine.core();
        core.setTripped(true);
        helper.assertValueEqual(core.blockUpdatesSent(), 0, "immediate updates");
        helper.startSequence()
                .thenExecuteAfter(
                        1, () -> helper.assertValueEqual(core.blockUpdatesSent(), 1, "edge"))
                .thenExecute(() -> helper.assertValueEqual(off.core().syncedEnergy(), 300, "lit"))
                .thenExecute(() -> core.setTripped(true))
                .thenExecuteAfter(
                        1, () -> helper.assertValueEqual(core.blockUpdatesSent(), 1, "echo"))
                .thenExecute(() -> helper.assertValueEqual(cable.heldFe(), 300, "last push"))
                .thenExecute(() -> off.assertStored(0))
                .thenExecuteAfter(1, () -> checkEmptySync(off))
                .thenExecuteAfter(1, () -> checkEmptySync(off))
                .thenSucceed();
    }

    private static void checkEmptySync(AdvancedGeneratorFixtures off) {
        var helper = off.helper();
        helper.assertValueEqual(off.core().syncedEnergy(), 0, "stale light after last push");
        helper.assertValueEqual(off.core().blockUpdatesSent(), 2, "one update per light edge");
    }

    /** Delivers the same increase on each burn while the buffer has room. */
    public static void advancedGeneratorMakes800FePerTick(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(0);
        long start = helper.getTick();
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        10, () -> machine.assertStored(800 * (int) (helper.getTick() - start)))
                .thenSucceed();
    }

    /** Checks both ends of one coal's 3200 ticks, spending the middle ticks away. */
    public static void advancedGeneratorBurnsOneCoalFor3200Ticks(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(0);
        var core = machine.core();
        helper.startSequence()
                .thenExecuteAfter(
                        1, () -> helper.assertValueEqual(core.burnTicksLeft(), 3199, "first"))
                .thenExecute(() -> machine.ageBurnClock(3197))
                .thenExecuteAfter(
                        1, () -> helper.assertValueEqual(core.burnTicksLeft(), 1, "penultimate"))
                .thenExecuteAfter(1, () -> helper.assertTrue(core.isSyncedBurning(), "last burn"))
                .thenExecuteAfter(1, () -> helper.assertFalse(core.isSyncedBurning(), "extra burn"))
                .thenExecute(() -> machine.assertStored(80_000))
                .thenSucceed();
    }

    /** Clips the last partial insert and keeps burning against a full buffer. */
    public static void advancedGeneratorBufferStopsAt80000(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(79_900);
        helper.startSequence()
                .thenExecuteAfter(1, () -> machine.assertStored(80_000))
                .thenExecuteAfter(1, () -> machine.assertStored(80_000))
                .thenExecute(
                        () -> helper.assertValueEqual(machine.core().burnTicksLeft(), 3198, "coal"))
                .thenSucceed();
    }

    /** Burns one coal from each slot, checking every slot at each hand-off. */
    public static void advancedGeneratorBurnsItsSlotsInReadingOrder(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(0);
        for (int slot = 1; slot < 4; slot++) {
            machine.core().setItem(slot, new ItemStack(Items.COAL));
        }
        var sequence = helper.startSequence();
        for (int slot = 0; slot < 4; slot++) {
            int lit = slot;
            sequence.thenExecuteAfter(1, () -> checkSlots(machine, lit));
        }
        sequence.thenSucceed();
    }

    private static void checkSlots(AdvancedGeneratorFixtures machine, int lit) {
        for (int slot = 0; slot < 4; slot++) {
            machine.helper()
                    .assertValueEqual(
                            machine.core().getItem(slot).getCount(),
                            slot <= lit ? 0 : 1,
                            "slot " + slot);
        }
        machine.helper().assertValueEqual(machine.core().burnTicksLeft(), 3199, "coal " + lit);
        machine.ageBurnClock(3199);
    }

    /** A hundred missed ticks burn their fuel and make their energy, up to a full buffer. */
    public static void advancedGeneratorTimeAwayBurnsFuelAndMakesNoEnergy(GameTestHelper helper) {
        var machine = place(helper);
        machine.running(0);
        helper.startSequence()
                .thenExecuteAfter(1, () -> machine.ageBurnClock(100))
                .thenExecuteAfter(1, () -> machine.assertStored(80_000))
                .thenExecute(
                        () -> helper.assertValueEqual(machine.core().burnTicksLeft(), 3098, "coal"))
                .thenSucceed();
    }

    /** Emptying all four slots removes old keys even after a save and reload. */
    public static void advancedGeneratorEmptySlotLeavesNoFuelKey(GameTestHelper helper) {
        var machine = place(helper);
        for (int slot = 0; slot < 4; slot++) {
            machine.core().setItem(slot, new ItemStack(Items.COAL));
        }
        var loaded = machine.reload();
        helper.assertValueEqual(loaded.core().countItem(Items.COAL), 4, "saved coal");
        loaded.core().clearContent();
        var save = loaded.save();
        helper.assertFalse(save.contains("fuel"), "empty first slot");
        for (int slot = 1; slot < 4; slot++) {
            helper.assertFalse(
                    save.getCompoundOrEmpty("projectnublar").contains("fuel_" + slot),
                    "empty slot " + slot);
        }
        helper.succeed();
    }
}
