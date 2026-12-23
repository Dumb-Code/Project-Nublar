package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * F1.8 I4. Crafts the five parts (the lid with each of two lights), three bulbs and two containers
 * in survival. Each picture shows the grid and its result, including an empty result for dirt in
 * place of the lantern. Five inventory pictures show the upgrade effects.
 */
public final class IncubatorCraftsClientGameTest implements FabricClientGameTest {
    private static final String PREFIX = "f18_i04_";
    private static final int STORAGE = 9;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            SyringeScene player = new SyringeScene(context, world);
            ProcessorScene scene = player.scene;
            scene.scene.place(MASTER, Blocks.CRAFTING_TABLE);
            player.survival();
            List<Row> rows = rows();
            CraftingTableScene table = new CraftingTableScene(scene);
            for (Row row : rows) {
                table.craft(
                        row.name(),
                        row::ingredient,
                        client -> checkPreview(client, row),
                        () -> scene.capture(PREFIX + row.name()),
                        menu -> checkCraft(menu, row));
            }
            Row wrong = new Row("wrong_light", "LDLI.I...", Items.AIR, List.of());
            table.layGrid(wrong::ingredient);
            scene.scene.machines.sync();
            context.runOnClient(client -> checkPreview(client, wrong));
            world.getServer()
                    .runOnServer(server ->
                            checkGrid(
                                    (CraftingMenu)
                                            world.getConnection().getServerPlayer().containerMenu,
                                    wrong));
            scene.capture(PREFIX + wrong.name());
            scene.close();

            // Leave room beside the inventory for the full effect of each bulb.
            try (Restore _ = scene.window(new WindowSize(1440, 900, 2))) {
                for (Row row : rows) {
                    if (!row.tooltip().isEmpty()) {
                        scene.give(Map.of(STORAGE, new ItemStack(row.result())));
                        player.showTooltip(
                                STORAGE, row.tooltip(), PREFIX + "tooltip_" + row.name());
                    }
                }
            }
        }
    }

    private static List<Row> rows() {
        return List.of(
                part("base", "IFIUUU...", IncubatorMachine.BASE),
                part("nest", "I.IINI...", IncubatorMachine.NEST),
                part("lid_lantern", "LALI.I...", IncubatorMachine.LID),
                part("lid_redstone_lamp", "LMLI.I...", IncubatorMachine.LID),
                part("arm_base", ".C.IRI...", IncubatorMachine.ARM_BASE),
                part("arm", "I.I.I.ROR", IncubatorMachine.ARM),
                new Row(
                        "warm_bulb",
                        ".L.IRI.I.",
                        ItemInit.WARM_BULB.get(),
                        List.of(
                                "Warm Bulb",
                                "Incubator bulb: eggs are ready in 25 minutes. Light 11")),
                new Row(
                        "warmer_bulb",
                        ".L.ORO.I.",
                        ItemInit.WARMER_BULB.get(),
                        List.of(
                                "Warmer Bulb",
                                "Incubator bulb: eggs are ready in 20 minutes. Light 13")),
                new Row(
                        "hot_bulb",
                        ".L.BRB.O.",
                        ItemInit.HOT_BULB.get(),
                        List.of(
                                "Hot Bulb",
                                "Incubator bulb: eggs are ready in 15 minutes. Light 15")),
                new Row(
                        "small_container",
                        "IWIWXWIWI",
                        ItemInit.SMALL_CONTAINER_UPGRADE.get(),
                        List.of("Small Container", "Incubator container: holds 150 plant matter")),
                new Row(
                        "large_container",
                        "OWOWXWOWO",
                        ItemInit.LARGE_CONTAINER_UPGRADE.get(),
                        List.of("Large Container", "Incubator container: holds 200 plant matter")));
    }

    private static Row part(String name, String grid, int part) {
        return new Row(name, grid, BlockInit.INCUBATOR.partItems().get(part).get(), List.of());
    }

    private static void checkCraft(CraftingMenu menu, Row row) {
        require(
                ItemStack.matches(menu.getCarried(), new ItemStack(row.result()))
                        && !menu.getResultSlot().hasItem(),
                "Taking "
                        + row.name()
                        + " left "
                        + menu.getCarried()
                        + " on the cursor and "
                        + menu.getResultSlot().getItem()
                        + " in the result slot");
    }

    private static void checkPreview(Minecraft client, Row row) {
        require(
                client.gameMode.getPlayerMode() == GameType.SURVIVAL,
                "Expected the survival crafting table");
        checkGrid(CraftingTableScene.menu(client), row);
    }

    private static void checkGrid(CraftingMenu menu, Row row) {
        for (int cell = 0; cell < 9; cell++) {
            ItemStack stack = menu.getInputGridSlots().get(cell).getItem();
            require(
                    ItemStack.matches(stack, row.ingredient(cell)),
                    row.name() + " cell " + cell + " has " + stack);
        }
        ItemStack result = menu.getResultSlot().getItem();
        require(
                ItemStack.matches(result, new ItemStack(row.result())),
                row.name() + " previews " + result);
    }

    /** The nine cells in reading order and the lines to find on a finished upgrade. */
    private record Row(String name, String grid, Item result, List<String> tooltip) {
        ItemStack ingredient(int cell) {
            char letter = grid.charAt(cell);
            if (letter == '.') {
                return ItemStack.EMPTY;
            }
            return new ItemStack(
                    switch (letter) {
                        case 'I' -> Items.IRON_INGOT;
                        case 'F' -> Items.FURNACE;
                        case 'U' -> Items.QUARTZ_SLAB;
                        case 'N' -> Items.IRON_NUGGET;
                        case 'L' -> Items.GLASS;
                        case 'A' -> Items.LANTERN;
                        case 'M' -> Items.REDSTONE_LAMP;
                        case 'D' -> Items.DIRT;
                        case 'C' -> Items.COPPER_INGOT;
                        case 'R' -> Items.REDSTONE;
                        case 'O' -> Items.GOLD_INGOT;
                        case 'B' -> Items.BLAZE_POWDER;
                        case 'W' -> Items.WOOL.white();
                        case 'X' -> Items.CHEST;
                        default ->
                                throw new IllegalArgumentException("Unknown ingredient " + letter);
                    });
        }
    }
}
