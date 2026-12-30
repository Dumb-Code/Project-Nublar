package net.dumbcode.projectnublar.clientgametest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Opens the Fossil Items creative tab and the creative inventory in a creative flat world, for the
 * backlog lines "The creative tab shows each fossil item in all four qualities" and "The common
 * and pristine sauropod neck items show their art", and the Art row "Poor overlays" (item half).
 *
 * <p>Code checks: the tab the client builds holds 193 stacks (48 pieces in four qualities, then
 * one amber; plan Task 10), each species, piece and quality exactly once; the item model of each
 * fossil stack draws the overlay file of its own piece and quality, and no stack (amber included)
 * draws the missing texture; the hotbar stacks of the two later pictures reach the client.
 *
 * <ul>
 * <li>{@code f1_1_fossil_items_tab.png} shows the creative inventory with the Fossil Items tab
 * selected (its tab icon is a T. rex skull and its title reads "Fossil Items"). The grid is full
 * of bone sprites; reading left to right, each piece appears four times in a row (Fragmented,
 * Poor, Common, Pristine), starting with the T. rex skull. No slot shows the magenta and black
 * missing texture.</li>
 * <li>{@code f1_1_sauropod_necks.png} shows the creative Survival Inventory tab. The first two
 * hotbar slots (bottom row) hold the long sauropod neck bone: first the Common look, then the
 * Pristine look. Both show bone art, not the missing texture, and the two look different.</li>
 * <li>{@code f1_1_poor_beside_fragmented_and_common.png} shows the same tab. The first three
 * hotbar slots hold the T. rex skull as Fragmented, Poor and Common. The Poor skull sits between
 * the other two and looks like the Common skull broken in two. None shows the missing
 * texture.</li>
 * </ul>
 *
 * <p>Golden templates (round 2, both judges passed): after its picture, the Fossil Items tab
 * compares the panel body and the selected tab with {@code templates/f1_1_fossil_items_tab_panel}
 * and {@code f1_1_fossil_items_tab_selected_tab}. The world around the panel is left out. The
 * two hotbar pictures show the world behind the panel's tabs and stay with the judges.
 */
