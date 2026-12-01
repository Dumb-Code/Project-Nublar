package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * GameTests of the shared machine framework, run on the two-part test machine
 * ({@code projectnublar:gametest_machine}: a {@code base} on the master cell and a {@code top}
 * on the cell above it). Every test uses the herd arena template and the {@code minecraft:default}
 * environment, as the machine tests in {@code MachineGameTests} do. {@code GameTestInit} registers
 * the bodies, and {@code ModGameTestProvider} writes their test instances. Run one test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case.
 * <p>
 * Parts go on through the real use path (the private {@code use} helper): the block's
 * {@code useItemOn}, then {@code useWithoutItem}, then the item's {@code useOn}, as
 * {@code ServerPlayerGameMode} calls them. A machine breaks through a mock server player's
 * {@code ServerPlayerGameMode.destroyBlock}, the path of a player's left click, so the survival
 * and creative drop rules are the game's own.
 * <p>
 * <b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 ticks, as
 * {@code loadconditionfollowsfeatureswitch} has, for the tests whose checks all run in their first
 * tick; 40 for {@code machinegivesnocomparatorsignal}, which reads the comparator after
 * 10 ticks.
 */
public final class MachineFrameworkGameTests {
    /** The first layer above the arena floor; the floor is at y 0. */
    private static final int FLOOR_Y = 1;
    /** How far from a master cell the tests look for dropped items. */
    private static final double DROP_RADIUS = 2.5;
    /** The ticks a comparator gets to read the machine; a comparator updates 2 ticks late. */
    private static final int COMPARATOR_TICKS = 10;
    /** A cell index that the 2-cell test machine does not have; a block state can still hold it. */
    private static final int CELL_OUTSIDE_THE_FOOTPRINT = 5;
    /** The neighbour update depth of a normal block update. */
    private static final int UPDATE_LIMIT = 512;

