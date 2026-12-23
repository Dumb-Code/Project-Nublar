package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.CHIP_UPGRADE;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.DROP_RADIUS;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.EDGE_INSIDE_BLOCKS;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.EDGE_OUTSIDE_BLOCKS;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.MAIN_INVENTORY_SLOTS;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.PLAYER_INVENTORY_SLOTS;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.START_BLOCKS;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assemble;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertEnergy;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertMachineGone;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertMenuOpen;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertParts;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertUpdateTagRoundTrip;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.baseDraw;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.breakAs;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.fillInput;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.freshCopy;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.ironChip;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.machineAt;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.placeBase;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.placeCreativeGenerator;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.placeHopper;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.savedAndLoaded;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.standAt;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.standWithEyesAt;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.topItem;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the shared machine framework, second part: upgrades, linked-machine tabs and the
 * tester tools (the creative machine items, turbo, rig), plus the first stage of
 * {@code machinechainsmoke} ({@link #frameworkChainStage}). They run on the two-part test machine,
 * with the helpers of {@link MachineFrameworkGameTests}, which has the assembly, menu, outside
 * access, power, sync and fault tests and explains the use and break paths and the menu players.
 * Every test uses the herd arena template. {@code tabslinkmachinesofonenetwork} and
 * {@code alockedmachinetabkeepstheopenmenu} have an environment of their own each
 * ({@link NetworkLookupTestEnvironment}), because they set the static network lookup, which the
 * environment puts back when the batch ends;
 * {@code turbofinisheseachjobintwentyticks} and {@code machinechainsmoke} have a turbo
 * environment of their own each ({@link TurboTestEnvironment}), because they use the static turbo.
 * The other tests use {@code minecraft:default}. {@code GameTestInit} registers the bodies, and
 * {@code ModGameTestProvider} writes their test instances.
 * <p>
 * <b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}). The upgrade tests:
 * 20 for those that check in their first tick; 40 for
 * {@code slotandrightclickgivethesametierandlook} and {@code afasterchipdrawsmore}, which wait for
 * the first working tick; 260 for {@code takingtheupgradeoutreturnstobasetier} (about 2 + 200
 * ticks). The tab tests: 40 for {@code tabslinkmachinesofonenetwork}, which checks again after one
 * tab check ({@code MachineMenu.TAB_CHECK_TICKS} + 1 ticks), and 20 for
 * {@code alockedmachinetabkeepstheopenmenu}, which checks in its first tick. The tester tool
 * tests: 20 for {@code creativeitemsplaceafullmachine} and {@code rigfillsthemachine}, which
 * check in their first tick, and 40 for {@code turbofinisheseachjobintwentyticks}, which checks
 * at tick 20.
 */
public final class MachineUpgradeTabsAndToolsGameTests {
    /** The test machine's run time with a gold chip, tier 2. */
    private static final int GOLD_RUN_TIME_TICKS = TestMachineBlockEntity.TIER_2_RUN_TIME_TICKS;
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

