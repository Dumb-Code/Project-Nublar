package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.CORE;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.LEFT;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.blockEntityAt;
import static net.dumbcode.projectnublar.power.api.AwayMember.NO_CLOCK;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.gametest.machine.AllowedTick;
import net.dumbcode.projectnublar.gametest.machine.MachineAwayGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.api.AwayMember.Readiness;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * A generator of a lab whose line is not whole: while it waits it stands still, stays lit and gives
 * nothing, and then it does the ticks that it missed, with energy and in silence. A test holds the
 * generator and replays its ticks as its line would.
 *
 * <p>The numbers are the default config's. A Basic Generator makes 200 FE per tick, holds 20,000 FE
 * and burns a coal for 1,600 ticks. An Advanced Generator makes 800 FE per tick, holds 80,000 FE,
 * burns a coal for 3,200 ticks and starts 63 ticks after the click.
 */
public final class GeneratorAwayGameTests {
    private static final BlockPos BASIC = new BlockPos(2, 1, 2);

    /** Beside {@link #BASIC} with one block of air between them, so they are on no line. */
    private static final BlockPos BASIC_TWIN = BASIC.east(2);

    /** Beside {@link AdvancedGeneratorFixtures#CORE}, so far that the two sockets do not touch. */
    private static final BlockPos ADVANCED_TWIN = CORE.east(3);

    private static final BlockPos CREATIVE = BASIC.south(2);
    private static final BlockPos CREATIVE_TWIN = BASIC_TWIN.south(2);

    /** The north-west corner of a mirrored Advanced Generator. */
    private static final BlockPos COPY = new BlockPos(12, 1, 12);

    private static final int BASIC_FULL = 20_000;
    private static final int ADVANCED_FULL = 80_000;
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private GeneratorAwayGameTests() {
        throw new AssertionError("No instances");
    }

    // What the tests share.

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    private static GeneratorBlockEntity basic(GameTestHelper helper, BlockPos pos) {
        return PowerFlowFixtures.placeGenerator(helper, pos);
    }

