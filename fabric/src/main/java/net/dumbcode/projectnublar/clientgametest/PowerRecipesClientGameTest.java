package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.List;

/**
 * Survival crafting of the two lab-power recipes.
 *
 * <p>{@code f111_p08_basic_generator}: the 3x3 grid has iron across the top, copper flanking a
 * furnace, and redstone between two iron ingots along the bottom. The output is one Basic
 * Generator. {@code f111_p08_power_conduit}: copper fills the top and bottom rows, redstone fills
 * the middle row and the output shows a stack of 16 Power Conduits.
 *
 * <p>Golden templates: each picture compares the crafting screen left of the toast column and the
 * result slot below the toasts. The recipe and advancement toasts at the top right change while
 * they slide and are left out, as is the survival health row under the screen.
 */
public final class PowerRecipesClientGameTest implements FabricClientGameTest {
    private static final BlockPos TABLE = Fixture.MASTER;
    // The toasts cover x 534 and up, from the top down to y 128.
    private static final Region CRAFTING_SCREEN = new Region(250, 76, 284, 330);
    private static final List<Part> CRAFTING_PARTS =
            List.of(new Part("result", new Region(486, 132, 48, 58)));
    private static final List<Item> GENERATOR_GRID =
            List.of(
                    Items.IRON_INGOT,
                    Items.IRON_INGOT,
                    Items.IRON_INGOT,
                    Items.COPPER_INGOT,
                    Items.FURNACE,
                    Items.COPPER_INGOT,
                    Items.IRON_INGOT,
                    Items.REDSTONE,
                    Items.IRON_INGOT);
    private static final List<Item> CONDUIT_GRID =
            List.of(
                    Items.COPPER_INGOT,
                    Items.COPPER_INGOT,
                    Items.COPPER_INGOT,
                    Items.REDSTONE,
                    Items.REDSTONE,
                    Items.REDSTONE,
                    Items.COPPER_INGOT,
                    Items.COPPER_INGOT,
                    Items.COPPER_INGOT);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(settings -> {
                            ClientGameTestScreenshots.configureWorld(settings);
                            // A survival craft earns advancements; their chat lines would stop
                            // the chat-free capture.
                            settings.getGameRules()
                                    .set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
                        })
                        .create()) {
            Scene scene = new Scene(context, world);
            scene.place(TABLE, Blocks.CRAFTING_TABLE);
            scene.command("gamemode survival @p");
            craft(
                    scene,
                    new Recipe(
                            GENERATOR_GRID,
                            BlockInit.BASIC_GENERATOR.get().asItem(),
                            1,
                            "f111_p08_basic_generator"));
            craft(
                    scene,
                    new Recipe(
                            CONDUIT_GRID,
                            BlockInit.POWER_CONDUIT.get().asItem(),
                            16,
                            "f111_p08_power_conduit"));
        }
    }

    private static void craft(Scene scene, Recipe recipe) {
        stockHotbar(scene, recipe);
        scene.machines.use(TABLE, Direction.NORTH);
        scene.context.waitForScreen(CraftingScreen.class);
        placeIngredients(scene, recipe);
        scene.context.waitFor(client ->
                client.gui.screen() instanceof CraftingScreen screen
                        && resultMatches(screen.getMenu().getResultSlot(), recipe));
        scene.machines.pointAtGui(2, 2);
        scene.context.runOnClient(client -> checkPreview(client, recipe));
        ClientGameTestScreenshots.captureAndCompare(
                scene.context, recipe.screenshot(), CRAFTING_SCREEN, CRAFTING_PARTS);

        scene.context.runOnClient(client -> click(client, menu(client).getResultSlot()));
        scene.machines.sync();
        scene.world
                .getServer()
                .runOnServer(server -> {
                    var player = scene.world.getConnection().getServerPlayer();
                    require(
                            player.gameMode() == GameType.SURVIVAL
                                    && player.containerMenu instanceof CraftingMenu,
                            "The player must craft at a table in survival");
                    CraftingMenu menu = (CraftingMenu) player.containerMenu;
                    require(
                            matches(menu.getCarried(), recipe.result(), recipe.count())
                                    && menu.getInputGridSlots().stream()
                                            .allMatch(slot -> !slot.hasItem())
                                    && !menu.getResultSlot().hasItem(),
                            "Crafting did not consume all nine ingredients and take the expected"
                                    + " yield");
                });
        scene.context.runOnClient(client -> client.gui.screen().onClose());
        scene.machines.sync();
    }

    private static void stockHotbar(Scene scene, Recipe recipe) {
        scene.command("clear @p");
        scene.world
                .getServer()
                .runOnServer(server -> {
                    var player = scene.world.getConnection().getServerPlayer();
                    require(
                            player.gameMode() == GameType.SURVIVAL,
                            "Could not enter survival to craft");
                    for (int index = 0; index < recipe.grid().size(); index++) {
                        player.getInventory()
                                .setItem(index, new ItemStack(recipe.grid().get(index)));
                    }
                    player.inventoryMenu.broadcastChanges();
                });
        scene.world.getConnection().waitForClientboundPackets();
    }

    private static void placeIngredients(Scene scene, Recipe recipe) {
        for (int index = 0; index < recipe.grid().size(); index++) {
            int cell = index;
            scene.context.runOnClient(client -> {
                CraftingMenu menu = menu(client);
                Slot hotbar =
                        menu.slots.stream()
                                .filter(slot ->
                                        slot.container == client.player.getInventory()
                                                && slot.getContainerSlot() == cell)
                                .findFirst()
                                .orElseThrow(() ->
                                        new IllegalStateException("Missing hotbar slot " + cell));
                require(
                        matches(hotbar.getItem(), recipe.grid().get(cell), 1),
                        "The survival inventory lacks the ingredient for grid cell " + cell);
                click(client, hotbar);
                click(client, menu.getInputGridSlots().get(cell));
            });
            scene.machines.sync();
        }
    }

    private static void checkPreview(Minecraft client, Recipe recipe) {
        require(
                client.level.getBlockState(TABLE).is(Blocks.CRAFTING_TABLE)
                        && client.gameMode.getPlayerMode() == GameType.SURVIVAL,
                "The recipe preview requires a real crafting table and a survival player");
        CraftingMenu menu = menu(client);
        require(resultMatches(menu.getResultSlot(), recipe), "Incorrect recipe result");
        for (int index = 0; index < recipe.grid().size(); index++) {
            require(
                    matches(
                            menu.getInputGridSlots().get(index).getItem(),
                            recipe.grid().get(index),
                            1),
                    "Wrong ingredient in grid cell " + index + " for " + recipe.screenshot());
        }
    }

    private static CraftingMenu menu(Minecraft client) {
        require(
                client.gui.screen() instanceof CraftingScreen,
                "The crafting table screen is closed");
        return ((CraftingScreen) client.gui.screen()).getMenu();
    }

    private static void click(Minecraft client, Slot slot) {
        client.gameMode.handleContainerInput(
                menu(client).containerId, slot.index, 0, ContainerInput.PICKUP, client.player);
    }

    private static boolean resultMatches(Slot slot, Recipe recipe) {
        return matches(slot.getItem(), recipe.result(), recipe.count());
    }

    private static boolean matches(ItemStack stack, Item item, int count) {
        return stack.is(item) && stack.getCount() == count;
    }

    private record Recipe(List<Item> grid, Item result, int count, String screenshot) {
        private Recipe {
            grid = List.copyOf(grid);
        }
    }
}
