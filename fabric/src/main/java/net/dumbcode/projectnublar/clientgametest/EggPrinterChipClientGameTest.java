package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.client.screen.EggPrinterScreen;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * F1.4c P14 (Task 14, D136). A survival player places an Egg Printer with its item, then
 * right-clicks it with Computer Chips and Leveling Sensors in the hand (the crosshair on the
 * printer and the right mouse button).
 *
 * <p>Code checks, on the server: with 3 Iron Chips in the hand the first click leaves 2 in the hand
 * and one Iron Chip in the printer. Ten more clicks with the Iron Chips each open the printer's
 * screen (the test closes it with Escape), and after each the hand still holds 2 and the printer
 * still one Iron Chip. A click with one Gold Chip leaves the hand empty, puts the Gold Chip in the
 * printer and drops exactly one Iron Chip at the printer. With 2 Leveling Sensors the first click
 * leaves 1 in the hand; the sensor has one kind, so nothing replaces it: ten more clicks each open
 * the screen and leave 1 in the hand.
 *
 * <p>{@code f14c_p14_dropped_chip.png}: the Egg Printer on the flat floor at noon, seen from the
 * front, with one small Iron Chip item lying on the ground beside it.
 */
public final class EggPrinterChipClientGameTest implements FabricClientGameTest {
    private static final BlockPos CORE = new BlockPos(4, -60, 2);
    private static final Vec3 STAND = Vec3.atBottomCenterOf(CORE).add(0, 0, -3);
    private static final int CHIPS = 3;
    private static final int SENSORS = 2;
    private static final int MORE_CLICKS = 10;
    private static final int IRON_SLOT = 0;
    private static final int GOLD_SLOT = 1;
    private static final int SENSOR_SLOT = 2;
    private static final int PRINTER_SLOT = 3;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            PlayerInput input = new PlayerInput(context, world);
            input.command("time set noon");
            input.gameMode(GameType.SURVIVAL);
            input.give(
                    Map.of(
                            IRON_SLOT, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get(), CHIPS),
                            GOLD_SLOT, new ItemStack(ItemInit.GOLD_COMPUTER_CHIP.get()),
                            SENSOR_SLOT, new ItemStack(ItemInit.LEVELING_SENSOR.get(), SENSORS),
                            PRINTER_SLOT, new ItemStack(BlockInit.EGG_PRINTER.get())));
            input.select(PRINTER_SLOT);
            input.useOn(STAND, CORE.below(), Direction.UP);
            world.getServer()
                    .runOnServer(server -> printer(server.overworld().getBlockEntity(CORE)));

            input.select(IRON_SLOT);
            clickPrinter(input, false);
            requireHand(input, IRON_SLOT, ItemInit.IRON_COMPUTER_CHIP.get(), CHIPS - 1);
            requireInstalled(input, ItemInit.IRON_COMPUTER_CHIP.get(), null);
            for (int click = 0; click < MORE_CLICKS; click++) {
                clickPrinter(input, true);
                requireHand(input, IRON_SLOT, ItemInit.IRON_COMPUTER_CHIP.get(), CHIPS - 1);
                requireInstalled(input, ItemInit.IRON_COMPUTER_CHIP.get(), null);
            }

            input.select(GOLD_SLOT);
            clickPrinter(input, false);
            requireHand(input, GOLD_SLOT, ItemInit.GOLD_COMPUTER_CHIP.get(), 0);
            requireInstalled(input, ItemInit.GOLD_COMPUTER_CHIP.get(), null);
            requireDroppedIronChip(input);
            input.stand(STAND, Vec3.atCenterOf(CORE));
            world.getConnection().waitForChunksRender();
            ClientGameTestScreenshots.capture(context, "f14c_p14_dropped_chip");

            input.select(SENSOR_SLOT);
            clickPrinter(input, false);
            requireHand(input, SENSOR_SLOT, ItemInit.LEVELING_SENSOR.get(), SENSORS - 1);
            requireInstalled(
                    input, ItemInit.GOLD_COMPUTER_CHIP.get(), ItemInit.LEVELING_SENSOR.get());
            for (int click = 0; click < MORE_CLICKS; click++) {
                clickPrinter(input, true);
                requireHand(input, SENSOR_SLOT, ItemInit.LEVELING_SENSOR.get(), SENSORS - 1);
            }
        }
    }

    /**
     * Right-clicks the printer. When {@code opens} the click must open its screen, which the test
     * closes; else no screen may open.
     */
    private static void clickPrinter(PlayerInput input, boolean opens) {
        input.useAt(
                STAND,
                PlayerInput.faceCentre(CORE, Direction.NORTH),
                EggPrinterChipClientGameTest::isPrinter);
        if (opens) {
            input.context.waitForScreen(EggPrinterScreen.class);
            input.closeScreen();
        } else {
            input.context.waitTicks(2);
            input.context.runOnClient(client ->
                    require(
                            client.gui.screen() == null,
                            "The click that installs an item opened " + client.gui.screen()));
        }
    }

    private static void requireHand(PlayerInput input, int slot, Item item, int count) {
        ItemStack hand = input.stack(slot);
        require(
                count == 0 ? hand.isEmpty() : hand.is(item) && hand.getCount() == count,
                "The hand holds " + hand + ", not " + count + " of " + item);
    }

    private static void requireInstalled(PlayerInput input, Item chip, @Nullable Item sensor) {
        input.world
                .getServer()
                .runOnServer(server -> {
                    EggPrinterBlockEntity printer =
                            printer(server.overworld().getBlockEntity(CORE));
                    require(
                            printer.getChip().is(chip) && printer.getChip().getCount() == 1,
                            "The printer holds the chip "
                                    + printer.getChip()
                                    + ", not one "
                                    + chip);
                    require(
                            sensor == null
                                    ? printer.getSensor().isEmpty()
                                    : printer.getSensor().is(sensor)
                                            && printer.getSensor().getCount() == 1,
                            "The printer holds the sensor " + printer.getSensor());
                });
    }

    private static void requireDroppedIronChip(PlayerInput input) {
        input.world
                .getServer()
                .runOnServer(server -> {
                    List<ItemEntity> drops =
                            server.overworld()
                                    .getEntitiesOfClass(
                                            ItemEntity.class, new AABB(CORE).inflate(2));
                    require(
                            drops.size() == 1
                                    && drops.getFirst()
                                            .getItem()
                                            .is(ItemInit.IRON_COMPUTER_CHIP.get())
                                    && drops.getFirst().getItem().getCount() == 1,
                            "The swap dropped "
                                    + drops.stream().map(ItemEntity::getItem).toList()
                                    + ", not one Iron Chip");
                });
    }

    private static EggPrinterBlockEntity printer(Object blockEntity) {
        require(
                blockEntity instanceof EggPrinterBlockEntity,
                "No Egg Printer at " + CORE + ": " + blockEntity);
        return (EggPrinterBlockEntity) blockEntity;
    }

    private static boolean isPrinter(BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        return pos.equals(CORE) || pos.equals(CORE.above());
    }
}