public final class FossilItemsTabClientGameTest implements FabricClientGameTest {
    /** 48 pieces across the seven species, in four qualities, and one amber (plan Task 10). */
    private static final int TAB_STACKS = 193;
    private static final Identifier BRACHIOSAURUS = Constants.modLoc("brachiosaurus");
    private static final Identifier TYRANNOSAURUS = Constants.modLoc("tyrannosaurus_rex");
    /** The window size of the round-2 pictures the golden templates were cut from. */
    private static final int TEMPLATE_WINDOW_WIDTH = 854;
    private static final int TEMPLATE_WINDOW_HEIGHT = 480;
    private static final Template TAB_PANEL =
            new Template("f1_1_fossil_items_tab_panel", 236, 110, 380, 260);
    private static final Template TAB_SELECTED =
            new Template("f1_1_fossil_items_tab_selected_tab", 344, 58, 44, 46);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(FossilItemsTabClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            world.getConnection().waitForChunksRender();
            CreativeModeTab fossilTab = CreativeTabInit.FOSSIL_ITEMS_TAB.get();
            openCreative(context, fossilTab);
            context.runOnClient(client -> checkTab(client, fossilTab));
            capture(context, "f1_1_fossil_items_tab");
            assertTemplate(context, TAB_PANEL);
            assertTemplate(context, TAB_SELECTED);
            closeScreen(context);

            CreativeModeTab inventoryTab = inventoryTab();
            showHotbar(context, world, List.of(
                    fossil(BRACHIOSAURUS, FossilPiece.SAUROPOD_NECK, Quality.COMMON),
                    fossil(BRACHIOSAURUS, FossilPiece.SAUROPOD_NECK, Quality.PRISTINE)));
            openCreative(context, inventoryTab);
            capture(context, "f1_1_sauropod_necks");
            closeScreen(context);

            showHotbar(context, world, List.of(
                    fossil(TYRANNOSAURUS, FossilPiece.TYRANNOSAURUS_SKULL, Quality.FRAGMENTED),
                    fossil(TYRANNOSAURUS, FossilPiece.TYRANNOSAURUS_SKULL, Quality.POOR),
                    fossil(TYRANNOSAURUS, FossilPiece.TYRANNOSAURUS_SKULL, Quality.COMMON)));
            openCreative(context, inventoryTab);
            capture(context, "f1_1_poor_beside_fragmented_and_common");
            closeScreen(context);
        }
    }

    /** Opens the creative inventory as the inventory key does, on the given tab. */
    private static void openCreative(ClientGameTestContext context, CreativeModeTab tab) {
        context.runOnClient(client -> client.gui.setScreen(creativeScreen(client)));
        context.waitForScreen(CreativeModeInventoryScreen.class);
        selectTab(context, tab);
    }

    private static void closeScreen(ClientGameTestContext context) {
        context.runOnClient(client -> client.gui.screen().onClose());
        context.waitTicks(2);
    }

    private static CreativeModeInventoryScreen creativeScreen(Minecraft client) {
        return new CreativeModeInventoryScreen(client.player,
                client.player.connection.enabledFeatures(),
                client.options.operatorItemsTab().get());
    }

    private static void selectTab(ClientGameTestContext context, CreativeModeTab tab) {
        context.runOnClient(client -> {
            CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) client.gui.screen();
            screen.setSelectedTab(tab);
            require(screen.getSelectedTab() == tab, "The creative screen did not select " + tab);
        });
        context.waitTicks(2);
    }

    private static CreativeModeTab inventoryTab() {
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
                return tab;
            }
        }
        throw new IllegalStateException("No Survival Inventory creative tab");
    }

    private static ItemStack fossil(Identifier species, FossilPiece piece, Quality quality) {
        return FossilItem.create(species, piece, quality, null);
    }

    private static void checkTab(Minecraft client, CreativeModeTab tab) {
        List<ItemStack> stacks = List.copyOf(tab.getDisplayItems());
        require(stacks.size() == TAB_STACKS, "Expected " + TAB_STACKS
                + " stacks in the Fossil Items tab, found " + stacks.size());
        Set<String> seen = new HashSet<>();
        int amber = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(ItemInit.AMBER_ITEM.get())) {
                amber++;
                requireDrawn(client, stack);
                continue;
            }
            FossilPiece piece = FossilItem.piece(stack);
            Quality quality = FossilItem.quality(stack);
            require(stack.is(ItemInit.FOSSIL_ITEM.get()) && piece != null && quality != null
                    && FossilItem.species(stack) != null, "Unexpected tab stack " + stack);
            Identifier species = BuiltInRegistries.ENTITY_TYPE.getKey(FossilItem.species(stack));
            require(SpeciesPieces.of(species).contains(piece),
                    "Tab holds " + piece + " for " + species + ", which has no such block");
            require(seen.add(species + "/" + piece + "/" + quality),
                    "Tab holds " + species + " " + piece + " " + quality + " twice");
            Identifier expected = Constants.modLoc(piece.texturePath(quality));
            Identifier drawn = requireDrawn(client, stack);
            require(drawn.equals(expected), species + " " + piece + " " + quality + " draws "
                    + drawn + " in place of " + expected);
        }
        require(amber == 1, "Expected one amber stack in the tab, found " + amber);
        require(seen.size() == TAB_STACKS - 1, "Expected " + (TAB_STACKS - 1)
                + " different fossils, found " + seen.size());
    }

    /** Returns the texture the GUI item model of this stack draws; fails on the missing one. */
    private static Identifier requireDrawn(Minecraft client, ItemStack stack) {
        ItemStackRenderState state = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GUI,
                client.level, client.player, 0);
        Material.@Nullable Baked material = state.pickParticleMaterial(RandomSource.create(0L));
        require(material != null, "No item model layer for " + stack);
        Identifier drawn = material.sprite().contents().name();
        require(!drawn.equals(MissingTextureAtlasSprite.getLocation()),
                "Missing texture for " + stack);
        return drawn;
    }

    private static void showHotbar(ClientGameTestContext context, TestSingleplayerContext world,
                                   List<ItemStack> stacks) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = world.getConnection().getServerPlayer();
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
                inventory.setItem(slot, slot < stacks.size() ? stacks.get(slot).copy()
                        : ItemStack.EMPTY);
            }
        });
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(2);
        context.runOnClient(client -> {
            for (int slot = 0; slot < stacks.size(); slot++) {
                ItemStack shown = client.player.getInventory().getItem(slot);
                require(ItemStack.matches(shown, stacks.get(slot)),
                        "Hotbar slot " + slot + " shows " + shown + " in place of "
                                + stacks.get(slot));
                requireDrawn(client, shown);
            }
        });
    }

    private static void capture(ClientGameTestContext context, String name) {
        context.getInput().setCursorPos(2D, 2D);
        context.waitTicks(1);
        ClientGameTestScreenshots.capture(context, name);
    }

    /**
     * Compares one part of the screen with its golden template, a crop of a picture both judges
     * passed. The template is {@code templates/<name>.png} in the mod resources; it is the size of
     * the region, and the default comparison allows a mean squared difference of 0.005.
     */
    private static void assertTemplate(ClientGameTestContext context, Template template) {
        boolean sameWindow = context.computeOnClient(
                client -> client.getWindow().getWidth() == TEMPLATE_WINDOW_WIDTH
                        && client.getWindow().getHeight() == TEMPLATE_WINDOW_HEIGHT);
        require(sameWindow, "The window is not " + TEMPLATE_WINDOW_WIDTH + " by "
                + TEMPLATE_WINDOW_HEIGHT + ", the size the template " + template.name()
                + " was cut from");
        context.assertScreenshotEquals(TestScreenshotComparisonOptions.of(template.name())
                .withRegion(template.x(), template.y(), template.width(), template.height()));
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }

    /** A golden template and the screenshot region, in window pixels, that it covers. */
    private record Template(String name, int x, int y, int width, int height) {
    }
}
