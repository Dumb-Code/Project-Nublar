package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * The name of the syringe creative tab.
 *
 * <p>{@code f14b_p08_syringe_tab} shows the selected tab, with the title "Project Nublar: Syringes"
 * above the grid of syringes: the empty syringe, then the two Embryo Syringes (pink fills) and the
 * filled syringes of the donors.
 *
 * <p>The player chooses the tab with the mouse: the next-page button until the tab's page shows,
 * then a click on the tab.
 *
 * <p>F1.4c P13 (Task 18): the grid of the open tab holds an item named "Embryo Syringe (Chicken)"
 * and one named "Embryo Syringe (Turtle)", each with the {@code embryo} flag and its donor, and
 * each draws only {@code item/syringe_embryo}.
 */
public final class CreativeTabNamesClientGameTest implements FabricClientGameTest {
    private static final String SYRINGE_TITLE = "Project Nublar: Syringes";

    /** The creative inventory's panel and tab sizes, from {@code CreativeModeInventoryScreen}. */
    private static final int CREATIVE_WIDTH = 195;

    private static final int CREATIVE_HEIGHT = 136;
    private static final int TAB_SPACING = 27;
    private static final int TAB_HEIGHT = 32;
    private static final int TABS_PER_ROW = 7;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            try (Restore _ = scene.window(ProcessorScene.LARGE_ICONS)) {
                context.runOnClient(client ->
                        client.gui.setScreen(
                                new CreativeModeInventoryScreen(
                                        client.player,
                                        client.player.connection.enabledFeatures(),
                                        client.options.operatorItemsTab().get())));
                context.waitForScreen(CreativeModeInventoryScreen.class);
                chooseTab(new PlayerInput(context, world), CreativeTabInit.SYRINGE_TAB.get());
                scene.parkMouse();
                context.runOnClient(CreativeTabNamesClientGameTest::checkTitle);
                context.runOnClient(CreativeTabNamesClientGameTest::checkEmbryos);
                scene.captureAndCompare("f14b_p08_syringe_tab", new Region(270, 223, 524, 46));
                context.runOnClient(client -> client.gui.screen().onClose());
            }
        }
    }

    /**
     * Chooses a creative tab as a player does: clicks the {@code >} page button until the tab's
     * page shows, then clicks the tab.
     */
    private static void chooseTab(PlayerInput input, CreativeModeTab tab) {
        int pages = input.context.computeOnClient(client -> creative(client).getPageCount());
        for (int step = 0;
                step < pages
                        && input.context.computeOnClient(client ->
                                creative(client).getCurrentPage() != creative(client).getPage(tab));
                step++) {
            GuiPoint next = input.context.computeOnClient(client -> nextPageButton(client));
            input.pointAtGui(next.x(), next.y());
            input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            input.context.waitTick();
        }
        GuiPoint place = input.context.computeOnClient(client -> tabCentre(client, tab));
        input.pointAtGui(place.x(), place.y());
        input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        input.context.waitTick();
        input.context.runOnClient(client ->
                require(
                        creative(client).getSelectedTab() == tab,
                        "The click on the tab chose "
                                + creative(client).getSelectedTab().getDisplayName().getString()));
    }

    private static CreativeModeInventoryScreen creative(Minecraft client) {
        require(
                client.gui.screen() instanceof CreativeModeInventoryScreen,
                "The creative inventory is closed");
        return (CreativeModeInventoryScreen) client.gui.screen();
    }

    /** Returns the middle of Fabric's next-page button, the one that reads {@code >}. */
    private static GuiPoint nextPageButton(Minecraft client) {
        for (var child : creative(client).children()) {
            if (child instanceof AbstractWidget button
                    && button.isActive()
                    && button.getMessage().getString().equals(">")) {
                return new GuiPoint(
                        button.getX() + button.getWidth() / 2,
                        button.getY() + button.getHeight() / 2);
            }
        }
        throw new IllegalStateException("The creative inventory shows no next-page button");
    }

    /** Returns the middle of a tab of the open creative inventory, placed as vanilla places it. */
    private static GuiPoint tabCentre(Minecraft client, CreativeModeTab tab) {
        GuiPoint corner = PlayerInput.corner(creative(client));
        int x = TAB_SPACING * tab.column();
        if (tab.isAlignedRight()) {
            x = CREATIVE_WIDTH - TAB_SPACING * (TABS_PER_ROW - tab.column()) + 1;
        }
        int y = tab.row() == CreativeModeTab.Row.TOP ? -TAB_HEIGHT : CREATIVE_HEIGHT;
        return new GuiPoint(corner.x() + x + TAB_SPACING / 2, corner.y() + y + TAB_HEIGHT / 2);
    }

    private static void checkTitle(Minecraft client) {
        require(
                client.gui.screen() instanceof CreativeModeInventoryScreen,
                "The creative inventory is closed");
        var screen = (CreativeModeInventoryScreen) client.gui.screen();
        var tab = screen.getSelectedTab();
        require(
                tab == CreativeTabInit.SYRINGE_TAB.get()
                        && screen.getMenu().getSlot(0).getItem().is(ItemInit.SYRINGE.get()),
                "The selected creative page must display the syringe tab's items");
        require(
                tab.getDisplayName().getString().equals(SYRINGE_TITLE)
                        && GuiProbe.text(GuiProbe.screen(client, screen, 2, 2)).stream()
                                .anyMatch(line -> line.value().equals(SYRINGE_TITLE)),
                "The syringe tab did not draw its title: " + tab.getDisplayName().getString());
    }

    /** Requires one Embryo Syringe of each embryo donor in the open tab's grid. */
    private static void checkEmbryos(Minecraft client) {
        var screen = (CreativeModeInventoryScreen) client.gui.screen();
        for (EntityType<?> donor : List.of(EntityTypes.CHICKEN, EntityTypes.TURTLE)) {
            String name = "Embryo Syringe (" + donor.getDescription().getString() + ")";
            List<ItemStack> found = new ArrayList<>();
            for (Slot slot : screen.getMenu().slots) {
                ItemStack stack = slot.getItem();
                if (stack.getHoverName().getString().equals(name)) {
                    found.add(stack);
                }
            }
            require(found.size() == 1, "The syringe tab shows " + found.size() + " of " + name);
            ItemStack embryo = found.getFirst();
            require(
                    Boolean.TRUE.equals(embryo.get(DataComponentInit.EMBRYO.get()))
                            && embryo.get(DataComponentInit.EMBRYO_DONOR.get()) == donor,
                    name + " has " + embryo.getComponents());
            SyringeScene.requireSprite(client, embryo, "item/syringe_embryo");
        }
    }
}
