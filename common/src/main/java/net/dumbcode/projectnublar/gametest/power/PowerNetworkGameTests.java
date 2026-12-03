package net.dumbcode.projectnublar.gametest.power;

import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the power networks (F1.11): how conduits, generators, machine cells and the GameTest
 * consumer join, leave and split networks, that idle conduits cost no tick, and that a network
 * never loads a chunk. No energy moves in these tests. Every test uses the herd arena template.
 * {@link PowerTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test
 * instances. Run one test with {@code /test run projectnublar:<name>}, where the name is the method
 * name in lower case.
 *
 * <p>The manager handles what changed in a tick at the end of the next level tick: the game ticks
 * the levels before the GameTests in each server tick. So a test checks a change one or two ticks
 * after it makes it.
 *
 * <p>{@code twentyconduitsinonetickmakeonerebuild} and {@code sixtyidleconduitsrunnotick} count the
 * rebuild passes of the level's one manager, which every test of a batch shares. Each runs in an
 * empty environment of its own, so its batch holds no other test. The others share {@code
 * minecraft:default}.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 for the tests
 * whose checks end within 5 ticks; 140 for {@code sixtyidleconduitsrunnotick} (2 + 100 ticks); 100
 * for {@code abrokenmemberleavesitsnetwork} (2 ticks, then up to one heartbeat of 60 ticks and one
 * more tick); 300 for {@code anetworkneverloadsachunk} (the far chunks load in a few ticks, then 2
 * + 61 ticks).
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
     * Twenty conduits placed in one tick make one network of twenty in one rebuild pass: {@code
     * rebuildPasses()} rises by exactly 1. It runs in an environment of its own.
     */
    public static void twentyConduitsInOneTickMakeOneRebuild(GameTestHelper helper) {
        BlockPos start = new BlockPos(2, FLOOR_Y, 2);
        PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
        int passesBefore = manager.rebuildPasses();
        placeRun(helper, start, IDLE_ROW_LENGTH);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS + 1,
                        () -> {
                            assertNetwork(helper, start, IDLE_ROW_LENGTH);
                            helper.assertValueEqual(
                                    manager.rebuildPasses(),
                                    passesBefore + 1,
                                    "rebuild passes after twenty conduits placed in one tick, from "
                                            + passesBefore);
                        })
                .thenSucceed();
    }

    /**
     * Sixty conduits that change nothing cost the manager nothing: the conduit's block entity type
     * has no ticker, and over 100 ticks neither {@code sumsComputed()} nor {@code rebuildPasses()}
     * rises. It runs in an environment of its own.
     */
    public static void sixtyIdleConduitsRunNoTick(GameTestHelper helper) {
        BlockPos start = new BlockPos(2, FLOOR_Y, 2);
        for (int row = 0; row < IDLE_ROWS; row++) {
            placeRun(helper, start.south(row), IDLE_ROW_LENGTH);
        }
        PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
        int[] passesBefore = new int[1];
        long[] sumsBefore = new long[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertNetwork(helper, start, IDLE_ROWS * IDLE_ROW_LENGTH);
                            helper.assertTrue(
                                    helper.getBlockState(start)
                                                    .getTicker(
                                                            helper.getLevel(),
                                                            BlockInit.POWER_CONDUIT_BLOCK_ENTITY
                                                                    .get())
                                            == null,
                                    "the conduit's block entity type has a ticker");
                            passesBefore[0] = manager.rebuildPasses();
                            sumsBefore[0] = manager.sumsComputed();
                        })
                .thenExecuteFor(
                        IDLE_WATCH_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    manager.rebuildPasses(),
                                    passesBefore[0],
                                    "rebuild passes while sixty conduits stay idle");
                            helper.assertValueEqual(
                                    manager.sumsComputed(),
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
        helper.setBlock(generator, BlockInit.COAL_GENERATOR.get());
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
     * The run is placed with no neighbour update, so no block read loads a chunk. That chunk stays
     * unloaded after the manager's pass and after the network's next heartbeat, and the network is
     * open. The test removes the run and the force at the end.
     */
    public static void aNetworkNeverLoadsAChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(0, FLOOR_Y, 0));
        int forcedX = SectionPos.blockToSectionCoord(origin.getX() + FAR_BLOCKS);
        int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
        int runChunkX = forcedX + LOADED_RING;
        int awayChunkX = runChunkX + 1;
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
                    assertNotLoaded(helper, level, awayChunkX, chunkZ, east, "before the run");
                    placeEdgeRun(level, east);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertOpenNetwork(
                                    helper, manager.networkOf(east), "after the manager's pass");
                            assertNotLoaded(
                                    helper, level, awayChunkX, chunkZ, east, "after the pass");
                        })
                .thenExecuteAfter(
                        PowerNetworkManager.HEARTBEAT_TICKS + 1,
                        () -> {
                            assertOpenNetwork(helper, manager.networkOf(east), "after a heartbeat");
                            assertNotLoaded(
                                    helper, level, awayChunkX, chunkZ, east, "after a heartbeat");
                            removeEdgeRun(level, east);
                            level.setChunkForced(forcedX, chunkZ, false);
                        })
                .thenSucceed();
    }

    /** Places a run of {@code length} conduits from {@code start} toward the east. */
    private static void placeRun(GameTestHelper helper, BlockPos start, int length) {
        for (int i = 0; i < length; i++) {
            helper.setBlock(start.east(i), BlockInit.POWER_CONDUIT.get());
        }
    }

    /**
     * Places a finished Test Machine with its master at {@code master} (and its upper cell above)
     * with the creative Assembled item, used on the floor's top face.
     */
    private static void placeAssembledTestMachine(GameTestHelper helper, BlockPos master) {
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
        helper.getBlockEntity(master, TestMachineBlockEntity.class);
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

    /** Removes the three conduits of {@link #placeEdgeRun} and updates no neighbour. */
    private static void removeEdgeRun(ServerLevel level, BlockPos east) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int i = 0; i < 3; i++) {
            level.setBlock(east.west(i), air, NO_NEIGHBOUR_FLAGS);
        }
    }

    private static void assertNotLoaded(
            GameTestHelper helper,
            ServerLevel level,
            int chunkX,
            int chunkZ,
            BlockPos east,
            String when) {
        helper.assertTrue(
                level.getChunkSource().getChunkNow(chunkX, chunkZ) == null
                        && !level.isLoaded(east.east()),
                "the chunk " + chunkX + ", " + chunkZ + " east of the run is loaded " + when);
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

    private static @Nullable PowerNetwork networkOf(GameTestHelper helper, BlockPos pos) {
        return PowerNetworkManager.get(helper.getLevel()).networkOf(helper.absolutePos(pos));
    }

    private static String describe(@Nullable PowerNetwork network) {
        return network == null ? "no network" : network.toString();
    }
}
