package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.partStack;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/**
 * P2. Actual label draw bounds with a larger vanilla bitmap font in a 320-pixel GUI.
 * <p>
 * {@code f110_p02_wide_font}: the long title ends in an ellipsis, the Idle progress label (the
 * machine has no input, so the warning tab shows) and the Inventory label fit, and both the
 * status bar and the linked tabs stay inside the viewport.
 */
public final class MachineWideFontClientGameTest implements FabricClientGameTest {
    private static final String VANILLA_BITMAP_FONT = "font/include/default.json";
    private static final String WIDTH_SAMPLE = "WWWWWWWW";
    private static final String LONG_TITLE =
            "Test Machine with a deliberately long processing and inventory label";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            var linked = Fixture.MASTER.east(3);
            fixture.assemble(linked);
            var previous = MachineTabsClientGameTest.link(fixture, List.of(Fixture.MASTER, linked));
            try {
                checkWithWidePack(fixture);
            } finally {
                world.getServer().runOnServer(server -> MachineNetworks.setLookup(previous));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not prepare the temporary font resource pack",
                    exception);
        }
    }

    private static void checkWithWidePack(Fixture fixture) throws IOException {
        ClientGameTestContext context = fixture.context;
        int normalWidth = context.computeOnClient(client -> client.font.width(WIDTH_SAMPLE));
        List<String> previousPacks = context.computeOnClient(client ->
                List.copyOf(client.getResourcePackRepository().getSelectedIds()));
        var original = context.computeOnClient(client -> new WindowSettings(
                client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight(),
                client.options.guiScale().get()));
        Path pack = context.computeOnClient(MachineWideFontClientGameTest::writePack);
        try {
            reload(context, previousPacks, "file/" + pack.getFileName());
            context.runOnClient(client -> {
                int wider = client.font.width(WIDTH_SAMPLE);
                // Bitmap advance rounds each glyph independently.
                require(wider > normalWidth
                                && Math.abs(wider - normalWidth * 1.25) <= WIDTH_SAMPLE.length(),
                        "The 10-pixel bitmap font did not increase glyph widths as expected");
                client.options.guiScale().set(1);
                client.resizeGui();
            });
            context.getInput().resizeWindow(320, 260);
            context.waitFor(client -> client.getWindow().getGuiScaledWidth() == 320);
            openWithLongTitle(fixture);
            context.runOnClient(MachineWideFontClientGameTest::checkLabels);
            fixture.capture("f110_p02_wide_font");
        } finally {
            try {
                reload(context, previousPacks, "");
            } finally {
                Files.deleteIfExists(pack);
                context.getInput().resizeWindow(original.width(), original.height());
                context.runOnClient(client -> {
                    client.options.guiScale().set(original.scale());
                    client.resizeGui();
                });
            }
        }
    }

    private static void openWithLongTitle(Fixture fixture) {
        fixture.change(machine -> {
            var namedPart = partStack(TestMachine.BASE);
            namedPart.set(DataComponents.CUSTOM_NAME, Component.literal(LONG_TITLE));
            machine.applyComponentsFromItemStack(namedPart);
            require(machine.getDisplayName().getString().equals(LONG_TITLE),
                    "The machine cannot supply the long test title");
        });
        fixture.open(Fixture.MASTER);
        fixture.context.waitFor(client -> Fixture.screen(client).getMenu().tabs().size() == 2);
    }

    private static Path writePack(Minecraft client) throws IOException {
        var id = Identifier.withDefaultNamespace(VANILLA_BITMAP_FONT);
        String font;
        try (var source = client.getResourceManager().getResourceOrThrow(id).openAsReader()) {
            var providers = JsonParser.parseReader(source).getAsJsonObject();
            for (var element : providers.getAsJsonArray("providers")) {
                var provider = element.getAsJsonObject();
                if (provider.get("type").getAsString().equals("bitmap")) {
                    provider.addProperty("height", 10);
                    provider.addProperty("ascent", 9);
                }
            }
            font = providers.toString();
        }
        var version = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
        String format = "[" + version.major() + "," + version.minor() + "]";
        Path pack = Files.createTempFile(client.getResourcePackDirectory(), "nublar-wide-", ".zip");
        try (var output = new ZipOutputStream(Files.newOutputStream(pack))) {
            writeEntry(output, "pack.mcmeta", """
                    {"pack":{"description":"Nublar wide bitmap GameTest",
                    "min_format":%s,"max_format":%s}}
                    """.formatted(format, format));
            writeEntry(output, "assets/minecraft/" + VANILLA_BITMAP_FONT, font);
        } catch (IOException exception) {
            Files.deleteIfExists(pack);
            throw exception;
        }
        return pack;
    }

    private static void writeEntry(ZipOutputStream output, String path, String contents)
            throws IOException {
        output.putNextEntry(new ZipEntry(path));
        output.write(contents.getBytes(StandardCharsets.UTF_8));
        output.closeEntry();
    }

    private static void reload(ClientGameTestContext context, List<String> prior, String added) {
        CompletableFuture<Void> reload = context.computeOnClient(client -> {
            var repository = client.getResourcePackRepository();
            repository.reload();
            repository.setSelected(prior);
            require(added.isEmpty() || repository.addPack(added),
                    "Could not select the temporary wide-font pack");
            return client.reloadResourcePacks();
        });
        context.waitFor(client -> reload.isDone(), 600);
        reload.join();
        context.waitFor(client -> client.gui.overlay() == null);
    }

    private static void checkLabels(Minecraft client) {
        var screen = Fixture.screen(client);
        require(screen.width == 320 && screen.getTitle().getString().equals(LONG_TITLE),
                "Expected a 320-pixel GUI with the long fixture title");
        var state = GuiProbe.screen(client, screen, 0, 0);
        var text = GuiProbe.text(state);
        require(client.font.width(LONG_TITLE) > TestMachine.LAYOUT.width() - 16,
                "The long title must exercise the ellipsis path");
        checkLabel(client, text, 8, 6, TestMachine.LAYOUT.width() - 16, "Test Machine", true);
        checkLabel(client, text, TestMachine.LAYOUT.inventoryX(),
                TestMachine.LAYOUT.inventoryY() - 12,
                TestMachine.LAYOUT.width() - TestMachine.LAYOUT.inventoryX() - 8,
                "Inventory", false);
        checkLabel(client, text, 78, 58, 86, "Idle", false);
        var bar = screen.children().stream().filter(StatusBarWidget.class::isInstance)
                .map(StatusBarWidget.class::cast).findFirst().orElseThrow();
        var tabs = MachineTabsClientGameTest.row(screen);
        var warning = GuiProbe.blits(client, state, MachineScreen.WARNING_TAB_SPRITE);
        require(!warning.isEmpty() && warning.stream().allMatch(blit -> blit.x1() <= 320),
                "The warning tab is missing or extends past the 320-pixel GUI");
        require(bar.visible && bar.getX() >= 0 && bar.getY() + bar.getHeight() <= screen.height
                        && tabs.visible && tabs.getY() >= 0 && tabs.getX() + tabs.getWidth() <= 320,
                "The status bar or linked tab row is outside the 320-pixel GUI");
        require(GuiProbe.hasSprite(client, state, MachineSprites.STATUS_BAR)
                        && GuiProbe.hasSprite(client, state, TestMachine.DEFINITION.tabActive())
                        && GuiProbe.hasSprite(client, state, TestMachine.DEFINITION.tabInactive()),
                "The status bar and both linked tabs must draw at 320 pixels");
    }

    private static void checkLabel(Minecraft client, List<GuiProbe.DrawnText> text,
            int x, int y, int boxWidth, String prefix, boolean cut) {
        var line = text.stream().filter(label -> label.x() == x && label.y() == y)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing label " + prefix));
        require(line.value().startsWith(prefix) && line.value().endsWith("…") == cut
                        && client.font.width(line.value()) <= boxWidth,
                "Label exceeds its box or has the wrong ellipsis: " + line.value());
    }

    private record WindowSettings(int width, int height, int scale) {
    }
}
