package net.dumbcode.projectnublar.gametest.power;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the machine tabs in normal play (F1.11, playtest note B16): the loader entry points
 * set the power networks as the machines' lookup ({@code MachineNetworks.setLookup}), so the
 * machines on one conduit or generator network show each other as tabs, in chain order, and a
 * machine on no network shows none. The 8-block reach and the grey "Too far" tab are F1.10 code
 * ({@link MachineMenu#TAB_REACH_BLOCKS}); these tests only check that they hold for networked
 * machines. Every test uses the herd arena template and the default environment, so it runs with
 * the real lookup. {@link PowerTestInit} registers the bodies, and {@code ModGameTestProvider}
 * writes their test instances.
 *
 * <p>The players are menu players ({@link MachineFrameworkGameTests#makeMenuPlayer}): they keep the
 * packets that the server sends them, and they tick only when a test calls their {@code tick()},
 * which runs the open menu's tab check. The manager handles a change at the end of the next level
 * tick, so a test opens a menu {@value #JOIN_TICKS} ticks after it builds the machines.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 for the tests
 * whose checks end at tick {@value #JOIN_TICKS} or twice that; 40 for {@code
 * acutconduitunlinksthemachines} ({@value #JOIN_TICKS} ticks, then one tab check of {@link
 * MachineMenu#TAB_CHECK_TICKS} ticks and one more tick); 200 for {@code
 * alistfoundwhileamachinechunkisawayisnotkept} (a far chunk loads, goes away and loads again, a few
 * ticks each, as in the grid memory tests).
 */
public final class PowerNetworkTabsGameTests {
    /** The arena floor is template y=0; blocks stand at y=1. */
    private static final int FLOOR_Y = 1;

    /** Ticks after a change by which the manager has handled it. */
    private static final int JOIN_TICKS = 2;

    /** The length of the conduit run under the machines of most tests. */
    private static final int RUN_LENGTH = 6;

    /**
     * The distance from the player's eyes to the far machine of {@code
     * alinkedmachinebeyondeightblocksisoutofreach}: beyond the tab reach of 8 blocks, and at the
     * edge of the 12-block range of the status panel ({@code status_display.range}), so the far
     * machine shows its panel and has a grey tab.
     */
    private static final double FAR_TAB_BLOCKS = 12.0;

    /**
     * The region of {@code alistfoundwhileamachinechunkisawayisnotkept} ({@link
     * GridMemoryFixtures#regionChunk}); the grid memory tests use regions 0 to 7.
     */
    private static final int AWAY_REGION = 8;

    private PowerNetworkTabsGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Test Machines A and B stand on one conduit run, C on a second run. A player opens A: the tabs
     * are A and B, both in reach, and two asks with no change between get the network's kept list.
     * A {@code SwitchMachineTabPayload} to B opens B's menu at once, with no close packet to the
     * client. A payload to C, which is in reach but on the other network, leaves B's menu open.
     */
    public static void tabsFollowTheConduitNetwork(GameTestHelper helper) {
        BlockPos run = new BlockPos(2, FLOOR_Y, 2);
        PowerNetworkGameTests.placeRun(helper, run, RUN_LENGTH);
        TestMachineBlockEntity machineA = placeMachine(helper, run.east().south());
        TestMachineBlockEntity machineB = placeMachine(helper, run.east(4).south());
        BlockPos secondRun = run.south(6);
        PowerNetworkGameTests.placeRun(helper, secondRun, RUN_LENGTH);
        TestMachineBlockEntity machineC = placeMachine(helper, secondRun.east().south());
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, run.east().south());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            MachineMenu menuA = open(helper, player, machineA);
                            assertTabs(helper, menuA, List.of(machineA, machineB), true, true);
                            assertKeptList(helper, machineA);
                            int closesBefore = closePackets(player);

                            switchTab(player, menuA, machineB);
                            MachineMenu menuB = assertMenuOf(helper, player, machineB);
                            helper.assertValueEqual(
                                    closePackets(player),
                                    closesBefore,
                                    "close packets sent by the switch to B");
                            switchTab(player, menuB, machineC);
                            helper.assertTrue(
                                    player.containerMenu == menuB,
                                    "a payload to C on the other network changed the menu");
                        })
                .thenSucceed();
    }

    /**
     * A Basic Generator with no conduit stands between Test Machines A and B and touches both. A
     * player opens A: the tabs are A and B, both in reach.
     */
    public static void aGeneratorAloneLinksTheMachinesThatTouchIt(GameTestHelper helper) {
        BlockPos generator = new BlockPos(4, FLOOR_Y, 3);
        helper.setBlock(generator, BlockInit.BASIC_GENERATOR.get());
        TestMachineBlockEntity machineA = placeMachine(helper, generator.west());
        TestMachineBlockEntity machineB = placeMachine(helper, generator.east());
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, generator.west());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                assertTabs(
                                        helper,
                                        open(helper, player, machineA),
                                        List.of(machineA, machineB),
                                        true,
                                        true))
                .thenSucceed();
    }

    /**
     * Test Machines A and B stand on one conduit run, and a player has A's menu open with the tabs
     * A and B. A conduit between them is removed: at the menu's next tab check the only tab is A,
     * and a payload to B leaves A's menu open.
     */
    public static void aCutConduitUnlinksTheMachines(GameTestHelper helper) {
        BlockPos run = new BlockPos(2, FLOOR_Y, 2);
        PowerNetworkGameTests.placeRun(helper, run, RUN_LENGTH);
        TestMachineBlockEntity machineA = placeMachine(helper, run.east().south());
        TestMachineBlockEntity machineB = placeMachine(helper, run.east(4).south());
        BlockPos cut = run.east(3);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, run.east().south());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            MachineMenu menuA = open(helper, player, machineA);
                            assertTabs(helper, menuA, List.of(machineA, machineB), true, true);
                            helper.setBlock(cut, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        MachineMenu.TAB_CHECK_TICKS + 1,
                        () -> {
                            player.tick();
                            MachineMenu menuA = assertMenuOf(helper, player, machineA);
                            assertTabs(helper, menuA, List.of(machineA), true);
                            switchTab(player, menuA, machineB);
                            helper.assertTrue(
                                    player.containerMenu == menuA,
                                    "a payload to the unlinked B changed the menu");
                        })
                .thenSucceed();
    }

    /**
     * Test Machines A and B stand on one conduit run, 11 blocks apart. The player stands south of A
     * with its eyes 12 blocks from the centre of B's master cell and opens A: A's tab is in reach,
     * B's tab is not ("Too far"), and a payload to B leaves A's menu open.
     */
    public static void aLinkedMachineBeyondEightBlocksIsOutOfReach(GameTestHelper helper) {
        BlockPos run = new BlockPos(1, FLOOR_Y, 2);
        PowerNetworkGameTests.placeRun(helper, run, 14);
        BlockPos posA = run.east().south();
        BlockPos posB = posA.east(11);
        TestMachineBlockEntity machineA = placeMachine(helper, posA);
        TestMachineBlockEntity machineB = placeMachine(helper, posB);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, posA);
        MachineFrameworkGameTests.standWithEyesAt(helper, player, posA, posB, FAR_TAB_BLOCKS);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            MachineMenu menuA = open(helper, player, machineA);
                            assertTabs(helper, menuA, List.of(machineA, machineB), true, false);
                            switchTab(player, menuA, machineB);
                            helper.assertTrue(
                                    player.containerMenu == menuA,
                                    "a payload to the far B changed the menu");
                        })
                .thenSucceed();
    }

    /**
     * A Test Machine that touches no conduit and no generator is on no network: the manager finds
     * no linked machine, and its open menu has no tab.
     */
    public static void aMachineOnNoNetworkHasNoTabs(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = placeMachine(helper, master);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, master);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertLinked(helper, machine, List.of());
                            MachineMenu menu = open(helper, player, machine);
                            helper.assertValueEqual(
                                    menu.tabs(), List.of(), "the tabs of the lone machine's menu");
                        })
                .thenSucceed();
    }

    /**
     * Test Machine M touches two networks: a run at its lower cell, which A also touches, and a run
     * at its upper cell, which D also touches. M's linked machines are those of both networks, in
     * chain order: A, M, D. A's are A and M; D's are M and D.
     */
    public static void aMachineOnTwoNetworksLinksTheMachinesOfBoth(GameTestHelper helper) {
        BlockPos lowerRun = new BlockPos(2, FLOOR_Y, 2);
        PowerNetworkGameTests.placeRun(helper, lowerRun, RUN_LENGTH);
        TestMachineBlockEntity machineA = placeMachine(helper, lowerRun.east().south());
        BlockPos posM = lowerRun.east(4).south();
        TestMachineBlockEntity machineM = placeMachine(helper, posM);
        BlockPos upperRun = posM.above().south();
        PowerNetworkGameTests.placeRun(helper, upperRun, 4);
        TestMachineBlockEntity machineD = placeMachine(helper, upperRun.east(3).below().south());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertLinked(helper, machineM, List.of(machineA, machineM, machineD));
                            assertLinked(helper, machineA, List.of(machineA, machineM));
                            assertLinked(helper, machineD, List.of(machineM, machineD));
                        })
                .thenSucceed();
    }

    /**
     * The kept list follows the network's members. Test Machines A and B stand on a conduit run,
     * and C stands south of the cell past the run's east end, touching nothing. The machines linked
     * to A are A and B, and the network keeps that list. A conduit placed at that cell touches the
     * run and C: the run's network adopts it, stays the same object and raises its membership
     * version, and the next ask gives A, B and C.
     */
    public static void aMachineThatJoinsTheNetworkShowsAtTheNextAsk(GameTestHelper helper) {
        BlockPos run = new BlockPos(2, FLOOR_Y, 2);
        PowerNetworkGameTests.placeRun(helper, run, RUN_LENGTH);
        TestMachineBlockEntity machineA = placeMachine(helper, run.east().south());
        TestMachineBlockEntity machineB = placeMachine(helper, run.east(4).south());
        BlockPos joining = run.east(RUN_LENGTH);
        TestMachineBlockEntity machineC = placeMachine(helper, joining.south());
        PowerNetwork[] before = new PowerNetwork[1];
        int[] versionBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertLinked(helper, machineA, List.of(machineA, machineB));
                            assertKeptList(helper, machineA);
                            before[0] = PowerFlowFixtures.networkAt(helper, run);
                            versionBefore[0] = before[0].membershipVersion();
                            helper.setBlock(joining, BlockInit.POWER_CONDUIT.get());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork after = PowerFlowFixtures.networkAt(helper, run);
                            helper.assertTrue(
                                    after == before[0]
                                            && after.membershipVersion() > versionBefore[0],
                                    "the run's network after the join is "
                                            + after
                                            + ", not "
                                            + before[0]
                                            + " with a version above "
                                            + versionBefore[0]);
                            assertLinked(helper, machineA, List.of(machineA, machineB, machineC));
                        })
                .thenSucceed();
    }

    /**
     * A list found while a linked machine's chunk is away is not kept. A conduit run goes from a
     * force-loaded home chunk east into an away chunk ({@link GridMemoryFixtures.SplitRun}), with a
     * Test Machine south of its first conduit (home) and one south of its last conduit (far, in the
     * away chunk). The test lets the away chunk go: the network stays the same object, and the
     * first ask for the home machine's links gives the home machine only. When the away chunk is
     * loaded again and the network is still the same object with the same membership version, the
     * next ask gives both machines.
     */
    public static void aListFoundWhileAMachineChunkIsAwayIsNotKept(GameTestHelper helper) {
        SplitRun run =
                SplitRun.forceLoad(helper, AWAY_REGION, GridMemoryFixtures.UNLOADED_CHUNKS_APART);
        TestMachineBlockEntity[] machines = new TestMachineBlockEntity[2];
        PowerNetwork[] network = new PowerNetwork[1];
        int[] version = new int[1];

        helper.startSequence()
                .thenWaitUntil(GridMemoryFixtures.chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> {
                    run.placeRun();
                    machines[0] = run.placeMachine(0);
                    machines[1] = run.placeMachine(run.runLength() - 1);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            network[0] = run.assertNetwork();
                            version[0] = network[0].membershipVersion();
                            helper.assertTrue(
                                    network[0].hasEndpoint(machines[1].getBlockPos()),
                                    "the far machine is not an endpoint of " + network[0]);
                            run.setAwayForced(false);
                        })
                .thenWaitUntil(GridMemoryFixtures.chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> {
                    assertSameNetwork(helper, run, network[0], version[0], "while away");
                    assertLinked(helper, machines[0], List.of(machines[0]));
                    run.setAwayForced(true);
                })
                .thenWaitUntil(GridMemoryFixtures.chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> {
                    assertSameNetwork(helper, run, network[0], version[0], "after it");
                    assertLinked(helper, machines[0], List.of(machines[0], machines[1]));
                    run.clearMachine(run.runLength() - 1, machines[1]);
                    run.clear(0, machines[0]);
                })
                .thenSucceed();
    }

    /**
     * Fails unless the run's first conduit is still on {@code expected}, with the membership
     * version {@code version}: no pass has built the network again or joined anything to it.
     */
    private static void assertSameNetwork(
            GameTestHelper helper, SplitRun run, PowerNetwork expected, int version, String when) {
        PowerNetwork now = run.network();
        helper.assertTrue(
                now == expected && expected.membershipVersion() == version,
                "the run's network "
                        + when
                        + " is "
                        + now
                        + ", not "
                        + expected
                        + " with the membership version "
                        + version);
    }

    private static TestMachineBlockEntity placeMachine(GameTestHelper helper, BlockPos master) {
        return PowerNetworkGameTests.placeAssembledTestMachine(helper, master);
    }

    /** Opens the machine's menu with an empty-hand use on its master cell, as a click does. */
    private static MachineMenu open(
            GameTestHelper helper, ServerPlayer player, TestMachineBlockEntity machine) {
        BlockPos pos = machine.getBlockPos();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        helper.getLevel().getBlockState(pos).useWithoutItem(helper.getLevel(), player, hit);
        return assertMenuOf(helper, player, machine);
    }

    /** Fails unless the player's open menu is the menu of {@code machine}; returns it. */
    private static MachineMenu assertMenuOf(
            GameTestHelper helper, ServerPlayer player, TestMachineBlockEntity machine) {
        if (!(player.containerMenu instanceof MachineMenu menu) || menu.machine() != machine) {
            throw helper.assertionException(
                    Component.literal(
                            "the player's open menu is "
                                    + player.containerMenu
                                    + ", not the menu of the machine at "
                                    + machine.getBlockPos()));
        }
        return menu;
    }

    /** Checks the menu's tabs: one per machine, in this order, with the given reach. */
    private static void assertTabs(
            GameTestHelper helper,
            MachineMenu menu,
            List<TestMachineBlockEntity> machines,
            boolean... inReach) {
        List<MachineTabsPayload.Tab> expected = new ArrayList<>(machines.size());
        for (int i = 0; i < machines.size(); i++) {
            expected.add(
                    new MachineTabsPayload.Tab(
                            machines.get(i).getBlockPos(), TestMachine.NAME, inReach[i]));
        }
        helper.assertValueEqual(menu.tabs(), expected, "the tabs of the open menu");
    }

    /** Checks the manager's linked machines of {@code machine}: these masters, in this order. */
    private static void assertLinked(
            GameTestHelper helper,
            TestMachineBlockEntity machine,
            List<TestMachineBlockEntity> expected) {
        List<BlockPos> masters = new ArrayList<>(expected.size());
        for (TestMachineBlockEntity linked : expected) {
            masters.add(linked.getBlockPos());
        }
        ServerLevel level = helper.getLevel();
        helper.assertValueEqual(
                PowerNetworkManager.get(level).machinesLinkedTo(level, machine.getBlockPos()),
                masters,
                "the machines linked to the master at " + machine.getBlockPos().toShortString());
    }

    /**
     * Fails unless two asks for the machines linked to {@code machine}, with no change between,
     * give the same list object: the network kept the list of the first ask.
     */
    private static void assertKeptList(GameTestHelper helper, TestMachineBlockEntity machine) {
        ServerLevel level = helper.getLevel();
        PowerNetworkManager manager = PowerNetworkManager.get(level);
        List<BlockPos> first = manager.machinesLinkedTo(level, machine.getBlockPos());
        List<BlockPos> second = manager.machinesLinkedTo(level, machine.getBlockPos());
        helper.assertTrue(
                first == second, "the network found its machines again with no change between");
    }

    private static void switchTab(
            ServerPlayer player, MachineMenu menu, TestMachineBlockEntity target) {
        new SwitchMachineTabPayload(menu.containerId, target.getBlockPos()).handle(player);
    }

    /** Counts the close packets that a menu player got. */
    private static int closePackets(ServerPlayer player) {
        int count = 0;
        MachineFrameworkGameTests.RecordingPacketListener connection =
                (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        for (Packet<?> packet : connection.sent()) {
            if (packet instanceof ClientboundContainerClosePacket) {
                count++;
            }
        }
        return count;
    }
}