    private static GeneratorBlockEntity creative(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, BlockInit.CREATIVE_GENERATOR.get());
        return helper.getBlockEntity(pos, GeneratorBlockEntity.class);
    }

    /** Places an Advanced Generator that is on no line with the one at the usual place. */
    private static AdvancedGeneratorFixtures advancedTwin(GameTestHelper helper) {
        return AdvancedGeneratorFixtures.place(
                helper, makeMenuPlayer(helper, ADVANCED_TWIN), ADVANCED_TWIN, Direction.NORTH);
    }

    private static CompoundTag save(GameTestHelper helper, GeneratorBlockEntity generator) {
        return generator.saveWithoutMetadata(helper.getLevel().registryAccess());
    }

    private static CompoundTag added(GameTestHelper helper, GeneratorBlockEntity generator) {
        return save(helper, generator).getCompoundOrEmpty("projectnublar");
    }

    /** Switches the generator on and gives it fuel and energy; its last tick is the present one. */
    private static void set(
            GameTestHelper helper, GeneratorBlockEntity generator, int burn, int coal, int fe) {
        generator.setItem(0, coal == 0 ? ItemStack.EMPTY : new ItemStack(Items.COAL, coal));
        CompoundTag tag = save(helper, generator);
        tag.putInt("burn_ticks_left", burn);
        tag.putInt("lit_item_burn_ticks", 1600);
        tag.putInt("energy", fe);
        tag.putLong("last_burn_game_time", now(helper));
        tag.putBoolean("switched_off", false);
        GridMemoryFixtures.load(helper, generator, tag);
    }

    /** As {@link #set}, and the generator waits from now on. */
    private static void hold(
            GameTestHelper helper, GeneratorBlockEntity generator, int burn, int coal, int fe) {
        set(helper, generator, burn, coal, fe);
        generator.setHeldForTests(true);
    }

    /** Does the next ticks of an open replay. */
    private static void replayTicks(GeneratorBlockEntity generator, int ticks) {
        long clock = generator.awayClock();
        for (int i = 1; i <= ticks; i++) {
            generator.replayTick(clock + i);
        }
    }

    /** Replays the next ticks of a generator that waits, from the check to the end. */
    private static void replay(GameTestHelper helper, GeneratorBlockEntity generator, int ticks) {
        helper.assertValueEqual(generator.prepareReplay(), Readiness.READY, "before the replay");
        generator.beginReplay();
        replayTicks(generator, ticks);
        generator.endReplay();
    }

    private static void assertHolds(
            GameTestHelper helper,
            GeneratorBlockEntity generator,
            int burn,
            int coal,
            int fe,
            String when) {
        helper.assertValueEqual(generator.burnTicksLeft(), burn, "burn ticks " + when);
        helper.assertValueEqual(generator.countItem(Items.COAL), coal, "coal " + when);
        helper.assertValueEqual(generator.storedFe(), fe, "FE " + when);
    }

    private static boolean isLit(GameTestHelper helper, GeneratorBlockEntity generator) {
        return helper.getLevel()
                .getBlockState(generator.getBlockPos())
                .getValue(GeneratorBlock.LIT);
    }

    /** Returns a second generator that read what a client gets now. */
    private static GeneratorBlockEntity client(
            GameTestHelper helper, GeneratorBlockEntity generator) {
        GeneratorBlockEntity client =
                Objects.requireNonNull(
                        (GeneratorBlockEntity)
                                generator
                                        .getType()
                                        .create(
                                                generator.getBlockPos(),
                                                generator.getBlockState()));
        client.setLevel(helper.getLevel());
        GridMemoryFixtures.load(
                helper, client, generator.getUpdateTag(helper.getLevel().registryAccess()));
        return client;
    }

    // The wait.

    /** What a generator and the cable beside it held when the wait began. */
    private record Wait(
            GeneratorBlockEntity generator,
            TestCableBlockEntity cable,
            int energyFe,
            long clock,
            long takenFe,
            int updates) {
        static Wait begin(
                GameTestHelper helper, GeneratorBlockEntity generator, TestCableBlockEntity cable) {
            helper.assertValueEqual(generator.burnTicksLeft(), 1000, "burn ticks before the wait");
            helper.assertTrue(cable.takenFe() > 0, "the cable pulled nothing before the wait");
            generator.setHeldForTests(true);
            return new Wait(
                    generator,
                    cable,
                    generator.storedFe(),
                    generator.awayClock(),
                    cable.takenFe(),
                    generator.blockUpdatesSent());
        }

        void assertStands(GameTestHelper helper, String when) {
            assertHolds(helper, generator, 1000, 0, energyFe, when);
            helper.assertValueEqual(generator.awayClock(), clock, "the clock " + when);
            helper.assertValueEqual(cable.takenFe(), takenFe, "FE of the cable " + when);
            helper.assertValueEqual(generator.blockUpdatesSent(), updates + 1, "syncs " + when);
            helper.assertTrue(generator.isSyncedBurning(), "not lit " + when);
        }
    }

    /**
     * A generator that waits stands still for 300 ticks: it keeps its fuel and its energy, stays
     * lit, and a cable that pulls gets nothing. A player sees a fuel time that stands at 50 seconds
     * from the first tick on. When it gives up the time, it burns on where it stood.
     */
    public static void aHeldGeneratorBurnsNothing(GameTestHelper helper) {
        GeneratorBlockEntity basic = basic(helper, BASIC);
        GeneratorBlockEntity advanced = AdvancedGeneratorFixtures.place(helper).core();
        TestCableBlockEntity basicCable = placeCable(helper, BASIC.east());
        TestCableBlockEntity advancedCable = placeCable(helper, LEFT);
        set(helper, basic, 1003, 0, BASIC_FULL);
        set(helper, advanced, 1003, 0, ADVANCED_FULL);
        List<Wait> waits = new ArrayList<>();
        List<GeneratorBlockEntity> clients = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            waits.add(Wait.begin(helper, basic, basicCable));
                            waits.add(Wait.begin(helper, advanced, advancedCable));
                            helper.assertTrue(isLit(helper, basic), "dark before the wait");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            for (Wait wait : waits) {
                                wait.assertStands(helper, "in the first tick");
                                clients.add(client(helper, wait.generator()));
                            }
                        })
                .thenExecuteAfter(
                        100, () -> clients.forEach(client -> assertFuelTimeStands(helper, client)))
                .thenExecuteAfter(
                        199,
                        () -> {
                            helper.assertTrue(isLit(helper, basic), "dark after 300 ticks");
                            for (Wait wait : waits) {
                                wait.assertStands(helper, "after 300 ticks");
                                wait.generator().skipAway(now(helper));
                                wait.generator().setHeldForTests(false);
                            }
                        })
                .thenExecuteAfter(1, () -> waits.forEach(wait -> assertBurnsOn(helper, wait)))
                .thenExecuteAfter(
                        2,
                        () -> {
                            for (Wait wait : waits) {
                                helper.assertTrue(
                                        wait.cable().takenFe() > wait.takenFe(),
                                        "the cable gets nothing after the wait");
                            }
                        })
                .thenSucceed();
    }

    private static TestCableBlockEntity placeCable(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, PowerTestInit.CABLE.get());
        return helper.getBlockEntity(pos, TestCableBlockEntity.class);
    }

    private static void assertFuelTimeStands(GameTestHelper helper, GeneratorBlockEntity client) {
        helper.assertTrue(client.isSyncedBurning(), "a client sees it dark");
        helper.assertValueEqual(
                client.litItemTicksLeft(now(helper)), 1000, "burn ticks on a client");
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, now(helper));
        helper.assertTrue(
                lines.stream()
                        .anyMatch(line ->
                                line.getContents() instanceof TranslatableContents text
                                        && text.getKey().equals(GeneratorBlockEntity.FUEL_KEY)
                                        && "0:50".equals(text.getArgs()[0])),
                "the fuel time does not stand: " + lines);
    }

    private static void assertBurnsOn(GameTestHelper helper, Wait wait) {
        GeneratorBlockEntity generator = wait.generator();
        helper.assertValueEqual(generator.burnTicksLeft(), 999, "burn ticks after the wait");
        helper.assertValueEqual(
                client(helper, generator).litItemTicksLeft(now(helper) + 9),
                990,
                "burn ticks on a client 9 ticks later");
    }

    /**
     * An unfinished generator is on no line, so it never waits: its clock follows the game time. It
     * waits from its last part on.
     */
    public static void anUnfinishedGeneratorRestartsItsClockInEachTick(GameTestHelper helper) {
        AdvancedGeneratorFixtures placed = AdvancedGeneratorFixtures.unfinished(helper);
        AdvancedGeneratorBlockEntity core = placed.core();
        long[] finishedAt = new long[1];
        Runnable follows =
                () ->
                        helper.assertValueEqual(
                                core.lastTickGameTime(), now(helper), "the clock of the parts");
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(5, follows)
                .thenExecute(() -> core.setHeldForTests(true))
                .thenIdle(1)
                .thenExecuteFor(5, follows)
                .thenExecute(() -> {
                    placed.finishAssembly();
                    finishedAt[0] = now(helper);
                })
                .thenExecuteAfter(
                        5,
                        () ->
                                helper.assertValueEqual(
                                        core.lastTickGameTime(),
                                        finishedAt[0],
                                        "the clock of a finished generator that waits"))
                .thenSucceed();
    }

    // The clock.

    /**
     * A generator that never ticked has no clock. A player who switches a generator on in a wait
     * gives up the time that it owes: nothing burned in it. The click is no tick.
     */
    public static void aSwitchOnSetsTheClockAndNoTickFlag(GameTestHelper helper) {
        GeneratorBlockEntity basic = basic(helper, BASIC);
        long now = now(helper);
        helper.assertValueEqual(basic.awayClock(), NO_CLOCK, "the clock of a new generator");
        basic.raiseAwayClock(now + 5);
        helper.assertValueEqual(basic.awayClock(), NO_CLOCK, "a new generator that is raised");

        AdvancedGeneratorFixtures advanced = AdvancedGeneratorFixtures.place(helper);
        basic.setItem(0, new ItemStack(Items.COAL, 2));
        advanced.fuel(1);
        for (GeneratorBlockEntity generator : List.of(basic, advanced.core())) {
            generator.setHeldForTests(true);
            generator.setAwayClockForTests(now - 5000);
        }
        basic.setSwitchedOn(false);
        helper.assertValueEqual(basic.awayClock(), now - 5000, "the clock after a switch off");
        basic.setSwitchedOn(true);
        advanced.core().toggleSwitch();
        advanced.assertState(State.STARTING);
        for (GeneratorBlockEntity generator : List.of(basic, advanced.core())) {
            helper.assertValueEqual(generator.awayClock(), now, "the clock after a switch on");
            helper.assertFalse(generator.didTick(now), "a click is no tick");
            generator.setHeldForTests(false);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(basic.didTick(now + 1), "no tick after the wait");
                            helper.assertTrue(advanced.core().didTick(now + 1), "no engine tick");
                            assertHolds(helper, basic, 1599, 1, 200, "after its first tick");
                        })
                .thenSucceed();
    }

    /**
     * An engine that is on its way to start when its clock goes forward keeps the ticks that are
     * left: 43 after 20 of the 63. The first one is raised by 5,000 ticks, the second one gives up
     * a wait of 100 ticks.
     */
    public static void aRaisedClockKeepsTheTicksOfAnOpenStart(GameTestHelper helper) {
        AdvancedGeneratorFixtures raised = AdvancedGeneratorFixtures.place(helper);
        AdvancedGeneratorFixtures skipped = advancedTwin(helper);
        raised.core().toggleSwitch();
        skipped.core().toggleSwitch();
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            skipped.core().setHeldForTests(true);
                            AdvancedGeneratorBlockEntity core = raised.core();
                            core.setHeldForTests(true);
                            core.raiseAwayClock(now(helper) + 5000);
                            core.beginReplay();
                            replayTicks(core, 42);
                            raised.assertState(State.STARTING);
                            replayTicks(core, 1);
                            raised.assertState(State.ON);
                            core.endReplay();
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            skipped.core().skipAway(now(helper));
                            skipped.core().setHeldForTests(false);
                        })
                .thenExecuteAfter(42, () -> skipped.assertState(State.STARTING))
                .thenExecuteAfter(1, () -> skipped.assertState(State.ON))
                .thenSucceed();
    }

    // The replay.

    /** Two equal generators: one lives its ticks, the other waits and then replays them. */
    private record Twins(GeneratorBlockEntity lived, GeneratorBlockEntity away) {
        void begin(GameTestHelper helper, int burn, int coal, int fe) {
            set(helper, lived, burn, coal, fe);
            hold(helper, away, burn, coal, fe);
        }

        /** Replays what the one that waits has missed since the last call. */
        void replayMissed(GameTestHelper helper) {
            replay(helper, away, (int) (now(helper) - away.awayClock()));
            assertEqual(helper);
        }

        void assertEqual(GameTestHelper helper) {
            helper.assertValueEqual(
                    MachineAwayGameTests.withoutCredit(helper, save(helper, away)),
                    save(helper, lived),
                    "the save after a replay");
            helper.assertTrue(
                    away.getBlockState() == lived.getBlockState(),
                    "the block " + away.getBlockState() + " is not " + lived.getBlockState());
        }
    }

    private static Twins advancedTwins(GameTestHelper helper) {
        return new Twins(
                AdvancedGeneratorFixtures.place(helper).core(), advancedTwin(helper).core());
    }

    /**
     * A replayed tick gives what a live tick gives. Each generator burns the last 100 ticks of an
     * item and then lights the next coal; the replay comes in two parts, after 60 and 200 ticks.
     */
    public static void replayedGeneratorTicksEqualLiveTicks(GameTestHelper helper) {
        Twins basic = new Twins(basic(helper, BASIC), basic(helper, BASIC_TWIN));
        Twins creative = new Twins(creative(helper, CREATIVE), creative(helper, CREATIVE_TWIN));
        Twins advanced = advancedTwins(helper);
        List<Twins> all = List.of(basic, creative, advanced);
        basic.begin(helper, 100, 2, 0);
        creative.begin(helper, 0, 0, 5);
        advanced.begin(helper, 100, 2, 0);
        helper.startSequence()
                .thenExecuteAfter(
                        60,
                        () -> {
                            all.forEach(twins -> twins.replayMissed(helper));
                            assertHolds(helper, basic.away(), 40, 2, 12_000, "after 60 ticks");
                            assertHolds(helper, creative.away(), 0, 0, 99_999, "after 60 ticks");
                            assertHolds(helper, advanced.away(), 40, 2, 48_000, "after 60 ticks");
                        })
                .thenExecuteAfter(
                        140,
                        () -> {
                            all.forEach(twins -> twins.replayMissed(helper));
                            assertHolds(helper, basic.away(), 1500, 1, BASIC_FULL, "at the end");
                            assertHolds(
                                    helper, advanced.away(), 3100, 1, ADVANCED_FULL, "at the end");
                        })
                .thenSucceed();
    }

    /** The replay goes on over the end of an item, as the generator does. */
    public static void aReplayLightsTheNextItem(GameTestHelper helper) {
        GeneratorBlockEntity generator = basic(helper, BASIC);
        hold(helper, generator, 3, 2, 0);
        replay(helper, generator, 10);
        assertHolds(helper, generator, 1593, 1, 2000, "after 10 ticks");
        helper.succeed();
    }

    /**
     * The engine starts at the 63rd tick after the click, also when that tick is a replayed one.
     */
    public static void theEngineStartIsReplayedAtItsOwnTick(GameTestHelper helper) {
        Twins twins = advancedTwins(helper);
        for (GeneratorBlockEntity generator : List.of(twins.lived(), twins.away())) {
            generator.setItem(0, new ItemStack(Items.COAL));
            generator.toggleSwitch();
        }
        twins.away().setHeldForTests(true);
        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            twins.replayMissed(helper);
                            helper.assertTrue(twins.away().isSwitchedOn(), "the engine is off");
                            assertHolds(helper, twins.away(), 3162, 0, 30_400, "after 38 burns");
                        })
                .thenSucceed();
    }

    /**
     * The door of an Advanced Generator goes dark when its buffer is empty and nothing burns. In a
     * replay the save gets the time of that tick, not the time of now.
     */
    public static void theLitChangeTimeIsEqualAfterAReplay(GameTestHelper helper) {
        Twins twins = advancedTwins(helper);
        twins.begin(helper, 20, 0, 0);
        long start = now(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        50,
                        () -> {
                            assertLitChange(helper, twins.lived(), start + 1);
                            twins.lived().sendFe(16_000);
                        })
                .thenExecuteAfter(
                        50,
                        () -> {
                            GeneratorBlockEntity away = twins.away();
                            away.beginReplay();
                            replayTicks(away, 50);
                            assertLitChange(helper, away, start + 1);
                            away.sendFe(16_000);
                            replayTicks(away, 50);
                            away.endReplay();
                            assertLitChange(helper, away, start + 50);
                            twins.assertEqual(helper);
                        })
                .thenSucceed();
    }

    private static void assertLitChange(
            GameTestHelper helper, GeneratorBlockEntity generator, long expected) {
        helper.assertValueEqual(
                added(helper, generator).getLongOr("lit_change_game_time", -1),
                expected,
                "the last change of the light");
    }

    /**
     * A trip that ends in a replay, and one that begins in it, get the time of the replayed tick.
     * So the generator burns each tick after that, and no more.
     */
    public static void aReplayedTripClearSetsTheReplayedTime(GameTestHelper helper) {
        long now = now(helper);
        GeneratorBlockEntity basic = basic(helper, BASIC);
        hold(helper, basic, 0, 1, 0);
        basic.setTripped(true);
        basic.beginReplay();
        replayTicks(basic, 5);
        assertHolds(helper, basic, 0, 1, 0, "while it is tripped");
        basic.setTripped(false);
        helper.assertValueEqual(basic.awayClock(), now + 5, "the clock when the trip ends");
        replayTicks(basic, 3);
        basic.endReplay();
        assertHolds(helper, basic, 1597, 0, 600, "3 ticks after the trip");
        helper.assertValueEqual(basic.awayClock(), now + 8, "the clock after the replay");

        AdvancedGeneratorBlockEntity advanced = AdvancedGeneratorFixtures.place(helper).core();
        hold(helper, advanced, 100, 0, 0);
        advanced.beginReplay();
        replayTicks(advanced, 4);
        advanced.setTripped(true);
        advanced.endReplay();
        helper.assertValueEqual(advanced.breakerState(), State.TRIPPED, "the breaker");
        helper.assertValueEqual(
                added(helper, advanced).getLongOr("state_game_time", -1), now + 4, "trip time");
        helper.succeed();
    }

    // Silence.

    /**
     * The fuel of a generator ends in a replay: no smoke, no sound, no change of the block, until
     * the end of the replay sets the block dark, with one update to the players and no sound.
     */
    public static void aGeneratorReplayIsSilent(GameTestHelper helper) {
        GeneratorBlockEntity generator = basic(helper, BASIC);
        set(helper, generator, 50, 0, 0);
        helper.startSequence()
                .thenExecuteAfter(2, () -> generator.setHeldForTests(true))
                // The next puff of a generator that burns is due after 40 ticks.
                .thenExecuteAfter(45, () -> assertSilent(helper, generator))
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertLastSound(helper, generator, "after the replay");
                            helper.assertFalse(isLit(helper, generator), "lit with no fuel");
                        })
                .thenSucceed();
    }

    private static void assertSilent(GameTestHelper helper, GeneratorBlockEntity generator) {
        int updates = generator.blockUpdatesSent();
        int puffs = generator.smokePuffsSent();
        helper.assertValueEqual(puffs, 1, "puffs before the replay");
        assertLastSound(helper, generator, "before the replay");

        generator.beginReplay();
        for (int ticks : new int[] {20, 80}) {
            replayTicks(generator, ticks);
            helper.assertValueEqual(generator.blockUpdatesSent(), updates, "updates in a replay");
            helper.assertTrue(isLit(helper, generator), "the replay set the block");
        }
        helper.assertFalse(generator.hasFuel(), "fuel after 100 ticks");
        generator.endReplay();

        helper.assertFalse(isLit(helper, generator), "still lit");
        helper.assertValueEqual(
                generator.blockUpdatesSent(), updates + 2, "the block and one sync at the end");
        helper.assertFalse(client(helper, generator).isSyncedBurning(), "a client sees it lit");
        helper.assertValueEqual(generator.smokePuffsSent(), puffs, "puffs of the replay");
        generator.setHeldForTests(false);
    }

    private static void assertLastSound(
            GameTestHelper helper, GeneratorBlockEntity generator, String when) {
        helper.assertValueEqual(
                GeneratorSounds.lastEdgeEvent(generator),
                GeneratorSounds.IGNITE_ID,
                "the last sound " + when);
    }

    /** An overload in a replay makes no warning and no trip sound. A live one makes both. */
    public static void aReplayPlaysNoTripAndNoWarning(GameTestHelper helper) {
        AdvancedGeneratorBlockEntity live = AdvancedGeneratorFixtures.place(helper).core();
        set(helper, live, 100, 0, 0);
        live.setRiding(true);
        AllowedTick.allow(live, helper.getLevel());
        live.tick(helper.getLevel(), live.getBlockPos(), live.getBlockState(), live);
        live.setTripped(true);
        assertAlarms(helper, live, 1);

        AdvancedGeneratorBlockEntity away = advancedTwin(helper).core();
        hold(helper, away, 100, 1, 0);
        away.beginReplay();
        away.setRiding(true);
        replayTicks(away, 60);
        away.setTripped(true);
        away.endReplay();
        assertAlarms(helper, away, 0);
        helper.succeed();
    }

    private static void assertAlarms(
            GameTestHelper helper, AdvancedGeneratorBlockEntity generator, int each) {
        helper.assertValueEqual(generator.breakerState(), State.TRIPPED, "the breaker");
        helper.assertValueEqual(GeneratorSounds.warningEvents(generator), each, "warnings");
        helper.assertValueEqual(GeneratorSounds.tripEvents(generator), each, "trip sounds");
    }

    // What the line and the cables of other mods see.

    /**
     * The line replays 10 ticks of its generator in one call. The network counts the supply in the
     * first of them. While the fuel burns, no other tick costs it anything. When the fuel ends, it
     * counts again after the tick that burned the last of it, and after the first tick with no
     * fire.
     */
    public static void aReplayTellsTheNetworkWhenTheFuelEnds(GameTestHelper helper) {
        GeneratorBlockEntity generator = basic(helper, BASIC);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertValueEqual(
                                    sumsOfTenTicks(helper, generator, 100), 1L, "sums at work");
                            assertHolds(helper, generator, 90, 0, 2000, "after 10 ticks of work");

                            helper.assertValueEqual(
                                    sumsOfTenTicks(helper, generator, 4),
                                    3L,
                                    "sums with the end of the fuel");
                            assertHolds(helper, generator, 0, 0, 800, "after the last fuel");
                            helper.assertFalse(generator.isSyncedBurning(), "lit with no fuel");
                        })
                .thenSucceed();
    }

    /** Replays the last 10 ticks of the generator's line and returns the sums of its network. */
    private static long sumsOfTenTicks(
            GameTestHelper helper, GeneratorBlockEntity generator, int burn) {
        PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
        PowerNetwork network = PowerFlowFixtures.networkAt(helper, BASIC);
        long before = network.sumsComputed();
        hold(helper, generator, burn, 0, 0);
        manager.setBackForTests(generator.getBlockPos(), 10);
        manager.settleForTests(generator.getBlockPos(), now(helper));
        return network.sumsComputed() - before;
    }

    /** A generator, a cable that only takes pushes, and the cell and face that a pull asks at. */
    private record Outside(
            GeneratorBlockEntity generator, TestCableBlockEntity cable, BlockPos cell) {
        static Outside of(GameTestHelper helper, GeneratorBlockEntity generator, BlockPos cell) {
            TestCableBlockEntity cable = placeCable(helper, cell.west());
            cable.receiveOnly();
            return new Outside(generator, cable, helper.absolutePos(cell));
        }

        int pull(GameTestHelper helper) {
            return Services.PLATFORM.extractEnergy(
                    helper.getLevel(), cell, Direction.WEST, 100, true);
        }
    }

    /**
     * Cables of other mods get nothing for the time away. A generator pushes nothing in 100
     * replayed ticks, and a pull gets nothing while it waits. It gives again after the first live
     * feed.
     */
    public static void aReplayGivesNothingToOutsideCables(GameTestHelper helper) {
        GeneratorBlockEntity basic = basic(helper, BASIC);
        AdvancedGeneratorBlockEntity advanced = AdvancedGeneratorFixtures.place(helper).core();
        List<Outside> all =
                List.of(
                        Outside.of(helper, basic, BASIC),
                        Outside.of(helper, advanced, LEFT.east()));
        set(helper, basic, 500, 0, BASIC_FULL);
        set(helper, advanced, 500, 0, ADVANCED_FULL);
        int[] held = new int[2];
        helper.startSequence()
                .thenExecuteAfter(
                        4,
                        () -> {
                            for (int i = 0; i < 2; i++) {
                                Outside outside = all.get(i);
                                held[i] = outside.cable().heldFe();
                                helper.assertTrue(held[i] > 0, "no push before the wait");
                                helper.assertValueEqual(outside.pull(helper), 100, "a live pull");
                                outside.generator().setHeldForTests(true);
                                helper.assertValueEqual(outside.pull(helper), 0, "a pull now");
                            }
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            for (Outside outside : all) {
                                outside.generator().beginReplay();
                                replayTicks(outside.generator(), 100);
                                outside.generator().endReplay();
                                outside.generator().setHeldForTests(false);
                                helper.assertValueEqual(
                                        outside.pull(helper), 0, "a pull before the first feed");
                            }
                            assertPushed(helper, all, held);
                        })
                .thenExecuteAfter(1, () -> assertPushed(helper, all, held))
                .thenExecuteAfter(
                        1,
                        () -> {
                            for (int i = 0; i < 2; i++) {
                                helper.assertTrue(
                                        all.get(i).cable().heldFe() > held[i],
                                        "no push after the first feed");
                            }
                        })
                .thenSucceed();
    }

    private static void assertPushed(GameTestHelper helper, List<Outside> all, int[] expected) {
        for (int i = 0; i < expected.length; i++) {
            helper.assertValueEqual(all.get(i).cable().heldFe(), expected[i], "FE of the cable");
        }
    }

    // The line at rest.

    /** Ticks that only burn fuel pass in one step, over the end of an item, and make no energy. */
    public static void passRestBurnsFuelAndMakesNoEnergy(GameTestHelper helper) {
        GeneratorBlockEntity basic = basic(helper, BASIC);
        hold(helper, basic, 102, 2, BASIC_FULL);
        AdvancedGeneratorBlockEntity advanced = AdvancedGeneratorFixtures.place(helper).core();
        advanced.setItem(3, new ItemStack(Items.COAL));
        hold(helper, advanced, 102, 1, ADVANCED_FULL);

        assertPassesRest(helper, basic, 3299, BASIC_FULL);
        assertPassesRest(helper, advanced, 6499, ADVANCED_FULL);
        helper.succeed();
    }

    private static void assertPassesRest(
            GameTestHelper helper, GeneratorBlockEntity generator, int rest, int fe) {
        long now = now(helper);
        generator.beginReplay();
        replayTicks(generator, 1);
        helper.assertValueEqual(generator.restTicks(), 0L, "rest after the fire started");
        replayTicks(generator, 1);
        helper.assertValueEqual(generator.restTicks(), (long) rest, "rest with 100 burn ticks");
        generator.passRest(rest);
        generator.endReplay();
        assertHolds(helper, generator, 1, 0, fe, "after the rest");
        helper.assertValueEqual(generator.awayClock(), now + 2 + rest, "the clock after the rest");
    }

    /** A generator that is off or tripped keeps its fuel. A Creative Generator has none. */
    public static void passRestOfAnOffGeneratorBurnsNothing(GameTestHelper helper) {
        GeneratorBlockEntity off = basic(helper, BASIC);
        hold(helper, off, 100, 2, 700);
        off.setSwitchedOn(false);
        assertRestBurnsNothing(helper, off, 100, 2, 700);
        GeneratorBlockEntity tripped = basic(helper, BASIC_TWIN);
        hold(helper, tripped, 100, 2, 700);
        tripped.setTripped(true);
        assertRestBurnsNothing(helper, tripped, 100, 2, 700);
        GeneratorBlockEntity creative = creative(helper, CREATIVE);
        hold(helper, creative, 0, 0, 0);
        assertRestBurnsNothing(helper, creative, 0, 0, 99_999);
        helper.succeed();
    }

    private static void assertRestBurnsNothing(
            GameTestHelper helper, GeneratorBlockEntity generator, int burn, int coal, int fe) {
        long now = now(helper);
        generator.beginReplay();
        replayTicks(generator, 2);
        helper.assertValueEqual(generator.restTicks(), Long.MAX_VALUE, "rest with no fire");
        generator.passRest(36_000);
        generator.endReplay();
        assertHolds(helper, generator, burn, coal, fe, "after 36,000 ticks of rest");
        helper.assertValueEqual(generator.awayClock(), now + 36_002, "the clock after the rest");
    }

    /** The network must see the tick after the last fuel, and the one after the fire went out. */
    public static void theTickAfterTheFuelEndsIsNotAtRest(GameTestHelper helper) {
        GeneratorBlockEntity generator = basic(helper, BASIC);
        hold(helper, generator, 3, 0, 0);
        generator.beginReplay();
        replayTicks(generator, 3);
        helper.assertValueEqual(generator.restTicks(), 0L, "rest after the last fuel");
        replayTicks(generator, 1);
        helper.assertValueEqual(generator.restTicks(), 0L, "rest after the fire went out");
        replayTicks(generator, 1);
        helper.assertValueEqual(generator.restTicks(), Long.MAX_VALUE, "rest with no fuel");
        generator.endReplay();
        helper.succeed();
    }

    /** An engine that will start is not at rest, also when it has no fuel. */
    public static void aStartingEngineIsNotAtRest(GameTestHelper helper) {
        AdvancedGeneratorFixtures placed = AdvancedGeneratorFixtures.place(helper);
        AdvancedGeneratorBlockEntity core = placed.core();
        core.toggleSwitch();
        core.setHeldForTests(true);
        core.beginReplay();
        for (int tick = 1; tick <= 63; tick++) {
            replayTicks(core, 1);
            helper.assertValueEqual(core.restTicks(), 0L, "rest at tick " + tick);
        }
        placed.assertState(State.ON);
        replayTicks(core, 1);
        helper.assertValueEqual(core.restTicks(), Long.MAX_VALUE, "rest after the start");
        core.endReplay();
        helper.succeed();
    }

    // Whether the generator is whole.

    /**
     * A mirrored Advanced Generator that waits takes the fuel and the energy of the original before
     * its replay. It owes no time: the save belongs to another generator. Then a cell of it goes,
     * and the check removes it.
     */
    public static void prepareReplayTakesTheHandoverOfAMirroredCore(GameTestHelper helper) {
        StructureTemplate template = captureGenerator(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            BlockPos origin = helper.absolutePos(COPY);
                            StructurePlaceSettings settings =
                                    new StructurePlaceSettings().setMirror(Mirror.FRONT_BACK);
                            placeCopy(helper, template, origin, settings, Block.UPDATE_ALL);
                            AdvancedGeneratorBlockEntity core =
                                    helper.getBlockEntity(
                                            COPY.west().south(3),
                                            AdvancedGeneratorBlockEntity.class);
                            core.setHeldForTests(true);
                            helper.assertTrue(core.isHandoverPending(), "nothing to take");
                            assertTakes(helper, core);

                            helper.getLevel()
                                    .setBlock(
                                            cell(core, 9), Blocks.AIR.defaultBlockState(), SILENT);
                            helper.assertValueEqual(
                                    core.prepareReplay(), Readiness.GONE, "with a missing cell");
                            helper.assertTrue(core.isRemoved(), "a broken generator stands");
                        })
                .thenSucceed();
    }

    /**
     * The second half of a mirrored Advanced Generator lies in a chunk that is not loaded: its
     * replay waits and loads nothing. When the chunk loads, it takes the contents.
     */
    public static void prepareReplayWaitsWhileTheSourceCellIsAway(GameTestHelper helper) {
        StructureTemplate template = captureGenerator(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos =
                MachineFrameworkGameTests.edgeMaster(level, chunkMiddle(helper), Direction.EAST);
        int x = SectionPos.blockToSectionCoord(pos.getX()) + 1;
        int z = SectionPos.blockToSectionCoord(pos.getZ());
        BlockPos origin = pos.offset(1, 0, -3);
        try {
            placeColumn(helper, template, origin, pos.getX());
            AdvancedGeneratorBlockEntity core =
                    blockEntityAt(helper, pos, AdvancedGeneratorBlockEntity.class);
            helper.assertValueEqual(core.prepareReplay(), Readiness.WAIT, "with the source away");
            helper.assertTrue(core.isEmpty(), "contents before the source");
            helper.assertTrue(
                    level.getChunkSource().getChunkNow(x, z) == null, "the check loads a chunk");

            level.getChunk(x, z);
            placeColumn(helper, template, origin, pos.getX() + 1);
            assertTakes(helper, core);
        } finally {
            for (int cell = 0; cell < AdvancedGeneratorCells.CELLS; cell++) {
                clearCell(level, AdvancedGeneratorCells.cellPos(pos, Direction.NORTH, cell));
            }
        }
        helper.succeed();
    }

    /** The rest of an Advanced Generator lies in a chunk that is not loaded: its replay waits. */
    public static void prepareReplayWaitsWhileACellIsAway(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = chunkMiddle(helper);
        int x = SectionPos.blockToSectionCoord(middle.getX());
        int z = SectionPos.blockToSectionCoord(middle.getZ());
        while (level.getChunkSource().getChunkNow(x, z - 1) != null) {
            z--;
        }
        BlockPos pos =
                new BlockPos(middle.getX(), level.getMaxY() - 2, SectionPos.sectionToBlockCoord(z));
        var state =
                BlockInit.ADVANCED_GENERATOR
                        .get()
                        .defaultBlockState()
                        .setValue(AdvancedGeneratorBlock.FACING, Direction.NORTH)
                        .setValue(AdvancedGeneratorBlock.PARTS, 31);
        List<Integer> loaded = List.of(0, 1, 8, 9);
        try {
            for (int cell : loaded) {
                BlockPos cellPos = AdvancedGeneratorCells.cellPos(pos, Direction.NORTH, cell);
                helper.assertValueEqual(cellPos.getZ(), pos.getZ(), "the row of cell " + cell);
                level.setBlock(cellPos, state.setValue(AdvancedGeneratorBlock.CELL, cell), SILENT);
            }
            AdvancedGeneratorBlockEntity core =
                    blockEntityAt(helper, pos, AdvancedGeneratorBlockEntity.class);
            helper.assertValueEqual(core.prepareReplay(), Readiness.WAIT, "with 12 cells away");
            helper.assertFalse(core.isRemoved(), "the check removed it");
            helper.assertTrue(
                    level.getChunkSource().getChunkNow(x, z - 1) == null,
                    "the check loads a chunk");
        } finally {
            for (int cell : loaded) {
                clearCell(level, AdvancedGeneratorCells.cellPos(pos, Direction.NORTH, cell));
            }
        }
        helper.succeed();
    }

    /** Copies an Advanced Generator with 3 coal and 421 FE. */
    private static StructureTemplate captureGenerator(GameTestHelper helper) {
        AdvancedGeneratorFixtures original = AdvancedGeneratorFixtures.place(helper);
        original.fuel(3);
        CompoundTag tag = original.save();
        tag.putInt("energy", 421);
        tag.putLong("last_burn_game_time", now(helper));
        GridMemoryFixtures.load(helper, original.core(), tag);
        StructureTemplate template = new StructureTemplate();
        template.fillFromWorld(
                helper.getLevel(),
                helper.absolutePos(CORE.north(3)),
                new BlockPos(2, 2, 4),
                false,
                List.of());
        return template;
    }

    private static void placeCopy(
            GameTestHelper helper,
            StructureTemplate template,
            BlockPos origin,
            StructurePlaceSettings settings,
            int flags) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(
                template.placeInWorld(level, origin, origin, settings, level.getRandom(), flags),
                "the copy is missing");
    }

    /** Places only the cells of a mirrored copy that have this x, so no other chunk loads. */
    private static void placeColumn(
            GameTestHelper helper, StructureTemplate template, BlockPos origin, int x) {
        BoundingBox column =
                new BoundingBox(
                        x, origin.getY(), origin.getZ(), x, origin.getY() + 1, origin.getZ() + 3);
        StructurePlaceSettings settings =
                new StructurePlaceSettings()
                        .setMirror(Mirror.FRONT_BACK)
                        .setKnownShape(true)
                        .setBoundingBox(column);
        placeCopy(helper, template, origin, settings, SILENT);
    }

    private static void assertTakes(GameTestHelper helper, AdvancedGeneratorBlockEntity core) {
        helper.assertValueEqual(core.prepareReplay(), Readiness.READY, "with the source there");
        assertHolds(helper, core, 0, 3, 421, "after the take");
        helper.assertValueEqual(core.awayClock(), now(helper), "the clock after the take");
    }

    private static BlockPos cell(AdvancedGeneratorBlockEntity core, int cell) {
        return AdvancedGeneratorCells.cellPos(core.getBlockPos(), Direction.NORTH, cell);
    }

    /** Returns a position in the middle of the test's own chunk, away from other chunks. */
    private static BlockPos chunkMiddle(GameTestHelper helper) {
        return SectionPos.of(helper.absolutePos(CORE)).center();
    }

    private static void clearCell(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
    }
}
