package net.dumbcode.projectnublar.gametest.machine;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * GameTests of the Sequencer's door (F1.4 Task 5): it opens in 10 ticks from the synced values, a
 * close in the middle of the swing starts from the current angle, and the Sequencer is {@code
 * ANIMATED} while its screen is open and its door swings, and not when idle with the screen closed.
 * A client draws the door from the machine's synced screen flag, the game time of its last flip and
 * the door angle then; the tests load the update tag into a copy of the block entity, as a client
 * loads a block entity packet, and read the angle of {@link DoorSwing} from the copy.
 *
 * <p>The players are menu players ({@link MachineFrameworkGameTests#makeMenuPlayer}). Every test
 * uses the herd arena template and {@code minecraft:default}. {@code GameTestInit} registers the
 * bodies, and {@code ModGameTestProvider} writes their test instances. The class lives beside
 * {@code SequencerGameTests}, so it names no package that this package does not already depend on
 * ({@code ArchitectureTest}).
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 40 for {@code
 * thedoorisopententicksafteraplayeropensthescreen} (10 ticks), 20 for {@code
 * acloseinthemiddlestartsfromthecurrentangle} (4 ticks) and 80 for {@code
 * anopensequencerisanimatedandanidleclosedoneisnot} (power-up + 5 + 5 + 20 + 5 + 10 ticks), and 20
 * for {@code thedoorplaysitsownopenandcloseevents} (no tick).
 */
public final class SequencerDoorGameTests {
    /** The master cell of the Sequencer. */
    private static final BlockPos MASTER = new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The ticks of a full door swing (backlog "Animation": the door opens in 10 ticks). */
    private static final int DOOR_SWING_TICKS = 10;

    /**
     * The door angle 5 ticks into the swing open: the door eases out, 90 (1 - (1 - 0.5)^2) degrees.
     */
    private static final float HALF_TIME_ANGLE = 67.5F;

    /** The door angle 9 ticks into the swing open: 90 (1 - (1 - 0.9)^2) degrees. */
    private static final float NINE_TICKS_ANGLE = 89.1F;

    /** The ticks after the open at which the mid-swing test closes the screen. */
    private static final int CLOSE_AFTER_TICKS = 4;

    /** The ticks that a Sequencer gets to send the look change of its last flip. */
    private static final int LOOK_SETTLE_TICKS = 5;

    /** The ticks that the look test keeps the screen open with the door at rest. */
    private static final int OPEN_WATCH_TICKS = 20;

    /** The largest difference, in degrees, at which two door angles count as the same. */
    private static final float ANGLE_TOLERANCE = 1.0E-3F;

    private SequencerDoorGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * The door opens in 10 ticks (backlog "Animation"). A player opens a Sequencer's screen. A copy
     * of the Sequencer that loads its update tag, as a client does, has the open flag and the game
     * time of the flip, and the pure angle of {@link DoorSwing} from its synced values is 0 at the
     * flip, 67.5 five ticks later (the door eases out) and 90 ten ticks later. Every client
     * computes the angle from these values and the game time alone, so two clients show the same
     * angle at the same tick. 10 ticks after the open, a new copy gives 90 at the game time then,
     * and 89.1 one tick before the end of the swing.
     */
    public static void theDoorIsOpenTenTicksAfterAPlayerOpensTheScreen(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        openScreen(helper, sequencer);
        long flip = helper.getLevel().getGameTime();
        SequencerBlockEntity client = syncedCopy(helper, sequencer);
        helper.assertTrue(
                client.screenOpen() && client.screenFlipGameTime() == flip,
                "the synced copy has the open flag "
                        + client.screenOpen()
                        + " and the flip time "
                        + client.screenFlipGameTime()
                        + ", not true and "
                        + flip);
        assertDoorAngle(helper, client, flip, DoorSwing.CLOSED_ANGLE, "at the flip");
        assertDoorAngle(helper, client, flip + DOOR_SWING_TICKS / 2, HALF_TIME_ANGLE, "after 5");
        assertDoorAngle(helper, client, flip + DOOR_SWING_TICKS, DoorSwing.OPEN_ANGLE, "after 10");

        helper.runAfterDelay(
                DOOR_SWING_TICKS,
                () -> {
                    SequencerBlockEntity later = syncedCopy(helper, sequencer);
                    long now = helper.getLevel().getGameTime();
                    assertDoorAngle(helper, later, now, DoorSwing.OPEN_ANGLE, "10 ticks later");
                    assertDoorAngle(
                            helper,
                            later,
                            flip + DOOR_SWING_TICKS - 1,
                            NINE_TICKS_ANGLE,
                            "one tick before the end of the swing");
                    helper.succeed();
                });
    }

    /**
     * A close in the middle of the swing starts from the current angle, with no jump. A player
     * opens a Sequencer's screen and closes it 4 ticks later, while the door is part open (57.6
     * degrees). The synced copy after the close has the closed flag, the game time of the close and
     * the angle of the copy before the close at that time as its angle at the flip. Its pure angle
     * at the close is that same angle, it swings back along the opening curve (one tick after the
     * close it is where the opening door was one tick before it), and the door is shut as many
     * ticks after the close as it was open.
     */
    public static void aCloseInTheMiddleStartsFromTheCurrentAngle(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer player = openScreen(helper, sequencer);

        helper.runAfterDelay(
                CLOSE_AFTER_TICKS,
                () -> {
                    SequencerBlockEntity opening = syncedCopy(helper, sequencer);
                    long close = helper.getLevel().getGameTime();
                    float before = doorAngle(opening, close);
                    helper.assertTrue(
                            before > DoorSwing.CLOSED_ANGLE && before < DoorSwing.OPEN_ANGLE,
                            "the door is at " + before + " degrees at the close, not part open");
                    player.doCloseContainer();

                    SequencerBlockEntity closing = syncedCopy(helper, sequencer);
                    helper.assertTrue(
                            !closing.screenOpen() && closing.screenFlipGameTime() == close,
                            "the synced copy after the close has the open flag "
                                    + closing.screenOpen()
                                    + " and the flip time "
                                    + closing.screenFlipGameTime()
                                    + ", not false and "
                                    + close);
                    helper.assertTrue(
                            Math.abs(closing.doorAngleAtFlip() - before) < ANGLE_TOLERANCE,
                            "the door angle at the close is "
                                    + closing.doorAngleAtFlip()
                                    + ", not "
                                    + before);
                    assertDoorAngle(helper, closing, close, before, "at the close (no jump)");
                    assertDoorAngle(
                            helper,
                            closing,
                            close + 1,
                            doorAngle(opening, close - 1),
                            "one tick after the close");
                    long openTicks = close - opening.screenFlipGameTime();
                    assertDoorAngle(
                            helper,
                            closing,
                            close + openTicks,
                            DoorSwing.CLOSED_ANGLE,
                            "as many ticks after the close as the door was open");
                    helper.succeed();
                });
    }

    /**
     * Waits for the newly placed Sequencer to finish its power-up before checking that the block
     * model draws it with the screen closed (decision 11). Opening the screen sets {@code ANIMATED}
     * within 5 ticks. It stays set after 20 more ticks with the door open and for the first 5 ticks
     * after closing the screen. Ten ticks later the swing has ended and the block model draws it
     * again.
     */
    public static void anOpenSequencerIsAnimatedAndAnIdleClosedOneIsNot(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer[] player = new ServerPlayer[1];

        helper.startSequence()
                .thenExecuteAfter(
                        ScreenTimes.POWER_UP + LOOK_SETTLE_TICKS,
                        () -> {
                            MachineFrameworkGameTests.assertAnimated(
                                    helper, MASTER, false, "of an idle closed Sequencer");
                            player[0] = openScreen(helper, sequencer);
                        })
                .thenExecuteAfter(
                        LOOK_SETTLE_TICKS,
                        () ->
                                MachineFrameworkGameTests.assertAnimated(
                                        helper, MASTER, true, "with the screen open"))
                .thenExecuteAfter(
                        OPEN_WATCH_TICKS,
                        () -> {
                            MachineFrameworkGameTests.assertAnimated(
                                    helper, MASTER, true, "with the door open at rest");
                            player[0].doCloseContainer();
                        })
                .thenExecuteAfter(
                        LOOK_SETTLE_TICKS,
                        () ->
                                MachineFrameworkGameTests.assertAnimated(
                                        helper, MASTER, true, "while the door swings shut"))
                .thenExecuteAfter(
                        DOOR_SWING_TICKS,
                        () ->
                                MachineFrameworkGameTests.assertAnimated(
                                        helper, MASTER, false, "after the door swing"))
                .thenSucceed();
    }

    /**
     * The door plays its own event at each flip of the screen flag (F1.4 Task 10): the first player
     * who opens the screen plays the door-open sound once, a second player plays nothing, the first
     * player's close plays nothing while the second still has the screen open, and the last close
     * plays the door-close sound once. No work sound plays.
     */
    public static void theDoorPlaysItsOwnOpenAndCloseEvents(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer first = openScreen(helper, sequencer);
        assertDoorSounds(helper, sequencer, 1, 0, "after the first open");
        ServerPlayer second = openScreen(helper, sequencer);
        assertDoorSounds(helper, sequencer, 1, 0, "after the second open");
        first.doCloseContainer();
        assertDoorSounds(helper, sequencer, 1, 0, "after the first close");
        second.doCloseContainer();
        assertDoorSounds(helper, sequencer, 1, 1, "after the last close");
        helper.assertValueEqual(
                sequencer.soundsPlayed(SequencerMachine.START_SOUND)
                        + sequencer.soundsPlayed(SequencerMachine.FINISHED_SOUND)
                        + sequencer.soundsPlayed(SequencerMachine.POWER_DOWN_SOUND),
                0,
                "work sounds of an idle Sequencer");
        helper.succeed();
    }

    private static void assertDoorSounds(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int opens,
            int closes,
            String when) {
        helper.assertValueEqual(
                sequencer.soundsPlayed(SequencerMachine.DOOR_OPEN_SOUND),
                opens,
                "door-open sounds " + when);
        helper.assertValueEqual(
                sequencer.soundsPlayed(SequencerMachine.DOOR_CLOSE_SOUND),
                closes,
                "door-close sounds " + when);
    }

    /**
     * Opens the screen of the Sequencer at {@link #MASTER} for a new menu player beside it, with an
     * empty-hand use.
     */
    private static ServerPlayer openScreen(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        MachineFrameworkGameTests.use(helper, player, MASTER, Direction.NORTH);
        helper.assertTrue(
                player.containerMenu instanceof SequencerMenu menu && menu.machine() == sequencer,
                "the player's open menu is " + player.containerMenu + ", not the Sequencer's");
        return player;
    }

    /**
     * Returns a new Sequencer block entity, in no level, that loaded the update tag of {@code
     * sequencer}, as a client loads a block entity packet.
     */
    private static SequencerBlockEntity syncedCopy(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        CompoundTag tag = sequencer.getUpdateTag(helper.getLevel().registryAccess());
        SequencerBlockEntity copy =
                new SequencerBlockEntity(sequencer.getBlockPos(), sequencer.getBlockState());
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(copy.problemPath(), Constants.LOG)) {
            copy.loadWithComponents(
                    TagValueInput.create(reporter, helper.getLevel().registryAccess(), tag));
        }
        return copy;
    }

    /** Returns the door angle that a client with the synced copy shows at a game tick. */
    private static float doorAngle(SequencerBlockEntity synced, long gameTime) {
        return DoorSwing.angle(
                synced.screenOpen(),
                synced.screenFlipGameTime(),
                synced.doorAngleAtFlip(),
                gameTime,
                0.0F);
    }

    private static void assertDoorAngle(
            GameTestHelper helper,
            SequencerBlockEntity synced,
            long gameTime,
            float expected,
            String when) {
        float angle = doorAngle(synced, gameTime);
        helper.assertTrue(
                Math.abs(angle - expected) < ANGLE_TOLERANCE,
                "the door angle " + when + " is " + angle + ", not " + expected);
    }
}
