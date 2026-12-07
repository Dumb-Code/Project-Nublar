package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * GameTests of pick block (the middle click) on a placed framework machine. Each test checks in its
 * first tick and uses the herd arena template and the {@code minecraft:default} environment. {@code
 * GameTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test instances.
 */
public final class MachinePickBlockGameTests {
    /** The master cell of the machine that a test picks. */
    private static final BlockPos MASTER = new BlockPos(8, FLOOR_Y, 8);

    /** The master cell of the machine that the picked item places. */
    private static final BlockPos SECOND_MASTER = MASTER.east(3);

    /** The cobblestone in the picked machine's input slot. */
    private static final int INPUT_COUNT = 5;

    private MachinePickBlockGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Every cell of every registered machine gives the machine's assembled item, one item with no
     * data: on a finished machine and on a machine that only its base part placed.
     */
    public static void everyCellOfAMachinePicksItsAssembledItem(GameTestHelper helper) {
        for (MachineRegistration<?> machine : MachineDefinitions.all()) {
            for (Item placer :
                    List.of(machine.assembledItem().get(), machine.partItems().getFirst().get())) {
                Player creative = helper.makeMockPlayer(GameType.CREATIVE);
                creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(placer));
                MachineFrameworkGameTests.use(helper, creative, MASTER.below(), Direction.UP);
                List<BlockPos> cells = cellsOfTheMachine(helper, machine.definition());
                helper.assertValueEqual(
                        cells.size(),
                        machine.definition().cellCount(),
                        "the cells that " + placer + " placed");
                for (BlockPos cell : cells) {
                    assertPicksAssembled(helper, machine, cell, placer);
                }
                // The part cells go with their master, so the next machine finds free ground.
                helper.setBlock(MASTER, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    /**
     * A part cell with no master gives nothing: a cell that stands alone, and a cell whose index is
     * outside its machine's footprint.
     */
    public static void aPartCellWithNoMasterPicksNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MASTER);
        for (MachineRegistration<?> machine : MachineDefinitions.all()) {
            BlockState cell = machine.partBlock().get().defaultBlockState();
            List<BlockState> strays = new ArrayList<>();
            strays.add(cell);
            if (machine.definition().cellCount() < MachineDefinition.MAX_CELLS) {
                strays.add(cell.setValue(MachinePartBlock.CELL, MachineDefinition.MAX_CELLS - 1));
            }
            for (BlockState stray : strays) {
                level.setBlock(pos, stray, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                helper.assertTrue(
                        helper.getBlockState(MASTER) == stray, "the level did not keep " + stray);
                ItemStack picked = stray.getCloneItemStack(level, pos, false);
                helper.assertTrue(picked.isEmpty(), stray + " with no master picks " + picked);
            }
        }
        helper.succeed();
    }

    /**
     * The whole pick of a creative player, through the game's own packet handler. A pick on the
     * upper cell puts the assembled item in the hand. A pick with data (Ctrl) on the master puts
     * the same item in the hand, and the game adds the machine's data to the stack. The stack still
     * places a finished machine with empty slots and a full buffer, so it copies no item.
     */
    public static void aPickWithDataPlacesAnEmptyMachine(GameTestHelper helper) {
        TestMachineBlockEntity machine = MachineFrameworkGameTests.assemble(helper, MASTER);
        MachineFrameworkGameTests.fillInput(machine, INPUT_COUNT);
        Item assembled = TestMachineInit.MACHINE.assembledItem().get();
        ServerPlayer creative = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
        // The listener's constructor sets itself as the player's connection.
        new MachineFrameworkGameTests.RecordingPacketListener(
                helper.getLevel().getServer(), creative);
        MachineFrameworkGameTests.standAt(
                helper, creative, MASTER, MachineFrameworkGameTests.START_BLOCKS);

        pick(helper, creative, MASTER.above(), false);
        MachineFrameworkGameTests.assertStack(
                helper, creative.getMainHandItem(), assembled, 1, "the hand after a pick");

        pick(helper, creative, MASTER, true);
        ItemStack withData = creative.getMainHandItem();
        MachineFrameworkGameTests.assertStack(
                helper, withData, assembled, 1, "the hand after a pick with data");
        helper.assertTrue(
                withData.has(DataComponents.BLOCK_ENTITY_DATA),
                "a pick with data gave a stack with no data: " + withData.getComponentsPatch());

        MachineFrameworkGameTests.use(helper, creative, SECOND_MASTER.below(), Direction.UP);
        MachineFrameworkGameTests.assertParts(
                helper, SECOND_MASTER, TestMachine.DEFINITION.fullPartsMask());
        TestMachineBlockEntity placed = MachineFrameworkGameTests.machineAt(helper, SECOND_MASTER);
        helper.assertTrue(
                placed.isEmpty(),
                "the machine from a pick with data holds "
                        + placed.getItem(TestMachine.SLOT_INPUT));
        MachineFrameworkGameTests.assertEnergy(
                helper, placed, TestMachine.ENERGY_CAPACITY_FE, "after a pick with data");
        helper.succeed();
    }

    /** Sends the pick packet of a middle click on a cell to the server's handler. */
    private static void pick(
            GameTestHelper helper, ServerPlayer player, BlockPos cell, boolean includeData) {
        player.connection.handlePickItemFromBlock(
                new ServerboundPickItemFromBlockPacket(helper.absolutePos(cell), includeData));
    }

    private static void assertPicksAssembled(
            GameTestHelper helper, MachineRegistration<?> machine, BlockPos cell, Item placer) {
        BlockState state = helper.getBlockState(cell);
        ItemStack picked =
                state.getCloneItemStack(helper.getLevel(), helper.absolutePos(cell), false);
        String what = "the pick on " + state + " of a machine that " + placer + " placed";
        MachineFrameworkGameTests.assertStack(
                helper, picked, machine.assembledItem().get(), 1, what);
        helper.assertTrue(
                picked.getComponentsPatch().isEmpty(),
                what + " has the data " + picked.getComponentsPatch());
    }

    /** Returns the cells around {@link #MASTER} whose master stands there, the master included. */
    private static List<BlockPos> cellsOfTheMachine(
            GameTestHelper helper, MachineDefinition definition) {
        BlockPos masterPos = helper.absolutePos(MASTER);
        int reach = Math.max(definition.columns(), definition.depth());
        List<BlockPos> cells = new ArrayList<>(definition.cellCount());
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        MASTER.offset(-reach, 0, -reach),
                        MASTER.offset(reach, definition.rows(), reach))) {
            BlockPos master =
                    MachineBlock.findMaster(
                            helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos));
            if (masterPos.equals(master)) {
                cells.add(pos.immutable());
            }
        }
        return cells;
    }
}
