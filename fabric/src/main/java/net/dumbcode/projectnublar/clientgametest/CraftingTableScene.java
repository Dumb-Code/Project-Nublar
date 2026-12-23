package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * Mouse crafts at the survival table at {@link ProcessorScene#MASTER}. GameTest thread only. Each
 * scene supplies its own recipe key, preview and result checks, and picture or comparison.
 */
final class CraftingTableScene {
    private static final int FIRST_STORAGE_SLOT = 9;

    private final ProcessorScene scene;
    private final int timeoutTicks;

    CraftingTableScene(ProcessorScene scene) {
        this(scene, ClientGameTestContext.DEFAULT_TIMEOUT);
    }

    CraftingTableScene(ProcessorScene scene, int timeoutTicks) {
        this.scene = scene;
        this.timeoutTicks = timeoutTicks;
    }

    /** Lays out cells 0 to 8 in reading order. An empty stack leaves its cell blank. */
    void layGrid(IntFunction<ItemStack> ingredient) {
        Map<Integer, ItemStack> stacks = new HashMap<>();
        for (int cell = 0; cell < 9; cell++) {
            ItemStack stack = ingredient.apply(cell);
            if (!stack.isEmpty()) {
                stacks.put(FIRST_STORAGE_SLOT + cell, stack);
            }
        }
        scene.give(stacks);
        scene.scene.machines.use(MASTER, Direction.NORTH);
        scene.context.waitForScreen(CraftingScreen.class);
        for (int storage : stacks.keySet()) {
            int cell = storage - FIRST_STORAGE_SLOT;
            int target =
                    scene.context.computeOnClient(
                            client -> menu(client).getInputGridSlots().get(cell).index);
            scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(storage));
            scene.clickSlot(Panel.CRAFTING, target);
        }
        scene.parkMouse();
    }

    /**
     * Checks the preview on the client, takes the picture on the GameTest thread and checks the
     * result on the server before putting it in storage and closing the table.
     */
    void craft(
            String name,
            IntFunction<ItemStack> ingredient,
            Consumer<Minecraft> checkPreview,
            Runnable capture,
            Consumer<CraftingMenu> checkTaken) {
        layGrid(ingredient);
        scene.context.waitFor(
                client ->
                        client.gui.screen() instanceof CraftingScreen screen
                                && screen.getMenu().getResultSlot().hasItem(),
                timeoutTicks);
        scene.context.runOnClient(checkPreview::accept);
        capture.run();
        int resultSlot =
                scene.context.computeOnClient(client -> menu(client).getResultSlot().index);
        scene.clickSlot(Panel.CRAFTING, resultSlot);
        scene.world
                .getServer()
                .runOnServer(server -> {
                    var player = scene.world.getConnection().getServerPlayer();
                    require(
                            player.gameMode() == GameType.SURVIVAL
                                    && player.containerMenu instanceof CraftingMenu,
                            "The player must craft at the table in survival");
                    var menu = (CraftingMenu) player.containerMenu;
                    checkTaken.accept(menu);
                    require(
                            menu.getInputGridSlots().stream().noneMatch(slot -> slot.hasItem())
                                    && player.getInventory().isEmpty(),
                            "Crafting " + name + " did not take every ingredient");
                });
        scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(FIRST_STORAGE_SLOT));
        scene.close();
    }

    /** Returns the open table's menu on the client thread. */
    static CraftingMenu menu(Minecraft client) {
        require(
                client.gui.screen() instanceof CraftingScreen,
                "The crafting table screen is closed");
        return ((CraftingScreen) client.gui.screen()).getMenu();
    }
}