    private MachineFrameworkGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Parts place only in order: a {@code top} used on bare ground does nothing; a {@code base}
     * places both cells with {@code PARTS} 1; a {@code top} on the upper cell sets {@code PARTS}
     * to 3 and the stack loses one item; a second {@code top} fails and the stack keeps its count.
     */
    public static void partsPlaceOnlyInOrder(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos ground = new BlockPos(3, FLOOR_Y - 1, 3);
        BlockPos master = ground.above();
        BlockPos upper = master.above();

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem(), 2));
        use(helper, player, ground, Direction.UP);
        helper.assertBlockPresent(Blocks.AIR, master);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2,
                "top items after a use on bare ground");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(baseItem()));
        use(helper, player, ground, Direction.UP);
        assertParts(helper, master, 1);
        helper.assertTrue(helper.getBlockState(upper).getBlock() instanceof MachinePartBlock,
                "the base placed no part cell above the master, found " + helper.getBlockState(upper));
        helper.assertValueEqual(helper.getBlockState(upper).getValue(MachinePartBlock.CELL), 1,
                "the cell index of the upper cell");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem(), 2));
        use(helper, player, upper, Direction.NORTH);
        assertParts(helper, master, 3);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1,
                "top items after the first top went on");

        InteractionResult second = use(helper, player, upper, Direction.NORTH);
        helper.assertTrue(second instanceof InteractionResult.Fail,
                "a second top did not fail, it gave " + second);
        assertParts(helper, master, 3);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1,
                "top items after the second top was refused");
        helper.succeed();
    }

    /**
     * A survival player breaks one assembled machine at its upper cell and another at its master
     * cell; each holds 5 cobblestone. Each break leaves both cells air and drops exactly 5
     * cobblestone, 1 {@code base} and 1 {@code top}.
     */
    public static void breakingAnyPartDropsSlotsOnceAndParts(GameTestHelper helper) {
        BlockPos byUpperCell = new BlockPos(3, FLOOR_Y, 3);
        BlockPos byMasterCell = new BlockPos(9, FLOOR_Y, 3);
        fillInput(assemble(helper, byUpperCell), 5);
        fillInput(assemble(helper, byMasterCell), 5);

        breakAs(helper, GameType.SURVIVAL, byUpperCell.above());
        breakAs(helper, GameType.SURVIVAL, byMasterCell);

        for (BlockPos master : List.of(byUpperCell, byMasterCell)) {
            assertMachineGone(helper, master);
            assertDrops(helper, master, 5, 1, 1);
        }
        helper.succeed();
    }

    /**
     * A creative player breaks one assembled machine at its upper cell and another at its master
     * cell; each holds 5 cobblestone. The slots drop (5 cobblestone each) but no part does.
     */
    public static void creativeBreakDropsSlotsButNoParts(GameTestHelper helper) {
        BlockPos byUpperCell = new BlockPos(3, FLOOR_Y, 3);
        BlockPos byMasterCell = new BlockPos(9, FLOOR_Y, 3);
        fillInput(assemble(helper, byUpperCell), 5);
        fillInput(assemble(helper, byMasterCell), 5);

        breakAs(helper, GameType.CREATIVE, byUpperCell.above());
        breakAs(helper, GameType.CREATIVE, byMasterCell);

        for (BlockPos master : List.of(byUpperCell, byMasterCell)) {
            assertMachineGone(helper, master);
            assertDrops(helper, master, 5, 0, 0);
        }
        helper.succeed();
    }

    /**
     * The master cell becomes air with no neighbour update, so the upper cell is left without a
     * master. One shape update to the upper cell removes it, and nothing drops.
     */
    public static void orphanPartRemovesItself(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        BlockPos upper = master.above();
        assemble(helper, master);
        ServerLevel level = helper.getLevel();
        BlockState air = Blocks.AIR.defaultBlockState();
        level.setBlock(helper.absolutePos(master), air,
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        helper.assertTrue(helper.getBlockState(upper).getBlock() instanceof MachinePartBlock,
                "the upper cell went with its master, so the test cannot check the orphan rule");

        level.neighborShapeChanged(Direction.DOWN, helper.absolutePos(upper),
                helper.absolutePos(master), air, Block.UPDATE_ALL, UPDATE_LIMIT);

        helper.assertBlockPresent(Blocks.AIR, upper);
        List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, master, DROP_RADIUS);
        helper.assertTrue(items.isEmpty(), "the orphan part dropped " + items);
        helper.succeed();
    }

    /**
     * A survival player breaks a machine; the two dropped part stacks, taken from the item
     * entities, build a second machine 4 blocks away.
     */
    public static void brokenMachinePartsBuildAnother(GameTestHelper helper) {
        BlockPos first = new BlockPos(3, FLOOR_Y, 3);
        BlockPos second = first.east(4);
        assemble(helper, first);
        breakAs(helper, GameType.SURVIVAL, first);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, takeDropped(helper, first, baseItem()));
        use(helper, player, second.below(), Direction.UP);
        player.setItemInHand(InteractionHand.MAIN_HAND, takeDropped(helper, first, topItem()));
        use(helper, player, second, Direction.UP);

        assertParts(helper, second, 3);
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "the second machine did not use the dropped top");
        helper.succeed();
    }

    /**
     * Two assembled machines stand side by side; the second holds 3 cobblestone. A survival player
     * breaks the first at its upper cell. The second keeps {@code PARTS} 3, both cells and its 3
     * cobblestone.
     */
    public static void breakingOneMachineLeavesItsNeighbour(GameTestHelper helper) {
        BlockPos first = new BlockPos(3, FLOOR_Y, 3);
        BlockPos second = first.east();
        assemble(helper, first);
        TestMachineBlockEntity neighbour = assemble(helper, second);
        fillInput(neighbour, 3);

        breakAs(helper, GameType.SURVIVAL, first.above());

        assertMachineGone(helper, first);
        assertParts(helper, second, 3);
        helper.assertTrue(helper.getBlockState(second.above()).getBlock() instanceof MachinePartBlock,
                "the neighbour lost its upper cell");
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(second)) == neighbour,
                "the neighbour's block entity was replaced");
        ItemStack input = neighbour.getItem(TestMachine.SLOT_INPUT);
        helper.assertTrue(input.is(Items.COBBLESTONE) && input.getCount() == 3,
                "the neighbour's input slot holds " + input + ", not 3 cobblestone");
        helper.succeed();
    }

    /**
     * A comparator beside the master, with its input side on the master, reads 0 while the
     * machine's input slot holds a full stack.
     */
    public static void machineGivesNoComparatorSignal(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        BlockPos comparator = master.east();
        TestMachineBlockEntity machine = assemble(helper, master);
        // A diode reads the block on its FACING side; FACING west points the input at the master.
        helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState()
                .setValue(ComparatorBlock.FACING, Direction.WEST));
        machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAfterDelay(COMPARATOR_TICKS, () -> {
            ComparatorBlockEntity reader =
                    helper.getBlockEntity(comparator, ComparatorBlockEntity.class);
            helper.assertValueEqual(reader.getOutputSignal(), 0,
                    "comparator signal beside a machine with a full input slot");
            helper.succeed();
        });
    }

    /**
     * Review Focus 5: the master's {@code PARTS} is set to 7, one bit more than the test machine's
     * two parts. A block entity saved and loaded with that state is assembled, and a survival
     * break drops exactly one {@code base} and one {@code top}.
     */
    public static void aSavedPartsValueBeyondTheDefinitionLoads(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        BlockState sevenParts = helper.getBlockState(master).setValue(MachineBlock.PARTS, 7);
        helper.setBlock(master, sevenParts);

        ServerLevel level = helper.getLevel();
        CompoundTag saved = machine.saveWithFullMetadata(level.registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(master), sevenParts, saved,
                level.registryAccess());
        helper.assertTrue(loaded instanceof TestMachineBlockEntity loadedMachine
                        && loadedMachine.isAssembled(),
                "a machine saved with PARTS 7 loaded as " + loaded);
        helper.assertTrue(machine.isAssembled(), "the machine with PARTS 7 is not assembled");

        breakAs(helper, GameType.SURVIVAL, master);
        assertMachineGone(helper, master);
        assertDrops(helper, master, 0, 1, 1);
        helper.succeed();
    }

    /**
     * Review Focus 5: a save whose slot count differs from the layout loads, and only the saved
     * slots come back. The machine is saved with 2 cobblestone in slot 0 and 1 stone in slot 1,
     * and the saved slot count is then set to 1. The loaded machine has the layout's 4 slots, the
     * cobblestone in slot 0 and nothing in slot 1.
     */
    public static void aSavedSlotCountThatDiffersLoadsAndResizes(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 2));
        machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE));

        ServerLevel level = helper.getLevel();
        CompoundTag saved = machine.saveWithFullMetadata(level.registryAccess());
        // The save key of MachineBlockEntity's slot count, a frozen save contract.
        saved.putInt("slot_count", 1);
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(master),
                helper.getBlockState(master), saved, level.registryAccess());

        if (!(loaded instanceof TestMachineBlockEntity loadedMachine)) {
            throw helper.assertionException(Component.literal("the save loaded as " + loaded));
        }
        helper.assertValueEqual(loadedMachine.getContainerSize(), TestMachine.LAYOUT.slots().size(),
                "slot count after a load with a saved count of 1");
        ItemStack input = loadedMachine.getItem(TestMachine.SLOT_INPUT);
        helper.assertTrue(input.is(Items.COBBLESTONE) && input.getCount() == 2,
                "slot 0 holds " + input + ", not the saved 2 cobblestone");
        helper.assertTrue(loadedMachine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                "slot 1 is beyond the saved slot count but holds "
                        + loadedMachine.getItem(TestMachine.SLOT_OUTPUT));
        helper.succeed();
    }

    /**
     * A part cell whose {@code CELL} value is outside the machine's footprint (a command or an
     * old save can make one) has a full cube shape, alone and in place of a real upper cell, and
     * a use removes it.
     */
    public static void aPartCellOutsideTheFootprintIsAFullCube(GameTestHelper helper) {
        BlockState stray = TestMachineInit.MACHINE.partBlock().get().defaultBlockState()
                .setValue(MachinePartBlock.CELL, CELL_OUTSIDE_THE_FOOTPRINT);
        BlockPos alone = new BlockPos(3, FLOOR_Y, 3);
        BlockPos master = new BlockPos(9, FLOOR_Y, 3);
        BlockPos onMaster = master.above();
        helper.setBlock(alone, stray);
        assemble(helper, master);
        helper.getLevel().setBlock(helper.absolutePos(onMaster), stray,
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);

        for (BlockPos pos : List.of(alone, onMaster)) {
            BlockPos absolute = helper.absolutePos(pos);
            VoxelShape shape = helper.getBlockState(pos).getShape(helper.getLevel(), absolute);
            helper.assertTrue(shape == Shapes.block(), "a stray part cell at " + pos
                    + " has the shape " + shape + ", not a full cube");
        }

        use(helper, helper.makeMockPlayer(GameType.SURVIVAL), onMaster, Direction.NORTH);
        helper.assertBlockPresent(Blocks.AIR, onMaster);
        helper.succeed();
    }

    /**
     * Uses the player's main hand item on a block as {@code ServerPlayerGameMode.useItemOn} does
     * for a player who does not sneak: the block's {@code useItemOn}, then its
     * {@code useWithoutItem} when it asks for an empty hand, then the item's {@code useOn}.
     */
    private static InteractionResult use(GameTestHelper helper, Player player, BlockPos pos,
            Direction face) {
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 hitPoint = Vec3.atCenterOf(absolute).relative(face, 0.5);
        BlockHitResult hit = new BlockHitResult(hitPoint, face, absolute, false);
        BlockState state = helper.getBlockState(pos);
        ItemStack stack = player.getMainHandItem();
        InteractionResult result = state.useItemOn(stack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND, hit);
        if (result.consumesAction()) {
            return result;
        }
        if (result instanceof InteractionResult.TryEmptyHandInteraction) {
            InteractionResult withoutItem = state.useWithoutItem(helper.getLevel(), player, hit);
            if (withoutItem.consumesAction()) {
                return withoutItem;
            }
        }
        if (stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    /**
     * Builds an assembled test machine with its master at {@code master}: a survival player uses
     * a {@code base} on the floor below and a {@code top} on the master cell.
     */
    private static TestMachineBlockEntity assemble(GameTestHelper helper, BlockPos master) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(baseItem()));
        use(helper, player, master.below(), Direction.UP);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));
        use(helper, player, master, Direction.UP);
        assertParts(helper, master, 3);
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(master));
        if (!(blockEntity instanceof TestMachineBlockEntity machine)) {
            throw helper.assertionException(Component.literal(
                    "no test machine block entity at " + master + ", found " + blockEntity));
        }
        return machine;
    }

    /** Breaks a block as a mock server player of {@code gameType}, through its game mode. */
    private static void breakAs(GameTestHelper helper, GameType gameType, BlockPos pos) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(gameType);
        player.gameMode.destroyBlock(helper.absolutePos(pos));
    }

    private static void fillInput(TestMachineBlockEntity machine, int count) {
        machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, count));
    }

    private static void assertParts(GameTestHelper helper, BlockPos master, int parts) {
        BlockState state = helper.getBlockState(master);
        helper.assertTrue(state.getBlock() instanceof MachineBlock,
                "no machine master at " + master + ", found " + state);
        helper.assertValueEqual(state.getValue(MachineBlock.PARTS), parts,
                "PARTS of the machine at " + master);
    }

    private static void assertMachineGone(GameTestHelper helper, BlockPos master) {
        helper.assertBlockPresent(Blocks.AIR, master);
        helper.assertBlockPresent(Blocks.AIR, master.above());
    }

    private static void assertDrops(GameTestHelper helper, BlockPos master, int cobblestone,
            int bases, int tops) {
        helper.assertValueEqual(countDropped(helper, master, Items.COBBLESTONE), cobblestone,
                "cobblestone dropped by the machine at " + master);
        helper.assertValueEqual(countDropped(helper, master, baseItem()), bases,
                "base parts dropped by the machine at " + master);
        helper.assertValueEqual(countDropped(helper, master, topItem()), tops,
                "top parts dropped by the machine at " + master);
    }

    private static int countDropped(GameTestHelper helper, BlockPos master, Item item) {
        int count = 0;
        for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, master, DROP_RADIUS)) {
            if (entity.getItem().is(item)) {
                count += entity.getItem().getCount();
            }
        }
        return count;
    }

    /** Takes one dropped stack of {@code item} near {@code master} out of the world. */
    private static ItemStack takeDropped(GameTestHelper helper, BlockPos master, Item item) {
        for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, master, DROP_RADIUS)) {
            if (entity.getItem().is(item)) {
                ItemStack stack = entity.getItem().copy();
                entity.discard();
                return stack;
            }
        }
        throw helper.assertionException(Component.literal(
                "no dropped " + item + " near the broken machine at " + master));
    }

    private static Item baseItem() {
        return TestMachineInit.MACHINE.partItems().get(TestMachine.BASE).get();
    }

    private static Item topItem() {
        return TestMachineInit.MACHINE.partItems().get(TestMachine.TOP).get();
    }
}
