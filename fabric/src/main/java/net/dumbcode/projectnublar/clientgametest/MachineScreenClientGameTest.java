package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * P3 and the warning-tab art view for P10.
 * <p>
 * {@code f110_p03_output_full}: a dimmed world behind the screen and a warning with “!” and
 * “Output full”.
 * {@code f110_p03_no_power}: the same framed warning with “No power”.
 * {@code f110_p03_resized}: the open menu is recentered. Both issue bits are set on the client
 * menu. The hovered warning reads “No power” and its tooltip lists “No power” above “Output full”
 * in the Nublar hover frame, not the vanilla tooltip frame.
 */
public final class MachineScreenClientGameTest implements FabricClientGameTest {
    private static final Identifier VANILLA_TOOLTIP_FRAME =
            Identifier.withDefaultNamespace("tooltip/frame");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            fixture.change(machine -> {
                machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
                machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE, 64));
            });
            fixture.open(Fixture.MASTER);
            expectIssue(fixture, MachineIssue.OUTPUT_FULL, "f110_p03_output_full");

            fixture.change(machine -> {
                machine.setItem(TestMachine.SLOT_OUTPUT, ItemStack.EMPTY);
                machine.getEnergyStorage().setEnergy(0);
            });
            expectIssue(fixture, MachineIssue.NO_POWER, "f110_p03_no_power");
            resize(fixture);
        }
    }

    private static void expectIssue(Fixture fixture, MachineIssue issue, String screenshot) {
        fixture.context.waitFor(client -> Fixture.screen(client).getMenu()
                .data(MachineMenu.DATA_ISSUES) == 1 << issue.bit(), 80);
        fixture.context.runOnClient(client -> checkWarning(client, issue));
        fixture.capture(screenshot);
    }

    private static void resize(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        WindowSize before = context.computeOnClient(client -> new WindowSize(
                client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight()));
        TestMachineScreen opened = context.computeOnClient(Fixture::screen);
        int beforeWidth = context.computeOnClient(client -> Fixture.screen(client).width);
        try {
            context.getInput().resizeWindow(before.width() == 800 ? 900 : 800, 480);
            context.waitFor(client -> Fixture.screen(client).width != beforeWidth);
            int both = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL, MachineIssue.NO_POWER);
            var tab = context.computeOnClient(client -> {
                require(Fixture.screen(client) == opened, "Resize replaced the open screen");
                // The test recipe clears No Power when its output blocks the task. Supply both
                // bits at the menu's data entry point to exercise the screen's priority rule.
                opened.getMenu().setData(MachineMenu.DATA_ISSUES, both);
                require(opened.getMenu().data(MachineMenu.DATA_ISSUES) == both,
                        "The resized menu did not retain both issues");
                return checkWarning(client, MachineIssue.NO_POWER);
            });
            int x = context.computeOnClient(client -> tab.getX() + tab.getWidth() / 2);
            int y = context.computeOnClient(client -> tab.getY() + tab.getHeight() / 2);
            var beforeHover = context.computeOnClient(client ->
                    GuiProbe.text(GuiProbe.screen(client, opened, 0, 0)));
            fixture.pointAtGui(x, y);
            context.waitFor(client -> {
                require(opened.getMenu().data(MachineMenu.DATA_ISSUES) == both,
                        "The combined issues changed before the tooltip appeared");
                var tooltip = new ArrayList<>(GuiProbe.text(GuiProbe.screen(client, opened, x, y)));
                tooltip.removeAll(beforeHover);
                return tooltip.stream().anyMatch(top -> top.value().equals("No power")
                        && tooltip.stream().anyMatch(bottom -> bottom.value().equals("Output full")
                                && bottom.x() == top.x() && bottom.y() > top.y()));
            }, 40);
            context.runOnClient(client -> requireHoverFrame(client,
                    GuiProbe.screen(client, opened, x, y), "The warning tooltip"));
            fixture.capture("f110_p03_resized");
        } finally {
            context.getInput().resizeWindow(before.width(), before.height());
        }
    }

    /**
     * Requires a tooltip drawn in the Nublar hover frame ({@code machine/hover_box}) and none in
     * the vanilla tooltip frame.
     */
    static void requireHoverFrame(Minecraft client, GuiRenderState state, String what) {
        require(GuiProbe.hasSprite(client, state, MachineSprites.HOVER_BOX),
                what + " was not drawn in the Nublar hover frame");
        require(!GuiProbe.hasSprite(client, state, VANILLA_TOOLTIP_FRAME),
                what + " drew the vanilla tooltip frame");
    }

    private static AbstractWidget checkWarning(Minecraft client, MachineIssue issue) {
        TestMachineScreen screen = Fixture.screen(client);
        GuiRenderState state = GuiProbe.screen(client, screen, 0, 0);
        Component reason = Component.translatable(issue.translationKey());
        var tab = screen.children().stream().filter(AbstractWidget.class::isInstance)
                .map(AbstractWidget.class::cast)
                .filter(widget -> widget.visible && widget.getMessage().equals(reason)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing warning " + reason));
        require(GuiProbe.hasSprite(client, state, MachineScreen.WARNING_TAB_SPRITE)
                        && GuiProbe.text(state).stream().anyMatch(line -> line.value().equals("!"))
                        && GuiProbe.text(state).stream()
                                .anyMatch(line -> line.value().equals(reason.getString())),
                "The warning frame, mark or words were not drawn");
        List<ColoredRectangleRenderState> rectangles = new ArrayList<>();
        state.forEachElement(element -> {
            if (element instanceof ColoredRectangleRenderState rectangle) {
                rectangles.add(rectangle);
            }
        }, GuiRenderState.TraverseRange.ALL);
        require(rectangles.stream().anyMatch(rectangle ->
                        rectangle.pipeline() == RenderPipelines.GUI
                        && rectangle.x0() == 0 && rectangle.y0() == 0
                        && rectangle.x1() >= screen.width && rectangle.y1() >= screen.height
                        && (rectangle.col1() >>> 24) > 0),
                "The machine screen did not shade the world behind it");
        return tab;
    }

    private record WindowSize(int width, int height) {
    }

    /** Captures the actual draw commands for assertions without altering the displayed frame. */
    static final class GuiProbe {
        // Read the glyph sequence and its pre-transform label coordinates from the draw command.
        private static final Field GLYPHS = field(GuiTextRenderState.class, "text");
        private static final Field TEXT_X = field(GuiTextRenderState.class, "x");
        private static final Field TEXT_Y = field(GuiTextRenderState.class, "y");
        private static final Field TEXT_COLOUR = field(GuiTextRenderState.class, "color");

        private GuiProbe() {
            throw new AssertionError("No instances");
        }

        static GuiRenderState screen(Minecraft client, Screen screen, int mouseX, int mouseY) {
            GuiRenderState state = new GuiRenderState();
            GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(client, state, mouseX, mouseY);
            screen.extractRenderStateWithTooltipAndSubtitles(graphics, mouseX, mouseY, 0F);
            return state;
        }

        static List<DrawnText> text(GuiRenderState state) {
            List<DrawnText> lines = new ArrayList<>();
            state.forEachText(text -> lines.add(drawnText(text)));
            return List.copyOf(lines);
        }

        private static DrawnText drawnText(GuiTextRenderState state) {
            try {
                var glyphs = (FormattedCharSequence) GLYPHS.get(state);
                return new DrawnText(string(glyphs), TEXT_X.getInt(state), TEXT_Y.getInt(state),
                        TEXT_COLOUR.getInt(state));
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Cannot read the GUI text draw command", exception);
            }
        }

        static String string(FormattedCharSequence text) {
            StringBuilder value = new StringBuilder();
            text.accept((index, style, codePoint) -> {
                value.appendCodePoint(codePoint);
                return true;
            });
            return value.toString();
        }

        static boolean hasSprite(Minecraft client, GuiRenderState state, Identifier sprite) {
            return !blits(client, state, sprite).isEmpty();
        }

        /** Float slack for tiled pieces, whose UVs are computed and can pass the edge. */
        private static final float UV_EPSILON = 1.0E-5F;

        static List<BlitRenderState> blits(Minecraft client, GuiRenderState state, Identifier id) {
            var atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
            var sprite = atlas.getSprite(id);
            require(sprite.contents().name().equals(id), "Missing GUI atlas sprite " + id);
            List<BlitRenderState> found = new ArrayList<>();
            state.forEachElement(element -> {
                if (element instanceof BlitRenderState blit
                        && blit.textureSetup().texure0() == atlas.getTextureView()
                        && blit.u0() >= sprite.getU0() - UV_EPSILON
                        && blit.u1() <= sprite.getU1() + UV_EPSILON
                        && blit.v0() >= sprite.getV0() - UV_EPSILON
                        && blit.v1() <= sprite.getV1() + UV_EPSILON) {
                    found.add(blit);
                }
            }, GuiRenderState.TraverseRange.ALL);
            return List.copyOf(found);
        }

        private static Field field(Class<?> owner, String name) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Cannot inspect " + owner.getName() + "." + name,
                        exception);
            }
        }

        /**
         * One submitted text line, before the GUI pose transforms its coordinates.
         *
         * @param value the characters in draw order
         * @param x the horizontal origin
         * @param y the vertical origin
         * @param colour the ARGB colour, with the alpha that a fade would change
         */
        record DrawnText(String value, int x, int y, int colour) {
        }
    }
}
