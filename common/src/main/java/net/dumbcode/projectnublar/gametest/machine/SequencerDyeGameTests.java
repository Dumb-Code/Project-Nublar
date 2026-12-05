package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the Sequencer's dye (F1.4 Task 8): a use with one of the 16 vanilla dyes on any cell
 * of a finished Sequencer sets its colour, the colour saves and syncs, and a dye never opens the
 * screen. A survival player uses one dye, a creative player none, and the colour that the Sequencer
 * has already uses nothing (lead decision L6). A half-built Sequencer takes no dye. The look of the
 * colour is Task 9.
 *
 * <p>Every test uses the herd arena template and {@code minecraft:default}. {@code GameTestInit}
 * registers the bodies, and {@code ModGameTestProvider} writes their test instances. The class
 * lives beside {@code SequencerGameTests}, so it names no package that this package does not
 * already depend on ({@code ArchitectureTest}).
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 for the tests
 * that check at once, 40 for {@code thesamecolourusesnothing} and {@code thecolourisintheupdatetag}
 * (5 + 5 ticks).
 */
public final class SequencerDyeGameTests {
    /** The master cell of the Sequencer. */
    private static final BlockPos MASTER = new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The master cell of the second Sequencer of a test. */
    private static final BlockPos SECOND_MASTER =
            new BlockPos(12, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** A part cell of the Sequencer at {@link #MASTER}: the cell above the master. */
    private static final BlockPos PART_CELL = MASTER.above();

    /** The dyes in the player's hand at the start of a use. */
    private static final int DYES_IN_HAND = 3;

    /** The ticks that a Sequencer gets to settle, or to send a pending sync. */
    private static final int SETTLE_TICKS = 5;

    /** How far south of the master a creative player stands, in blocks. */
    private static final int STAND_BLOCKS = 2;

    private SequencerDyeGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A dye sets the colour and uses one dye. A survival player who can have a menu open holds 3
     * red dyes and uses them on a part cell of a finished Sequencer that has no colour: the use
     * succeeds, the Sequencer is red, the player holds 2 red dyes, and no screen opened. 3 blue
     * dyes then make it blue and leave 2.
     */
    public static void aDyeSetsTheColourAndUsesOneDye(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        assertColour(helper, sequencer, null, "before a dye");

        dye(helper, player, DyeColor.RED, DYES_IN_HAND);
        assertColour(helper, sequencer, DyeColor.RED, "after a red dye");
        assertDyesLeft(helper, player, DyeColor.RED, DYES_IN_HAND - 1);
        assertNoScreen(helper, player, "after a red dye");

        dye(helper, player, DyeColor.BLUE, DYES_IN_HAND);
        assertColour(helper, sequencer, DyeColor.BLUE, "after a blue dye on a red Sequencer");
        assertDyesLeft(helper, player, DyeColor.BLUE, DYES_IN_HAND - 1);
        assertNoScreen(helper, player, "after a blue dye");
        helper.succeed();
    }

    /**
     * The same colour again uses nothing and does nothing (L6). A red Sequencer that has settled
     * gets a second red dye: the use still ends with no screen, the player keeps every dye, the
     * colour stays red, and no sync goes out in the next 5 ticks.
     */
    public static void theSameColourUsesNothing(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        dye(helper, player, DyeColor.RED, DYES_IN_HAND);
        int[] syncsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            syncsBefore[0] = sequencer.syncsSent();
                            InteractionResult result = useOn(helper, player, PART_CELL);
                            helper.assertTrue(
                                    result.consumesAction(),
                                    "the same colour again gave " + result + ", not a success");
                            assertDyesLeft(helper, player, DyeColor.RED, DYES_IN_HAND - 1);
                            assertColour(helper, sequencer, DyeColor.RED, "after red again");
                            assertNoScreen(helper, player, "after red again");
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        sequencer.syncsSent(),
                                        syncsBefore[0],
                                        "syncs sent after the same colour again"))
                .thenSucceed();
    }

    /**
     * A creative player keeps the dye (L6). A creative player who can have a menu open uses one
     * green dye on a finished Sequencer: the Sequencer is green, the player still holds the one
     * green dye, and no screen opened.
     */
    public static void aCreativePlayerKeepsTheDye(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer creative = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
        // The listener's constructor sets itself as the player's connection, so a menu could open.
        new MachineFrameworkGameTests.RecordingPacketListener(
                helper.getLevel().getServer(), creative);
        MachineFrameworkGameTests.standAt(helper, creative, MASTER, STAND_BLOCKS);

        dye(helper, creative, DyeColor.GREEN, 1);
        assertColour(helper, sequencer, DyeColor.GREEN, "after a creative player's dye");
        assertDyesLeft(helper, creative, DyeColor.GREEN, 1);
        assertNoScreen(helper, creative, "after a creative player's dye");
        helper.succeed();
    }

