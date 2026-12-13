package net.dumbcode.projectnublar.gametest.power;

import java.util.List;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the power networks (F1.11): how conduits, generators, machine cells and the GameTest
 * consumer join, leave and split networks, that idle conduits cost no tick, and that a network
 * never loads a chunk. The gold conduit tests also check energy flow. All use the herd arena.
 * {@link PowerTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test
 * instances. Run one test with {@code /test run projectnublar:<name>}, where the name is the method
 * name in lower case.
 *
 * <p>The manager handles what changed in a tick at the end of the next level tick: the game ticks
 * the levels before the GameTests in each server tick. So a test checks a change one or two ticks
 * after it makes it.
 *
 * <p>The level's one manager also handles members of other tests: the runner keeps the structures
 * of the earlier batches and lets their chunks go when each batch ends, so those chunks unload
 * during later tests and their members' hooks make rebuild passes. So a test counts only its own
 * network's work: the network object that it watches stays the same object with the same {@link
 * PowerNetwork#membershipVersion()}. A pass that rebuilds the network makes a new object; a pass
 * that joins anything to it raises the version. {@code twentyconduitsinonetickmakeonerebuild} also
 * reads the manager's pass count one tick after its change: the game ticks the level, and so the
 * manager, once between two GameTest ticks, so that count rises by exactly one pass.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 for the tests
 * whose checks end within 6 ticks; 140 for {@code sixtyidleconduitsrunnotick} (2 + 100 ticks); 100
 * for {@code abrokenmemberleavesitsnetwork} (2 ticks, then up to one heartbeat of 60 ticks and one
 * more tick); 300 for {@code anetworkneverloadsachunk} (the far chunks load in a few ticks, then 2
 * + 61 ticks) and for {@code areloadedchunkrejoinsitsnetworkinonepass} (a far chunk loads, unloads
 * and loads again, a few ticks each).
 */
public final class PowerNetworkGameTests {
    /** The arena floor is template y=0; blocks stand at y=1. */
    private static final int FLOOR_Y = 1;

    /** Ticks after a change by which the manager has handled it (see the class Javadoc). */
    private static final int JOIN_TICKS = 2;

    /** Conduits in a run of {@code sixtyidleconduitsrunnotick}: three rows of twenty. */
    private static final int IDLE_ROW_LENGTH = 20;

    private static final int IDLE_ROWS = 3;

    /** How long {@code sixtyidleconduitsrunnotick} watches the idle conduits. */
    private static final int IDLE_WATCH_TICKS = 100;

    /**
     * Blocks east of the test to the chunk that {@code anetworkneverloadsachunk} force-loads: far
     * from every test structure of the batch, so only that test's ticket loads chunks there.
     */
    private static final int FAR_BLOCKS = 2048;

    /**
     * Chunks from a force-loaded chunk to the last ring of loaded chunks around it. A forced ticket
     * gives the chunk level 31; each ring adds 1, and level 33 is the last full chunk.
     */
    private static final int LOADED_RING = 2;

    /**
     * Block flags that send the change to clients and update no neighbour, so no neighbour read
     * loads a chunk.
     */
    private static final int NO_NEIGHBOUR_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** The local x of the east edge of a chunk. */
    private static final int CHUNK_EAST_EDGE = 15;

    /** The local z of the run in the far chunk. */
    private static final int CHUNK_MIDDLE = 8;

    /** Conduits in the run of {@code areloadedchunkrejoinsitsnetworkinonepass}. */
    private static final int RELOAD_RUN_LENGTH = 3;

    private PowerNetworkGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A conduit placed at the end of a run of three joins the run's network: the network keeps its
     * object and its id and has four conductors.
     */
    public static void aPlacedConduitJoinsTheNetworkNextToIt(GameTestHelper helper) {
        BlockPos start = new BlockPos(2, FLOOR_Y, 2);
        placeRun(helper, start, 3);
        BlockPos added = start.east(3);
        PowerNetwork[] before = new PowerNetwork[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            before[0] = assertNetwork(helper, start, 3);
                            helper.setBlock(added, BlockInit.POWER_CONDUIT.get());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork after = assertNetwork(helper, added, 4);
                            helper.assertTrue(
                                    after == before[0] && after.id() == before[0].id(),
                                    "the placed conduit is on network "
                                            + after.id()
                                            + ", not on the run's network "
                                            + before[0].id());
                        })
                .thenSucceed();
    }

    /**
     * A conduit placed between a run of five and a run of two joins them: one network of eight, and
     * it is the five-run's network, with the five-run's id.
     */
    public static void theLargestNetworkAdoptsTheOthers(GameTestHelper helper) {
        BlockPos fiveRun = new BlockPos(2, FLOOR_Y, 2);
        BlockPos gap = fiveRun.east(5);
        BlockPos twoRun = gap.east();
        placeRun(helper, fiveRun, 5);
        placeRun(helper, twoRun, 2);
        PowerNetwork[] large = new PowerNetwork[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            large[0] = assertNetwork(helper, fiveRun, 5);
                            PowerNetwork small = assertNetwork(helper, twoRun, 2);
                            helper.assertTrue(
                                    small != large[0],
                                    "the two runs share network "
                                            + small.id()
                                            + " before the gap is closed");
                            helper.setBlock(gap, BlockInit.POWER_CONDUIT.get());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork joined = assertNetwork(helper, twoRun.east(), 8);
                            helper.assertTrue(
                                    joined == large[0] && joined.id() == large[0].id(),
                                    "the joined network "
                                            + joined.id()
                                            + " is not the five-run's network "
                                            + large[0].id());
                            helper.assertTrue(
                                    networkOf(helper, fiveRun) == joined,
                                    "the five-run is not on the joined network");
                        })
                .thenSucceed();
    }

    /**
     * A conduit removed from the middle of a run of five splits the network at the next tick: two
     * networks of two, and none at the removed cell.
     */
    public static void aRemovedConduitSplitsTheNetworkAtTheNextTick(GameTestHelper helper) {
        BlockPos west = new BlockPos(2, FLOOR_Y, 2);
        BlockPos middle = west.east(2);
        BlockPos east = west.east(4);
        placeRun(helper, west, 5);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertNetwork(helper, west, 5);
                            helper.setBlock(middle, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    networkOf(helper, middle) == null,
                                    "the removed cell " + middle + " is still on a network");
                            PowerNetwork westPart = assertNetwork(helper, west, 2);
                            PowerNetwork eastPart = assertNetwork(helper, east, 2);
                            helper.assertTrue(
                                    westPart != eastPart,
                                    "the two halves share network " + westPart.id());
                        })
                .thenSucceed();
    }

    /**
     * Twenty conduits placed in one tick make one network of twenty in one rebuild pass: one tick
     * later {@code rebuildPasses()} has risen by exactly 1 and the network holds all twenty, and no
     * later pass rebuilds it or joins anything to it.
     */
    public static void twentyConduitsInOneTickMakeOneRebuild(GameTestHelper helper) {
        BlockPos start = new BlockPos(2, FLOOR_Y, 2);
        PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
        int passesBefore = manager.rebuildPasses();
        placeRun(helper, start, IDLE_ROW_LENGTH);
        PowerNetwork[] built = new PowerNetwork[1];

        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            built[0] = assertNetwork(helper, start, IDLE_ROW_LENGTH);
                            helper.assertValueEqual(
                                    manager.rebuildPasses(),
                                    passesBefore + 1,
                                    "rebuild passes one tick after twenty conduits were placed in"
                                            + " one tick, from "
                                            + passesBefore);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                assertSameNetwork(
                                        helper,
                                        start,
                                        built[0],
                                        IDLE_ROW_LENGTH,
                                        0,
                                        "two ticks after the pass"))
                .thenSucceed();
    }

    /**
     * Sixty conduits that change nothing cost the manager nothing: the conduit's block entity type
     * has no ticker, and over 100 ticks no pass rebuilds their network or joins anything to it (the
     * same network object, the same membership version), and the network's {@code sumsComputed()}
     * does not rise. The manager's count is level-wide, so the test reads its own network's.
     */
    public static void sixtyIdleConduitsRunNoTick(GameTestHelper helper) {
        BlockPos start = new BlockPos(2, FLOOR_Y, 2);
        for (int row = 0; row < IDLE_ROWS; row++) {
            placeRun(helper, start.south(row), IDLE_ROW_LENGTH);
        }
        PowerNetwork[] idle = new PowerNetwork[1];
        int[] versionBefore = new int[1];
        long[] sumsBefore = new long[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            idle[0] = assertNetwork(helper, start, IDLE_ROWS * IDLE_ROW_LENGTH);
                            helper.assertTrue(
                                    helper.getBlockState(start)
                                                    .getTicker(
                                                            helper.getLevel(),
                                                            BlockInit.POWER_CONDUIT_BLOCK_ENTITY
                                                                    .get())
                                            == null,
                                    "the conduit's block entity type has a ticker");
                            versionBefore[0] = idle[0].membershipVersion();
                            sumsBefore[0] = idle[0].sumsComputed();
                        })
                .thenExecuteFor(
                        IDLE_WATCH_TICKS,
                        () -> {
                            assertSameNetwork(
                                    helper,
                                    start,
                                    idle[0],
                                    IDLE_ROWS * IDLE_ROW_LENGTH,
                                    versionBefore[0],
                                    "while sixty conduits stay idle");
                            helper.assertValueEqual(
                                    idle[0].sumsComputed(),
                                    sumsBefore[0],
                                    "sums computed while sixty conduits stay idle");
                        })
                .thenSucceed();
    }

    /**
     * A generator, a GameTest consumer and both cells of a Test Machine next to conduits are on the
     * conduits' networks: the generator as a conductor and a source of the network, the consumer
     * and the machine's master as its endpoints. A conduit at the upper cell alone makes a second
     * network, which also has the master as an endpoint.
     */
    public static void aMachineOrAGeneratorNextToAConduitIsOnItsNetwork(GameTestHelper helper) {
        BlockPos run = new BlockPos(2, FLOOR_Y, 2);
        placeRun(helper, run, 3);
        BlockPos generator = run.west();
        BlockPos consumer = run.south();
        BlockPos master = run.east(3);
        BlockPos upperConduit = master.above().east();
        helper.setBlock(generator, BlockInit.BASIC_GENERATOR.get());
        helper.setBlock(consumer, PowerTestInit.CONSUMER.get());
        placeAssembledTestMachine(helper, master);
        helper.setBlock(upperConduit, BlockInit.POWER_CONDUIT.get());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork lower = assertNetwork(helper, run, 4);
                            helper.assertTrue(
                                    networkOf(helper, generator) == lower,
                                    "the generator is not on the run's network");
                            helper.assertValueEqual(
                                    lower.sourceCount(), 1, "sources of the run's network");
                            assertEndpoint(helper, lower, consumer, "the consumer");
                            assertEndpoint(
                                    helper,
                                    lower,
                                    master,
                                    "the machine's master, by its lower cell");
                            PowerNetwork upper = assertNetwork(helper, upperConduit, 1);
                            helper.assertTrue(
                                    upper != lower, "the upper conduit is on the run's network");
                            assertEndpoint(
                                    helper,
                                    upper,
                                    master,
                                    "the machine's master, by its upper cell");
                        })
                .thenSucceed();
    }

    /**
     * The arm of a conduit runs on into a Basic Generator next to it (D555): only the sides toward
     * a Basic Generator (west and below here) get their generator property, not the sides toward a
     * Creative Generator (east and above) or another conduit (north). When the Basic Generator
     * goes, the property goes with the arm.
     */
    public static void aConduitArmRunsIntoABasicGeneratorOnly(GameTestHelper helper) {
        BlockPos conduit = new BlockPos(3, FLOOR_Y + 1, 3);
        helper.setBlock(conduit, BlockInit.POWER_CONDUIT.get());
        helper.setBlock(conduit.west(), BlockInit.BASIC_GENERATOR.get());
        helper.setBlock(conduit.below(), BlockInit.BASIC_GENERATOR.get());
        helper.setBlock(conduit.east(), BlockInit.CREATIVE_GENERATOR.get());
        helper.setBlock(conduit.above(), BlockInit.CREATIVE_GENERATOR.get());
        helper.setBlock(conduit.north(), BlockInit.POWER_CONDUIT.get());

        BlockState state = helper.getBlockState(conduit);
        List<Direction> basic = List.of(Direction.WEST, Direction.DOWN);
        for (Direction side : Direction.values()) {
            helper.assertValueEqual(
                    state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)),
                    side != Direction.SOUTH,
                    "arm toward " + side);
            helper.assertValueEqual(
                    state.getValue(ConduitBlock.GENERATOR_BY_DIRECTION.get(side)),
                    basic.contains(side),
                    "generator property toward " + side);
        }

        helper.setBlock(conduit.west(), Blocks.AIR);
        BlockState after = helper.getBlockState(conduit);
        helper.assertTrue(
                !after.getValue(PipeBlock.WEST) && !after.getValue(ConduitBlock.GENERATOR_WEST),
                "the west arm stays after the Basic Generator went");
        helper.succeed();
    }

    /**
     * A conduit that a world editor removes without a block update (it writes the chunk section, so
     * no block entity hook runs) leaves its network at the network's next heartbeat, within 60
     * ticks. The lone conduit's network is then gone.
     */
    public static void aBrokenMemberLeavesItsNetwork(GameTestHelper helper) {
        BlockPos lone = new BlockPos(3, FLOOR_Y, 3);
        helper.setBlock(lone, BlockInit.POWER_CONDUIT.get());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertNetwork(helper, lone, 1);
                            removeWithoutAnUpdate(helper, lone);
                            helper.assertTrue(
                                    networkOf(helper, lone) != null,
                                    "the conduit left its network before a heartbeat");
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                networkOf(helper, lone) == null,
                                "the heartbeat has not found the removed conduit yet"))
                .thenExecute(() -> helper.getLevel().removeBlockEntity(helper.absolutePos(lone)))
                .thenSucceed();
    }

    /**
     * A conduit run that ends at the edge of a chunk that is not loaded makes an open network and
     * loads nothing. The test force-loads a chunk far from the test; the run lies in the last ring
     * of full chunks around it, and its east arm points into the next chunk, which is not loaded.
     * The run is placed with no neighbour update, so no block read loads a chunk. At every tick
     * from before the run to the network's next heartbeat, that chunk has never been a full chunk
     * (see {@link #assertNeverFull}), and the network is open after the pass and after the
     * heartbeat. The test removes the run and the force at the end.
     */
    public static void aNetworkNeverLoadsAChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(0, FLOOR_Y, 0));
        int forcedX = SectionPos.blockToSectionCoord(origin.getX() + FAR_BLOCKS);
        int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
        int runChunkX = forcedX + LOADED_RING;
        ChunkPos away = new ChunkPos(runChunkX + 1, chunkZ);
        BlockPos east =
                new BlockPos(
                        SectionPos.sectionToBlockCoord(runChunkX) + CHUNK_EAST_EDGE,
                        origin.getY(),
                        SectionPos.sectionToBlockCoord(chunkZ) + CHUNK_MIDDLE);
        PowerNetworkManager manager = PowerNetworkManager.get(level);
        level.setChunkForced(forcedX, chunkZ, true);

        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                level.getChunkSource().getChunkNow(runChunkX, chunkZ) != null,
                                "the chunk of the run has not loaded yet"))
                .thenExecute(() -> {
                    assertNeverFull(helper, level, away, "before the run");
                    placeEdgeRun(level, east);
                })
                .thenExecuteFor(
                        JOIN_TICKS, () -> assertNeverFull(helper, level, away, "during the pass"))
                .thenExecute(() ->
                        assertOpenNetwork(
                                helper, manager.networkOf(east), "after the manager's pass"))
                .thenExecuteFor(
                        PowerNetworkManager.HEARTBEAT_TICKS + 1,
                        () -> assertNeverFull(helper, level, away, "until a heartbeat"))
                .thenExecute(() -> {
                    assertOpenNetwork(helper, manager.networkOf(east), "after a heartbeat");
                    assertNeverFull(helper, level, away, "after a heartbeat");
                    removeEdgeRun(level, east);
                    level.setChunkForced(forcedX, chunkZ, false);
                })
                .thenSucceed();
    }

    /**
     * A feeder placed next to a lone generator becomes an endpoint of the generator's network, and
     * leaves it when it is broken. A feeder has no power hook of its own: the generator notes the
     * change next to it.
     */
    public static void aFeederNextToAGeneratorJoinsAndLeavesItsNetwork(GameTestHelper helper) {
        BlockPos generator = new BlockPos(3, FLOOR_Y, 3);
        BlockPos feeder = generator.east();
        helper.setBlock(generator, BlockInit.BASIC_GENERATOR.get());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    assertNetwork(helper, generator, 1).endpointCount(),
                                    0,
                                    "endpoints of the lone generator's network");
                            helper.setBlock(feeder, BlockInit.CARNIVORE_FEEDER_ONE.get());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertEndpoint(
                                    helper,
                                    assertNetwork(helper, generator, 1),
                                    feeder,
                                    "the placed feeder");
                            helper.setBlock(feeder, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork after = assertNetwork(helper, generator, 1);
                            helper.assertFalse(
                                    after.hasEndpoint(helper.absolutePos(feeder)),
                                    "the broken feeder at "
                                            + feeder
                                            + " is still an endpoint of network "
                                            + after.id());
                        })
                .thenSucceed();
    }

    /**
     * Members in a chunk that unloads leave their network, and when the chunk loads again they
     * rejoin in one pass. Their load hooks run while the chunk loads, before it is in the level,
     * and only note their positions; the manager floods once at its next tick: the first network it
     * shows holds all three conduits and the consumer, and no later pass rebuilds it or joins
     * anything to it. The test force-loads a chunk far south of the test, builds the run there,
     * lets the chunk unload and loads it again. It removes the run and the force at the end.
     */
    public static void aReloadedChunkRejoinsItsNetworkInOnePass(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(0, FLOOR_Y, 0));
        ChunkPos far =
                new ChunkPos(
                        SectionPos.blockToSectionCoord(origin.getX()),
                        SectionPos.blockToSectionCoord(origin.getZ() + FAR_BLOCKS));
        BlockPos west =
                new BlockPos(
                        far.getBlockX(CHUNK_MIDDLE - 2),
                        origin.getY(),
                        far.getBlockZ(CHUNK_MIDDLE));
        BlockPos consumer = west.east(RELOAD_RUN_LENGTH);
        PowerNetworkManager manager = PowerNetworkManager.get(level);
        PowerNetwork[] rejoined = new PowerNetwork[1];
        level.setChunkForced(far.x(), far.z(), true);

        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                level.getChunkSource().getChunkNow(far.x(), far.z()) != null,
                                "the far chunk has not loaded yet"))
                .thenExecute(() -> placeReloadRun(level, west))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertReloadNetwork(
                                    helper, manager.networkOf(west), consumer, "before the unload");
                            level.setChunkForced(far.x(), far.z(), false);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                manager.networkOf(west) == null,
                                "the far chunk has not unloaded yet"))
                .thenExecute(() -> level.setChunkForced(far.x(), far.z(), true))
                .thenWaitUntil(() -> {
                    rejoined[0] = manager.networkOf(west);
                    helper.assertTrue(rejoined[0] != null, "the run has not rejoined yet");
                })
                .thenExecute(() ->
                        assertReloadNetwork(helper, rejoined[0], consumer, "when it rejoined"))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(
                                    manager.networkOf(west) == rejoined[0]
                                            && rejoined[0].membershipVersion() == 0,
                                    "a later pass changed the rejoined network: it is "
                                            + describe(manager.networkOf(west))
                                            + " with version "
                                            + rejoined[0].membershipVersion());
                            removeReloadRun(level, west);
                            level.setChunkForced(far.x(), far.z(), false);
                        })
                .thenSucceed();
    }

    /** A Basic Generator feeds a consumer across copper and gold on the same network. */
    public static void aGoldConduitJoinsACopperNetwork(GameTestHelper helper) {
        BlockPos copper = new BlockPos(2, FLOOR_Y, 2);
        BlockPos gold = copper.east();
        helper.setBlock(copper, BlockInit.POWER_CONDUIT.get());
        helper.setBlock(gold, BlockInit.GOLD_POWER_CONDUIT.get());
        PowerFlowFixtures.placeGenerator(helper, copper.west())
                .setItem(0, new ItemStack(Items.COAL));
        TestConsumerBlockEntity consumer = PowerFlowFixtures.placeConsumer(helper, gold.east());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork network = assertNetwork(helper, copper, 3);
                            helper.assertTrue(
                                    networkOf(helper, copper.west()) == network
                                            && networkOf(helper, gold) == network,
                                    "the generator and both conduits must share a network");
                            assertEndpoint(helper, network, gold.east(), "the consumer");
                            helper.assertTrue(
                                    consumer.isPowered() && consumer.energyFe() > 0,
                                    "no power reached the consumer through gold");
                        })
                .thenSucceed();
    }

    /** Only a builder can swap. Survival takes one gold and returns one copper, even when full. */
    public static void aGoldConduitSwapsAPlacedCopperOneAndGivesItBack(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, FLOOR_Y, 2);
        Block copper = BlockInit.POWER_CONDUIT.get();
        Block gold = BlockInit.GOLD_POWER_CONDUIT.get();
        helper.setBlock(pos, copper);
        Player visitor = holdingConduits(helper, GameType.ADVENTURE, gold);
        helper.useBlock(pos, visitor);
        helper.assertBlockPresent(copper, pos);
        helper.assertBlockPresent(Blocks.AIR, pos.north());
        helper.assertValueEqual(visitor.getMainHandItem().getCount(), 2, "adventure stack");

        Player builder = holdingConduits(helper, GameType.SURVIVAL, gold);
        helper.useBlock(pos, builder);
        helper.assertBlockPresent(gold, pos);
        helper.assertBlockPresent(Blocks.AIR, pos.north());
        helper.assertValueEqual(builder.getInventory().countItem(gold.asItem()), 1, "gold left");
        helper.assertValueEqual(
                builder.getInventory().countItem(copper.asItem()), 1, "copper returned");
        helper.assertItemEntityNotPresent(copper.asItem());

        BlockPos feet = pos.east();
        Player full = holdingConduits(helper, GameType.SURVIVAL, gold);
        full.setPos(Vec3.atBottomCenterOf(helper.absolutePos(feet)));
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            full.getInventory().setItem(slot, new ItemStack(gold, 2));
        }
        helper.setBlock(pos, copper);
        helper.useBlock(pos, full);
        helper.assertBlockPresent(gold, pos);
        helper.assertValueEqual(full.getMainHandItem().getCount(), 1, "gold left when full");
        helper.assertItemEntityCountIs(copper.asItem(), feet, 0, 1);
        helper.succeed();
    }

    /** Copper on gold and matching tiers both leave the target and place beside it. */
    public static void aCopperConduitDoesNotSwapAGoldOne(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, FLOOR_Y, 2);
        Block copper = BlockInit.POWER_CONDUIT.get();
        Block gold = BlockInit.GOLD_POWER_CONDUIT.get();
        helper.setBlock(pos, gold);
        helper.useBlock(pos, holdingConduits(helper, GameType.SURVIVAL, copper));
        helper.assertBlockPresent(gold, pos);
        helper.assertBlockPresent(copper, pos.north());
        for (Block tier : List.of(copper, gold)) {
            helper.setBlock(pos, tier);
            helper.setBlock(pos.north(), Blocks.AIR);
            helper.useBlock(pos, holdingConduits(helper, GameType.SURVIVAL, tier));
            helper.assertBlockPresent(tier, pos);
            helper.assertBlockPresent(tier, pos.north());
        }
        helper.succeed();
    }

    /** A creative swap keeps both arms and the rebuilt network delivers fresh energy. */
    public static void aSwappedConduitKeepsTheNetworkPowered(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, FLOOR_Y, 2);
        Block copper = BlockInit.POWER_CONDUIT.get();
        Block gold = BlockInit.GOLD_POWER_CONDUIT.get();
        helper.setBlock(pos, copper);
        PowerFlowFixtures.placeGenerator(helper, pos.west()).setItem(0, new ItemStack(Items.COAL));
        TestConsumerBlockEntity consumer = PowerFlowFixtures.placeConsumer(helper, pos.east());
        Player player = holdingConduits(helper, GameType.CREATIVE, gold);
        PowerNetwork[] before = new PowerNetwork[1];
        long[] receivedFe = new long[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            before[0] = assertNetwork(helper, pos, 2);
                            helper.assertTrue(consumer.isPowered(), "no power before the swap");
                            receivedFe[0] = consumer.energyFe() + consumer.drainedFe();
                            helper.useBlock(pos, player);
                            helper.assertBlockPresent(gold, pos);
                            BlockState state = helper.getBlockState(pos);
                            helper.assertTrue(
                                    state.getValue(PipeBlock.WEST)
                                            && state.getValue(ConduitBlock.GENERATOR_WEST)
                                            && state.getValue(PipeBlock.EAST),
                                    "the swap lost an arm or the generator extension");
                            helper.assertValueEqual(
                                    player.getInventory().countItem(gold.asItem()), 2, "gold kept");
                            helper.assertValueEqual(
                                    player.getInventory().countItem(copper.asItem()), 0, "refund");
                            helper.assertItemEntityNotPresent(copper.asItem());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork after = assertNetwork(helper, pos, 2);
                            helper.assertTrue(after != before[0], "the network was not rebuilt");
                            assertEndpoint(helper, after, pos.east(), "the consumer");
                            helper.assertTrue(
                                    consumer.isPowered()
                                            && consumer.energyFe() + consumer.drainedFe()
                                                    > receivedFe[0],
                                    "no new power reached the consumer after the swap");
                        })
                .thenSucceed();
    }

    private static Player holdingConduits(GameTestHelper helper, GameType mode, Block block) {
        Player player = helper.makeMockPlayer(mode);
        mode.updatePlayerAbilities(player.getAbilities());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block, 2));
        return player;
    }

    /** Places a run of {@code length} conduits from {@code start} toward the east. */
    static void placeRun(GameTestHelper helper, BlockPos start, int length) {
        for (int i = 0; i < length; i++) {
            helper.setBlock(start.east(i), BlockInit.POWER_CONDUIT.get());
        }
    }

    /**
     * Places a finished Test Machine with its master at {@code master} (and its upper cell above)
     * with the creative Assembled item, used on the floor's top face, and returns its master's
     * block entity. The item places the machine with a full buffer.
     */
    static TestMachineBlockEntity placeAssembledTestMachine(
            GameTestHelper helper, BlockPos master) {
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.setItemInHand(
                InteractionHand.MAIN_HAND,
                new ItemStack(TestMachineInit.MACHINE.assembledItem().get()));
        BlockPos floor = helper.absolutePos(master.below());
        BlockHitResult hit =
                new BlockHitResult(
                        Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        creative.getMainHandItem()
                .useOn(new UseOnContext(creative, InteractionHand.MAIN_HAND, hit));
        return helper.getBlockEntity(master, TestMachineBlockEntity.class);
    }

    /**
     * Writes air into the chunk section at {@code pos}, as a world editor does: no block update, no
     * block entity hook. The block entity stays in the chunk until the test removes it.
     */
    private static void removeWithoutAnUpdate(GameTestHelper helper, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        LevelChunk chunk = helper.getLevel().getChunkAt(absolute);
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(absolute.getY()));
        section.setBlockState(
                SectionPos.sectionRelative(absolute.getX()),
                SectionPos.sectionRelative(absolute.getY()),
                SectionPos.sectionRelative(absolute.getZ()),
                Blocks.AIR.defaultBlockState());
    }

    /**
     * Places three conduits that end at {@code east}, linked west to east, with an east arm on the
     * last one, and updates no neighbour.
     */
    private static void placeEdgeRun(ServerLevel level, BlockPos east) {
        BlockState conduit = BlockInit.POWER_CONDUIT.get().defaultBlockState();
        level.setBlock(east.west(2), conduit.setValue(PipeBlock.EAST, true), NO_NEIGHBOUR_FLAGS);
        level.setBlock(
                east.west(),
                conduit.setValue(PipeBlock.WEST, true).setValue(PipeBlock.EAST, true),
                NO_NEIGHBOUR_FLAGS);
        level.setBlock(
                east,
                conduit.setValue(PipeBlock.WEST, true).setValue(PipeBlock.EAST, true),
                NO_NEIGHBOUR_FLAGS);
    }

    /**
     * Places the far run of {@code areloadedchunkrejoinsitsnetworkinonepass}: three conduits from
     * {@code west} toward the east, then a consumer, with block updates.
     */
    private static void placeReloadRun(ServerLevel level, BlockPos west) {
        for (int i = 0; i < RELOAD_RUN_LENGTH; i++) {
            level.setBlockAndUpdate(
                    west.east(i), BlockInit.POWER_CONDUIT.get().defaultBlockState());
        }
        level.setBlockAndUpdate(
                west.east(RELOAD_RUN_LENGTH), PowerTestInit.CONSUMER.get().defaultBlockState());
    }

    /** Removes the conduits and the consumer of {@link #placeReloadRun}. */
    private static void removeReloadRun(ServerLevel level, BlockPos west) {
        for (int i = 0; i <= RELOAD_RUN_LENGTH; i++) {
            level.setBlockAndUpdate(west.east(i), Blocks.AIR.defaultBlockState());
        }
    }

    /** Removes the three conduits of {@link #placeEdgeRun} and updates no neighbour. */
    private static void removeEdgeRun(ServerLevel level, BlockPos east) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int i = 0; i < 3; i++) {
            level.setBlock(east.west(i), air, NO_NEIGHBOUR_FLAGS);
        }
    }

    /**
     * Fails when the chunk {@code chunk} has been a full chunk while its holder lived. A chunk that
     * reached the full status keeps it as its persisted status after its ticket drops, as long as
     * the holder lives; the chunk next to the run keeps a holder at level 34, so a load of even one
     * tick shows here. The chunk lies far from the world's other chunks, so nothing else made it
     * full before.
     */
    private static void assertNeverFull(
            GameTestHelper helper, ServerLevel level, ChunkPos chunk, String when) {
        ChunkHolder holder =
                level.getChunkSource().chunkMap.getUpdatingChunkIfPresent(chunk.pack());
        ChunkStatus reached = holder == null ? null : holder.getPersistedStatus();
        helper.assertTrue(
                reached == null || !reached.isOrAfter(ChunkStatus.FULL),
                "the chunk " + chunk + " east of the run has been a full chunk " + when);
    }

    /**
     * Fails unless the conductor at {@code pos} is still on {@code expected}, with {@code
     * conductors} conductors and the membership version {@code version}.
     */
    private static void assertSameNetwork(
            GameTestHelper helper,
            BlockPos pos,
            PowerNetwork expected,
            int conductors,
            int version,
            String when) {
        PowerNetwork now = networkOf(helper, pos);
        helper.assertTrue(
                now == expected
                        && expected.conductorCount() == conductors
                        && expected.membershipVersion() == version,
                "the conductor at "
                        + pos
                        + " is on "
                        + describe(now)
                        + " "
                        + when
                        + ", not on "
                        + expected
                        + " with version "
                        + version
                        + " (now "
                        + expected.membershipVersion()
                        + ")");
    }

    /** Fails unless {@code network} holds the far run's three conduits and its consumer. */
    private static void assertReloadNetwork(
            GameTestHelper helper, @Nullable PowerNetwork network, BlockPos consumer, String when) {
        helper.assertTrue(
                network != null
                        && network.conductorCount() == RELOAD_RUN_LENGTH
                        && network.hasEndpoint(consumer),
                "the far run's network "
                        + when
                        + " is "
                        + describe(network)
                        + ", not "
                        + RELOAD_RUN_LENGTH
                        + " conduits with the consumer at "
                        + consumer.toShortString());
    }

    private static void assertOpenNetwork(
            GameTestHelper helper, @Nullable PowerNetwork network, String when) {
        helper.assertTrue(
                network != null && network.conductorCount() == 3 && network.isOpen(),
                "the edge run's network "
                        + when
                        + " is "
                        + describe(network)
                        + ", not an open network of 3");
    }

    private static void assertEndpoint(
            GameTestHelper helper, PowerNetwork network, BlockPos pos, String what) {
        helper.assertTrue(
                network.hasEndpoint(helper.absolutePos(pos)),
                what + " at " + pos + " is not an endpoint of network " + network.id());
    }

    /**
     * Returns the network of the conductor at {@code pos}; fails when it has none, or when the
     * network has another number of conductors.
     */
    private static PowerNetwork assertNetwork(GameTestHelper helper, BlockPos pos, int conductors) {
        PowerNetwork network = networkOf(helper, pos);
        helper.assertTrue(
                network != null && network.conductorCount() == conductors,
                "the conductor at "
                        + pos
                        + " is on "
                        + describe(network)
                        + ", not on a network of "
                        + conductors);
        return network;
    }

    /** Returns the network of the conductor at the test position {@code pos}; null for none. */
    static @Nullable PowerNetwork networkOf(GameTestHelper helper, BlockPos pos) {
        return PowerNetworkManager.get(helper.getLevel()).networkOf(helper.absolutePos(pos));
    }

    private static String describe(@Nullable PowerNetwork network) {
        return network == null ? "no network" : network.toString();
    }
}
