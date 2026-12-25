package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.ScreenNarrationCollector;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Captures the actual draw commands for assertions without altering the displayed frame. */
final class GuiProbe {
    // Read the glyph sequence and its pre-transform label coordinates from the draw command.
    private static final Field GLYPHS = field(GuiTextRenderState.class, "text");
    private static final Field TEXT_X = field(GuiTextRenderState.class, "x");
    private static final Field TEXT_Y = field(GuiTextRenderState.class, "y");
    private static final Field TEXT_COLOUR = field(GuiTextRenderState.class, "color");
    private static final Method UPDATE_NARRATION =
            method(Screen.class, "updateNarrationState", NarrationElementOutput.class);

    private static final Identifier VANILLA_TOOLTIP_FRAME =
            Identifier.withDefaultNamespace("tooltip/frame");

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

    static DrawnText drawnText(GuiTextRenderState state) {
        try {
            var glyphs = (FormattedCharSequence) GLYPHS.get(state);
            return new DrawnText(
                    string(glyphs),
                    TEXT_X.getInt(state),
                    TEXT_Y.getInt(state),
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

    /**
     * Returns what the narrator reads for the screen now, as on its first narration: the title, the
     * screen's hint and the narrated widget.
     */
    static String narration(Screen screen) {
        ScreenNarrationCollector collector = new ScreenNarrationCollector();
        collector.update(output -> {
            try {
                UPDATE_NARRATION.invoke(screen, output);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(
                        "Cannot read the narration of " + screen, exception);
            }
        });
        return collector.collectNarrationText(true);
    }

    /**
     * Requires that no widget of the screen and no sprite of the frame starts at or right of the
     * frame's right edge: a fault shows no tab there (D531).
     */
    static void requireNothingRightOf(Screen screen, GuiRenderState state, int frameRight) {
        List<String> found = new ArrayList<>();
        for (var child : screen.children()) {
            if (child instanceof AbstractWidget widget
                    && widget.visible
                    && widget.getX() >= frameRight) {
                found.add(widget.getClass().getSimpleName() + " at x " + widget.getX());
            }
        }
        state.forEachElement(
                element -> {
                    if (element instanceof BlitRenderState blit && blit.x0() >= frameRight) {
                        found.add("a sprite at x " + blit.x0());
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        require(found.isEmpty(), "Drawn right of the frame's edge " + frameRight + ": " + found);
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
        state.forEachElement(
                element -> {
                    if (element instanceof BlitRenderState blit
                            && blit.textureSetup().texure0() == atlas.getTextureView()
                            && blit.u0() >= sprite.getU0() - UV_EPSILON
                            && blit.u1() <= sprite.getU1() + UV_EPSILON
                            && blit.v0() >= sprite.getV0() - UV_EPSILON
                            && blit.v1() <= sprite.getV1() + UV_EPSILON) {
                        found.add(blit);
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        return List.copyOf(found);
    }

    /** Requires that the hover text lies in the mod's own frame and not in the vanilla one. */
    static void requireHoverFrame(Minecraft client, GuiRenderState state, String what) {
        require(
                hasSprite(client, state, MachineSprites.HOVER_BOX),
                what + " was not drawn in the Nublar hover frame");
        require(
                !hasSprite(client, state, VANILLA_TOOLTIP_FRAME),
                what + " drew the vanilla tooltip frame");
    }

    /** Returns the lines of the hover box that the crosshair's block shows now. */
    static List<String> hudText(Minecraft client) {
        var state = new GuiRenderState();
        HoverBoxOverlay.extract(
                new GuiGraphicsExtractor(client, state, 0, 0), client.getDeltaTracker());
        return text(state).stream().map(DrawnText::value).toList();
    }

    private static Method method(Class<?> owner, String name, Class<?>... parameters) {
        try {
            Method method = owner.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Cannot call " + owner.getName() + "." + name, exception);
        }
    }

    private static Field field(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Cannot inspect " + owner.getName() + "." + name, exception);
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
    record DrawnText(String value, int x, int y, int colour) {}
}