    /**
     * The colour survives a save and load. A red Sequencer, saved and loaded as a chunk does, is
     * red; a Sequencer with no dye loads with no colour.
     */
    public static void theColourSurvivesASaveAndLoad(GameTestHelper helper) {
        SequencerBlockEntity dyed = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerBlockEntity plain = SequencerGameTests.placeAssembled(helper, SECOND_MASTER);
        dye(helper, helper.makeMockPlayer(GameType.SURVIVAL), DyeColor.RED, DYES_IN_HAND);

        assertColour(helper, savedAndLoaded(helper, dyed), DyeColor.RED, "after a save and load");
        assertColour(helper, savedAndLoaded(helper, plain), null, "of an undyed one after a load");
        helper.succeed();
    }

    /**
     * The colour is in the update tag, and a change sends one sync. A finished Sequencer that has
     * settled gets a red dye: within 5 ticks {@code syncsSent()} rises by exactly 1, and a copy
     * that loads the update tag, as a client does, is red too.
     */
    public static void theColourIsInTheUpdateTag(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        int[] syncsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            syncsBefore[0] = sequencer.syncsSent();
                            dye(
                                    helper,
                                    helper.makeMockPlayer(GameType.SURVIVAL),
                                    DyeColor.RED,
                                    DYES_IN_HAND);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    sequencer.syncsSent(),
                                    syncsBefore[0] + 1,
                                    "syncs sent for one colour change");
                            assertColour(helper, sequencer, DyeColor.RED, "after a red dye");
                            SequencerBlockEntity client =
                                    new SequencerBlockEntity(
                                            sequencer.getBlockPos(), sequencer.getBlockState());
                            List<Function<MachineBlockEntity, Object>> readers =
                                    List.of(loaded -> ((SequencerBlockEntity) loaded).dyeColor());
                            MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                                    helper, sequencer, client, readers);
                        })
                .thenSucceed();
    }

    /**
     * A half-built Sequencer takes no dye. A survival player uses 3 red dyes on a Sequencer that
     * has only its base: it gets no colour, its parts stay as they are, and the player keeps all 3
     * dyes.
     */
    public static void aHalfBuiltSequencerTakesNoDye(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SequencerGameTests.placeBase(helper, player, MASTER);
        SequencerBlockEntity sequencer = SequencerGameTests.machineAt(helper, MASTER);

        player.setItemInHand(InteractionHand.MAIN_HAND, dyes(DyeColor.RED, DYES_IN_HAND));
        useOn(helper, player, MASTER);

        assertColour(helper, sequencer, null, "after a dye on a half-built Sequencer");
        MachineFrameworkGameTests.assertParts(helper, MASTER, 1 << SequencerMachine.BASE);
        assertDyesLeft(helper, player, DyeColor.RED, DYES_IN_HAND);
        helper.succeed();
    }

    /**
     * Puts {@code count} dyes of the colour in the player's main hand and uses them on the part
     * cell of the Sequencer at {@link #MASTER}; the use must succeed.
     */
    private static void dye(GameTestHelper helper, Player player, DyeColor colour, int count) {
        player.setItemInHand(InteractionHand.MAIN_HAND, dyes(colour, count));
        InteractionResult result = useOn(helper, player, PART_CELL);
        helper.assertTrue(
                result.consumesAction(),
                "a " + colour.getName() + " dye gave " + result + ", not a success");
    }

    /** Uses the player's main hand item on the north face of a cell, as a server player does. */
    private static InteractionResult useOn(GameTestHelper helper, Player player, BlockPos cell) {
        return MachineFrameworkGameTests.use(helper, player, cell, Direction.NORTH);
    }

    /** Returns a stack of the vanilla dye of a colour. */
    private static ItemStack dyes(DyeColor colour, int count) {
        return new ItemStack(dyeItem(colour), count);
    }

    private static Item dyeItem(DyeColor colour) {
        return Items.DYE.pick(colour);
    }

    /** Returns a copy of the Sequencer, saved and loaded as a chunk does; it is in no level. */
    private static SequencerBlockEntity savedAndLoaded(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerLevel level = helper.getLevel();
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        sequencer.getBlockPos(),
                        sequencer.getBlockState(),
                        sequencer.saveWithFullMetadata(level.registryAccess()),
                        level.registryAccess());
        if (!(loaded instanceof SequencerBlockEntity copy)) {
            throw helper.assertionException(Component.literal("the save loaded as " + loaded));
        }
        return copy;
    }

    private static void assertColour(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            @Nullable DyeColor expected,
            String when) {
        helper.assertTrue(
                sequencer.dyeColor() == expected,
                "the Sequencer's colour "
                        + when
                        + " is "
                        + sequencer.dyeColor()
                        + ", not "
                        + expected);
    }

    private static void assertDyesLeft(
            GameTestHelper helper, Player player, DyeColor colour, int count) {
        MachineFrameworkGameTests.assertStack(
                helper,
                player.getMainHandItem(),
                dyeItem(colour),
                count,
                "the player's " + colour.getName() + " dyes");
    }

    private static void assertNoScreen(GameTestHelper helper, Player player, String when) {
        helper.assertTrue(
                player.containerMenu == player.inventoryMenu,
                "the menu " + player.containerMenu + " opened " + when);
    }
}
