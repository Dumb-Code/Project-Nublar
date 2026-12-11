package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * F1.3 P8. A survival player crafts the eight Processor recipes at a crafting table with the mouse,
 * one ingredient at a time.
 *
 * <p>Code checks per recipe: the player is in survival; the grid holds exactly the approved
 * ingredients and the result slot shows the item with its count; taking the result empties the grid
 * and leaves no ingredient in the inventory. A test tube craft gives 3 tubes, every other one gives
 * one item.
 *
 * <p>All eight pictures have templates ({@link ScreenTemplate}): the panel, the recipe grid and the
 * result slot.
 *
 * <p>Every picture shows the grey crafting table screen over the darkened world: the 3 x 3 grid on
 * the left, an arrow and the result slot on the right, and an empty inventory below. The rows of
 * each grid from top to bottom, with "-" for an empty place:
 *
 * <ul>
 *   <li>{@code f13_p08_processor_base.png}: iron ingot, bucket, iron ingot; three quartz slabs;
 *       nothing. The result is a small low, light grey machine base.
 *   <li>{@code f13_p08_processor_body.png}: -, gold ingot, -; iron ingot, grindstone, iron ingot;
 *       iron ingot, redstone, iron ingot. The result is a light grey machine drum with a blue
 *       screen.
 *   <li>{@code f13_p08_processor_lid.png}: -, iron ingot, -; three iron ingots; nothing. The result
 *       is a flat dark grey cap.
 *   <li>{@code f13_p08_processor_tanks.png}: glass, iron ingot, glass; glass, -, glass; glass, iron
 *       ingot, glass. The result is two small blue tanks.
 *   <li>{@code f13_p08_iron_filter.png}: -, iron ingot, -; iron ingot, iron bars, iron ingot; -,
 *       iron ingot, -. The result is a dark round filter with a light grey rim.
 *   <li>{@code f13_p08_gold_filter.png}: the same cross with gold ingots around the iron bars. The
 *       result is a round filter with a gold rim.
 *   <li>{@code f13_p08_diamond_filter.png}: -, diamond, -; gold ingot, iron bars, gold ingot; -,
 *       diamond, -. The result is a round filter with a light blue rim.
 *   <li>{@code f13_p08_test_tube.png}: three glass blocks in the left column. The result is an
 *       empty test tube with the number 3.
 * </ul>
 */
public final class ProcessorRecipesClientGameTest implements FabricClientGameTest {
    private static final int GRID_WIDTH = 3;
    private static final int FIRST_STORAGE_SLOT = 9;
    private static final char NOTHING = '.';

