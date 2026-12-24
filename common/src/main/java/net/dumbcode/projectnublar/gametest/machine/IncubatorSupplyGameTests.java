package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.BASE_RUN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.HOT_RUN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.QUARTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.SECOND;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertKind;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.build;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.bulb;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.bulbs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.client;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.container;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.containers;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.count;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.energy;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBed;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.finish;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.number;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.open;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.plantMatter;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.powered;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.prepare;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.putEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.raised;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.ready;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.rexEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setCount;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setTicksToUnit;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.takeIn;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.tick;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.withServerValues;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;

import java.util.Map;
import net.dumbcode.projectnublar.block.entity.IncubatorBlock;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The plant matter and the power that the Incubator uses, and the eggs that miss one of them. */
public final class IncubatorSupplyGameTests {
    private static final String STALL = "stall";
    private static final String DRAIN = "drain_milli";

    /** A minute of paid ticks, which use two units of plant matter. */
    private static final int MINUTE = 1200;

    private IncubatorSupplyGameTests() {
        throw new AssertionError("No instances");
    }

    // The plant matter.

    /** A stack goes in item by item with few updates; a full gauge leaves the rest. */
    public static void theIncubatorTakesOnePlantMatterPerTickUpToItsLimit(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        int[] sent = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            sent[0] = incubator.syncsSent();
                            plantMatter(incubator, 64);
                        })
                .thenExecuteAfter(1, () -> assertPlantMatter(helper, incubator, 1, 63))
                .thenExecuteAfter(1, () -> assertPlantMatter(helper, incubator, 2, 62))
                .thenExecuteAfter(61, () -> assertPlantMatter(helper, incubator, 63, 1))
                .thenExecuteAfter(1, () -> assertPlantMatter(helper, incubator, 64, 0))
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertTrue(
                                    incubator.syncsSent() - sent[0] <= 2, "too many updates");
                            plantMatter(incubator, 64);
                        })
                .thenExecuteAfter(35, () -> assertPlantMatter(helper, incubator, 99, 29))
                .thenExecuteAfter(1, () -> assertPlantMatter(helper, incubator, 100, 28))
                .thenExecuteAfter(20, () -> assertPlantMatter(helper, incubator, 100, 28))
                .thenSucceed();
    }

    private static void assertPlantMatter(
            GameTestHelper helper, IncubatorBlockEntity incubator, int gauge, int inSlot) {
        helper.assertValueEqual(incubator.plantMatter(), gauge, "plant matter in the gauge");
        helper.assertValueEqual(
                incubator.getItem(SLOT_PLANT_MATTER).getCount(), inSlot, "leaves in the slot");
    }

    /** The small container, then the large one in its place. */
    public static void theContainerSetsTheLimitTo150And200(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        container(incubator, containers().get(1));
        helper.assertValueEqual(incubator.plantCapacity(), 150, "the limit of the small one");
        for (int refill = 0; refill < 3; refill++) {
            takeIn(helper, incubator, 64);
        }
        assertPlantMatter(helper, incubator, 150, 42);
        container(incubator, containers().get(2));
        helper.assertValueEqual(incubator.plantCapacity(), 200, "the limit of the large one");
        for (int i = 0; i < 42; i++) {
            tick(helper, incubator);
        }
        assertPlantMatter(helper, incubator, 192, 0);
        takeIn(helper, incubator, 64);
        assertPlantMatter(helper, incubator, 200, 56);
        helper.succeed();
    }

    /** One minute of paid ticks uses exactly two units, whatever lies on the bed. */
    public static void twelveHundredPaidTicksUseTwoUnitsWithOneEggAndWithNine(
            GameTestHelper helper) {
        var one = powered(helper, MASTER);
        var nine = powered(helper, SECOND);
        plantMatter(one, 10);
        plantMatter(nine, 10);
        putEgg(helper, one);
        fillBed(helper, nine);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, one, 0, MINUTE - 1))
                .thenExecute(() -> {
                    assertPlantMatter(helper, one, 9, 0);
                    assertPlantMatter(helper, nine, 9, 0);
                })
                .thenWaitUntil(() -> assertProgress(helper, one, 0, MINUTE))
                .thenExecute(() -> {
                    for (int place = 0; place < 9; place++) {
                        assertProgress(helper, nine, place, MINUTE);
                    }
                    assertPlantMatter(helper, one, 8, 0);
                    assertPlantMatter(helper, nine, 8, 0);
                })
                .thenSucceed();
    }

    /** The tick that ends the only run on the bed uses plant matter as every other one. */
    public static void theLastPaidTickOfARunCounts(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        tick(helper, incubator);
        helper.assertValueEqual(incubator.finishRunsNow(), 1, "running incubations");
        setTicksToUnit(helper, incubator, 1);
        assertPlantMatter(helper, incubator, 64, 0);
        fillBuffer(incubator);
        tick(helper, incubator);
        assertKind(helper, incubator, 0, EggKind.READY);
        assertPlantMatter(helper, incubator, 63, 0);
        helper.assertValueEqual(number(helper, incubator, DRAIN), 0, "the count of the next unit");
        helper.succeed();
    }

    /** A save from before the speed setting keeps all but the last tick of a unit. */
    public static void aSaveWithOnlyTheOldDrainKeyLoadsItsShare(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        IncubatorFixtures.editSave(
                helper,
                incubator,
                save -> {
                    var added = save.getCompoundOrEmpty("projectnublar");
                    added.remove(DRAIN);
                    added.putInt("drain", 1198);
                });
        helper.assertValueEqual(number(helper, incubator, DRAIN), 1_198_000, "saved share");
        helper.assertValueEqual(number(helper, incubator, "drain"), -1, "old key");
        tick(helper, incubator);
        assertPlantMatter(helper, incubator, 63, 0);
        helper.assertValueEqual(number(helper, incubator, DRAIN), 0, "next unit");
        helper.succeed();
    }

    /** The Incubator still shows as working in these ticks, but nothing is used. */
    public static void noUnitGoesInTheTwentyTicksAfterAPowerLoss(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 5))
                .thenExecute(() -> {
                    helper.assertValueEqual(number(helper, incubator, DRAIN), 10_000, "use so far");
                    incubator.getEnergyStorage().setEnergy(0);
                })
                .thenExecuteFor(
                        25,
                        () ->
                                helper.assertValueEqual(
                                        number(helper, incubator, DRAIN),
                                        10_000,
                                        "use with no power"))
                .thenExecute(() -> fillBuffer(incubator))
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 6))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                number(helper, incubator, DRAIN), 12_000, "use with power again"))
                .thenSucceed();
    }

    /** Half of the power gives half of the ticks: 2,400 ticks use what 1,200 paid ticks use. */
    public static void withAnIntermittentSupplyOnlyThePaidTicksDrain(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        plantMatter(incubator, 10);
        putEgg(helper, incubator);
        incubator.getEnergyStorage().setEnergy(0);
        long start = helper.getTick();
        helper.onEachTick(() -> incubator.getEnergyStorage().fill(10, false));
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, MINUTE - 1))
                .thenExecute(() -> assertPlantMatter(helper, incubator, 9, 0))
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, MINUTE))
                .thenExecute(() -> {
                    assertPlantMatter(helper, incubator, 8, 0);
                    helper.assertValueInBetween(
                            2395L, helper.getTick() - start, 2405L, "ticks for 1,200 paid ones");
                    helper.assertFalse(incubator.isDark(), "the half supply is a power loss");
                })
                .thenSucceed();
    }

    /** An empty bed uses nothing, also when the next tick of use would take a unit. */
    public static void plantMatterDoesNotFallWithNoEgg(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        plantMatter(incubator, 10);
        setTicksToUnit(helper, incubator, 1);
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertPlantMatter(helper, incubator, 10, 0);
                            putEgg(helper, incubator);
                        })
                .thenExecuteAfter(1, () -> assertPlantMatter(helper, incubator, 9, 0))
                .thenSucceed();
    }

    /** The tick that uses a unit in the middle of a fill takes one leaf as every other tick. */
    public static void aUnitUsedDuringTheFillTakesNoSecondLeaf(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        plantMatter(incubator, 20);
        setTicksToUnit(helper, incubator, 1);
        tick(helper, incubator);
        assertPlantMatter(helper, incubator, 64, 19);
        tick(helper, incubator);
        assertPlantMatter(helper, incubator, 65, 18);
        helper.succeed();
    }

    /** With items in the slot the gauge stays full, and only the count tells of the intake. */
    public static void aRefillFromTheSlotComesWhenAUnitIsUsedAndTheIntakeCountRises(
            GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        for (int refill = 0; refill < 2; refill++) {
            takeIn(helper, incubator, 64);
        }
        putEgg(helper, incubator);
        var menu = open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        helper.assertValueEqual(menu.intakeCount(), 100, "the units taken in");
        setTicksToUnit(helper, incubator, 1);
        assertPlantMatter(helper, incubator, 100, 28);
        tick(helper, incubator);
        assertPlantMatter(helper, incubator, 100, 27);
        helper.assertValueEqual(menu.intakeCount(), 101, "the units after the refill");
        helper.assertValueEqual(menu.intakeItem(), Items.OAK_LEAVES, "the item that went in");
        helper.succeed();
    }

    /** An egg with no plant matter waits, and the first leaf starts it. */
    public static void withNoPlantMatterTheEggsStallAndTheFaultIsRaised(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertProgress(helper, incubator, 0, 0);
                            helper.assertTrue(
                                    raised(incubator, MachineIssue.NO_PLANT_MATTER),
                                    "no fault with an empty gauge");
                            helper.assertValueEqual(
                                    incubator.state(), IncubatorState.NO_PLANT_MATTER, "state");
                            helper.assertFalse(incubator.isActive(), "it works with no leaf");
                            assertStall(helper, incubator, 5);
                            energy(helper, incubator, 1000);
                            plantMatter(incubator, 1);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertProgress(helper, incubator, 0, 2);
                            helper.assertFalse(
                                    raised(incubator, MachineIssue.NO_PLANT_MATTER),
                                    "the fault stays");
                            helper.assertValueEqual(
                                    incubator.state(), IncubatorState.INCUBATING, "state");
                            assertStall(helper, incubator, 0);
                        })
                .thenSucceed();
    }

    private static void assertStall(
            GameTestHelper helper, IncubatorBlockEntity incubator, int ticks) {
        helper.assertValueEqual(count(helper, incubator, 0, STALL), ticks, "stalled ticks");
    }

    /** The leaves of the nest show from the first unit to the last one, with one update each. */
    public static void theBeddingFlagFollowsTheGauge(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        int[] sent = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertFalse(client(helper, incubator).bedded(), "leaves at 0");
                            sent[0] = incubator.syncsSent();
                            plantMatter(incubator, 1);
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertTrue(client(helper, incubator).bedded(), "no leaf at 1");
                            helper.assertValueEqual(
                                    incubator.syncsSent(), sent[0] + 1, "updates of the leaves");
                            putEgg(helper, incubator);
                            setTicksToUnit(helper, incubator, 30);
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertTrue(client(helper, incubator).bedded(), "no leaf at 1");
                            sent[0] = incubator.syncsSent();
                        })
                .thenWaitUntil(
                        () -> helper.assertValueEqual(incubator.plantMatter(), 0, "the gauge"))
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertFalse(client(helper, incubator).bedded(), "leaves at 0");
                            helper.assertValueEqual(
                                    incubator.syncsSent(), sent[0] + 1, "updates at the end");
                        })
                .thenSucceed();
    }

    // The eggs that stall.

    /** Both have no power: one reaches the five minutes in these 20 ticks. */
    public static void anIncubatorEggStalledFor5MinutesDiesAndOneStalledFor4Lives(
            GameTestHelper helper) {
        var five = stalled(helper, MASTER, 5990);
        var four = stalled(helper, SECOND, 4800);
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertKind(helper, five, 0, EggKind.DEAD);
                            assertStack(
                                    helper,
                                    five.getItem(0),
                                    ItemInit.CRACKED_ARTIFICIAL_EGG.get(),
                                    1,
                                    "place 0");
                            helper.assertTrue(
                                    five.eggSpot(0) != null, "the dead egg lost its spot");
                            assertKind(helper, four, 0, EggKind.INCUBATING);
                            assertStall(helper, four, 4820);
                        })
                .thenSucceed();
    }

    /** Places an Incubator with plant matter and no power, whose egg has stalled for a while. */
    private static IncubatorBlockEntity stalled(GameTestHelper helper, BlockPos master, int ticks) {
        var incubator = ready(helper, master);
        incubator.getEnergyStorage().setEnergy(0);
        setCount(helper, incubator, 0, STALL, ticks);
        return incubator;
    }

    /** One paid tick forgives the whole stall. */
    public static void aStalledEggThatAdvancesAgainStartsItsCountAtZero(GameTestHelper helper) {
        var incubator = stalled(helper, MASTER, 100);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertStall(helper, incubator, 105);
                            fillBuffer(incubator);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertProgress(helper, incubator, 0, 1);
                            assertStall(helper, incubator, 0);
                            incubator.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(3, () -> assertStall(helper, incubator, 3))
                .thenSucceed();
    }

    /** The machine still looks active in the first 20 unpaid ticks, and each of them counts. */
    public static void theTicksOfGraceAfterAPowerLossCountAsStalled(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 5))
                .thenExecute(() -> incubator.getEnergyStorage().setEnergy(0))
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertTrue(
                                    incubator.isActive() && !incubator.isDark(), "no grace");
                            assertProgress(helper, incubator, 0, 5);
                            assertStall(helper, incubator, 10);
                        })
                .thenExecuteAfter(
                        15,
                        () -> {
                            helper.assertTrue(incubator.isDark(), "no power fault");
                            assertStall(helper, incubator, 25);
                        })
                .thenSucceed();
    }

    /** No task runs and no power fault asks for ticks, so the egg itself keeps the count going. */
    public static void aWaitingIncubatorWithNoPlantMatterStillCountsItsStall(
            GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        setCount(helper, incubator, 0, STALL, 5960);
        int[] checks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            assertStall(helper, incubator, 5970);
                            helper.assertFalse(
                                    incubator.isActive() || incubator.isDark(), "it works");
                            checks[0] = incubator.edgeChecks();
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertStall(helper, incubator, 5990);
                            helper.assertValueEqual(
                                    incubator.edgeChecks(), checks[0] + 20, "checked ticks");
                        })
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertKind(helper, incubator, 0, EggKind.DEAD);
                            checks[0] = incubator.edgeChecks();
                        })
                .thenExecuteAfter(
                        20,
                        () ->
                                helper.assertValueEqual(
                                        incubator.edgeChecks(), checks[0], "ticks after the death"))
                .thenSucceed();
    }

    /** The idle Incubator sleeps; the same one with a waiting egg does not. */
    public static void anIncubatorWithNoEggAsksForNoTick(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        int[] checks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(40, () -> checks[0] = incubator.edgeChecks())
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertValueEqual(
                                    incubator.edgeChecks(), checks[0], "ticks with no egg");
                            putEgg(helper, incubator);
                        })
                .thenExecuteAfter(
                        20,
                        () ->
                                helper.assertValueEqual(
                                        incubator.edgeChecks(),
                                        checks[0] + 20,
                                        "ticks with a waiting egg"))
                .thenSucceed();
    }

    /**
     * The chunk is marked as saved in the middle of a stall, and nothing changes a slot after that.
     * A real unload must still write the count of its own moment, not the one of the save.
     */
    public static void aStallCountSurvivesASaveInTheMiddleOfTheStall(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(MASTER);
        // Beyond the region that EggPrinterGameTests uses.
        var chunk = new ChunkPos((origin.getX() >> 4) - 704, origin.getZ() >> 4);
        var pos = new BlockPos(chunk.getBlockX(8), origin.getY(), chunk.getBlockZ(8));
        var old = new IncubatorBlockEntity[1];
        int[] stall = new int[2];
        level.setChunkForced(chunk.x(), chunk.z(), true);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                                "chunk not ready"))
                .thenExecute(() -> {
                    old[0] = place(level, pos);
                    plantMatter(old[0], 5);
                    old[0].setItem(0, rexEgg());
                })
                .thenExecuteAfter(
                        30,
                        () -> {
                            stall[0] = count(helper, old[0], 0, STALL);
                            helper.assertTrue(stall[0] >= 25, "the egg does not stall");
                            level.getChunkAt(pos).tryMarkSaved();
                        })
                .thenExecuteAfter(200, () -> level.setChunkForced(chunk.x(), chunk.z(), false))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                old[0].isRemoved()
                                        && level.getChunkSource().getChunkNow(chunk.x(), chunk.z())
                                                == null,
                                "the Incubator is still loaded"))
                .thenExecute(() -> {
                    stall[1] = count(helper, old[0], 0, STALL);
                    helper.assertTrue(stall[1] >= stall[0] + 200, "the count stood still");
                    level.setChunkForced(chunk.x(), chunk.z(), true);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                                "chunk away"))
                .thenExecute(() -> {
                    try {
                        assertLoadedStall(helper, old[0], stall[1]);
                    } finally {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        level.setChunkForced(chunk.x(), chunk.z(), false);
                    }
                })
                .thenSucceed();
    }

    /** Checks the Incubator that a load put in the place of an unloaded one. */
    private static void assertLoadedStall(
            GameTestHelper helper, IncubatorBlockEntity unloaded, int stall) {
        var level = helper.getLevel();
        var loaded = level.getBlockEntity(unloaded.getBlockPos());
        helper.assertTrue(loaded != unloaded, "the same Incubator");
        helper.assertTrue(loaded instanceof IncubatorBlockEntity, "no Incubator was loaded");
        // The loaded Incubator has counted some ticks of its own already.
        helper.assertValueInBetween(
                stall,
                count(helper, (IncubatorBlockEntity) loaded, 0, STALL),
                stall + 100,
                "stalled ticks after the reload");
    }

    // The power and the light.

    /** One tick of each lamp, and of a bed with nothing to incubate. */
    public static void theIncubatorPaysItsKeyOnEachIncubatingTick(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        int[] draws = {20, 25, 33, 46};
        for (int tier = 0; tier < draws.length; tier++) {
            bulb(incubator, bulbs().get(tier));
            for (ItemStack container : containers()) {
                container(incubator, container);
                assertPays(helper, incubator, draws[tier]);
            }
        }
        incubator.removeItem(0, 1);
        assertPays(helper, incubator, 0);
        putEgg(helper, incubator);
        finish(helper, incubator, 1);
        assertKind(helper, incubator, 0, EggKind.READY);
        assertPays(helper, incubator, 0);
        helper.succeed();
    }

    private static void assertPays(
            GameTestHelper helper, IncubatorBlockEntity incubator, int draw) {
        fillBuffer(incubator);
        tick(helper, incubator);
        energy(helper, incubator, 1000 - draw);
    }

    /** A power loss stops the run where it is, and the run goes on with the power. */
    public static void withNoPowerTheIncubationKeepsItsProgress(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 5))
                .thenExecute(() -> incubator.getEnergyStorage().setEnergy(0))
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertProgress(helper, incubator, 0, 5);
                            helper.assertTrue(
                                    raised(incubator, MachineIssue.NO_POWER), "no power fault");
                            fillBuffer(incubator);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertProgress(helper, incubator, 0, 8);
                            helper.assertFalse(
                                    raised(incubator, MachineIssue.NO_POWER), "the fault stays");
                        })
                .thenSucceed();
    }

    /** The lamp is on with an empty bed too; an unfinished Incubator has no lamp. */
    public static void theIncubatorsLightFollowsItsPowerAndItsBulb(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        int[] levels = {9, 11, 13, 15};
        for (int tier = 0; tier < levels.length; tier++) {
            bulb(incubator, bulbs().get(tier));
            tick(helper, incubator);
            assertLight(helper, MASTER, levels[tier]);
        }
        incubator.getEnergyStorage().setEnergy(0);
        tick(helper, incubator);
        assertLight(helper, MASTER, 0);
        fillBuffer(incubator);
        tick(helper, incubator);
        assertLight(helper, MASTER, 15);

        var unfinished = build(helper, SECOND, 4);
        fillBuffer(unfinished);
        tick(helper, unfinished);
        assertLight(helper, SECOND, 0);
        helper.succeed();
    }

    private static void assertLight(GameTestHelper helper, BlockPos master, int level) {
        BlockState state = helper.getBlockState(master);
        helper.assertValueEqual(state.getValue(IncubatorBlock.LIGHT), level, "the light value");
        helper.assertValueEqual(state.getLightEmission(), level, "the light of the block");
    }

    // The server config file.

    /** Half of 30 minutes is half of 15 minutes, for an egg that waits for plant matter too. */
    public static void aShorterRunInTheConfigKeepsTheShareOfAStalledEgg(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        setProgress(helper, incubator, 0, HOT_RUN);
        tick(helper, incubator);
        assertClock(helper, incubator, HOT_RUN, BASE_RUN);
        withServerValues(
                Map.of("incubation.minutes", 15),
                () -> {
                    tick(helper, incubator);
                    assertClock(helper, incubator, QUARTER, HOT_RUN);
                });
        helper.succeed();
    }

    /** Checks the clock of place 0 that a client gets. */
    private static void assertClock(
            GameTestHelper helper, IncubatorBlockEntity incubator, int ticks, int runTicks) {
        var clock = client(helper, incubator).clock(0);
        helper.assertValueEqual(clock.runTimeTicks(), runTicks, "the run time of the clock");
        helper.assertValueEqual(clock.ticksAtEdge(), ticks, "the ticks of the clock");
    }

    /** The Incubator sleeps with a full gauge, and the new numbers wake it. */
    public static void aConfigChangeReachesAnIdleIncubator(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        takeIn(helper, incubator, 64);
        plantMatter(incubator, 64);
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertPlantMatter(helper, incubator, 100, 28);
                            assertLight(helper, MASTER, 9);
                            int checks = incubator.edgeChecks();
                            tick(helper, incubator);
                            helper.assertValueEqual(
                                    incubator.edgeChecks(), checks, "checks of the idle one");
                            withServerValues(
                                    Map.of(
                                            "incubation.plant_matter.none",
                                            120,
                                            "incubation.light_level.base",
                                            12),
                                    () -> {
                                        for (int i = 0; i < 20; i++) {
                                            tick(helper, incubator);
                                        }
                                        assertPlantMatter(helper, incubator, 120, 8);
                                        assertLight(helper, MASTER, 12);
                                    });
                        })
                .thenSucceed();
    }

    /** A steady run changes no block, so no chunk is drawn again and no light is worked out. */
    public static void theIncubatorsLightChangesOnlyOnAChange(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        prepare(helper, incubator);
        var steady = new BlockState[1];
        int[] sent = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertLight(helper, MASTER, 9);
                            steady[0] = helper.getBlockState(MASTER);
                            sent[0] = incubator.syncsSent();
                        })
                .thenExecuteFor(
                        100,
                        () -> {
                            helper.assertTrue(
                                    helper.getBlockState(MASTER) == steady[0], "a new block state");
                            helper.assertValueEqual(
                                    incubator.syncsSent(), sent[0], "block updates");
                        })
                .thenSucceed();
    }
}
