package net.dumbcode.projectnublar.clientgametest;

import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gamerules.GameRules;

/** World creation and chat-free capture for the client GameTests. */
final class ClientGameTestScreenshots {
    private ClientGameTestScreenshots() {
    }

    static void configureWorld(WorldCreationUiState settings) {
        settings.setGameMode(SelectedGameMode.CREATIVE);
        settings.getGameRules().set(GameRules.SEND_COMMAND_FEEDBACK, false, null);
    }

    static void capture(ClientGameTestContext context, String name) {
        context.runOnClient(client -> requireEmptyChatHud(client, name));
        context.takeScreenshot(name);
    }

    static void captureAndCompare(ClientGameTestContext context, String name, Region region) {
        capture(context, name);
        context.assertScreenshotEquals(TestScreenshotComparisonOptions.of(name)
                .withRegion(region.x(), region.y(), region.width(), region.height()));
    }

    static void requireEntityInView(ClientGameTestContext context, UUID id, String screenshot) {
        context.runOnClient(client -> {
            Entity entity = client.level.getEntity(id);
            Camera camera = client.gameRenderer.mainCamera();
            if (entity == null || !camera.isInitialized()
                    || !camera.getCullFrustum().isVisible(entity.getBoundingBox())) {
                throw new IllegalStateException("Entity " + id + " is out of view for "
                        + screenshot);
            }
        });
    }

    private static void requireEmptyChatHud(Minecraft client, String name) {
        Hud hud = client.gui.hud;
        ChatComponent chat = hud.getChat();
        if (chat.isChatFocused()) {
            throw new IllegalStateException("Chat is open before screenshot " + name);
        }

        // Collect the text Minecraft would draw at this tick in a separate render state.
        GuiRenderState chatState = new GuiRenderState();
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(client, chatState, 0, 0);
        chat.extractRenderState(graphics, client.font, hud.getGuiTicks(), 0, 0,
                ChatComponent.DisplayMode.BACKGROUND, false);
        chatState.forEachText(text -> {
            throw new IllegalStateException("Visible chat HUD text before screenshot " + name);
        });
    }

    /** Pixel coordinates of a comparison crop in the full screenshot. */
    record Region(int x, int y, int width, int height) {
    }
}