    private MachineUpgradeTabsAndToolsGameTests() {
        throw new AssertionError("No instances");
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
     * D470: the top part and each upgrade that goes in, by a use, a click or a shift-click, play
     * the block's place sound once. A part that is on already, the same chip again, a chip that
     * comes out, a cobblestone in the input slot, a chip that other code puts in and a load play
     * none.
     */
    public static void anAddedPartAndAnUpgradePlayThePlaceSound(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        TestMachineBlockEntity machine = machineAt(helper, master);
        ServerPlayer player = makeMenuPlayer(helper, master);
        assertPlaceSounds(helper, machine, 0, "the base part, which plays its own");
        useItem(helper, player, master, topItem());
        assertParts(helper, master, 3);
        assertPlaceSounds(helper, machine, 1, "the top part");
        useItem(helper, player, master, topItem());
        assertPlaceSounds(helper, machine, 1, "a second top part");

        useItem(helper, player, master, ironChip());
        assertPlaceSounds(helper, machine, 2, "a use with an iron chip");
        useItem(helper, player, master, ironChip());
        assertPlaceSounds(helper, machine, 2, "a use with a second iron chip");
        useItem(helper, player, master, goldChip());
        assertPlaceSounds(helper, machine, 3, "a use with a gold chip");

        player.getInventory().clearContent();
        use(helper, player, master, Direction.NORTH);
        TestMachineMenu menu = assertMenuOpen(helper, player, machine);
        menu.clicked(TestMachine.SLOT_CHIP, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), goldChip(), 1, "the cursor");
        assertPlaceSounds(helper, machine, 3, "taking the chip out");
        menu.clicked(TestMachine.SLOT_CHIP, 0, ContainerInput.PICKUP, player);
        assertPlaceSounds(helper, machine, 4, "a click with the chip");
        menu.clicked(TestMachine.SLOT_CHIP, 0, ContainerInput.QUICK_MOVE, player);
        assertPlaceSounds(helper, machine, 4, "a shift-click on the chip");
        Inventory inventory = player.getInventory();
        inventory.clearContent();
        inventory.setItem(0, new ItemStack(goldChip()));
        int firstHotbarSlot = TestMachine.LAYOUT.slots().size() + MAIN_INVENTORY_SLOTS;
        menu.clicked(firstHotbarSlot, 0, ContainerInput.QUICK_MOVE, player);
        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), goldChip(), 1, "slot 2");
        assertPlaceSounds(helper, machine, 5, "a shift-click into the machine");
        inventory.setItem(0, new ItemStack(goldChip()));
        menu.clicked(TestMachine.SLOT_CHIP, 0, ContainerInput.SWAP, player);
        assertPlaceSounds(helper, machine, 5, "a swap with an equal chip");
        inventory.setItem(0, new ItemStack(ironChip()));
        menu.clicked(TestMachine.SLOT_CHIP, 0, ContainerInput.SWAP, player);
        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), ironChip(), 1, "slot 2");
        assertPlaceSounds(helper, machine, 6, "a swap with another chip");
        menu.setCarried(new ItemStack(Items.COBBLESTONE));
        menu.clicked(TestMachine.SLOT_INPUT, 0, ContainerInput.PICKUP, player);
        assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT), Items.COBBLESTONE, 1,
                "slot 0");
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(goldChip()));
        assertPlaceSounds(helper, machine, 6, "a cobblestone and a chip from other code");
        assertPlaceSounds(helper, savedAndLoaded(helper, machine), 0, "a load");
        helper.succeed();
    }

    /** Uses one new item on the machine's master cell, from the main hand. */
    private static void useItem(GameTestHelper helper, ServerPlayer player, BlockPos master,
            Item item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        use(helper, player, master, Direction.NORTH);
        player.closeContainer();
    }

    private static void assertPlaceSounds(GameTestHelper helper, TestMachineBlockEntity machine,
            int count, String after) {
        helper.assertValueEqual(machine.placeSounds(), count, "place sounds after " + after);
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
     * upgrade hook and sets {@code tier(0)} back to 0. The next run, with one cobblestone, a full
     * buffer and a Creative Generator beside the machine, takes the base 200 ticks: the stone
     * appears 199 ticks after the tick of progress 1.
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
        placeCreativeGenerator(helper, master);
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
     * It runs in an environment of its own ({@link NetworkLookupTestEnvironment}), because it sets
     * the static lookup ({@code MachineNetworks}); the environment's teardown puts the lookup
     * back when the batch ends, also when the test fails, times out or is stopped.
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
        helper.startSequence()
                .thenExecuteAfter(MachineMenu.TAB_CHECK_TICKS + 1,
                        () -> checkTheFarTab(helper, player, machineA, chain.get(1)))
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
     * A use on a locked machine's tab is refused before the open menu closes. A and B share
     * network id 1, and B is locked to a diamond. A player with an empty hand opens A: B's tab is
     * in reach. A payload to B leaves A's menu open and sends no close packet, so the client's
     * screen and the server's menu stay the same. The lock also guards B's upgrade slots: the
     * player's use of B with a gold chip leaves B's chip slot empty and the chip in the hand.
     * <p>
     * It runs in an environment of its own ({@link NetworkLookupTestEnvironment}), because it sets
     * the static lookup; the environment's teardown puts the lookup back when the batch ends.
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

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(goldChip()));
        use(helper, player, posA.east(3), Direction.NORTH);
        helper.assertTrue(machineB.getItem(TestMachine.SLOT_CHIP).isEmpty(),
                "a use on the locked B put " + machineB.getItem(TestMachine.SLOT_CHIP)
                        + " in its chip slot");
        assertStack(helper, player.getMainHandItem(), goldChip(), 1,
                "the main hand after a use on the locked B");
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
        MachineFrameworkGameTests.RecordingPacketListener connection =
                (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        for (Packet<?> packet : connection.sent()) {
            if (packet instanceof ClientboundContainerClosePacket) {
                count++;
            }
        }
        return count;
    }

    /**
     * The test machine's creative pair. A creative player uses {@code ASSEMBLED} on the floor:
     * both cells stand, {@code PARTS} is 3, the buffer holds 6,000 FE and the upgrade slots are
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
     * Turbo (T11): {@code /projectnublar machine turbo off}, then {@code turbo on}, run through the
     * server's command dispatcher by a level 2 source, turn turbo off and on. A powered test
     * machine with one cobblestone and no chip (a 200-tick run without turbo) then has 19 progress
     * ticks and no stone at tick 19, and its stone at tick 20. {@code turbo off} then turns turbo
     * off.
     * <p>
     * It runs in a turbo environment of its own ({@link TurboTestEnvironment}), because turbo is
     * one static switch: turbo is on when the test starts, and the batch's end turns it off also
     * when the test fails or times out.
     */
    public static void turboFinishesEachJobInTwentyTicks(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        CommandSourceStack source = commandSource(helper, master.south(START_BLOCKS),
                LevelBasedPermissionSet.GAMEMASTER);
        runCommand(helper, source, "projectnublar machine turbo off");
        helper.assertTrue(!MachineTurbo.isOn(), "turbo is on after turbo off");
        runCommand(helper, source, "projectnublar machine turbo on");
        helper.assertTrue(MachineTurbo.isOn(), "turbo is off after turbo on");
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);

        helper.runAtTickTime(TURBO_RUN_TICKS - 1, () -> {
            assertProgress(helper, machine, TURBO_RUN_TICKS - 1);
            helper.assertTrue(machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                    "the output slot holds " + machine.getItem(TestMachine.SLOT_OUTPUT)
                            + " at tick " + (TURBO_RUN_TICKS - 1));
        });
        helper.runAtTickTime(TURBO_RUN_TICKS, () -> {
            assertStack(helper, machine.getItem(TestMachine.SLOT_OUTPUT), Items.STONE, 1,
                    "the output slot at tick " + TURBO_RUN_TICKS);
            runCommand(helper, source, "projectnublar machine turbo off");
            helper.assertTrue(!MachineTurbo.isOn(), "turbo is on after turbo off");
            helper.succeed();
        });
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
     * Turbo is one static switch, so the chain test runs in a turbo environment of its own
     * ({@link TurboTestEnvironment}); the batch's end turns turbo off also when the stage fails or
     * times out.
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

        helper.onEachTick(() -> jobs.check(helper));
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

    private static Item goldChip() {
        return ItemInit.GOLD_COMPUTER_CHIP.get();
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
