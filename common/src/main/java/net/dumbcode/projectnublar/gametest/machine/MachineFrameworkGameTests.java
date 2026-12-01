package net.dumbcode.projectnublar.gametest.machine;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlockEntity;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.MachineProgress;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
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
 * on the cell above it). Every test uses the herd arena template and the {@code minecraft:default}
 * environment, as the machine tests in {@code MachineGameTests} do; only
 * {@code tabslinkmachinesofonenetwork} and {@code alockedmachinetabkeepstheopenmenu} have an
 * environment of their own each, because they set a static lookup, and
 * {@code turbofinisheseachjobintwentyticks}, because it turns the static turbo on. The first
 * stage of {@code machinechainsmoke} ({@link #frameworkChainStage}) is here too; that test has an
 * environment of its own for the same reason. {@code GameTestInit} registers
 * the bodies, and {@code ModGameTestProvider} writes their test instances. Run one test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case.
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
 * {@code emptymachinerunsnolookup} (100 + 200 ticks). The sync tests: 20 for
 * {@code updatetagholdsnoslots}, which checks in its first tick; 140 for
 * {@code idlemachinesendsnopacketsandusesthestaticmodel} (5 + 100 ticks),
 * {@code updatetagroundtripkeepseveryrenderedfield} (about 80 + 5 ticks) and
 * {@code menuprogressispermille} (100 ticks); 300 for {@code activelookendssixtyticksafterwork}
 * (about 200 + 61 ticks) and 320 for {@code workingmachinesyncsonedgesonly} (about 5 + 200 + 65
 * ticks); 60 for {@code anoutagestopsthemachineafterthegrace} (about 10 + 22 ticks) and 260 for
 * {@code halfpowerrunsathalfspeedandsyncsonedges} (5 + 220 ticks). The upgrade tests: 20 for
 * those that check in their first tick; 40 for {@code slotandrightclickgivethesametierandlook}
 * and {@code afasterchipdrawsmore}, which wait for the first working tick; 260 for
 * {@code takingtheupgradeoutreturnstobasetier} (about 2 + 200 ticks). The fault tests: 20 for
 * {@code faultbitshowsinthemenu}, which waits for the first rules check; 140 for
 * {@code powerlosspuffssmokeandgoesdark} (about 10 + 20 + 30 + 2 + 20 ticks) and 320 for
 * {@code soundsplayonedgesonly} (about 200 + 10 + 20 + 20 ticks). The tab test: 40 for
 * {@code tabslinkmachinesofonenetwork}, which checks again after one tab check
 * ({@code MachineMenu.TAB_CHECK_TICKS} + 1 ticks), and 20 for
 * {@code alockedmachinetabkeepstheopenmenu}, which checks in its first tick. The tester tool
 * tests: 20 for {@code creativeitemsplaceafullmachine} and {@code rigfillsthemachine}, which
 * check in their first tick, and 40 for {@code turbofinisheseachjobintwentyticks}, which checks
 * at tick 20.
 * <p>
 * {@link #assertUpdateTagRoundTrip} is public: each machine package checks its own block entity's
 * update tag with it.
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
    /** How far from a machine a menu player stands when it is made, in blocks. */
    private static final int START_BLOCKS = 2;
    /** A distance inside the vanilla container distance, in blocks (D434). */
    private static final int NEAR_BLOCKS = 6;
    /** A distance beyond the vanilla container distance, in blocks (D434). */
    private static final int FAR_BLOCKS = 12;
    /** The hotbar slots of a player inventory, inventory slots 0 to 8. */
    private static final int HOTBAR_SLOTS = 9;
    /** The main inventory slots of a player inventory, inventory slots 9 to 35. */
    private static final int MAIN_INVENTORY_SLOTS = 27;
    /** The player inventory slots that a machine menu adds after its machine slots. */
    private static final int PLAYER_INVENTORY_SLOTS = MAIN_INVENTORY_SLOTS + HOTBAR_SLOTS;
    /**
     * The ticks a hopper gets for each step of {@code hopperOnAPartReachesTheMaster}. A hopper
     * moves one item and then waits 8 ticks, so 4 items take about 25 ticks.
     */
    private static final int HOPPER_TICKS = 60;
    /** The ticks that {@code hopperCannotPushIntoTheOutputOrPullTheChip} gives its hoppers. */
    private static final int HOPPER_REFUSAL_TICKS = 40;
    /** The energy that the tests offer through the loader's energy lookup, in FE. */
    private static final int LOOKUP_OFFER_FE = 100;
    /** The water that the tests fill through a part, in mB. */
    private static final int FLUID_FILL_MB = 500;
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
    /** The test machine's chip in its definition's upgrade slots, the argument of {@code tier}. */
    private static final int CHIP_UPGRADE = TestMachine.CHIP_UPGRADE;
    /** The test machine's run time with a gold chip, tier 2. */
    private static final int GOLD_RUN_TIME_TICKS = TestMachineBlockEntity.TIER_2_RUN_TIME_TICKS;
    /** The progress after which {@code soundsPlayOnEdgesOnly} watches the steady run. */
    private static final int SOUND_WATCH_FROM_TICKS = 2;
    /** An eye distance just inside the 8-block tab reach (D475), in blocks. */
    private static final double EDGE_INSIDE_BLOCKS = 7.9;
    /** An eye distance just beyond the 8-block tab reach (D475), in blocks. */
    private static final double EDGE_OUTSIDE_BLOCKS = 8.1;
    /** How close a placed player's eye distance must be to the one asked for, in blocks. */
    private static final double DISTANCE_TOLERANCE = 0.001;
    /** The turbo run time: the tick at which a turbo job that starts at once ends. */
    private static final int TURBO_RUN_TICKS = MachineTurbo.RUN_TIME_TICKS;
    /** The command that rigs the nearest test machine. */
    private static final String RIG_TEST_MACHINE =
            "projectnublar machine rig " + TestMachine.NAME;
    /**
     * The master cell of the framework chain stage: in the arena's south part, clear of the old
     * chain's Processor, Sequencer, Incubator and their generators.
     */
    private static final BlockPos CHAIN_MASTER = new BlockPos(3, FLOOR_Y, 16);
    /** The jobs of the framework chain stage: one per cobblestone in its feeding hopper. */
    private static final int CHAIN_JOBS = 2;
    /** The tier of a diamond chip or tank. */
    private static final int DIAMOND_TIER = 3;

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
     * each. The master offers no menu to vanilla's spectator use, which would open the menu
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
     * top goes on from the off hand, and no "Add the top first" message shows.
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
        helper.succeed();
    }

    /**
     * D434: a menu stays valid only while its machine stands and its player is near. A player
     * opens a machine and the machine is broken: after the player's next tick the menu is
     * closed. The player opens a second machine and stands 6 blocks from it: the menu stays open
     * through a tick. At 12 blocks the next tick closes it.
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

        standAt(helper, player, leftBehind, NEAR_BLOCKS);
        use(helper, player, leftBehind, Direction.NORTH);
        player.tick();
        assertMenuOpen(helper, player, second);
        standAt(helper, player, leftBehind, FAR_BLOCKS);
        player.tick();
        assertMenuClosed(helper, player, "a tick after the player went 12 blocks away");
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
        boolean lookupBridged = !FABRIC.equals(Services.PLATFORM.getPlatformName())
                || NublarConfig.teamRebornEnergyBridge();
        if (lookupBridged) {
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
     * The test machine draws power only while it works. With a full buffer (4,000 FE) and no
     * input, 40 ticks take no energy and {@code powerDraw()} is 0. One cobblestone starts a run:
     * at 10 progress ticks the buffer has lost 10 base draws and {@code powerDraw()} is the base
     * draw ({@code power.machine_base_draw_fe_per_tick}, 20 FE by default). When the run ends at
     * 200 progress ticks, slot 1 holds one stone and the buffer has lost exactly 200 base draws.
     * 40 ticks later it holds the same, {@code powerDraw()} is 0, the machine is idle and has no
     * {@code NO_POWER}.
     */
    public static void machineDrawsPowerOnlyWhileItWorks(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int draw = baseDraw(helper);
        int full = TestMachine.ENERGY_CAPACITY_FE;
        int afterRun = full - TestMachineBlockEntity.BASE_RUN_TIME_TICKS * draw;
        machine.getEnergyStorage().setEnergy(full);

        helper.startSequence()
                .thenExecuteAfter(IDLE_TICKS, () -> {
                    assertEnergy(helper, machine, full, IDLE_TICKS + " ticks with no input");
                    helper.assertValueEqual(machine.powerDraw(), 0,
                            "powerDraw() of a machine with no input");
                    fillInput(machine, 1);
                })
                .thenWaitUntil(() -> assertProgress(helper, machine, EARLY_PROGRESS_TICKS))
                .thenExecute(() -> {
                    assertEnergy(helper, machine, full - EARLY_PROGRESS_TICKS * draw,
                            "at " + EARLY_PROGRESS_TICKS + " progress ticks");
                    helper.assertValueEqual(machine.powerDraw(), draw,
                            "powerDraw() of a working machine");
                })
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT),
                        Items.STONE, 1, "the output slot"))
                .thenExecute(() -> assertEnergy(helper, machine, afterRun, "when the run ended"))
                .thenExecuteAfter(IDLE_TICKS, () -> {
                    assertEnergy(helper, machine, afterRun, IDLE_TICKS + " ticks after the run");
                    helper.assertValueEqual(machine.powerDraw(), 0, "powerDraw() after the run");
                    helper.assertTrue(machine.isIdle(), "the machine is not idle after its run");
                    assertIssue(helper, machine, MachineIssue.NO_POWER, false);
                })
                .thenSucceed();
    }

    /**
     * Review Focus 4: the buffer empties in the middle of a run. With 5 base draws of energy and
     * one cobblestone, the task reaches 5 progress ticks and the buffer is empty. 40 ticks later
     * the progress is still 5, {@code NO_POWER} is set, and a saved and loaded copy of the machine
     * also has progress 5. The buffer is then filled: the bit
     * clears in the tick that makes progress 6, the stone appears exactly at progress 200, and
     * the buffer has lost one base draw for each of the 195 ticks of progress after the refill.
     */
    public static void noPowerNoProgress(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int draw = baseDraw(helper);
        int full = TestMachine.ENERGY_CAPACITY_FE;
        int runTicks = TestMachineBlockEntity.BASE_RUN_TIME_TICKS;
        machine.getEnergyStorage().setEnergy(POWERED_TICKS * draw);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, POWERED_TICKS))
                .thenExecute(() -> assertEnergy(helper, machine, 0,
                        "at " + POWERED_TICKS + " progress ticks"))
                .thenExecuteAfter(IDLE_TICKS, () -> {
                    assertProgress(helper, machine, POWERED_TICKS);
                    assertIssue(helper, machine, MachineIssue.NO_POWER, true);
                    assertProgress(helper, savedAndLoaded(helper, machine), POWERED_TICKS);
                    machine.getEnergyStorage().setEnergy(full);
                })
                .thenWaitUntil(() -> assertIssue(helper, machine, MachineIssue.NO_POWER, false))
                .thenExecute(() -> assertProgress(helper, machine, POWERED_TICKS + 1))
                .thenWaitUntil(runTicks - (POWERED_TICKS + 1), () -> assertStack(helper,
                        machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 1,
                        "the output slot"))
                .thenExecute(() -> assertEnergy(helper, machine,
                        full - (runTicks - POWERED_TICKS) * draw, "when the run ended"))
                .thenSucceed();
    }

    /**
     * A machine with empty input slots runs no recipe lookup: after 100 ticks with empty slots
     * and a full buffer, {@code lookupCalls()} is 0. With one cobblestone in slot 0 for a full
     * run, it is 1.
     */
    public static void emptyMachineRunsNoLookup(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);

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
     * One full 200-tick run, with one cobblestone and a full buffer, raises {@code syncsSent()}
     * by 1 to 3 (the start, the finish and the end of the active look), not once per tick. After
     * the active look the master's {@code ANIMATED} is false.
     */
    public static void workingMachineSyncsOnEdgesOnly(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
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
     * After a run with one cobblestone, the master's {@code ANIMATED} is still true 59 ticks
     * after the stone appears, and false 61 ticks after it.
     */
    public static void activeLookEndsSixtyTicksAfterWork(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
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
     * reads active and powered, and the issues slot 0. The buffer starts at 3,000 of 4,000 FE, so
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
     * supply. In the 18 ticks after the buffer runs dry it stays active, has no {@code NO_POWER},
     * sends no sync and makes no progress. 22 ticks after, the stall has lasted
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
                    helper.assertValueEqual(machine.syncsSent(), syncsAtOutage[0],
                            "syncs sent within the grace");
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
     * lower and the upper half in turn, so two ticks pay one draw. In 220 ticks the machine pays
     * every second tick and finishes 2 runs, half the 4 of a full supply. From its first working
     * tick it stays active and powered with no {@code NO_POWER}, and {@code syncsSent()} rises by
     * at most 3: the start and one per finished run. Without the power-stall grace it flips on
     * each tick and syncs about every 3 ticks.
     */
    public static void halfPowerRunsAtHalfSpeedAndSyncsOnEdges(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        baseDraw(helper);
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
        int noPower = 1 << MachineIssue.NO_POWER.bit();
        int[] feeds = new int[1];
        int[] syncsBefore = new int[1];
        boolean[] started = new boolean[1];
        String[] firstFlip = new String[1];
        helper.onEachTick(() -> {
            int draw = machine.powerDraw();
            int half = feeds[0]++ % 2 == 0 ? draw / 2 : draw - draw / 2;
            machine.getEnergyStorage().fill(half, false);
            started[0] |= machine.isActive();
            boolean steady = machine.isActive() && machine.isPowered()
                    && (machine.issueMask() & noPower) == 0;
            if (started[0] && !steady && firstFlip[0] == null) {
                firstFlip[0] = "active " + machine.isActive() + ", powered "
                        + machine.isPowered() + ", issues " + machine.issueMask();
            }
        });

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    syncsBefore[0] = machine.syncsSent();
                    fillInput(machine, TRICKLE_INPUT);
                })
                .thenExecuteAfter(TRICKLE_TICKS, () -> {
                    assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE,
                            TRICKLE_RUNS, "the output slot after " + TRICKLE_TICKS
                                    + " ticks at half power");
                    helper.assertTrue(firstFlip[0] == null,
                            "the machine at half power flipped: " + firstFlip[0]);
                    int rise = machine.syncsSent() - syncsBefore[0];
                    helper.assertTrue(rise <= 1 + TRICKLE_RUNS, "half power raised the syncs"
                            + " sent by " + rise + ", not by at most " + (1 + TRICKLE_RUNS));
                })
                .thenSucceed();
    }

    /**
     * Acceptance, "a gold chip over an iron chip gives the iron chip back": a player installs an
     * iron chip by a use on the master, then uses a gold chip. Slot 2 holds the gold chip, the
     * player's hand is empty and the player's inventory holds exactly one iron chip.
     */
    public static void goldChipOverIronReturnsTheIronChip(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        Inventory inventory = player.getInventory();

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ironChip()));
        use(helper, player, master, Direction.NORTH);
        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), ironChip(), 1,
                "slot 2 after the use with an iron chip");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(goldChip()));
        use(helper, player, master, Direction.NORTH);

        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), goldChip(), 1,
                "slot 2 after the use with a gold chip");
        helper.assertValueEqual(inventory.countItem(ironChip()), 1,
                "iron chips in the player's inventory");
        helper.assertValueEqual(inventory.countItem(goldChip()), 0,
                "gold chips in the player's inventory");
        helper.assertValueEqual(machine.tier(CHIP_UPGRADE), 2, "tier(0) with a gold chip");
        helper.succeed();
    }

    /**
     * Acceptance, "an upgrade in its screen slot gives the same tier and look": machine A gets a
     * gold chip by a use, machine B by a click on menu slot 2. Each calls its upgrade hook once,
     * and both have {@code tier(0) == 2}. A block entity loaded from each one's update tag shows
     * chip tier 2. With one cobblestone and a full buffer each, both draw the same power while
     * they work.
     */
    public static void slotAndRightClickGiveTheSameTierAndLook(GameTestHelper helper) {
        BlockPos masterA = new BlockPos(3, FLOOR_Y, 3);
        BlockPos masterB = new BlockPos(7, FLOOR_Y, 3);
        TestMachineBlockEntity byUse = assemble(helper, masterA);
        TestMachineBlockEntity bySlot = assemble(helper, masterB);
        ServerPlayer user = makeMenuPlayer(helper, masterA);
        user.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(goldChip()));
        use(helper, user, masterA, Direction.NORTH);
        ServerPlayer clicker = makeMenuPlayer(helper, masterB);
        use(helper, clicker, masterB, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, clicker, bySlot);
        menu.setCarried(new ItemStack(goldChip()));
        menu.clicked(TestMachine.SLOT_CHIP, 0, ContainerInput.PICKUP, clicker);

        for (TestMachineBlockEntity machine : List.of(byUse, bySlot)) {
            String which = machine == byUse ? "the machine with a used chip"
                    : "the machine with a clicked chip";
            assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), goldChip(), 1,
                    "slot 2 of " + which);
            helper.assertValueEqual(machine.tier(CHIP_UPGRADE), 2, "tier(0) of " + which);
            helper.assertValueEqual(machine.upgradeChanges(), 1, "upgrade hook calls of " + which);
            TestMachineBlockEntity copy = freshCopy(machine);
            assertUpdateTagRoundTrip(helper, machine, copy,
                    List.of(loaded -> ((TestMachineBlockEntity) loaded).shownChipTier()));
            helper.assertValueEqual(copy.shownChipTier(), 2,
                    "the shown chip tier loaded from the update tag of " + which);
            machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
            fillInput(machine, 1);
        }
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(byUse.isActive() && bySlot.isActive(),
                        "the machines are not both active"))
                .thenExecute(() -> {
                    helper.assertTrue(byUse.powerDraw() > 0, "the working machine draws 0 FE");
                    helper.assertValueEqual(bySlot.powerDraw(), byUse.powerDraw(),
                            "powerDraw() of the machine with a clicked chip");
                })
                .thenSucceed();
    }

    /**
     * A gold chip halves the run (100 ticks against 200), so the machine draws
     * {@code Math.round(baseDraw * 2 * runCostFactor(2))} FE per tick while it works: 44 with the
     * default config (20 FE, factor 1.10).
     */
    public static void aFasterChipDrawsMore(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int expected = (int) Math.round(baseDraw(helper)
                * ((double) TestMachineBlockEntity.BASE_RUN_TIME_TICKS / GOLD_RUN_TIME_TICKS)
                * NublarConfig.runCostFactor(2));
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(goldChip()));
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(machine.isActive(),
                        "the machine with a gold chip is not active"))
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.clock(0).runTimeTicks(), GOLD_RUN_TIME_TICKS,
                            "the run time with a gold chip");
                    helper.assertValueEqual(machine.powerDraw(), expected,
                            "powerDraw() with a gold chip");
                })
                .thenSucceed();
    }

    /**
     * Review Focus 3: a shift-click of a stack of 3 iron chips puts one chip into slot 2, which
     * holds at most one item; the player keeps 2, and the call's repeat loop ends.
     */
    public static void shiftClickMovesOneChipOnly(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, player, machine);
        Inventory inventory = player.getInventory();
        int firstHotbarSlot = TestMachine.LAYOUT.slots().size() + MAIN_INVENTORY_SLOTS;

        inventory.setItem(0, new ItemStack(ironChip(), 3));
        menu.clicked(firstHotbarSlot, 0, ContainerInput.QUICK_MOVE, player);

        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), ironChip(), 1,
                "slot 2 after a shift-click of 3 iron chips");
        helper.assertValueEqual(inventory.countItem(ironChip()), 2,
                "iron chips the player keeps");
        helper.succeed();
    }

    /**
     * Acceptance, "its slot refuses any other item": menu slot 2 refuses a tank upgrade,
     * cobblestone and the netherite tank, takes the three chips, and holds at most one chip.
     * Menu slot 3 takes the four tanks.
     */
    public static void upgradeSlotRefusesOtherItems(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, player, machine);
        Slot chipSlot = menu.getSlot(TestMachine.SLOT_CHIP);
        Slot tankSlot = menu.getSlot(TestMachine.SLOT_TANK);

        for (Item refused : List.of(ItemInit.IRON_TANK_UPGRADE.get(), Items.COBBLESTONE,
                ItemInit.NETHERITE_TANK_UPGRADE.get())) {
            helper.assertTrue(!chipSlot.mayPlace(new ItemStack(refused)),
                    "the chip slot takes " + refused);
        }
        for (Item chip : List.of(ironChip(), goldChip(), ItemInit.DIAMOND_COMPUTER_CHIP.get())) {
            ItemStack stack = new ItemStack(chip, 3);
            helper.assertTrue(chipSlot.mayPlace(stack), "the chip slot refuses " + chip);
            helper.assertValueEqual(chipSlot.getMaxStackSize(stack), 1,
                    "the chip slot's stack limit for " + chip);
        }
        for (Item tank : List.of(ItemInit.IRON_TANK_UPGRADE.get(),
                ItemInit.GOLD_TANK_UPGRADE.get(), ItemInit.DIAMOND_TANK_UPGRADE.get(),
                ItemInit.NETHERITE_TANK_UPGRADE.get())) {
            helper.assertTrue(tankSlot.mayPlace(new ItemStack(tank)),
                    "the tank slot refuses " + tank);
        }
        helper.succeed();
    }

    /**
     * A gold chip taken out through menu slot 2 (a shift-click) goes to the player, calls the
     * upgrade hook and sets {@code tier(0)} back to 0. The next run, with one cobblestone and a
     * full buffer, takes the base 200 ticks: the stone appears 199 ticks after the tick of
     * progress 1.
     */
    public static void takingTheUpgradeOutReturnsToBaseTier(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(goldChip()));
        helper.assertValueEqual(machine.tier(CHIP_UPGRADE), 2, "tier(0) with a gold chip");
        ServerPlayer player = makeMenuPlayer(helper, master);
        use(helper, player, master, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, player, machine);

        menu.clicked(TestMachine.SLOT_CHIP, 0, ContainerInput.QUICK_MOVE, player);

        helper.assertTrue(machine.getItem(TestMachine.SLOT_CHIP).isEmpty(),
                "slot 2 after its shift-click holds " + machine.getItem(TestMachine.SLOT_CHIP));
        helper.assertValueEqual(player.getInventory().countItem(goldChip()), 1,
                "gold chips in the player's inventory");
        helper.assertValueEqual(machine.tier(CHIP_UPGRADE), 0, "tier(0) after the chip left");
        helper.assertValueEqual(machine.upgradeChanges(), 2,
                "upgrade hook calls (chip in, chip out)");
        int runTicks = TestMachineBlockEntity.BASE_RUN_TIME_TICKS;
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, 1))
                .thenExecute(() -> helper.assertValueEqual(machine.clock(0).runTimeTicks(),
                        runTicks, "the run time with no chip"))
                .thenWaitUntil(runTicks - 1, () -> assertStack(helper,
                        machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 1,
                        "the output slot"))
                .thenSucceed();
    }

    /**
     * A player whose inventory is full uses a gold chip on a machine with an iron chip: slot 2
     * holds the gold chip, and the iron chip lies as an item near the player.
     */
    public static void aFullInventoryDropsTheOldUpgrade(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ironChip()));
        ServerPlayer player = makeMenuPlayer(helper, master);
        Inventory inventory = player.getInventory();
        // Two gold chips, so the hand's slot is not empty after the use.
        inventory.setItem(0, new ItemStack(goldChip(), 2));
        for (int slot = 1; slot < PLAYER_INVENTORY_SLOTS; slot++) {
            inventory.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }

        use(helper, player, master, Direction.NORTH);

        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), goldChip(), 1,
                "slot 2 after the use with a gold chip");
        assertStack(helper, player.getMainHandItem(), goldChip(), 1, "the player's hand");
        helper.assertValueEqual(inventory.countItem(ironChip()), 0,
                "iron chips in the full inventory");
        int dropped = 0;
        for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, master.south(START_BLOCKS),
                DROP_RADIUS)) {
            if (entity.getItem().is(ironChip())) {
                dropped += entity.getItem().getCount();
            }
        }
        helper.assertValueEqual(dropped, 1, "iron chips dropped at the player");
        helper.succeed();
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
     * while state is steady". One full 200-tick run with a full buffer: at progress 2 the start
     * sound has played once; at progress 199 still once, and no other sound has played; after
     * the run the finished sound has played once. Then a power loss: once the machine has
     * stopped, 10 base draws and one more cobblestone start a second run (start 2), which runs
     * dry; at the {@code NO_POWER} edge the power-down sound has played once, and 20 ticks later
     * still once. (A cobblestone put in before the machine stops would continue the work with no
     * new start sound.)
     */
    public static void soundsPlayOnEdgesOnly(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        int draw = baseDraw(helper);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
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
     * The server half of "a fault bit shows its reason in the warning tab". A machine with 64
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
     * Linked-machine tabs. Machines A and B have network id 1 and stand 3 blocks apart; C has id
     * 2. A test lookup links the test machines of one id, in the order A, B, C. The player opens
     * A: the menu's tabs are A and B, both in reach. A {@code SwitchMachineTabPayload} to B opens
     * B's menu at once: the player's menu is never the inventory menu in between, and no close
     * packet goes to the client. A payload to C and a payload with a wrong menu id do nothing. A
     * payload back to A opens A again. D475's 8-block edge: with the player's eyes 7.9 blocks from
     * B's master centre, B's tab is in reach and a payload opens B; at 8.1 blocks, which is still
     * inside the vanilla menu distance, the tab is out of reach and a payload does nothing. Then B
     * is broken and built again 12 blocks from A: after the menu's next tab check, B's tab is out
     * of reach, and a payload to it does nothing.
     * <p>
     * It runs in an environment of its own, because it sets the static lookup
     * ({@code MachineNetworks}); it restores the default lookup at its end, also when it fails.
     */
    public static void tabsLinkMachinesOfOneNetwork(GameTestHelper helper) {
        BlockPos posA = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machineA = assemble(helper, posA);
        TestMachineBlockEntity machineB = assemble(helper, posA.east(3));
        TestMachineBlockEntity machineC = assemble(helper, new BlockPos(3, FLOOR_Y, 9));
        machineA.setNetworkId(1);
        machineB.setNetworkId(1);
        machineC.setNetworkId(2);
        List<TestMachineBlockEntity> chain = new ArrayList<>(List.of(machineA, machineB, machineC));
        MachineNetworks.setLookup((level, master) -> linkedTestMachines(chain, master));
        ServerPlayer player = makeMenuPlayer(helper, posA);
        BlockPos farB = posA.east(12);

        runRestoringTheLookup(() -> {
            use(helper, player, posA, Direction.NORTH);
            TestMachineMenu menuA = assertMenuOpen(helper, player, machineA);
            assertTabs(helper, menuA, List.of(machineA, machineB), List.of(true, true));
            int closesBefore = closePackets(player);

            switchTab(player, menuA.containerId, machineB);
            TestMachineMenu menuB = assertMenuOpen(helper, player, machineB);
            helper.assertValueEqual(closePackets(player), closesBefore,
                    "close packets sent by the switch to B");
            switchTab(player, menuB.containerId, machineC);
            helper.assertTrue(player.containerMenu == menuB, "a payload to C changed the menu");
            switchTab(player, menuB.containerId + 1, machineA);
            helper.assertTrue(player.containerMenu == menuB,
                    "a payload with a wrong menu id changed the menu");
            switchTab(player, menuB.containerId, machineA);
            assertMenuOpen(helper, player, machineA);
            checkTheEightBlockEdge(helper, player, posA, posA.east(3), machineA, machineB);

            standAt(helper, player, posA, START_BLOCKS);
            breakAs(helper, GameType.SURVIVAL, posA.east(3));
            TestMachineBlockEntity movedB = assemble(helper, farB);
            movedB.setNetworkId(1);
            chain.set(1, movedB);
        });
        helper.startSequence()
                .thenExecuteAfter(MachineMenu.TAB_CHECK_TICKS + 1, () -> runRestoringTheLookup(
                        () -> checkTheFarTab(helper, player, machineA, chain.get(1))))
                .thenExecute(() -> MachineNetworks.setLookup(MachineNetworks.NO_NETWORK))
                .thenSucceed();
    }

    /**
     * D475's edge: the player stands south of A with its eyes 7.9, then 8.1 blocks from the centre
     * of B's master cell and opens A each time. At 7.9 blocks B's tab is in reach and a payload
     * opens B; at 8.1 it is out of reach and a payload leaves A's menu open. A's menu ends open.
     */
    private static void checkTheEightBlockEdge(GameTestHelper helper, ServerPlayer player,
            BlockPos posA, BlockPos posB, TestMachineBlockEntity machineA,
            TestMachineBlockEntity machineB) {
        standWithEyesAt(helper, player, posA, posB, EDGE_INSIDE_BLOCKS);
        use(helper, player, posA, Direction.NORTH);
        TestMachineMenu menuA = assertMenuOpen(helper, player, machineA);
        assertTabs(helper, menuA, List.of(machineA, machineB), List.of(true, true));
        switchTab(player, menuA.containerId, machineB);
        TestMachineMenu menuB = assertMenuOpen(helper, player, machineB);
        switchTab(player, menuB.containerId, machineA);

        standWithEyesAt(helper, player, posA, posB, EDGE_OUTSIDE_BLOCKS);
        use(helper, player, posA, Direction.NORTH);
        menuA = assertMenuOpen(helper, player, machineA);
        assertTabs(helper, menuA, List.of(machineA, machineB), List.of(true, false));
        switchTab(player, menuA.containerId, machineB);
        helper.assertTrue(player.containerMenu == menuA,
                "a payload to B at 8.1 blocks changed the menu");
    }

    /**
     * Puts the player on the floor south of the cell {@code southOf}, so that its eyes are
     * {@code blocks} from the centre of the cell {@code target}, and checks that distance.
     */
    private static void standWithEyesAt(GameTestHelper helper, Player player, BlockPos southOf,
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
     * A use on a locked machine's tab is refused before the open menu closes. A and B share
     * network id 1, and B is locked to a diamond. A player with an empty hand opens A: B's tab is
     * in reach. A payload to B leaves A's menu open and sends no close packet, so the client's
     * screen and the server's menu stay the same.
     * <p>
     * It runs in an environment of its own, because it sets the static lookup; it restores the
     * default lookup at its end, also when it fails.
     */
    public static void aLockedMachineTabKeepsTheOpenMenu(GameTestHelper helper) {
        BlockPos posA = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machineA = assemble(helper, posA);
        TestMachineBlockEntity machineB = assemble(helper, posA.east(3));
        machineA.setNetworkId(1);
        machineB.setNetworkId(1);
        LockCode diamondLock = new LockCode(ItemPredicate.Builder.item()
                .of(helper.getLevel().registryAccess().lookupOrThrow(Registries.ITEM),
                        Items.DIAMOND)
                .build());
        machineB.applyComponents(
                DataComponentMap.builder().set(DataComponents.LOCK, diamondLock).build(),
                DataComponentPatch.EMPTY);
        List<TestMachineBlockEntity> chain = List.of(machineA, machineB);
        MachineNetworks.setLookup((level, master) -> linkedTestMachines(chain, master));
        ServerPlayer player = makeMenuPlayer(helper, posA);

        runRestoringTheLookup(() -> {
            helper.assertTrue(!machineB.canOpen(player), "B is not locked to the player");
            use(helper, player, posA, Direction.NORTH);
            TestMachineMenu menuA = assertMenuOpen(helper, player, machineA);
            assertTabs(helper, menuA, List.of(machineA, machineB), List.of(true, true));
            int closesBefore = closePackets(player);
            switchTab(player, menuA.containerId, machineB);
            helper.assertTrue(player.containerMenu == menuA,
                    "a payload to the locked B changed the menu to " + player.containerMenu);
            helper.assertValueEqual(closePackets(player), closesBefore,
                    "close packets sent by the refused switch");
        });
        MachineNetworks.setLookup(MachineNetworks.NO_NETWORK);
        helper.succeed();
    }

    /**
     * The tab test's last step: the player's tick runs the menu's tab check, which finds B out of
     * reach, and a payload to B leaves A's menu open.
     */
    private static void checkTheFarTab(GameTestHelper helper, ServerPlayer player,
            TestMachineBlockEntity machineA, TestMachineBlockEntity farB) {
        player.tick();
        TestMachineMenu menuA = assertMenuOpen(helper, player, machineA);
        assertTabs(helper, menuA, List.of(machineA, farB), List.of(true, false));
        switchTab(player, menuA.containerId, farB);
        helper.assertTrue(player.containerMenu == menuA, "a payload to the far B changed the menu");
    }

    /**
     * Runs a step of the tab test; when it fails, it puts the default lookup back first, so the
     * test's lookup does not outlive it.
     */
    private static void runRestoringTheLookup(Runnable step) {
        try {
            step.run();
        } catch (RuntimeException | Error failure) {
            MachineNetworks.setLookup(MachineNetworks.NO_NETWORK);
            throw failure;
        }
    }

    /**
     * The tab test's lookup: the masters of the standing machines of the chain with the asking
     * machine's network id, in chain order; nothing for a master that is not in the chain.
     */
    private static List<BlockPos> linkedTestMachines(List<TestMachineBlockEntity> chain,
            BlockPos master) {
        TestMachineBlockEntity asking = null;
        for (TestMachineBlockEntity machine : chain) {
            if (!machine.isRemoved() && machine.getBlockPos().equals(master)) {
                asking = machine;
            }
        }
        if (asking == null) {
            return List.of();
        }
        List<BlockPos> linked = new ArrayList<>();
        for (TestMachineBlockEntity machine : chain) {
            if (!machine.isRemoved() && machine.networkId() == asking.networkId()) {
                linked.add(machine.getBlockPos());
            }
        }
        return linked;
    }

    private static void switchTab(ServerPlayer player, int containerId,
            TestMachineBlockEntity target) {
        new SwitchMachineTabPayload(containerId, target.getBlockPos()).handle(player);
    }

    /** Checks the menu's tabs: one per machine, in order, with the given reach. */
    private static void assertTabs(GameTestHelper helper, MachineMenu menu,
            List<TestMachineBlockEntity> machines, List<Boolean> inReach) {
        List<MachineTabsPayload.Tab> expected = new ArrayList<>(machines.size());
        for (int i = 0; i < machines.size(); i++) {
            expected.add(new MachineTabsPayload.Tab(machines.get(i).getBlockPos(),
                    TestMachine.NAME, inReach.get(i)));
        }
        helper.assertValueEqual(menu.tabs(), expected, "the tabs of the open menu");
    }

    /** Counts the close packets that a menu player got. */
    private static int closePackets(ServerPlayer player) {
        int count = 0;
        for (Packet<?> packet : ((RecordingPacketListener) player.connection).sent()) {
            if (packet instanceof ClientboundContainerClosePacket) {
                count++;
            }
        }
        return count;
    }

    /**
     * The test machine's creative pair. A creative player uses {@code ASSEMBLED} on the floor:
     * both cells stand, {@code PARTS} is 3, the buffer holds 4,000 FE and the upgrade slots are
     * empty. {@code MAX_UPGRADED} beside it gives the same, plus a diamond chip in slot 2 and a
     * diamond tank in slot 3, and {@code tier(0)} is 3. A survival player's use of either item
     * places nothing, and the stack keeps its count.
     */
    public static void creativeItemsPlaceAFullMachine(GameTestHelper helper) {
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        TestMachineBlockEntity assembled = placeWith(helper, creative,
                new BlockPos(3, FLOOR_Y, 3), TestMachineInit.MACHINE.assembledItem().get());
        assertEnergy(helper, assembled, TestMachine.ENERGY_CAPACITY_FE, "after ASSEMBLED");
        helper.assertTrue(assembled.getItem(TestMachine.SLOT_CHIP).isEmpty()
                        && assembled.getItem(TestMachine.SLOT_TANK).isEmpty(),
                "ASSEMBLED filled an upgrade slot: chip " + assembled.getItem(TestMachine.SLOT_CHIP)
                        + ", tank " + assembled.getItem(TestMachine.SLOT_TANK));

        TestMachineBlockEntity maxUpgraded = placeWith(helper, creative,
                new BlockPos(6, FLOOR_Y, 3), TestMachineInit.MACHINE.maxUpgradedItem().get());
        assertEnergy(helper, maxUpgraded, TestMachine.ENERGY_CAPACITY_FE, "after MAX_UPGRADED");
        assertStack(helper, maxUpgraded.getItem(TestMachine.SLOT_CHIP),
                ItemInit.DIAMOND_COMPUTER_CHIP.get(), 1, "the chip slot of MAX_UPGRADED");
        assertStack(helper, maxUpgraded.getItem(TestMachine.SLOT_TANK),
                ItemInit.DIAMOND_TANK_UPGRADE.get(), 1, "the tank slot of MAX_UPGRADED");
        helper.assertValueEqual(maxUpgraded.tier(CHIP_UPGRADE), DIAMOND_TIER,
                "tier(0) of MAX_UPGRADED");

        Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos survivalMaster = new BlockPos(9, FLOOR_Y, 3);
        for (Item item : List.of(TestMachineInit.MACHINE.assembledItem().get(),
                TestMachineInit.MACHINE.maxUpgradedItem().get())) {
            survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            use(helper, survival, survivalMaster.below(), Direction.UP);
            assertMachineGone(helper, survivalMaster);
            helper.assertValueEqual(survival.getMainHandItem().getCount(), 1,
                    item + " in a survival player's hand after its use");
        }
        helper.succeed();
    }

    /**
     * Turbo (T11): {@code /projectnublar machine turbo on}, run through the server's command
     * dispatcher by a level 2 source, turns turbo on. A powered test machine with one cobblestone
     * and no chip (a 200-tick run without turbo) then has 19 progress ticks and no stone at tick
     * 19, and its stone at tick 20. {@code turbo off} then turns turbo off.
     * <p>
     * It runs in an environment of its own, because turbo is one static switch; it turns turbo
     * off also when a step fails.
     */
    public static void turboFinishesEachJobInTwentyTicks(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        CommandSourceStack source = commandSource(helper, master.south(START_BLOCKS),
                LevelBasedPermissionSet.GAMEMASTER);
        runRestoringTurbo(() -> {
            runCommand(helper, source, "projectnublar machine turbo on");
            helper.assertTrue(MachineTurbo.isOn(), "turbo is off after turbo on");
        });
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);

        helper.runAtTickTime(TURBO_RUN_TICKS - 1, () -> runRestoringTurbo(() -> {
            assertProgress(helper, machine, TURBO_RUN_TICKS - 1);
            helper.assertTrue(machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                    "the output slot holds " + machine.getItem(TestMachine.SLOT_OUTPUT)
                            + " at tick " + (TURBO_RUN_TICKS - 1));
        }));
        helper.runAtTickTime(TURBO_RUN_TICKS, () -> runRestoringTurbo(() -> {
            assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 1,
                    "the output slot at tick " + TURBO_RUN_TICKS);
            runCommand(helper, source, "projectnublar machine turbo off");
            helper.assertTrue(!MachineTurbo.isOn(), "turbo is on after turbo off");
            helper.succeed();
        }));
    }

    /**
     * {@code /projectnublar machine rig gametest_machine} (T11), run through the server's command
     * dispatcher by a source 2 blocks south of an assembled, empty test machine. As a level 0
     * source the dispatcher refuses it, and the machine stays empty with no energy. As a level 2
     * source it gives 1, and the test machine's rig hook has put 8 cobblestone in slot 0 and
     * filled the buffer.
     */
    public static void rigFillsTheMachine(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        BlockPos beside = master.south(START_BLOCKS);

        assertRefused(helper, commandSource(helper, beside, PermissionSet.NO_PERMISSIONS),
                RIG_TEST_MACHINE);
        helper.assertTrue(machine.getItem(TestMachine.SLOT_INPUT).isEmpty(),
                "a refused rig put " + machine.getItem(TestMachine.SLOT_INPUT) + " in slot 0");
        assertEnergy(helper, machine, 0, "after a refused rig");

        int result = runCommand(helper,
                commandSource(helper, beside, LevelBasedPermissionSet.GAMEMASTER),
                RIG_TEST_MACHINE);
        helper.assertValueEqual(result, 1, "the result of rig");
        assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT), Items.COBBLESTONE,
                TestMachine.RIG_COBBLESTONE, "slot 0 after rig");
        assertEnergy(helper, machine, TestMachine.ENERGY_CAPACITY_FE, "after rig");
        helper.succeed();
    }

    /**
     * The first stage of {@code machinechainsmoke}: the test machine with turbo on. A hopper with
     * 2 cobblestone points into the upper cell of a powered test machine, and a hopper under the
     * master cell takes the stone out. Each job ends after exactly 20 progress ticks, the turbo
     * run time ({@link JobWatch}), and the stage ends when both jobs are done and the lower
     * hopper holds the 2 stone: then turbo goes off and {@code next} runs. About 56 ticks: 2 jobs
     * of 20 ticks plus a hopper wait of 8 ticks for each stone.
     * <p>
     * Turbo is one static switch, so the chain test runs in an environment of its own. A failed
     * per-tick check turns turbo off; a stage that times out leaves it on until the next server
     * start.
     *
     * @param helper the chain test's helper
     * @param next   the rest of the chain, run once this stage has passed; it runs in a step of
     *               a test sequence, so it may add per-tick actions and sequences of its own
     */
    public static void frameworkChainStage(GameTestHelper helper, Runnable next) {
        TestMachineBlockEntity machine = assemble(helper, CHAIN_MASTER);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        HopperBlockEntity feeder =
                placeHopper(helper, CHAIN_MASTER.above().east(), Direction.WEST);
        feeder.setItem(0, new ItemStack(Items.COBBLESTONE, CHAIN_JOBS));
        HopperBlockEntity taker = placeHopper(helper, CHAIN_MASTER.below(), Direction.EAST);
        JobWatch jobs = new JobWatch(machine.tasks().getFirst());
        MachineTurbo.set(true);

        helper.onEachTick(() -> runRestoringTurbo(() -> jobs.check(helper)));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(jobs.finished(), CHAIN_JOBS,
                            "turbo jobs that the test machine finished");
                    helper.assertValueEqual(taker.countItem(Items.STONE), CHAIN_JOBS,
                            "stone in the hopper under the test machine");
                })
                .thenExecute(() -> {
                    jobs.stop();
                    MachineTurbo.set(false);
                    next.run();
                });
    }

    /**
     * Places a test machine with a creative item: the player uses it on the floor below
     * {@code master}. Checks both cells and {@code PARTS} 3, and returns the master's block entity.
     */
    private static TestMachineBlockEntity placeWith(GameTestHelper helper, Player player,
            BlockPos master, Item item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        use(helper, player, master.below(), Direction.UP);
        assertParts(helper, master, 3);
        BlockState upperState = helper.getBlockState(master.above());
        helper.assertTrue(upperState.getBlock() instanceof MachinePartBlock
                        && upperState.getValue(MachinePartBlock.CELL) == 1,
                item + " placed no part cell 1 above the master, found " + upperState);
        return machineAt(helper, master);
    }

    /**
     * Returns a command source in the test's level at the centre of the cell {@code at}, with the
     * given permissions. Its success messages go nowhere.
     */
    private static CommandSourceStack commandSource(GameTestHelper helper, BlockPos at,
            PermissionSet permissions) {
        return helper.getLevel().getServer().createCommandSourceStack()
                .withLevel(helper.getLevel())
                .withPosition(Vec3.atCenterOf(helper.absolutePos(at)))
                .withPermission(permissions)
                .withSuppressedOutput();
    }

    /** Runs a command through the server's dispatcher and returns its result; fails if refused. */
    private static int runCommand(GameTestHelper helper, CommandSourceStack source,
            String command) {
        try {
            return helper.getLevel().getServer().getCommands().getDispatcher()
                    .execute(command, source);
        } catch (CommandSyntaxException refused) {
            throw helper.assertionException(Component.literal(
                    "/" + command + " was refused: " + refused.getMessage()));
        }
    }

    /** Checks that the server's dispatcher refuses a command from the source. */
    private static void assertRefused(GameTestHelper helper, CommandSourceStack source,
            String command) {
        int result;
        try {
            result = helper.getLevel().getServer().getCommands().getDispatcher()
                    .execute(command, source);
        } catch (CommandSyntaxException expected) {
            // The source cannot use the command, so the dispatcher does not know it.
            return;
        }
        throw helper.assertionException(Component.literal("/" + command + " ran for a source "
                + source.permissions() + " and gave " + result));
    }

    /**
     * Runs a step of a turbo test; when it fails, it turns turbo off first, so turbo does not
     * outlive the test.
     */
    private static void runRestoringTurbo(Runnable step) {
        try {
            step.run();
        } catch (RuntimeException | Error failure) {
            MachineTurbo.set(false);
            throw failure;
        }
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
    private static TestMachineBlockEntity freshCopy(TestMachineBlockEntity machine) {
        return new TestMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
    }

    /** Returns true when the tag, or a compound or a list of compounds in it, holds the key. */
    private static boolean holdsKey(Tag tag, String key) {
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

    private static void assertAnimated(GameTestHelper helper, BlockPos master, boolean animated,
            String when) {
        helper.assertValueEqual(helper.getBlockState(master).getValue(MachineBlock.ANIMATED),
                animated, "ANIMATED of the master " + when);
    }

    /**
     * Returns the base draw of the config ({@code power.machine_base_draw_fe_per_tick}). The
     * power tests need it above 0, and one base-tier run must fit in the test machine's buffer.
     */
    private static int baseDraw(GameTestHelper helper) {
        int draw = NublarConfig.machineBaseDrawFePerTick();
        helper.assertTrue(draw > 0
                        && draw * TestMachineBlockEntity.BASE_RUN_TIME_TICKS
                                <= TestMachine.ENERGY_CAPACITY_FE,
                "the base draw " + draw + " FE per tick leaves the power tests nothing to check");
        return draw;
    }

    /** Returns a copy of the machine, saved and loaded as a chunk does; it is in no level. */
    private static TestMachineBlockEntity savedAndLoaded(GameTestHelper helper,
            TestMachineBlockEntity machine) {
        ServerLevel level = helper.getLevel();
        BlockEntity loaded = BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(),
                machine.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        if (!(loaded instanceof TestMachineBlockEntity copy)) {
            throw helper.assertionException(Component.literal("the save loaded as " + loaded));
        }
        return copy;
    }

    private static void assertEnergy(GameTestHelper helper, TestMachineBlockEntity machine,
            int expected, String when) {
        helper.assertValueEqual(machine.getEnergyStorage().getEnergy(), expected,
                "FE in the buffer " + when);
    }

    private static void assertProgress(GameTestHelper helper, TestMachineBlockEntity machine,
            int expected) {
        helper.assertValueEqual(machine.tasks().getFirst().progressTicks(), expected,
                "progress ticks of the test machine's task");
    }

    /** Checks the dark flag and the puffs that the test machine has sent. */
    private static void assertFault(GameTestHelper helper, TestMachineBlockEntity machine,
            boolean dark, int puffs, String when) {
        helper.assertTrue(machine.isDark() == dark, "the machine is " + (dark ? "not " : "")
                + "dark " + when);
        helper.assertValueEqual(machine.puffs(), puffs, "fault smoke puffs " + when);
    }

    /** Checks how many times the test machine played each of its state sounds. */
    private static void assertSounds(GameTestHelper helper, TestMachineBlockEntity machine,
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

    /**
     * Places a hopper that points to {@code facing} and returns its block entity. A hopper in the
     * floor layer points to the side, at a floor block, so it keeps what it pulls.
     */
    private static HopperBlockEntity placeHopper(GameTestHelper helper, BlockPos pos,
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
    private static InteractionResult use(GameTestHelper helper, Player player, BlockPos pos,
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
    private static ServerPlayer makeMenuPlayer(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        // The listener's constructor sets itself as the player's connection.
        new RecordingPacketListener(helper.getLevel().getServer(), player);
        standAt(helper, player, near, START_BLOCKS);
        return player;
    }

    /** Puts the player on the floor, {@code blocks} blocks south of the cell's centre. */
    private static void standAt(GameTestHelper helper, Player player, BlockPos cell, int blocks) {
        Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(cell));
        player.snapTo(centre.x, centre.y, centre.z + blocks);
    }

    private static TestMachineMenu assertMenuOpen(GameTestHelper helper, Player player,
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

    private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count,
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

    private static boolean isPartFirst(Component message, Item part) {
        return message.getContents() instanceof TranslatableContents text
                && text.getKey().equals(MachineBlock.PART_FIRST_KEY)
                && text.getArgs().length == 1
                && text.getArgs()[0] instanceof Component name
                && name.getContents() instanceof TranslatableContents partName
                && partName.getKey().equals(part.getDescriptionId());
    }

    /** Places only the base of a test machine, with its master at {@code master}. */
    private static void placeBase(GameTestHelper helper, BlockPos master) {
        Player builder = helper.makeMockPlayer(GameType.SURVIVAL);
        builder.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(baseItem()));
        use(helper, builder, master.below(), Direction.UP);
        assertParts(helper, master, 1);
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
        return machineAt(helper, master);
    }

    /** Returns the test machine block entity of the master cell {@code master}. */
    private static TestMachineBlockEntity machineAt(GameTestHelper helper, BlockPos master) {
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

    private static Item ironChip() {
        return ItemInit.IRON_COMPUTER_CHIP.get();
    }

    private static Item goldChip() {
        return ItemInit.GOLD_COMPUTER_CHIP.get();
    }

    /**
     * The connection of a menu player: it keeps every packet sent to its player instead of
     * sending it, so no loader checks the packet's channel. Its connection still has an embedded
     * netty channel, as in {@code GameTestHelper.makeMockServerPlayerInLevel}, because NeoForge
     * reads the channel's attributes before it sends menu data.
     */
    private static final class RecordingPacketListener extends ServerGamePacketListenerImpl {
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

        List<Packet<?>> sent() {
            return this.sent;
        }
    }

    /**
     * Watches one task through the framework chain stage, once per tick after the machine's tick:
     * the progress stays below the turbo run time, and a run that ends (the progress falls to 0)
     * had exactly that many progress ticks, so the last reading before the end is 19.
     */
    private static final class JobWatch {
        private final MachineTask task;
        private int lastProgress;
        private int finished;
        private boolean stopped;

        JobWatch(MachineTask task) {
            this.task = task;
        }

        /** Checks this tick's progress; does nothing once the watch is stopped. */
        void check(GameTestHelper helper) {
            if (this.stopped) {
                return;
            }
            int progress = this.task.progressTicks();
            helper.assertTrue(progress < TURBO_RUN_TICKS, "a turbo job reached " + progress
                    + " progress ticks without ending");
            if (progress == 0 && this.lastProgress > 0) {
                helper.assertValueEqual(this.lastProgress + 1, TURBO_RUN_TICKS,
                        "progress ticks of a finished turbo job");
                this.finished++;
            }
            this.lastProgress = progress;
        }

        /** Returns the runs that ended after exactly the turbo run time. */
        int finished() {
            return this.finished;
        }

        /** Stops the checks: the stage is over, and turbo goes off. */
        void stop() {
            this.stopped = true;
        }
    }
}