    /** The letters of the approved recipe table. */
    private static final Map<Character, Item> LETTERS =
            Map.of(
                    'I', Items.IRON_INGOT,
                    'O', Items.GOLD_INGOT,
                    'D', Items.DIAMOND,
                    'R', Items.REDSTONE,
                    'L', Items.GLASS,
                    'U', Items.QUARTZ_SLAB,
                    'B', Items.BUCKET,
                    'G', Items.GRINDSTONE,
                    'X', Items.IRON_BARS);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.scene.place(MASTER, Blocks.CRAFTING_TABLE);
            scene.command("gamemode survival @p");
            context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL);
            List<Recipe> recipes = recipes();
            require(recipes.size() == 8, "The approved table has eight rows");
            recipes.forEach(recipe -> craft(scene, recipe));
        }
    }

    private static List<Recipe> recipes() {
        return List.of(
                new Recipe("processor_base", "IBIUUU...", part(ProcessorMachine.BASE), 1),
                new Recipe("processor_body", ".O.IGIIRI", part(ProcessorMachine.BODY), 1),
                new Recipe("processor_lid", ".I.III...", part(ProcessorMachine.LID), 1),
                new Recipe("processor_tanks", "LILL.LLIL", part(ProcessorMachine.TANKS), 1),
                new Recipe("iron_filter", ".I.IXI.I.", ItemInit.IRON_FILTER.get(), 1),
                new Recipe("gold_filter", ".O.OXO.O.", ItemInit.GOLD_FILTER.get(), 1),
                new Recipe("diamond_filter", ".D.OXO.D.", ItemInit.DIAMOND_FILTER.get(), 1),
                new Recipe("test_tube", "L..L..L..", ItemInit.TEST_TUBE_ITEM.get(), 3));
    }

    private static Item part(int index) {
        return BlockInit.PROCESSOR_MACHINE.partItems().get(index).get();
    }

    private static void craft(ProcessorScene scene, Recipe recipe) {
        Map<Integer, ItemStack> ingredients = new HashMap<>();
        for (int cell = 0; cell < GRID_WIDTH * GRID_WIDTH; cell++) {
            if (recipe.grid().charAt(cell) != NOTHING) {
                ingredients.put(FIRST_STORAGE_SLOT + cell, recipe.ingredient(cell));
            }
        }
        scene.give(ingredients);
        scene.scene.machines.use(MASTER, Direction.NORTH);
        scene.context.waitForScreen(CraftingScreen.class);
        for (int storage : ingredients.keySet()) {
            int cell = storage - FIRST_STORAGE_SLOT;
            int gridSlot =
                    scene.context.computeOnClient(
                            client -> menu(client).getInputGridSlots().get(cell).index);
            scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(storage));
            scene.clickSlot(Panel.CRAFTING, gridSlot);
        }
        scene.parkMouse();
        scene.context.waitFor(client ->
                client.gui.screen() instanceof CraftingScreen screen
                        && screen.getMenu().getResultSlot().hasItem());
        scene.context.runOnClient(client -> checkPreview(client, recipe));
        scene.captureStill("f13_p08_" + recipe.name(), Panel.CRAFTING, ScreenTemplate.CRAFTING);

        int resultSlot =
                scene.context.computeOnClient(client -> menu(client).getResultSlot().index);
        scene.clickSlot(Panel.CRAFTING, resultSlot);
        scene.world.getServer().runOnServer(server -> checkCraft(scene, recipe));
        scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(FIRST_STORAGE_SLOT));
        scene.close();
    }

    private static void checkPreview(Minecraft client, Recipe recipe) {
        require(
                client.gameMode.getPlayerMode() == GameType.SURVIVAL,
                "The recipes must craft in survival");
        CraftingMenu menu = menu(client);
        for (int cell = 0; cell < GRID_WIDTH * GRID_WIDTH; cell++) {
            ItemStack placed = menu.getInputGridSlots().get(cell).getItem();
            require(
                    ItemStack.matches(placed, recipe.ingredient(cell)),
                    "Grid place " + cell + " of " + recipe.name() + " holds " + placed);
        }
        requireResult(menu.getResultSlot().getItem(), recipe);
    }

    private static void checkCraft(ProcessorScene scene, Recipe recipe) {
        var player = scene.world.getConnection().getServerPlayer();
        require(
                player.gameMode() == GameType.SURVIVAL
                        && player.containerMenu instanceof CraftingMenu,
                "The player must craft at the table in survival");
        CraftingMenu menu = (CraftingMenu) player.containerMenu;
        requireResult(menu.getCarried(), recipe);
        require(
                menu.getInputGridSlots().stream().noneMatch(slot -> slot.hasItem())
                        && !menu.getResultSlot().hasItem()
                        && player.getInventory().isEmpty(),
                "Crafting " + recipe.name() + " did not take every ingredient");
    }

    private static void requireResult(ItemStack stack, Recipe recipe) {
        require(
                stack.is(recipe.result()) && stack.getCount() == recipe.count(),
                recipe.name() + " gives " + stack + ", not " + recipe.count());
    }

    private static CraftingMenu menu(Minecraft client) {
        require(
                client.gui.screen() instanceof CraftingScreen,
                "The crafting table screen is closed");
        return ((CraftingScreen) client.gui.screen()).getMenu();
    }

    /**
     * One row of the approved recipe table.
     *
     * @param name the recipe's id, which also names the picture
     * @param grid the nine places from the top left, each a letter of the table or a dot
     * @param result the crafted item
     * @param count how many of it one craft gives
     */
    private record Recipe(String name, String grid, Item result, int count) {
        ItemStack ingredient(int cell) {
            char letter = grid.charAt(cell);
            return letter == NOTHING ? ItemStack.EMPTY : new ItemStack(LETTERS.get(letter));
        }
    }
}
