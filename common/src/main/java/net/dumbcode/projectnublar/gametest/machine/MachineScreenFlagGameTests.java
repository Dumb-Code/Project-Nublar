package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.EDGE_OUTSIDE_BLOCKS;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assemble;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertAnimated;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertMenuOpen;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.savedAndLoaded;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.standWithEyesAt;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * GameTests of a framework machine's "screen open" flag (F1.4 Task 5), on the two-part test
 * machine, which has no door: the flag has no visible effect there. The flag is on while at least
 * one player's menu of the machine is open. It goes off when the last such menu goes, by any of the
 * game's paths to the menu's {@code removed}: a close ({@code ServerPlayer.doCloseContainer}, which
 * the close packet and a switch to a linked machine's tab call), a logout and a respawn after a
 * death (each removes the player, {@code ServerLevel.removePlayerImmediately}, which closes its
 * menu), and a walk out of reach (the player's tick closes a menu that is no longer valid). Each
 * flip sends one sync, at the machine's next tick, a loaded machine has a closed screen, and the
 * machine keeps {@code ANIMATED} while its screen is open and while its door swings shut.
 *
 * <p>The players are menu players ({@link MachineFrameworkGameTests#makeMenuPlayer}), in no level
 * and no player list; a test ticks them itself. Every test uses the herd arena template and {@code
 * minecraft:default}. {@code GameTestInit} registers the bodies, and {@code ModGameTestProvider}
 * writes their test instances.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 for the two
 * tests whose checks all run in their first tick and for {@code
 * theflagclearswhenthelastplayerleaves} (2 ticks); 80 for {@code theflagsendsonesyncperchange} (5 +
 * 5 + 20 + 5 + 10 ticks); 40 for {@code areloadedmachinehasaclosedscreen} (5 + 5 ticks) and {@code
 * aflipsendsitssyncatonce} (15 + 1 + 3 + 1 ticks).
 */
public final class MachineScreenFlagGameTests {
    /** The master cell of the test machine. */
    private static final BlockPos MASTER = new BlockPos(3, FLOOR_Y, 3);

    /** The Basic Generator that touches both test machines and so links them. */
    private static final BlockPos GENERATOR = MASTER.east();

    /** The master cell of the second test machine, the target of a tab switch. */
    private static final BlockPos SECOND_MASTER = GENERATOR.east();

    /** Ticks after a build by which the power network manager has linked the machines. */
    private static final int LINK_TICKS = 2;

    /** The ticks that a machine gets to send the syncs of its last change. */
    private static final int SETTLE_TICKS = 5;

    /** The ticks after a close at which the sync test opens the menu again, mid-swing. */
    private static final int MID_SWING_TICKS = 3;

    /** The ticks that an open screen is watched for syncs. */
    private static final int OPEN_WATCH_TICKS = 20;

    /** The ticks of a full door swing (backlog "Animation": 10 ticks, linear). */
    private static final int SWING_TICKS = 10;

    private MachineScreenFlagGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A player opens the machine's menu: the flag goes on. A second player opens it too, and the
     * first closes it: the flag stays on, because the second still has it open.
     */
    public static void anOpenMenuSetsTheFlagAndASecondPlayerKeepsIt(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MASTER);
        assertScreen(helper, machine, false, "of a new machine");
        ServerPlayer first = openedBy(helper, machine);
        assertScreen(helper, machine, true, "after the first player opened the menu");

        openedBy(helper, machine);
        first.doCloseContainer();

        assertScreen(helper, machine, true, "after the first player closed the menu");
        helper.succeed();
    }

    /**
     * A Basic Generator between two machines links them, so each shows the other as a tab. Two
     * players have the first machine's menu open. The first closes it: the flag stays on. The
     * second switches to the second machine's tab through the tab switch's handler ({@code
     * SwitchMachineTabPayload.handle}), which closes its menu and opens the second machine's. The
     * first machine's flag goes off, and the second machine's goes on. The network manager links
     * the machines at the end of the next level tick, so the players open the menu 2 ticks after
     * the build.
     */
    public static void theFlagClearsWhenTheLastPlayerLeaves(GameTestHelper helper) {
        helper.setBlock(GENERATOR, BlockInit.BASIC_GENERATOR.get());
        TestMachineBlockEntity machine = assemble(helper, MASTER);
        TestMachineBlockEntity second = assemble(helper, SECOND_MASTER);

        helper.runAfterDelay(
                LINK_TICKS,
                () -> {
                    ServerPlayer first = openedBy(helper, machine);
                    ServerPlayer last = openedBy(helper, machine);
                    first.doCloseContainer();
                    assertScreen(helper, machine, true, "while one player still has the menu open");

                    new SwitchMachineTabPayload(
                                    last.containerMenu.containerId, second.getBlockPos())
                            .handle(last);

                    assertMenuOpen(helper, last, second);
                    assertScreen(
                            helper,
                            machine,
                            false,
                            "after the last player switched to another tab");
                    assertScreen(
                            helper,
                            second,
                            true,
                            "of the machine whose tab the player switched to");
                    helper.succeed();
                });
    }

    /**
     * A flip's sync goes out at the machine's next tick, also when the look does not change, so
     * every client's door starts from the flip with no jump. A machine's menu is open and its door
     * at rest. The player closes the menu: one tick later {@code syncsSent()} has risen by 1, while
     * the master is still {@code ANIMATED} because the door swings shut. 3 ticks later the player
     * opens the menu again while the door still swings, so the look does not change: one tick later
     * the count has risen by 1 more.
     */
    public static void aFlipSendsItsSyncAtOnce(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MASTER);
        ServerPlayer player = openedBy(helper, machine);
        int[] before = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS + SWING_TICKS,
                        () -> {
                            before[0] = machine.syncsSent();
                            player.doCloseContainer();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertSyncs(helper, machine, before[0] + 1, "one tick after the close");
                            assertAnimated(helper, MASTER, true, "while the door swings shut");
                        })
                .thenExecuteAfter(
                        MID_SWING_TICKS,
                        () -> {
                            use(helper, player, MASTER, Direction.NORTH);
                            assertMenuOpen(helper, player, machine);
                        })
                .thenExecuteAfter(
                        1,
                        () ->
                                assertSyncs(
                                        helper,
                                        machine,
                                        before[0] + 2,
                                        "one tick after the open in the middle of the swing"))
                .thenSucceed();
    }

    /**
     * The menu's {@code removed} closes the flag on each path that takes a menu from a player
     * without a close: a logout (reason {@code UNLOADED_WITH_PLAYER}, as {@code PlayerList.remove}
     * removes the player), a respawn after a death (reason {@code KILLED}, as {@code
     * PlayerList.respawn} removes the dead player) and a walk 8.1 blocks away, after which the
     * player's tick finds the menu no longer valid. One player at a time has the menu open.
     */
    public static void aRemovedPlayerClosesTheFlag(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MASTER);

        ServerPlayer leaving = openedBy(helper, machine);
        assertScreen(helper, machine, true, "before the logout");
        helper.getLevel()
                .removePlayerImmediately(leaving, Entity.RemovalReason.UNLOADED_WITH_PLAYER);
        assertScreen(helper, machine, false, "after the player logged out");

        ServerPlayer dead = openedBy(helper, machine);
        assertScreen(helper, machine, true, "before the death");
        helper.getLevel().removePlayerImmediately(dead, Entity.RemovalReason.KILLED);
        assertScreen(helper, machine, false, "after the dead player respawned");

        ServerPlayer walker = openedBy(helper, machine);
        assertScreen(helper, machine, true, "before the walk");
        standWithEyesAt(helper, walker, MASTER, MASTER, EDGE_OUTSIDE_BLOCKS);
        walker.tick();
        assertScreen(helper, machine, false, "after the player walked out of reach");
        helper.succeed();
    }

    /**
     * Each flip of the flag sends one sync, and nothing goes out while it stays the same. An idle
     * machine with a full buffer has settled. A player opens its menu: within 5 ticks {@code
     * syncsSent()} rises by 1 (the flag and the {@code ANIMATED} change in one block update). In
     * the 20 ticks after that it does not rise. The player closes the menu: within 5 ticks it rises
     * by 1 more, while the door still swings and {@code ANIMATED} stays true. 10 ticks later the
     * swing has ended: {@code ANIMATED} is false, and the block update of that change is the one
     * more sync.
     */
    public static void theFlagSendsOneSyncPerChange(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MASTER);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        ServerPlayer player = makeMenuPlayer(helper, MASTER);
        int[] before = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertAnimated(helper, MASTER, false, "of an idle machine");
                            before[0] = machine.syncsSent();
                            use(helper, player, MASTER, Direction.NORTH);
                            assertMenuOpen(helper, player, machine);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertSyncs(helper, machine, before[0] + 1, "after the screen opened");
                            assertAnimated(helper, MASTER, true, "with the screen open");
                        })
                .thenExecuteAfter(
                        OPEN_WATCH_TICKS,
                        () -> {
                            assertSyncs(
                                    helper,
                                    machine,
                                    before[0] + 1,
                                    OPEN_WATCH_TICKS + " ticks later with the screen open");
                            player.doCloseContainer();
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertSyncs(helper, machine, before[0] + 2, "after the screen closed");
                            assertAnimated(helper, MASTER, true, "while the door swings shut");
                        })
                .thenExecuteAfter(
                        SWING_TICKS,
                        () -> {
                            assertAnimated(helper, MASTER, false, "after the door swing");
                            assertSyncs(helper, machine, before[0] + 3, "after the door swing");
                        })
                .thenSucceed();
    }

    /**
     * The flag is sync data, not save data. A machine whose menu is open is {@code ANIMATED} after
     * 5 ticks. It is saved and loaded again: the loaded machine has a closed screen with its door
     * shut. Once it stands in the level, the master's {@code ANIMATED} goes false within 5 ticks,
     * so the block model draws it.
     */
    public static void aReloadedMachineHasAClosedScreen(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MASTER);
        openedBy(helper, machine);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertAnimated(helper, MASTER, true, "with the screen open");
                            TestMachineBlockEntity loaded = savedAndLoaded(helper, machine);
                            assertScreen(helper, loaded, false, "of the loaded machine");
                            helper.assertValueEqual(
                                    loaded.doorAngleAtFlip(),
                                    DoorSwing.CLOSED_ANGLE,
                                    "door angle at the last flip of the loaded machine");
                            helper.getLevel().setBlockEntity(loaded);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> assertAnimated(helper, MASTER, false, "of the loaded machine"))
                .thenSucceed();
    }

    /**
     * Makes a menu player beside the machine at {@link #MASTER} that opens its menu with an
     * empty-hand use.
     */
    private static ServerPlayer openedBy(GameTestHelper helper, TestMachineBlockEntity machine) {
        ServerPlayer player = makeMenuPlayer(helper, MASTER);
        use(helper, player, MASTER, Direction.NORTH);
        assertMenuOpen(helper, player, machine);
        return player;
    }

    private static void assertScreen(
            GameTestHelper helper, MachineBlockEntity machine, boolean open, String when) {
        helper.assertValueEqual(machine.screenOpen(), open, "screen open flag " + when);
    }

    private static void assertSyncs(
            GameTestHelper helper, MachineBlockEntity machine, int expected, String when) {
        helper.assertValueEqual(machine.syncsSent(), expected, "syncs sent " + when);
    }
}
