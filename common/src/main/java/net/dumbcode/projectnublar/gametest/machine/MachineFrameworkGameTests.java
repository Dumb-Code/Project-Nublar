package net.dumbcode.projectnublar.gametest.machine;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlockEntity;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.MachineProgress;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
/**
 * GameTests of the shared machine framework, run on the two-part test machine
 * ({@code projectnublar:gametest_machine}: a {@code base} on the master cell and a {@code top}
 * on the cell above it): assembly, menus, outside access, power, sync and faults. The upgrade,
 * tab and tester tool tests are in {@link MachineUpgradeTabsAndToolsGameTests}, which uses the
 * package-private helpers of this class. Every test here uses the herd arena template and the
 * {@code minecraft:default} environment, as the machine tests in {@code MachineGameTests} do.
 * {@code GameTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test
 * instances. Run one test with {@code /test run projectnublar:<name>}, where the name is the
 * method name in lower case.
 * <p>
 * Parts go on through the real use path (the private {@code use} helper): the block's
 * {@code useItemOn}, then {@code useWithoutItem}, then the item's {@code useOn}, as
 * {@code ServerPlayerGameMode} calls them. A machine breaks through a mock server player's
 * {@code ServerPlayerGameMode.destroyBlock}, the path of a player's left click, so the survival
 * and creative drop rules are the game's own.
 * <p>
 * The menu tests use menu players ({@code makeMenuPlayer}): mock server players with a connection
 * that keeps the packets sent to them, in no level. A test ticks such a player itself with
 * {@code ServerPlayer.tick()}, which runs the game's own check of the open menu
 * ({@code stillValid}) and closes a menu that fails it.
 * <p>
 * <b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 ticks, as
 * {@code loadconditionfollowsfeatureswitch} has, for the tests whose checks all run in their first
 * tick (the menu tests tick their players themselves) and for
 * {@code generatoronanypartfillsthemachine}, whose generator must fill the machine within 20
 * ticks; 40 for {@code machinegivesnocomparatorsignal}, which reads the comparator after 10
 * ticks; 60 for {@code hoppercannotpushintotheoutputorpullthechip}, which checks after 40 ticks;
 * 140 for {@code hopperonapartreachesthemaster}, which checks after 60 and 120 ticks. The power
 * tests wait for a 200-tick run: 60 for {@code outputfullstopsthemachine}, which checks after 40
 * ticks; 300 for {@code nopowernoprogress} (about 5 + 40 + 195 ticks) and 320 for
 * {@code machinedrawspoweronlywhileitworks} (about 40 + 200 + 40 ticks); 340 for
 * {@code emptymachinerunsnolookup} (100 + 200 ticks). The five-second tests: 140 for
 * {@code theunfedcountsurvivessaveandload} (about 100 ticks); 160 for
 * {@code amachinerunsfivesecondsonitsowncharge} and {@code asimulatedfilldoesnotcount} (about
 * 100 + 20 ticks); 220 for {@code anyrealfillstartsthefivesecondsagain} (about 160 + 20 ticks);
 * 260 for {@code afedmachineneverstops} (about 200 ticks); 280 for
 * {@code powerbackstartsthemachineagain} (about 100 + 20 + 100 ticks); 340 for
 * {@code anidlemachinecountsnothing} (200 + 100 ticks); 260 for
 * {@code afullbufferneverstopsafedmachine} and {@code amachinethatdrawsnothingneverstops}
 * (about 200 ticks), which set a power config value and so have an environment of their own
 * each. The sync tests: 20 for
 * {@code updatetagholdsnoslots}, which checks in its first tick; 140 for
 * {@code idlemachinesendsnopacketsandusesthestaticmodel} (5 + 100 ticks),
 * {@code updatetagroundtripkeepseveryrenderedfield} (about 80 + 5 ticks) and
 * {@code menuprogressispermille} (100 ticks); 300 for {@code activelookendssixtyticksafterwork}
 * (about 200 + 61 ticks) and 320 for {@code workingmachinesyncsonedgesonly} (about 5 + 200 + 65
 * ticks); 60 for {@code anoutagestopsthemachineafterthegrace} (about 10 + 22 ticks) and 260 for
 * {@code halfpowerrunsathalfspeedandsyncsonedges} (5 + 220 ticks). The fault tests: 20 for
 * {@code faultbitshowsinthemenu}, which waits for the first rules check; 140 for
 * {@code powerlosspuffssmokeandgoesdark} (about 10 + 20 + 30 + 2 + 20 ticks) and 320 for
 * {@code soundsplayonedgesonly} (about 200 + 10 + 20 + 20 ticks). The hook tests, whose names
 * begin with {@code atestmachine}: 60 for the run of 5 ticks (about 5 + 20 ticks); 80 for the task
 * started at a progress (about 40 ticks), the unpaid ticks (about 5 + 42 ticks), the intermittent
 * supply (about 41 ticks) and the look state (5 + 22 ticks); 120 for the edge check on each tick
 * (5 + 82 ticks).
 * <p>
 * {@link #assertUpdateTagRoundTrip} is public: each machine package checks its own block entity's
 * update tag with it.
 */
public final class MachineFrameworkGameTests {
    /** The first layer above the arena floor; the floor is at y 0. */
    static final int FLOOR_Y = 1;
    /** How far from a master cell the tests look for dropped items. */
    static final double DROP_RADIUS = 2.5;
    private static final BlockPos PROCESSOR_POS = new BlockPos(4, FLOOR_Y, 4);
    /** Slots with a known stack in the version 1 Processor save. */
    private static final int PROCESSOR_SLOTS_V1 = 15;
    /** The ticks a comparator gets to read the machine; a comparator updates 2 ticks late. */
    private static final int COMPARATOR_TICKS = 10;
    /** A cell index that the 2-cell test machine does not have; a block state can still hold it. */
    private static final int CELL_OUTSIDE_THE_FOOTPRINT = 5;
    /** The neighbour update depth of a normal block update. */
    private static final int UPDATE_LIMIT = 512;
    /** How far from a machine a menu player stands when it is made, in blocks. */
    static final int START_BLOCKS = 2;
    /** The hotbar slots of a player inventory, inventory slots 0 to 8. */
    private static final int HOTBAR_SLOTS = 9;
    /** The main inventory slots of a player inventory, inventory slots 9 to 35. */
    static final int MAIN_INVENTORY_SLOTS = 27;
    /** The player inventory slots that a machine menu adds after its machine slots. */
    static final int PLAYER_INVENTORY_SLOTS = MAIN_INVENTORY_SLOTS + HOTBAR_SLOTS;
    /**
     * The ticks a hopper gets for each step of {@code hopperOnAPartReachesTheMaster}. A hopper
     * moves one item and then waits 8 ticks, so 4 items take about 25 ticks.
     */
    private static final int HOPPER_TICKS = 60;
    /** The ticks that {@code hopperCannotPushIntoTheOutputOrPullTheChip} gives its hoppers. */
    private static final int HOPPER_REFUSAL_TICKS = 40;
    /** The energy that the tests offer through the loader's energy lookup, in FE. */
    static final int LOOKUP_OFFER_FE = 100;
    /** The water that the tests fill through a part, in mB. */
    static final int FLUID_FILL_MB = 500;
    /** The platform name of Fabric ({@code IPlatformHelper.getPlatformName}). */
    private static final String FABRIC = "Fabric";
    /** The ticks that the power tests watch a machine that does not work. */
    private static final int IDLE_TICKS = 40;
    /** The progress at which {@code machineDrawsPowerOnlyWhileItWorks} reads the buffer. */
    private static final int EARLY_PROGRESS_TICKS = 10;
    /** The progress ticks that the buffer of {@code noPowerNoProgress} pays for. */
    private static final int POWERED_TICKS = 5;
    /** The ticks that {@code emptyMachineRunsNoLookup} waits with empty slots. */
    private static final int EMPTY_TICKS = 100;
    /**
     * The ticks that a machine gets to send the syncs of its last change: its next tick plus the
     * sync delay ({@code MachineBlockEntity.SYNC_DELAY_TICKS}), with room.
     */
    private static final int SETTLE_TICKS = 5;
    /** The ticks that {@code idleMachineSendsNoPacketsAndUsesTheStaticModel} watches. */
    private static final int IDLE_WATCH_TICKS = 100;
    /** The syncs of one run at most: the start, the finish and the end of the active look. */
    private static final int MAX_RUN_SYNCS = 3;
    /** The progress at which {@code updateTagRoundTripKeepsEveryRenderedField} cuts the power. */
    private static final int ROUND_TRIP_PROGRESS_TICKS = 80;
    /** The buffer at the start of {@code menuProgressIsPerMille}, in FE. */
    private static final int MENU_TEST_ENERGY_FE = 3_000;
    /** The cobblestone of {@code halfPowerRunsAtHalfSpeedAndSyncsOnEdges}: more than it uses. */
    private static final int TRICKLE_INPUT = 4;
    /**
     * The ticks that {@code halfPowerRunsAtHalfSpeedAndSyncsOnEdges} feeds half the draw: 2 runs
     * of 50 paid ticks at one paid tick in 2, with room.
     */
    private static final int TRICKLE_TICKS = 220;
    /** The runs that a half supply finishes in {@link #TRICKLE_TICKS}; a full supply makes 4. */
    private static final int TRICKLE_RUNS = 2;
    /** How far before and after the end of the power-stall grace the outage test checks. */
    private static final int GRACE_MARGIN_TICKS = 2;
    /** The ticks that the five-second tests watch a stopped machine for more progress. */
    private static final int STOP_WATCH_TICKS = 20;
    /**
     * The progress ticks on the machine's own charge after which a five-second test acts: one
     * real fill, or a save and load.
     */
    private static final int MID_RUN_TICKS = 60;
    /** The ticks that {@code anIdleMachineCountsNothing} leaves its machine idle. */
    private static final int LONG_IDLE_TICKS = 200;
    /** The test machine's chip in its definition's upgrade slots, the argument of {@code tier}. */
    static final int CHIP_UPGRADE = TestMachine.CHIP_UPGRADE;
    /** The progress after which {@code soundsPlayOnEdgesOnly} watches the steady run. */
    private static final int SOUND_WATCH_FROM_TICKS = 2;
    /** An eye distance just inside the 8-block menu and tab reach (D434, D475), in blocks. */
    static final double EDGE_INSIDE_BLOCKS = 7.9;
    /** An eye distance just beyond the 8-block menu and tab reach (D434, D475), in blocks. */
    static final double EDGE_OUTSIDE_BLOCKS = 8.1;
    /** How close a placed player's eye distance must be to the one asked for, in blocks. */
    private static final double DISTANCE_TOLERANCE = 0.001;

