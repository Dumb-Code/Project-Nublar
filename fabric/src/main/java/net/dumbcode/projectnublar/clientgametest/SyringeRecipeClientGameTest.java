package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.Map;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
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

/**
 * F1.2 P4. A survival player crafts one syringe at a crafting table with the mouse, from the
 * approved recipe row: one column of an iron ingot, a glass block and an iron nugget, top to bottom
 * ({@code recipe/syringe.json}: {@code #c:ingots/iron}, {@code #c:glass_blocks/colorless}, {@code
 * #c:nuggets/iron}).
 *
 * <p>Code checks: the player is in survival; the grid holds only the three ingredients in the
 * middle column; the result slot shows exactly one syringe with no DNA data; taking it puts one
 * syringe on the server's cursor, empties the grid and leaves no ingredient in the inventory.
 *
 * <p>{@code f12_p4_syringe_recipe.png}: the grey crafting table screen over the darkened world. In
 * the 3 x 3 grid the middle column holds, top to bottom, an iron ingot, a glass block and an iron
 * nugget; the other six places are empty. The result slot on the right shows one empty syringe (a
 * clear barrel, no number). The inventory below is empty.
 */
public final class SyringeRecipeClientGameTest implements FabricClientGameTest {
    private static final int GRID_WIDTH = 3;
    private static final int FIRST_STORAGE_SLOT = 9;

    /**
     * The grid places of the middle column, top to bottom, and their ingredients. Items, not
     * stacks: the loader creates this class before the items' components are bound, and a stack
     * made then never matches the stack that the client receives.
     */
    private static final Map<Integer, Item> COLUMN =
            Map.of(1, Items.IRON_INGOT, 4, Items.GLASS, 7, Items.IRON_NUGGET);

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
            Map<Integer, ItemStack> stored =
                    Map.of(
                            FIRST_STORAGE_SLOT + 1, ingredient(1),
                            FIRST_STORAGE_SLOT + 4, ingredient(4),
                            FIRST_STORAGE_SLOT + 7, ingredient(7));
            scene.give(stored);
            scene.scene.machines.use(MASTER, Direction.NORTH);
            context.waitForScreen(CraftingScreen.class);
            for (int storage : stored.keySet()) {
                int cell = storage - FIRST_STORAGE_SLOT;
                int gridSlot =
                        context.computeOnClient(
                                client -> menu(client).getInputGridSlots().get(cell).index);
                scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(storage));
                scene.clickSlot(Panel.CRAFTING, gridSlot);
            }
            scene.parkMouse();
            context.waitFor(client -> menu(client).getResultSlot().hasItem());
            context.runOnClient(SyringeRecipeClientGameTest::checkPreview);
            scene.capture("f12_p4_syringe_recipe");

            int resultSlot = context.computeOnClient(client -> menu(client).getResultSlot().index);
            scene.clickSlot(Panel.CRAFTING, resultSlot);
            world.getServer().runOnServer(server -> checkCraft(scene));
            scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(FIRST_STORAGE_SLOT));
            scene.close();
        }
    }

    /** Returns a new stack of the ingredient of a grid place, or an empty stack. */
    private static ItemStack ingredient(int cell) {
        Item item = COLUMN.get(cell);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static void checkPreview(Minecraft client) {
        require(
                client.gameMode.getPlayerMode() == GameType.SURVIVAL,
                "The syringe must craft in survival");
        CraftingMenu menu = menu(client);
        for (int cell = 0; cell < GRID_WIDTH * GRID_WIDTH; cell++) {
            ItemStack placed = menu.getInputGridSlots().get(cell).getItem();
            ItemStack expected = ingredient(cell);
            require(
                    ItemStack.matches(placed, expected),
                    "Grid place " + cell + " holds " + placed + ", not " + expected);
        }
        requireOneSyringe(menu.getResultSlot().getItem());
    }

    private static void checkCraft(ProcessorScene scene) {
        var player = scene.world.getConnection().getServerPlayer();
        require(
                player.gameMode() == GameType.SURVIVAL
                        && player.containerMenu instanceof CraftingMenu,
                "The player must craft at the table in survival");
        CraftingMenu menu = (CraftingMenu) player.containerMenu;
        requireOneSyringe(menu.getCarried());
        require(
                menu.getInputGridSlots().stream().noneMatch(slot -> slot.hasItem())
                        && !menu.getResultSlot().hasItem()
                        && player.getInventory().isEmpty(),
                "Crafting the syringe did not take every ingredient");
    }

    private static void requireOneSyringe(ItemStack stack) {
        require(
                ItemStack.matches(stack, new ItemStack(ItemInit.SYRINGE.get())),
                "The recipe gives "
                        + stack
                        + " with "
                        + stack.getComponents()
                        + ", not one empty syringe");
    }

    private static CraftingMenu menu(Minecraft client) {
        require(
                client.gui.screen() instanceof CraftingScreen,
                "The crafting table screen is closed");
        return ((CraftingScreen) client.gui.screen()).getMenu();
    }
}
