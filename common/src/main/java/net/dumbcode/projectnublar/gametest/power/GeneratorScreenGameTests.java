package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * GameTests of the generator screen's menu (F1.11 Task 10, D512): the values that the screen shows
 * reach the client whole, and the screen's On/Off button switches the generator on the server. The
 * players are menu players ({@link MachineFrameworkGameTests#makeMenuPlayer}), whose connection
 * keeps the packets that the server sends. They live here, not beside the other generator tests,
 * because the menu package may not be used from {@code gametest.machine} (plan decision 26: it
 * would close a package cycle). Every test uses the herd arena template and {@code
 * minecraft:default} with the default config. {@link PowerTestInit} registers the bodies, and
 * {@code ModGameTestProvider} writes their test instances.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 40 for {@code
 * thegeneratormenusyncsburnandenergy} (2 ticks), 20 for {@code
 * thescreenbuttonswitchesthegeneratorontheserver} (its first tick).
 */
public final class GeneratorScreenGameTests {
    /** Where the generator stands. */
    private static final BlockPos GENERATOR = new BlockPos(3, FLOOR_Y, 3);

    /**
     * Where the second generator stands, away from the first one: the Creative Generator of the
     * sync test, the second Basic Generator of the button test.
     */
    private static final BlockPos SECOND_GENERATOR = new BlockPos(7, FLOOR_Y, 3);

    /** The coal in the generator's slot. */
    private static final int COAL = 4;

    /** The furnace burn time of one coal. */
    private static final int COAL_BURN_TICKS = 1600;

    /** The default output of a Basic Generator, its network's supply when it stands alone. */
    private static final int OUTPUT_FE_PER_TICK = 200;

    /** The rated output of the Creative Generator, its network's supply when it stands alone. */
    private static final int CREATIVE_OUTPUT_FE_PER_TICK = 256;

    /** The network demand that the sync test shows the generator: the concept's load. */
    private static final int SHOWN_DEMAND_FE_PER_TICK = 180;

    /** Ticks a burning generator runs before the sync test reads its menu. */
    private static final int MENU_SYNC_TICKS = 2;

    /** A distance from the generator out of the player's reach of a container. */
    private static final int FAR_BLOCKS = 20;

    private GeneratorScreenGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks that each generator's menu title uses its block's translation key. */
    public static void theGeneratorTitleIsItsBlockName(GameTestHelper helper) {
        GeneratorBlockEntity basic = placeGenerator(helper, GENERATOR);
        helper.setBlock(SECOND_GENERATOR, BlockInit.CREATIVE_GENERATOR.get());
        GeneratorBlockEntity creative =
                helper.getBlockEntity(SECOND_GENERATOR, GeneratorBlockEntity.class);

        helper.assertValueEqual(
                basic.getDisplayName(),
                Component.translatable("block.projectnublar.basic_generator"),
                "Basic Generator menu title");
        helper.assertValueEqual(
                creative.getDisplayName(),
                Component.translatable("block.projectnublar.creative_generator"),
                "Creative Generator menu title");
        helper.succeed();
    }

    /**
     * A player opens a burning Basic Generator's menu, and a second player a full Creative
     * Generator's (99,999 FE, more than one 16-bit data slot holds). After 2 ticks each menu holds
     * its generator's values, and a client menu built from the data packets that the server sent
     * (each one written to the wire and read back, as 16-bit numbers) holds the same: the stored
     * energy and the buffer size, the burn ticks left and of the lit item, the switch, the tripped
     * and burning flags, the network's load and the creative flag.
     */
    public static void theGeneratorMenuSyncsBurnAndEnergy(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeGenerator(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL, COAL));
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        player.openMenu(generator);
        GeneratorMenu menu = assertGeneratorMenu(helper, player);
        helper.setBlock(SECOND_GENERATOR, BlockInit.CREATIVE_GENERATOR.get());
        GeneratorBlockEntity creative =
                helper.getBlockEntity(SECOND_GENERATOR, GeneratorBlockEntity.class);
        ServerPlayer creativePlayer =
                MachineFrameworkGameTests.makeMenuPlayer(helper, SECOND_GENERATOR);
        creativePlayer.openMenu(creative);
        GeneratorMenu creativeMenu = assertGeneratorMenu(helper, creativePlayer);

        helper.startSequence()
                .thenExecuteAfter(
                        MENU_SYNC_TICKS,
                        () -> {
                            assertBasicMenuSynced(helper, generator, player, menu);
                            assertCreativeMenuSynced(
                                    helper, creative, creativePlayer, creativeMenu);
                        })
                .thenSucceed();
    }

    /** One shift-click fills a single destination range and leaves any excess at its source. */
    public static void largeGeneratorBaseShiftClickStopsAfterOneMove(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeGenerator(helper, GENERATOR);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        player.openMenu(generator);
        GeneratorMenu menu = assertGeneratorMenu(helper, player);
        Inventory inventory = player.getInventory();

        // In the one-slot menu the first main slot is 1 and the first hotbar slot is 28.
        generator.setItem(0, new ItemStack(Items.COAL, 32));
        inventory.setItem(9, new ItemStack(Items.COAL, 64));
        int changes = inventory.getTimesChanged();
        menu.clicked(1, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertValueEqual(generator.getItem(0).getCount(), 64, "fuel from inventory");
        helper.assertValueEqual(inventory.getItem(9).getCount(), 32, "left in inventory");
        helper.assertTrue(inventory.getItem(0).isEmpty(), "inventory spilled into hotbar");
        helper.assertTrue(inventory.getTimesChanged() > changes, "source was not marked changed");

        inventory.clearContent();
        generator.setItem(0, new ItemStack(Items.COAL, 32));
        inventory.setItem(0, new ItemStack(Items.COAL, 64));
        menu.clicked(28, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertValueEqual(generator.getItem(0).getCount(), 64, "fuel from hotbar");
        helper.assertValueEqual(inventory.getItem(0).getCount(), 32, "left in hotbar");
        helper.assertTrue(inventory.getItem(9).isEmpty(), "hotbar spilled into inventory");

        // Leave space for only 32 coal in the hotbar and ample room in the main inventory.
        for (int slot = 1; slot < 9; slot++) {
            inventory.setItem(slot, new ItemStack(Items.STONE, 64));
        }
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertValueEqual(inventory.getItem(0).getCount(), 64, "coal in the hotbar");
        helper.assertValueEqual(generator.getItem(0).getCount(), 32, "left in the generator");
        helper.assertTrue(inventory.getItem(9).isEmpty(), "fuel spilled into inventory");
        helper.succeed();
    }

    /** All four fuel slots belong to the same destination range for one shift-click. */
    public static void largeGeneratorBaseShiftClickFillsSeveralFuelSlots(GameTestHelper helper) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        GeneratorMenu menu = new FourSlotMenu(player);
        menu.getSlot(0).setByPlayer(new ItemStack(Items.COAL, 32));
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 64));
        ItemStack result = menu.quickMoveStack(player, 4);
        helper.assertTrue(result.isEmpty(), "a successful move requested another move");
        helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 64, "first fuel slot");
        helper.assertValueEqual(menu.getSlot(1).getItem().getCount(), 32, "second fuel slot");
        helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "coal left at source");
        helper.succeed();
    }

    /** Exercises the base menu's four-slot layout before the Large Generator has a block. */
    private static final class FourSlotMenu extends GeneratorMenu {
        FourSlotMenu(ServerPlayer player) {
            super(
                    MenuTypeInit.GENERATOR_MENU.get(),
                    0,
                    player.getInventory(),
                    new SimpleContainer(4),
                    new SimpleContainerData(DATA_SLOT_COUNT),
                    List.of(
                            new FuelSlot(8, 21),
                            new FuelSlot(26, 21),
                            new FuelSlot(8, 39),
                            new FuelSlot(26, 39)),
                    100,
                    VALUE_COUNT);
        }
    }

    /** Checks the burning Basic Generator's menu, on the server and on the client. */
    private static void assertBasicMenuSynced(
            GameTestHelper helper,
            GeneratorBlockEntity generator,
            ServerPlayer player,
            GeneratorMenu menu) {
        // The network shows its load once a second; this shows it now.
        generator.showLoad(SHOWN_DEMAND_FE_PER_TICK, OUTPUT_FE_PER_TICK);
        EnergyStorage storage = generator.getEnergyStorage();
        helper.assertTrue(
                storage.getEnergy() > 0 && generator.burnTicksLeft() > 0,
                "the generator did not burn: "
                        + storage.getEnergy()
                        + " FE, "
                        + generator.burnTicksLeft()
                        + " burn ticks left");
        int[] expected = new int[GeneratorMenu.VALUE_COUNT];
        expected[GeneratorMenu.STORED_ENERGY] = storage.getEnergy();
        expected[GeneratorMenu.CAPACITY] = storage.getCapacity();
        expected[GeneratorMenu.BURN_TICKS_LEFT] = generator.burnTicksLeft();
        expected[GeneratorMenu.LIT_ITEM_BURN_TICKS] = COAL_BURN_TICKS;
        expected[GeneratorMenu.SWITCHED_ON] = 1;
        expected[GeneratorMenu.BURNING] = 1;
        expected[GeneratorMenu.LOAD_DEMAND] = SHOWN_DEMAND_FE_PER_TICK;
        expected[GeneratorMenu.LOAD_SUPPLY] = OUTPUT_FE_PER_TICK;
        assertMenuSynced(helper, player, menu, expected, "Basic Generator");
    }

    /**
     * Checks the full Creative Generator's menu, on the server and on the client: its energy and
     * buffer are above 32,767 FE, so each crosses the wire in two data slots.
     */
    private static void assertCreativeMenuSynced(
            GameTestHelper helper,
            GeneratorBlockEntity creative,
            ServerPlayer player,
            GeneratorMenu menu) {
        creative.showLoad(SHOWN_DEMAND_FE_PER_TICK, CREATIVE_OUTPUT_FE_PER_TICK);
        EnergyStorage storage = creative.getEnergyStorage();
        helper.assertTrue(
                storage.getEnergy() > Short.MAX_VALUE && storage.getCapacity() > Short.MAX_VALUE,
                "the Creative Generator holds "
                        + storage.getEnergy()
                        + " of "
                        + storage.getCapacity()
                        + " FE, not more than one data slot holds");
        int[] expected = new int[GeneratorMenu.VALUE_COUNT];
        expected[GeneratorMenu.STORED_ENERGY] = storage.getEnergy();
        expected[GeneratorMenu.CAPACITY] = storage.getCapacity();
        expected[GeneratorMenu.SWITCHED_ON] = 1;
        expected[GeneratorMenu.BURNING] = 1;
        expected[GeneratorMenu.LOAD_DEMAND] = SHOWN_DEMAND_FE_PER_TICK;
        expected[GeneratorMenu.LOAD_SUPPLY] = CREATIVE_OUTPUT_FE_PER_TICK;
        expected[GeneratorMenu.CREATIVE] = 1;
        assertMenuSynced(helper, player, menu, expected, "Creative Generator");
    }

    /**
     * Sends the menu's changes, then checks that the server's menu and a client menu built from the
     * sent packets hold {@code expected}, by value index.
     */
    private static void assertMenuSynced(
            GameTestHelper helper,
            ServerPlayer player,
            GeneratorMenu menu,
            int[] expected,
            String what) {
        menu.broadcastChanges();
        GeneratorMenu client = clientCopy(helper, player, menu);
        for (int index = 0; index < GeneratorMenu.VALUE_COUNT; index++) {
            helper.assertValueEqual(
                    menu.value(index),
                    expected[index],
                    what + " menu value " + index + " on the server");
            helper.assertValueEqual(
                    client.value(index),
                    expected[index],
                    what + " menu value " + index + " on the client");
        }
    }

    /**
     * The screen's switch button, the vanilla menu-button click with {@link
     * GeneratorMenu#SWITCH_BUTTON_ID}, switches the generator off and on again on the server,
     * through the game's own packet handler. Another button id changes nothing. A second player's
     * click acts only on the menu that player has open (a second generator's), not on the first
     * generator. A click on a menu that is no longer valid (its player is out of reach) changes
     * nothing.
     */
    public static void theScreenButtonSwitchesTheGeneratorOnTheServer(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeGenerator(helper, GENERATOR);
        GeneratorBlockEntity second = placeGenerator(helper, SECOND_GENERATOR);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        player.openMenu(generator);
        GeneratorMenu menu = assertGeneratorMenu(helper, player);

        clickButton(player, menu.containerId, GeneratorMenu.SWITCH_BUTTON_ID);
        helper.assertTrue(!generator.isSwitchedOn(), "the button did not switch the generator off");
        helper.assertValueEqual(
                menu.value(GeneratorMenu.SWITCHED_ON), 0, "the menu's switch after the click");
        clickButton(player, menu.containerId, GeneratorMenu.SWITCH_BUTTON_ID);
        helper.assertTrue(generator.isSwitchedOn(), "a second click did not switch it on again");

        clickButton(player, menu.containerId, GeneratorMenu.SWITCH_BUTTON_ID + 1);
        helper.assertTrue(generator.isSwitchedOn(), "another button id switched the generator");

        ServerPlayer other = MachineFrameworkGameTests.makeMenuPlayer(helper, SECOND_GENERATOR);
        other.openMenu(second);
        GeneratorMenu otherMenu = assertGeneratorMenu(helper, other);
        clickButton(other, otherMenu.containerId, GeneratorMenu.SWITCH_BUTTON_ID);
        helper.assertTrue(
                generator.isSwitchedOn(),
                "a click in another player's menu switched the first generator");
        helper.assertTrue(
                !second.isSwitchedOn(),
                "the other player's click did not switch the generator of its open menu");

        MachineFrameworkGameTests.standAt(helper, player, GENERATOR, FAR_BLOCKS);
        helper.assertTrue(
                !menu.stillValid(player), "the menu is still valid " + FAR_BLOCKS + " blocks away");
        helper.assertTrue(
                !menu.clickMenuButton(player, GeneratorMenu.SWITCH_BUTTON_ID),
                "a menu that is no longer valid took the click");
        helper.assertTrue(generator.isSwitchedOn(), "a click on an invalid menu switched it");
        helper.succeed();
    }

    /** Sends a menu-button click as the client's packet, through the server's own handler. */
    private static void clickButton(ServerPlayer player, int containerId, int buttonId) {
        player.connection.handleContainerButtonClick(
                new ServerboundContainerButtonClickPacket(containerId, buttonId));
    }

    private static GeneratorMenu assertGeneratorMenu(GameTestHelper helper, Player player) {
        if (!(player.containerMenu instanceof GeneratorMenu menu)) {
            throw helper.assertionException(
                    Component.literal(
                            "the player's open menu is "
                                    + player.containerMenu
                                    + ", not a generator menu"));
        }
        return menu;
    }

    /**
     * Builds a client's generator menu from the data packets that the server sent for {@code menu},
     * each one written and read back through the packet's own codec.
     */
    private static GeneratorMenu clientCopy(
            GameTestHelper helper, ServerPlayer player, GeneratorMenu menu) {
        Player clientPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        GeneratorMenu client = new GeneratorMenu(menu.containerId, clientPlayer.getInventory());
        List<Packet<?>> sent =
                ((MachineFrameworkGameTests.RecordingPacketListener) player.connection).sent();
        for (Packet<?> packet : sent) {
            if (packet instanceof ClientboundContainerSetDataPacket data
                    && data.getContainerId() == menu.containerId) {
                FriendlyByteBuf wire = new FriendlyByteBuf(Unpooled.buffer());
                ClientboundContainerSetDataPacket.STREAM_CODEC.encode(wire, data);
                ClientboundContainerSetDataPacket read =
                        ClientboundContainerSetDataPacket.STREAM_CODEC.decode(wire);
                client.setData(read.getId(), read.getValue());
            }
        }
        return client;
    }
}