    private MachineFrameworkGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Parts place only in order: a {@code top} used on bare ground does nothing; a {@code base}
     * places both cells with {@code PARTS} 1; a {@code top} on the upper cell sets {@code PARTS}
     * to 3 and the stack loses one item; a second {@code top} does not go on: its use is the
     * empty-hand use of the finished machine, and the stack keeps its count.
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
        BlockState upperState = helper.getBlockState(upper);
        helper.assertTrue(upperState.getBlock() instanceof MachinePartBlock,
                "the base placed no part cell above the master, found " + upperState);
        helper.assertValueEqual(helper.getBlockState(upper).getValue(MachinePartBlock.CELL), 1,
                "the cell index of the upper cell");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem(), 2));
        use(helper, player, upper, Direction.NORTH);
        assertParts(helper, master, 3);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1,
                "top items after the first top went on");

        use(helper, player, upper, Direction.NORTH);
        assertParts(helper, master, 3);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1,
                "top items after the second top was refused");
        helper.succeed();
    }

    /**
     * A part does not go on around an entity: with only the base placed and an armor stand (an
     * entity that blocks building, as a player does) standing on it in the upper cell, a
     * {@code top} used on the upper cell fails, {@code PARTS} stays 1 and the stack keeps its
     * count. With the stand gone, the same use puts the top on.
     */
    public static void anEntityInThePartsSpaceBlocksThePart(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        BlockPos upper = master.above();
        placeBase(helper, master);
        ArmorStand stand = helper.spawn(EntityTypes.ARMOR_STAND, upper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));

        InteractionResult blocked = use(helper, player, upper, Direction.NORTH);
        helper.assertTrue(blocked instanceof InteractionResult.Fail,
                "a top around an armor stand did not fail, it gave " + blocked);
        assertParts(helper, master, 1);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1,
                "top items after the refused use");

        stand.discard();
        use(helper, player, upper, Direction.NORTH);
        assertParts(helper, master, 3);
        helper.succeed();
    }

    /**
     * A survival player breaks one assembled machine at its upper cell and another at its master
     * cell; each holds 5 cobblestone. Each break leaves both cells air and drops exactly 5
     * cobblestone at the master and 1 {@code base} and 1 {@code top} at the broken cell.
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
            BlockPos broken = master.equals(byUpperCell) ? master.above() : master;
            for (ItemEntity drop : helper.getEntities(EntityTypes.ITEM, master, DROP_RADIUS)) {
                BlockPos expected = drop.getItem().is(Items.COBBLESTONE) ? master : broken;
                helper.assertValueEqual(drop.blockPosition(), helper.absolutePos(expected),
                        "drop position of " + drop.getItem());
            }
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
     * master. One tick after a shape update the cell goes away. Nothing drops. A part cell whose
     * master would stand below the world's bottom (a command can place one) has a gone master
     * too, so it removes itself in the same way.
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
        helper.assertBlockPresent(TestMachineInit.MACHINE.partBlock().get(), upper);

        MachinePartBlock part = TestMachineInit.MACHINE.partBlock().get();
        BlockState cellAboveTheMaster = part.defaultBlockState();
        BlockPos bottom = helper.absolutePos(upper).atY(level.getMinY());
        helper.assertTrue(part.isMasterGone(level, bottom, cellAboveTheMaster),
                "a part cell at the world's bottom has a master below the world that is not gone");
        helper.startSequence().thenExecuteAfter(2, () -> {
            helper.assertBlockPresent(Blocks.AIR, upper);
            List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, master, DROP_RADIUS);
            helper.assertTrue(items.isEmpty(), "the orphan part dropped " + items);
        }).thenSucceed();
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
        Block neighbourUpper = helper.getBlockState(second.above()).getBlock();
        helper.assertTrue(neighbourUpper instanceof MachinePartBlock,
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

    /** The first tick drops only the extra slot, at the master cell. */
    public static void aProcessorSaveWithOneSlotMoreDropsThatItemAtItsFirstTick(
            GameTestHelper helper) {
        MachineBlockEntity machine = processorWithExtraSlot(helper);
        assertDiamonds(helper, 0, "on load");
        tickProcessor(helper, machine);

        assertDiamonds(helper, 5, "first tick");
        helper.assertValueEqual(countDropped(helper, PROCESSOR_POS, Items.STONE), 0, "kept items");
        for (ItemEntity drop : helper.getEntities(EntityTypes.ITEM, PROCESSOR_POS, DROP_RADIUS)) {
            helper.assertValueEqual(drop.blockPosition(), machine.getBlockPos(), "drop position");
        }
        for (int i = 0; i < PROCESSOR_SLOTS_V1; i++) {
            assertStack(helper, machine.getItem(i), Items.STONE, i + 1, "slot " + i);
        }
        tickProcessor(helper, machine);
        assertDiamonds(helper, 5, "second tick");
        helper.succeed();
    }

    /** An item that already dropped does not drop again after a save and load. */
    public static void aSecondSaveAndLoadDropsNothingMore(GameTestHelper helper) {
        MachineBlockEntity machine = processorWithExtraSlot(helper);
        tickProcessor(helper, machine);
        assertDiamonds(helper, 5, "first tick");
        CompoundTag save = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        helper.assertFalse(save.getCompoundOrEmpty("projectnublar").contains("lost_items"),
                "the dropped items are still in the save");
        MachineBlockEntity copy = loadProcessor(helper, machine, save);
        tickProcessor(helper, copy);
        assertDiamonds(helper, 5, "after load");
        helper.succeed();
    }

    /** The smaller save keeps the item until a tick can drop it. */
    public static void aLoadAndSaveWithNoTickKeepsTheLostItem(GameTestHelper helper) {
        MachineBlockEntity machine = processorWithExtraSlot(helper);
        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag save = machine.saveWithFullMetadata(registries);
        helper.assertValueEqual(save.getIntOr("slot_count", -1), machine.getContainerSize(),
                "slot count after resize");
        helper.assertFalse(save.contains("lost_items"), "lost_items at the save root");
        CompoundTag added = save.getCompoundOrEmpty("projectnublar");
        helper.assertValueEqual(added.getListOrEmpty("lost_items").size(), 1, "pending stacks");
        assertDiamonds(helper, 0, "before tick");
        MachineBlockEntity copy = loadProcessor(helper, machine, save);
        assertDiamonds(helper, 0, "on reload");
        tickProcessor(helper, copy);
        assertDiamonds(helper, 5, "after load");
        helper.assertFalse(copy.saveCustomOnly(registries).getCompoundOrEmpty("projectnublar")
                .contains("lost_items"), "a later save kept the old list");
        helper.succeed();
    }

    /** A break before the first tick drops both the saved slots and the extra item once. */
    public static void aMachineBrokenBeforeItsFirstTickDropsTheLostItem(GameTestHelper helper) {
        processorWithExtraSlot(helper);
        assertDiamonds(helper, 0, "on load");
        breakAs(helper, GameType.SURVIVAL, PROCESSOR_POS);
        helper.assertBlockPresent(Blocks.AIR, PROCESSOR_POS);
        assertDiamonds(helper, 5, "extra slot");
        helper.assertValueEqual(countDropped(helper, PROCESSOR_POS, Items.STONE), 120,
                "slots 0 to 14");
        helper.succeed();
    }

    private static void assertDiamonds(GameTestHelper helper, int expected, String when) {
        helper.assertValueEqual(countDropped(helper, PROCESSOR_POS, Items.DIAMOND), expected, when);
    }

    private static MachineBlockEntity processorWithExtraSlot(GameTestHelper helper) {
        MachineBlockEntity machine = ProcessorFixtures.place(helper, PROCESSOR_POS);
        for (int i = 0; i < PROCESSOR_SLOTS_V1; i++) {
            machine.setItem(i, new ItemStack(Items.STONE, i + 1));
        }
        CompoundTag save = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        addExtraSlot(save, machine.getContainerSize());
        return loadProcessor(helper, machine, save);
    }

    private static void addExtraSlot(CompoundTag save, int slot) {
        save.putInt("slot_count", slot + 1);
        CompoundTag extra = parseSave("{id:'minecraft:diamond', count:5}");
        extra.putByte("Slot", (byte) slot);
        save.getListOrEmpty(ContainerHelper.TAG_ITEMS).add(extra);
    }

    private static MachineBlockEntity loadProcessor(GameTestHelper helper,
            MachineBlockEntity machine, CompoundTag save) {
        ServerLevel level = helper.getLevel();
        BlockEntity loaded = BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(),
                save, level.registryAccess());
        if (!(loaded instanceof MachineBlockEntity copy)) {
            throw helper.assertionException(Component.literal("the Processor loaded as " + loaded));
        }
        level.setBlockEntity(copy);
        return copy;
    }

    private static void tickProcessor(GameTestHelper helper, MachineBlockEntity machine) {
        AllowedTick.allow(machine, helper.getLevel());
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(),
                machine.getBlockState(), machine);
    }

    /** Each machine keeps the keys of a save from before the base owned the compound. */
    public static void aSaveOfTodayLoadsAndSavesWithEveryKey(GameTestHelper helper) {
        checkSave(helper, BlockInit.PROCESSOR_MACHINE, """
                {slot_count:15, Items:[], tank:{}, projectnublar:{dye_color:"blue"}}
                """);
        checkSave(helper, BlockInit.SEQUENCER, """
                {slot_count:11, Items:[], dye_color:"red", projectnublar:{
                    hidden_colours:[{layer:"base", rgb:1234}],
                    run_hidden_colours:[{variant:"sorna", layer:"belly", rgb:4321}]}}
                """);
        checkSave(helper, BlockInit.EGG_PRINTER, """
                {slot_count:6, Items:[], projectnublar:{
                    bone_meal:7, dye_color:"orange", glass_dye_color:"green"}}
                """);
        checkSave(helper, BlockInit.INCUBATOR, """
                {slot_count:12, version:1,
                 Items:[{Slot:7b, id:"projectnublar:cracked_artificial_egg", count:1}],
                 projectnublar:{
                    plant_matter:73, drain:740, run_ticks:30000, lid_up:1b,
                    dye_color:"orange", glass_dye_color:"light_blue",
                    eggs:[{slot:7, species:"projectnublar:triceratops",
                           spot:{x:19.0f,z:5.0f,dir_x:0.0f,dir_y:1.0f,dir_z:0.0f,shape:1},
                           spin:90.0f, turn_wait:12, stall:3}],
                    arm:{kind:"return", place:7, chain_step:1, start_game_time:100L,
                         grip_degrees:16.0f, spin_at_start:90.0f, turned_mask:128,
                         from:{x:8.0f,y:27.0f,z:4.0f,dir_x:0.0f,dir_y:-1.0f,dir_z:0.0f,
                               roll:0.0f,claw:16.0f},
                         to:{x:-1.5f,y:31.5f,z:-12.0125f,dir_x:0.0f,dir_y:0.0f,dir_z:-1.0f,
                             roll:0.0f,claw:0.0f}}}}
                """);
        helper.succeed();
    }

    private static void checkSave(GameTestHelper helper, MachineRegistration<?> registration,
            String saved) {
        CompoundTag root = parseSave(saved);
        CompoundTag expected = root.getCompoundOrEmpty("projectnublar").copy();
        CompoundTag result = loadAndSave(helper, registration, root);
        String name = registration.definition().name();
        CompoundTag actual = result.getCompoundOrEmpty("projectnublar").copy();
        int count = registration.definition().taskCount();
        int[] times = actual.getIntArray("task_run_ticks").orElseThrow();
        long[] shares = actual.getLongArray("task_share").orElseThrow();
        helper.assertValueEqual(times.length, count, name + " durations");
        helper.assertValueEqual(shares.length, count, name + " shares");
        for (int i = 0; i < count; i++) {
            helper.assertTrue(times[i] > 0, name + " duration " + i);
            helper.assertValueEqual(shares[i], 0L, name + " initial share " + i);
        }
        actual.remove("task_run_ticks");
        actual.remove("task_share");
        helper.assertTrue(actual.getIntOr("parts", 0) > 0, name + " parts");
        helper.assertValueEqual(actual.getStringOr("power_line", ""), "none", name + " line");
        helper.assertFalse(actual.getBooleanOr("outside_fed", true), name + " outside feed");
        List.of("parts", "power_line", "outside_fed").forEach(actual::remove);
        if (registration == BlockInit.INCUBATOR) {
            expected.remove("drain");
            expected.putInt("drain_milli", 740_000);
        }
        helper.assertValueEqual(actual, expected, name);
        helper.assertValueEqual(result.getStringOr("dye_color", ""),
                root.getStringOr("dye_color", ""), name + " body dye at the root");
    }

    /** Only the Incubator hides rows of its floating panel. */
    public static void everyTaskOfTheOtherMachinesHasABar(GameTestHelper helper) {
        for (MachineRegistration<?> registration : List.of(BlockInit.PROCESSOR_MACHINE,
                BlockInit.SEQUENCER, BlockInit.EGG_PRINTER)) {
            MachineBlockEntity machine = registration.masterType().get().create(
                    helper.absolutePos(PROCESSOR_POS),
                    registration.block().get().defaultBlockState());
            for (int task = 0; task < machine.tasks().size(); task++) {
                helper.assertValueEqual(machine.taskRow(task), MachineBlockEntity.TaskRow.BAR,
                        registration.definition().name() + " row of task " + task);
            }
        }
        helper.succeed();
    }

    /** A second resize keeps both pending stacks and the data of a newer build. */
    public static void anUnknownAddedKeySurvivesALoadAndASave(GameTestHelper helper) {
        for (MachineRegistration<?> registration : List.of(BlockInit.PROCESSOR_MACHINE,
                BlockInit.SEQUENCER, BlockInit.EGG_PRINTER, BlockInit.INCUBATOR)) {
            CompoundTag root = parseSave("""
                    {Items:[], projectnublar:{future:{value:37}, lost_items:[
                        {id:"minecraft:iron_pickaxe", count:1, components:{
                            "minecraft:enchantments":{"minecraft:efficiency":2}}}]}}
                    """);
            CompoundTag pick = root.getCompoundOrEmpty("projectnublar")
                    .getListOrEmpty("lost_items").getCompoundOrEmpty(0).copy();
            addExtraSlot(root, registration.definition().layout().slots().size());
            CompoundTag result = loadAndSave(helper, registration, root);
            CompoundTag added = result.getCompoundOrEmpty("projectnublar");
            String name = registration.definition().name();
            helper.assertValueEqual(added.getCompoundOrEmpty("future"), parseSave("{value:37}"),
                    name + " unknown key");
            var ops = helper.getLevel().registryAccess()
                    .createSerializationContext(NbtOps.INSTANCE);
            List<ItemStack> pending = added.read("lost_items", ItemStack.CODEC.listOf(), ops)
                    .orElseThrow();
            helper.assertValueEqual(pending.size(), 2, name + " pending stacks");
            assertStack(helper, pending.getFirst(), Items.DIAMOND, 5, name + " extra slot");
            assertStack(helper, pending.getLast(), Items.IRON_PICKAXE, 1, name + " earlier resize");
            helper.assertValueEqual(added.getListOrEmpty("lost_items").getCompoundOrEmpty(1),
                    pick, name + " enchantment before the machine has a level");
        }
        helper.succeed();
    }

    private static CompoundTag loadAndSave(GameTestHelper helper,
            MachineRegistration<?> registration, CompoundTag root) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        MachineBlockEntity machine = registration.masterType().get().create(
                helper.absolutePos(PROCESSOR_POS), registration.block().get().defaultBlockState());
        machine.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, root));
        return machine.saveCustomOnly(registries);
    }

    private static CompoundTag parseSave(String saved) {
        try {
            return TagParser.parseCompoundFully(saved);
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("Invalid machine save " + saved, e);
        }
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
     * An empty-hand use on the upper cell of an assembled machine, by one player, and on its
     * master cell, by another, opens the test machine's menu on the master's block entity for
     * each. A third player with a spare {@code top} in the main hand opens the menu too and keeps
     * the top. The master offers no menu to vanilla's spectator use, which would open the menu
     * without the master's position.
     */
    public static void useOnAnyPartOpensTheMasterScreen(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);

        for (BlockPos cell : List.of(master.above(), master)) {
            ServerPlayer player = makeMenuPlayer(helper, master);
            use(helper, player, cell, Direction.NORTH);
            assertMenuOpen(helper, player, machine);
        }
        ServerPlayer withSpareTop = makeMenuPlayer(helper, master);
        withSpareTop.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));
        use(helper, withSpareTop, master.above(), Direction.NORTH);
        assertMenuOpen(helper, withSpareTop, machine);
        assertStack(helper, withSpareTop.getMainHandItem(), topItem(), 1,
                "the main hand after a use with a spare top");
        BlockPos absolute = helper.absolutePos(master);
        helper.assertTrue(
                helper.getBlockState(master).getMenuProvider(helper.getLevel(), absolute) == null,
                "the master offers a menu provider to the spectator use");
        helper.succeed();
    }

    /**
     * D461: with only the base placed, an empty-hand use on either cell opens no menu and shows
     * "Add the top first" above the hotbar. An empty-hand use that reaches a cell's
     * {@code useWithoutItem} directly opens no menu either.
     */
    public static void unfinishedMachineOpensNoScreen(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);

        for (BlockPos cell : List.of(master, master.above())) {
            use(helper, player, cell, Direction.NORTH);
            assertMenuClosed(helper, player,
                    "after a use on " + cell + " of a machine with no top");
            helper.getBlockState(cell).useWithoutItem(helper.getLevel(), player,
                    hitOn(helper, cell, Direction.NORTH));
            assertMenuClosed(helper, player,
                    "after the empty-hand use of " + cell + " of a machine with no top");
        }
        helper.assertValueEqual(partFirstMessages(player, topItem()), 2,
                "\"Add the top first\" messages after two uses");
        helper.succeed();
    }

    /**
     * D461 with the off hand: with only the base placed, a player whose main hand is empty and
     * whose off hand holds two tops uses the master cell with both hands, as the client does. The
     * top goes on from the off hand, and no "Add the top first" message shows. A second player
     * with a base in the off hand uses the top face of a second unfinished machine's upper cell:
     * a base cannot go on, so the main hand's use shows "Add the top first" once and ends, and no
     * second machine stands on the first.
     */
    public static void offHandPartGoesOnAnUnfinishedMachine(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(topItem(), 2));

        useWithBothHands(helper, player, master, Direction.UP);

        assertParts(helper, master, 3);
        helper.assertValueEqual(player.getOffhandItem().getCount(), 1,
                "top items left in the off hand");
        helper.assertValueEqual(partFirstMessages(player, topItem()), 0,
                "\"Add the top first\" messages");

        BlockPos second = new BlockPos(9, FLOOR_Y, 3);
        placeBase(helper, second);
        ServerPlayer withBase = makeMenuPlayer(helper, second);
        withBase.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(baseItem()));
        useWithBothHands(helper, withBase, second.above(), Direction.UP);
        helper.assertBlockPresent(Blocks.AIR, second.above(2));
        helper.assertValueEqual(withBase.getOffhandItem().getCount(), 1,
                "base items left in the off hand");
        helper.assertValueEqual(partFirstMessages(withBase, topItem()), 1,
                "\"Add the top first\" messages for the off-hand base");
        helper.succeed();
    }

    /**
     * M1: on each lab machine, from the base alone to the last missing part, a use that is refused
     * shows the words of the hover box: with no part in a hand, and with each part that does not
     * fit yet, in the main hand and then in the off hand.
     */
    public static void theRefusedClickAndTheHoverBoxNameTheSamePart(GameTestHelper helper) {
        List<MachineRegistration<?>> lab =
                List.of(
                        BlockInit.PROCESSOR_MACHINE,
                        BlockInit.SEQUENCER,
                        BlockInit.EGG_PRINTER,
                        BlockInit.INCUBATOR);
        for (int i = 0; i < lab.size(); i++) {
            List<? extends Supplier<? extends Item>> parts = lab.get(i).partItems();
            int[] needs = lab.get(i).definition().requiresMasks();
            BlockPos master = new BlockPos(3 + 6 * (i % 2), FLOOR_Y, 3 + 6 * (i / 2));
            ServerPlayer player = makeMenuPlayer(helper, master);
            usePart(helper, player, master.below(), parts.getFirst().get());
            for (int placed = 1; placed < parts.size(); placed++) {
                assertSameHint(helper, player, master, ItemStack.EMPTY);
                for (int part = placed; part < parts.size(); part++) {
                    if (!MachineAssembly.canPlace((1 << placed) - 1, part, needs[part])) {
                        assertSameHint(
                                helper, player, master, new ItemStack(parts.get(part).get()));
                    }
                }
                usePart(helper, player, master, parts.get(placed).get());
            }
        }

        BlockPos incubatorPos = new BlockPos(3, FLOOR_Y, 15);
        ServerPlayer player = makeMenuPlayer(helper, incubatorPos);
        var incubator = BlockInit.INCUBATOR.partItems();
        usePart(helper, player, incubatorPos.below(), incubator.get(IncubatorMachine.BASE).get());
        assertHint(
                helper,
                assertSameHint(
                        helper,
                        player,
                        incubatorPos,
                        new ItemStack(incubator.get(IncubatorMachine.ARM).get())),
                "message.projectnublar.machine.part_first",
                incubator.get(IncubatorMachine.NEST).get());
        BlockPos printerPos = incubatorPos.east(6);
        var printer = BlockInit.EGG_PRINTER.partItems();
        usePart(helper, player, printerPos.below(), printer.getFirst().get());
        assertHint(
                helper,
                assertSameHint(helper, player, printerPos, ItemStack.EMPTY),
                "message.projectnublar.machine.three_parts",
                printer.get(1).get(),
                printer.get(2).get(),
                printer.get(3).get());
        helper.succeed();
    }

    /** Uses a part item from the main hand, with the off hand empty. */
    private static void usePart(GameTestHelper helper, Player player, BlockPos pos, Item part) {
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(part));
        helper.assertTrue(
                use(helper, player, pos, Direction.UP).consumesAction(),
                part + " did not go on at " + pos);
    }

    /**
     * Uses the machine with the stack in the main hand and then in the off hand, and checks that
     * each use shows the state line that the hover box has for the same hands.
     *
     * @return the message
     */
    private static Component assertSameHint(
            GameTestHelper helper, ServerPlayer player, BlockPos master, ItemStack stack) {
        Component message = null;
        for (InteractionHand hand : InteractionHand.values()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.setItemInHand(hand, stack);
            ((RecordingPacketListener) player.connection).sent().clear();
            useWithBothHands(helper, player, master, Direction.UP);
            message = lastOverlayMessage(player);

            var machine = helper.getBlockEntity(master, MachineBlockEntity.class);
            List<Component> lines = new ArrayList<>();
            machine.addHoverLines(
                    lines::add, helper.getLevel().getGameTime(), machine.heldPart(player));
            String what = stack + " in the " + hand + " on " + machine.getDisplayName().getString();
            helper.assertTrue(message != null, "no message for " + what);
            helper.assertValueEqual(
                    message.copy().withColor(HoverInfoProvider.FAULT_COLOUR),
                    lines.get(1),
                    "the message for " + what);
        }
        return message;
    }

    private static void assertHint(
            GameTestHelper helper, Component hint, String key, Item... parts) {
        Object[] names =
                Arrays.stream(parts)
                        .map(part -> Component.translatable(part.getDescriptionId() + ".short"))
                        .toArray();
        helper.assertValueEqual(hint, (Component) Component.translatable(key, names), "the hint");
    }

    /** M1: a part that fits, with an armor stand in its place, is refused with no message. */
    public static void aBlockedPlacementNamesNoPart(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        helper.spawn(EntityTypes.ARMOR_STAND, master.above());
        ServerPlayer player = makeMenuPlayer(helper, master);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));

        helper.assertTrue(
                use(helper, player, master, Direction.NORTH) instanceof InteractionResult.Fail,
                "the top went on around an armor stand");
        assertParts(helper, master, 1);
        Component message = lastOverlayMessage(player);
        helper.assertTrue(message == null, "the refused top shows " + message);
        helper.succeed();
    }

    /**
     * The top that finishes a machine clears "Add the top first" above the hotbar: a menu player
     * whose empty-hand use showed the message places the top, and the last message above its
     * hotbar is then an empty one. A mock server player with no connection places the top of a
     * second machine: the clear sends it nothing, and the top goes on.
     */
    public static void theLastPartClearsTheHint(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);
        helper.assertValueEqual(partFirstMessages(player, topItem()), 1,
                "\"Add the top first\" messages before the top goes on");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));
        use(helper, player, master, Direction.UP);

        assertParts(helper, master, 3);
        Component last = lastOverlayMessage(player);
        helper.assertTrue(last != null && last.getString().isEmpty(),
                "the last message above the hotbar is " + last + ", not an empty one");

        BlockPos second = new BlockPos(9, FLOOR_Y, 3);
        placeBase(helper, second);
        // No standAt: moving a server player resets its connection's position.
        ServerPlayer noConnection = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        noConnection.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));
        use(helper, noConnection, second, Direction.UP);
        assertParts(helper, second, 3);
        helper.succeed();
    }

    /**
     * D434: a menu stays valid only while its machine stands and its player is near. A player
     * opens a machine and the machine is broken: after the player's next tick the menu is
     * closed. The player opens a second machine and stands with its eyes 7.9 blocks from the
     * centre of the master cell: the menu stays open through a tick. At 8.1 blocks, still inside
     * the vanilla container distance, the next tick closes it.
     */
    public static void screenClosesWhenBlockBreaksOrPlayerLeaves(GameTestHelper helper) {
        BlockPos broken = new BlockPos(3, FLOOR_Y, 3);
        BlockPos leftBehind = new BlockPos(9, FLOOR_Y, 3);
        TestMachineBlockEntity first = assemble(helper, broken);
        TestMachineBlockEntity second = assemble(helper, leftBehind);
        ServerPlayer player = makeMenuPlayer(helper, broken);

        use(helper, player, broken, Direction.NORTH);
        assertMenuOpen(helper, player, first);
        breakAs(helper, GameType.SURVIVAL, broken);
        player.tick();
        assertMenuClosed(helper, player, "a tick after its machine broke");

        standWithEyesAt(helper, player, leftBehind, leftBehind, EDGE_INSIDE_BLOCKS);
        use(helper, player, leftBehind, Direction.NORTH);
        player.tick();
        assertMenuOpen(helper, player, second);
        standWithEyesAt(helper, player, leftBehind, leftBehind, EDGE_OUTSIDE_BLOCKS);
        player.tick();
        assertMenuClosed(helper, player, "a tick after the player went 8.1 blocks away");
        helper.succeed();
    }

    /**
     * Review Focus 2: two players have the menu of one machine open, which holds 5 cobblestone. A
     * third player breaks the machine. After their next tick both menus are closed, and the
     * machine dropped 5 cobblestone, once, and its two parts.
     */
    public static void twoPlayersOneMachine(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        fillInput(machine, 5);
        ServerPlayer first = makeMenuPlayer(helper, master);
        ServerPlayer second = makeMenuPlayer(helper, master);
        use(helper, first, master.above(), Direction.NORTH);
        use(helper, second, master, Direction.NORTH);
        assertMenuOpen(helper, first, machine);
        assertMenuOpen(helper, second, machine);

        breakAs(helper, GameType.SURVIVAL, master);
        first.tick();
        second.tick();

        assertMenuClosed(helper, first, "for the first player after the machine broke");
        assertMenuClosed(helper, second, "for the second player after the machine broke");
        assertDrops(helper, master, 5, 1, 1);
        helper.succeed();
    }

    /**
     * Review Focus 3: shift-click puts a stack into the first machine slot that takes it, takes a
     * machine slot's stack into the player inventory, loses nothing and ends. 60 cobblestone from
     * the hotbar go to slot 0. Of 10 more, only 4 fit: slot 0 holds 64 and the hotbar keeps 6. An
     * iron chip from the hotbar goes to slot 2, the chip slot. A stick in the main inventory stays
     * where it is, and the call returns an empty stack. With 3 stone in the output slot, a stone
     * from the main inventory stays where it is too (an extract-only slot takes nothing, also not
     * the same item). The 3 stone then go from the output slot to the player inventory, and the
     * slot is empty.
     */
    public static void shiftClickMovesToTheRightSlots(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, player, machine);
        Inventory inventory = player.getInventory();
        int firstMainSlot = TestMachine.LAYOUT.slots().size();
        int firstHotbarSlot = firstMainSlot + MAIN_INVENTORY_SLOTS;

        inventory.setItem(0, new ItemStack(Items.COBBLESTONE, 60));
        menu.clicked(firstHotbarSlot, 0, ContainerInput.QUICK_MOVE, player);
        assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT), Items.COBBLESTONE, 60,
                "slot 0 after a shift-click of 60 cobblestone");
        helper.assertTrue(inventory.getItem(0).isEmpty(),
                "the hotbar still holds " + inventory.getItem(0));

        inventory.setItem(0, new ItemStack(Items.COBBLESTONE, 10));
        menu.clicked(firstHotbarSlot, 0, ContainerInput.QUICK_MOVE, player);
        assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT), Items.COBBLESTONE, 64,
                "slot 0 after a shift-click of 10 more cobblestone");
        assertStack(helper, inventory.getItem(0), Items.COBBLESTONE, 6,
                "the hotbar after a shift-click of 10 cobblestone into room for 4");

        inventory.setItem(1, new ItemStack(ironChip()));
        menu.clicked(firstHotbarSlot + 1, 0, ContainerInput.QUICK_MOVE, player);
        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), ironChip(), 1,
                "slot 2 after a shift-click of an iron chip");
        helper.assertTrue(inventory.getItem(1).isEmpty(),
                "the iron chip's hotbar slot still holds " + inventory.getItem(1));

        // Inventory slot 9, the first of the main inventory, is menu slot firstMainSlot.
        inventory.setItem(HOTBAR_SLOTS, new ItemStack(Items.STICK));
        ItemStack stickResult = menu.quickMoveStack(player, firstMainSlot);
        helper.assertTrue(stickResult.isEmpty(),
                "a shift-click of a stick returned " + stickResult);
        assertStack(helper, inventory.getItem(HOTBAR_SLOTS), Items.STICK, 1,
                "the stick's inventory slot after its shift-click");

        machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE, 3));
        inventory.setItem(HOTBAR_SLOTS + 1, new ItemStack(Items.STONE));
        ItemStack stoneResult = menu.quickMoveStack(player, firstMainSlot + 1);
        helper.assertTrue(stoneResult.isEmpty(),
                "a shift-click of a stone returned " + stoneResult);
        assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 3,
                "the output slot after a shift-click of stone from the player inventory");
        menu.clicked(TestMachine.SLOT_OUTPUT, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertTrue(machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                "the output slot after its shift-click holds "
                        + machine.getItem(TestMachine.SLOT_OUTPUT));
        helper.assertValueEqual(inventory.countItem(Items.STONE), 4,
                "stone in the player inventory after the output's shift-click");
        helper.succeed();
    }

    /** The open menu has one slot per layout entry plus the 36 slots of the player inventory. */
    public static void menuSlotCountEqualsTheLayout(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);

        TestMachineMenu menu = assertMenuOpen(helper, player, machine);
        helper.assertValueEqual(menu.slots.size(),
                TestMachine.LAYOUT.slots().size() + PLAYER_INVENTORY_SLOTS,
                "slots of the test machine's menu");
        helper.succeed();
    }

    /**
     * A hopper with 4 cobblestone points into the east face of the upper cell: within 60 ticks
     * the master's input slot holds all 4. Then the output slot gets 2 stone and a hopper goes
     * under the master cell: within 60 more ticks that hopper holds the 2 stone, and the input
     * slot keeps its 4 cobblestone (the input slot is not open to outside extract).
     */
    public static void hopperOnAPartReachesTheMaster(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        BlockPos upper = master.above();
        TestMachineBlockEntity machine = assemble(helper, master);
        HopperBlockEntity sideHopper = placeHopper(helper, upper.east(), Direction.WEST);
        sideHopper.setItem(0, new ItemStack(Items.COBBLESTONE, 4));

        helper.runAfterDelay(HOPPER_TICKS, () -> {
            assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT), Items.COBBLESTONE, 4,
                    "the input slot " + HOPPER_TICKS + " ticks after a hopper pointed into the"
                            + " upper cell");
            machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE, 2));
            placeHopper(helper, master.below(), Direction.EAST);
        });
        helper.runAfterDelay(2 * HOPPER_TICKS, () -> {
            HopperBlockEntity below =
                    helper.getBlockEntity(master.below(), HopperBlockEntity.class);
            helper.assertValueEqual(below.countItem(Items.STONE), 2,
                    "stone in the hopper under the master after " + HOPPER_TICKS + " ticks");
            helper.assertTrue(machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                    "the output slot still holds " + machine.getItem(TestMachine.SLOT_OUTPUT));
            assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT), Items.COBBLESTONE, 4,
                    "the input slot after the hopper under the master pulled");
            helper.succeed();
        });
    }

    /**
     * A hopper above the upper cell holds 1 stone and, as a check that it reaches the machine,
     * 1 cobblestone. A hopper under the master cell pulls, and the chip slot holds an iron chip.
     * After 40 ticks the cobblestone is in the input slot, the stone is still in the hopper
     * above, the output slot is empty (it takes nothing from outside), the chip is still in its
     * slot and the hopper below is empty (neither the input slot nor the chip slot lets an item
     * out).
     */
    public static void hopperCannotPushIntoTheOutputOrPullTheChip(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()));
        HopperBlockEntity above = placeHopper(helper, master.above(2), Direction.DOWN);
        above.setItem(0, new ItemStack(Items.STONE));
        above.setItem(1, new ItemStack(Items.COBBLESTONE));
        HopperBlockEntity below = placeHopper(helper, master.below(), Direction.EAST);

        helper.runAfterDelay(HOPPER_REFUSAL_TICKS, () -> {
            assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT), Items.COBBLESTONE, 1,
                    "the input slot, which the hopper above fills");
            helper.assertValueEqual(above.countItem(Items.STONE), 1,
                    "stone left in the hopper above the machine");
            helper.assertTrue(machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                    "a hopper put " + machine.getItem(TestMachine.SLOT_OUTPUT)
                            + " into the output slot");
            assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP),
                    ItemInit.IRON_COMPUTER_CHIP.get(), 1, "the chip slot");
            helper.assertTrue(below.isEmpty(), "the hopper under the master took items out");
            helper.succeed();
        });
    }

    /**
     * A creative generator beside the upper cell fills the master's energy buffer: within 20
     * ticks it holds more than 0 FE. Before the generator runs, the loader's energy lookup at
     * that face (the path a cable of another mod takes, {@code IPlatformHelper.insertEnergy})
     * accepts a simulated 100 FE; on Fabric only while {@code power.team_reborn_energy_bridge} is
     * on, as Fabric offers no energy to other mods with the bridge off. A save and load of the
     * filled machine keeps its energy.
     */
    public static void generatorOnAnyPartFillsTheMachine(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        BlockPos upper = master.above();
        TestMachineBlockEntity machine = assemble(helper, master);
        int lookupAccepted = Services.PLATFORM.insertEnergy(helper.getLevel(),
                helper.absolutePos(upper), Direction.EAST, LOOKUP_OFFER_FE, true);
        if (energyLookupBridged()) {
            helper.assertValueEqual(lookupAccepted, LOOKUP_OFFER_FE,
                    "FE that the loader lookup at the upper cell accepted of " + LOOKUP_OFFER_FE);
        }
        helper.setBlock(upper.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());

        helper.succeedWhen(() -> {
            int stored = machine.getEnergyStorage().getEnergy();
            helper.assertTrue(stored > 0, "the master holds no energy from the generator");
            ServerLevel level = helper.getLevel();
            BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(master),
                    helper.getBlockState(master),
                    machine.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            helper.assertTrue(loaded instanceof TestMachineBlockEntity loadedMachine
                            && loadedMachine.getEnergyStorage().getEnergy() == stored,
                    "a machine saved with " + stored + " FE loaded as " + loaded);
        });
    }

    /**
     * The upper cell's {@code getFluidTank()} is the master's tank, and 500 mB of water filled
     * through it are in the master's tank.
     */
    public static void fluidEntersThroughAPart(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        MachinePartBlockEntity part =
                helper.getBlockEntity(master.above(), MachinePartBlockEntity.class);

        FluidTank tank = part.getFluidTank();
        helper.assertTrue(tank != null && tank == machine.getFluidTank(),
                "the upper cell offers the tank " + tank + ", not the master's");
        int filled = tank.fill(0, Fluids.WATER, FLUID_FILL_MB, false);
        helper.assertValueEqual(filled, FLUID_FILL_MB, "mB of water that the part accepted");
        helper.assertValueEqual(machine.getFluidTank().getAmount(0), FLUID_FILL_MB,
                "mB of water in the master's tank");
        helper.succeed();
    }

    /**
     * Review Focus 1: a part block placed by hand, with no master below it, offers a container
     * with no slot, an energy storage that accepts 0 FE (also through the loader's energy lookup)
     * and a tank that accepts 0 mB. Nothing throws.
     */
    public static void aPartWithNoMasterOffersNothing(GameTestHelper helper) {
        BlockPos alone = new BlockPos(3, FLOOR_Y, 3);
        helper.setBlock(alone, TestMachineInit.MACHINE.partBlock().get().defaultBlockState());
        MachinePartBlockEntity part = helper.getBlockEntity(alone, MachinePartBlockEntity.class);

        Container container = part.getContainer();
        helper.assertValueEqual(container.getContainerSize(), 0,
                "slots of the container of a part with no master");
        EnergyStorage energy = part.getEnergyStorage();
        helper.assertValueEqual(energy.fill(LOOKUP_OFFER_FE, false), 0,
                "FE that a part with no master accepted");
        helper.assertValueEqual(Services.PLATFORM.insertEnergy(helper.getLevel(),
                        helper.absolutePos(alone), Direction.EAST, LOOKUP_OFFER_FE, true), 0,
                "FE that the loader lookup at a part with no master accepted");
        FluidTank tank = part.getFluidTank();
        helper.assertValueEqual(tank.fill(0, Fluids.WATER, FLUID_FILL_MB, false), 0,
                "mB of water that a part with no master accepted");
        helper.succeed();
    }

    /**
     * The test machine draws power only while it works. It starts with a full buffer (6,000 FE),
     * and a steady feed ({@link SteadyFeed}) tops the buffer up each tick and meters what the
     * machine takes, since a 200-tick run is longer than the 5 s that a machine runs on its own
     * charge. With no input, 40 ticks take no energy and {@code powerDraw()} is 0. One
     * cobblestone starts a run: at 10 progress ticks the machine has taken 10 base draws and
     * {@code powerDraw()} is the base draw ({@code power.machine_base_draw_fe_per_tick}, 20 FE by
     * default). When the run ends at 200 progress ticks, slot 1 holds one stone and the machine
     * has taken exactly 200 base draws. 40 ticks later it has taken the same, {@code powerDraw()}
     * is 0, the machine is idle and has no {@code NO_POWER}.
     */
    public static void machineDrawsPowerOnlyWhileItWorks(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int draw = baseDraw(helper);
        int runUse = TestMachineBlockEntity.BASE_RUN_TIME_TICKS * draw;
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        SteadyFeed feed = new SteadyFeed(machine);
        helper.onEachTick(feed::tick);

        helper.startSequence()
                .thenExecuteAfter(IDLE_TICKS, () -> {
                    feed.assertUsed(helper, 0, IDLE_TICKS + " ticks with no input");
                    helper.assertValueEqual(machine.powerDraw(), 0,
                            "powerDraw() of a machine with no input");
                    fillInput(machine, 1);
                })
                .thenWaitUntil(() -> assertProgress(helper, machine, EARLY_PROGRESS_TICKS))
                .thenExecute(() -> {
                    feed.assertUsed(helper, EARLY_PROGRESS_TICKS * draw,
                            "at " + EARLY_PROGRESS_TICKS + " progress ticks");
                    helper.assertValueEqual(machine.powerDraw(), draw,
                            "powerDraw() of a working machine");
                })
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenExecute(() -> feed.assertUsed(helper, runUse, "when the run ended"))
                .thenExecuteAfter(IDLE_TICKS, () -> {
                    feed.assertUsed(helper, runUse, IDLE_TICKS + " ticks after the run");
                    helper.assertValueEqual(machine.powerDraw(), 0, "powerDraw() after the run");
                    helper.assertTrue(machine.isIdle(), "the machine is not idle after its run");
                    assertIssue(helper, machine, MachineIssue.NO_POWER, false);
                })
                .thenSucceed();
    }

    /**
     * The lead's rule of 2026-12-02: a machine runs at most 5 s on its own charge. The test
     * machine gets a full buffer (6,000 FE), one cobblestone and no energy from outside. It pays
     * its draw from the buffer for {@code power.unpowered_run_ticks} (100) ticks and still works
     * at progress 100. At the next tick it stops: it is not active, {@code NO_POWER} is set, the
     * progress is still 100, no stone has appeared, and the buffer still holds 4,000 FE (100 base
     * draws used). 20 ticks later all of that is the same.
     */
    public static void aMachineRunsFiveSecondsOnItsOwnCharge(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int limit = unpoweredRunTicks(helper);
        int left = TestMachine.ENERGY_CAPACITY_FE - limit * baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, limit))
                .thenExecute(() -> assertStillWorking(helper, machine, "at progress " + limit))
                .thenExecuteAfter(1, () -> assertStoppedOnItsOwnCharge(helper, machine, limit,
                        left, "one tick after progress " + limit))
                .thenExecuteAfter(STOP_WATCH_TICKS, () -> assertStoppedOnItsOwnCharge(helper,
                        machine, limit, left, STOP_WATCH_TICKS + " ticks after the stop"))
                .thenSucceed();
    }

    /**
     * Any real fill starts the 5 s again. The machine of
     * {@link #aMachineRunsFiveSecondsOnItsOwnCharge} gets one real fill of 100 FE through its
     * buffer's {@code fill}, the path of a Nublar generator, after 59 progress ticks, so its 60th
     * working tick is fed and the count starts again after it. It still works at progress 160
     * (60 + 100) and stops at the next tick with {@code NO_POWER}; the buffer holds 6,000 FE plus
     * the fill less 160 base draws. 20 ticks later the progress is still 160.
     */
    public static void anyRealFillStartsTheFiveSecondsAgain(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int stopAt = MID_RUN_TICKS + unpoweredRunTicks(helper);
        int left = TestMachine.ENERGY_CAPACITY_FE + LOOKUP_OFFER_FE - stopAt * baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, MID_RUN_TICKS - 1))
                .thenExecute(() -> helper.assertValueEqual(
                        machine.getEnergyStorage().fill(LOOKUP_OFFER_FE, false), LOOKUP_OFFER_FE,
                        "FE that the real fill put into the buffer"))
                .thenWaitUntil(() -> assertProgress(helper, machine, stopAt))
                .thenExecute(() -> assertStillWorking(helper, machine, "at progress " + stopAt))
                .thenExecuteAfter(1, () -> assertStoppedOnItsOwnCharge(helper, machine, stopAt,
                        left, "one tick after progress " + stopAt))
                .thenExecuteAfter(STOP_WATCH_TICKS, () -> assertStoppedOnItsOwnCharge(helper,
                        machine, stopAt, left, STOP_WATCH_TICKS + " ticks after the stop"))
                .thenSucceed();
    }

    /**
     * Review Focus 8: a simulated fill does not start the 5 s again. Each tick, the test offers
     * 100 FE at the upper cell through the loader's energy lookup with simulate on
     * ({@code IPlatformHelper.insertEnergy}); NeoForge and the Fabric bridge fill the buffer and
     * then set the old value back. The machine of {@link #aMachineRunsFiveSecondsOnItsOwnCharge}
     * still stops one tick after progress 100 with 4,000 FE. Where the lookup reaches Nublar
     * blocks ({@link #energyLookupBridged}), the offers were accepted, so the fill and set back
     * ran.
     */
    public static void aSimulatedFillDoesNotCount(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        int limit = unpoweredRunTicks(helper);
        int left = TestMachine.ENERGY_CAPACITY_FE - limit * baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);
        BlockPos upper = helper.absolutePos(master.above());
        int[] mostAccepted = new int[1];
        helper.onEachTick(() -> mostAccepted[0] = Math.max(mostAccepted[0],
                Services.PLATFORM.insertEnergy(helper.getLevel(), upper, Direction.EAST,
                        LOOKUP_OFFER_FE, true)));

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, limit))
                .thenExecute(() -> assertStillWorking(helper, machine, "at progress " + limit))
                .thenExecuteAfter(1, () -> {
                    assertStoppedOnItsOwnCharge(helper, machine, limit, left,
                            "one tick after progress " + limit);
                    if (energyLookupBridged()) {
                        helper.assertValueEqual(mostAccepted[0], LOOKUP_OFFER_FE,
                                "the most FE that a simulated offer at the upper cell accepted");
                    }
                })
                .thenSucceed();
    }

    /**
     * Review Focus 8: a machine that is fed every tick never stops. A Creative Generator east of
     * the master fills its buffer every tick. The test machine with a full buffer and one
     * cobblestone runs its whole 200-tick job, twice the 5 s, never has {@code NO_POWER}, and
     * makes its stone.
     */
    public static void aFedMachineNeverStops(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        unpoweredRunTicks(helper);
        placeCreativeGenerator(helper, master);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);
        helper.onEachTick(() -> assertIssue(helper, machine, MachineIssue.NO_POWER, false));

        helper.startSequence()
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenSucceed();
    }

    /**
     * An idle machine counts nothing. The test machine with a full buffer stands idle for 200
     * ticks, twice the 5 s. Then it gets one cobblestone and no power: it still works at
     * progress 100 and stops at the next tick with {@code NO_POWER} and 4,000 FE, as a machine
     * that was never idle.
     */
    public static void anIdleMachineCountsNothing(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int limit = unpoweredRunTicks(helper);
        int left = TestMachine.ENERGY_CAPACITY_FE - limit * baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);

        helper.startSequence()
                .thenExecuteAfter(LONG_IDLE_TICKS, () -> {
                    assertProgress(helper, machine, 0);
                    fillInput(machine, 1);
                })
                .thenWaitUntil(() -> assertProgress(helper, machine, limit))
                .thenExecute(() -> assertStillWorking(helper, machine, "at progress " + limit))
                .thenExecuteAfter(1, () -> assertStoppedOnItsOwnCharge(helper, machine, limit,
                        left, "one tick after progress " + limit))
                .thenSucceed();
    }

    /**
     * The count of unfed ticks is saved, so a load gives no new 5 s. The machine of
     * {@link #aMachineRunsFiveSecondsOnItsOwnCharge} runs 60 ticks on its own charge; then its
     * save loads into a new block entity, as a chunk load makes one, which takes its place. The
     * copy runs 40 ticks more: it still works at progress 100 and stops at the next tick with
     * {@code NO_POWER} and 4,000 FE.
     */
    public static void theUnfedCountSurvivesSaveAndLoad(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int limit = unpoweredRunTicks(helper);
        int left = TestMachine.ENERGY_CAPACITY_FE - limit * baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);
        TestMachineBlockEntity[] copy = new TestMachineBlockEntity[1];

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, MID_RUN_TICKS))
                .thenExecute(() -> {
                    copy[0] = savedAndLoaded(helper, machine);
                    helper.getLevel().setBlockEntity(copy[0]);
                })
                .thenWaitUntil(() -> assertProgress(helper, copy[0], limit))
                .thenExecute(() -> assertStillWorking(helper, copy[0], "at progress " + limit))
                .thenExecuteAfter(1, () -> assertStoppedOnItsOwnCharge(helper, copy[0], limit,
                        left, "one tick after progress " + limit))
                .thenSucceed();
    }

    /**
     * Power back starts the machine again. The machine of
     * {@link #aMachineRunsFiveSecondsOnItsOwnCharge} stops one tick after progress 100 and
     * stays stopped for 20 ticks. Then a Creative Generator goes east of the master: the first
     * fill clears {@code NO_POWER}, the machine works again, and its job ends with a stone.
     */
    public static void powerBackStartsTheMachineAgain(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        int limit = unpoweredRunTicks(helper);
        int left = TestMachine.ENERGY_CAPACITY_FE - limit * baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, limit))
                .thenExecuteAfter(1, () -> assertStoppedOnItsOwnCharge(helper, machine, limit,
                        left, "one tick after progress " + limit))
                .thenExecuteAfter(STOP_WATCH_TICKS, () -> {
                    assertStoppedOnItsOwnCharge(helper, machine, limit, left,
                            STOP_WATCH_TICKS + " ticks after the stop");
                    placeCreativeGenerator(helper, master);
                })
                .thenWaitUntil(() -> assertIssue(helper, machine, MachineIssue.NO_POWER, false))
                .thenExecute(() -> helper.assertTrue(machine.isActive(),
                        "the machine with power back does not work"))
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenSucceed();
    }

    /**
     * Plan decision 28: a full buffer never stops a machine. With
     * {@code power.unpowered_run_ticks} at 0, a machine runs only while it is fed. The test
     * machine gets a full buffer, a Creative Generator beside it ({@link #placeCreativeGenerator})
     * and one cobblestone. Its first tick shows no rise, because no fill can land in a full
     * buffer, but a tick that starts with a full buffer never stops it: the 200-tick job ends
     * with a stone, and the machine never has {@code NO_POWER}. Without the rule, that first tick
     * stops the machine for good. Its environment of its own ({@link CommonConfigTestEnvironment})
     * sets the limit to 0 for its batch.
     */
    public static void aFullBufferNeverStopsAFedMachine(GameTestHelper helper) {
        helper.assertValueEqual(NublarConfig.unpoweredRunTicks(), 0,
                "power.unpowered_run_ticks in this test's environment");
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        placeCreativeGenerator(helper, master);
        fillInput(machine, 1);
        helper.onEachTick(() -> assertIssue(helper, machine, MachineIssue.NO_POWER, false));

        helper.startSequence()
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenSucceed();
    }

    /**
     * Plan decision 27: a tick with a draw of 0 takes no charge, so it does not count toward the
     * 5 s. With {@code power.machine_base_draw_fe_per_tick} at 0, the test machine with an empty
     * buffer, one cobblestone and no energy from outside runs its whole 200-tick job, twice the
     * 5 s, never has {@code NO_POWER}, and makes its stone. The buffer is empty, not full, so the
     * full-buffer rule of decision 28 cannot keep the machine going. Its environment of its own
     * ({@link CommonConfigTestEnvironment}) sets the draw to 0 for its batch.
     */
    public static void aMachineThatDrawsNothingNeverStops(GameTestHelper helper) {
        helper.assertValueEqual(NublarConfig.machineBaseDrawFePerTick(), 0,
                "power.machine_base_draw_fe_per_tick in this test's environment");
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        fillInput(machine, 1);
        helper.onEachTick(() -> assertIssue(helper, machine, MachineIssue.NO_POWER, false));

        helper.startSequence()
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenExecute(() -> assertEnergy(helper, machine, 0,
                        "of the machine that draws nothing"))
                .thenSucceed();
    }

    /**
     * Review Focus 4: the buffer empties in the middle of a run. With 5 base draws of energy and
     * one cobblestone, the task reaches 5 progress ticks and the buffer is empty. 40 ticks later
     * the progress is still 5, {@code NO_POWER} is set, and a saved and loaded copy of the machine
     * also has progress 5. The power then comes back: the buffer is filled, and a steady feed
     * ({@link SteadyFeed}) tops it up each tick and meters what the machine takes, since the rest
     * of the run is longer than the 5 s that a machine runs on its own charge. The bit clears in
     * the tick that makes progress 6, the stone appears exactly at progress 200, and the machine
     * has taken one base draw for each of the 195 ticks of progress after the refill.
     */
    public static void noPowerNoProgress(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int draw = baseDraw(helper);
        int runTicks = TestMachineBlockEntity.BASE_RUN_TIME_TICKS;
        machine.getEnergyStorage().setEnergy(POWERED_TICKS * draw);
        fillInput(machine, 1);
        SteadyFeed[] feed = new SteadyFeed[1];

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, POWERED_TICKS))
                .thenExecute(() -> assertEnergy(helper, machine, 0,
                        "at " + POWERED_TICKS + " progress ticks"))
                .thenExecuteAfter(IDLE_TICKS, () -> {
                    assertProgress(helper, machine, POWERED_TICKS);
                    assertIssue(helper, machine, MachineIssue.NO_POWER, true);
                    assertProgress(helper, savedAndLoaded(helper, machine), POWERED_TICKS);
                    machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
                    feed[0] = new SteadyFeed(machine);
                    helper.onEachTick(feed[0]::tick);
                })
                .thenWaitUntil(() -> assertIssue(helper, machine, MachineIssue.NO_POWER, false))
                .thenExecute(() -> assertProgress(helper, machine, POWERED_TICKS + 1))
                .thenWaitUntil(runTicks - (POWERED_TICKS + 1), () -> assertStack(helper,
                        machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 1,
                        "the output slot"))
                .thenExecute(() -> feed[0].assertUsed(helper,
                        (runTicks - POWERED_TICKS) * draw, "when the run ended"))
                .thenSucceed();
    }

    /**
     * A machine with empty input slots runs no recipe lookup: after 100 ticks with empty slots,
     * a full buffer and a Creative Generator beside it ({@link #placeCreativeGenerator}),
     * {@code lookupCalls()} is 0. With one cobblestone in slot 0 for a full run, it is 1.
     */
    public static void emptyMachineRunsNoLookup(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        placeCreativeGenerator(helper, master);

        helper.startSequence()
                .thenExecuteAfter(EMPTY_TICKS, () -> {
                    helper.assertValueEqual(machine.lookupCalls(), 0,
                            "lookups after " + EMPTY_TICKS + " ticks with empty slots");
                    fillInput(machine, 1);
                })
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenExecute(() -> helper.assertValueEqual(machine.lookupCalls(), 1,
                        "lookups after one full run"))
                .thenSucceed();
    }

    /**
     * With 64 stone in the output slot, one cobblestone and a full buffer, 40 ticks make no
     * progress and take no energy: {@code powerDraw()} is 0 and {@code OUTPUT_FULL} is set.
     */
    public static void outputFullStopsTheMachine(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int full = TestMachine.ENERGY_CAPACITY_FE;
        machine.getEnergyStorage().setEnergy(full);
        machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE, 64));
        fillInput(machine, 1);

        helper.runAfterDelay(IDLE_TICKS, () -> {
            assertProgress(helper, machine, 0);
            assertEnergy(helper, machine, full, IDLE_TICKS + " ticks with a full output");
            helper.assertValueEqual(machine.powerDraw(), 0,
                    "powerDraw() of a machine with a full output");
            assertIssue(helper, machine, MachineIssue.OUTPUT_FULL, true);
            helper.succeed();
        });
    }

    /**
     * An assembled machine with a full buffer and no input sends the syncs of its last change
     * within 5 ticks. In the 100 ticks after that, {@code syncsSent()} does not rise, the machine
     * stays powered, and the master's {@code ANIMATED} is false, so the block model draws it.
     */
    public static void idleMachineSendsNoPacketsAndUsesTheStaticModel(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        int[] syncsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    helper.assertTrue(machine.isPowered(), "the machine with a full buffer is not"
                            + " powered");
                    syncsBefore[0] = machine.syncsSent();
                })
                .thenExecuteAfter(IDLE_WATCH_TICKS, () -> {
                    helper.assertValueEqual(machine.syncsSent(), syncsBefore[0],
                            "syncs sent by an idle machine in " + IDLE_WATCH_TICKS + " ticks");
                    helper.assertTrue(machine.isPowered(), "the idle machine lost its power");
                    assertAnimated(helper, master, false, "an idle machine");
                })
                .thenSucceed();
    }

    /**
     * One full 200-tick run, with one cobblestone, a full buffer and a Creative Generator beside
     * the machine ({@link #placeCreativeGenerator}), raises {@code syncsSent()} by 1 to 3 (the
     * start, the finish and the end of the active look), not once per tick. After the active look
     * the master's {@code ANIMATED} is false.
     */
    public static void workingMachineSyncsOnEdgesOnly(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        placeCreativeGenerator(helper, master);
        int[] syncsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    syncsBefore[0] = machine.syncsSent();
                    fillInput(machine, 1);
                })
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenExecuteAfter(MachineBlockEntity.ACTIVE_LOOK_TICKS + SETTLE_TICKS, () -> {
                    int rise = machine.syncsSent() - syncsBefore[0];
                    helper.assertTrue(rise > 0 && rise <= MAX_RUN_SYNCS, "one run raised the"
                            + " syncs sent by " + rise + ", not by 1 to " + MAX_RUN_SYNCS);
                    assertAnimated(helper, master, false, "after the active look");
                })
                .thenSucceed();
    }

    /**
     * After a run with one cobblestone and a Creative Generator beside the machine
     * ({@link #placeCreativeGenerator}), the master's {@code ANIMATED} is still true 59 ticks
     * after the stone appears, and false 61 ticks after it.
     */
    public static void activeLookEndsSixtyTicksAfterWork(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        placeCreativeGenerator(helper, master);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenExecuteAfter(MachineBlockEntity.ACTIVE_LOOK_TICKS - 1,
                        () -> assertAnimated(helper, master, true, "59 ticks after the run"))
                .thenExecuteAfter(2,
                        () -> assertAnimated(helper, master, false, "61 ticks after the run"))
                .thenSucceed();
    }

    /**
     * D434, IF5: every field that a renderer or a screen reads survives the update tag. The test
     * machine holds an iron chip and runs one cobblestone; at 80 progress ticks its buffer is
     * emptied, so {@code NO_POWER} is set and the run stops. A fresh block entity that loads the
     * update tag gives the same {@code isActive}, {@code isPowered}, {@code issueMask},
     * {@code isDark}, tier of each upgrade slot and clock of each task. After a refill, while the
     * run goes on, it does again.
     */
    public static void updateTagRoundTripKeepsEveryRenderedField(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int full = TestMachine.ENERGY_CAPACITY_FE;
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()));
        machine.getEnergyStorage().setEnergy(full);
        fillInput(machine, 1);
        List<Function<MachineBlockEntity, Object>> readers = renderedFields(machine);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, ROUND_TRIP_PROGRESS_TICKS))
                .thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> assertIssue(helper, machine, MachineIssue.NO_POWER, true))
                .thenExecute(() -> {
                    RunClock clock = machine.clock(0);
                    helper.assertTrue(!machine.isActive() && !machine.isPowered()
                                    && !clock.running()
                                    && clock.ticksAtEdge() == ROUND_TRIP_PROGRESS_TICKS,
                            "the machine without power is active " + machine.isActive()
                                    + ", powered " + machine.isPowered() + ", clock " + clock);
                    assertUpdateTagRoundTrip(helper, machine, freshCopy(machine), readers);
                    machine.getEnergyStorage().setEnergy(full);
                })
                .thenWaitUntil(() -> helper.assertTrue(machine.isActive(),
                        "the refilled machine is not active"))
                .thenExecute(() -> {
                    helper.assertTrue(machine.isPowered() && machine.clock(0).running(),
                            "the working machine is powered " + machine.isPowered()
                                    + ", clock " + machine.clock(0));
                    assertUpdateTagRoundTrip(helper, machine, freshCopy(machine), readers);
                })
                .thenSucceed();
    }

    /**
     * With a menu open, at 100 of 200 progress ticks, data slot {@code DATA_FIRST_TASK} reads
     * 500 and {@code DATA_ENERGY_PER_MILLE} reads {@code energy * 1000 / capacity}; the flags slot
     * reads active and powered, and the issues slot 0. The buffer starts at 3,000 of 6,000 FE, so
     * the two per-mille values differ.
     */
    public static void menuProgressIsPerMille(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        baseDraw(helper);
        machine.getEnergyStorage().setEnergy(MENU_TEST_ENERGY_FE);
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, player, machine);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine,
                        TestMachineBlockEntity.BASE_RUN_TIME_TICKS / 2))
                .thenExecute(() -> {
                    helper.assertValueEqual(menu.data(MachineMenu.DATA_FIRST_TASK), 500,
                            "the task's per-mille data slot at 100 of 200 ticks");
                    int energy = machine.getEnergyStorage().getEnergy();
                    helper.assertValueEqual(menu.data(MachineMenu.DATA_ENERGY_PER_MILLE),
                            energy * MachineProgress.FULL / TestMachine.ENERGY_CAPACITY_FE,
                            "the energy per-mille data slot at " + energy + " FE");
                    helper.assertValueEqual(menu.data(MachineMenu.DATA_FLAGS),
                            MachineBlockEntity.FLAG_ACTIVE | MachineBlockEntity.FLAG_POWERED,
                            "the flags data slot of a working machine");
                    helper.assertValueEqual(menu.data(MachineMenu.DATA_ISSUES), 0,
                            "the issues data slot of a working machine");
                })
                .thenSucceed();
    }

    /**
     * The update tag holds sync data only. A machine with 5 cobblestone, a chip, energy and water
     * saves its slots ({@code Items}); its update tag holds no key of its save data, at any depth.
     */
    public static void updateTagHoldsNoSlots(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        fillInput(machine, 5);
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()));
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        machine.getFluidTank().fill(0, Fluids.WATER, FLUID_FILL_MB, false);
        RegistryAccess registries = helper.getLevel().registryAccess();

        CompoundTag save = machine.saveCustomOnly(registries);
        helper.assertTrue(save.contains(ContainerHelper.TAG_ITEMS),
                "the save data holds no slots: " + save);
        CompoundTag update = machine.getUpdateTag(registries);
        for (String key : save.keySet()) {
            helper.assertTrue(!holdsKey(update, key),
                    "the update tag " + update + " holds the save data key " + key);
        }
        helper.succeed();
    }

    /**
     * A real outage: a working machine with one cobblestone, 10 base draws in its buffer and no
     * supply. In the 18 ticks after the buffer runs dry it stays active, has no {@code NO_POWER}
     * and makes no progress; it sends at most one sync per {@code CLOCK_LEAD_LIMIT_TICKS} of
     * clock lead (3), which keeps the shown progress with the counted one, and no more. 22 ticks
     * after, the stall has lasted
     * {@code POWER_STALL_GRACE_TICKS} (20): the machine is not active, {@code NO_POWER} is set,
     * and the progress is still 10.
     */
    public static void anOutageStopsTheMachineAfterTheGrace(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int grace = MachineBlockEntity.POWER_STALL_GRACE_TICKS;
        machine.getEnergyStorage().setEnergy(EARLY_PROGRESS_TICKS * baseDraw(helper));
        fillInput(machine, 1);
        int[] syncsAtOutage = new int[1];

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, EARLY_PROGRESS_TICKS))
                .thenExecute(() -> {
                    assertEnergy(helper, machine, 0, "at " + EARLY_PROGRESS_TICKS
                            + " progress ticks");
                    syncsAtOutage[0] = machine.syncsSent();
                })
                .thenExecuteAfter(grace - GRACE_MARGIN_TICKS, () -> {
                    helper.assertTrue(machine.isActive(), "the machine stopped within the grace");
                    assertIssue(helper, machine, MachineIssue.NO_POWER, false);
                    assertProgress(helper, machine, EARLY_PROGRESS_TICKS);
                    int syncs = machine.syncsSent() - syncsAtOutage[0];
                    int leadSyncs = (grace - GRACE_MARGIN_TICKS)
                            / MachineBlockEntity.CLOCK_LEAD_LIMIT_TICKS;
                    helper.assertTrue(syncs <= leadSyncs, "the stall sent " + syncs
                            + " syncs within the grace, not at most " + leadSyncs);
                })
                .thenExecuteAfter(2 * GRACE_MARGIN_TICKS, () -> {
                    helper.assertTrue(!machine.isActive(), "the machine works after the grace");
                    assertIssue(helper, machine, MachineIssue.NO_POWER, true);
                    assertProgress(helper, machine, EARLY_PROGRESS_TICKS);
                })
                .thenSucceed();
    }

    /**
     * A supply below the draw. The machine holds a diamond chip (50-tick runs), 4 cobblestone and
     * an empty buffer. Each tick a feed fills half its draw through the buffer's {@code fill}, the
     * lower and the upper half in turn, so two ticks pay one draw ({@link HalfPowerFeed}). In 220
     * ticks the machine pays every second tick and finishes 2 runs, half the 4 of a full supply.
     * From its first working tick it stays active and powered with no {@code NO_POWER}, and its
     * synced clock, which the hover box and the status panel show, is never more than
     * {@code CLOCK_LEAD_LIMIT_TICKS} ahead of the counted progress that the menu shows.
     * {@code syncsSent()} rises by at most 25: the start, one per finished run and one per
     * {@code CLOCK_LEAD_LIMIT_TICKS} (5) of lead, which half power builds in 10 ticks. Without the
     * power-stall grace it flips on each tick and syncs about every 3 ticks.
     */
    public static void halfPowerRunsAtHalfSpeedAndSyncsOnEdges(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        baseDraw(helper);
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
        HalfPowerFeed feed = new HalfPowerFeed(helper, machine);
        int leadSyncs = TRICKLE_TICKS / (2 * MachineBlockEntity.CLOCK_LEAD_LIMIT_TICKS);
        int maxSyncs = 1 + TRICKLE_RUNS + leadSyncs;
        int[] syncsBefore = new int[1];
        helper.onEachTick(feed::tick);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    syncsBefore[0] = machine.syncsSent();
                    fillInput(machine, TRICKLE_INPUT);
                })
                .thenExecuteAfter(TRICKLE_TICKS, () -> {
                    assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE,
                            TRICKLE_RUNS, "the output slot after " + TRICKLE_TICKS
                                    + " ticks at half power");
                    helper.assertTrue(feed.firstProblem() == null,
                            "at half power: " + feed.firstProblem());
                    int rise = machine.syncsSent() - syncsBefore[0];
                    helper.assertTrue(rise <= maxSyncs, "half power raised the syncs sent by "
                            + rise + ", not by at most " + maxSyncs);
                })
                .thenSucceed();
    }

    /**
     * Acceptance, "a power loss puffs smoke and shows the dark model" (the flag; the look is the
     * renderer's). A working machine with one cobblestone and 10 base draws in its buffer runs
     * dry; until its power-stall grace ends it sends no puff and is not dark. At the
     * {@code NO_POWER} edge it is dark and has sent 1 puff; 19 ticks later 2, and 20 ticks later 3
     * ({@code POWER_LOSS_PUFFS}), and a fresh block entity loaded from its update tag is dark too.
     * 10 ticks later there is still no fourth puff. After a refill the machine is not dark, has
     * sent exactly one more puff, and its update tag agrees; 20 ticks later still no more.
     */
    public static void powerLossPuffsSmokeAndGoesDark(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int lossPuffs = MachineBlockEntity.POWER_LOSS_PUFFS;
        int lastPuffTicks = (lossPuffs - 1) * MachineBlockEntity.PUFF_INTERVAL_TICKS;
        machine.getEnergyStorage().setEnergy(EARLY_PROGRESS_TICKS * baseDraw(helper));
        fillInput(machine, 1);
        List<Function<MachineBlockEntity, Object>> readers = renderedFields(machine);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, EARLY_PROGRESS_TICKS))
                .thenExecuteAfter(MachineBlockEntity.POWER_STALL_GRACE_TICKS - GRACE_MARGIN_TICKS,
                        () -> assertFault(helper, machine, false, 0, "within the grace"))
                .thenWaitUntil(() -> helper.assertTrue(machine.isDark(),
                        "the machine without power is not dark"))
                .thenExecute(() -> assertFault(helper, machine, true, 1, "at the power loss"))
                .thenExecuteAfter(lastPuffTicks - 1, () -> assertFault(helper, machine, true,
                        lossPuffs - 1, (lastPuffTicks - 1) + " ticks after the power loss"))
                .thenExecuteAfter(1, () -> {
                    assertFault(helper, machine, true, lossPuffs,
                            lastPuffTicks + " ticks after the power loss");
                    TestMachineBlockEntity copy = freshCopy(machine);
                    assertUpdateTagRoundTrip(helper, machine, copy, readers);
                    helper.assertTrue(copy.isDark(), "the copy loaded from the update tag of the"
                            + " machine without power is not dark");
                })
                .thenExecuteAfter(MachineBlockEntity.PUFF_INTERVAL_TICKS, () -> {
                    assertFault(helper, machine, true, lossPuffs, "after the last loss puff");
                    machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
                })
                .thenWaitUntil(() -> helper.assertTrue(!machine.isDark(),
                        "the refilled machine is still dark"))
                .thenExecute(() -> {
                    assertFault(helper, machine, false, lossPuffs + 1, "when the power is back");
                    assertUpdateTagRoundTrip(helper, machine, freshCopy(machine), readers);
                })
                .thenExecuteAfter(2 * MachineBlockEntity.PUFF_INTERVAL_TICKS,
                        () -> assertFault(helper, machine, false, lossPuffs + 1,
                                "while the refilled machine works"))
                .thenSucceed();
    }

    /**
     * Acceptance, "a machine plays a start event on the work edge ... no sound packet goes out
     * while state is steady". One full 200-tick run with a full buffer and a Creative Generator
     * beside the machine ({@link #placeCreativeGenerator}): at progress 2 the start sound has
     * played once; at progress 199 still once, and no other sound has played; after the run the
     * finished sound has played once. Then a power loss: once the machine has stopped, the
     * generator goes, and 10 base draws and one more cobblestone start a second run (start 2),
     * which runs dry; at the {@code NO_POWER} edge the power-down sound has played once, and 20
     * ticks later still once. (A cobblestone put in before the machine stops would continue the
     * work with no new start sound.)
     */
    public static void soundsPlayOnEdgesOnly(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        int draw = baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        placeCreativeGenerator(helper, master);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, SOUND_WATCH_FROM_TICKS))
                .thenExecute(() -> assertSounds(helper, machine, 1, 0, 0,
                        "at progress " + SOUND_WATCH_FROM_TICKS))
                .thenWaitUntil(() -> assertProgress(helper, machine,
                        TestMachineBlockEntity.BASE_RUN_TIME_TICKS - 1))
                .thenExecute(() -> assertSounds(helper, machine, 1, 0, 0,
                        "at progress " + (TestMachineBlockEntity.BASE_RUN_TIME_TICKS - 1)))
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenExecute(() -> assertSounds(helper, machine, 1, 1, 0, "after the run"))
                .thenWaitUntil(() -> helper.assertTrue(!machine.isActive(),
                        "the machine with no input still works"))
                .thenExecute(() -> {
                    assertSounds(helper, machine, 1, 1, 0, "when the machine stopped");
                    helper.setBlock(master.east(), Blocks.AIR);
                    machine.getEnergyStorage().setEnergy(EARLY_PROGRESS_TICKS * draw);
                    fillInput(machine, 1);
                })
                .thenWaitUntil(() -> helper.assertTrue(machine.isDark(),
                        "the machine without power is not dark"))
                .thenExecute(() -> assertSounds(helper, machine, 2, 1, 1, "at the power loss"))
                .thenExecuteAfter(2 * MachineBlockEntity.PUFF_INTERVAL_TICKS,
                        () -> assertSounds(helper, machine, 2, 1, 1, "while the machine is dark"))
                .thenSucceed();
    }

    /**
     * The server half of "the open screen narrates a fault bit's reason". A machine with 64
     * stone in its output, one cobblestone and a full buffer, with a menu open: the menu's
     * {@code DATA_ISSUES} slot gets the {@code OUTPUT_FULL} bit, and {@code MachineIssue.top} of
     * it is {@code OUTPUT_FULL}.
     */
    public static void faultBitShowsInTheMenu(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE, 64));
        fillInput(machine, 1);
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, player, machine);
        int outputFull = 1 << MachineIssue.OUTPUT_FULL.bit();

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        (menu.data(MachineMenu.DATA_ISSUES) & outputFull) != 0,
                        "the issues data slot " + menu.data(MachineMenu.DATA_ISSUES)
                                + " has no OUTPUT_FULL bit"))
                .thenExecute(() -> helper.assertValueEqual(
                        MachineIssue.top(menu.data(MachineMenu.DATA_ISSUES)),
                        MachineIssue.OUTPUT_FULL, "the top issue of the issues data slot"))
                .thenSucceed();
    }

    /**
     * A task that starts at a progress does only the rest of its run. A run of 100 ticks that
     * starts at 60 shows 60 at once and 61 after its first paid tick; 39 ticks later the stone is
     * there, and the machine has taken 40 base draws.
     */
    public static void aTestMachineTaskStartedAtAProgressFinishesAfterTheRestOfItsRun(
            GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int left = TestMachine.ENERGY_CAPACITY_FE - 40 * baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        machine.setRunTicks(100);
        fillInput(machine, 1);
        machine.startRunAt(60);
        assertProgress(helper, machine, 60);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, 61))
                .thenExecute(() -> helper.assertValueEqual(machine.clock(0).ticksAtEdge(), 61,
                        "the synced clock of the run at its first paid tick"))
                .thenWaitUntil(39, () -> assertStack(helper,
                        machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 1,
                        "the output slot"))
                .thenExecute(() -> assertEnergy(helper, machine, left, "when the run ended"))
                .thenSucceed();
    }

    /**
     * The machine hears its task advance once in each paid tick, also in the last one, right
     * before the progress rises. A run of 5 ticks with a full buffer: each tick gives one call for
     * task 0, and the calls see the progress 0, 1, 2, 3 and 4, the last one in the tick in which
     * the stone appears. The edge check of each tick sees the call of that tick. With no input
     * left, no call comes in the 20 ticks after.
     */
    public static void aTestMachineHearsEachTaskAdvanceOnceOnAPaidTickAlsoOnTheLastOne(
            GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        machine.setRunTicks(5);
        fillInput(machine, 1);

        GameTestSequence sequence = helper.startSequence();
        for (int progress = 1; progress <= 4; progress++) {
            int done = progress;
            sequence.thenWaitUntil(() -> assertProgress(helper, machine, done))
                    .thenExecute(() -> assertAdvances(helper, machine, done,
                            "at progress " + done));
        }
        sequence.thenWaitUntil(1, () -> assertStack(helper,
                        machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 1,
                        "the output slot"))
                .thenExecute(() -> assertAdvances(helper, machine, 5, "when the run ended"))
                .thenExecuteAfter(20, () -> assertAdvances(helper, machine, 5, "after the run"))
                .thenSucceed();
    }

    /**
     * No call comes in an unpaid tick. A machine with 5 calls at progress 5 loses its whole
     * buffer: 18 ticks later it is still active, within the power-stall grace, with 5 calls; 22
     * ticks after the loss it has stopped with {@code NO_POWER}, and 20 ticks later there are
     * still 5.
     */
    public static void aTestMachineHearsNoAdvanceInAnUnpaidTick(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        baseDraw(helper);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, 5))
                .thenExecute(() -> {
                    assertAdvances(helper, machine, 5, "while the buffer pays");
                    machine.getEnergyStorage().setEnergy(0);
                })
                .thenExecuteAfter(18, () -> {
                    assertStillWorking(helper, machine, "within the grace");
                    assertAdvances(helper, machine, 5, "within the grace");
                })
                .thenExecuteAfter(4, () -> {
                    helper.assertTrue(!machine.isActive(), "the machine works after the grace");
                    assertIssue(helper, machine, MachineIssue.NO_POWER, true);
                    assertAdvances(helper, machine, 5, "after the grace");
                })
                .thenExecuteAfter(20, () -> assertAdvances(helper, machine, 5,
                        "while the machine has no power"))
                .thenSucceed();
    }

    /**
     * A supply that comes and goes gives a call only in the ticks that it pays. Every third tick
     * one base draw goes into the empty buffer, 10 times in all. 40 ticks after the start the
     * machine has made 10 ticks of progress and heard 10 calls, although it was active all the
     * time from its first paid tick.
     */
    public static void aTestMachineWithAnIntermittentSupplyHearsOnlyThePaidTicks(
            GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int draw = baseDraw(helper);
        fillInput(machine, 1);
        int[] ticks = new int[1];
        helper.onEachTick(() -> {
            ticks[0]++;
            if (ticks[0] <= 30 && ticks[0] % 3 == 0) {
                machine.getEnergyStorage().fill(draw, false);
            }
        });

        helper.startSequence()
                .thenWaitUntil(() -> assertAdvances(helper, machine, 1, "at the first supply"))
                .thenExecuteFor(20, () -> assertStillWorking(helper, machine,
                        "between two supplies"))
                .thenWaitUntil(() -> helper.assertTrue(ticks[0] > 40, "the supply still runs"))
                .thenExecute(() -> {
                    assertAdvances(helper, machine, 10, "after 10 supplies");
                    assertProgress(helper, machine, 10);
                    assertStillWorking(helper, machine, "10 ticks after the last supply");
                })
                .thenSucceed();
    }

    /**
     * A machine that asks for ticks gets one edge check on each tick, and one that does not gets
     * none, with and without a static model. Two idle test machines, the second with no static
     * model, ask: 40 ticks give each 40 edge checks. They ask no more: 40 ticks give none. In all
     * that time they send no sync, and their look stays: the block model draws the first one, the
     * renderer the second.
     */
    public static void aTestMachineThatNeedsATickGetsAnEdgeCheckOnEachTickAndElseNone(
            GameTestHelper helper) {
        BlockPos withModel = new BlockPos(3, FLOOR_Y, 3);
        BlockPos withoutModel = new BlockPos(9, FLOOR_Y, 3);
        TestMachineBlockEntity still = assemble(helper, withModel);
        TestMachineBlockEntity rendered = assemble(helper, withoutModel);
        rendered.dropStaticModel();
        EdgeCheckWatch stillWatch =
                new EdgeCheckWatch(helper, still, "the machine with a static model");
        EdgeCheckWatch renderedWatch =
                new EdgeCheckWatch(helper, rendered, "the machine with no static model");

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    stillWatch.askForTicks(true);
                    renderedWatch.askForTicks(true);
                })
                .thenExecuteAfter(1, () -> {
                    stillWatch.start();
                    renderedWatch.start();
                })
                .thenExecuteAfter(40, () -> {
                    stillWatch.assertChecks(40, "while it asks for ticks");
                    renderedWatch.assertChecks(40, "while it asks for ticks");
                    assertAnimated(helper, withModel, false, "with a static model");
                    assertAnimated(helper, withoutModel, true, "with no static model");
                    stillWatch.askForTicks(false);
                    renderedWatch.askForTicks(false);
                })
                .thenExecuteAfter(1, () -> {
                    stillWatch.start();
                    renderedWatch.start();
                })
                .thenExecuteAfter(40, () -> {
                    stillWatch.assertChecks(0, "after it asked");
                    renderedWatch.assertChecks(0, "after it asked");
                })
                .thenSucceed();
    }

    /**
     * A machine sets a value of its own on its block state, and only a change of it is a block
     * change. The lamp of the test machine's own block is off and gives no light by default.
     * Switched on in a machine with power, it is lit one tick later, with one sync. In 20 ticks
     * with an edge check each, no sync goes out. The buffer empties: the lamp goes out in the tick
     * in which the power flag falls, with the one sync of that flag.
     */
    public static void aTestMachineAdjustsItsLookStateOnlyOnAChange(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        int[] checks = new int[1];
        int[] syncs = new int[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    assertLamp(helper, master, false, "by default");
                    syncs[0] = machine.syncsSent();
                    machine.setLamp(true);
                    machine.askForTicks(true);
                })
                .thenExecuteAfter(1, () -> {
                    assertLamp(helper, master, true, "one tick after it was switched on");
                    helper.assertValueEqual(machine.syncsSent() - syncs[0], 1,
                            "syncs of the lamp that goes on");
                    checks[0] = machine.edgeChecks();
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(machine.edgeChecks() - checks[0], 20,
                            "edge checks in 20 steady ticks");
                    helper.assertValueEqual(machine.syncsSent() - syncs[0], 1,
                            "syncs after 20 steady ticks");
                    machine.getEnergyStorage().setEnergy(0);
                })
                .thenExecuteAfter(1, () -> {
                    helper.assertTrue(!machine.isPowered(), "the empty machine is powered");
                    assertLamp(helper, master, false, "in the tick of the power loss");
                    helper.assertValueEqual(machine.syncsSent() - syncs[0], 2,
                            "syncs after the power loss");
                })
                .thenSucceed();
    }

    /**
     * Puts the player on the floor south of the cell {@code southOf}, so that its eyes are
     * {@code blocks} from the centre of the cell {@code target}, and checks that distance.
     */
    public static void standWithEyesAt(GameTestHelper helper, Player player, BlockPos southOf,
            BlockPos target, double blocks) {
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(southOf));
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(target));
        player.snapTo(feet.x, feet.y, feet.z);
        double dx = feet.x - centre.x;
        double dy = player.getEyeY() - centre.y;
        double dz = Math.sqrt(blocks * blocks - dx * dx - dy * dy);
        player.snapTo(feet.x, feet.y, centre.z + dz);
        double distance = player.getEyePosition().distanceTo(centre);
        helper.assertTrue(Math.abs(distance - blocks) < DISTANCE_TOLERANCE,
                "the player's eyes are " + distance + " blocks from " + target + ", not " + blocks);
    }

    /**
     * Checks that every field a client draws or shows survives the update tag. It writes
     * {@code filled.getUpdateTag}, loads it into {@code fresh} the way a client loads a block
     * entity packet ({@code loadWithComponents}), and fails the test when a reader gives another
     * value for the two. Each machine package calls it with its own block entity and readers.
     *
     * @param helper  the test's helper
     * @param filled  the machine whose update tag is written; it is not changed
     * @param fresh   a second block entity of the same machine, in no level, that loads the tag
     * @param readers each gives one field that a renderer or screen reads; values are compared
     *                with {@code Objects.equals}
     */
    public static void assertUpdateTagRoundTrip(GameTestHelper helper, MachineBlockEntity filled,
            MachineBlockEntity fresh, List<Function<MachineBlockEntity, Object>> readers) {
        helper.assertTrue(filled != fresh, "the update tag round trip needs a second block entity");
        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag tag = filled.getUpdateTag(registries);
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(fresh.problemPath(), Constants.LOG)) {
            fresh.loadWithComponents(TagValueInput.create(reporter, registries, tag));
        }
        for (int i = 0; i < readers.size(); i++) {
            Object expected = readers.get(i).apply(filled);
            Object loaded = readers.get(i).apply(fresh);
            helper.assertTrue(Objects.equals(expected, loaded), "update tag reader " + i
                    + ": the machine gives " + expected + ", the copy loaded from its update tag"
                    + " gives " + loaded + "; tag " + tag);
        }
    }

    /**
     * Returns the test machine's readers for {@link #assertUpdateTagRoundTrip}:
     * {@code isActive}, {@code isPowered}, {@code issueMask}, {@code isDark}, the tier of each
     * upgrade slot and the clock of each task.
     */
    private static List<Function<MachineBlockEntity, Object>> renderedFields(
            TestMachineBlockEntity machine) {
        List<Function<MachineBlockEntity, Object>> readers = new ArrayList<>();
        readers.add(MachineBlockEntity::isActive);
        readers.add(MachineBlockEntity::isPowered);
        readers.add(MachineBlockEntity::issueMask);
        readers.add(MachineBlockEntity::isDark);
        for (int i = 0; i < machine.definition().upgrades().size(); i++) {
            int upgradeSlot = i;
            readers.add(loaded -> loaded.tier(upgradeSlot));
        }
        for (int i = 0; i < machine.tasks().size(); i++) {
            int task = i;
            readers.add(loaded -> loaded.clock(task));
        }
        return readers;
    }

    /** Returns a new test machine block entity at the machine's position, in no level. */
    static TestMachineBlockEntity freshCopy(TestMachineBlockEntity machine) {
        return new TestMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
    }

    /** Returns true when the tag, or a compound or a list of compounds in it, holds the key. */
    static boolean holdsKey(Tag tag, String key) {
        if (tag instanceof CompoundTag compound) {
            if (compound.contains(key)) {
                return true;
            }
            for (String name : compound.keySet()) {
                if (holdsKey(compound.get(name), key)) {
                    return true;
                }
            }
        } else if (tag instanceof ListTag list) {
            for (Tag element : list) {
                if (holdsKey(element, key)) {
                    return true;
                }
            }
        }
        return false;
    }

    static void assertAnimated(GameTestHelper helper, BlockPos master, boolean animated,
            String when) {
        helper.assertValueEqual(helper.getBlockState(master).getValue(MachineBlock.ANIMATED),
                animated, "ANIMATED of the master " + when);
    }

    /**
     * Returns the base draw of the config ({@code power.machine_base_draw_fe_per_tick}). The
     * power tests need it above 0, and one base-tier run must fit in the test machine's buffer.
     */
    static int baseDraw(GameTestHelper helper) {
        int draw = NublarConfig.machineBaseDrawFePerTick();
        helper.assertTrue(draw > 0
                        && draw * TestMachineBlockEntity.BASE_RUN_TIME_TICKS
                                <= TestMachine.ENERGY_CAPACITY_FE,
                "the base draw " + draw + " FE per tick leaves the power tests nothing to check");
        return draw;
    }

    /**
     * Returns the ticks that a machine runs on its own charge
     * ({@code power.unpowered_run_ticks}). The five-second tests need more than
     * {@link #MID_RUN_TICKS}, and less than one base-tier run with those ticks added, so that each
     * of their runs stops before its stone.
     */
    static int unpoweredRunTicks(GameTestHelper helper) {
        int ticks = NublarConfig.unpoweredRunTicks();
        helper.assertTrue(ticks > MID_RUN_TICKS
                        && MID_RUN_TICKS + ticks < TestMachineBlockEntity.BASE_RUN_TIME_TICKS,
                "the unpowered run of " + ticks + " ticks leaves the five-second tests nothing to"
                        + " check");
        return ticks;
    }

    /**
     * Returns true when the loader's energy lookup ({@code IPlatformHelper.insertEnergy}) reaches
     * Nublar blocks: always on NeoForge, and on Fabric while
     * {@code power.team_reborn_energy_bridge} is on.
     */
    static boolean energyLookupBridged() {
        return !FABRIC.equals(Services.PLATFORM.getPlatformName())
                || NublarConfig.teamRebornEnergyBridge();
    }

    /** Returns a copy of the machine, saved and loaded as a chunk does; it is in no level. */
    static TestMachineBlockEntity savedAndLoaded(GameTestHelper helper,
            TestMachineBlockEntity machine) {
        ServerLevel level = helper.getLevel();
        BlockEntity loaded = BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(),
                machine.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        if (!(loaded instanceof TestMachineBlockEntity copy)) {
            throw helper.assertionException(Component.literal("the save loaded as " + loaded));
        }
        return copy;
    }

    static void assertEnergy(GameTestHelper helper, TestMachineBlockEntity machine,
            int expected, String when) {
        helper.assertValueEqual(machine.getEnergyStorage().getEnergy(), expected,
                "FE in the buffer " + when);
    }

    static void assertProgress(GameTestHelper helper, TestMachineBlockEntity machine,
            int expected) {
        helper.assertValueEqual(machine.tasks().getFirst().progressTicks(), expected,
                "progress ticks of the test machine's task");
    }

    /**
     * Checks how many times the test machine heard its task advance in a run that began at 0,
     * and that its last edge check saw all of them. The last call was for task 0 and saw the
     * progress of the ticks before it: one less than the calls.
     */
    private static void assertAdvances(GameTestHelper helper, TestMachineBlockEntity machine,
            int expected, String when) {
        helper.assertValueEqual(machine.advances(), expected, "advances heard " + when);
        helper.assertValueEqual(machine.advancesAtEdgeCheck(), expected,
                "advances that the last edge check saw " + when);
        helper.assertValueEqual(machine.lastAdvancedTask(), 0,
                "the task index of the last advance " + when);
        helper.assertValueEqual(machine.progressAtLastAdvance(), expected - 1,
                "the progress that the last advance saw " + when);
    }

    /** Checks the lamp value of the test machine's block state and the light of that state. */
    private static void assertLamp(GameTestHelper helper, BlockPos master, boolean lit,
            String when) {
        helper.assertValueEqual(
                helper.getBlockState(master).getValue(TestMachineInit.LampBlock.LAMP), lit,
                "the lamp of the test machine " + when);
        helper.assertValueEqual(helper.getLevel().getLightEmission(helper.absolutePos(master)),
                lit ? 12 : 0, "the light of the test machine " + when);
    }

    /** Checks the dark flag and the puffs that the test machine has sent. */
    static void assertFault(GameTestHelper helper, TestMachineBlockEntity machine,
            boolean dark, int puffs, String when) {
        helper.assertTrue(machine.isDark() == dark, "the machine is " + (dark ? "not " : "")
                + "dark " + when);
        helper.assertValueEqual(machine.puffs(), puffs, "fault smoke puffs " + when);
    }

    /** Checks how many times the test machine played each of its state sounds. */
    static void assertSounds(GameTestHelper helper, TestMachineBlockEntity machine,
            int start, int finished, int powerDown, String when) {
        helper.assertTrue(machine.startSounds() == start
                        && machine.finishedSounds() == finished
                        && machine.powerDownSounds() == powerDown,
                "sounds " + when + ": start " + machine.startSounds() + ", finished "
                        + machine.finishedSounds() + ", power down " + machine.powerDownSounds()
                        + "; expected " + start + ", " + finished + ", " + powerDown);
    }

    private static void assertIssue(GameTestHelper helper, TestMachineBlockEntity machine,
            MachineIssue issue, boolean set) {
        boolean isSet = (machine.issueMask() & (1 << issue.bit())) != 0;
        helper.assertTrue(isSet == set, issue + (set ? " is not set" : " is set")
                + " in the issue mask " + Integer.toBinaryString(machine.issueMask()));
    }

    /** Checks a machine that still runs: it is active and has no {@code NO_POWER}. */
    private static void assertStillWorking(GameTestHelper helper, TestMachineBlockEntity machine,
            String when) {
        helper.assertTrue(machine.isActive(), "the machine does not work " + when);
        assertIssue(helper, machine, MachineIssue.NO_POWER, false);
    }

    /**
     * Checks a machine that the five-second rule stopped: it is not active, {@code NO_POWER} is
     * set, its progress is {@code progress}, its output slot is empty and its buffer holds
     * {@code energy}.
     */
    private static void assertStoppedOnItsOwnCharge(GameTestHelper helper,
            TestMachineBlockEntity machine, int progress, int energy, String when) {
        helper.assertTrue(!machine.isActive(), "the machine works " + when);
        assertIssue(helper, machine, MachineIssue.NO_POWER, true);
        assertProgress(helper, machine, progress);
        helper.assertTrue(machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                "the output slot holds " + machine.getItem(TestMachine.SLOT_OUTPUT) + " " + when);
        assertEnergy(helper, machine, energy, when);
    }

    /**
     * Places a hopper that points to {@code facing} and returns its block entity. A hopper in the
     * floor layer points to the side, at a floor block, so it keeps what it pulls.
     */
    public static HopperBlockEntity placeHopper(GameTestHelper helper, BlockPos pos,
            Direction facing) {
        helper.setBlock(pos,
                Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        return helper.getBlockEntity(pos, HopperBlockEntity.class);
    }

    /**
     * Uses the player's main hand item on a block as {@code ServerPlayerGameMode.useItemOn} does
     * for a player who does not sneak: the block's {@code useItemOn}, then its
     * {@code useWithoutItem} when it asks for an empty hand, then the item's {@code useOn}.
     */
    static InteractionResult use(GameTestHelper helper, Player player, BlockPos pos,
            Direction face) {
        return useHand(helper, player, InteractionHand.MAIN_HAND, hitOn(helper, pos, face));
    }

    /**
     * Uses the main hand, then the off hand when the main hand's use neither succeeded nor
     * failed, as the client does for a click on a block.
     */
    private static void useWithBothHands(GameTestHelper helper, Player player, BlockPos pos,
            Direction face) {
        BlockHitResult hit = hitOn(helper, pos, face);
        for (InteractionHand hand : InteractionHand.values()) {
            InteractionResult result = useHand(helper, player, hand, hit);
            if (result.consumesAction() || result instanceof InteractionResult.Fail) {
                return;
            }
        }
    }

    /**
     * Uses one hand's item on the hit block as {@code ServerPlayerGameMode.useItemOn} does for a
     * player who does not sneak; only the main hand gets the block's {@code useWithoutItem}.
     */
    private static InteractionResult useHand(GameTestHelper helper, Player player,
            InteractionHand hand, BlockHitResult hit) {
        BlockState state = helper.getLevel().getBlockState(hit.getBlockPos());
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = state.useItemOn(stack, helper.getLevel(), player, hand, hit);
        if (result.consumesAction()) {
            return result;
        }
        if (result instanceof InteractionResult.TryEmptyHandInteraction
                && hand == InteractionHand.MAIN_HAND) {
            InteractionResult withoutItem = state.useWithoutItem(helper.getLevel(), player, hit);
            if (withoutItem.consumesAction()) {
                return withoutItem;
            }
        }
        if (stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        return stack.useOn(new UseOnContext(player, hand, hit));
    }

    /** Returns a hit on the middle of the given face of a block. */
    private static BlockHitResult hitOn(GameTestHelper helper, BlockPos pos, Direction face) {
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 hitPoint = Vec3.atCenterOf(absolute).relative(face, 0.5);
        return new BlockHitResult(hitPoint, face, absolute, false);
    }

    /**
     * Makes a survival mock server player that can have a menu open, standing 2 blocks from the
     * cell {@code near}. {@code GameTestHelper}'s mock server player has no connection, and
     * opening or closing a menu or showing a message sends a packet; this player's connection
     * keeps the packets instead ({@link RecordingPacketListener}). The player is in no level and
     * no player list, so it ticks only when a test calls its {@code tick()}, which runs the
     * game's own check of the open menu.
     */
    public static ServerPlayer makeMenuPlayer(GameTestHelper helper, BlockPos near) {
        return makeMenuPlayer(helper, near, GameType.SURVIVAL);
    }

    /** As {@link #makeMenuPlayer(GameTestHelper, BlockPos)}, in a game mode that stays. */
    public static ServerPlayer makeMenuPlayer(
            GameTestHelper helper, BlockPos near, GameType gameType) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(gameType);
        // The listener's constructor sets itself as the player's connection.
        new RecordingPacketListener(helper.getLevel().getServer(), player);
        standAt(helper, player, near, START_BLOCKS);
        return player;
    }

    /** Puts the player on the floor, {@code blocks} blocks south of the cell's centre. */
    public static void standAt(GameTestHelper helper, Player player, BlockPos cell, int blocks) {
        Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(cell));
        player.snapTo(centre.x, centre.y, centre.z + blocks);
    }

    static TestMachineMenu assertMenuOpen(GameTestHelper helper, Player player,
            TestMachineBlockEntity machine) {
        if (!(player.containerMenu instanceof TestMachineMenu menu)) {
            throw helper.assertionException(Component.literal("the player's open menu is "
                    + player.containerMenu + ", not the test machine's"));
        }
        helper.assertTrue(menu.machine() == machine, "the open menu belongs to the machine at "
                + menu.machine().getBlockPos() + ", not to the master at "
                + machine.getBlockPos());
        return menu;
    }

    private static void assertMenuClosed(GameTestHelper helper, Player player, String when) {
        helper.assertTrue(player.containerMenu == player.inventoryMenu,
                "the menu " + player.containerMenu + " is still open " + when);
    }

    static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count,
            String what) {
        helper.assertTrue(stack.is(item) && stack.getCount() == count,
                what + " holds " + stack + ", not " + count + " " + item);
    }

    /**
     * Counts the "Add the &lt;part&gt; first" messages above the hotbar that a menu player got
     * and that name {@code part}.
     */
    private static int partFirstMessages(ServerPlayer player, Item part) {
        int count = 0;
        for (Packet<?> packet : ((RecordingPacketListener) player.connection).sent()) {
            if (packet instanceof ClientboundSystemChatPacket chat && chat.overlay()
                    && isPartFirst(chat.content(), part)) {
                count++;
            }
        }
        return count;
    }

    /** Returns the last message above the hotbar that a menu player got, or null for none. */
    private static @Nullable Component lastOverlayMessage(ServerPlayer player) {
        Component last = null;
        for (Packet<?> packet : ((RecordingPacketListener) player.connection).sent()) {
            if (packet instanceof ClientboundSystemChatPacket chat && chat.overlay()) {
                last = chat.content();
            }
        }
        return last;
    }

    private static boolean isPartFirst(Component message, Item part) {
        return message.getContents() instanceof TranslatableContents text
                && text.getKey().equals(MachineBlock.PART_FIRST_KEY)
                && text.getArgs().length == 1
                && text.getArgs()[0] instanceof Component name
                && name.getContents() instanceof TranslatableContents partName
                && partName.getKey().equals(part.getDescriptionId() + ".short");
    }

    /** Places only the base of a test machine, with its master at {@code master}. */
    static void placeBase(GameTestHelper helper, BlockPos master) {
        Player builder = helper.makeMockPlayer(GameType.SURVIVAL);
        builder.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(baseItem()));
        use(helper, builder, master.below(), Direction.UP);
        assertParts(helper, master, 1);
    }

    /**
     * Builds an assembled test machine with its master at {@code master}: a survival player uses
     * a {@code base} on the floor below and a {@code top} on the master cell.
     */
    static TestMachineBlockEntity assemble(GameTestHelper helper, BlockPos master) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(baseItem()));
        use(helper, player, master.below(), Direction.UP);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));
        use(helper, player, master, Direction.UP);
        assertParts(helper, master, 3);
        return machineAt(helper, master);
    }

    /** Returns the test machine block entity of the master cell {@code master}. */
    static TestMachineBlockEntity machineAt(GameTestHelper helper, BlockPos master) {
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(master));
        if (!(blockEntity instanceof TestMachineBlockEntity machine)) {
            throw helper.assertionException(Component.literal(
                    "no test machine block entity at " + master + ", found " + blockEntity));
        }
        return machine;
    }

    /** Breaks a block as a mock server player of {@code gameType}, through its game mode. */
    static void breakAs(GameTestHelper helper, GameType gameType, BlockPos pos) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(gameType);
        player.gameMode.destroyBlock(helper.absolutePos(pos));
    }

    static void fillInput(TestMachineBlockEntity machine, int count) {
        machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, count));
    }

    /**
     * Places a Creative Generator east of the master cell {@code master}. It fills the machine's
     * buffer every tick, so the machine never runs on its own charge and a whole 200-tick job
     * ends.
     */
    static void placeCreativeGenerator(GameTestHelper helper, BlockPos master) {
        helper.setBlock(master.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
    }

    static void assertParts(GameTestHelper helper, BlockPos master, int parts) {
        BlockState state = helper.getBlockState(master);
        helper.assertTrue(state.getBlock() instanceof MachineBlock,
                "no machine master at " + master + ", found " + state);
        helper.assertValueEqual(state.getValue(MachineBlock.PARTS), parts,
                "PARTS of the machine at " + master);
    }

    static void assertMachineGone(GameTestHelper helper, BlockPos master) {
        helper.assertBlockPresent(Blocks.AIR, master);
        helper.assertBlockPresent(Blocks.AIR, master.above());
    }

    static void assertDrops(GameTestHelper helper, BlockPos master, int cobblestone,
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

    static Item topItem() {
        return TestMachineInit.MACHINE.partItems().get(TestMachine.TOP).get();
    }

    static Item ironChip() {
        return ItemInit.IRON_COMPUTER_CHIP.get();
    }

    /**
     * The half-power feed of {@code halfPowerRunsAtHalfSpeedAndSyncsOnEdges}, once per tick: it
     * fills half the machine's draw, the lower and the upper half in turn, and keeps the first
     * problem that it sees once the machine works. A problem is a flip of the steady state
     * (active and powered with no {@code NO_POWER}) or a synced clock that runs more than
     * {@code CLOCK_LEAD_LIMIT_TICKS} ahead of the counted progress.
     */
    private static final class HalfPowerFeed {
        private static final int NO_POWER = 1 << MachineIssue.NO_POWER.bit();

        private final GameTestHelper helper;
        private final TestMachineBlockEntity machine;
        private int feeds;
        private boolean started;
        private @Nullable String firstProblem;

        HalfPowerFeed(GameTestHelper helper, TestMachineBlockEntity machine) {
            this.helper = helper;
            this.machine = machine;
        }

        /** Feeds this tick's half draw and checks the machine. */
        void tick() {
            int draw = this.machine.powerDraw();
            int half = this.feeds++ % 2 == 0 ? draw / 2 : draw - draw / 2;
            this.machine.getEnergyStorage().fill(half, false);
            this.started |= this.machine.isActive();
            if (!this.started || this.firstProblem != null) {
                return;
            }
            boolean steady = this.machine.isActive() && this.machine.isPowered()
                    && (this.machine.issueMask() & NO_POWER) == 0;
            int lead = this.machine.clock(0).ticksAt(this.helper.getLevel().getGameTime())
                    - this.machine.tasks().getFirst().progressTicks();
            if (!steady) {
                this.firstProblem = "it flipped: active " + this.machine.isActive()
                        + ", powered " + this.machine.isPowered() + ", issues "
                        + this.machine.issueMask();
            } else if (lead > MachineBlockEntity.CLOCK_LEAD_LIMIT_TICKS) {
                this.firstProblem = "the synced clock ran " + lead
                        + " ticks ahead of the counted progress";
            }
        }

        /** Returns the first problem seen, or null when there was none. */
        @Nullable String firstProblem() {
            return this.firstProblem;
        }
    }

    /**
     * Counts the edge checks of one test machine from {@link #start} on, and checks that the
     * machine sent no sync since it was first told to ask for ticks.
     */
    private static final class EdgeCheckWatch {
        private static final int NOT_ASKED = -1;

        private final GameTestHelper helper;
        private final TestMachineBlockEntity machine;
        private final String name;
        private int checksAtStart;
        private int syncsBefore = NOT_ASKED;

        EdgeCheckWatch(GameTestHelper helper, TestMachineBlockEntity machine, String name) {
            this.helper = helper;
            this.machine = machine;
            this.name = name;
        }

        /** Tells the machine whether to ask for ticks. */
        void askForTicks(boolean asks) {
            if (this.syncsBefore == NOT_ASKED) {
                this.syncsBefore = this.machine.syncsSent();
            }
            this.machine.askForTicks(asks);
        }

        /** Counts from now on. */
        void start() {
            this.checksAtStart = this.machine.edgeChecks();
        }

        /** Checks the edge checks since the start, and that no sync went out. */
        void assertChecks(int expected, String when) {
            this.helper.assertValueEqual(this.machine.edgeChecks() - this.checksAtStart, expected,
                    "edge checks of " + this.name + " " + when);
            this.helper.assertValueEqual(this.machine.syncsSent(), this.syncsBefore,
                    "syncs sent by " + this.name + " " + when);
        }
    }

    /**
     * A steady supply that meters, once per tick: it fills the machine's buffer up to full
     * through the buffer's {@code fill}, a real fill, and counts what it put in. So energy comes
     * in between every two working ticks and the machine never runs on its own charge, and the
     * energy that it took since the feed was made is the buffer then, plus what the feed put in,
     * less the buffer now. A test that checks exact energy use over a run longer than the 5 s
     * reads it here, as the buffer itself stays full.
     */
    private static final class SteadyFeed {
        private final TestMachineBlockEntity machine;
        private final int startEnergy;
        private int fed;

        SteadyFeed(TestMachineBlockEntity machine) {
            this.machine = machine;
            this.startEnergy = machine.getEnergyStorage().getEnergy();
        }

        /** Fills the buffer up to full and counts what went in. */
        void tick() {
            EnergyStorage storage = this.machine.getEnergyStorage();
            this.fed += storage.fill(storage.getCapacity(), false);
        }

        /** Checks the energy that the machine took since the feed was made, in FE. */
        void assertUsed(GameTestHelper helper, int expected, String when) {
            int used = this.startEnergy + this.fed - this.machine.getEnergyStorage().getEnergy();
            helper.assertValueEqual(used, expected, "FE that the machine took " + when);
        }
    }

    /**
     * The connection of a menu player: it keeps every packet sent to its player instead of
     * sending it, so no loader checks the packet's channel. Its connection still has an embedded
     * netty channel, as in {@code GameTestHelper.makeMockServerPlayerInLevel}, because NeoForge
     * reads the channel's attributes before it sends menu data.
     */
    public static final class RecordingPacketListener extends ServerGamePacketListenerImpl {
        private final List<Packet<?>> sent = new ArrayList<>();

        /** Makes the listener; the super constructor sets it as the player's connection. */
        RecordingPacketListener(MinecraftServer server, ServerPlayer player) {
            super(server, embeddedConnection(), player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        private static Connection embeddedConnection() {
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            // The channel's activation hands itself to the connection.
            new EmbeddedChannel(connection);
            return connection;
        }

        /** Keeps the packet. {@code send(Packet)} ends here too. */
        @Override
        public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
            this.sent.add(packet);
        }

        /** Returns the packets sent to the player, in order; the list is live. */
        public List<Packet<?>> sent() {
            return this.sent;
        }
    }

    /** Returns the last loaded block in this row, looking east or west toward the source. */
    public static BlockPos edgeMaster(ServerLevel level, BlockPos origin, Direction sourceSide) {
        int x = SectionPos.blockToSectionCoord(origin.getX());
        int z = SectionPos.blockToSectionCoord(origin.getZ());
        var chunks = level.getChunkSource();
        int step = sourceSide == Direction.WEST ? -1 : 1;
        while (chunks.getChunkNow(x + step, z) != null) {
            x += step;
        }
        int edge = SectionPos.sectionToBlockCoord(x, step > 0 ? 15 : 0);
        return new BlockPos(edge, level.getMaxY() - 2, origin.getZ());
    }
}
