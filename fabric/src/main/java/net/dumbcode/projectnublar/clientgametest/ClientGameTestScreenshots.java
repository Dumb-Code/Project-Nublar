package net.dumbcode.projectnublar.clientgametest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutionException;
import net.dumbcode.projectnublar.Constants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonAlgorithm;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonOptions;
import net.fabricmc.loader.api.FabricLoader;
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
    /** Fabric's own tolerance: the mean squared difference of the pixels, 0 to 1. */
    private static final float PANEL_TOLERANCE = 0.005F;

    // Fabric gives every entrypoint in a run the same context on the GameTest thread.
    private static final Map<ClientGameTestContext, List<String>> mismatches = new WeakHashMap<>();
    // GameTest thread only. One game runs the entrypoints once, so nothing resets it.
    private static boolean lastReportDone;

    private ClientGameTestScreenshots() {
    }

    static void configureWorld(WorldCreationUiState settings) {
        settings.setGameMode(SelectedGameMode.CREATIVE);
        settings.getGameRules().set(GameRules.SEND_COMMAND_FEEDBACK, false, null);
    }

    /** Saves a picture with no chat text and returns its file. */
    static Path capture(ClientGameTestContext context, String name) {
        context.runOnClient(client -> requireEmptyChatHud(client, name));
        return context.takeScreenshot(name);
    }

    /** Saves a picture as {@link #capture} does, compares it with its templates; its file. */
    static Path captureAndCompare(ClientGameTestContext context, String name, Region region,
                                  List<Part> parts) {
        Path picture = capture(context, name);
        compare(context, name, region, PANEL_TOLERANCE);
        for (Part part : parts) {
            compare(context, name + "_" + part.suffix(), part.region(), part.tolerance());
        }
        return picture;
    }

    private static void compare(ClientGameTestContext context, String name, Region region,
                                float tolerance) {
        String path = "templates/" + name + ".png";
        // Loom can generate a missing reference from the very frame under test.
        if (FabricLoader.getInstance().getModContainer(Constants.MODID)
                .flatMap(mod -> mod.findPath(path)).filter(Files::isRegularFile).isEmpty()) {
            throw new IllegalStateException("Missing screenshot template " + path);
        }
        try {
            context.assertScreenshotEquals(TestScreenshotComparisonOptions.of(name)
                    .withRegion(region.x(), region.y(), region.width(), region.height())
                    .withAlgorithm(
                            TestScreenshotComparisonAlgorithm.meanSquaredDifference(tolerance)));
        } catch (AssertionError mismatch) {
            recordMismatch(context, name, mismatch);
        } catch (RuntimeException failure) {
            // Fabric 6.0.2 delivers the render callback's assertion through Future.get().
            if (failure.getCause() instanceof ExecutionException completion
                    && completion.getCause() instanceof AssertionError mismatch) {
                recordMismatch(context, name, mismatch);
            } else {
                throw failure;
            }
        }
    }

    /**
     * Logs a difference and keeps its name for {@link #reportMismatches}.
     *
     * @throws IllegalStateException when {@link #reportLastMismatches} ran before: no later report
     *                               would fail the run for this difference
     */
    static void recordMismatch(ClientGameTestContext context, String name,
                               AssertionError mismatch) {
        if (lastReportDone) {
            throw new IllegalStateException("Template difference after the last report: " + name,
                    mismatch);
        }
        mismatches.computeIfAbsent(context, unused -> new ArrayList<>()).add(name);
        Constants.LOG.error("Screenshot comparison failed for {}", name, mismatch);
    }

    /**
     * Reports as {@link #reportMismatches} does, for the last entrypoint that compares templates.
     * From then on each new difference fails at once.
     *
     * @throws IllegalStateException when a template differed since the report before
     */
    static void reportLastMismatches(ClientGameTestContext context) {
        // Before the report, which can throw.
        lastReportDone = true;
        reportMismatches(context);
    }

    static void reportMismatches(ClientGameTestContext context) {
        List<String> failed = mismatches.remove(context);
        if (failed != null) {
            throw new IllegalStateException("Mismatched screenshot templates: "
                    + String.join(", ", failed));
        }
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

    /**
     * Named detail cropped from the same approved frame as its panel or span.
     *
     * @param suffix what its template adds to the name of the frame's template
     * @param region where the detail is in the full screenshot
     * @param tolerance the largest mean squared difference of its pixels, 0 to 1
     */
    record Part(String suffix, Region region, float tolerance) {
        /** Makes a part with the tolerance of a panel. */
        Part(String suffix, Region region) {
            this(suffix, region, PANEL_TOLERANCE);
        }
    }
}
